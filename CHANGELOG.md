# Changelog

## [1.0.1] - 2026-12-15

### Changed & Improved
- **Configurable Healthy-Summary Suppression**: Added **Do Not Send Notification When All Devices Are Healthy** (`Enabled` by default) under **Notifications and Alerts** so scheduled summaries can either stay quiet when every battery is healthy or send an all-clear status report on schedule.
- **Streamlined Graph Curve Modes**: Simplified **Graph Curve and Smoothing** to three clear modes (**Smooth** default, **Filtered Smooth**, and **Stepped**) with automatic fallback for existing configurations.
- **Hubitat UI2 Polish & Lower History Footprint**: Refined sticky dual-row DataTable headers, compact PrimeVue filter dropdowns, non-truncating metadata pills, and background device-pool configuration sync, while tightening the per-device in-memory history cap (`2,500` points/device) for leaner hub memory usage.

## [1.0.0] - 2026-12-14

### Added
- **Hubitat UI2 / PrimeVue Battery Dashboard**: Single-page interactive DataTable with 3-column KPI filter cards (**Monitored batteries**, **Low & critical**, **Stale / offline**), combined **Battery Status** pills, auto-detected read-only **Type** badges (22 device categories), and in-header filters for Status + `%` expressions, Trend, Device search, Driver, Type, Room, and Last Activity (alphabetical `A–Z, æ, ø, å` sorting by default).
- **Automatic Battery Discovery & Driver-Aware Offline / Stale Detection**: Automatically monitors all `capability.battery` devices (including newly paired sensors) with an optional exclusion list, configurable **Low %** (`25%`), **Critical %** (`10%`), and **Stale / Offline Hours** (`24h`), and real physical/battery check-in tracking (`healthStatus: offline` + synthetic health-check filtering).
- **Drain-Rate Trends & Critical Forecasting**: Outlier-resistant battery discharge rates selectable in `%/day`, `%/week`, or `%/month`, configurable **Fast Drain**, **Draining**, and **Stable** thresholds with live cross-unit band preview, interactive Trend hover breakdown popups, and dashed Critical forecast trajectories on single-device graphs.
- **History Graphs, Multi-Device Compare & Parameterized Dashboard URLs**: Up to 10 years (`1..3650` days, `365` days default) of compressed local history (`rc_battery_monitor_history.json.gz`) with automatic event & `Hub Device Graphing` archive backfill, 6 curve/smoothing modes, inline 30-day sparklines, single-device Chart.js popup modals, full **Compare** sub-page (master toggle, `Low & Critical`, 1-click `Reset`), and OAuth-authenticated `/fullscreen`, `/svg`, and `/compare` dashboard URLs.
- **Customizable Scheduled Summary & Immediate Critical Alert Notifications**: Minimized-by-default **Configure** accordions with nested **Notifications and Alerts** sub-accordions, independent **Title** and **Main Section** builders, status icons, `{variables}`, live preview, and instant test buttons.
