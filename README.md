
# LastDrop — Context-Aware AI Quota Reminders

**LastDrop** is an Android app built with Kotlin, Jetpack Compose, and Room DB that tracks rolling AI subscription quota cycles (5-hour, daily, and weekly) across services like Google AI Pro, Google Cloud Max, Claude, and Antigravity.

It sends a reminder 30 minutes before quota reset so users can utilize their remaining credits instead of losing them when the cycle expires.

🎥 **[Watch the Demo Video](https://www.google.com/search?q=https://www.youtube.com/watch?v=uBrYPHc58zM)**

---

## Experiment & Hypothesis

- **Feature Flag:** `reminder_type`
- **Experiment:** Multivariate, 100% rollout, 50/50 split.
- **Control (`normal-reminder`):** Clean quota card without note input + generic 30-minute notification.
- **Variant (`notes-reminder`):** Per-cycle task note input + personalized notification displaying the user's note.

**Primary Metric:** `cycle_task_completed` (Occurrence — Increase)

**Guardrail Metric:** `reminder_dismissed` (Occurrence — Decrease)

**Hypothesis:** Showing the user's own cycle note inside the 30-minute expiry reminder will increase task completion by at least 15% and reduce dismissals within 4 days.

---

## Strict Exposure Hygiene

- **No Launch Noise:** App launch and Simulate New User only call `fetchFlag()` for UI state. `$flag_exposure` is never fired on startup or when a cycle is already marked Done.
- **Eligibility Rule:** Control users enroll when an incomplete quota's reminder triggers. Variant users enroll only when the reminder triggers while incomplete and `userNote` is non-blank.
- **Blank Notes:** Blank notes show a fallback alert for UX but do not trigger experiment events.
- **Exposure:** Eligible reminder views fire `$flag_exposure` with `experiment_id`.
- **Conversion:** Mark Task Done fires `cycle_task_completed`.
- **Guardrail:** Dismiss or swipe-to-dismiss fires `reminder_dismissed`. Ignoring the reminder also counts as non-conversion.

---

## How Flagsmith & Android Work Together

### FlagsmithExperimentManager.kt
- Stores a persistent anonymous UUID using SharedPreferences.
- Fetches `reminder_type` from Flagsmith Cloud.
- Records explicit `$flag_exposure` events.
- Immediately flushes events to `https://events.api.flagsmith.com/v1/events`.
- HTTP 202 response verified.

### Android Background Architecture

**MainViewModel.kt, ReminderNotificationHelper.kt & ReminderBroadcastReceiver.kt**

- Tracks live quota cycle timers.
- Schedules background alerts using AlarmManager.
- Reschedules reminders after device reboot using `ACTION_BOOT_COMPLETED`.
- Posts high-priority notifications.
- Uses `goAsync()` to safely flush experiment events.

### DashboardScreen.kt & Subscriptions Tab

- Switch between services such as Google AI Pro and Google Cloud Max.
- Manage quota cycle timers.
- Enter per-cycle task notes.
- Test experiments using Simulate New User and Test Alert.

---

## Experiment Results

**175 Enrolled Users**

We verified live event ingestion from the Android app and ran a 200-user traffic simulation using `scripts/simulate_traffic.mjs`, following the same eligibility rules.

25 users were excluded, leaving 175 enrolled users.

| Variant | Enrolled | Task Completion | Lift vs. Control | Chance to Be Best |
|---|---:|---:|---:|---:|
| Control (`normal-reminder`) | 101 | 22.8% | Baseline | — |
| Variant (`notes-reminder`) | 74 | 59.5% | +161.1% | >99% |

**Key Finding:** The personalized reminder variant achieved 59.5% task completion compared to 22.8% for the control group.

The winning variant can be rolled out to 100% of users directly through Flagsmith Cloud without an APK redeployment.

---

## Run Locally

```bash
git clone https://github.com/YOUR_USERNAME/lastdrop.git
cd lastdrop

export FLAGSMITH_ENV_KEY="your_flagsmith_client_side_environment_key"

./gradlew assembleDebug
```

### Optional: Run 200-User Simulation

```bash
FLAGSMITH_ENV_KEY="your_flagsmith_client_side_environment_key" node scripts/simulate_traffic.mjs
```

---

# Demo Pitch (English)

Hi everyone!

Many of us pay for subscriptions like Google AI Pro and Google Cloud Max that bundle multiple services with strict 5-hour, daily, and weekly quota resets.

Tracking all those cycles is difficult, so paid credits often go unused before reset.

To solve this, I built **LastDrop**, an Android app that tracks active AI quota cycles and triggers a high-priority system notification 30 minutes before reset, helping users make full use of their subscription credits.

Instead of guessing, I used **Flagsmith Experimentation** with a 50/50 split behind the `reminder_type` flag.

We compare two experiences:

- **Control (`normal-reminder`):** A generic reminder.
- **Variant (`notes-reminder`):** Users can attach a task note, which appears in their personalized reminder.

In production, `AlarmManager` automatically triggers notifications 30 minutes before reset. For this live demo, I added Simulate New User and Test Alert buttons.

When I trigger the Control alert and tap Dismiss, `reminder_dismissed` is sent to Flagsmith as a guardrail metric to check whether users are getting irritated by the reminder.

When I simulate a new user assigned to `notes-reminder`, enter a note, trigger the alert, and tap Mark Task Done, `cycle_task_completed` is sent to Flagsmith.

To maintain clean experiment data, we never fire `$flag_exposure` on app launch. We also exclude users who complete their tasks before the reminder and variant users with blank notes.

Only eligible reminder views enroll users. Mark Task Done counts as a conversion, while Dismiss or no action counts as a non-conversion.

Across 200 simulated users, 25 were excluded and 175 were enrolled.

The Control achieved **22.8% completion**, while `notes-reminder` reached **59.5%**, representing a **+161.1% lift** with over **99% win probability**.

Now, we can roll out the winning variant to 100% of users directly through Flagsmith without redeploying the APK.

Thank you!

---

# Submission Q&A

### 1. Project Title
LastDrop — Context-Aware AI Quota Reminders

### 2. Track
Track 1: Test Something Real

### 3. What did you build, and what problem does it solve?

Paid AI subscriptions like Google AI Pro and Google Cloud Max bundle multiple services with rolling 5-hour, daily, and weekly quotas.

These quotas are difficult to track, resulting in wasted paid credits when users forget to utilize them before reset.

LastDrop is an Android application built using Kotlin, Jetpack Compose, and Room DB.

It includes:

- Dashboard and Subscriptions tabs.
- Active quota cycle tracking.
- Service activation and quota configuration.
- AlarmManager-based 30-minute pre-reset notifications.
- Flagsmith A/B experimentation comparing generic and personalized reminders.
- Simulate New User and Test Alert controls.

### 4. Which parts of Flagsmith did you use?

- Flagsmith Cloud (`lastdrop` / `Development`).
- Multivariate feature flag: `reminder_type`.
- Control: `normal-reminder`.
- Variant: `notes-reminder`.
- 50/50 experiment split.
- Bayesian experiment results.
- Primary metric: `cycle_task_completed` (increase).
- Guardrail metric: `reminder_dismissed` (decrease).
- Persistent anonymous UUIDs using SharedPreferences.
- Explicit `$flag_exposure` tracking with `experiment_id`.
- Immediate event flushing to `https://events.api.flagsmith.com/v1/events`.
- Verified HTTP 202 response.

### 5. [Track 1] Walk us through your experiment.

**Hypothesis:**

Showing the user's own cycle note inside the 30-minute expiry reminder will increase task completion by at least 15% and reduce dismissals within 4 days.

**Variants & Split:**

A multivariate feature flag, `reminder_type`, with 100% rollout and a 50/50 split per anonymous user UUID.

- Control (`normal-reminder`): No note input and generic notification.
- Variant (`notes-reminder`): Per-cycle task note input and personalized notification displaying the note.

**Metrics & Events:**

- `$flag_exposure`: Fires only when an eligible 30-minute reminder is displayed.
- `cycle_task_completed`: Fires when the user taps Mark Task Done (conversion).
- `reminder_dismissed`: Fires on Dismiss or swipe-to-dismiss (guardrail).
- Ignoring the reminder counts as non-conversion.

Exposure is never recorded on app launch, for tasks completed before the reminder, or for variant users with blank notes.

Events are flushed to the Flagsmith Events API, with HTTP 202 verified.

**Results:**

After live app testing and a 200-user simulation following the same eligibility rules:

- 25 users excluded.
- 175 users enrolled.
- 101 Control users.
- 74 Variant users.
- Control completion: 22.8%.
- Variant completion: 59.5%.
- Lift: +161.1%.
- Chance to be best: >99%.

The winning variant can be rolled out to 100% of users through Flagsmith without an APK redeployment.

### 6. What did you like about Flagsmith, and what would you improve?

This was my first A/B experimentation project, and I really liked the Flagsmith developer documentation and overall developer experience.

I didn't run into any major issues. I learned a lot about feature flags, experimentation, event tracking, and how to validate product decisions using real user behavior.
