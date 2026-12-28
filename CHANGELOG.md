# Changelog — Hub Battery Monitor

All notable user-facing changes to **Hub Battery Monitor** (`rcHubBatteryMonitor`) are documented in this file.

## [1.1.4] - 2026-12-28

### Changed
- Widened the **Battery Devices** header **All Drivers** filter pill and enabled clean multi-line wrapping on PrimeVue dropdown triggers so longer driver, room, and boundary labels never clip on desktop or `1280px` laptop screens.
- Updated the 3-column summary KPI grid to stack cleanly below `992px` (`lg:col-4`) so status pills and counters always fit without horizontal squeezing.

### Fixed
- Selecting **Draining** in the **Trend** filter on the Main Dashboard or Compare view now filters strictly to `Draining` devices rather than also matching `Fast Drain` or near-flat `Stable` slopes.

## [1.1.3] - 2026-12-27

### Changed
- **Strict Per-App File Manager Isolation & Expanded Documentation**: Restricted history storage and initial backfill exclusively to `rc_battery_monitor_history.json.gz` and Hubitat's built-in device event logs (removing cross-app scanning of external device metric files), and added **Hub Footprint, Memory & Storage** and **Troubleshooting, Upgrades & Data Preservation** sections to `README.md`.

## [1.1.2] - 2026-12-27

### Added
- **Duplicate-Name `(#DeviceID)` Disambiguation & `#ID` Search**: Devices sharing an identical display name (such as duplicate or orphaned Hub Mesh records) now automatically append `(#DeviceID)` across the **Battery Devices** table, **Multi-Device Compare** table, graphs, and **Excluded Battery Devices** picker (where `(#DeviceID)` links directly to `/device/edit/<id>` in a new tab), and all search boxes now match `#DeviceID`.
- **1-Click `Exclude Filtered` / `Include Filtered` Bulk Controls**: Added **Exclude All / Exclude Filtered (N)** and **Include All / Include Filtered (N)** pill buttons directly inside **Configure -> Excluded Battery Devices (Optional)** so filtered groups of devices can be excluded or re-included in one click.

### Fixed
- **Live `Excluded Battery Devices` Accordion Badge Sync**: Fixed a configuration scope issue where toggling excluded devices updated the inner picker count without refreshing the outer accordion summary pill, pruned stale deleted device IDs from excluded device counts, and cleared static caches completely on uninstall.

## [1.1.1] - 2026-12-23

### Fixed
- **Automatic Schedule & Subscription Sync After Saving Settings**: Clicking **Done** on **Battery Monitor Settings** (`configPage`) now automatically activates or updates **Scheduled Summary Notifications**, the nightly history checkpoint, 30-minute debug auto-off timers, and real-time `battery` event subscriptions as soon as you return to the main dashboard—no second **Done** click required.
- **`/fullscreen` `90d` & `all` Range Parity & Hardening**: Parameterized `/fullscreen` graph URLs now honor `range=90d` and `range=all` identically to `/svg`, alongside GZIP stream cleanup hardening and configuration guide clarifications.

## [1.1.0] - 2026-12-17

### Added
- **Customizable Status, Replacement & Trend Boundaries**: Added a dedicated **Status and Trend Boundaries** configuration accordion with live visual band previews for `OK / Low / Critical` percentages, `Stale / Offline` inactivity hours, `· New` replacement badge duration (`0–30` days, default `3`) and upward jump thresholds (`+20%` standard / `+8%` low-voltage NiMH), `Fast Drain / Draining / Stable` rates, and `Collecting` warm-up days.
- **Stable-Battery Remaining Lifetime & Critical Reserve Estimates**: Estimates time to Critical even for flat `Stable` batteries (combining full-cycle `>45d` slope, prior battery cycles, healthy same-driver/type peer baselines, and plateau quantization bounds) and reports `few days` reserve estimates on fast-draining Critical devices, with rich hover breakdown cards.
- **Battery Swap Detection (`· New`) & Graph Annotations**: Flags newly replaced batteries with a `· New` pill mark and hover summary, and plots vertical green battery-replacement markers on single-device history charts.
- **Color-Coded Trend Pills, Graph Range Controls & Y-Axis Scaling**: Color-coded `Trend` pills matching `Status` severity, single-device chart range selector (`Latest year` default, `Latest month`, `Latest week`) + top-right `Latest trend`, and configurable **Y-Axis Scaling** (`Adjusted Range ±10%` clamped to `0–100%` or `Full Range 0–100%`, plus `yScale=` URL support).
- **Automatic Disabled-Device Exclusion & 1-Minute Live Refresh**: Added `Automatically exclude disabled Hubitat devices` (enabled by default), 1-minute live auto-refresh while open, `Cache-Control: no-store` + `60s` live refresh wrapper on `/svg`, simplified single-unit `Last Activity` labels, unified UI2 blue back arrows, and multi-page `docs/` user guides with screenshots.

## [1.0.1] - 2026-12-15

### Added
- **Configurable Healthy-Summary Suppression**: Added **Do Not Send Notification When All Devices Are Healthy** (`Enabled` by default) under **Notifications and Alerts** so scheduled summaries can either stay quiet when every battery is healthy or send an all-clear status report on schedule.

### Changed
- **Streamlined Graph Curve Modes**: Simplified **Graph Curve and Smoothing** to three clear modes (**Smooth** default, **Filtered Smooth**, and **Stepped**) with automatic fallback for existing configurations.
- **Hubitat UI2 Polish & Lower History Footprint**: Refined sticky dual-row DataTable headers, compact PrimeVue filter dropdowns, non-truncating metadata pills, and background device-pool configuration sync, while tightening the per-device in-memory history cap (`2,500` points/device) for leaner hub memory usage.

## [1.0.0] - 2026-12-14

### Added
- **Hubitat UI2 / PrimeVue Battery Dashboard**: Single-page interactive DataTable with 3-column KPI filter cards (**Monitored batteries**, **Low & critical**, **Stale / offline**), combined **Battery Status** pills, auto-detected read-only **Type** badges (22 device categories), and in-header filters for Status + `%` expressions, Trend, Device search, Driver, Type, Room, and Last Activity (alphabetical `A–Z, æ, ø, å` sorting by default).
- **Automatic Battery Discovery & Driver-Aware Offline / Stale Detection**: Automatically monitors all `capability.battery` devices (including newly paired sensors) with an optional exclusion list, configurable **Low %** (`25%`), **Critical %** (`10%`), and **Stale / Offline Hours** (`24h`), and real physical/battery check-in tracking (`healthStatus: offline` + synthetic health-check filtering).
- **Drain-Rate Trends & Critical Forecasting**: Outlier-resistant battery discharge rates selectable in `%/day`, `%/week`, or `%/month`, configurable **Fast Drain**, **Draining**, and **Stable** thresholds with live cross-unit band preview, interactive Trend hover breakdown popups, and dashed Critical forecast trajectories on single-device graphs.
- **History Graphs, Multi-Device Compare & Parameterized Dashboard URLs**: Up to 10 years (`1..3650` days, `365` days default) of compressed local history (`rc_battery_monitor_history.json.gz`) with automatic event & `Hub Device Graphing` archive backfill, 6 curve/smoothing modes, inline 30-day sparklines, single-device Chart.js popup modals, full **Compare** sub-page (master toggle, `Low & Critical`, 1-click `Reset`), and OAuth-authenticated `/fullscreen`, `/svg`, and `/compare` dashboard URLs.
- **Customizable Scheduled Summary & Immediate Critical Alert Notifications**: Minimized-by-default **Configure** accordions with nested **Notifications and Alerts** sub-accordions, independent **Title** and **Main Section** builders, status icons, `{variables}`, live preview, and instant test buttons.
