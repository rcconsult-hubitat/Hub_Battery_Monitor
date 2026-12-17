# Hub Battery Monitor

Monitor every battery-powered device on your Hubitat Elevation hub in one clean, fast UI2 table—spot Low, Critical, and silent/offline sensors before they fail, track real battery drain trends and estimated Critical dates, compare discharge curves across devices, embed live graphs into any dashboard via URL parameters, and receive customizable Scheduled Summary and Immediate Critical Alert notifications.

![Hub Battery Monitor Main Dashboard](docs/images/main-page-overview.png)

---

## Documentation & Page Guides

| Guide | What You'll Learn |
| :--- | :--- |
| **[Main Battery Dashboard & History Modal](docs/main-page.md)** | Top bar shortcuts, 1-click KPI filter cards, **Status** pills (`OK`, `Low`, `Critical`, `Stale / Offline`, and `· New` 3-day replacement badge), `%` expression filters, **Trend** pills (`Fast Drain`, `Draining`, `Stable`, `Collecting`), 4-tier Stable lifetime & `few days` Critical estimates, inline 30-day sparklines, and single-device Chart.js history popups with battery-swap annotations and dashed Critical forecasts. |
| **[Multi-Device Compare & Dashboard URLs](docs/compare-page.md)** | Overlaying discharge curves across multiple devices, **Range** / **Curve** / **Y-Axis** behavior, master **Compare** toggle & **Low & Critical** quick filter, and the complete `/fullscreen` & `/svg` URL parameter reference (`devices`, `range`, `curve`, `yScale`, `thresholds`, `title`, `theme`, `refresh`, `raw`). |
| **[Configuration, Boundaries & Alerts](docs/configuration.md)** | All 6 collapsible **Configure** accordions with live summary pills: **Status and Trend Boundaries** (with live visual band previews), **Battery History and Graphing** (`1–3650d` retention, curve modes, Adjusted `±10%` vs. Full `0–100%` Y-axis), **Notifications and Alerts** (`{variables}` template builders, healthy-summary suppression, and test buttons), **Excluded Battery Devices**, **Security & OAuth Token**, and **Logging**. |

---

## Key Features

- **Zero-Setup Battery Discovery & Auto-Detected Device Types**: Automatically discovers and monitors all `capability.battery` devices on your hub (including newly paired sensors), automatically excludes disabled Hubitat devices by default (configurable toggle + manual exclusion list in **Configure**), and classifies each device into 22 read-only capability types (Motion Sensor, Temperature Sensor, Button / Remote, Contact Sensor, Lock, Water Leak Sensor, etc.).
- **Customizable Status, Replacement & Trend Boundaries**: Dedicated **Configure -> Status and Trend Boundaries** accordion with live visual band previews for **OK / Low / Critical** percentages (defaults `> 25%`, `<= 25%`, `<= 10%`), **Stale / Offline** inactivity hours (default `24h`, plus immediate driver `healthStatus: offline`), **`· New`** recently-replaced Status mark duration (default `3` days) and upward jump detection thresholds (`>= +20%` standard / `>= +8%` low-voltage NiMH), **Fast Drain / Draining / Stable** discharge rates, and **Collecting** warm-up days (default `3` distinct days). Open views auto-refresh once per minute while visible.
- **Drain-Rate Trends, Critical Battery Forecasting & Stable Lifetime Estimation**: Calculates outlier-resistant discharge rates (`%/day`, `%/week`, or `%/month`) with configurable **Fast Drain**, **Draining**, and **Stable** thresholds, estimates remaining lifetime to Critical even for flat **Stable** batteries (via full-cycle `> 45d` slope, learned prior battery cycles, healthy same-driver/type peer Empirical Bayes shrinkage, and plateau quantization bounds) plus `few days` Critical reserve indicators, and provides rich hover breakdown cards alongside dashed Critical forecast trajectories and vertical battery-swap annotations on single-device graphs.
- **In-Header Filtering, History Graphs, Multi-Device Compare & Dashboard URLs**:
  - Sortable PrimeVue DataTable (alphabetical `A–Z, æ, ø, å` by default) with 1-click KPI filter cards and in-header **Status** + `%` expression (`<=25`, `30-60`), **Trend**, **Device** search & **Driver**, **Type**, **Room**, and **Last Activity** filters.
  - Inline 30-day sparklines, click-device-name or graph button for per-device **Chart.js** history popups (`Latest year` default, `Latest month`, `Latest week` dropdown on top-left, `Latest trend` in `% / week` on top-right, vertical battery-swap annotations, up to `10y` retention), configurable **Y-Axis Scaling** (**Adjusted Range `±10%`** clamped to `0–100%` or **Full Range `0–100%`**), and 3 curve/smoothing modes (`Smooth`, `Filtered Smooth`, `Stepped`).
  - Full **Compare** sub-page with master header toggle, `Low & Critical` quick filter, and parameterized **Fullscreen** (`/fullscreen`) and **SVG** (`/svg`, `Cache-Control: no-store` + live `60s` refresh wrapper) URLs (`devices`, `range`, `curve`, `yScale`, `thresholds`, `title`, `theme`, `refresh`, `raw`) for Hubitat or external dashboards.
- **Customizable Scheduled Summary & Immediate Critical Alert Templates**: Separate **Title** and **Main Section** builders for recurring summaries (Daily, Every 2 Days, Weekly—with an optional toggle to skip notifications automatically when all devices are healthy) and deduplicated instant Critical alerts, with status icons, `{variables}`, live preview, and 1-click test buttons.

---

## How It Works & Dashboard URL Parameters

- **Compressed Local Storage & Day-One Backfill**: Battery history is stored locally in Hubitat File Manager (`rc_battery_monitor_history.json.gz`, configurable `1..3650` days, preserved across app reinstalls) and automatically backfills initial history from Hubitat device event logs and any existing `Hub Device Graphing` (`rc_device_metrics_*`) archives.
- **Parameterized Endpoints** (authenticated via OAuth `access_token`, compatible with Hub Login Security and HTTP/HTTPS):
  - `http://hubitat.local/apps/api/<appId>/fullscreen?access_token=<YOUR_TOKEN>&devices=38,58&range=1y&curve=smooth&yScale=adjusted&thresholds=true&title=true&theme=auto`
  - `http://hubitat.local/apps/api/<appId>/svg?access_token=<YOUR_TOKEN>&devices=38&range=30d&curve=smooth&yScale=adjusted&theme=dark` (add `&raw=1` for raw `image/svg+xml` or `&refresh=60` for the auto-refreshing HTML wrapper)
  - `http://hubitat.local/apps/api/<appId>/compare?access_token=<YOUR_TOKEN>`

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
2. Open **Developer Tools -> Apps Code -> New App**, paste `Hub_Battery_Monitor.groovy`, click **Save**, then click **OAuth -> Enable OAuth in App -> Update**.
3. Open **Apps -> Add User App -> Hub Battery Monitor** and click **Configure** to customize status/drain boundaries, graph options, excluded devices, or notification templates.

---

## Repository Policy

This repository is a read-only release mirror maintained from the author's local workspace for Hubitat Package Manager distribution. External Pull Requests and GitHub Issues are disabled.

## License

Released under the [MIT License](LICENSE).
