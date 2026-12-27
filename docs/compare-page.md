[← Back to Overview](../README.md) · [Main Dashboard](main-page.md) · **Multi-Device Compare** · [Configuration & Alerts](configuration.md)

---

# Multi-Device Compare & Dashboard Embed URLs — Hub Battery Monitor

Click **Compare** in the **Graph** column header on the main dashboard to open **Battery History Comparison**—an interactive multi-device Chart.js workspace for overlaying discharge curves across sensors, comparing battery brands or firmware behavior across identical devices, and generating custom dashboard embed URLs.

![Multi-Device Battery History Comparison](images/compare-page.png)

---

## Navigation & Top Bar Controls

- **UI2 Blue Back Arrow (`←` or `Esc`)**: Returns immediately to the [Main Battery Dashboard](main-page.md) without losing your saved dashboard settings.
- **Fullscreen Toggle (`Expand` / `Compress` icon)**: Expands the comparison workspace to fill the browser viewport and exits back to the standard Hubitat UI2 sub-page with `Esc` or the compress button (for standalone dashboard embeds outside Hubitat chrome, use the `/compare` OAuth endpoint below).
- **`?` (`Battery Comparison Guide`)**: Hover or click to view an inline summary of device toggling, master selection, column filtering, and URL generation.

---

## Multi-Device Discharge Chart & Controls

The upper comparison card plots color-coded discharge trajectories for every device toggled **On** in the table below:

- **Time Range Dropdown (Top-Left)**: Switch between **Latest year** (default), **Latest month**, and **Latest week**. Your chosen range is remembered automatically and reflected live in the generated **Fullscreen** and **SVG** URLs below the chart.
- **Aggregate `Latest trend` Pill (Top-Right)**:
  - When **multiple devices** are plotted, displays the group's average weekly discharge rate (for example, `Avg -0.7% / week`). Hover or click the pill to inspect a breakdown of how many plotted devices are in **Fast Drain**, **Draining**, **Stable**, and **Collecting** states.
  - When **one device** is plotted, displays that sensor's exact weekly discharge rate, estimated remaining lifetime, and single-device hover breakdown (dashed Critical forecast trajectories appear in single-device history modals and single-device `/fullscreen` & `/svg` embeds).
- **Curve Mode, Y-Axis Scaling & Threshold Guides**:
  - Uses your configured **Graph Curve and Smoothing** mode (**Smooth** exact monotone curve, **Filtered Smooth** coin-cell bounce filter, or **Stepped** exact event holds) and **Y-Axis Scaling** (**Adjusted Range `±10%`** clamped to `0–100%`, or **Full Range `0–100%`**) from [Configuration](configuration.md), while allowing per-URL overrides via `curve` and `yScale` query parameters.
  - Displays dashed amber (**Low**) and red (**Critical**) threshold guide lines and interactive Chart.js hover tooltips showing exact timestamps and battery percentages for each series.

---

## Filterable Device Selection Table

Below the chart, the **Devices** card gives you full DataTable filtering and sorting to pick which batteries appear on the graph:

- **Per-Row `Compare` Toggle & Color Dot**: Flip any row's PrimeVue toggle switch (or click its device name) to add or remove that sensor on the chart instantaneously. Active rows display a color dot matching their plotted curve.
- **Master `Compare` Header Toggle**: Flip the master switch in the **Compare** column header to toggle **On** or **Off** all currently visible (filtered) devices in one click—ideal for filtering to a single **Room**, **Driver**, or **Type** (for example, all *Motion Sensors*) and plotting just that group.
- **`Low & Critical` Quick Filter Button**: Located in the top-right header of the **Devices** card, clicking **Low & Critical** automatically toggles **On** only devices currently in **Low** or **Critical** status so you can compare your lowest batteries side by side.
- **`Reset` Button**: Clears all active column filters, re-selects all monitored devices, and refreshes the comparison chart.
- **In-Header Column Filters & Sorting**: Filter by **Status** (or `%` expressions like `<=25` or `20-50`), **Trend**, **Device** text search, **Driver**, **Type**, **Room**, and **Last Activity**, and click any column header to sort.

---

## Fullscreen & SVG URL Parameter Reference

Expand **Fullscreen and SVG Image URLs** directly beneath the comparison chart (or inside any single-device history modal) to copy parameterized OAuth links with 1-click **Copy** buttons. Every time you toggle devices on/off or change the time range, both URLs update automatically.

### Endpoints

1. **Interactive Fullscreen Chart (`/fullscreen`)** — Renders a standalone, responsive HTML5 Chart.js view (with automatic dark/light theme support and interactive hover tooltips):
   ```text
   http://hubitat.local/apps/api/<appId>/fullscreen?devices=38,58&range=1y&curve=smooth&yScale=adjusted&thresholds=true&title=true&theme=auto&access_token=<YOUR_TOKEN>
   ```
2. **Live Vector SVG Chart (`/svg`)** — Renders a crisp, zero-dependency vector chart served with strict `Cache-Control: no-store` headers. By default it loads inside a lightweight responsive HTML wrapper that silently refreshes the SVG every **60 seconds** while visible (or add `&raw=1` for direct `image/svg+xml` embedding in `<img>` tags):
   ```text
   http://hubitat.local/apps/api/<appId>/svg?devices=38,58&range=30d&curve=smooth&yScale=adjusted&thresholds=true&title=true&theme=dark&refresh=60&access_token=<YOUR_TOKEN>
   ```
3. **Standalone Interactive Compare Workspace (`/compare`)** — Opens the full multi-device Compare UI outside the Hubitat chrome:
   ```text
   http://hubitat.local/apps/api/<appId>/compare?access_token=<YOUR_TOKEN>
   ```

### Supported Query Parameters (`/fullscreen` & `/svg`)

| Parameter | Allowed Values | Default | Description |
| :--- | :--- | :--- | :--- |
| `access_token` | `<YOUR_TOKEN>` | *(Required)* | App OAuth token (also accepted via `Authorization: Bearer <YOUR_TOKEN>` header). Compatible with HTTP, HTTPS, and Hub Login Security. |
| `devices` | Comma-separated device IDs (e.g. `38` or `38,58,104`) | All monitored devices | Selects one or more battery device IDs to plot (aliases `ids` and `deviceId` are also accepted). Single-device charts include shaded area fill and dashed Critical forecast lines; multi-device charts include a color-coded legend. |
| `range` | `7d`, `30d`, `90d`, `1y`, `all` *(plus aliases `1w`/`week`, `1m`/`month`, `year`/`1yr`)* | `1y` | History window to plot, clamped automatically to your configured retention period (`1–3650` days). |
| `curve` | `smooth`, `filtered`, `stepped` | App setting (`smooth`) | Curve rendering mode: `smooth` (exact monotone curve), `filtered` (median + box coin-cell bounce filter), or `stepped` (exact horizontal event holds). Alias `smoothing` or `stepped=1` is also accepted. |
| `yScale` | `adjusted`, `full` | App setting (`adjusted`) | Y-axis bounds: `adjusted` zooms cleanly to `±10%` around plotted data (clamped to `0–100%` with minimum `20%` span); `full` locks the Y-axis to `0–100%`. |
| `thresholds` | `true`, `false` *(or `1`, `0`)* | `true` | Shows or hides the dashed amber **Low** and red **Critical** horizontal threshold lines. |
| `title` | `true`, `false` *(or `1`, `0`)* | `true` | Shows or hides the chart header bar (device/comparison title on the left and `Latest trend` discharge summary on the right). |
| `theme` | `auto`, `light`, `dark` | `auto` | Color theme. On `/fullscreen`, `auto` matches Hubitat UI2 / browser dark-mode preferences; on `/svg`, pass `dark` or `light` explicitly to match dark or light dashboard tiles. |
| `refresh` | `0`, or `15`–`3600` (seconds) | `60` | **`/svg` HTML wrapper only**: Interval in seconds for background in-place SVG refresh (pauses automatically when the tab is hidden). Set `refresh=0` to disable auto-refresh. |
| `raw` | `1`, `true` *(or `format=svg`)* | Off (HTML wrapper) | **`/svg` only**: Returns raw `Content-Type: image/svg+xml; charset=utf-8` markup without the HTML auto-refresh wrapper—ideal for Hubitat Dashboard Image tiles or Markdown/HTML `<img>` tags. |

---

[← Back to Overview](../README.md) · [Main Dashboard](main-page.md) · **Multi-Device Compare** · [Configuration & Alerts](configuration.md)
