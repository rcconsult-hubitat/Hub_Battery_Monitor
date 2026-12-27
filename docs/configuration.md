[← Back to Overview](../README.md) · [Main Dashboard](main-page.md) · [Multi-Device Compare](compare-page.md) · **Configuration & Alerts**

---

# Configuration, Boundaries & Notification Templates — Hub Battery Monitor

Click **Configure** (either on the **Monitored batteries** KPI card or via the top-right gear icon) to customize battery thresholds, replacement detection, drain-rate classification, history graphing, push notifications, device exclusions, OAuth security, and logging.

![Configuration Page Overview](images/configuration-overview.png)

## Navigation & Live Summary Badges

- **UI2 Blue Back Arrow (`←`) & `Done` Button**: Click the blue left arrow in the top Hubitat toolbar or **Done** at the bottom-right to save changes and return to the [Main Battery Dashboard](main-page.md).
- **6 Collapsible Accordions with Live Summary Pills**: Every section starts cleanly collapsed and displays a live summary pill on the right (for example, `Low <= 25% · Crit <= 10% · Stale > 24h · New 3d · Fast >= 2%/wk · Drain >= 0.25%/wk`) so you can verify your active settings without expanding a single panel.

---

## 1. Status and Trend Boundaries

Expanding **Status and Trend Boundaries** reveals two sub-cards with live visual band previews that update immediately as you edit values.

![Status and Trend Boundaries Configuration](images/configuration-boundaries.png)

### Status & Replacement Boundaries
Controls how every sensor's **Status** pill (`OK`, `Low`, `Critical`, `Stale / Offline`, and `· New`) is classified:

| Setting | Range | Default | Purpose |
| :--- | :--- | :--- | :--- |
| **Low Battery Threshold (`%`)** | `5` – `90` | `25` | Devices at or below this percentage (and above Critical) are marked **Low**; percentages above this threshold are **OK**. |
| **Critical Battery Threshold (`%`)** | `1` – `50` *(below Low)* | `10` | Devices at or below this percentage are marked **Critical** and can trigger an **Immediate Critical Battery Alert**. |
| **Stale / Offline Activity Threshold (Hours)** | `1` – `720` | `24` | Flags devices with no real physical or battery check-in within this window as **Stale / Offline** (drivers reporting `healthStatus: offline` are flagged immediately). |
| **Recently Replaced (`'· New'`) Status Mark Duration (Days)** | `0` – `30` | `3` | Appends `· New` (with a swap-details hover card) to the Status pill for this many days after a battery replacement is detected. Set to `0` to disable `· New`. |
| **Standard Battery Replacement Detection Jump (`+%`)** | `5` – `80` | `20` | Minimum upward percentage jump from any battery level (including 2-step wake-up jumps) treated as a fresh battery swap—resetting the current battery cycle and Critical alert latch. |
| **Low-Voltage / NiMH Replacement Detection Jump (`+%` when starting `<= 15%`)** | `3` – `50` | `8` | Lower upward jump threshold when a depleted sensor starts at `<= 15%`, ensuring `1.2V` rechargeable NiMH cells (which often top out below `100%` in `1.5V` alkaline curves) are reliably recognized as replaced. |

At the bottom of this sub-card, the **Active Status & Replacement Bands** preview card displays your exact computed percentage and hour ranges alongside live pill previews.

### Trend & Drain Rate Boundaries
Controls the discharge unit and thresholds used to classify **Trend** pills (`Fast Drain`, `Draining`, `Stable`, and `Collecting`):

| Setting | Options / Range | Default | Purpose |
| :--- | :--- | :--- | :--- |
| **Drain Rate Display Unit** | `Per Day (%/day)`, `Per Week (%/week)`, `Per Month (%/month)` | `Per Week (%/week)` | Selects the discharge unit shown across the main table and Compare view. |
| **Fast Drain Minimum Rate** | `0.1` – `100` `%/week` | `2.0` `%/week` | Minimum weekly discharge speed classified as **Fast Drain** (live equivalents in `%/day`, `%/week`, and `%/month` appear in the preview card below). |
| **Draining Minimum Rate** | `0.05` – `99` `%/week` *(below Fast Drain)* | `0.25` `%/week` | Minimum weekly discharge speed classified as **Draining**; any device discharging slower than this boundary is classified as **Stable**. |
| **Collecting Minimum Warm-Up Days** | `2` – `14` | `3` | Minimum distinct days recorded in the current battery cycle before computing a drain rate (displays **Collecting** during warm-up). |

At the bottom of this sub-card, the **Active Trend Classification Bands** preview card shows the exact `Fast Drain`, `Draining`, `Stable`, and `Collecting` cutoffs across your chosen unit (with cross-unit equivalents).

---

## 2. Battery History and Graphing

Configures local history retention and default chart rendering across single-device modals, the [Compare page](compare-page.md), and generated dashboard URLs:

- **Battery History Retention (Days — `1` to `3650`)**: Defaults to **`365` days (1 year)** and supports up to **10 years (`3650` days)**. History is stored locally in Hubitat File Manager (`rc_battery_monitor_history.json.gz`, capped cleanly per device in memory and preserved across app updates/reinstalls) and backfills automatically on first install from Hubitat device event logs plus any existing `Hub Device Graphing` (`rc_device_metrics_*`) archives.
- **Graph Curve and Smoothing** *(raw stored readings are never altered)*:
  - **Smooth (Exact Values — Default)**: Clean monotone cubic curve through exact recorded percentages.
  - **Filtered Smooth (Coin-Cell Bounce Filter)**: Applies a non-destructive median + two-pass box filter to visually smooth temporary temperature-induced voltage bounce on lithium coin cells while keeping the latest reading exact.
  - **Stepped (Exact Event Holds)**: Holds each reported percentage horizontally until the next battery event arrives.
- **Y-Axis Scaling**:
  - **Adjusted Range (`±10%`, clamped `0–100%` — Default)**: Automatically frames the vertical axis `10%` above and below the plotted series (minimum `20%` span, clamped within `0–100%`) so gradual discharge slopes are easy to read.
  - **Full Range (`0–100%`)**: Fixes the vertical axis from `0%` to `100%` on every chart.

---

## 3. Notifications and Alerts

Delivers customizable push notifications to one or more Hubitat `capability.notification` devices (such as the Hubitat mobile app, Pushover, or Twilio drivers).

### Notification Devices
Use the searchable **Notification Devices** picker at the top of the accordion to toggle one or more notification recipients. The test buttons below enable automatically as soon as at least one device is selected.

### Scheduled Summary Notification
Sends a recurring digest of devices needing attention on your schedule:
- **Enable Scheduled Summary Notification**: Turns recurring digests on or off (default `Off`).
- **Scheduled Summary Frequency & Time**: Choose **Daily** (default), **Every 2 Days**, or **Weekly (Mondays)**, and pick any delivery hour from `00:00` to `23:00` (default `08:00`).
- **Include Stale / Offline Devices in Scheduled Summary**: Includes silent/offline devices alongside Low and Critical batteries (default `On`).
- **Do Not Send Notification When All Devices Are Healthy**: Enabled (`On`) by default so your phone stays quiet when every monitored battery is healthy. Turn this `Off` if you prefer receiving an all-clear status report on schedule.
- **Interactive Template Builder & `Send Test Summary`**: Customize **Summary Title** and **Summary Main Section** independently—click quick status-icon chips or `{variable}` tokens to insert them at the cursor, verify the **Live Preview** box immediately, and click **Send Test Summary** to deliver a real test push notification right away.

### Immediate Critical Battery Alert
Sends an instant push notification the moment a monitored battery drops to or below your **Critical Battery Threshold**:
- **Enable Immediate Critical Battery Alert**: Turns instant alerts on or off (default `Off`).
- **Per-Device Deduplication**: Each Critical device alerts **once** and latches until its battery recovers above Critical or a replacement jump is detected, preventing repeated spam from chatty sensors.
- **Interactive Template Builder & `Send Test Critical Alert`**: Customize **Alert Title** and **Alert Main Section** with status icons and `{variables}`, inspect the **Live Preview**, and click **Send Test Critical Alert** to test delivery using a sample device.

### Supported Template `{variables}`

| Scheduled Summary `{variables}` | Immediate Critical Alert `{variables}` |
| :--- | :--- |
| `{status_icon}`, `{critical_icon}`, `{low_icon}`, `{stale_icon}`, `{ok_icon}` | `{status_icon}`, `{critical_icon}`, `{low_icon}`, `{stale_icon}`, `{ok_icon}` |
| `{attention_count}`, `{attention_list}` | `{device_name}`, `{room}`, `{driver}` |
| `{critical_count}`, `{critical_list}`, `{critical_threshold}` | `{battery}`, `{critical_threshold}`, `{low_threshold}` |
| `{low_count}`, `{low_list}`, `{low_threshold}` | `{last_activity}` |
| `{stale_count}`, `{stale_list}`, `{stale_hours}` | `{date}`, `{time}` |
| `{healthy_count}`, `{total_count}`, `{date}`, `{time}` | *(Clean device names without internal `#ID` suffixes for readable mobile pushes)* |

---

## 4. Excluded Battery Devices (Optional)

All `capability.battery` devices on your hub are monitored automatically, including sensors paired in the future. Use this section when you want to omit spare, seasonal, or mains-backed backup-battery devices:

- **Automatically exclude disabled Hubitat devices**: Enabled (`On`) by default—any device marked *Disabled* in Hubitat's **Devices** list is skipped automatically from KPI counts, tables, and alerts.
- **Excluded Battery Devices Picker & 1-Click Filtered Bulk Actions**: Search by device name, `#DeviceID`, or room and toggle individual devices, or use **Exclude All / Exclude Filtered (N)** and **Include All / Include Filtered (N)** to exclude or restore all matching devices in one click (updating both the inner picker pill and outer accordion summary badge live). Whenever duplicate device names exist on the hub, a clickable `(#DeviceID)` link appears next to each row to open that Hubitat device page directly in a new tab.

---

## 5. Security & OAuth Token

- Displays `OAuth Active` when your app OAuth token is provisioned.
- **Regenerate OAuth Token**: Immediately rotates both the OAuth `access_token` (used by `/fullscreen`, `/svg`, `/compare`, and read APIs) and the internal write `editor_key` (required on all state-mutating POST endpoints). Note that regenerating the token invalidates any previously copied dashboard `/fullscreen` or `/svg` embed URLs until updated with the new `<YOUR_TOKEN>`.

---

## 6. Logging

- **Enable Info Logging** *(Default: `On`)*: Logs concise operational summaries to Hubitat Logs (such as scheduled summaries sent, immediate critical alerts triggered, and history sync completions), formatted with `[Hub Battery Monitor #<appId>]` and `'Device Name' (#<deviceId>)` while redacting all tokens and credentials.
- **Enable Debug Logging** *(Default: `Off`)*: Enables verbose diagnostic logging for troubleshooting and **automatically turns itself off after 30 minutes** to keep hub logs clean.

---

[← Back to Overview](../README.md) · [Main Dashboard](main-page.md) · [Multi-Device Compare](compare-page.md) · **Configuration & Alerts**
