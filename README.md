# Hub Battery Monitor

Monitor every battery-powered device on your Hubitat hub in one clean, fast UI2 table—spot Low, Critical, and silent/offline sensors before they fail, track real battery drain trends and estimated Critical dates, compare discharge curves across devices, embed live graphs into any dashboard via URL parameters, and receive customizable Scheduled Summary and Immediate Critical Alert notifications.

## Key Features

- **Zero-Setup Battery Discovery & Auto-Detected Device Types**: Automatically discovers and monitors all `capability.battery` devices on your hub (including newly paired sensors) with an optional exclusion list in **Configure**, and classifies each device into 22 read-only capability types (Motion Sensor, Temperature Sensor, Button / Remote, Contact Sensor, Lock, Water Leak Sensor, etc.).
- **Low, Critical & Driver-Aware Offline / Stale Detection**: Classifies devices into **OK**, **Low** (default `<= 25%`), **Critical** (default `<= 10%`), and **Stale / Offline** (flagged immediately when a driver reports `healthStatus: offline`, or when no real physical/battery check-in occurs within `24h` by default—ignoring synthetic driver health-check cron attributes).
- **Drain-Rate Trends & Critical Battery Forecasting**: Calculates outlier-resistant discharge rates (`%/day`, `%/week`, or `%/month`) with configurable **Fast Drain**, **Draining**, and **Stable** thresholds, rich hover breakdown cards (3-unit rates, estimated time & calendar date to Critical, and cycle span), and dashed Critical forecast trajectories on single-device graphs.
- **In-Header Filtering, History Graphs, Multi-Device Compare & Dashboard URLs**:
  - Sortable PrimeVue DataTable (alphabetical `A–Z, æ, ø, å` by default) with 1-click KPI filter cards and in-header **Battery Status** + `%` expression (`<=25`, `30-60`), **Trend**, **Device** search & **Driver**, **Type**, **Room**, and **Last Activity** filters.
  - Inline 30-day sparklines, click-device-name or graph button for per-device **Chart.js** history popups (`7d`, `30d`, `90d`, `1y`, up to `10y` retention) with 3 curve/smoothing modes (`Smooth`, `Filtered Smooth`, `Stepped`).
  - Full **Compare** sub-page with master header toggle, `Low & Critical` quick filter, and parameterized **Fullscreen** (`/fullscreen`) and **SVG** (`/svg`) URLs (`devices`, `range`, `curve`, `thresholds`, `title`, `theme`) for Hubitat or external dashboards.
- **Customizable Scheduled Summary & Immediate Critical Alert Templates**: Separate **Title** and **Main Section** builders for recurring summaries (Daily, Every 2 Days, Weekly—with an optional toggle to skip notifications automatically when all devices are healthy) and deduplicated instant Critical alerts, with status icons, `{variables}`, live preview, and 1-click test buttons.

## How It Works & Dashboard URL Parameters

- **Compressed Local Storage & Day-One Backfill**: Battery history is stored locally in Hubitat File Manager (`rc_battery_monitor_history.json.gz`, configurable `1..3650` days, preserved across app reinstalls) and automatically backfills initial history from Hubitat device event logs and any existing `Hub Device Graphing` (`rc_device_metrics_*`) archives.
- **Parameterized Endpoints** (authenticated via OAuth `access_token`, compatible with Hub Login Security and HTTP/HTTPS):
  - `/apps/api/<appId>/fullscreen?access_token=<token>&devices=38,58&range=1y&curve=smooth&thresholds=true&title=true&theme=auto`
  - `/apps/api/<appId>/svg?access_token=<token>&devices=38&range=90d&curve=smooth&theme=dark` (add `&raw=1` for raw `image/svg+xml`)
  - `/apps/api/<appId>/compare?access_token=<token>&ids=38,58&range=1y`

## Installation

1. Install **Hub Battery Monitor** via **Hubitat Package Manager (HPM)** (search for *Hub Battery Monitor* or browse *Utility*), or install `Hub_Battery_Monitor_Libraries.zip` and `Hub_Battery_Monitor.groovy` manually with **OAuth** enabled.
2. Open **Apps -> Add User App -> Hub Battery Monitor**—all battery-capable devices populate automatically on first open.
3. Click **Configure** to adjust status/drain thresholds, graph smoothing, drain-rate display unit, excluded devices, and Scheduled Summary or Immediate Critical Alert templates.
