[← Back to Overview](../README.md) · **Main Dashboard** · [Multi-Device Compare](compare-page.md) · [Configuration & Alerts](configuration.md)

---

# Main Battery Dashboard & History Modal — Hub Battery Monitor

The **Hub Battery Monitor** main page gives you a live, single-screen view of every battery-powered device on your Hubitat Elevation hub. New `capability.battery` sensors are discovered automatically with zero manual device selection, sorted alphabetically (`A–Z, æ, ø, å`) by default, and refreshed automatically every **60 seconds** while the page is open.

![Hub Battery Monitor Main Dashboard](images/main-page-overview.png)

---

## Top Bar & Quick Navigation

In the upper-right toolbar above the KPI cards, three quick-action buttons provide instant access to help, storage, and settings:

- **`?` (`Overview & Quick Guide`)**: Hover or click to pin an inline quick-reference guide covering automatic discovery, status/trend boundaries, table filtering, history graphs, and alert templates.
- **File Manager (`folder-tree` icon)**: Opens **Hubitat File Manager** in a new tab so you can inspect or back up your compressed local battery archive (`rc_battery_monitor_history.json.gz`).
- **`Configure` (gear icon)**: Opens the [Configuration & Alerts](configuration.md) page. You can also jump to **Configure** from the button inside the **Monitored batteries** KPI card, or jump straight to [Multi-Device Compare](compare-page.md) using the **Compare** button in the **Graph** column header.

---

## 1-Click KPI Filter Cards & Live Status Strip

Across the top of the dashboard, three KPI summary cards plus an inline **Configure** action give you four 1-click entry points into your battery fleet:

1. **Monitored batteries**: Displays your total monitored device count, active room count, and healthy device count (for example, `7 rooms · 22 healthy`). Click anywhere on this card to clear status filters and show **all** monitored battery devices, or click its **Configure** pill button to adjust thresholds and notifications.
2. **Low & critical**: Highlights the combined count of devices at or below your **Low** and **Critical** percentage thresholds (`0 critical · 2 low`), shifting its badge color automatically from green (all healthy) to amber (Low) or red (Critical). Click the card to filter the table immediately to batteries needing replacement; click it again to return to all devices.
3. **Stale / offline**: Tracks devices that have either stopped reporting real physical/battery activity beyond your configured **Stale / Offline** window (default `24h`) or reported `healthStatus: offline` through their driver. Click the card to isolate silent sensors before automations fail.

Directly beneath the KPI cards, a live status line summarizes your active rules at a glance—including Low/Critical/Stale thresholds, **Scheduled summary** cadence, **Immediate critical alert** state, and any excluded device count.

---

## Status Pills, `· New` Replacement Badges & `%` Expression Filters

Every row's **Status** column combines a dynamic battery level icon, classification label, and exact percentage inside one non-truncating pill:

| Status Pill | Default Condition | What It Means |
| :--- | :--- | :--- |
| **OK** (Green) | `> 25%` and active within `24h` | Healthy battery reporting within expected intervals. |
| **Low** (Amber) | `11% – 25%` | Battery is getting low; plan a replacement soon. |
| **Critical** (Red) | `<= 10%` | Battery requires prompt replacement (triggers Immediate Critical Alert if enabled). |
| **Stale / Offline** (Amber clock) | Silent `> 24h` or driver `offline` | No real physical or battery check-in within your stale window (synthetic driver health-check pings are ignored so dead sensors cannot masquerade as active). |
| **`· New` Badge** | Shown for `3` days after swap | Appended to the Status pill (for example, `OK · New`) whenever an upward battery replacement jump is detected (`>= +20%` standard, or `>= +8%` when starting `<= 15%` for low-voltage / rechargeable NiMH cells). **Hover or click** any `· New` pill to view a popup card with the exact replacement timestamp, detected jump (`3% → 25%`), and current level. |

### Filtering the Status Column
Use the **Status** header control to filter by preset categories (**All**, **Attention Needed**, **Low & Critical**, **Critical**, **Low**, **Stale / Offline**, **OK**, or **Recently Replaced**) or type a numeric percentage expression directly:
- **Comparisons**: `<=25`, `<15`, `>=80`, `>50`, `=100`, `!=100`
- **Ranges**: `30-60` (matches any battery between `30%` and `60%` inclusive)
- **Missing reports**: `n/a` (matches devices that have not yet reported a numeric battery percentage)

---

## Drain-Rate Trend Pills, Lifetime Estimates & Hover Breakdowns

The **Trend** column analyzes daily median battery readings across the current battery cycle so temporary coin-cell temperature dips or single noisy reports do not skew discharge rates. Rates are displayed in your chosen unit (`%/day`, `%/week` default, or `%/month`):

- **Fast Drain** (Red warning icon): Discharge rate meets or exceeds your Fast Drain threshold (default `>= 2.0%/week`), paired with a projected time to reach **Critical**.
- **Draining** (Amber downward arrow): Measurable steady discharge (default `0.25% – 2.0%/week`), paired with an estimated time remaining until **Critical** (for example, `↓ -0.8%/week ~11 months`).
- **Stable** (Green right arrow): Flat or negligible drop (`< 0.25%/week`), paired with a smart estimated remaining lifetime (for example, `→ Stable ~1.5 years`).
- **Collecting** (Gray clock): Shown during the initial warm-up period after pairing or a battery replacement until the sensor has recorded enough distinct days in the current battery cycle (default `3` days).

### 4-Tier `Stable` Lifetime & `few days` Critical Estimation
Many lithium coin-cell and AA/AAA sensors hold a flat percentage plateau for months before stepping down. Even when a battery reads **Stable**, Hub Battery Monitor estimates remaining time to Critical using a 4-tier empirical model (and shows the exact basis inside the hover card):
1. **Tier 1 — Full-Cycle Measured Slope**: Uses the long-horizon (`> 45d`) gentle discharge slope measured across the current battery cycle when available.
2. **Tier 2 — Learned Prior Battery Cycle**: Blends the completed discharge rate from the previous battery cycle on that exact device with the length of the current flat plateau.
3. **Tier 3 — Healthy Peer Baseline**: Applies Empirical Bayes shrinkage from healthy peers on your hub sharing the **exact same Hubitat driver** (or, if none exist, the same **device capability category**) combined with the current plateau duration.
4. **Tier 4 — Chemistry & Quantization Bound**: Uses a device-type chemistry baseline bounded by `1%` step-quantization plateau duration.

When a device is already **at or below your Critical threshold** (or at `<= 3%` / Fast Drain near empty), the Trend pill switches from "time to Critical" to remaining reserve before `0%`—displaying **`few days`** when urgent replacement is needed.

> **Tip:** Hover or click **any** Trend pill to open a detailed breakdown card showing current vs. Critical percentage, daily/weekly/monthly drain rates, estimated Critical calendar date, estimation basis, and the number of recorded readings in the current battery cycle.

---

## Table Columns, In-Header Filters, Sorting & Auto-Refresh

Click any column header (**Status**, **Trend**, **Device**, **Type**, **Room**, or **Last Activity**) to sort ascending or descending, or click **Reset** in the top-right corner of the **Battery Devices** card to clear all active filters and restore default alphabetical sorting:

- **Device Search, `#DeviceID` & Driver Filter**: Type in `Search...` to filter live by device name, `#DeviceID`, room, type, or driver, or pick a specific Hubitat driver from the **All Drivers** dropdown right beside it. Whenever two or more devices share the exact same display name, `(#DeviceID)` is appended automatically so identical Hub Mesh or component names remain distinct.
- **Type (Auto-Detected)**: Displays a read-only capability badge across **22** device categories (*Air Quality Sensor*, *Button / Remote*, *Carbon Monoxide Sensor*, *Contact Sensor*, *Fan*, *Garage Door*, *Illuminance Sensor*, *Light*, *Lock*, *Motion Sensor*, *Presence Sensor*, *Shade / Blind*, *Siren / Chime*, *Smoke Sensor*, *Sound / Glass Break Sensor*, *Switch / Outlet*, *Temperature Sensor*, *Thermostat*, *Valve*, *Vibration / Tilt Sensor*, *Water Leak Sensor*, and *Other*). Use **All Types** to inspect one sensor class at a time.
- **Room**: Displays each device's assigned Hubitat Room pill and filters by room via **All Rooms**.
- **Last Activity**: Shows clean, single-unit relative timestamps (`3 minutes ago`, `2 hours ago`, `5 days ago`, `2 weeks ago`) based on real device check-ins, with quick activity filters (`<= 1h`, `<= 6h`, `<= 24h`, `> 12h`, `> 24h`, and `Offline`).
- **Graph (30-Day Sparkline & History Trigger)**: Displays an inline **30-day sparkline** colored by device health alongside a dedicated chart button, with the **Compare** button in the column header.
- **1-Minute Auto-Refresh**: While the dashboard tab is visible in your browser, device readings, relative timestamps, KPI counts, and sparklines refresh automatically once per minute (pausing background network requests whenever the browser tab is hidden).

---

## Single-Device History Modal, Forecast & Embed URLs

Click any **Device name**, inline **30-day sparkline**, or row **Graph** button to open the interactive **Chart.js** battery history popup for that sensor.

![Single-Device Battery History Modal](images/main-page-history-modal.png)

### What You Can See and Do in the History Modal
- **Time Range Selector (Top-Left)**: Switch seamlessly between **Latest year** (default), **Latest month**, and **Latest week** (drawing from up to `10 years` of local compressed history).
- **Latest Trend Summary (Top-Right)**: Displays the device's `Latest trend` pill in `% / week` (plus estimated remaining lifetime) with full hover breakdown details.
- **Threshold Guides & Adjusted Y-Axis**: Dashed amber (**Low**) and red (**Critical**) horizontal reference lines frame the discharge curve. By default, **Adjusted Range (`±10%`, clamped `0–100%`)** zooms the Y-axis cleanly around the device's actual operating band so subtle drops and recovery jumps stand out clearly (switchable to **Full Range `0–100%`** in [Configuration](configuration.md)).
- **Green Battery-Swap Annotations**: Detected battery replacements are marked automatically on the timeline with vertical dashed green lines and labels (for example, `Replaced 3%→25%`).
- **Dashed Critical Forecast Trajectory**: Actively draining sensors above the Critical threshold project a dashed forward trajectory line showing the expected path toward your Critical `%` boundary.
- **Fullscreen and SVG Image URLs Drawer**: Expand **Fullscreen and SVG Image URLs** at the bottom of the modal to copy ready-to-embed OAuth URLs for Hubitat Dashboards, wall tablets, or external panels:
  - **SVG URL (Parameterized)** — lightweight vector chart served with `Cache-Control: no-store` and a live **60-second** auto-refresh wrapper (`http://hubitat.local/apps/api/<appId>/svg?devices=38&range=30d&curve=smooth&yScale=adjusted&thresholds=true&title=true&theme=auto&access_token=<YOUR_TOKEN>`).
  - **Fullscreen URL (Parameterized)** — interactive full-viewport Chart.js page (`http://hubitat.local/apps/api/<appId>/fullscreen?devices=38&range=30d&curve=smooth&yScale=adjusted&thresholds=true&title=true&theme=auto&access_token=<YOUR_TOKEN>`).
  - See the complete query-parameter table in [Multi-Device Compare & Dashboard URLs](compare-page.md#fullscreen--svg-url-parameter-reference).

---

[← Back to Overview](../README.md) · **Main Dashboard** · [Multi-Device Compare](compare-page.md) · [Configuration & Alerts](configuration.md)
