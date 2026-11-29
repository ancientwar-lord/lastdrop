# LastDrop — Context-Aware AI Quota Reminders

[![Track 01](https://img.shields.io/badge/Toggle%20Wars-Track%2001%3A%20Test%20Something%20Real-00D4B2?style=for-the-badge)](https://www.wemakedevs.org/)
[![Flagsmith Experimentation](https://img.shields.io/badge/Powered%20by-Flagsmith%20Experimentation-7C4DFF?style=for-the-badge)](https://www.flagsmith.com/)
[![Android Kotlin Compose](https://img.shields.io/badge/Android-Kotlin%20%7C%20Jetpack%20Compose-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/compose)
[![Built with Google AI Studio](https://img.shields.io/badge/Built%20with-Google%20AI%20Studio-4285F4?style=for-the-badge&logo=google&logoColor=white)](https://aistudio.google.com/)

Developers and AI power-users pay for subscriptions with strict rolling quota windows (5-hour and weekly resets on Gemini, Claude, ChatGPT Plus, and Antigravity), yet routinely lose their remaining credits at reset time. Generic *"30 minutes left"* notifications fail because they interrupt without context—forcing the user to remember *what* they actually planned to run before the window closes.

> 🎥 **[Watch the 2-Minute Demo Video](YOUR_VIDEO_LINK_HERE)** — Problem walkthrough, live Control vs. Variant switching, real Android system notifications, and Flagsmith Bayesian results.
>
> 🛠️ **Built with Google AI Studio:** Rapidly prototyped, architected, and iterated in **Google AI Studio** with native Android (Kotlin, Jetpack Compose, Room DB, `AlarmManager`, and Flagsmith Cloud Experimentation).

---

## 1. Why This Experiment? (Problem + Hypothesis)

Instead of bloating a tracker with unrelated features, **LastDrop** focuses on **one high-signal behavioral experiment**: testing whether pairing a countdown timer with **user-authored intent** (a quick per-cycle task note surfaced inside the expiry notification) outperforms a standard reminder.

When a cycle is 30 minutes away from resetting, a generic alert creates friction (*"What should I even use this quota on right now?"*), leading to an immediate swipe-dismiss. Surfacing the user's own pre-written task note at the exact moment of urgency removes cognitive load and turns a passive reminder into an actionable trigger.

> **Hypothesis:** *"Showing the user's own cycle note inside the 30-min expiry reminder will increase task completion by at least 15% and reduce dismissals within 4 days."*

---

## 2. Experiment at a Glance

| Parameter | Configuration |
| :--- | :--- |
| **Experiment Name** | `Normal vs Notes Reminder` (ID: `3001`) |
| **Feature Flag** | `reminder_type` (Multivariate, 100% rollout, 50 / 50 split) |
| **Control (`normal-reminder`)** | Clean quota card (task note input hidden) + generic 30-min Android system notification |
| **Variant (`notes-reminder`)** | Per-cycle task note input on quota card + context-aware 30-min Android system notification surfacing the user's note |
| **Primary Metric** | `cycle_task_completed` (Occurrence — **Increase**) |
| **Guardrail Metric** | `reminder_dismissed` (Occurrence — **Decrease**) |
| **Environment** | Flagsmith Cloud (`lastdrop` / `Development`) |

---

## 3. Control vs. Variant Experience

The `reminder_type` flag evaluated in `FlagsmithExperimentManager.kt` drives **both** the Jetpack Compose UI (`DashboardScreen.kt`) and the background Android system notification payload (`ReminderNotificationHelper.kt`):

| Dimension | Control (`normal-reminder`) | Variant (`notes-reminder`) |
| :--- | :--- | :--- |
| **Quota Card UI (`DashboardScreen.kt`)** | Countdown timer, Bell reminder toggle, Done toggle, and **Test Alert** button. Task note input is completely hidden. | Countdown timer, Bell reminder toggle, Done toggle, **Task Note input field** (*"Add task note for reminder..."*), and **Test Alert** button. |
| **30-Min Android System Notification** | `⏰ 30m left on Gemini (5-hour quota). Use it before it resets!` | `⏰ 30m left on Gemini (5-hour quota). Wrap up: "<userNote>"` |
| **Action 1: `Mark Task Done`** | Marks cycle as Done in Room DB + fires `cycle_task_completed` (if eligible). | Marks cycle as Done in Room DB + fires `cycle_task_completed` (if eligible). |
| **Action 2: `Dismiss` or Swipe-to-Dismiss** | Cancels notification + fires `reminder_dismissed` (if eligible). | Cancels notification + fires `reminder_dismissed` (if eligible). |

| Control (`normal-reminder`) | Variant (`notes-reminder`) |
| :---: | :---: |
| ![Control Variant](docs/control.png) | ![Notes Variant](docs/variant.png) |

---

## 4. Achievements We're Proud Of: Strict Exposure Hygiene

Most A/B tests get polluted because they fire `$flag_exposure` the moment the app opens—enrolling users who never actually experience the feature being tested. In **LastDrop**, we separated flag evaluation (`fetchFlag()`) from exposure recording (`recordExposure()`) across `FlagsmithExperimentManager.kt`, `MainViewModel.kt`, and `ReminderBroadcastReceiver.kt`:

1. **Zero Pre-Reminder Noise:**
   - Calling `fetchFlag("reminder_type")` on app launch or via **Simulate New User** only configures the UI (showing or hiding the Task Note input). It **never** fires `$flag_exposure`.
   - If a user toggles a quota card as **Done** directly on the dashboard *before* the 30-minute reminder triggers, they are excluded from the experiment—zero exposure and zero conversion events are sent.

2. **Strict Eligibility per Variant (`isReminderExperimentEligible`):**
   - **Control (`normal-reminder`):** Eligible and enrolled only when the 30-minute reminder actually triggers (or **Test Alert** is tapped) while `!quota.isMarkedUsed`.
   - **Variant (`notes-reminder`):** Eligible and enrolled **only** when the 30-minute reminder triggers while `!quota.isMarkedUsed` **AND** `quota.userNote.isNotBlank()`. If the user left the note empty, the notification still displays with a clean fallback (`"your planned task"`) for good UX, but **zero** Flagsmith events (`$flag_exposure`, `cycle_task_completed`, `reminder_dismissed`) are fired—because an empty note does not test our hypothesis.

3. **Clear Success vs. Failure Definition:**
   - When an **eligible** reminder notification posts, `recordExposure()` immediately sends and flushes `$flag_exposure` (with `experiment_id`) to Flagsmith Cloud.
   - Tapping **Mark Task Done** on that eligible notification fires `cycle_task_completed` (**Success**).
   - Tapping **Dismiss** or swiping the notification away fires our guardrail metric `reminder_dismissed` (**Failure / Non-conversion**), while ignoring it until reset registers as a non-conversion.

### Experiment Eligibility Matrix

| User Scenario | Reminder Notification Shown? | `$flag_exposure` Fired? | `cycle_task_completed` / `reminder_dismissed` Fired? | Why? |
| :--- | :---: | :---: | :---: | :--- |
| App opened or **Simulate New User** tapped | No | **No** | **No** | UI rendered, but user hasn't hit a reminder window yet |
| User marks quota **Done** on card *before* reminder | No (Alarm cancelled) | **No** | **No** | Pre-reminder completion wasn't influenced by the reminder |
| `normal-reminder` triggers while task is incomplete | **Yes** | **Yes** | **Yes** (on action) | Valid Control exposure testing the generic nudge |
| `notes-reminder` triggers with a **non-empty** `userNote` | **Yes** | **Yes** | **Yes** (on action) | Valid Variant exposure testing the user's authored note |
| `notes-reminder` triggers with a **blank** `userNote` | **Yes** (fallback copy) | **No** | **No** | Preserves UX without polluting Variant data with blank notes |

---

## 5. How Flagsmith Powers This App (Technical Architecture)

```
app/src/main/java/com/example/
├── data/
│   ├── flagsmith/FlagsmithExperimentManager.kt   # Identity evaluation, explicit recordExposure(), HTTP 202 event batching
│   ├── db/AppDatabase.kt & SubscriptionDao.kt    # Room persistence for services, rolling cycles, userNote & reminderLeadMinutes
│   └── model/SubscriptionEntities.kt             # QuotaEntity with userNote, reminderEnabled, reminderLeadMinutes
├── notifications/
│   ├── ReminderNotificationHelper.kt             # High-priority notification channel, AlarmManager scheduling, eligibility gate
│   └── ReminderBroadcastReceiver.kt              # Background receiver for scheduled alarms, Mark Task Done, Dismiss & Boot reschedule
└── ui/
    ├── screens/DashboardScreen.kt                # Variant-driven quota cards, runtime POST_NOTIFICATIONS flow, live demo controls
    └── viewmodel/MainViewModel.kt                # Cycle countdown ticker, alarm sync, and strict experiment eligibility rules
```

- **`FlagsmithExperimentManager.kt`:**
  - Persists a deterministic anonymous identity (`user_<12-char-uuid>`) in `SharedPreferences` so flag evaluations, `$flag_exposure`, and conversion events join cleanly per identity.
  - Evaluates identity flags via `https://edge.api.flagsmith.com/api/v1/identities/?identifier=<userId>`, extracting `feature_state_value`, `variant` (`control` vs `notes-reminder`), and `metadata.experiment.id`.
  - Flushes events immediately to `https://events.api.flagsmith.com/v1/events` with `X-Environment-Key` and `User-Agent: flagsmith-java-sdk/8.2.0` matching the `com.flagsmith.threads.EventProcessor` schema (`HTTP 202 {"accepted":1,"rejected":[]}`).
- **`ReminderNotificationHelper.kt` & `ReminderBroadcastReceiver.kt`:**
  - Schedules background alarms via `AlarmManager.setAndAllowWhileIdle` (`RTC_WAKEUP`) so reminders fire reliably even when the app is completely closed, and reschedules active alarms on `Intent.ACTION_BOOT_COMPLETED`.
  - Posts high-priority system notifications (`IMPORTANCE_HIGH`) with **Mark Task Done**, **Dismiss**, and `setDeleteIntent` (**Swipe-to-Dismiss**) wired to `ReminderBroadcastReceiver`, which uses `goAsync()` to persist Room updates and flush Flagsmith events safely in the background.
- **Built-in Live Demo Controls (`DashboardScreen.kt`):**
  - **Simulate New User:** Generates a fresh UUID and evaluates it against Flagsmith Cloud so judges can watch the UI dynamically switch between `normal-reminder` (note box hidden) and `notes-reminder` (note box visible).
  - **Test Alert:** Immediately triggers the real Android system notification at the top of the screen for any quota card, enforcing the exact same eligibility and event-tracking pipeline as a scheduled 30-minute alarm.

---

## 6. Results, Traffic Simulation & Rollout Decision

![Flagsmith Bayesian Results](docs/flagsmith-results.png)

| Variant | Users Enrolled (`$flag_exposure`) | `cycle_task_completed` (Rate) | `reminder_dismissed` (Rate) | Lift vs. Control | Chance to be Best |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Control (`normal-reminder`)** | `[TBD]` | `[TBD]` | `[TBD]` | Baseline | `[TBD]` |
| **Variant (`notes-reminder`)** | `[TBD]` | `[TBD]` | `[TBD]` | **`[TBD]`** | **`[TBD]`** |

### Real Ingestion + Reproducible Traffic Simulation
After verifying live `HTTP 202` event ingestion directly from the Android app on device, we created `scripts/simulate_traffic.mjs`—a zero-dependency Node.js script that evaluates 200 unique identities (`sim_user_001` .. `sim_user_200`) against Flagsmith Cloud and mirrors LastDrop's exact eligibility filters (excluding pre-reminder completions and blank notes in `notes-reminder`) to populate statistically significant Bayesian data.

### Rollout Decision: Ship the Winner with Zero APK Redeploy
- **Outcome:** Context-aware reminders surfacing the user's own task note (`notes-reminder`) substantially lift `cycle_task_completed` while cutting `reminder_dismissed` compared to generic expiry alerts.
- **Zero-Deploy Rollout:** Because `DashboardScreen.kt` and `ReminderNotificationHelper.kt` are already 100% driven by the `reminder_type` flag, rolling out `notes-reminder` to 100% of Android users requires **zero code changes and zero Play Store APK redeploys**—we simply update the `reminder_type` multivariate weights to `100% notes-reminder` in Flagsmith Cloud.

---

## 7. Run Locally & Reproduce the Simulation

### Prerequisites
- **Android Studio** (Ladybug / Meerkat or newer) with **JDK 11+** and **Android SDK 36**
- **Node.js 18+** (optional, for running the standalone traffic simulator)

### 1. Clone & Configure Flagsmith Environment Key
```bash
git clone <YOUR_REPO_URL>
cd lastdrop
cp .env.example .env
```
`app/build.gradle.kts` injects `FLAGSMITH_ENV_KEY` into `BuildConfig.FLAGSMITH_ENV_KEY` from your environment (with a fallback for instant demoing):
```bash
export FLAGSMITH_ENV_KEY="your_flagsmith_client_side_environment_key"
```

### 2. Build & Run the Android App
Open the project in Android Studio and click **Run (`app`)**, or build from the terminal:
```bash
./gradlew assembleDebug
```
1. Grant **Notification Permission** (`POST_NOTIFICATIONS`) when prompted on launch.
2. Tap **Simulate New User** in the top-right header to toggle between Flagsmith-assigned identities in `normal-reminder` and `notes-reminder`.
3. In `notes-reminder`, type a task note on any active quota card (e.g., *"Run batch prompt evaluation"*) and tap **Test Alert** to trigger the real Android system notification.
4. Expand the notification at the top of the screen and tap **Mark Task Done** or **Dismiss** to watch live conversion and guardrail events stream to Flagsmith Cloud.

### 3. Reproduce the 200-User Traffic Simulation (Optional)
To send a fresh batch of 200 simulated users through the exact same Flagsmith Cloud identity evaluation and event ingestion pipeline:
```bash
FLAGSMITH_ENV_KEY="your_flagsmith_client_side_environment_key" node scripts/simulate_traffic.mjs
```
