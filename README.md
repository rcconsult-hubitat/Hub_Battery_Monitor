# Hub Battery Monitor for Hubitat Elevation

**Hub Battery Monitor** (`rcHubBatteryMonitor`) lets you monitor every battery-powered device on your **Hubitat Elevation** hub in one clean, fast UI2 table—spotting Low, Critical, and silent/offline sensors before they fail, tracking real battery drain trends and estimated Critical dates, comparing discharge curves across devices, and embedding live graphs into any dashboard. You can also configure customizable Scheduled Summary digests and Immediate Critical Alert push notifications with live template previews.

![Hub Battery Monitor Main Dashboard](docs/images/main-page-overview.png)

---

## Documentation & Page Guides

| Guide | What It Covers |
| :--- | :--- |
| **[Main Battery Dashboard & History Modal](docs/main-page.md)** | Top bar shortcuts, 1-click KPI filter cards, **Status** pills (`OK`, `Low`, `Critical`, `Stale / Offline`, and `· New` 3-day replacement badge), `%` expression filters, **Trend** pills (`Fast Drain`, `Draining`, `Stable`, `Collecting`), 4-tier Stable lifetime & `few days` Critical estimates, inline 30-day sparklines, and single-device Chart.js history popups with battery-swap annotations and dashed Critical forecasts. |
| **[Multi-Device Compare & Dashboard URLs](docs/compare-page.md)** | Overlaying discharge curves across multiple devices, **Range** / **Curve** / **Y-Axis** behavior, master **Compare** toggle & **Low & Critical** quick filter, and the complete `/fullscreen` & `/svg` URL parameter reference (`devices`, `range`, `curve`, `yScale`, `thresholds`, `title`, `theme`, `refresh`, `raw`). |
| **[Configuration, Boundaries & Alerts](docs/configuration.md)** | All 6 collapsible **Configure** accordions with live summary pills: **Status and Trend Boundaries** (with live visual band previews), **Battery History and Graphing** (`1–3650d` retention, curve modes, Adjusted `±10%` vs. Full `0–100%` Y-axis), **Notifications and Alerts** (`{variables}` template builders, healthy-summary suppression, and test buttons), **Excluded Battery Devices** (1-click filtered bulk exclusions & duplicate `(#DeviceID)` links), **Security & OAuth Token**, and **Logging**. |

---

## Key Features

1. **Zero-Setup Battery Discovery & Auto-Detected Device Types**
   Automatically discovers and monitors all `capability.battery` devices on your hub (including newly paired sensors, with automatic `(#DeviceID)` disambiguation whenever duplicate device names exist), excludes disabled Hubitat devices by default (configurable toggle + filterable 1-click bulk exclusion picker in **Configure**), and classifies each device into 22 read-only capability types (Motion Sensor, Temperature Sensor, Button / Remote, Contact Sensor, Lock, Water Leak Sensor, etc.).
2. **Customizable Status, Replacement & Trend Boundaries**
   Dedicated **Configure -> Status and Trend Boundaries** accordion with live visual band previews for **OK / Low / Critical** percentages (defaults `> 25%`, `<= 25%`, `<= 10%`), **Stale / Offline** inactivity hours (default `24h`, plus immediate driver `healthStatus: offline`), **`· New`** recently-replaced Status mark duration (default `3` days) and upward jump detection thresholds (`>= +20%` standard / `>= +8%` low-voltage NiMH), **Fast Drain / Draining / Stable** discharge rates, and **Collecting** warm-up days (default `3` distinct days). Open views auto-refresh once per minute while visible.
3. **Drain-Rate Trends, Critical Battery Forecasting & Stable Lifetime Estimation**
   Calculates outlier-resistant discharge rates (`%/day`, `%/week`, or `%/month`) with configurable **Fast Drain**, **Draining**, and **Stable** thresholds, estimates remaining lifetime to Critical even for flat **Stable** batteries (via full-cycle `> 45d` slope, learned prior battery cycles, healthy same-driver/type peer Empirical Bayes shrinkage, and plateau quantization bounds) plus `few days` Critical reserve indicators, and provides rich hover breakdown cards alongside dashed Critical forecast trajectories and vertical battery-swap annotations on single-device graphs.
4. **In-Header Filtering, History Graphs, Multi-Device Compare & Dashboard URLs**
   Sortable PrimeVue DataTable (alphabetical `A–Z, æ, ø, å` by default) with 1-click KPI filter cards, in-header **Status** + `%` expression (`<=25`, `30-60`), **Trend**, **Device** search & **Driver**, **Type**, **Room**, and **Last Activity** filters, inline 30-day sparklines, interactive **Chart.js** history popups (`Latest year`, `Latest month`, `Latest week`, **Adjusted Range `±10%`** or **Full Range `0–100%`**, and `Smooth` / `Filtered Smooth` / `Stepped` curves), and a full **Compare** workspace with parameterized `/fullscreen` and `/svg` embed URLs.
5. **Customizable Scheduled Summary & Immediate Critical Alert Templates**
   Separate **Title** and **Main Section** builders for recurring summaries (Daily, Every 2 Days, Weekly—with an optional toggle to skip notifications automatically when all devices are healthy) and deduplicated instant Critical alerts, complete with status icons, `{variables}`, live preview, and 1-click test buttons.

---

## Monitoring, Trends & Dashboard URLs

- **Status, Replacement & Activity Classification**: Combines real physical/battery activity tracking (filtering out synthetic driver health-check pings) with configurable **OK**, **Low**, **Critical**, and **Stale / Offline** thresholds, automatically tagging upward battery swaps (`>= +20%` standard or `>= +8%` low-voltage NiMH starting `<= 15%`) with a **`· New`** badge and timeline marker.
- **4-Tier Empirical Lifetime & Forecast Engine**: Computes daily median discharge slopes in `%/day`, `%/week`, or `%/month` so coin-cell temperature bounce does not skew trends, while estimating remaining lifetime on flat **Stable** plateaus across 4 empirical tiers (full-cycle `> 45d` slope, prior completed battery cycles, healthy same-driver/type peer baselines, and chemistry/quantization bounds).
- **Parameterized Dashboard & Compare Endpoints**: Generate live embeddable OAuth URLs from any single-device history modal or the **Compare** page (`devices`, `range`, `curve`, `yScale`, `thresholds`, `title`, `theme`, `refresh`, `raw`):
  - `http://hubitat.local/apps/api/<appId>/fullscreen?access_token=<YOUR_TOKEN>&devices=38,58&range=1y&curve=smooth&yScale=adjusted&thresholds=true&title=true&theme=auto`
  - `http://hubitat.local/apps/api/<appId>/svg?access_token=<YOUR_TOKEN>&devices=38&range=30d&curve=smooth&yScale=adjusted&theme=dark` (add `&raw=1` for raw `image/svg+xml` or `&refresh=60` for the auto-refreshing HTML wrapper)
  - `http://hubitat.local/apps/api/<appId>/compare?access_token=<YOUR_TOKEN>`

---

## How It Works

### 1. Compressed Local Storage & Day-One Backfill
- Stores up to 10 years (`1–3650` days, default `365` days) of battery history locally in Hubitat File Manager (`rc_battery_monitor_history.json.gz`, bounded per device in memory and preserved across app updates or reinstalls).
- Automatically backfills initial history on first install from Hubitat's built-in device event logs so trends and charts populate right away, while reading and writing strictly its own `rc_battery_monitor_history.json.gz` archive.

### 2. Modular App & `#include` Library Architecture
- Split across `Hub_Battery_Monitor.groovy` and 3 `#include` libraries (`HubBatteryMonitorCore`, `HubBatteryMonitorUI`, `HubBatteryMonitorJS`) for fast compilation, clean state separation, and immutable cached `/api/asset` CSS/JS delivery.
- Subscribes dynamically to monitored `battery` events, runs lightweight nightly archive checkpoints, and auto-refreshes open browser tabs every 60 seconds while automatically pausing background polling when `document.hidden` is active.

### 3. Security, TLS & Hub Login Security Compatibility
- Enforces constant-time OAuth `access_token` verification (`HTTP 401`) on all endpoints plus separate `editor_key` write authorization (`HTTP 403`) on all state-mutating POST routes, while serving `/svg` with strict `Cache-Control: no-store` headers.
- Uses origin-relative URLs and `<meta name="referrer" content="same-origin">` for seamless compatibility across HTTP, HTTPS / self-signed TLS, Hub Login Security, and reverse proxies, with strict token redaction and automatic 30-minute debug log shutoff.

---

## Hub Footprint, Memory & Storage

| Resource | Footprint & Bounds |
| :--- | :--- |
| **Code & HPM Bundle Size** | `1` App + `3` `#include` Libraries — **`569 KB`** Groovy source (`10,094` lines; **`~124 KB`** compressed HPM library `.zip`) |
| **File Manager Disk Storage** | **`~2–8 KB` total** (`rc_battery_monitor_history.json.gz`, GZIP-compressed) for `30–80` battery devices across a full year (bounded at `2,500` history points and `16` swap events per device; `365`-day default retention, configurable `1–3,650` days) |
| **App `state` & Steady-State RAM** | **`~10–35 KB`** app `state` (device metadata & alert maps capped at `500` entries); UI bundle cache capped at `32` entries (`~220 KB` when active). *Platform compile note:* HPM install/update expands committed JVM memory (`freeOSMemory`) by `~15–25 MB` during `groovyc` compilation |
| **Background CPU & Timers** | Event-driven on `battery` reports + `1` lightweight scheduled health/summary check (zero 1-minute polling loops; background dashboard tab polling pauses automatically when hidden) |

---

## Installation

### Via Hubitat Package Manager (Recommended)
1. Open **Hubitat Package Manager (HPM)** on your hub.
2. Search for **Hub Battery Monitor** (or browse **Utility**), or select **Install -> From a URL** and paste:
   ```text
   https://raw.githubusercontent.com/rcconsult-hubitat/Hub_Battery_Monitor/main/packageManifest.json
   ```
3. Follow the prompts—HPM installs `Hub_Battery_Monitor_Libraries.zip` and `Hub_Battery_Monitor.groovy` with **OAuth** enabled automatically.
4. Open **Apps -> Add User App -> Hub Battery Monitor**—all battery-capable devices populate automatically on first open.

### Manual Installation
1. Import `Hub_Battery_Monitor_Libraries.zip` via **Developer Tools -> Bundles** (or paste `HubBatteryMonitorCore.groovy`, `HubBatteryMonitorUI.groovy`, and `HubBatteryMonitorJS.groovy` under **Developer Tools -> Libraries Code**).
2. Open **Developer Tools -> Apps Code -> New App**, paste `Hub_Battery_Monitor.groovy`, and click **Save**.
3. Click **OAuth** in the top toolbar -> **Enable OAuth in App** -> **Update**.
4. Open **Apps -> Add User App -> Hub Battery Monitor** and click **Configure** to customize status/drain boundaries, graph options, excluded devices, or notification templates.

---

## Configuration Reference

| Section | Setting | Default | Description |
| :--- | :--- | :--- | :--- |
| **Status and Trend Boundaries** | **Low / Critical Battery Threshold (`%`)** | `25%` / `10%` | Percentage cutoffs classifying batteries as **OK**, **Low**, or **Critical** (with live visual band previews). |
| **Status and Trend Boundaries** | **Stale / Offline Activity Threshold (Hours)** | `24h` | Hours without a real physical or battery check-in before flagging a device **Stale / Offline** (`1–720h`). |
| **Status and Trend Boundaries** | **Recently Replaced (`· New`) Duration & Jump (`+%`)** | `3d` (`+20%` / `+8%`) | Days to show `· New` after an upward swap jump (`>= +20%` standard, `>= +8%` when starting `<= 15%` for NiMH). |
| **Status and Trend Boundaries** | **Drain Unit, Fast Drain, Draining & Warm-Up** | `%/week` (`2.0` / `0.25`, `3d`) | Discharge display unit (`%/day`, `%/week`, `%/month`), **Fast Drain** and **Draining** cutoffs, and **Collecting** warm-up days (`2–14d`). |
| **Battery History and Graphing** | **Retention, Curve Smoothing & Y-Axis Scaling** | `365d`, `Smooth`, `Adjusted ±10%` | Compressed File Manager retention (`1–3650d`), curve mode (`Smooth`, `Filtered Smooth`, `Stepped`), and Y-axis (`Adjusted ±10%` or `Full 0–100%`). |
| **Notifications and Alerts** | **Notification Devices, Scheduled Summary & Critical Alert** | `Off` (Skip healthy: `On`) | Recipient devices, recurring digest cadence/hour (`Daily`, `Every 2 Days`, `Weekly`), deduplicated instant Critical alerts, `{variables}` templates, and test buttons. |
| **Excluded Battery Devices** | **Auto-Exclude Disabled Devices & Manual Exclusions** | `On` / None | Automatically skips disabled Hubitat devices and lets you filter, toggle, or bulk-exclude specific spare, Hub Mesh, or mains-backed devices in one click. |
| **Security & OAuth Token** | **Regenerate OAuth Token** | — | Immediately rotates both the OAuth `access_token` and write `editor_key`, invalidating previously issued URLs/sessions. |
| **Logging** | **Enable Info Logging / Enable Debug Logging** | `On` / `Off` | Operational info summaries (`On`) and verbose diagnostic logging with automatic 30-minute shutoff (`Off`). |

---

## Troubleshooting, Upgrades & Data Preservation

- **In-Place HPM Upgrades**: Updating via Hubitat Package Manager preserves all monitored device selections, exclusions, battery type overrides, thresholds, OAuth dashboard URLs, and historical battery archives automatically. See [CHANGELOG.md](CHANGELOG.md) for release history.
- **Uninstallation & Data Preservation**: Removing the app cleanly unschedules timers, unsubscribes device events, and clears static caches and app `state` while **intentionally leaving `rc_battery_monitor_history.json.gz` intact in Hubitat File Manager** so battery drain trends and swap dates are never lost on reinstall (delete manually in **Settings → File Manager** only if you want to wipe historical data).
- **Dashboard Embeds, TLS & Hub Login Security**: Standalone `/fullscreen` and `/svg` OAuth endpoints work with or without Hub Login Security (`HUBSESSION`) and generate origin-relative URLs compatible with both `http://` and `https://` (HTTPS-Only / self-signed hub TLS). If a dashboard tile returns `401 Unauthorized` after manually rotating the OAuth token in Configuration, update the tile URL with the new `access_token`.

---

## Repository Policy

This repository is a read-only release mirror maintained from the author's local workspace for **Hubitat Package Manager (HPM)** distribution. External Pull Requests and GitHub Issues are disabled.

## License

Released under the [MIT License](LICENSE).
