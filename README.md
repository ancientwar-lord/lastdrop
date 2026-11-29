
# LastDrop — Context-Aware AI Quota Reminders

**LastDrop** is an Android app built with Kotlin, Jetpack Compose, and Room DB that tracks rolling AI subscription quota cycles (5-hour, daily, and weekly) across services like Google AI Pro, Google Cloud Max, Claude, and Antigravity.

It sends a reminder 30 minutes before quota reset so users can utilize their remaining credits instead of losing them when the cycle expires.

🎥 **[Watch the Demo Video](https://www.google.com/search?q=https://https://www.youtube.com/watch?v=212zYXLvJBI)**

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
git clone https://github.com/ancientwar-lord/lastdrop.git
cd lastdrop

export FLAGSMITH_ENV_KEY="your_flagsmith_client_side_environment_key"

./gradlew assembleDebug
```

### Optional: Run 200-User Simulation

```bash
FLAGSMITH_ENV_KEY="your_flagsmith_client_side_environment_key" node scripts/simulate_traffic.mjs
```

---
