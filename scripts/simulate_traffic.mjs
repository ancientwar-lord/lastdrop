#!/usr/bin/env node

/**
 * LastDrop — Flagsmith Cloud Experimentation Traffic Simulator
 *
 * Generates 200 simulated users (sim_user_001 .. sim_user_200) against Flagsmith Cloud:
 * 1. Evaluates the real server-assigned variant for `reminder_type` via
 *    https://edge.api.flagsmith.com/api/v1/identities/?identifier=<id>
 * 2. Enforces LastDrop's strict A/B experiment eligibility & exposure hygiene:
 *    - ~10% of all users complete their task BEFORE the 30-min reminder -> 0 exposure, 0 events.
 *    - In `notes-reminder`, ~15% of remaining users leave the task note blank -> 0 exposure, 0 events.
 *    - All remaining eligible users trigger the 30-min reminder -> sends `$flag_exposure` with `experiment_id`.
 * 3. Simulates post-exposure conversion & guardrail outcomes:
 *    - Control (`control` / `normal-reminder`): ~24% `cycle_task_completed`, ~50% `reminder_dismissed`, ~26% no action.
 *    - Variant (`notes-reminder`):              ~48% `cycle_task_completed`, ~18% `reminder_dismissed`, ~34% no action.
 * 4. Flushes events in batches to https://events.api.flagsmith.com/v1/events using the official
 *    Flagsmith EventProcessor JSON schema.
 */

const ENV_KEY = (process.env.FLAGSMITH_ENV_KEY).trim();
const FLAG_NAME = "reminder_type";
const SDK_VERSION = "flagsmith-java-sdk/8.2.0";
const IDENTITIES_API = "https://edge.api.flagsmith.com/api/v1/identities/";
const EVENTS_API = "https://events.api.flagsmith.com/v1/events";
const TOTAL_USERS = 200;
const CONCURRENCY = 10;
const BATCH_SIZE = 50;

// Deterministic PRNG (Mulberry32) so simulation proportions are clean, realistic, and reproducible
function createRng(seed = 20261129) {
  let state = seed >>> 0;
  return function nextFloat() {
    state += 0x6d2b79f5;
    let t = state;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

const rand = createRng(20261129);

async function fetchIdentityFlag(identifier) {
  const url = `${IDENTITIES_API}?identifier=${encodeURIComponent(identifier)}`;
  const res = await fetch(url, {
    method: "GET",
    headers: {
      "X-Environment-Key": ENV_KEY,
      "Accept": "application/json",
      "User-Agent": SDK_VERSION,
      "Flagsmith-SDK-User-Agent": SDK_VERSION,
    },
  });

  if (!res.ok) {
    const errText = await res.text();
    throw new Error(`GET ${url} failed with HTTP ${res.status}: ${errText}`);
  }

  const data = await res.json();
  const flags = Array.isArray(data.flags) ? data.flags : [];
  const flagObj = flags.find((f) => f?.feature?.name === FLAG_NAME);

  if (!flagObj) {
    throw new Error(`Flag '${FLAG_NAME}' not found in Flagsmith response for ${identifier}`);
  }

  const rawFeatureValue = String(flagObj.feature_state_value ?? "").trim();
  const rawVariantKey = flagObj.variant != null ? String(flagObj.variant).trim() : "";
  const expObj = flagObj?.metadata?.experiment;
  const experimentId = expObj?.id != null ? Number(expObj.id) : null;
  const inExperiment = expObj?.in_experiment ?? true;

  const isNotes =
    rawFeatureValue.toLowerCase() === "notes-reminder" ||
    rawVariantKey.toLowerCase() === "notes-reminder";

  const uiVariant = isNotes ? "notes-reminder" : "normal-reminder";
  const exposureVariantKey = rawVariantKey || (isNotes ? "notes-reminder" : "control");

  return {
    identifier,
    uiVariant,
    exposureVariantKey,
    experimentId,
    inExperiment,
  };
}

function buildExposureEvent(identifier, exposureVariantKey, experimentId, timestampMs) {
  const metadata = { sdk_version: SDK_VERSION };
  if (experimentId != null) {
    metadata.experiment_id = experimentId;
  }
  return {
    event: "$flag_exposure",
    feature_name: FLAG_NAME,
    identifier,
    value: exposureVariantKey,
    traits: null,
    metadata,
    timestamp: timestampMs,
  };
}

function buildCustomEvent(eventName, identifier, traits, timestampMs) {
  return {
    event: eventName,
    feature_name: null,
    identifier,
    value: null,
    traits: traits || null,
    metadata: { sdk_version: SDK_VERSION },
    timestamp: timestampMs,
  };
}

async function postEventBatch(events) {
  const res = await fetch(EVENTS_API, {
    method: "POST",
    headers: {
      "X-Environment-Key": ENV_KEY,
      "Content-Type": "application/json; charset=utf-8",
      "Accept": "application/json",
      "User-Agent": SDK_VERSION,
      "Flagsmith-SDK-User-Agent": SDK_VERSION,
    },
    body: JSON.stringify({ events }),
  });

  const bodyText = await res.text();
  return {
    status: res.status,
    ok: res.ok,
    bodyText,
  };
}

async function runSimulation() {
  console.log("================================================================================");
  console.log(" LastDrop — Flagsmith Cloud Experimentation Traffic Simulator (200 Identities)");
  console.log("================================================================================");
  console.log(`• Flag Name       : ${FLAG_NAME}`);
  console.log(`• Identities URL  : ${IDENTITIES_API}`);
  console.log(`• Events URL      : ${EVENTS_API}`);
  console.log(`• Environment Key : ${ENV_KEY.slice(0, 6)}...${ENV_KEY.slice(-4)}`);
  console.log("--------------------------------------------------------------------------------");

  const userIds = Array.from({ length: TOTAL_USERS }, (_, idx) => {
    const num = String(idx + 1).padStart(3, "0");
    return `sim_user_${num}`;
  });

  // 1. Evaluate all 200 identities against Flagsmith Cloud in parallel chunks
  const evaluatedUsers = [];
  for (let i = 0; i < userIds.length; i += CONCURRENCY) {
    const slice = userIds.slice(i, i + CONCURRENCY);
    const results = await Promise.all(slice.map((id) => fetchIdentityFlag(id)));
    evaluatedUsers.push(...results);
    process.stdout.write(`\rEvaluated identities on Flagsmith Cloud: ${evaluatedUsers.length}/${TOTAL_USERS}`);
  }
  console.log("\n--------------------------------------------------------------------------------");

  // 2. Apply strict eligibility & simulate post-exposure behavior
  const stats = {
    totalUsers: TOTAL_USERS,
    control: {
      assigned: 0,
      excludedPreReminderDone: 0,
      excludedBlankNote: 0,
      eligibleExposures: 0,
      completed: 0,
      dismissed: 0,
      noAction: 0,
    },
    notes: {
      assigned: 0,
      excludedPreReminderDone: 0,
      excludedBlankNote: 0,
      eligibleExposures: 0,
      completed: 0,
      dismissed: 0,
      noAction: 0,
    },
  };

  const allEvents = [];
  let detectedExperimentId = null;

  for (let i = 0; i < evaluatedUsers.length; i++) {
    const u = evaluatedUsers[i];
    if (u.experimentId != null) {
      detectedExperimentId = u.experimentId;
    }

    const isNotes = u.uiVariant === "notes-reminder";
    const bucket = isNotes ? stats.notes : stats.control;
    bucket.assigned++;

    // Rule 1: ~10% of all users mark the task done BEFORE the 30-min reminder triggers
    if (rand() < 0.10) {
      bucket.excludedPreReminderDone++;
      continue;
    }

    // Rule 2: In notes-reminder, ~15% of users leave the task note blank -> excluded from experiment
    if (isNotes && rand() < 0.15) {
      bucket.excludedBlankNote++;
      continue;
    }

    // User is experiment-eligible! Record $flag_exposure when the 30-min reminder triggers
    bucket.eligibleExposures++;
    const baseTs = Date.now() - (TOTAL_USERS - i) * 1200;

    allEvents.push(
      buildExposureEvent(u.identifier, u.exposureVariantKey, u.experimentId, baseTs)
    );

    // Rule 3: Post-exposure behavior
    const outcomeRoll = rand();
    const sampleServices = [
      { service: "Gemini", quota: "5-hour quota" },
      { service: "Claude", quota: "5-hour quota" },
      { service: "ChatGPT Plus", quota: "3-hour quota" },
      { service: "Antigravity", quota: "Weekly quota" },
    ];
    const picked = sampleServices[i % sampleServices.length];

    if (!isNotes) {
      // Control (normal-reminder): ~24% cycle_task_completed, ~50% reminder_dismissed, ~26% no action
      if (outcomeRoll < 0.24) {
        bucket.completed++;
        allEvents.push(
          buildCustomEvent("cycle_task_completed", u.identifier, picked, baseTs + 400)
        );
      } else if (outcomeRoll < 0.24 + 0.50) {
        bucket.dismissed++;
        allEvents.push(
          buildCustomEvent("reminder_dismissed", u.identifier, picked, baseTs + 400)
        );
      } else {
        bucket.noAction++;
      }
    } else {
      // Variant (notes-reminder): ~48% cycle_task_completed, ~18% reminder_dismissed, ~34% no action
      if (outcomeRoll < 0.48) {
        bucket.completed++;
        allEvents.push(
          buildCustomEvent("cycle_task_completed", u.identifier, picked, baseTs + 400)
        );
      } else if (outcomeRoll < 0.48 + 0.18) {
        bucket.dismissed++;
        allEvents.push(
          buildCustomEvent("reminder_dismissed", u.identifier, picked, baseTs + 400)
        );
      } else {
        bucket.noAction++;
      }
    }
  }

  // 3. Flush events in batches to https://events.api.flagsmith.com/v1/events
  let totalAccepted = 0;
  let totalRejected = 0;
  const batchStatuses = [];

  for (let i = 0; i < allEvents.length; i += BATCH_SIZE) {
    const batch = allEvents.slice(i, i + BATCH_SIZE);
    const res = await postEventBatch(batch);
    let acceptedCount = 0;
    let rejectedCount = 0;
    try {
      const parsed = JSON.parse(res.bodyText);
      acceptedCount = Number(parsed.accepted ?? 0);
      rejectedCount = Array.isArray(parsed.rejected) ? parsed.rejected.length : 0;
    } catch (_) {
      // fallback if non-JSON
    }
    totalAccepted += acceptedCount;
    totalRejected += rejectedCount;
    batchStatuses.push(`Batch ${Math.floor(i / BATCH_SIZE) + 1}: HTTP ${res.status} ${res.bodyText}`);
  }

  // 4. Print clean summary table
  const pct = (num, den) => (den > 0 ? `${((num / den) * 100).toFixed(1)}%` : "0.0%");

  console.log(`Detected Experiment ID : ${detectedExperimentId ?? "N/A"}`);
  console.log(`Total Queued Events    : ${allEvents.length} (Accepted: ${totalAccepted}, Rejected: ${totalRejected})`);
  batchStatuses.forEach((line) => console.log(`  → ${line}`));
  console.log("--------------------------------------------------------------------------------");

  const summaryRows = [
    {
      Variant: "Control (normal-reminder)",
      "Assigned Users": stats.control.assigned,
      "Excluded (Pre-Done)": stats.control.excludedPreReminderDone,
      "Excluded (Blank Note)": stats.control.excludedBlankNote,
      "Eligible Exposures ($flag_exposure)": stats.control.eligibleExposures,
      "Conversions (cycle_task_completed)": `${stats.control.completed} (${pct(stats.control.completed, stats.control.eligibleExposures)})`,
      "Dismissals (reminder_dismissed)": `${stats.control.dismissed} (${pct(stats.control.dismissed, stats.control.eligibleExposures)})`,
      "Ignored / No Action": `${stats.control.noAction} (${pct(stats.control.noAction, stats.control.eligibleExposures)})`,
    },
    {
      Variant: "Variant (notes-reminder)",
      "Assigned Users": stats.notes.assigned,
      "Excluded (Pre-Done)": stats.notes.excludedPreReminderDone,
      "Excluded (Blank Note)": stats.notes.excludedBlankNote,
      "Eligible Exposures ($flag_exposure)": stats.notes.eligibleExposures,
      "Conversions (cycle_task_completed)": `${stats.notes.completed} (${pct(stats.notes.completed, stats.notes.eligibleExposures)})`,
      "Dismissals (reminder_dismissed)": `${stats.notes.dismissed} (${pct(stats.notes.dismissed, stats.notes.eligibleExposures)})`,
      "Ignored / No Action": `${stats.notes.noAction} (${pct(stats.notes.noAction, stats.notes.eligibleExposures)})`,
    },
    {
      Variant: "TOTAL",
      "Assigned Users": stats.control.assigned + stats.notes.assigned,
      "Excluded (Pre-Done)": stats.control.excludedPreReminderDone + stats.notes.excludedPreReminderDone,
      "Excluded (Blank Note)": stats.control.excludedBlankNote + stats.notes.excludedBlankNote,
      "Eligible Exposures ($flag_exposure)": stats.control.eligibleExposures + stats.notes.eligibleExposures,
      "Conversions (cycle_task_completed)": `${stats.control.completed + stats.notes.completed}`,
      "Dismissals (reminder_dismissed)": `${stats.control.dismissed + stats.notes.dismissed}`,
      "Ignored / No Action": `${stats.control.noAction + stats.notes.noAction}`,
    },
  ];

  console.table(summaryRows);
  console.log("================================================================================");
}

runSimulation().catch((err) => {
  console.error("Simulation failed:", err);
  process.exit(1);
});
