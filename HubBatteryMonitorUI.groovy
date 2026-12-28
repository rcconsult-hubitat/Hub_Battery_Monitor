library(
    name: "HubBatteryMonitorUI",
    namespace: "rcHubBatteryMonitor",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Canonical Hubitat UI2 / PrimeVue Main Page, Topbar, 3-Column KPI Grid, Battery DataTable Card, Shared CSS/JS Prelude, and Config Page for Hub Battery Monitor."
)

// ============================================================================
// SHARED UI2 PRIMEVUE HEAD, CSS & JS PRELUDE
// ============================================================================

String getSharedBootstrapHeadLinks(Boolean preloadChartJs = false) {
    String chartLinks = preloadChartJs
        ? """<link rel="preconnect" href="https://cdn.jsdelivr.net" crossorigin><link rel="preload" href="https://cdn.jsdelivr.net/npm/chart.js@4.4.3/dist/chart.umd.min.js" as="script" integrity="sha384-JUh163oCRItcbPme8pYnROHQMC6fNKTBWtRG3I3I0erJkzNgL7uxKlNwcrcFKeqF" crossorigin="anonymous">"""
        : ""
    return """<meta name="referrer" content="same-origin"><link rel="stylesheet" href="/ui2/css/vue-hub2.min.css">${chartLinks}"""
}

String getCriticalAntiFoucCss() {
    return getCachedStaticString("criticalAntiFoucCss") {
        '''
:root, [data-theme="light"], [data-hubitat-theme="light"] {
  --bg-primary: var(--surface-card, #ffffff);
  --surface-overlay-fb: var(--surface-overlay, var(--surface-card, #ffffff));
  --text-primary: var(--text-color, #212529);
  --text-secondary: var(--text-color-secondary, #6c757d);
  --border-color: var(--surface-border, #dee2e6);
  --th-sticky-bg: #f8f9fa;
  --th-sticky-hover-bg: #eef0f4;
  --th-sticky-sorted-bg: color-mix(in srgb, var(--primary-color, #3f51b5) 12%, #ffffff);
}
[data-theme="dark"], [data-hubitat-theme="dark"] {
  --bg-primary: var(--surface-card, #1e1e24);
  --surface-overlay-fb: var(--surface-overlay, var(--surface-card, #1e1e24));
  --text-primary: var(--text-color, #dedede);
  --text-secondary: var(--text-color-secondary, #9ca3af);
  --border-color: var(--surface-border, #383842);
  --th-sticky-bg: #26262e;
  --th-sticky-hover-bg: #2f2f3a;
  --th-sticky-sorted-bg: color-mix(in srgb, var(--primary-color, #818cf8) 20%, #1e1e24);
}
.mdl-card { min-height: unset !important; height: auto !important; background: transparent !important; border: none !important; box-shadow: none !important; padding: 0 !important; margin: 0 !important; width: 100% !important; max-width: 100% !important; overflow: visible !important; }
.mdl-card__supporting-text, .mdl-grid:not(.rc-config-section-card) { padding: 0 !important; margin: 0 !important; width: 100% !important; max-width: 100% !important; box-sizing: border-box !important; overflow: visible !important; }
.page-content, .content, .mdl-layout__content { padding-top: 0 !important; margin-top: 0 !important; }
.mdl-cell, [class*="mdl-cell--"] { padding-left: 0 !important; padding-right: 0 !important; margin: 0 !important; width: 100% !important; max-width: 100% !important; box-sizing: border-box !important; overflow: visible !important; }
div[style*="pre-wrap"] { white-space: normal !important; }
.native-config-hidden, a[href*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn), button[name*="toConfigPage"], button[name*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn), input[name*="toConfigPage"], .mdl-cell:has(a[href*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn)):not(:has(#dataCollectionProxyCard)), .mdl-cell:has([name*="toConfigPage"]):not(:has(#dataCollectionProxyCard)), a[href*="comparePage"]:not(#compareGraphsBtn):not(#cmpExitFullscreenBtn), button[name*="toComparePage"], input[name*="toComparePage"], .mdl-cell:has(a[href*="comparePage"]:not(#compareGraphsBtn):not(#cmpExitFullscreenBtn)), .mdl-cell:has([name*="toComparePage"]), a[href$="/mainPage"]:not(#compareBackBtn):not(#rcBackToParentLink):not(#batteryTable), button[name*="backToMainFromCompare"], input[name*="backToMainFromCompare"], .mdl-cell:has(a[href$="/mainPage"]:not(#compareBackBtn):not(#rcBackToParentLink)):not(:has(.rc-hub-topbar)):not(:has(#hbmCompareRoot)), .mdl-cell:has([name*="backToMainFromCompare"]):not(:has(.rc-hub-topbar)), .mdl-cell:has(.rc-seed-marker):not(:has(#dataCollectionProxyCard)), .mdl-cell:has(input[name*="devicePoolConfiguredFlag"]):not(:has(#dataCollectionProxyCard)), .mdl-card:has(.rc-seed-marker):not(:has(#dataCollectionProxyCard)) { display: none !important; visibility: hidden !important; height: 0 !important; margin: 0 !important; padding: 0 !important; }
div.capability, .mdl-cell.capability, .rc-config-section-card div.capability, .rc-config-section-card .mdl-cell.capability { position: fixed !important; left: -9999px !important; top: -9999px !important; width: 320px !important; height: 24px !important; opacity: 0 !important; pointer-events: none !important; z-index: -1 !important; }
.rc-help-popup { visibility: hidden; opacity: 0; pointer-events: none; position: absolute; }
.rc-modal-overlay:not(.rc-modal-open) { display: none !important; }
'''
    }
}

String renderParentPageHeadStyles() {
    String cssUrl = getStaticAssetApiUrl("parent_css")
    if (cssUrl) {
        return """${getSharedBootstrapHeadLinks(true)}<style class="rc-critical-style">${getCriticalAntiFoucCss()}</style><link rel="stylesheet" href="${cssUrl}">"""
    }
    return """${getSharedBootstrapHeadLinks(true)}<style class="rc-theme-style">${getSharedCssBlock()}</style>"""
}

String getSharedCssBlock() {
    return getCachedStaticString("sharedCssBlock") {
        getCriticalAntiFoucCss() + "\n" + '''
a.p-button, a.p-button:hover, a.p-button:visited, .mdl-card a.p-button, .mdl-card a.p-button:hover, .mdl-card a.p-button:visited { text-decoration: none !important; }
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:hover,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:focus,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:active,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:visited,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button .p-button-icon {
  color: var(--hubitat-control-text, var(--text-color, var(--text-primary, #363636))) !important;
  text-decoration: none !important;
}
#divAppUISettings #rcBackToParentLink { color: var(--primary-color, #3f51b5) !important; background: transparent !important; border: none !important; box-shadow: none !important; text-decoration: none !important; display: inline-flex; align-items: center; justify-content: center; cursor: pointer; }
#divAppUISettings #rcBackToParentLink > i { pointer-events: none; }
.rc-blue-back-btn { color: var(--primary-color, #3f51b5) !important; background: transparent !important; border: none !important; box-shadow: none !important; padding: 0.25rem 0.5rem !important; display: inline-flex; align-items: center; justify-content: center; cursor: pointer; text-decoration: none !important; }
.rc-blue-back-btn:hover { opacity: 0.82; }
.rc-blue-back-btn > i { pointer-events: none; }
.p-inputtext, .p-dropdown-label, .p-dropdown-item, .p-button, .p-component { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; }
input.p-inputtext { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; }
.p-dropdown { cursor: pointer; user-select: none; display: inline-flex !important; align-items: center !important; position: relative; margin: 0 !important; box-sizing: border-box !important; vertical-align: middle; }
.p-dropdown .p-dropdown-label { flex: 1 1 auto; width: 1%; display: block !important; align-self: center !important; height: auto !important; margin: 0 !important; padding-right: 0 !important; border: 0 none !important; background: transparent !important; outline: none !important; box-shadow: none !important; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; cursor: pointer; line-height: 1.25 !important; }
.p-dropdown .p-dropdown-trigger { display: flex !important; align-items: center !important; justify-content: center !important; align-self: stretch !important; flex-shrink: 0; width: 2.5rem; margin: 0 !important; color: var(--text-secondary); }
.p-dropdown-panel { max-width: calc(100vw - 24px) !important; box-sizing: border-box; }
.p-dropdown-panel .p-dropdown-items { margin: 0 !important; padding: 0.25rem 0 !important; list-style-type: none !important; }
.p-dropdown-panel .p-dropdown-item { cursor: pointer; padding: 0.625rem 1rem; margin: 0; border: 0 none; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; white-space: normal; word-break: break-word; overflow: visible; text-overflow: clip; }
.p-dropdown-panel .p-dropdown-item .rc-pv-opt-inner { align-items: flex-start; }
.p-dropdown-panel .p-dropdown-item .rc-pv-opt-ico { margin-top: 0.125rem; }
.p-dropdown-panel .p-dropdown-item .rc-pv-opt-txt { white-space: normal; word-break: break-word; overflow: visible; text-overflow: clip; }
.rc-pv-dropdown-compact { height: 2.4rem !important; min-height: 2.4rem !important; width: auto !important; min-width: 148px !important; max-width: min(380px, 100%) !important; flex-shrink: 0; align-items: center !important; }
.rc-pv-dropdown-compact .p-dropdown-label { width: auto !important; flex: 1 1 auto !important; height: auto !important; align-self: center !important; padding: 0 0.25rem 0 0.875rem !important; font-size: 1rem !important; line-height: 1.25 !important; color: var(--text-color, var(--text-primary)) !important; }
.rc-pv-dropdown-compact .p-dropdown-trigger { width: 2rem !important; }
.rc-pv-dropdown-cell { height: 2.25rem !important; min-height: 2.25rem !important; width: auto !important; min-width: 148px !important; max-width: 280px !important; flex-shrink: 0; align-items: center !important; }
.rc-pv-dropdown-cell .p-dropdown-label { width: auto !important; flex: 1 1 auto !important; height: auto !important; align-self: center !important; padding: 0 0.25rem 0 0.75rem !important; font-size: 0.875rem !important; line-height: 1.25 !important; color: var(--text-color, var(--text-primary)) !important; }
.rc-pv-dropdown-cell .p-dropdown-trigger { width: 1.875rem !important; }
.p-inputswitch.p-inputswitch-fixed-width { flex-shrink: 0; }
.p-inputswitch.p-disabled { opacity: 0.5; pointer-events: none; cursor: not-allowed; }
.p-inputswitch .p-inputswitch-input { position: absolute; top: 0; left: 0; width: 100%; height: 100%; opacity: 0; z-index: 2; margin: 0; padding: 0; cursor: pointer; }
html body .p-inputswitch.p-highlight .p-inputswitch-slider { background: var(--primary-color, #3f51b5) !important; background-color: var(--primary-color, #3f51b5) !important; }
html body .p-inputswitch.is-partial .p-inputswitch-slider { background: color-mix(in srgb, var(--primary-color, #3f51b5) 52%, var(--surface-border, #cbd5e1)) !important; background-color: color-mix(in srgb, var(--primary-color, #3f51b5) 52%, var(--surface-border, #cbd5e1)) !important; }
html body .p-inputswitch.is-partial .p-inputswitch-slider:before { transform: translateX(0.625rem) !important; }
.rc-pv-switch-label { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; font-weight: 400; color: var(--text-primary); line-height: 1.4; }
.rc-help-trigger { position: relative; display: inline-flex; align-items: center; justify-content: center; color: var(--text-color-secondary, var(--text-secondary)); cursor: pointer; line-height: 1; outline: none; overflow: visible !important; margin-left: 0.35rem; transition: color 0.12s ease; }
.rc-help-trigger:hover, .rc-help-trigger:focus-visible, .rc-help-trigger.rc-help-open { color: var(--primary-color, #3f51b5); }
.rc-help-trigger.p-button { margin-left: 0; }
.rc-help-popup { visibility: hidden; opacity: 0; position: absolute; left: 0; bottom: calc(100% + 8px); width: 340px; max-width: calc(100vw - 24px); background-color: var(--surface-overlay-fb, var(--surface-card, #ffffff)); color: var(--text-color, var(--text-primary, #212529)); border: 1px solid var(--surface-border, var(--border-color, #dee2e6)); border-radius: var(--border-radius, 0.375rem); padding: 0.75rem 1rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 400; line-height: 1.45; box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.16); z-index: 99999; pointer-events: none; transition: opacity 0.15s ease, visibility 0.15s ease; white-space: normal; text-align: left; }
.rc-topbar-help-popup { left: auto !important; right: 0 !important; bottom: auto !important; top: calc(100% + 8px) !important; width: 460px !important; max-width: calc(100vw - 24px) !important; }
.rc-help-trigger:hover .rc-help-popup, .rc-help-trigger:focus .rc-help-popup, .rc-help-trigger.rc-help-open .rc-help-popup { visibility: visible !important; opacity: 1 !important; pointer-events: auto !important; }
html.rc-help-portal-ready .rc-help-popup { display: none !important; }
.rc-help-portal { position: fixed; z-index: 2147483000; background-color: var(--surface-overlay-fb, var(--surface-card, #ffffff)); color: var(--text-color, var(--text-primary, #212529)); border: 1px solid var(--surface-border, var(--border-color, #dee2e6)); border-radius: var(--border-radius, 0.375rem); padding: 0.75rem 1rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 400; line-height: 1.45; box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.16); display: none; text-align: left; white-space: normal; pointer-events: auto; max-height: calc(100vh - 24px); overflow-y: auto; }
[data-theme="dark"] .rc-help-portal, [data-hubitat-theme="dark"] .rc-help-portal, [data-theme="dark"] .rc-help-popup, [data-hubitat-theme="dark"] .rc-help-popup { box-shadow: 0 4px 18px 0 rgba(0, 0, 0, 0.42); }
.rc-help-portal code, .rc-help-popup code { font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; font-size: 0.8em; padding: 0.08rem 0.34rem; border-radius: 0.25rem; background: var(--surface-ground, rgba(128, 128, 128, 0.14)); border: 1px solid var(--surface-border, rgba(128, 128, 128, 0.22)); }
.rc-hub-topbar, .rc-hub-topbar-actions, .rc-hub-topbar .home-page-icon-button, #topGearConfigBtn, .rc-topbar-help-trigger { position: relative !important; z-index: 500 !important; pointer-events: auto !important; }
.rc-hub-topbar .home-page-icon-button > .p-button-icon, .rc-hub-topbar .home-page-icon-button > .p-button-label { pointer-events: none; }
.reliability-center:has(.rc-hub-topbar), .mdl-cell:has(.rc-hub-topbar) { position: relative !important; z-index: 500 !important; }
details.hubitat-accordion { overflow: visible; }
details.hubitat-accordion > summary { cursor: pointer; padding: 1.25rem; user-select: none; outline: none; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.75rem; list-style: none !important; font-size: 1.25rem; font-weight: 700; color: var(--text-primary); }
details.hubitat-accordion > summary::-webkit-details-marker, details.hubitat-accordion > summary::marker { display: none !important; content: "" !important; }
details.hubitat-accordion[open] > summary { padding-bottom: 0.75rem; }
.hbm-static-card-header { padding: 1.25rem 1.25rem 0.75rem 1.25rem; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.75rem; font-size: 1.25rem; font-weight: 700; color: var(--text-primary); cursor: default; }
.rc-accordion-body { padding: 0 1.25rem 1.25rem 1.25rem; display: flex; flex-direction: column; gap: 0.75rem; width: 100%; box-sizing: border-box; }
.hubitat-summary-right { display: flex; align-items: center; gap: 0.75rem; margin-left: auto; flex-wrap: wrap; }
.hubitat-accordion-icon { font-size: 0.875rem; color: var(--text-secondary); width: 1rem; text-align: center; display: inline-flex; align-items: center; justify-content: center; flex-shrink: 0; transition: transform 0.18s ease; }
details.hubitat-accordion[open] > summary > .hubitat-accordion-icon, details.hubitat-accordion[open] > summary > .hubitat-summary-right > .hubitat-accordion-icon { transform: rotate(180deg); }
.reliability-healthy-icon { background-color: color-mix(in srgb, var(--green-500, #22c55e) 15%, transparent); color: var(--green-700, #15803d); }
[data-theme="dark"] .reliability-healthy-icon, [data-hubitat-theme="dark"] .reliability-healthy-icon { background-color: color-mix(in srgb, var(--green-400, #4ade80) 20%, transparent); color: var(--green-400, #4ade80); }
.rc-modal-overlay { position: fixed; inset: 0; height: 100%; width: 100%; left: 0; top: 0; display: none; align-items: center; justify-content: center; z-index: 100000; pointer-events: auto; }
.rc-modal-overlay.rc-modal-open { display: flex !important; }
.rc-sensor-mini-btn { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; padding: 0 1rem !important; height: 2.4rem !important; min-height: 2.4rem !important; white-space: nowrap !important; width: auto !important; min-width: 0 !important; }
.rc-meta-pill { display: inline-flex; align-items: center; justify-content: center; vertical-align: middle; gap: 0.375rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 500; padding: 0.25rem 0.75rem; border-radius: 999px; white-space: nowrap; line-height: 1.25; border: 1px solid var(--surface-border, var(--border-color)); background: var(--surface-ground, rgba(128, 128, 128, 0.08)); color: var(--text-color, var(--text-primary)); max-width: none; box-sizing: border-box; }
.rc-meta-pill i { font-size: 0.875rem; line-height: 1; display: inline-flex; align-items: center; opacity: 0.85; flex-shrink: 0; }
.rc-meta-pill span { line-height: 1.25; }
.rc-meta-type { background: var(--highlight-bg, rgba(63, 81, 181, 0.12)); border-color: color-mix(in srgb, var(--primary-color, #3f51b5) 32%, transparent); color: var(--highlight-text-color, var(--primary-color, #3f51b5)); }
.rc-meta-room.is-unassigned { opacity: 0.62; font-style: italic; }
.rc-cfg-acc-badge, .rc-cfg-sub-badge, details.hubitat-accordion > summary .hubitat-summary-right .rc-meta-pill { max-width: 100%; white-space: normal; height: auto; border-radius: 0.75rem; text-align: center; }
''' + "\n" + getBatteryTableExtraCssBlock()
    }
}

String getBatteryTableExtraCssBlock() {
    return '''
.hbm-kpi-clickable { cursor: pointer; transition: border-color 0.14s ease, background-color 0.14s ease; }
.hbm-kpi-clickable:hover { border-color: var(--primary-color, #3f51b5) !important; }
.hbm-kpi-clickable.is-kpi-active { border-color: var(--primary-color, #3f51b5) !important; box-shadow: inset 0 0 0 1px var(--primary-color, #3f51b5); }
.hbm-search-wrap { position: relative; display: inline-flex; align-items: center; min-width: 190px; max-width: 290px; flex: 1 1 220px; }
.hbm-search-wrap > i.hbm-search-ico { position: absolute; left: 0.875rem; color: var(--text-secondary); font-size: 0.875rem; pointer-events: none; z-index: 2; }
.hbm-search-wrap input.p-inputtext.hbm-search-input { padding: 0.375rem 2rem 0.375rem 2.25rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; height: 2.4rem !important; min-height: 2.4rem !important; border-radius: 1.5rem !important; width: 100% !important; box-sizing: border-box !important; }
.hbm-table-scroll { width: 100%; overflow-x: auto; box-sizing: border-box; background: var(--bg-primary); }
table.hbm-table.p-datatable-table { width: 100%; border-collapse: separate; border-spacing: 0; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; color: var(--text-primary); }
table.hbm-table.p-datatable-table thead th { text-align: left; font-weight: 600; font-size: 1rem; color: var(--text-primary); background: var(--th-sticky-bg); border-top: none !important; border-left: none !important; border-right: none !important; white-space: nowrap; user-select: none; }
table.hbm-table.p-datatable-table thead tr.hbm-col-hdr-row th { position: sticky; top: 0; z-index: 12; background: var(--th-sticky-bg); padding: 0.75rem 1rem 0.375rem 1rem; border-bottom: none !important; vertical-align: top; }
table.hbm-table.p-datatable-table thead tr.hbm-col-flt-row th { position: sticky; top: var(--hbm-hdr-r1-h, 46px); z-index: 11; background: var(--th-sticky-bg) !important; padding: 0.25rem 1rem 0.75rem 1rem; border-bottom: 1px solid var(--surface-border, var(--border-color)) !important; font-weight: 400; cursor: default; vertical-align: middle; }
table.hbm-table.p-datatable-table thead th.rc-sortable-th { cursor: pointer; transition: background-color 0.12s ease, color 0.12s ease; }
table.hbm-table.p-datatable-table thead th.rc-sortable-th:hover { background: var(--th-sticky-hover-bg) !important; }
table.hbm-table.p-datatable-table thead th.rc-sortable-th.is-sorted { background: var(--th-sticky-sorted-bg) !important; color: var(--highlight-text-color, var(--primary-color, #3f51b5)); }
table.hbm-table.p-datatable-table thead th .rc-th-inner { display: inline-flex; align-items: center; gap: 0.5rem; width: 100%; }
table.hbm-table.p-datatable-table thead th .rc-sort-ico { font-size: 0.75rem; opacity: 0.5; margin-left: auto; flex-shrink: 0; }
table.hbm-table.p-datatable-table thead th.is-sorted .rc-sort-ico { opacity: 1; }
.hbm-col-sub { font-size: 0.75rem; font-weight: 400; color: var(--text-secondary); margin-top: 0.125rem; }
.hbm-hdr-flt-group { display: flex; flex-wrap: wrap; align-items: center; gap: 0.5rem; width: 100%; min-width: 0; }
.hbm-hdr-flt-dd { flex: 0 0 auto; width: auto; min-width: 148px; max-width: 100%; }
.hbm-hdr-flt-dd .rc-pv-dropdown-bulk { min-width: 148px !important; width: auto !important; }
.hbm-hdr-flt-dd.is-bat-combo { flex: 0 0 auto; width: auto !important; min-width: 9.25rem; max-width: 100%; }
.hbm-hdr-flt-dd.is-bat-combo .rc-pv-dropdown-bulk { min-width: 9.25rem !important; width: auto !important; }
.hbm-hdr-in-wrap { position: relative; display: inline-flex; align-items: center; flex: 1 1 155px; min-width: 148px; width: auto; }
.hbm-combo-panel-hdr { padding: 0.625rem 0.75rem; border-bottom: 1px solid var(--surface-border, var(--border-color)); background: var(--surface-ground, rgba(128, 128, 128, 0.05)); }
.hbm-combo-in-wrap { position: relative; display: flex; align-items: center; width: 100%; }
th.hbm-col-battery, td.hbm-col-battery { width: 1%; white-space: nowrap; }
th.hbm-col-trend, td.hbm-col-trend { width: 1%; white-space: nowrap; }
th.hbm-col-graph, td.hbm-col-graph { width: 1%; white-space: nowrap; }
th.hbm-col-cmp-sel, td.hbm-col-cmp-sel { width: 1%; white-space: nowrap; }
.hbm-hdr-in-ico { position: absolute; left: 0.875rem; font-size: 0.875rem; color: var(--text-secondary); pointer-events: none; z-index: 2; }
input.hbm-hdr-in, input.p-inputtext.hbm-hdr-in { height: 2.4rem !important; min-height: 2.4rem !important; margin: 0 !important; padding: 0 2rem 0 2.25rem !important; line-height: 1.25 !important; box-sizing: border-box !important; border-radius: 1.5rem !important; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--bg-primary) !important; color: var(--text-primary) !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; font-weight: 400 !important; width: 100% !important; min-width: 112px !important; outline: none; }
input.hbm-hdr-in:placeholder-shown, input.p-inputtext.hbm-hdr-in:placeholder-shown { padding-right: 0.75rem !important; }
input.hbm-hdr-in:focus, input.p-inputtext.hbm-hdr-in:focus { border-color: var(--primary-color, #3f51b5) !important; }
input.hbm-hdr-in.is-filled, input.p-inputtext.hbm-hdr-in.is-filled { border: 1.5px solid var(--primary-color, #3f51b5) !important; font-weight: 600 !important; background: color-mix(in srgb, var(--primary-color, #3f51b5) 10%, var(--bg-primary)) !important; }
.hbm-hdr-clear-btn { position: absolute; right: 0.5rem; border: none !important; background: transparent !important; color: var(--text-secondary); cursor: pointer; padding: 0.25rem; display: none; align-items: center; justify-content: center; font-family: inherit; font-size: 0.875rem; z-index: 2; line-height: 1; }
.hbm-hdr-clear-btn:hover { color: var(--text-primary); }
.rc-pv-dropdown-bulk { height: 2.4rem !important; min-height: 2.4rem !important; width: auto !important; min-width: 120px !important; background: var(--bg-primary) !important; border: 1px solid var(--surface-border, var(--border-color)) !important; border-radius: 1.5rem !important; align-items: center !important; box-shadow: none !important; }
.rc-pv-dropdown-bulk .p-dropdown-label { width: auto !important; flex: 1 1 auto !important; height: auto !important; align-self: center !important; padding: 0 0.25rem 0 0.875rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; font-weight: 400 !important; line-height: 1.25 !important; color: var(--text-primary) !important; }
.rc-pv-dropdown-bulk .p-dropdown-trigger { width: 2rem !important; }
.rc-pv-dropdown-bulk.p-focus, .rc-pv-dropdown-bulk:focus-within { border-color: var(--primary-color, #3f51b5) !important; }
.rc-pv-dropdown-bulk.is-filled { border: 1.5px solid var(--primary-color, #3f51b5) !important; background: color-mix(in srgb, var(--primary-color, #3f51b5) 10%, var(--bg-primary)) !important; }
.rc-pv-dropdown-bulk.is-filled .p-dropdown-label { font-weight: 600 !important; }
.rc-filter-toggle-active { background: var(--primary-color, #3f51b5) !important; color: var(--primary-color-text, #ffffff) !important; border-color: var(--primary-color, #3f51b5) !important; }
.rc-pv-opt-inner { display: inline-flex; align-items: center; gap: 0.5rem; min-width: 0; max-width: 100%; vertical-align: middle; }
.rc-pv-opt-txt { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rc-pv-opt-ico { width: 1.05rem; text-align: center; font-size: 0.875rem; flex-shrink: 0; }
.rc-pv-opt-ico.is-ok { color: var(--green-600, #16a34a); }
.rc-pv-opt-ico.is-low { color: var(--yellow-600, #d97706); }
.rc-pv-opt-ico.is-crit { color: var(--red-600, #dc2626); }
.rc-pv-opt-ico.is-stale { color: var(--orange-500, #f97316); }
.rc-pv-opt-ico.is-muted { color: var(--text-secondary); opacity: 0.85; }
[data-theme="dark"] .rc-pv-opt-ico.is-ok, [data-hubitat-theme="dark"] .rc-pv-opt-ico.is-ok { color: var(--green-400, #4ade80); }
[data-theme="dark"] .rc-pv-opt-ico.is-low, [data-hubitat-theme="dark"] .rc-pv-opt-ico.is-low { color: var(--yellow-400, #facc15); }
[data-theme="dark"] .rc-pv-opt-ico.is-crit, [data-hubitat-theme="dark"] .rc-pv-opt-ico.is-crit { color: var(--red-400, #f87171); }
[data-theme="dark"] .rc-pv-opt-ico.is-stale, [data-hubitat-theme="dark"] .rc-pv-opt-ico.is-stale { color: var(--orange-300, #fdba74); }
table.hbm-table.p-datatable-table tbody td { padding: 0.75rem 1rem; border-top: none !important; border-left: none !important; border-right: none !important; border-bottom: 1px solid var(--surface-border, var(--border-color)); vertical-align: middle; }
table.hbm-table.p-datatable-table tbody tr:last-child td { border-bottom: none; }
table.hbm-table.p-datatable-table tbody tr:hover td { background: var(--surface-hover, rgba(128, 128, 128, 0.08)); }
.hbm-dev-link { color: var(--text-primary); text-decoration: none; font-weight: 500; background: transparent !important; border: none !important; padding: 0 !important; margin: 0 !important; font-family: inherit; font-size: inherit; cursor: pointer; text-align: left; line-height: 1.35; }
.hbm-dev-link:hover { color: var(--primary-color, #3f51b5); text-decoration: underline; }
.hbm-bat-cell { display: inline-flex; align-items: center; gap: 0.5rem; white-space: nowrap; }
.hbm-graph-cell { display: inline-flex; align-items: center; gap: 0.5rem; white-space: nowrap; }
.hbm-spark-btn { display: inline-flex; align-items: center; justify-content: center; background: transparent !important; border: none !important; padding: 0.125rem 0.25rem !important; margin: 0 !important; font-family: inherit; cursor: pointer; border-radius: 0.375rem; transition: background-color 0.12s ease; }
.hbm-spark-btn:hover { background: var(--surface-hover, rgba(128, 128, 128, 0.12)) !important; }
.hbm-spark-svg { width: 56px; height: 18px; display: block; overflow: visible; }
.hbm-row-graph-btn { width: 2rem; height: 2rem; border-radius: 999px; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--bg-primary) !important; color: var(--text-secondary); display: inline-flex; align-items: center; justify-content: center; cursor: pointer; padding: 0 !important; font-family: inherit; font-size: 0.875rem; flex-shrink: 0; transition: border-color 0.12s ease, color 0.12s ease, background-color 0.12s ease; }
.hbm-row-graph-btn:hover { border-color: var(--primary-color, #3f51b5) !important; color: var(--primary-color, #3f51b5) !important; background: color-mix(in srgb, var(--primary-color, #3f51b5) 10%, var(--bg-primary)) !important; }
.hbm-graph-dialog { width: min(960px, calc(100vw - 24px)) !important; max-width: calc(100vw - 24px) !important; max-height: calc(100vh - 28px) !important; background: var(--bg-primary) !important; color: var(--text-primary) !important; border: 1px solid var(--surface-border, var(--border-color)) !important; border-radius: var(--border-radius, 0.5rem) !important; box-shadow: 0 12px 36px rgba(0, 0, 0, 0.28) !important; overflow: hidden !important; }
.hbm-graph-dialog .p-dialog-header { padding: 1rem 1.25rem !important; border-bottom: 1px solid var(--surface-border, var(--border-color)) !important; display: flex !important; align-items: center !important; justify-content: space-between !important; gap: 0.75rem !important; background: var(--bg-primary) !important; }
.hbm-graph-dialog .p-dialog-content { padding: 1.25rem !important; overflow-y: auto !important; display: flex !important; flex-direction: column !important; gap: 1rem !important; background: var(--bg-primary) !important; }
.hbm-graph-toolbar { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 0.75rem; width: 100%; }
.hbm-graph-range-wrap { display: inline-flex; align-items: center; min-width: 12rem; }
.hbm-graph-range-wrap .rc-pv-dropdown-bulk { contain: none !important; min-width: 12rem !important; width: auto !important; }
.hbm-graph-range-wrap .rc-pv-opt-txt { overflow: visible !important; text-overflow: clip !important; }
.hbm-graph-trend-wrap { display: inline-flex; align-items: center; gap: 0.5rem; margin-left: auto; flex-wrap: wrap; }
.hbm-graph-trend-lbl { font-size: 0.875rem; font-weight: 500; color: var(--text-secondary); white-space: nowrap; }
.hbm-trend-cell.hbm-graph-trend-pill { min-width: 0 !important; width: auto !important; gap: 0.5rem; }
.hbm-range-pills { display: inline-flex; flex-wrap: wrap; align-items: center; gap: 0.5rem; }
.hbm-range-pill { height: 2.4rem; padding: 0 1rem; border-radius: 999px; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--bg-primary) !important; color: var(--text-primary); font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 500; line-height: 1; cursor: pointer; display: inline-flex; align-items: center; justify-content: center; gap: 0.375rem; transition: all 0.12s ease; }
.hbm-range-pill:hover { border-color: var(--primary-color, #3f51b5) !important; }
.hbm-range-pill.is-active { background: var(--primary-color, #3f51b5) !important; border-color: var(--primary-color, #3f51b5) !important; color: var(--primary-color-text, #ffffff) !important; font-weight: 600; }
.hbm-chart-stage { position: relative; width: 100%; height: 320px; min-height: 260px; border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background: var(--surface-ground, rgba(128, 128, 128, 0.04)); padding: 0.75rem; box-sizing: border-box; }
.hbm-legend-wrap { display: flex; flex-wrap: wrap; align-items: center; gap: 0.5rem; max-height: 112px; overflow-y: auto; padding: 0.25rem 0; }
.hbm-legend-chip { display: inline-flex; align-items: center; justify-content: center; vertical-align: middle; gap: 0.375rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 500; line-height: 1.25; padding: 0.25rem 0.75rem; border-radius: 999px; border: 1px solid var(--surface-border, var(--border-color)); background: var(--bg-primary); color: var(--text-primary); cursor: pointer; user-select: none; transition: opacity 0.12s ease, border-color 0.12s ease; }
.hbm-legend-chip:hover { border-color: var(--primary-color, #3f51b5); }
.hbm-legend-chip.is-hidden-series { opacity: 0.42; text-decoration: line-through; }
.hbm-legend-dot { width: 0.58rem; height: 0.58rem; border-radius: 50%; flex-shrink: 0; }
.hbm-status-pill { display: inline-flex; align-items: center; justify-content: space-between; vertical-align: middle; gap: 0.5rem; font-size: 0.875rem; font-weight: 600; padding: 0.25rem 0.75rem; border-radius: 999px; white-space: nowrap; line-height: 1.25; font-variant-numeric: tabular-nums; box-sizing: border-box; outline: none; }
.hbm-status-pill.has-repl-info { cursor: help; transition: filter 0.12s ease, box-shadow 0.12s ease; }
.hbm-status-pill.has-repl-info:hover, .hbm-status-pill.has-repl-info:focus-visible { filter: brightness(0.96); box-shadow: 0 0 0 1px color-mix(in srgb, currentColor 32%, transparent); }
[data-theme="dark"] .hbm-status-pill.has-repl-info:hover, [data-theme="dark"] .hbm-status-pill.has-repl-info:focus-visible, [data-hubitat-theme="dark"] .hbm-status-pill.has-repl-info:hover, [data-hubitat-theme="dark"] .hbm-status-pill.has-repl-info:focus-visible { filter: brightness(1.08); }
.hbm-bat-cell .hbm-status-pill { min-width: 9.25rem; width: auto; justify-content: space-between; }
tbody.is-compound-status .hbm-bat-cell .hbm-status-pill { min-width: 12.75rem; width: auto; }
.hbm-pill-left { display: inline-flex; align-items: center; gap: 0.375rem; min-width: 0; }
.hbm-status-pill i { font-size: 0.875rem; line-height: 1; display: inline-flex; align-items: center; flex-shrink: 0; }
.hbm-pill-sep { opacity: 0.52; font-weight: 400; }
.hbm-pill-pct { font-weight: 700; font-variant-numeric: tabular-nums; margin-left: auto; }
.hbm-status-pill.st-ok { background: color-mix(in srgb, var(--green-500, #22c55e) 15%, transparent); color: var(--green-700, #15803d); }
.hbm-status-pill.st-low { background: color-mix(in srgb, var(--yellow-500, #eab308) 18%, transparent); color: var(--yellow-800, #92400e); }
.hbm-status-pill.st-critical { background: color-mix(in srgb, var(--red-500, #ef4444) 16%, transparent); color: var(--red-700, #b91c1c); }
.hbm-status-pill.st-stale { background: color-mix(in srgb, var(--orange-500, #f97316) 16%, transparent); color: var(--orange-800, #9a3412); }
.hbm-status-pill.st-unknown { background: var(--surface-ground, rgba(128, 128, 128, 0.14)); color: var(--text-secondary); }
[data-theme="dark"] .hbm-status-pill.st-ok, [data-hubitat-theme="dark"] .hbm-status-pill.st-ok { color: var(--green-400, #4ade80); }
[data-theme="dark"] .hbm-status-pill.st-low, [data-hubitat-theme="dark"] .hbm-status-pill.st-low { color: var(--yellow-300, #fde047); }
[data-theme="dark"] .hbm-status-pill.st-critical, [data-hubitat-theme="dark"] .hbm-status-pill.st-critical { color: var(--red-400, #f87171); }
[data-theme="dark"] .hbm-status-pill.st-stale, [data-hubitat-theme="dark"] .hbm-status-pill.st-stale { color: var(--orange-300, #fdba74); }
.hbm-act-stale { color: var(--orange-700, #c2410c); font-weight: 600; }
[data-theme="dark"] .hbm-act-stale, [data-hubitat-theme="dark"] .hbm-act-stale { color: var(--orange-300, #fdba74); }
.hbm-trend-cell { display: inline-flex; align-items: center; justify-content: space-between; vertical-align: middle; gap: 0.625rem; min-width: 12.75rem; white-space: nowrap; font-variant-numeric: tabular-nums; font-size: 0.875rem; font-weight: 600; line-height: 1.25; cursor: help; padding: 0.25rem 0.75rem; border-radius: 999px; box-sizing: border-box; outline: none; transition: filter 0.12s ease, box-shadow 0.12s ease; }
.hbm-trend-cell:hover, .hbm-trend-cell:focus-visible { filter: brightness(0.96); box-shadow: 0 0 0 1px color-mix(in srgb, currentColor 32%, transparent); }
[data-theme="dark"] .hbm-trend-cell:hover, [data-theme="dark"] .hbm-trend-cell:focus-visible, [data-hubitat-theme="dark"] .hbm-trend-cell:hover, [data-hubitat-theme="dark"] .hbm-trend-cell:focus-visible { filter: brightness(1.08); }
.hbm-trend-cell i { font-size: 0.875rem; line-height: 1; display: inline-flex; align-items: center; flex-shrink: 0; }
.hbm-trend-cell.tr-fast { background: color-mix(in srgb, var(--red-500, #ef4444) 16%, transparent); color: var(--red-700, #b91c1c); }
.hbm-trend-cell.tr-draining { background: color-mix(in srgb, var(--yellow-500, #eab308) 18%, transparent); color: var(--yellow-800, #92400e); }
.hbm-trend-cell.tr-stable { background: color-mix(in srgb, var(--green-500, #22c55e) 15%, transparent); color: var(--green-700, #15803d); }
.hbm-trend-cell.tr-collecting { background: var(--surface-ground, rgba(128, 128, 128, 0.14)); color: var(--text-secondary); font-weight: 500; }
.hbm-trend-eta { font-size: 0.875rem; font-weight: 700; font-variant-numeric: tabular-nums; margin-left: auto; }
[data-theme="dark"] .hbm-trend-cell.tr-fast, [data-hubitat-theme="dark"] .hbm-trend-cell.tr-fast { color: var(--red-400, #f87171); }
[data-theme="dark"] .hbm-trend-cell.tr-draining, [data-hubitat-theme="dark"] .hbm-trend-cell.tr-draining { color: var(--yellow-300, #fde047); }
[data-theme="dark"] .hbm-trend-cell.tr-stable, [data-hubitat-theme="dark"] .hbm-trend-cell.tr-stable { color: var(--green-400, #4ade80); }
.hbm-trd-pop { display: flex; flex-direction: column; gap: 0.75rem; font-variant-numeric: tabular-nums; }
.hbm-trd-pop-hdr { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 0.5rem; padding-bottom: 0.5rem; border-bottom: 1px solid var(--surface-border, var(--border-color)); }
.hbm-trd-pop-title { font-weight: 700; font-size: 1rem; color: var(--text-primary); word-break: break-word; min-width: 0; }
.hbm-trd-pop-badge { display: inline-flex; align-items: center; justify-content: center; vertical-align: middle; gap: 0.375rem; font-size: 0.75rem; font-weight: 600; padding: 0.2rem 0.65rem; border-radius: 999px; white-space: nowrap; flex-shrink: 0; line-height: 1.25; }
.hbm-trd-pop-badge i { font-size: 0.75rem; line-height: 1; display: inline-flex; align-items: center; }
.hbm-trd-pop-badge.is-fast { background: color-mix(in srgb, var(--red-500, #ef4444) 16%, transparent); color: var(--red-700, #b91c1c); }
.hbm-trd-pop-badge.is-draining { background: color-mix(in srgb, var(--yellow-500, #eab308) 18%, transparent); color: var(--yellow-800, #92400e); }
.hbm-trd-pop-badge.is-stale { background: color-mix(in srgb, var(--orange-500, #f97316) 16%, transparent); color: var(--orange-800, #9a3412); }
.hbm-trd-pop-badge.is-stable { background: color-mix(in srgb, var(--green-500, #22c55e) 15%, transparent); color: var(--green-700, #15803d); }
.hbm-trd-pop-badge.is-collecting { background: var(--surface-ground, rgba(128, 128, 128, 0.14)); color: var(--text-secondary); }
[data-theme="dark"] .hbm-trd-pop-badge.is-fast, [data-hubitat-theme="dark"] .hbm-trd-pop-badge.is-fast { color: var(--red-400, #f87171); }
[data-theme="dark"] .hbm-trd-pop-badge.is-draining, [data-hubitat-theme="dark"] .hbm-trd-pop-badge.is-draining { color: var(--yellow-300, #fde047); }
[data-theme="dark"] .hbm-trd-pop-badge.is-stale, [data-hubitat-theme="dark"] .hbm-trd-pop-badge.is-stale { color: var(--orange-300, #fdba74); }
[data-theme="dark"] .hbm-trd-pop-badge.is-stable, [data-hubitat-theme="dark"] .hbm-trd-pop-badge.is-stable { color: var(--green-400, #4ade80); }
.hbm-trd-pop-rates { display: grid; grid-template-columns: repeat(3, 1fr); gap: 0.36rem; }
.hbm-trd-pop-rate-box { display: flex; flex-direction: column; align-items: center; gap: 0.12rem; padding: 0.4rem 0.3rem; border-radius: 0.42rem; border: 1px solid var(--surface-border, var(--border-color)); background: var(--surface-ground, rgba(128, 128, 128, 0.05)); }
.hbm-trd-pop-rate-box.is-active { border-color: var(--primary-color, #3f51b5); background: color-mix(in srgb, var(--primary-color, #3f51b5) 10%, var(--bg-primary)); }
.hbm-trd-pop-rate-lbl { font-size: 0.75rem; font-weight: 600; text-transform: uppercase; letter-spacing: 0.03em; color: var(--text-secondary); line-height: 1.15; }
.hbm-trd-pop-rate-val { font-size: 0.875rem; font-weight: 700; color: var(--text-primary); line-height: 1.25; }
.hbm-trd-pop-rows { display: flex; flex-direction: column; gap: 0.3rem; font-size: 0.875rem; }
.hbm-trd-pop-row { display: flex; align-items: baseline; justify-content: space-between; gap: 0.6rem; }
.hbm-trd-pop-k { color: var(--text-secondary); white-space: nowrap; }
.hbm-trd-pop-v { font-weight: 600; color: var(--text-primary); text-align: right; }
.hbm-trd-pop-v.is-crit { color: var(--red-600, #dc2626); }
[data-theme="dark"] .hbm-trd-pop-v.is-crit, [data-hubitat-theme="dark"] .hbm-trd-pop-v.is-crit { color: var(--red-400, #f87171); }
.hbm-trd-pop-note { font-size: 0.875rem; color: var(--text-secondary); line-height: 1.45; }
.hbm-saved-tick { font-size: 0.875rem; color: var(--green-600, #16a34a); opacity: 0; transition: opacity 0.18s ease; margin-left: 0.3rem; }
.hbm-saved-tick.is-visible { opacity: 1; }
.hbm-rollup-bar { display: flex; flex-wrap: wrap; align-items: center; gap: 0.5rem; padding: 0.625rem 1rem; border-radius: var(--border-radius, 0.5rem); border: 1px solid var(--surface-border, var(--border-color)); background: var(--surface-ground, rgba(128, 128, 128, 0.05)); font-size: 0.875rem; }
.hbm-type-cell-wrap { display: inline-flex; align-items: center; gap: 0.25rem; white-space: nowrap; }
.hbm-cmp-page-shell { width: 100%; max-width: 1720px; margin: 0 auto; padding: 1.25rem 1.5rem 1.5rem 1.5rem; box-sizing: border-box; }
#hbmCompareRoot.hbm-inline-fullscreen { position: fixed !important; inset: 0 !important; width: 100vw !important; height: 100vh !important; max-width: none !important; z-index: 100020 !important; background: var(--surface-ground, var(--bg-primary)) !important; overflow-y: auto !important; padding: 1.25rem 1.5rem 1.5rem 1.5rem !important; margin: 0 !important; box-sizing: border-box !important; }
#hbmCompareRoot.hbm-inline-fullscreen > * { max-width: 1720px; margin-left: auto; margin-right: auto; }
.hbm-cmp-fs-titlebar { display: none; align-items: center; gap: 0.5rem; min-width: 0; }
.hbm-is-fullscreen .hbm-cmp-fs-titlebar, .hbm-inline-fullscreen .hbm-cmp-fs-titlebar, .hbm-no-host-bar .hbm-cmp-fs-titlebar { display: flex; }
.hbm-cmp-chart-stage { position: relative; width: 100%; height: 480px; min-height: 360px; border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background: var(--surface-ground, rgba(128, 128, 128, 0.04)); padding: 0.75rem; box-sizing: border-box; }
.hbm-is-fullscreen .hbm-cmp-chart-stage, .hbm-inline-fullscreen .hbm-cmp-chart-stage { height: min(62vh, 640px); min-height: 420px; }
.hbm-cmp-toggle-cell { display: inline-flex; align-items: center; gap: 0.5rem; white-space: nowrap; }
.hbm-cmp-series-dot { width: 0.75rem; height: 0.75rem; border-radius: 50%; flex-shrink: 0; border: 1px solid rgba(0, 0, 0, 0.14); box-sizing: border-box; transition: opacity 0.12s ease; }
.hbm-cmp-series-dot.is-off { background: transparent !important; border: 1.5px dashed var(--text-secondary); opacity: 0.45; }
tr.hbm-cmp-row-off td:not(:first-child) { opacity: 0.68; }
.hbm-hdr-cmp-btn { height: 2.4rem !important; min-height: 2.4rem !important; padding: 0 1rem !important; border-radius: 1.5rem !important; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--bg-primary) !important; color: var(--text-primary) !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; font-weight: 500 !important; display: inline-flex !important; align-items: center !important; justify-content: center !important; gap: 0.5rem !important; cursor: pointer !important; white-space: nowrap !important; box-shadow: none !important; transition: border-color 0.12s ease, color 0.12s ease, background-color 0.12s ease; }
.hbm-hdr-cmp-btn:hover { border-color: var(--primary-color, #3f51b5) !important; color: var(--primary-color, #3f51b5) !important; background: color-mix(in srgb, var(--primary-color, #3f51b5) 10%, var(--bg-primary)) !important; }
details.hbm-modal-urls-acc { border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background: var(--surface-ground, rgba(128, 128, 128, 0.06)); overflow: visible; margin: 0; }
details.hbm-modal-urls-acc > summary { cursor: pointer; user-select: none; outline: none; padding: 0.75rem 1rem; font-size: 1rem; font-weight: 600; color: var(--text-primary); display: flex; align-items: center; justify-content: space-between; gap: 0.5rem; list-style: none !important; }
details.hbm-modal-urls-acc > summary::-webkit-details-marker, details.hbm-modal-urls-acc > summary::marker { display: none !important; content: "" !important; }
details.hbm-modal-urls-acc[open] > summary { border-bottom: 1px solid var(--surface-border, var(--border-color)); }
details.hbm-modal-urls-acc[open] > summary .hubitat-accordion-icon { transform: rotate(180deg); }
.hbm-modal-urls-body { padding: 1rem; display: flex; flex-direction: column; gap: 1rem; background: var(--bg-primary); border-bottom-left-radius: var(--border-radius, 0.5rem); border-bottom-right-radius: var(--border-radius, 0.5rem); }
.hbm-modal-urls-body input.p-inputtext { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; height: 2.75rem !important; min-height: 2.75rem !important; padding: 0.5rem 1rem !important; }
'''
}

String getSharedJsPrelude() {
    return getCachedStaticString("sharedJsPrelude") {
        '''
function escapeHtml(s){return s!==null&&s!==undefined?String(s).replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;").replace(/'/g,"&#039;"):"";}
function byId(id){return document.getElementById(id);}
function mkEl(t,c){var e=document.createElement(t);if(c)e.className=c;return e;}
function natCmp(a,b){return String(a||"").localeCompare(String(b||""),"da",{numeric:true,sensitivity:"base"});}
function ensurePvOutsideListeners(){if(window._pvDropdownOutsideBound)return;window._pvDropdownOutsideBound=true;document.addEventListener("click",function(e){document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(dd){if(!dd.contains(e.target)&&(!dd._pvPanel||!dd._pvPanel.contains(e.target))&&dd._pvClose)dd._pvClose();});},true);document.addEventListener("keydown",function(e){var k=e&&(e.key||e.code||"");if(k==="Escape"||k==="Esc"||(e&&e.keyCode===27)){var openDds=document.querySelectorAll(".p-dropdown.p-overlay-open");if(openDds.length>0){e.preventDefault();e.stopPropagation();openDds.forEach(function(dd){if(dd._pvClose)dd._pvClose();});}}},true);window.addEventListener("resize",function(){document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(dd){if(dd._pvPosition)dd._pvPosition();});});window.addEventListener("scroll",function(e){document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(dd){if(dd._pvPanel&&e&&e.target&&dd._pvPanel.contains(e.target))return;if(dd._pvPosition)dd._pvPosition();});},true);}
window.initHubitatPrimeSwitches=function(rootEl){var root=rootEl||document;if(!window._pvSwitchFormFlushBound){window._pvSwitchFormFlushBound=true;document.addEventListener("submit",function(){document.querySelectorAll(".p-inputswitch").forEach(function(sw){if(sw._pvSyncState)sw._pvSyncState();});},true);}root.querySelectorAll("label.mdl-switch").forEach(function(swLabel){if(swLabel.closest&&swLabel.closest(".capability"))return;var cb=swLabel.querySelector('input[type="checkbox"]');if(!cb)return;var txtEl=swLabel.querySelector(".mdl-switch__label"),labelHtml=txtEl?txtEl.innerHTML:"",rowWrap=mkEl("div","flex align-items-center py-1"),isChecked=Boolean(cb.checked),isDisabled=Boolean(cb.disabled),pvSwitch=mkEl("div","p-inputswitch p-component p-inputswitch-fixed-width mr-3"+(isChecked?" p-highlight":"")+(isDisabled?" p-disabled":""));pvSwitch.setAttribute("data-pc-name","inputswitch");pvSwitch.setAttribute("data-pc-section","root");pvSwitch.style.position="relative";cb.classList.remove("mdl-switch__input");cb.classList.add("p-inputswitch-input");cb.setAttribute("role","switch");cb.setAttribute("aria-checked",isChecked?"true":"false");var slider=mkEl("span","p-inputswitch-slider");swLabel.parentNode.insertBefore(rowWrap,swLabel);swLabel.querySelectorAll('input[type="hidden"]').forEach(function(hid){rowWrap.appendChild(hid);});pvSwitch.appendChild(cb);pvSwitch.appendChild(slider);rowWrap.appendChild(pvSwitch);if(labelHtml){var newLbl=mkEl("label","ml-1 cursor-pointer pl-2 rc-pv-switch-label"+(isDisabled?" is-disabled":""));if(cb.id)newLbl.setAttribute("for",cb.id);newLbl.innerHTML=labelHtml;rowWrap.appendChild(newLbl);}swLabel.remove();});root.querySelectorAll(".p-inputswitch").forEach(function(pvSwitch){if(pvSwitch._pvSwitchBound||(pvSwitch.closest&&pvSwitch.closest(".rc-cfg-picker-box")))return;pvSwitch._pvSwitchBound=true;var cb=pvSwitch.querySelector('input[type="checkbox"]');if(!cb)return;function syncHiddenBoolInputs(checked){var rawNm=String(cb.getAttribute("name")||cb.getAttribute("id")||""),lbIdx=rawNm.indexOf("["),rbIdx=rawNm.lastIndexOf("]"),settingKey=(lbIdx>0&&rbIdx>lbIdx)?rawNm.substring(lbIdx+1,rbIdx):rawNm;if(!settingKey)return;var valStr=checked?"true":"false";document.querySelectorAll('input[type="hidden"][name="settings['+settingKey+']"],input[type="hidden"][name="'+settingKey+'"]').forEach(function(hid){hid.value=valStr;hid.setAttribute("value",valStr);});}function sync(){var c=Boolean(cb.checked),d=Boolean(cb.disabled);pvSwitch.classList.toggle("p-highlight",c);pvSwitch.classList.toggle("p-disabled",d);pvSwitch.setAttribute("data-p-highlight",c?"true":"false");cb.setAttribute("aria-checked",c?"true":"false");syncHiddenBoolInputs(c);}pvSwitch._pvSyncState=sync;cb.addEventListener("change",sync);cb.addEventListener("click",function(){setTimeout(sync,0);});sync();});};
window._rcPvChevronSvg='<svg width="14" height="14" viewBox="0 0 14 14" fill="none" xmlns="http://www.w3.org/2000/svg" class="p-icon p-dropdown-trigger-icon" aria-hidden="true"><path d="M7.017 10.4a.8.8 0 0 1-.56-.23L1.14 4.85a.75.75 0 0 1 1.13-1.1l4.75 4.72 4.75-4.72a.75.75 0 1 1 1.13 1.06L7.58 10.13a.8.8 0 0 1-.56.27Z" fill="currentColor"/></svg>';
window.initHubitatPrimeDropdowns=function(rootEl){var root=rootEl||document;ensurePvOutsideListeners();document.querySelectorAll(".p-dropdown-panel").forEach(function(p){if(p._pvOwnerSelect&&!document.body.contains(p._pvOwnerSelect)&&p.parentNode)p.parentNode.removeChild(p);});function renderOptContent(elTarget,opt){if(!opt){elTarget.textContent="";return;}var ico=opt.getAttribute?String(opt.getAttribute("data-icon")||"").trim():"",icls=opt.getAttribute?String(opt.getAttribute("data-icon-cls")||"").trim():"";if(ico&&/^[a-z0-9 -]+$/i.test(ico)){var clsOk=(icls&&/^[a-z0-9 _-]+$/i.test(icls))?(" "+icls):"";elTarget.innerHTML='<span class="rc-pv-opt-inner"><i class="fa-regular '+ico+clsOk+' rc-pv-opt-ico" aria-hidden="true"></i><span class="rc-pv-opt-txt">'+escapeHtml(opt.textContent||"")+"</span></span>";}else{elTarget.textContent=opt.textContent||"";}}root.querySelectorAll("select.rc-pv-select").forEach(function(sel){if(sel.multiple||sel.getAttribute("data-pv-skip")==="1")return;if(sel._pvDropdown){if(sel._pvSync)sel._pvSync();return;}var isCompact=sel.classList.contains("rc-pv-select-compact"),isCell=sel.classList.contains("rc-pv-select-cell"),isHdr=sel.classList.contains("rc-pv-select-bulk"),sizeCls=isCell?"rc-pv-dropdown-cell":(isHdr?"rc-pv-dropdown-bulk":(isCompact?"rc-pv-dropdown-compact":"w-full")),dd=mkEl("div","p-dropdown p-component p-inputwrapper p-inputwrapper-filled border-round-3xl "+sizeCls),labelSpan=mkEl("span","p-dropdown-label p-inputtext"),triggerDiv=mkEl("div","p-dropdown-trigger"),panel=mkEl("div","p-dropdown-panel p-component"),itemsWrapper=mkEl("div","p-dropdown-items-wrapper"),ul=mkEl("ul","p-dropdown-items"),renderedSig="";dd.style.position="relative";labelSpan.setAttribute("tabindex","0");labelSpan.setAttribute("role","combobox");labelSpan.setAttribute("aria-haspopup","listbox");labelSpan.setAttribute("aria-expanded","false");if(sel.getAttribute("aria-label"))labelSpan.setAttribute("aria-label",sel.getAttribute("aria-label"));triggerDiv.innerHTML=window._rcPvChevronSvg;dd.appendChild(labelSpan);dd.appendChild(triggerDiv);panel.style.cssText="display:none;position:fixed;z-index:100025";panel._pvOwnerSelect=sel;itemsWrapper.style.cssText="max-height:260px;overflow-y:auto";ul.setAttribute("role","listbox");itemsWrapper.appendChild(ul);panel.appendChild(itemsWrapper);document.body.appendChild(panel);sel.classList.add("p-hidden-accessible");sel.style.display="none";sel.parentNode.insertBefore(dd,sel.nextSibling);sel._pvDropdown=dd;dd._pvPanel=panel;function getOptSig(){var parts=[];for(var i=0;i<sel.options.length;i++){var op=sel.options[i];parts.push(op.value+"::"+op.textContent+"::"+(op.getAttribute("data-icon")||"")+"::"+(op.getAttribute("data-icon-cls")||""));}return parts.join("|");}function syncFromSelect(){var o=sel.options[sel.selectedIndex]||sel.options[0];renderOptContent(labelSpan,o);dd.classList.toggle("p-disabled",Boolean(sel.disabled));dd.classList.toggle("is-filled",sel.getAttribute("data-pv-unit")!=="1"&&(sel.classList.contains("is-filled")||(isHdr&&sel.value!==""&&sel.value!=="all")));if(dd.classList.contains("p-overlay-open")&&renderedSig!==getOptSig())rebuildItems();}function rebuildItems(){ul.innerHTML="";renderedSig=getOptSig();Array.prototype.forEach.call(sel.options,function(opt,idx){var isSel=(idx===sel.selectedIndex),li=mkEl("li","p-dropdown-item"+(isSel?" p-highlight":"")+(opt.disabled?" p-disabled":""));li.setAttribute("role","option");li.setAttribute("aria-selected",isSel?"true":"false");renderOptContent(li,opt);li.addEventListener("mousedown",function(e){e.preventDefault();});li.addEventListener("click",function(e){e.preventDefault();e.stopPropagation();if(opt.disabled)return;var changed=(sel.selectedIndex!==idx||sel.value!==opt.value);closePanel();if(changed){sel.selectedIndex=idx;sel.value=opt.value;syncFromSelect();sel.dispatchEvent(new Event("change",{bubbles:true}));}else syncFromSelect();});ul.appendChild(li);});}function positionPanel(){var r=dd.getBoundingClientRect(),sb=window.innerHeight-r.bottom-12,sa=r.top-12,minW=isCell?Math.max(r.width,136):(isHdr?Math.max(r.width,156):Math.max(r.width,160));panel.style.maxWidth="calc(100vw - 24px)";panel.style.minWidth=Math.min(minW,Math.max(120,window.innerWidth-24))+"px";var pw=Math.max(minW,panel.offsetWidth||0);panel.style.left=Math.max(12,Math.min(r.left,window.innerWidth-pw-12))+"px";if(sb<180&&sa>sb){panel.style.top="auto";panel.style.bottom=(window.innerHeight-r.top+4)+"px";}else{panel.style.bottom="auto";panel.style.top=(r.bottom+4)+"px";}}function openPanel(){if(sel.disabled)return;document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(o){if(o!==dd&&o._pvClose)o._pvClose();});rebuildItems();panel.style.display="block";dd.classList.add("p-focus","p-overlay-open","p-inputwrapper-focus");labelSpan.setAttribute("aria-expanded","true");positionPanel();var aLi=ul.querySelector(".p-dropdown-item.p-highlight");if(aLi&&aLi.scrollIntoView)aLi.scrollIntoView({block:"nearest"});}function closePanel(){panel.style.display="none";dd.classList.remove("p-focus","p-overlay-open","p-inputwrapper-focus");labelSpan.setAttribute("aria-expanded","false");}dd._pvClose=closePanel;dd._pvPosition=positionPanel;sel._pvSync=syncFromSelect;dd.addEventListener("click",function(e){e.preventDefault();e.stopPropagation();if(dd.classList.contains("p-overlay-open"))closePanel();else openPanel();});labelSpan.addEventListener("keydown",function(e){if(e.key==="Enter"||e.key===" "||e.key==="ArrowDown"){e.preventDefault();if(!dd.classList.contains("p-overlay-open"))openPanel();}else if(e.key==="Escape")closePanel();});sel.addEventListener("change",syncFromSelect);syncFromSelect();});};
window.commitHubitatAppFormNow=function(appId,multiOverrides){if(!appId)return Promise.resolve(false);var targetId=String(appId);try{document.querySelectorAll(".p-inputswitch").forEach(function(sw){if(sw._pvSyncState)sw._pvSyncState();});var bp=new URLSearchParams(),form=byId("formApp")||document.querySelector('form[action*="/installedapp/"]')||document.querySelector("form"),fId=form?form.querySelector('input[name="id"]'):null;if(form&&form.tagName==="FORM"&&(!fId||String(fId.value)===targetId)){new FormData(form).forEach(function(v,k){if(typeof v==="string")bp.append(k,v);});}else{(form||document).querySelectorAll("input[name],select[name],textarea[name]").forEach(function(el){if(el.disabled||!el.name)return;if((el.type==="checkbox"||el.type==="radio")&&!el.checked)return;bp.append(el.name,String(el.value||""));});}if(multiOverrides&&typeof multiOverrides==="object"){var capTypes={notificationDevices:"capability.notification",excludedBatteryDevices:"capability.battery",allBatteryDevices:"capability.battery"};Object.keys(multiOverrides).forEach(function(k){var arr=multiOverrides[k];if(!Array.isArray(arr))return;bp.delete("settings["+k+"]");var clean=arr.map(function(id){return String(id||"").trim();}).filter(Boolean),hasMultiSel=Boolean(document.querySelector('select[multiple][name="settings['+k+']"]'));if(!bp.get(k+".type")&&capTypes[k])bp.set(k+".type",capTypes[k]);if(!bp.get(k+".multiple"))bp.set(k+".multiple","true");if(clean.length===0)bp.set("settings["+k+"]","");else if(hasMultiSel)clean.forEach(function(s){bp.append("settings["+k+"]",s);});else bp.set("settings["+k+"]",clean.join(","));});}bp.set("id",targetId);var nextBtn=form?form.querySelector('#btnNext,button[name="_action_next"],input[name="_action_next"]'):byId("btnNext"),updBtn=form?form.querySelector('#Done,button[name="_action_update"],input[name="_action_update"]'):byId("Done");if(nextBtn&&!updBtn){bp.delete("_action_update");bp.set(nextBtn.getAttribute("name")||"_action_next",nextBtn.getAttribute("value")||"Next");if(!bp.get("formAction"))bp.set("formAction","next");}else{if(!bp.get("formAction"))bp.set("formAction","update");if(!bp.get("_action_update"))bp.set("_action_update","Done");}return fetch("/installedapp/update/json",{method:"POST",credentials:"same-origin",headers:{"Accept":"application/json, text/javascript, */*; q=0.01","Content-Type":"application/x-www-form-urlencoded; charset=UTF-8","X-Requested-With":"XMLHttpRequest"},body:bp.toString()}).then(function(r){return Boolean(r&&r.ok&&(!r.redirected||!r.url||r.url.indexOf("/login")===-1));}).catch(function(err){if(typeof console!=="undefined"&&console.warn)console.warn("[Hub Battery Monitor] Form commit failed:",err&&err.message?err.message:err);return false;});}catch(e){if(typeof console!=="undefined"&&console.warn)console.warn("[Hub Battery Monitor] Form commit exception:",e&&e.message?e.message:e);return Promise.resolve(false);}};
window.bindRcHelpPopups=function(){if(window._rcHelpTriggersBound)return;window._rcHelpTriggersBound=true;document.documentElement.classList.add("rc-help-portal-ready");var portal=null,activeTrig=null,pinned=false,hideTimer=null,SEL=".rc-help-trigger,[data-hover-html]";function ensurePortal(){if(portal&&portal.parentNode)return portal;portal=byId("rcGlobalHelpPortal");if(!portal){portal=mkEl("div","rc-help-portal p-overlaypanel p-component surface-overlay border-1 surface-border border-round");portal.id="rcGlobalHelpPortal";portal.setAttribute("role","tooltip");document.body.appendChild(portal);}return portal;}function getHtml(t){if(!t)return null;var ah=t.getAttribute("data-hover-html");if(ah)return ah;var s=t.querySelector(".rc-help-popup");return s?s.innerHTML:null;}function posPortal(trig){var p=ensurePortal(),src=trig.querySelector?trig.querySelector(".rc-help-popup"):null,cw=Number(trig.getAttribute("data-help-width")||0),isTop=trig.classList.contains("rc-topbar-help-trigger")||Boolean(src&&src.classList.contains("rc-topbar-help-popup")),maxW=cw>0?cw:(isTop?460:350);p.style.width=Math.min(maxW,Math.max(220,window.innerWidth-24))+"px";p.style.visibility="hidden";p.style.display="block";var pr=p.getBoundingClientRect(),tr=trig.getBoundingClientRect(),left=Math.max(12,Math.min(isTop?(tr.right-pr.width):tr.left,window.innerWidth-pr.width-12)),top;if(isTop){top=tr.bottom+8;if(top+pr.height>window.innerHeight-12)top=Math.max(12,window.innerHeight-pr.height-12);}else if(tr.top-pr.height-8>=12){top=tr.top-pr.height-8;}else{top=Math.min(Math.max(12,window.innerHeight-pr.height-12),tr.bottom+8);}p.style.left=Math.round(left)+"px";p.style.top=Math.round(top)+"px";p.style.visibility="visible";}function showHelp(trig,pinIt){if(!trig)return;var h=getHtml(trig);if(!h)return;clearTimeout(hideTimer);var p=ensurePortal();if(!pinIt&&activeTrig!==trig)pinned=false;if(activeTrig!==trig||p.style.display==="none")p.innerHTML=h;if(activeTrig&&activeTrig!==trig)activeTrig.classList.remove("rc-help-open");activeTrig=trig;if(pinIt){pinned=true;trig.classList.add("rc-help-open");}posPortal(trig);}function hideHelp(){clearTimeout(hideTimer);if(activeTrig)activeTrig.classList.remove("rc-help-open");activeTrig=null;pinned=false;if(portal){portal.style.display="none";portal.innerHTML="";}}window.hideRcHelpPortal=hideHelp;function schedHide(){if(pinned)return;clearTimeout(hideTimer);hideTimer=setTimeout(hideHelp,130);}document.addEventListener("mouseover",function(e){var t=e.target&&e.target.closest?e.target.closest(SEL):null,inP=e.target&&e.target.closest?e.target.closest("#rcGlobalHelpPortal"):null;if(t)showHelp(t,false);else if(inP)clearTimeout(hideTimer);});document.addEventListener("mouseout",function(e){var fT=e.target&&e.target.closest?e.target.closest(SEL):null,fP=e.target&&e.target.closest?e.target.closest("#rcGlobalHelpPortal"):null;if(!fT&&!fP)return;var rel=e.relatedTarget,tT=rel&&rel.closest?rel.closest(SEL):null,tP=rel&&rel.closest?rel.closest("#rcGlobalHelpPortal"):null;if(tT===activeTrig||tP)return;schedHide();});document.addEventListener("focusin",function(e){var t=e.target&&e.target.closest?e.target.closest(SEL):null;if(t)showHelp(t,false);});document.addEventListener("focusout",function(e){var t=e.target&&e.target.closest?e.target.closest(SEL):null;if(t)schedHide();});document.addEventListener("click",function(e){var trig=e.target&&e.target.closest?e.target.closest(".rc-help-trigger"):null,inP=e.target&&e.target.closest?e.target.closest("#rcGlobalHelpPortal"):null;if(inP)return;if(trig){e.preventDefault();e.stopPropagation();if(activeTrig===trig&&pinned)hideHelp();else showHelp(trig,true);}else hideHelp();});document.addEventListener("keydown",function(e){if(e.key==="Escape")hideHelp();});window.addEventListener("scroll",function(e){if(!activeTrig||!portal||portal.style.display==="none")return;if(e&&e.target&&portal.contains(e.target))return;if(!document.body.contains(activeTrig)){hideHelp();return;}posPortal(activeTrig);},true);window.addEventListener("resize",function(){if(!activeTrig||!portal||portal.style.display==="none")return;if(!document.body.contains(activeTrig)){hideHelp();return;}posPortal(activeTrig);});};window.bindRcHelpPopups();
window.applyHbmCurveSmoothing=function(pts,rawMode){var m=String(rawMode||"smooth").trim().toLowerCase();if(["filtered","smooth","stepped"].indexOf(m)===-1)m="smooth";var src=Array.isArray(pts)?pts:[],n=src.length;if(m==="stepped")return{mode:m,data:src,stepped:"before",cubic:"default",tension:0};if(m==="smooth"||n<3)return{mode:m,data:src,stepped:false,cubic:"monotone",tension:0.3};var medR=2,avgR=2,ys=new Array(n),desp=new Array(n);for(var i=0;i<n;i++)ys[i]=Number(src[i].y);for(var i2=0;i2<n;i2++){var lo=Math.max(0,i2-medR),hi=Math.min(n-1,i2+medR),w=[];for(var j=lo;j<=hi;j++)w.push(ys[j]);w.sort(function(a,b){return a-b;});var wl=w.length;desp[i2]=(wl%2===1)?w[(wl-1)>>1]:((w[(wl>>1)-1]+w[wl>>1])*0.5);}function box(arr,r){var o=new Array(n);for(var k=0;k<n;k++){var l2=Math.max(0,k-r),h2=Math.min(n-1,k+r),s=0;for(var q=l2;q<=h2;q++)s+=arr[q];o[k]=Math.max(0,Math.min(100,s/(h2-l2+1)));}return o;}var p2=box(box(desp,avgR),avgR);p2[n-1]=ys[n-1];var out=new Array(n);for(var z=0;z<n;z++)out[z]={x:src[z].x,y:Math.round(p2[z]*10)/10};return{mode:m,data:out,stepped:false,cubic:"monotone",tension:0.3};};
''' + "\n" + '''
window.HBM_CHART_JS_CDN="https://cdn.jsdelivr.net/npm/chart.js@4.4.3/dist/chart.umd.min.js";
window.HBM_CHART_JS_SRI="sha384-JUh163oCRItcbPme8pYnROHQMC6fNKTBWtRG3I3I0erJkzNgL7uxKlNwcrcFKeqF";
window.HBM_CHART_PALETTE=["#007bff","#e83e8c","#20c997","#fd7e14","#6f42c1","#17a2b8","#28a745","#dc3545","#6610f2","#0dcaf0","#d97706","#198754"];
window.ensureHbmChartJsLoaded=function(cb){if(typeof window.Chart==="function"){cb(true);return;}var ex=document.querySelector('script[src="'+window.HBM_CHART_JS_CDN+'"],script[data-hbm-chartjs="1"]');if(ex){if(ex.getAttribute("data-loaded")==="true"){cb(typeof window.Chart==="function");return;}ex.addEventListener("load",function(){cb(typeof window.Chart==="function");},{once:true});ex.addEventListener("error",function(){cb(false);},{once:true});return;}var s=document.createElement("script");s.src=window.HBM_CHART_JS_CDN;s.integrity=window.HBM_CHART_JS_SRI;s.crossOrigin="anonymous";s.async=true;s.setAttribute("data-hbm-chartjs","1");s.onload=function(){s.setAttribute("data-loaded","true");cb(typeof window.Chart==="function");};s.onerror=function(){cb(false);};document.head.appendChild(s);};
window.isHbmDarkUiTheme=function(){var h=document.documentElement,b=document.body,dt=(h.getAttribute("data-theme")||h.getAttribute("data-hubitat-theme")||(b&&b.getAttribute("data-theme"))||"").toLowerCase();if(dt==="dark")return true;if(dt==="light")return false;try{var bg=window.getComputedStyle(b||h).backgroundColor||"",m=bg.match(/\\d+/g);if(m&&m.length>=3)return((0.299*Number(m[0]))+(0.587*Number(m[1]))+(0.114*Number(m[2])))<110;}catch(eT){}return false;};
window.padHbm2=function(n){return n<10?("0"+n):String(n);};
window.formatHbmFullTs=function(epSec){var d=new Date(Number(epSec)*1000);return d.getFullYear()+"-"+window.padHbm2(d.getMonth()+1)+"-"+window.padHbm2(d.getDate())+" "+window.padHbm2(d.getHours())+":"+window.padHbm2(d.getMinutes());};
window.formatHbmAxisTs=function(epSec,spanSec){var d=new Date(Number(epSec)*1000),ms=["Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"];if(spanSec<=2*86400)return ms[d.getMonth()]+" "+d.getDate()+" "+window.padHbm2(d.getHours())+":"+window.padHbm2(d.getMinutes());if(spanSec<=370*86400)return ms[d.getMonth()]+" "+d.getDate();return d.getFullYear()+"-"+window.padHbm2(d.getMonth()+1)+"-"+window.padHbm2(d.getDate());};
window.sliceHbmSeriesToWindow=function(rawPts,startSec,nowSec,curPct){var src=Array.isArray(rawPts)?rawPts:[],out=[],carry=null;for(var i=0;i<src.length;i++){var ep=Number(src[i][0]||0),val=Math.max(0,Math.min(100,Number(src[i][1]||0)));if(ep<startSec)carry=[ep,val];else if(ep<=nowSec+60)out.push({x:ep,y:val});}if(carry!==null&&(out.length===0||out[0].x>startSec+60))out.unshift({x:Math.max(startSec,carry[0]<startSec?startSec:carry[0]),y:carry[1]});if(curPct!==null&&curPct!==undefined){var c=Math.max(0,Math.min(100,Number(curPct)));if(out.length===0){out.push({x:startSec,y:c});out.push({x:nowSec,y:c});}else if(nowSec-out[out.length-1].x>30||out[out.length-1].y!==c)out.push({x:nowSec,y:c});}return out;};
window.computeHbmYAxisBounds=function(datasets,rawYScale){var mode=String(rawYScale||"adjusted").trim().toLowerCase();if(mode!=="adjusted")return{min:0,max:100,stepSize:20};var minV=101,maxV=-1,cnt=0;(Array.isArray(datasets)?datasets:[]).forEach(function(ds){if(!ds||ds.hidden||!Array.isArray(ds.data))return;ds.data.forEach(function(pt){var y=(pt&&typeof pt==="object")?Number(pt.y):Number(pt);if(!isNaN(y)){var c=Math.max(0,Math.min(100,y));if(c<minV)minV=c;if(c>maxV)maxV=c;cnt++;}});});if(cnt===0||minV>maxV)return{min:0,max:100,stepSize:20};var padMin=Math.max(0,minV-10),padMax=Math.min(100,maxV+10);if((padMax-padMin)<20){if(padMax>=100)padMin=Math.max(0,80);else if(padMin<=0)padMax=Math.min(100,20);else{var mid=(padMin+padMax)*0.5;padMin=Math.max(0,mid-10);padMax=Math.min(100,padMin+20);}}var rawSpan=padMax-padMin,step=(rawSpan<=35)?5:((rawSpan<=70)?10:20),yMin=Math.max(0,Math.floor(padMin/step)*step),yMax=Math.min(100,Math.ceil(padMax/step)*step),snapSpan=yMax-yMin;if(step===5&&snapSpan>40){step=10;yMin=Math.max(0,Math.floor(padMin/step)*step);yMax=Math.min(100,Math.ceil(padMax/step)*step);snapSpan=yMax-yMin;}if(step===10&&snapSpan>80){step=20;yMin=0;yMax=100;}if(yMax<=yMin){yMin=0;yMax=100;step=20;}return{min:yMin,max:yMax,stepSize:step};};
window.renderHbmSvgFallbackChart=function(boxEl,datasets,minSec,maxSec,lowThr,critThr,wArg,hArg,swapsArg,yScaleArg){var w=wArg||860,h=hArg||285,padL=42,padR=16,padT=14,padB=28,plotW=w-padL-padR,plotH=h-padT-padB,spanX=Math.max(1,maxSec-minSec),swaps=Array.isArray(swapsArg)?swapsArg:[],yb=window.computeHbmYAxisBounds(datasets,yScaleArg),yMin=yb.min,yMax=yb.max,ySpan=Math.max(1,yMax-yMin);function xOf(ep){return padL+(((ep-minSec)/spanX)*plotW);}function yOf(pct){return padT+((1.0-((Math.max(yMin,Math.min(yMax,pct))-yMin)/ySpan))*plotH);}var svg='<svg viewBox="0 0 '+w+" "+h+'" style="width:100%;height:100%;display:block;font-family:Roboto,Helvetica,Arial,sans-serif;">';for(var yv=yMin;yv<=yMax;yv+=yb.stepSize){var py=yOf(yv).toFixed(1);svg+='<line x1="'+padL+'" y1="'+py+'" x2="'+(w-padR)+'" y2="'+py+'" stroke="rgba(128,128,128,0.2)" stroke-width="1"/><text x="'+(padL-6)+'" y="'+(Number(py)+4)+'" text-anchor="end" font-size="11" fill="currentColor" opacity="0.7">'+yv+"%</text>";}if(lowThr>=yMin&&lowThr<=yMax)svg+='<line x1="'+padL+'" y1="'+yOf(lowThr).toFixed(1)+'" x2="'+(w-padR)+'" y2="'+yOf(lowThr).toFixed(1)+'" stroke="#d97706" stroke-dasharray="5,4" stroke-width="1.3"/>';if(critThr>=yMin&&critThr<=yMax)svg+='<line x1="'+padL+'" y1="'+yOf(critThr).toFixed(1)+'" x2="'+(w-padR)+'" y2="'+yOf(critThr).toFixed(1)+'" stroke="#dc2626" stroke-dasharray="5,4" stroke-width="1.3"/>';swaps.forEach(function(sw){if(!sw||sw.epSec<minSec||sw.epSec>maxSec)return;var sx=xOf(sw.epSec).toFixed(1),anc=(Number(sx)>(w-padR-125))?"end":"start",tx=(anc==="end")?(Number(sx)-4):(Number(sx)+4);svg+='<line x1="'+sx+'" y1="'+padT+'" x2="'+sx+'" y2="'+(padT+plotH)+'" stroke="#16a34a" stroke-dasharray="4,3" stroke-width="1.35"/><text x="'+tx.toFixed(1)+'" y="'+(padT+12)+'" text-anchor="'+anc+'" font-size="11" font-weight="600" fill="#16a34a">'+escapeHtml("Replaced "+sw.fromPct+"%→"+sw.toPct+"%")+"</text>";});datasets.forEach(function(ds){if(ds.hidden||!ds.data||ds.data.length===0)return;var pts=ds.data.map(function(p){return xOf(p.x).toFixed(1)+","+yOf(p.y).toFixed(1);}).join(" ");svg+='<polyline fill="none" stroke="'+ds.borderColor+'" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" points="'+pts+'"/>';});svg+='<text x="'+padL+'" y="'+(h-6)+'" font-size="11" fill="currentColor" opacity="0.7">'+escapeHtml(window.formatHbmAxisTs(minSec,spanX))+'</text><text x="'+(w-padR)+'" y="'+(h-6)+'" text-anchor="end" font-size="11" fill="currentColor" opacity="0.7">'+escapeHtml(window.formatHbmAxisTs(maxSec,spanX))+"</text></svg>";boxEl.innerHTML=svg;};
window.hbmBatteryIconForRow=function(r){if(r.isCritical)return{ico:"fa-battery-empty",cls:"is-crit"};if(r.isLow)return{ico:"fa-battery-quarter",cls:"is-low"};if(r.isStale)return{ico:"fa-clock",cls:"is-stale"};var pct=(r.batteryPct===null||r.batteryPct===undefined)?null:Number(r.batteryPct);if(pct===null)return{ico:"fa-battery-slash",cls:"is-stale"};if(pct>=85)return{ico:"fa-battery-full",cls:"is-ok"};if(pct>=55)return{ico:"fa-battery-three-quarters",cls:"is-ok"};return{ico:"fa-battery-half",cls:"is-ok"};};
window.buildHbmReplacedPopupHtml=function(r,badgeDaysArg){if(!r||!r.isRecentlyReplaced)return"";var bDays=Math.max(1,Number(badgeDaysArg!==undefined&&badgeDaysArg!==null?badgeDaysArg:3)),dLbl=bDays+(bDays===1?" day":" days"),nm=escapeHtml(r.name||"Battery Replaced"),rel=escapeHtml(r.lastReplacedRel||"Recently"),ts=r.lastReplacedText?escapeHtml(r.lastReplacedText):"",fr=(r.replacedFromPct!==null&&r.replacedFromPct!==undefined)?Number(r.replacedFromPct):null,to=(r.replacedToPct!==null&&r.replacedToPct!==undefined)?Number(r.replacedToPct):null,cur=(r.batteryPct!==null&&r.batteryPct!==undefined)?(Math.max(0,Math.min(100,Number(r.batteryPct)))+"%"):"&mdash;",jumpTxt=(fr!==null&&to!==null)?(fr+"% &rarr; "+to+"% (+"+Math.max(0,to-fr)+"%)"):"Detected";return'<div class="hbm-trd-pop"><div class="hbm-trd-pop-hdr"><span class="hbm-trd-pop-title">'+nm+'</span><span class="hbm-trd-pop-badge is-stable"><i class="fa-regular fa-arrows-rotate" aria-hidden="true"></i><span>New Battery</span></span></div><div class="hbm-trd-pop-rows"><div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Replaced</span><span class="hbm-trd-pop-v">'+rel+(ts?(" &middot; "+ts):"")+'</span></div><div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Detected Jump</span><span class="hbm-trd-pop-v">'+jumpTxt+'</span></div><div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Current Level</span><span class="hbm-trd-pop-v">'+cur+'</span></div></div><div class="hbm-trd-pop-note">Marked with <strong>&middot; New</strong> on Status for <strong>'+escapeHtml(dLbl)+'</strong> after a battery replacement is detected.</div></div>';};
window.renderHbmCombinedBatteryPill=function(r,badgeDaysArg){var bi=window.hbmBatteryIconForRow(r),stCls="st-"+String(r.status||"ok")+(r.isRecentlyReplaced?" has-repl-info":""),stLbl=escapeHtml(r.statusLabel||"OK"),pctTxt=(r.batteryPct===null||r.batteryPct===undefined)?"&mdash;":(Math.max(0,Math.min(100,Number(r.batteryPct)))+"%"),popAttr=r.isRecentlyReplaced?(' tabindex="0" data-help-width="340" data-hover-html="'+escapeHtml(window.buildHbmReplacedPopupHtml(r,badgeDaysArg))+'"'):"";return'<span class="hbm-status-pill '+escapeHtml(stCls)+'"'+popAttr+'><span class="hbm-pill-left"><i class="fa-regular '+bi.ico+'" aria-hidden="true"></i><span>'+stLbl+'</span></span><span class="hbm-pill-pct">'+pctTxt+"</span></span>";};
window.matchesHbmBatteryExpr=function(pctVal,rawExpr){var expr=String(rawExpr||"").trim().replace(/%/g,"").trim();if(!expr)return true;var low=expr.toLowerCase();if(low==="n/a"||low==="none"||low==="null")return(pctVal===null||pctVal===undefined);if(pctVal===null||pctVal===undefined)return false;var num=Number(pctVal),rng=expr.match(/^(-?\\d+(?:\\.\\d+)?)\\s*-\\s*(-?\\d+(?:\\.\\d+)?)$/);if(rng){var rMin=Number(rng[1]),rMax=Number(rng[2]);return num>=Math.min(rMin,rMax)&&num<=Math.max(rMin,rMax);}var cmpM=expr.match(/^(<=|>=|!=|==|=|<|>)\\s*(-?\\d+(?:\\.\\d+)?)$/);if(cmpM){var op=cmpM[1],t=Number(cmpM[2]);if(op==="<=")return num<=t;if(op===">=")return num>=t;if(op==="<")return num<t;if(op===">")return num>t;if(op==="!=")return num!==t;return num===t;}if(/^-?\\d+(?:\\.\\d+)?$/.test(expr))return String(num).indexOf(expr)===0||num===Number(expr);return false;};
window.matchesHbmActivityFilter=function(row,actKey,nowMsArg){if(!actKey)return true;if(actKey==="offline")return Boolean(row.isOffline);var nowMs=Number(nowMsArg||Date.now()),laMs=(row.lastActivityMs===null||row.lastActivityMs===undefined)?null:Number(row.lastActivityMs),ageHrs=(laMs!==null)?((nowMs-laMs)/3600000.0):999999;if(actKey==="le_1")return!row.isOffline&&ageHrs<=1;if(actKey==="le_6")return!row.isOffline&&ageHrs<=6;if(actKey==="le_24")return!row.isOffline&&ageHrs<=24;if(actKey==="gt_12")return Boolean(row.isOffline)||ageHrs>12;if(actKey==="gt_24")return Boolean(row.isOffline)||ageHrs>24;return true;};
window.buildHbmParameterizedGraphUrls=function(boot,devIds,rangeKey,curveMode,yScaleMode){var origin=(typeof window!=="undefined"&&window.location&&window.location.origin)?window.location.origin:"",base=origin+String((boot&&boot.apiBase)||("/apps/api/"+((boot&&boot.appId)||""))),idsCsv=(Array.isArray(devIds)?devIds:[]).map(String).filter(Boolean).join(","),curveStr=String(curveMode||"smooth").toLowerCase(),yScaleStr=(String(yScaleMode||"adjusted").toLowerCase()==="full")?"full":"adjusted",tok=(boot&&boot.accessToken)?String(boot.accessToken):"",qs="devices="+encodeURIComponent(idsCsv)+"&range="+encodeURIComponent(String(rangeKey||"1y"))+"&curve="+encodeURIComponent(curveStr)+"&yScale="+encodeURIComponent(yScaleStr)+"&thresholds=true&title=true&theme=auto"+(tok?("&access_token="+encodeURIComponent(tok)):"");return{svgUrl:base+"/svg?"+qs,fullscreenUrl:base+"/fullscreen?"+qs};};
window.copyHbmInputUrl=function(btn){var targetId=btn?btn.getAttribute("data-copy-target"):"",inp=targetId?document.getElementById(targetId):null;if(!inp)return;inp.select();if(navigator.clipboard&&window.isSecureContext)navigator.clipboard.writeText(inp.value);else{try{document.execCommand("copy");}catch(eCp){}}var orig=btn.getAttribute("data-orig-html")||btn.innerHTML;btn.setAttribute("data-orig-html",orig);btn.innerHTML='<span class="p-button-icon p-button-icon-left fa-regular fa-check"></span><span class="p-button-label">Copied!</span>';setTimeout(function(){btn.innerHTML=orig;},1500);};
window.formatHbmDrainValue=function(dpd,unit){var d=Number(dpd||0),u=String(unit||"week").toLowerCase();if(!(d>0))return"0%";var mult=(u==="day")?1:((u==="month")?30.4375:7),suf=(u==="day")?"%/day":((u==="month")?"%/month":"%/week"),val=d*mult,str;if(val>=10)str=String(Math.round(val));else if(val>=0.1)str=val.toFixed(1);else str=val.toFixed(2);return"-"+str+suf;};
window.normalizeHbmRangeKey=function(rk,allowExt){var k=String(rk||"1y").trim().toLowerCase();if(k==="7d"||k==="1w"||k==="week")return"7d";if(k==="30d"||k==="1m"||k==="month")return"30d";if(allowExt&&(k==="90d"||k==="all"))return k;return"1y";};
window.buildHbmRangePresets=function(extraKey){var base=[{key:"1y",lbl:"Latest year",days:365},{key:"30d",lbl:"Latest month",days:30},{key:"7d",lbl:"Latest week",days:7}];if(extraKey==="90d")base.splice(1,0,{key:"90d",lbl:"Latest 90 days",days:90});else if(extraKey==="all")base.unshift({key:"all",lbl:"All history",days:3650});return base;};
window.resolveHbmRangeSeconds=function(rangeKey,retDays){var maxD=Math.max(1,Number(retDays||365)),k=String(rangeKey||"1y").trim().toLowerCase(),days=365;if(k==="7d"||k==="1w"||k==="week")days=7;else if(k==="30d"||k==="1m"||k==="month")days=30;else if(k==="90d")days=90;else if(k==="all")days=maxD;return Math.min(maxD,days)*86400;};
window.mountOrSyncHbmRangeDropdown=function(hostEl,selectId,activeKey,onChange,allowExt){if(!hostEl)return;var norm=window.normalizeHbmRangeKey(activeKey,Boolean(allowExt)),presets=window.buildHbmRangePresets(allowExt?norm:""),sel=document.getElementById(selectId);if(!sel||!hostEl.contains(sel)){hostEl.innerHTML="";sel=document.createElement("select");sel.id=selectId;sel.className="rc-pv-select rc-pv-select-bulk hbm-range-select";sel.setAttribute("data-pv-unit","1");sel.setAttribute("aria-label","Graph time range");sel.innerHTML=presets.map(function(p){return'<option value="'+p.key+'" data-icon="fa-calendar" data-icon-cls="is-muted"'+(p.key===norm?" selected":"")+">"+escapeHtml(p.lbl)+"</option>";}).join("");hostEl.appendChild(sel);sel.addEventListener("change",function(){if(typeof onChange==="function")onChange(window.normalizeHbmRangeKey(sel.value,Boolean(allowExt)));});if(window.initHubitatPrimeDropdowns)window.initHubitatPrimeDropdowns(hostEl);}else if(sel.value!==norm){sel.value=norm;if(sel._pvSync)sel._pvSync();}};
window.formatHbmWeeklyTrendText=function(dpd){var wk=Number(dpd||0)*7.0;if(!(wk>0.005))return"0.0% / week";var s=(wk>=10)?String(Math.round(wk)):((wk>=0.1)?wk.toFixed(1):wk.toFixed(2));return"-"+s+"% / week";};
''' + "\n" + '''
window.renderHbmGraphLatestTrendHtml=function(rows,unit,critThr,stableMaxWk,fastMinWk,collectMinDaysArg){var list=Array.isArray(rows)?rows:[],cThr=Number(critThr||10),sMaxWk=Number(stableMaxWk||0.25),fMinWk=Number(fastMinWk||2.0),cMinD=Math.max(2,Number(collectMinDaysArg||3)),u=String(unit||"week").toLowerCase();if(list.length===0)return"";if(list.length===1){var r=list[0],st=String(r.trendState||"collecting"),dpd=Number(r.drainPerDay||0),dtc=(r.daysToCritical!==undefined)?r.daysToCritical:null,estDtc=(r.estLifetimeDays!==undefined&&r.estLifetimeDays!==null)?r.estLifetimeDays:dtc,atCrit=(r.batteryPct!==null&&r.batteryPct!==undefined&&Number(r.batteryPct)<=cThr),popAttr=' tabindex="0" data-help-width="380" data-hover-html="'+escapeHtml(window.buildHbmTrendPopupHtml(r,u,cThr,sMaxWk,cMinD))+'"';if(st==="collecting"){return'<span class="hbm-graph-trend-lbl">Latest trend</span><span class="hbm-trend-cell hbm-graph-trend-pill tr-collecting"'+popAttr+'><span class="hbm-pill-left"><i class="fa-regular fa-clock" aria-hidden="true"></i><span>Collecting</span></span></span>';}if(st==="stable"||!(dpd>0)){var stEta=atCrit?window.formatHbmCriticalRemShort(r):window.formatHbmEtaShort(estDtc),stWk=window.formatHbmWeeklyTrendText(dpd);return'<span class="hbm-graph-trend-lbl">Latest trend</span><span class="hbm-trend-cell hbm-graph-trend-pill tr-stable"'+popAttr+'><span class="hbm-pill-left"><i class="fa-regular fa-arrow-right" aria-hidden="true"></i><span>'+escapeHtml(stWk)+'</span></span>'+(stEta?('<span class="hbm-trend-eta">&middot; '+escapeHtml(stEta)+"</span>"):"")+"</span>";}var wkTxt=window.formatHbmWeeklyTrendText(dpd),etaShort=atCrit?window.formatHbmCriticalRemShort(r):window.formatHbmEtaShort(dtc),isFast=(st==="fast"),cls=isFast?"tr-fast":"tr-draining",ico=isFast?"fa-triangle-exclamation":"fa-arrow-down";return'<span class="hbm-graph-trend-lbl">Latest trend</span><span class="hbm-trend-cell hbm-graph-trend-pill '+cls+'"'+popAttr+'><span class="hbm-pill-left"><i class="fa-regular '+ico+'" aria-hidden="true"></i><span>'+escapeHtml(wkTxt)+'</span></span>'+(etaShort?('<span class="hbm-trend-eta">&middot; '+escapeHtml(etaShort)+"</span>"):"")+"</span>";}var evalRows=[],fastCnt=0,drainCnt=0,stableCnt=0,collCnt=0,sumDpd=0;list.forEach(function(r){var st=String(r.trendState||"collecting"),d=Math.max(0,Number(r.drainPerDay||0));if(st==="collecting"){collCnt++;}else{evalRows.push(r);sumDpd+=d;if(st==="fast")fastCnt++;else if(st==="draining")drainCnt++;else stableCnt++;}});if(evalRows.length===0){return'<span class="hbm-graph-trend-lbl">Latest trend</span><span class="hbm-trend-cell hbm-graph-trend-pill tr-collecting"><span class="hbm-pill-left"><i class="fa-regular fa-clock" aria-hidden="true"></i><span>Collecting ('+list.length+')</span></span></span>';}var avgDpd=sumDpd/evalRows.length,avgWk=avgDpd*7.0,mCls=(avgWk>=fMinWk)?"tr-fast":((avgWk>=sMaxWk)?"tr-draining":"tr-stable"),mIco=(mCls==="tr-fast")?"fa-triangle-exclamation":((mCls==="tr-draining")?"fa-arrow-down":"fa-arrow-right"),mBadge=(mCls==="tr-fast")?"is-fast":((mCls==="tr-draining")?"is-draining":"is-stable"),mPop='<div class="hbm-trd-pop"><div class="hbm-trd-pop-hdr"><span class="hbm-trd-pop-title">Plotted Devices ('+list.length+')</span><span class="hbm-trd-pop-badge '+mBadge+'"><i class="fa-regular '+mIco+'" aria-hidden="true"></i><span>Average</span></span></div><div class="hbm-trd-pop-rows"><div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Average Weekly Drain</span><span class="hbm-trd-pop-v">'+escapeHtml(window.formatHbmWeeklyTrendText(avgDpd))+'</span></div><div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Fast Drain / Draining</span><span class="hbm-trd-pop-v">'+fastCnt+" / "+drainCnt+'</span></div><div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Stable / Collecting</span><span class="hbm-trd-pop-v">'+stableCnt+" / "+collCnt+'</span></div></div></div>';return'<span class="hbm-graph-trend-lbl">Latest trend</span><span class="hbm-trend-cell hbm-graph-trend-pill '+mCls+'" tabindex="0" data-help-width="340" data-hover-html="'+escapeHtml(mPop)+'"><span class="hbm-pill-left"><i class="fa-regular '+mIco+'" aria-hidden="true"></i><span>Avg '+escapeHtml(window.formatHbmWeeklyTrendText(avgDpd))+"</span></span></span>";};
window.getHbmDeviceSwapsInWindow=function(row,payloadSwapsMap,minSec,maxSec){var id=String((row&&row.id)||""),raw=(payloadSwapsMap&&Array.isArray(payloadSwapsMap[id]))?payloadSwapsMap[id]:((row&&Array.isArray(row.swapEvents))?row.swapEvents:[]),out=[];raw.forEach(function(sw){if(!Array.isArray(sw)||sw.length<3)return;var ep=Number(sw[0]||0),fr=Number(sw[1]||0),to=Number(sw[2]||0);if(ep>=minSec&&ep<=maxSec+120)out.push({epSec:ep,fromPct:fr,toPct:to,devName:(row&&row.name)||""});});return out;};
window.findHbmSwapNearPoint=function(swaps,xSec){if(!Array.isArray(swaps)||swaps.length===0)return null;var best=null,bestDt=2400;for(var i=0;i<swaps.length;i++){var dt=Math.abs(Number(swaps[i].epSec||0)-Number(xSec||0));if(dt<=bestDt){bestDt=dt;best=swaps[i];}}return best;};
window.drawHbmSwapAnnotations=function(ctx,xScale,area,swaps,isDark,nowInterval){if(!ctx||!xScale||!area||!Array.isArray(swaps)||swaps.length===0)return;var col=isDark?"#4ade80":"#16a34a",bgBox=isDark?"rgba(30,30,36,0.88)":"rgba(255,255,255,0.9)",rowIntervals=[[]],lastLabelRight=[];if(Array.isArray(nowInterval)&&nowInterval.length>=2){var nL=Number(nowInterval[0]),nR=Number(nowInterval[1]);if(!isNaN(nL)&&!isNaN(nR)){rowIntervals[0].push([nL,nR]);lastLabelRight[0]=nR;}}var ordered=swaps.slice().sort(function(a,b){return Number((a&&a.epSec)||0)-Number((b&&b.epSec)||0);});ctx.save();ordered.forEach(function(sw){if(!sw)return;var px=xScale.getPixelForValue(sw.epSec);if(!(px>=area.left&&px<=area.right))return;ctx.beginPath();ctx.setLineDash([4,3]);ctx.strokeStyle=col;ctx.lineWidth=1.35;ctx.moveTo(px,area.top);ctx.lineTo(px,area.bottom);ctx.stroke();ctx.setLineDash([]);var lbl="Replaced "+sw.fromPct+"%→"+sw.toPct+"%";ctx.font="600 11px Roboto, Helvetica, Arial, sans-serif";var tw=ctx.measureText(lbl).width,padX=5,boxW=tw+(padX*2),tx=px+5;if(tx+boxW>area.right-2)tx=px-boxW-5;tx=Math.max(area.left+2,Math.min(tx,area.right-boxW-2));var boxR=tx+boxW,tier=0;while(true){while(rowIntervals.length<=tier)rowIntervals.push([]);var hit=false,ivs=rowIntervals[tier];for(var j=0;j<ivs.length;j++){if(tx<ivs[j][1]+6&&boxR+6>ivs[j][0]){hit=true;break;}}if(!hit)break;tier++;}var ty=area.top+6+(tier*16);if(ty+15<=area.bottom-8){ctx.fillStyle=bgBox;ctx.fillRect(tx,ty,boxW,15);ctx.fillStyle=col;ctx.fillText(lbl,tx+padX,ty+11);rowIntervals[tier].push([tx,boxR]);lastLabelRight[tier]=Math.max(Number(lastLabelRight[tier]||-9999),boxR);}});ctx.restore();};
window.formatHbmEtaShort=function(dtc){if(dtc===null||dtc===undefined)return"";var d=Number(dtc);if(isNaN(d)||d<=0||d>1825)return"";if(d<14){var dy=Math.max(1,Math.round(d));return"~"+dy+(dy===1?" day":" days");}if(d<90){var wk=Math.max(1,Math.round(d/7));return"~"+wk+(wk===1?" week":" weeks");}if(d<548){var mo=Math.max(1,Math.round(d/30.4375));return"~"+mo+(mo===1?" month":" months");}var yr=Math.round((d/365.25)*2)/2;return"~"+yr+(yr===1?" year":" years");};
window.formatHbmEstDate=function(dtc,approxMonthOnly){var d=Number(dtc);if(isNaN(d)||d<=0||d>1825)return"";var dt=new Date(Date.now()+Math.round(d*86400000)),ms=["Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"];if(approxMonthOnly)return ms[dt.getMonth()]+" "+dt.getFullYear();return ms[dt.getMonth()]+" "+dt.getDate()+", "+dt.getFullYear();};
window.formatHbmThresholdInUnit=function(wkVal,unit){var w=Math.max(0.01,Number(wkVal||0.25)),dpd=w/7.0,u=String(unit||"week").toLowerCase(),mult=(u==="day")?1:((u==="month")?30.4375:7),suf=(u==="day")?"%/day":((u==="month")?"%/month":"%/week"),v=dpd*mult,s=(v>=10)?String(Math.round(v*10)/10):((v>=0.1)?String(Math.round(v*100)/100):v.toFixed(2));return s+suf;};
window.formatHbmCriticalRemShort=function(r){var st=String((r&&r.trendState)||"collecting"),dpd=Number((r&&r.drainPerDay)||0),cur=(r&&r.batteryPct!==null&&r.batteryPct!==undefined)?Math.max(0,Number(r.batteryPct)):0,est=(r&&r.estLifetimeDays!==undefined&&r&&r.estLifetimeDays!==null)?Number(r.estLifetimeDays):0;if(st==="fast"||cur<=3)return"few days";var remD=(dpd>0.0001)?Math.min(30,Math.max(1,cur)/dpd):((est>0)?Math.min(45,est):7);if(remD<=7)return"few days";return window.formatHbmEtaShort(remD)||"few days";};
window.buildHbmTrendPopupHtml=function(r,unit,critThr,stableMaxWk,collectMinDaysArg){var st=String((r&&r.trendState)||"collecting"),dpd=Number((r&&r.drainPerDay)||0),dtc=(r&&r.daysToCritical!==undefined)?r.daysToCritical:null,estDtc=(r&&r.estLifetimeDays!==undefined&&r.estLifetimeDays!==null)?r.estLifetimeDays:dtc,basisTxt=(r&&r.lifetimeBasis)?String(r.lifetimeBasis):"",span=Number((r&&r.trendSpanDays)||0),hCnt=Number((r&&r.historyCount)||0),cThr=Number(critThr||10),sMaxWk=Number(stableMaxWk||0.25),cMinD=Math.max(2,Number(collectMinDaysArg||3)),curPct=(r&&r.batteryPct!==null&&r.batteryPct!==undefined)?Number(r.batteryPct):null,u=String(unit||"week").toLowerCase(),nm=escapeHtml((r&&r.name)||"Battery Trend"),curTxt=(curPct!==null)?(Math.max(0,Math.min(100,curPct))+"%"):"&mdash;",hTxt=(hCnt>0)?(" ("+hCnt+(hCnt===1?" reading":" readings")+")"):"",bCls="is-collecting",bIco="fa-clock",bLbl="Collecting";if(st==="fast"){bCls="is-fast";bIco="fa-triangle-exclamation";bLbl="Fast Drain";}else if(st==="draining"&&dpd>0){bCls="is-draining";bIco="fa-arrow-down";bLbl="Draining";}else if(st==="stable"||!(dpd>0)&&st!=="collecting"){bCls="is-stable";bIco="fa-arrow-right";bLbl="Stable";}var hdr='<div class="hbm-trd-pop-hdr"><span class="hbm-trd-pop-title">'+nm+'</span><span class="hbm-trd-pop-badge '+bCls+'"><i class="fa-regular '+bIco+'" aria-hidden="true"></i><span>'+bLbl+"</span></span></div>";if(st==="collecting"){var recTxt=(span>0)?(span.toFixed(1)+" days"+hTxt):("0 days"+hTxt),replRow=(r&&r.isRecentlyReplaced&&r.replacedFromPct!==null&&r.replacedToPct!==null)?('<div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Last Battery Swap</span><span class="hbm-trd-pop-v">'+Number(r.replacedFromPct)+"% &rarr; "+Number(r.replacedToPct)+"%"+(r.lastReplacedRel?(" ("+escapeHtml(r.lastReplacedRel)+")"):"")+"</span></div>"):"";return'<div class="hbm-trd-pop">'+hdr+'<div class="hbm-trd-pop-note">Collecting daily battery medians &mdash; at least <strong>'+cMinD+' distinct days</strong> in the current battery cycle are required to calculate an outlier-proof drain rate.</div><div class="hbm-trd-pop-rows"><div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Current Battery</span><span class="hbm-trd-pop-v">'+curTxt+'</span></div>'+replRow+'<div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Recorded Cycle Span</span><span class="hbm-trd-pop-v">'+escapeHtml(recTxt)+"</span></div></div></div>";}var winDays=Math.max(1,Math.round(span)),winTxt=winDays+(winDays===1?" day window":" days window");if(st==="stable"||!(dpd>0)){var stSpan=(span>0)?(winTxt+hTxt):("Active"+hTxt),stThrLbl=window.formatHbmThresholdInUnit(sMaxWk,u),stEtaRow="",stBasisRow="";if(curPct!==null&&curPct<=cThr){var sRem=window.formatHbmCriticalRemShort(r);stEtaRow='<div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Critical ('+cThr+'%)</span><span class="hbm-trd-pop-v is-crit">At / below threshold</span></div><div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Est. Remaining (0%)</span><span class="hbm-trd-pop-v is-crit">'+escapeHtml(sRem)+"</span></div>";}else if(estDtc!==null&&Number(estDtc)>0){var sdRound=Math.max(1,Math.round(Number(estDtc))),seShort=window.formatHbmEtaShort(estDtc),seDate=window.formatHbmEstDate(estDtc,sdRound>=90),sLead=seShort?(seShort+" (~"+sdRound+"d)"):("~"+sdRound+" days"),sEtaVal=sLead+(seDate?(" &middot; ~"+escapeHtml(seDate)):"");stEtaRow='<div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Est. Lifetime ('+cThr+'%)</span><span class="hbm-trd-pop-v">'+sEtaVal+"</span></div>";}if(basisTxt){stBasisRow='<div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Estimate Basis</span><span class="hbm-trd-pop-v">'+escapeHtml(basisTxt)+"</span></div>";}var curRowHtml=(curPct!==null&&curPct>cThr)?('<div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Current &rarr; Critical</span><span class="hbm-trd-pop-v">'+curTxt+" &rarr; "+cThr+"%</span></div>"):('<div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Current Battery</span><span class="hbm-trd-pop-v">'+curTxt+"</span></div>");return'<div class="hbm-trd-pop">'+hdr+'<div class="hbm-trd-pop-note">Flat or negligible discharge (<code>&lt; '+escapeHtml(stThrLbl)+'</code> drop across daily median readings).</div><div class="hbm-trd-pop-rows">'+curRowHtml+stEtaRow+stBasisRow+'<div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Cycle History</span><span class="hbm-trd-pop-v">'+escapeHtml(stSpan)+"</span></div></div></div>";}var rates='<div class="hbm-trd-pop-rates"><div class="hbm-trd-pop-rate-box'+(u==="day"?" is-active":"")+'"><span class="hbm-trd-pop-rate-lbl">Per Day</span><span class="hbm-trd-pop-rate-val">'+escapeHtml(window.formatHbmDrainValue(dpd,"day"))+'</span></div><div class="hbm-trd-pop-rate-box'+(u==="week"?" is-active":"")+'"><span class="hbm-trd-pop-rate-lbl">Per Week</span><span class="hbm-trd-pop-rate-val">'+escapeHtml(window.formatHbmDrainValue(dpd,"week"))+'</span></div><div class="hbm-trd-pop-rate-box'+(u==="month"?" is-active":"")+'"><span class="hbm-trd-pop-rate-lbl">Per Month</span><span class="hbm-trd-pop-rate-val">'+escapeHtml(window.formatHbmDrainValue(dpd,"month"))+"</span></div></div>",etaRow="";if(curPct!==null&&curPct<=cThr){var cRem=window.formatHbmCriticalRemShort(r);etaRow='<div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Critical ('+cThr+'%)</span><span class="hbm-trd-pop-v is-crit">At / below threshold</span></div><div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Est. Remaining (0%)</span><span class="hbm-trd-pop-v is-crit">'+escapeHtml(cRem)+"</span></div>";}else if(dtc!==null&&Number(dtc)>0){var dRound=Math.max(1,Math.round(Number(dtc))),dWord=dRound+(dRound===1?" day":" days"),eShort=window.formatHbmEtaShort(dtc),eDate=window.formatHbmEstDate(dtc,false),etaLead=(dRound<14)?("~"+dWord):(eShort?(eShort+" ("+dWord+")"):dWord),etaVal=etaLead+(eDate?(" &middot; ~"+escapeHtml(eDate)):"");etaRow='<div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Est. to Critical ('+cThr+'%)</span><span class="hbm-trd-pop-v'+(st==="fast"?" is-crit":"")+'">'+etaVal+"</span></div>";}var cycTxt=(span>0)?(winTxt+hTxt):("Current cycle"+hTxt);return'<div class="hbm-trd-pop">'+hdr+rates+'<div class="hbm-trd-pop-rows"><div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Current &rarr; Critical</span><span class="hbm-trd-pop-v">'+curTxt+" &rarr; "+cThr+"%</span></div>"+etaRow+'<div class="hbm-trd-pop-row"><span class="hbm-trd-pop-k">Cycle History</span><span class="hbm-trd-pop-v">'+escapeHtml(cycTxt)+"</span></div></div></div>";};
window.renderHbmTrendCellHtml=function(r,unit,critThr,stableMaxWk,collectMinDaysArg){var st=String((r&&r.trendState)||"collecting"),dpd=Number((r&&r.drainPerDay)||0),dtc=(r&&r.daysToCritical!==undefined)?r.daysToCritical:null,estDtc=(r&&r.estLifetimeDays!==undefined&&r.estLifetimeDays!==null)?r.estLifetimeDays:dtc,cThr=Number(critThr||10),atCrit=(r&&r.batteryPct!==null&&r.batteryPct!==undefined&&Number(r.batteryPct)<=cThr),popAttr=' tabindex="0" data-help-width="380" data-hover-html="'+escapeHtml(window.buildHbmTrendPopupHtml(r,unit,cThr,stableMaxWk,collectMinDaysArg))+'"';if(st==="collecting"){return'<span class="hbm-trend-cell tr-collecting"'+popAttr+'><span class="hbm-pill-left"><i class="fa-regular fa-clock" aria-hidden="true"></i><span>Collecting</span></span></span>';}if(st==="stable"||!(dpd>0)){var stEta=atCrit?window.formatHbmCriticalRemShort(r):window.formatHbmEtaShort(estDtc);return'<span class="hbm-trend-cell tr-stable"'+popAttr+'><span class="hbm-pill-left"><i class="fa-regular fa-arrow-right" aria-hidden="true"></i><span>Stable</span></span>'+(stEta?('<span class="hbm-trend-eta">'+escapeHtml(stEta)+"</span>"):"")+"</span>";}var rateTxt=window.formatHbmDrainValue(dpd,unit),etaShort=atCrit?window.formatHbmCriticalRemShort(r):window.formatHbmEtaShort(dtc),isFast=(st==="fast"),cls=isFast?"tr-fast":"tr-draining",ico=isFast?"fa-triangle-exclamation":"fa-arrow-down";return'<span class="hbm-trend-cell '+cls+'"'+popAttr+'><span class="hbm-pill-left"><i class="fa-regular '+ico+'" aria-hidden="true"></i><span>'+escapeHtml(rateTxt)+'</span></span>'+(etaShort?('<span class="hbm-trend-eta">'+escapeHtml(etaShort)+"</span>"):"")+"</span>";};
window.mountHbmComboHeaderFilter=function(hostEl,cfg){if(!hostEl)return null;ensurePvOutsideListeners();document.querySelectorAll(".p-dropdown-panel").forEach(function(p){if(p._pvOwnerSelect&&!document.body.contains(p._pvOwnerSelect)&&p.parentNode)p.parentNode.removeChild(p);});hostEl.innerHTML="";var dd=mkEl("div","p-dropdown p-component p-inputwrapper p-inputwrapper-filled border-round-3xl rc-pv-dropdown-bulk"),labelSpan=mkEl("span","p-dropdown-label p-inputtext"),triggerDiv=mkEl("div","p-dropdown-trigger"),panel=mkEl("div","p-dropdown-panel p-component hbm-combo-panel"),hdrDiv=mkEl("div","hbm-combo-panel-hdr"),itemsWrapper=mkEl("div","p-dropdown-items-wrapper"),ul=mkEl("ul","p-dropdown-items");if(cfg.dropdownId)dd.id=cfg.dropdownId;dd.style.position="relative";labelSpan.setAttribute("tabindex","0");labelSpan.setAttribute("role","combobox");labelSpan.setAttribute("aria-haspopup","listbox");labelSpan.setAttribute("aria-expanded","false");if(cfg.ariaLabel)labelSpan.setAttribute("aria-label",cfg.ariaLabel);triggerDiv.innerHTML=window._rcPvChevronSvg;dd.appendChild(labelSpan);dd.appendChild(triggerDiv);panel.style.cssText="display:none;position:fixed;z-index:100025";panel._pvOwnerSelect=dd;itemsWrapper.style.cssText="max-height:260px;overflow-y:auto";ul.setAttribute("role","listbox");var exprIn=null,exprClr=null;if(cfg.kind==="battery"){hdrDiv.innerHTML='<div class="hbm-combo-in-wrap"><i class="fa-regular fa-battery-three-quarters hbm-hdr-in-ico" aria-hidden="true"></i><input type="text" id="'+escapeHtml(cfg.exprInputId||"")+'" class="p-inputtext p-component hbm-hdr-in" placeholder="% e.g. <=25, 30-60" title="Filter Battery %: <=25, <15, >=80, 30-60, or exact %" aria-label="Filter by battery percentage"><button type="button" id="'+escapeHtml(cfg.exprClearId||"")+'" class="hbm-hdr-clear-btn" title="Clear % filter" aria-label="Clear percentage filter"><i class="fa-regular fa-xmark"></i></button></div>';exprIn=hdrDiv.querySelector("input");exprClr=hdrDiv.querySelector("button");if(exprIn){exprIn.addEventListener("input",function(){if(cfg.onExprChange)cfg.onExprChange(exprIn.value||"");syncUi(true);});exprIn.addEventListener("keydown",function(e){if(e.key==="Enter"){e.preventDefault();e.stopPropagation();closePanel();}});if(exprClr){exprClr.addEventListener("click",function(e){e.preventDefault();e.stopPropagation();exprIn.value="";if(cfg.onExprChange)cfg.onExprChange("");syncUi(true);exprIn.focus();});}}}panel.appendChild(hdrDiv);itemsWrapper.appendChild(ul);panel.appendChild(itemsWrapper);document.body.appendChild(panel);hostEl.appendChild(dd);dd._pvPanel=panel;function renderPillLabel(ico,icls,txt){var clsOk=(icls&&/^[a-z0-9 _-]+$/i.test(icls))?(" "+icls):"";labelSpan.innerHTML='<span class="rc-pv-opt-inner"><i class="fa-regular '+ico+clsOk+' rc-pv-opt-ico" aria-hidden="true"></i><span class="rc-pv-opt-txt">'+escapeHtml(txt)+"</span></span>";}function rebuildItems(){ul.innerHTML="";var curVal=String(cfg.getValue()||cfg.defaultValue||"");(cfg.options||[]).forEach(function(opt){var isSel=(String(opt.value)===curVal),li=mkEl("li","p-dropdown-item"+(isSel?" p-highlight":"")),clsOk=opt.iconCls?(" "+opt.iconCls):"";li.setAttribute("role","option");li.setAttribute("aria-selected",isSel?"true":"false");li.innerHTML='<span class="rc-pv-opt-inner"><i class="fa-regular '+opt.icon+clsOk+' rc-pv-opt-ico" aria-hidden="true"></i><span class="rc-pv-opt-txt">'+escapeHtml(opt.label)+"</span></span>";li.addEventListener("mousedown",function(e){e.preventDefault();});li.addEventListener("click",function(e){e.preventDefault();e.stopPropagation();if(cfg.onSelect)cfg.onSelect(opt.value);closePanel();syncUi(false);});ul.appendChild(li);});}function syncUi(skipInput){var curVal=String(cfg.getValue()||cfg.defaultValue||""),opts=cfg.options||[],found=opts[0]||{value:"",label:"All",shortLabel:"All",icon:"fa-filter",iconCls:"is-muted"};for(var i=0;i<opts.length;i++){if(String(opts[i].value)===curVal){found=opts[i];break;}}if(cfg.kind==="battery"){var ex=String((cfg.getExpr&&cfg.getExpr())||"").trim();if(exprIn&&!skipInput&&exprIn.value!==ex)exprIn.value=ex;if(exprIn)exprIn.classList.toggle("is-filled",ex!=="");if(exprClr)exprClr.style.display=(ex!=="")?"inline-flex":"none";var hasSt=(curVal!==String(cfg.defaultValue||"all")&&curVal!==""),hasEx=(ex!=="");dd.classList.toggle("is-filled",hasSt||hasEx);if(!hasSt&&!hasEx){renderPillLabel("fa-filter","is-muted","All");}else if(!hasSt&&hasEx){var exDisp=(ex.indexOf("%")>=0)?ex:(ex+"%");renderPillLabel("fa-battery-three-quarters","is-muted",exDisp);}else if(hasSt&&!hasEx){renderPillLabel(found.icon,found.iconCls,found.shortLabel||found.label);}else{renderPillLabel(found.icon,found.iconCls,(found.shortLabel||found.label)+" · "+ex);}}Array.prototype.forEach.call(ul.children,function(li,idx){var op=opts[idx];if(!op)return;var s=(String(op.value)===curVal);li.classList.toggle("p-highlight",s);li.setAttribute("aria-selected",s?"true":"false");});}function positionPanel(){var r=dd.getBoundingClientRect(),sb=window.innerHeight-r.bottom-12,sa=r.top-12,minW=Math.max(r.width,218);panel.style.maxWidth="calc(100vw - 24px)";panel.style.minWidth=Math.min(minW,Math.max(140,window.innerWidth-24))+"px";var pw=Math.max(minW,panel.offsetWidth||0);panel.style.left=Math.max(12,Math.min(r.left,window.innerWidth-pw-12))+"px";if(sb<220&&sa>sb){panel.style.top="auto";panel.style.bottom=(window.innerHeight-r.top+4)+"px";}else{panel.style.bottom="auto";panel.style.top=(r.bottom+4)+"px";}}function openPanel(){document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(o){if(o!==dd&&o._pvClose)o._pvClose();});rebuildItems();syncUi(false);panel.style.display="block";dd.classList.add("p-focus","p-overlay-open","p-inputwrapper-focus");labelSpan.setAttribute("aria-expanded","true");positionPanel();}function closePanel(){panel.style.display="none";dd.classList.remove("p-focus","p-overlay-open","p-inputwrapper-focus");labelSpan.setAttribute("aria-expanded","false");}dd._pvClose=closePanel;dd._pvPosition=positionPanel;dd.addEventListener("click",function(e){e.preventDefault();e.stopPropagation();if(dd.classList.contains("p-overlay-open"))closePanel();else openPanel();});labelSpan.addEventListener("keydown",function(e){if(e.key==="Enter"||e.key===" "||e.key==="ArrowDown"){e.preventDefault();if(!dd.classList.contains("p-overlay-open"))openPanel();}});rebuildItems();syncUi(false);return{sync:function(){syncUi(false);},close:closePanel,el:dd};};
window.buildHbmForecastDatasets=function(rows,datasetsById,effMinSec,nowSec,critThr,isDark){var histSpan=Math.max(86400,nowSec-effMinSec),maxFwdCap=Math.max(3*86400,Math.round(histSpan*0.75)),cThr=Number(critThr||10),candidates=[],bestFwd=0;rows.forEach(function(r){var id=String(r.id),baseDs=datasetsById[id];if(!baseDs||baseDs.hidden)return;var dpd=Number(r.drainPerDay||0),cur=(r.batteryPct!==null&&r.batteryPct!==undefined)?Number(r.batteryPct):null,isDraining=(r.trendState==="fast"||r.trendState==="draining")?(dpd>0.0001):(dpd>=0.035);if(isDraining&&cur!==null&&cur>cThr){var secToCrit=Math.round(((cur-cThr)/dpd)*86400);if(secToCrit>1800){var useFwd=Math.min(secToCrit,maxFwdCap);if(useFwd>bestFwd)bestFwd=useFwd;candidates.push({row:r,col:baseDs.borderColor,cur:cur,dpd:dpd,secToCrit:secToCrit});}}});if(candidates.length===0||bestFwd<=0)return{maxXSec:nowSec,forecasts:[]};var horizonSec=nowSec+Math.min(maxFwdCap,Math.round(bestFwd*1.04)),bgDot=isDark?"#1e1e24":"#ffffff",out=candidates.map(function(c){var endSec=Math.min(nowSec+c.secToCrit,horizonSec),dtDays=(endSec-nowSec)/86400.0,endPct=Math.max(cThr,Math.round((c.cur-(c.dpd*dtDays))*10)/10),etaDays=Math.max(1,Math.round(c.secToCrit/86400));return{devId:String(c.row.id),isForecast:true,etaDays:etaDays,critThr:cThr,label:c.row.name+" (Forecast)",shortName:c.row.name,data:[{x:nowSec,y:c.cur},{x:endSec,y:endPct}],borderColor:c.col,backgroundColor:"transparent",fill:false,borderWidth:2.0,borderDash:[6,4],stepped:false,cubicInterpolationMode:"default",tension:0,pointRadius:[0,3.4],pointHoverRadius:[0,5.5],pointBackgroundColor:bgDot,pointBorderColor:c.col,pointBorderWidth:2};});return{maxXSec:horizonSec,forecasts:out};};
window.applyHbmChartFontDefaults=function(){if(typeof window.Chart==="function"&&window.Chart.defaults&&window.Chart.defaults.font){window.Chart.defaults.font.family="Roboto, Helvetica, Arial, sans-serif";window.Chart.defaults.font.size=12;}};
'''
    }
}
// ============================================================================

def handleRenderDashboardRedirect() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) {
        warnLog("Rejected unauthorized request to /dashboard")
        return render(status: 401, contentType: "text/html; charset=utf-8", data: "<h3>401 Unauthorized &mdash; Invalid or missing OAuth access_token.</h3>")
    }
    String parentMainHref = "/installedapp/configure/${app.id}/mainPage"
    String html = stripLibraryMarkers("""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="referrer" content="same-origin">
<meta http-equiv="refresh" content="0;url=${parentMainHref}">
<title>Hub Battery Monitor</title>
</head>
<body><p>Redirecting to <a href="${parentMainHref}" id="batteryTable">Hub Battery Monitor Main Page</a>...</p></body>
</html>""")
    return render(contentType: "text/html; charset=utf-8", data: html)
}

Map mainPage(Map params = null) {
    debugLog("mainPage loaded.")
    Boolean oauthActive = ensureAccessToken()
    ensureInitialInstallDefaults()
    ensureRuntimeSchedulesAndSubscriptionsSynced()
    ensureStaticPrewarmScheduled(1)

    Boolean seedNotifyDefault = !isNotifyDevicesConfigured()
    Boolean inlinePoolSync = !isDevicePoolConfigured() || seedNotifyDefault || (params?.syncDevices?.toString() == "1")
    Map snap = evaluateAllMonitoredDevices()

    dynamicPage(name: "mainPage", title: "", install: true, uninstall: true) {
        if (inlinePoolSync) {
            section {
                paragraph """${renderParentPageHeadStyles()}<div class="rc-seed-marker native-config-hidden" style="display:none!important;"></div>"""
                input "devicePoolConfiguredFlag", "bool", title: "", defaultValue: true, width: 12
                input "notifyDevicesConfiguredFlag", "bool", title: "", defaultValue: true, width: 12
                DEVICE_POOL_CATALOG.each { Map cat ->
                    input(
                        name: cat.input as String,
                        type: cat.cap as String,
                        title: cat.title as String,
                        multiple: true,
                        required: false,
                        hideWhenEmpty: true,
                        width: 12
                    )
                }
                if (seedNotifyDefault) {
                    input(
                        name: "notificationDevices",
                        type: "capability.notification",
                        title: "Notification Devices",
                        multiple: true,
                        required: false,
                        hideWhenEmpty: true,
                        width: 12
                    )
                }
            }
        }

        section {
            StringBuilder topHtml = new StringBuilder(16384)
            topHtml.append(renderAppHeaderOverview(!inlinePoolSync))
            if (!oauthActive) {
                topHtml.append(stripLibraryMarkers("""
<div class="reliability-center w-full"><div class="surface-card border-1 surface-border border-round-lg p-3 mb-3 flex align-items-center gap-3">
  <span class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem p-tag p-tag-warning" aria-hidden="true"><i class="fa-regular fa-triangle-exclamation text-xl"></i></span>
  <div class="text-sm line-height-3"><strong>OAuth Setup Required:</strong> To enable live battery updates and history graphs, go to <em>Developer Tools &rarr; Apps Code</em>, open <strong>Hub Battery Monitor</strong>, click the <strong>OAuth</strong> button in the top toolbar, and click <strong>Update</strong>.</div>
</div></div>
"""))
            }
            topHtml.append(renderTopKpiCards(snap))
            paragraph topHtml.toString()

            href name: "toConfigPage",
                 title: "Battery Monitor Settings",
                 page: "configPage",
                 description: ""

            href name: "toComparePage",
                 title: "Battery History Comparison",
                 page: "comparePage",
                 description: ""

            paragraph renderMainPageBatteryTableCard(snap, inlinePoolSync)
        }
    }
}

String renderAppHeaderOverview(Boolean includeHeadStyles = true) {
    String headBlock = includeHeadStyles ? renderParentPageHeadStyles() : ""
    return stripLibraryMarkers("""
${headBlock}
<div class="reliability-center w-full">
  <div class="rc-hub-topbar flex justify-content-end align-items-center mb-3">
    <div class="rc-hub-topbar-actions flex flex-wrap gap-2">
      <span class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button flex-shrink-0 rc-help-trigger rc-topbar-help-trigger" tabindex="0" aria-label="Overview &amp; Quick Guide" data-pc-name="button" data-pc-section="root">
        <span class="p-button-icon fa-regular fa-circle-question" data-pc-section="icon"></span>
        <span class="p-button-label" data-pc-section="label">&nbsp;</span>
        <span class="rc-help-popup rc-topbar-help-popup surface-card border-1 surface-border border-round-lg p-3">
          <span class="block font-semibold text-base text-900 mb-2">Overview &amp; Quick Guide</span>
          <span class="block text-sm text-600 line-height-3 mb-2">Monitor battery percentages and silent/stale device activity across all battery-powered hub devices in one clean UI2 table.</span>
          <ol class="mt-2 pt-2 pl-4 mb-0 text-sm text-900 line-height-3 border-top-1 surface-border">
            <li class="mb-1"><strong>Automatic Battery Discovery:</strong> All <code>capability.battery</code> devices on your hub are discovered and included automatically (including newly paired sensors, with automatic <code>(#DeviceID)</code> disambiguation whenever duplicate device names exist). Click <strong>Configure</strong> (or the gear icon) to automatically exclude disabled Hubitat devices or filter and bulk-exclude specific devices.</li>
            <li class="mb-1"><strong>Customizable Status &amp; Trend Boundaries:</strong> Open <strong>Configure &rarr; Status and Trend Boundaries</strong> to customize <strong>OK / Low / Critical</strong> percentages, <strong>Stale / Offline</strong> hours, <strong>&middot; New</strong> replacement mark duration &amp; jump detection thresholds, <strong>Fast Drain / Draining / Stable</strong> discharge boundaries, and <strong>Collecting</strong> warm-up days. Open views auto-refresh once per minute.</li>
            <li class="mb-1"><strong>In-Header Filtering, Drain Trend &amp; Battery History Graphs:</strong> Click any KPI card above, hover any <strong>Trend</strong> (or <strong>&middot; New</strong> Status) pill to inspect its outlier-proof drain breakdown and swap details, filter or sort inside any column header, click any <strong>Device</strong> name or <strong>Graph</strong> sparkline/button to open its history curve (with <strong>Latest year / Latest month / Latest week</strong> range selector, top-right <strong>Latest trend</strong>, battery-swap annotations, and dashed Critical forecast line), or click <strong>Compare</strong> in the <strong>Graph</strong> column header.</li>
            <li><strong>Configurable Summary &amp; Critical Alert Templates:</strong> Enable a <strong>Scheduled Summary</strong>, an <strong>Immediate Critical Alert</strong> (deduplicated until replaced), or both under <strong>Configure</strong>, each with its own customizable <strong>Title</strong> &amp; <strong>Main Section</strong>, status icons, <code>{variables}</code>, and live preview.</li>
          </ol>
        </span>
      </span>
      <a href="/hub/fileManager" target="_blank" class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button app-button-link flex-shrink-0" title="Open Hubitat File Manager" aria-label="Open Hubitat File Manager" data-pc-name="button" data-pc-section="root">
        <span class="p-button-icon fa-regular fa-folder-tree" data-pc-section="icon"></span>
        <span class="p-button-label" data-pc-section="label">&nbsp;</span>
      </a>
      <button type="button" id="topGearConfigBtn" class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button flex-shrink-0" title="Battery Monitor Settings" aria-label="Battery Monitor Settings" data-pc-name="button" data-pc-section="root">
        <span class="p-button-icon fa-regular fa-gear" data-pc-section="icon"></span>
        <span class="p-button-label" data-pc-section="label">&nbsp;</span>
      </button>
    </div>
  </div>
</div>
""")
}

String renderTopKpiCards(Map snap) {
    Map counts = (Map) (snap?.counts ?: [:])
    int total = (counts.total instanceof Number) ? ((Number) counts.total).intValue() : 0
    int okCnt = (counts.ok instanceof Number) ? ((Number) counts.ok).intValue() : 0
    int attCnt = (counts.attention instanceof Number) ? ((Number) counts.attention).intValue() : 0
    int critCnt = (counts.critical instanceof Number) ? ((Number) counts.critical).intValue() : 0
    int lowCnt = (counts.low instanceof Number) ? ((Number) counts.low).intValue() : 0
    int staleCnt = (counts.stale instanceof Number) ? ((Number) counts.stale).intValue() : 0
    int roomCnt = (counts.rooms instanceof Number) ? ((Number) counts.rooms).intValue() : 0
    int lowCritCnt = critCnt + lowCnt
    int staleHrs = (snap?.staleHours instanceof Number) ? ((Number) snap.staleHours).intValue() : 24
    int excludedCnt = (snap?.excludedCount instanceof Number) ? ((Number) snap.excludedCount).intValue() : 0
    int disabledExclCnt = (snap?.disabledExcludedCount instanceof Number) ? ((Number) snap.disabledExcludedCount).intValue() : 0

    String lowCritBadgeCls = (critCnt > 0) ? "p-tag p-tag-danger" : ((lowCnt > 0) ? "p-tag p-tag-warning" : "reliability-healthy-icon")
    String lowCritIconCls = (critCnt > 0) ? "fa-battery-empty" : ((lowCnt > 0) ? "fa-battery-quarter" : "fa-circle-check")
    String lowCritSub = (lowCritCnt == 0)
        ? "All batteries above ${snap?.lowThresholdPct ?: 25}%"
        : "${critCnt} critical &middot; ${lowCnt} low"

    String staleBadgeCls = (staleCnt > 0) ? "p-tag p-tag-warning" : "reliability-healthy-icon"
    String staleIconCls = (staleCnt > 0) ? "fa-clock" : "fa-circle-check"
    String staleSub = (staleCnt == 0)
        ? "All devices active within ${staleHrs}h"
        : "${staleCnt} offline or silent &gt; ${staleHrs}h"

    String freqLbl = (snap?.summaryFrequency == "every2days") ? "Every 2 days" : ((snap?.summaryFrequency == "weekly") ? "Weekly" : "Daily")
    String schedTxt = (snap?.scheduledSummaryOn == true) ? "Scheduled summary: ${freqLbl} ${escapeHtml((snap?.summaryHour ?: '08:00').toString())}" : "Scheduled summary: Off"
    String critAlertTxt = (snap?.immediateCriticalOn == true) ? "Immediate critical alert: On" : "Immediate critical alert: Off"
    String exclDetail = (disabledExclCnt > 0)
        ? ((disabledExclCnt == excludedCnt) ? "${excludedCnt} excluded (disabled)" : "${excludedCnt} excluded (${disabledExclCnt} disabled)")
        : "${excludedCnt} excluded"
    String exclSpan = (excludedCnt > 0) ? """<span aria-hidden="true">&middot;</span><span>${exclDetail}</span>""" : ""

    return stripLibraryMarkers("""
<div class="reliability-center w-full">
  <div class="grid mb-2">
    <div class="col-12 lg:col-4">
      <section id="dataCollectionProxyCard" class="hbm-kpi-clickable surface-card border-1 surface-border border-round-lg p-3 h-full flex flex-wrap align-items-center gap-3" title="Click to show all monitored battery devices">
        <span class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem reliability-healthy-icon" aria-hidden="true">
          <i class="fa-regular fa-battery-three-quarters text-xl"></i>
        </span>
        <div class="flex-1" style="min-width:9.5rem;">
          <div id="kpiMonitoredCnt" class="text-2xl font-semibold">${total}</div>
          <div class="font-medium">Monitored batteries</div>
          <div id="kpiMonitoredSub" class="text-sm text-600 mt-1">${roomCnt} room${roomCnt == 1 ? '' : 's'} &middot; ${okCnt} healthy</div>
        </div>
        <button type="button" id="openConfigPageBtn" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0">
          <span class="p-button-icon p-button-icon-left fa-regular fa-sliders-up"></span>
          <span class="p-button-label">Configure</span>
        </button>
      </section>
    </div>
    <div class="col-12 lg:col-4">
      <section id="kpiAttentionCard" class="hbm-kpi-clickable surface-card border-1 surface-border border-round-lg p-3 h-full flex align-items-center gap-3" title="Click to filter Low and Critical battery devices">
        <span id="kpiAttentionIconWrap" class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem ${lowCritBadgeCls}" aria-hidden="true">
          <i id="kpiAttentionIcon" class="fa-regular ${lowCritIconCls} text-xl"></i>
        </span>
        <div class="flex-1 min-w-0">
          <div id="kpiAttentionCnt" class="text-2xl font-semibold">${lowCritCnt}</div>
          <div class="font-medium">Low &amp; critical</div>
          <div id="kpiAttentionSub" class="text-sm text-600 mt-1">${lowCritSub}</div>
        </div>
      </section>
    </div>
    <div class="col-12 lg:col-4">
      <section id="kpiStaleCard" class="hbm-kpi-clickable surface-card border-1 surface-border border-round-lg p-3 h-full flex align-items-center gap-3" title="Click to filter Stale / Offline battery devices">
        <span id="kpiStaleIconWrap" class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem ${staleBadgeCls}" aria-hidden="true">
          <i id="kpiStaleIcon" class="fa-regular ${staleIconCls} text-xl"></i>
        </span>
        <div class="flex-1 min-w-0">
          <div id="kpiStaleCnt" class="text-2xl font-semibold">${staleCnt}</div>
          <div class="font-medium">Stale / offline</div>
          <div id="kpiStaleSub" class="text-sm text-600 mt-1">${staleSub}</div>
        </div>
      </section>
    </div>
  </div>
  <div class="flex flex-wrap align-items-center gap-2 text-sm text-600 mb-3" role="status">
    <span id="statusThresholdsTxt">Low &le; ${snap?.lowThresholdPct ?: 25}% &middot; Critical &le; ${snap?.criticalThresholdPct ?: 10}% &middot; Stale &gt; ${snap?.staleHours ?: 24}h</span>
    <span aria-hidden="true">&middot;</span>
    <span id="statusSchedSummaryTxt">${schedTxt}</span>
    <span aria-hidden="true">&middot;</span>
    <span id="statusCritAlertTxt">${critAlertTxt}</span>
    ${exclSpan}
  </div>
</div>
""")
}

String renderMainPageBatteryTableCard(Map snap, Boolean inlinePoolSync) {
    String rawTok = (state.accessToken ?: "").toString()
    String editorKeySafe = (state.editorKey ?: "").toString()
    List<Map> seedCatalogList = DEVICE_POOL_CATALOG.collect { [input: (it.input as String), cap: (it.cap as String)] }
    if (!isNotifyDevicesConfigured()) {
        seedCatalogList.add([input: "notificationDevices", cap: "capability.notification"])
    }

    Map bootMap = [
        appId          : (app.id ?: "").toString(),
        appLabel       : app.getLabel() ?: "Hub Battery Monitor",
        version        : APP_VERSION,
        apiBase        : "/apps/api/${app.id}",
        accessToken    : rawTok,
        editorKey      : editorKeySafe,
        inlinePoolSync : (inlinePoolSync == true),
        seedPoolCatalog: seedCatalogList,
        initialData    : snap
    ]
    String bootJson = safeInlineJson(bootMap)
    String mountFn = "_rcMountBatteryMonitorMain_${STATIC_BUNDLE_VERSION}"
    String jsUrl = getStaticAssetApiUrl("parent_js")
    String scriptBlockHtml = jsUrl
        ? """<script>(function(){var b=${bootJson},fn='${mountFn}',u='${jsUrl}';if(typeof window[fn]==='function'){window[fn](b);return;}var s=document.createElement('script');s.src=u;s.async=false;s.onload=function(){if(typeof window[fn]==='function')window[fn](b);};document.head.appendChild(s);})();</script>"""
        : """<script>(function(){${getParentDashboardBundleJs()}\nwindow['${mountFn}'](${bootJson});})();</script>"""

    return stripLibraryMarkers("""
<section id="batteryDevicesCard" class="p-card p-component border-1 surface-border border-round-lg shadow-none mb-3" data-pc-name="card" data-pc-section="root">
  <div class="hbm-static-card-header">
    <div class="hubitat-summary-left flex align-items-center">
      <span>Battery Devices</span>
      <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question text-base"></i><span class="rc-help-popup">Sorted alphabetically by <strong>Device</strong> (<code>A&ndash;Z, &aelig;, &oslash;, &aring;</code>) by default and auto-refreshed every 60 seconds while open. Hover any <strong>Trend</strong> pill (or <strong>&middot; New</strong> Status pill during the configured replacement window, default 3 days) for full drain-rate, lifetime, and swap details, filter by <strong>Status</strong> (including <strong>Recently Replaced</strong>), <strong>Type</strong>, or <strong>Room</strong>, or click any <strong>Device</strong> / <strong>Graph</strong> to view its history curve, battery-swap annotations, and Critical forecast trajectory.</span></span>
    </div>
    <div class="hubitat-summary-right">
      <div id="hbmHeaderActions" class="flex flex-wrap align-items-center gap-2">
        <button type="button" id="resetFiltersBtn" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn white-space-nowrap" title="Reset search, filters, and default alphabetical sort">
          <span class="p-button-icon p-button-icon-left fa-regular fa-filter-slash"></span><span class="p-button-label">Reset</span>
        </button>
      </div>
    </div>
  </div>

  <div class="rc-accordion-body">
    <div id="hbmShoppingRollupBar" class="hbm-rollup-bar" style="display:none;"></div>

    <div id="batteryTableWrap" class="hbm-table-scroll p-datatable p-component p-datatable-sm p-datatable-hoverable-rows border-1 surface-border border-round-lg">
      <table id="batteryTable" class="hbm-table p-datatable-table">
        <thead id="batteryThead" class="p-datatable-thead"></thead>
        <tbody id="batteryTbody" class="p-datatable-tbody"></tbody>
      </table>
    </div>

    <div class="flex flex-wrap align-items-center justify-content-between gap-2 px-1 text-sm text-600">
      <span id="hbmShowingCountTxt">Loading battery devices...</span>
      <span id="hbmInlineSaveStatusTxt"></span>
    </div>
  </div>
</section>
${scriptBlockHtml}
""")
}

// ============================================================================
// CONFIG PAGE (PRIMEVUE SECTION CARDS, ALERT TOGGLES & MODERN DEVICE PICKERS)
// ============================================================================

Map configPage(Map params = null) {
    debugLog("configPage opened.")
    ensureAccessToken()
    ensureInitialInstallDefaults()

    Map<String, String> hourOptions = new LinkedHashMap<String, String>()
    for (int h = 0; h < 24; h++) {
        String key = String.format("%02d:00", h)
        hourOptions.put(key, key)
    }

    dynamicPage(name: "configPage", title: "", nextPage: "mainPage", nextText: "Done") {
        section {
            paragraph """<div class="rc-header-card native-config-hidden" style="display:none!important;">${renderConfigPageBootstrapStyles()}</div>"""
            input "devicePoolConfiguredFlag", "bool", title: "", defaultValue: true, width: 12
            input "notifyDevicesConfiguredFlag", "bool", title: "", defaultValue: true, width: 12
            DEVICE_POOL_CATALOG.each { Map cat ->
                input(
                    name: cat.input as String,
                    type: cat.cap as String,
                    title: cat.title as String,
                    multiple: true,
                    required: false,
                    hideWhenEmpty: true,
                    width: 12
                )
            }
        }

        section("Status and Trend Boundaries") {
            paragraph """<div class="rc-cfg-subsec-marker" data-subsec="statusBounds" data-title="Status &amp; Replacement Boundaries" data-open="true" style="display:none;"></div><div class="text-sm text-600 line-height-3">Customize the percentage, stale-activity, and battery-replacement boundaries used to classify <strong>Status</strong> pills (<strong>OK</strong>, <strong>Low</strong>, <strong>Critical</strong>, <strong>Stale / Offline</strong>, and <strong>&middot; New</strong>).</div>"""

            input name: "lowThresholdPct",
                  type: "number",
                  title: "Low Battery Threshold (% — 5 to 90; OK is above this %; default 25)",
                  range: "5..90",
                  defaultValue: 25,
                  required: false,
                  width: 12

            input name: "criticalThresholdPct",
                  type: "number",
                  title: "Critical Battery Threshold (% — 1 to 50, must be below Low threshold; default 10)",
                  range: "1..50",
                  defaultValue: 10,
                  required: false,
                  width: 12

            input name: "staleHours",
                  type: "number",
                  title: "Stale / Offline Activity Threshold (Hours without real device check-in — 1 to 720; drivers reporting offline are flagged immediately; default 24)",
                  range: "1..720",
                  defaultValue: 24,
                  required: false,
                  width: 12

            input name: "replacementBadgeDays",
                  type: "number",
                  title: "Recently Replaced ('· New') Status Mark Duration (Days — 0 to 30; set 0 to disable '· New'; default 3)",
                  range: "0..30",
                  defaultValue: 3,
                  required: false,
                  width: 12

            input name: "replacementJumpPct",
                  type: "number",
                  title: "Standard Battery Replacement Detection Jump (+% — 5 to 80; upward jump from any level; default 20)",
                  range: "5..80",
                  defaultValue: 20,
                  required: false,
                  width: 12

            input name: "lowLevelReplacementJumpPct",
                  type: "number",
                  title: "Low-Voltage / NiMH Replacement Detection Jump (+% when starting <= 15% — 3 to 50; default 8)",
                  range: "3..50",
                  defaultValue: 8,
                  required: false,
                  width: 12

            paragraph """<div id="rcStatusBoundariesPreview"></div>"""

            paragraph """<div class="rc-cfg-subsec-marker" data-subsec="trendBounds" data-title="Trend &amp; Drain Rate Boundaries" data-open="true" style="display:none;"></div><div class="text-sm text-600 line-height-3">Select the drain rate display unit (<code>%/day</code>, <code>%/week</code>, or <code>%/month</code>) and configure the discharge and warm-up boundaries used to classify <strong>Trend</strong> pills into <strong>Fast Drain</strong>, <strong>Draining</strong>, <strong>Stable</strong>, and <strong>Collecting</strong>.</div>"""

            input name: "trendRateUnit",
                  type: "enum",
                  title: "Drain Rate Display Unit (applies to main table and Compare view)",
                  options: [
                      "day"  : "Per Day (%/day)",
                      "week" : "Per Week (%/week — Default)",
                      "month": "Per Month (%/month)"
                  ],
                  defaultValue: "week",
                  required: false,
                  width: 12

            input name: "fastDrainRatePerWeek",
                  type: "decimal",
                  title: "Fast Drain Minimum Rate (% per week — 0.1 to 100; default 2.0)",
                  range: "0.1..100",
                  defaultValue: 2.0,
                  required: false,
                  width: 12

            input name: "drainingRatePerWeek",
                  type: "decimal",
                  title: "Draining Minimum Rate (% per week — 0.05 to 99, must be below Fast Drain; anything lower is Stable; default 0.25)",
                  range: "0.05..99",
                  defaultValue: 0.25,
                  required: false,
                  width: 12

            input name: "collectingMinDays",
                  type: "number",
                  title: "Collecting Minimum Warm-Up Days (Distinct days in current battery cycle before computing a trend — 2 to 14; default 3)",
                  range: "2..14",
                  defaultValue: 3,
                  required: false,
                  width: 12

            paragraph """<div id="rcTrendThresholdsPreview"></div>"""
        }

        section("Battery History and Graphing") {
            input name: "historyRetentionDays",
                  type: "number",
                  title: "Battery History Retention (Days — 1 to 3650, up to 10 years; default 365 days / 1 year)",
                  range: "1..3650",
                  defaultValue: 365,
                  required: false,
                  width: 12

            input name: "graphSmoothing",
                  type: "enum",
                  title: "Graph Curve and Smoothing (raw stored data is never altered)",
                  options: [
                      "filtered": "Filtered Smooth (Coin-Cell Bounce Filter)",
                      "smooth"  : "Smooth (Exact Values — Default)",
                      "stepped" : "Stepped (Exact Event Holds)"
                  ],
                  defaultValue: "smooth",
                  required: false,
                  width: 12

            input name: "graphYScale",
                  type: "enum",
                  title: "Y-Axis Scaling (applies to history popups, Compare view, and generated URLs)",
                  options: [
                      "adjusted": "Adjusted Range (±10%, clamped 0–100% — Default)",
                      "full"    : "Full Range (0–100%)"
                  ],
                  defaultValue: "adjusted",
                  required: false,
                  width: 12
        }

        section("Notifications and Alerts") {
            paragraph """<div class="rc-cfg-subsec-marker" data-subsec="devices" data-title="Notification Devices" style="display:none;"></div><div class="text-sm text-600 mb-3 line-height-3">Select one or more notification devices to receive enabled <strong>Scheduled Summaries</strong> and/or <strong>Immediate Critical Alerts</strong> configured below.</div><div id="rcNotifyDevicePicker"></div>"""

            input name: "notificationDevices",
                  type: "capability.notification",
                  title: "Notification Devices",
                  multiple: true,
                  required: false,
                  hideWhenEmpty: true,
                  width: 12

            paragraph """<div class="rc-cfg-subsec-marker" data-subsec="summary" data-title="Scheduled Summary Notification" data-accent="summary" style="display:none;"></div><div class="text-sm text-600 line-height-3">Sends a recurring battery digest at your chosen schedule.</div>"""

            input name: "enableScheduledSummary",
                  type: "bool",
                  title: "Enable Scheduled Summary Notification",
                  defaultValue: false,
                  width: 12

            input name: "summaryFrequency",
                  type: "enum",
                  title: "Scheduled Summary Frequency",
                  options: ["daily": "Daily", "every2days": "Every 2 Days", "weekly": "Weekly (Mondays)"],
                  defaultValue: "daily",
                  required: false,
                  width: 12

            input name: "summaryHour",
                  type: "enum",
                  title: "Scheduled Summary Time",
                  options: hourOptions,
                  defaultValue: "08:00",
                  required: false,
                  width: 12

            input name: "includeStaleInSummary",
                  type: "bool",
                  title: "Include Stale / Offline Devices in Scheduled Summary",
                  defaultValue: true,
                  width: 12

            input name: "skipSummaryWhenAllHealthy",
                  type: "bool",
                  title: "Do Not Send Notification When All Devices Are Healthy",
                  defaultValue: true,
                  width: 12

            paragraph """<div id="rcSummaryTemplateBuilder"></div>"""

            paragraph stripLibraryMarkers("""
<div class="flex flex-wrap align-items-center justify-content-end gap-2">
  <span id="sendTestSummaryBtnWrap" class="hbm-test-btn-wrap">
    <button type="button" id="sendTestSummaryBtn" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0">
      <span class="p-button-icon p-button-icon-left fa-regular fa-paper-plane"></span>
      <span class="p-button-label">Send Test Summary</span>
    </button>
  </span>
</div>
""")

            paragraph """<div class="rc-cfg-subsec-marker" data-subsec="alert" data-title="Immediate Critical Battery Alert" data-accent="alert" style="display:none;"></div><div class="text-sm text-600 line-height-3">Sends an instant push notification the moment a monitored device reports at or below the Critical % threshold (deduplicated per device until replaced).</div>"""

            input name: "enableImmediateCritical",
                  type: "bool",
                  title: "Enable Immediate Critical Battery Alert",
                  defaultValue: false,
                  width: 12

            paragraph """<div id="rcAlertTemplateBuilder"></div>"""

            paragraph stripLibraryMarkers("""
<div class="flex flex-wrap align-items-center justify-content-end gap-2">
  <span id="sendTestAlertBtnWrap" class="hbm-test-btn-wrap">
    <button type="button" id="sendTestAlertBtn" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0">
      <span class="p-button-icon p-button-icon-left fa-regular fa-bell"></span>
      <span class="p-button-label">Send Test Critical Alert</span>
    </button>
  </span>
</div>
""")
        }

        section("Excluded Battery Devices (Optional)") {
            paragraph """<div class="text-sm text-600 line-height-3">All battery-capable devices on your hub are monitored automatically by default. Automatically skip devices marked Disabled in Hubitat, or filter and toggle specific devices below (including 1-click bulk exclude for filtered matches; duplicate device names automatically show a clickable <code>(#DeviceID)</code> link to open that Hubitat device page).</div>"""

            input name: "excludeDisabledDevices",
                  type: "bool",
                  title: "Automatically exclude disabled Hubitat devices",
                  defaultValue: true,
                  width: 12

            paragraph """<div id="rcExcludedDevicePicker"></div>"""

            input name: "excludedBatteryDevices",
                  type: "capability.battery",
                  title: "Excluded Battery Devices",
                  multiple: true,
                  required: false,
                  hideWhenEmpty: true,
                  width: 12
        }

        section("Security & OAuth Token") {
            paragraph stripLibraryMarkers("""
<div class="flex align-items-center justify-content-between gap-3 flex-wrap">
  <div class="text-base text-900 line-height-3 mb-0" style="flex:1 1 240px; color: var(--text-primary);">
    <span>Regenerate OAuth access token and write editor key if existing endpoints are ever compromised.</span>
  </div>
  <div>
    <button type="button" id="proxyRegenerateOAuthBtn" class="p-button p-component reliability-action-button p-button-rounded p-button-danger px-3 white-space-nowrap flex-shrink-0"><span class="p-button-icon p-button-icon-left fa-regular fa-key"></span><span class="p-button-label">Regenerate OAuth Token</span></button>
  </div>
</div>
""")
            input name: "regenerateTokenBtn", type: "button", title: "Regenerate OAuth Token", width: 12
        }

        section("Logging") {
            input name: "enableInfo",
                  type: "bool",
                  title: "Enable Info Logging (logs summary notifications and critical battery alerts)",
                  defaultValue: true,
                  width: 12

            input name: "enableDebug",
                  type: "bool",
                  title: "Enable Debug Logging (automatically turns off after 30 minutes)",
                  defaultValue: false,
                  width: 12
        }
    }
}

String renderConfigPageBootstrapStyles() {
    List<Map> catalogMeta = DEVICE_POOL_CATALOG.collect { Map cat -> [input: (cat.input as String), cap: (cat.cap as String)] }
    Set<String> validPoolIdSet = new LinkedHashSet<String>(getAllPoolBatteryDevicesSorted().collect { it?.id?.toString()?.trim() ?: "" }.findAll { it })
    List<String> excludedIds = getExcludedDeviceIdSet().findAll { validPoolIdSet.contains(it) }.toList()
    List<String> notifyIds = getNotificationDeviceList().collect { it?.id?.toString() ?: "" }.findAll { it }
    Map snap = evaluateAllMonitoredDevices(false)
    List<Map> devRows = (List<Map>) (snap?.devices ?: [])
    Map<String, String> roomsById = new LinkedHashMap<String, String>()
    for (Map r : devRows) {
        String id = r?.id?.toString()?.trim()
        String rn = (r?.room ?: "").toString().trim()
        if (id && rn) roomsById.put(id, rn)
    }
    for (def nd : getNotificationDeviceList()) {
        String nid = nd?.id?.toString()?.trim()
        String nrn = ""
        try { nrn = (nd?.getRoomName() ?: "").toString().trim() } catch (Exception ignored) {}
        if (nid && nrn) roomsById.put(nid, nrn)
    }
    for (def d : getAllPoolBatteryDevicesSorted()) {
        String id = d?.id?.toString()?.trim()
        if (!id || roomsById.containsKey(id)) continue
        try {
            String rn = (d?.getRoomName() ?: "").toString().trim()
            if (rn) roomsById.put(id, rn)
        } catch (Exception ignored) {}
    }

    Map<String, String> summaryVars = buildSummaryTemplateContext(snap)
    Map sampleRow = null
    if (!devRows.isEmpty()) {
        List<Map> withPct = devRows.findAll { it.batteryPct != null }
        sampleRow = !withPct.isEmpty() ? withPct.min { (it.batteryPct as Integer) } : devRows[0]
    }
    Map<String, String> alertVars = buildAlertTemplateContext(
        sampleRow ? (sampleRow.rawName ?: sampleRow.name ?: "Sample Sensor").toString() : "Sample Sensor",
        sampleRow ? (sampleRow.room ?: "Unassigned").toString() : "Living Room",
        (sampleRow && sampleRow.batteryPct != null) ? (sampleRow.batteryPct as Integer) : getCriticalThresholdPct(),
        [type: (sampleRow?.batteryType ?: "CR2032")],
        sampleRow ? (sampleRow.driver ?: "Generic Zigbee Sensor").toString() : "Generic Zigbee Sensor",
        sampleRow ? (sampleRow.lastActivityRel ?: "10 minutes ago").toString() : "10 minutes ago"
    )

    String bootJson = safeInlineJson([
        appId             : (app.id ?: "").toString(),
        apiBase           : "/apps/api/${app.id}",
        accessToken       : (state.accessToken ?: "").toString(),
        editorKey         : (state.editorKey ?: "").toString(),
        showBatteryType   : FEATURE_SHOW_BATTERY_TYPE,
        poolCatalog           : catalogMeta,
        excludedIds           : excludedIds,
        excludeDisabledDevices: isExcludeDisabledDevicesEnabled(),
        disabledExcludedCount : ((snap?.disabledExcludedCount instanceof Number) ? ((Number) snap.disabledExcludedCount).intValue() : 0),
        notifyIds             : notifyIds,
        notifyConfigured  : isNotifyDevicesConfigured(),
        roomsById         : roomsById,
        lowThresholdPct           : getLowThresholdPct(),
        criticalThresholdPct      : getCriticalThresholdPct(),
        staleHours                : getStaleThresholdHours(),
        replacementBadgeDays      : getReplacementBadgeDays(),
        replacementJumpPct        : getReplacementJumpPct(),
        lowLevelReplacementJumpPct: getLowLevelReplacementJumpPct(),
        historyRetentionDays      : getHistoryRetentionDays(),
        graphSmoothing            : getGraphSmoothingSetting(),
        graphYScale               : getGraphYScaleSetting(),
        trendRateUnit             : getTrendRateUnitSetting(),
        fastDrainRatePerWeek      : getFastDrainRatePerWeek(),
        drainingRatePerWeek       : getDrainingRatePerWeek(),
        collectingMinDays         : getCollectingMinDays(),
        scheduledSummaryOn        : isScheduledSummaryEnabled(),
        summaryFrequency  : getSummaryFrequencySetting(),
        summaryHour       : getSummaryHourSetting(),
        immediateCriticalOn: isImmediateCriticalEnabled(),
        enableInfo        : isInfoEnabled(),
        enableDebug       : isDebugEnabled(),
        templates         : getEffectiveMessageTemplates(),
        defaultTemplates  : getDefaultMessageTemplates(),
        statusIcons       : getStatusIconMap(),
        summaryPreviewVars: summaryVars,
        alertPreviewVars  : alertVars
    ])
    String mountFn = "_rcMountBatteryConfig_${STATIC_BUNDLE_VERSION}"
    String cssUrl = getStaticAssetApiUrl("config_css")
    String jsUrl = getStaticAssetApiUrl("config_js")
    if (cssUrl && jsUrl) {
        return """${getSharedBootstrapHeadLinks()}<style class="rc-critical-style">${getCriticalAntiFoucCss()}</style><link rel="stylesheet" href="${cssUrl}"><script>(function(){var b=${bootJson},fn='${mountFn}',u='${jsUrl}';if(typeof window[fn]==='function'){window[fn](b);return;}var s=document.createElement('script');s.src=u;s.async=false;s.onload=function(){if(typeof window[fn]==='function')window[fn](b);};document.head.appendChild(s);})();</script>"""
    }
    return """${getSharedBootstrapHeadLinks()}<style class="rc-theme-style">${getConfigPageCssBlock()}</style><script>(function(){${getConfigPageBundleJs()}\nwindow['${mountFn}'](${bootJson});})();</script>"""
}

String getConfigPageCssBlock() {
    return getCachedStaticString("configPageCssBlock") {
        getSharedCssBlock() + "\n" + '''
.mdl-cell:empty, .mdl-card:empty { display: none !important; margin: 0 !important; padding: 0 !important; height: 0 !important; border: none !important; }
.rc-header-section-wrapper, .mdl-card:has(.rc-config-section-card), .mdl-card:has(.rc-header-card), .form-horizontal { background: transparent !important; border: none !important; box-shadow: none !important; padding: 0 !important; margin: 0 !important; min-height: unset !important; height: auto !important; width: 100% !important; max-width: 100% !important; display: block !important; box-sizing: border-box !important; overflow: visible !important; }
.rc-config-section-card { padding: 0 !important; margin: 0 0 1rem 0 !important; width: 100% !important; max-width: 100% !important; box-sizing: border-box !important; overflow: visible !important; display: block !important; background: var(--bg-primary) !important; }
.rc-config-section-card.rc-accent-summary, details.rc-sub-accordion.rc-accent-summary { border-left: 4px solid var(--primary-color, #3f51b5) !important; }
.rc-config-section-card.rc-accent-alert, details.rc-sub-accordion.rc-accent-alert { border-left: 4px solid var(--red-500, #ef4444) !important; }
details.rc-config-section-card > summary { padding: 1.25rem !important; font-size: 1.25rem !important; font-weight: 700 !important; color: var(--text-primary) !important; display: flex !important; flex-wrap: wrap !important; align-items: center !important; justify-content: space-between !important; gap: 0.75rem !important; cursor: pointer !important; user-select: none !important; list-style: none !important; }
details.rc-config-section-card[open] > summary { border-bottom: 1px solid var(--surface-border, var(--border-color)) !important; padding-bottom: 1rem !important; }
.rc-cfg-accordion-body { padding: 1.25rem !important; display: flex !important; flex-direction: column !important; gap: 1.25rem !important; width: 100% !important; box-sizing: border-box !important; }
.rc-cfg-accordion-body .mdl-card__supporting-text { display: flex !important; flex-direction: column !important; gap: 1.25rem !important; width: 100% !important; box-sizing: border-box !important; }
details.hubitat-accordion.rc-sub-accordion { padding: 0 !important; margin: 0 !important; width: 100% !important; max-width: 100% !important; box-sizing: border-box !important; overflow: visible !important; display: block !important; background: var(--bg-primary) !important; }
details.hubitat-accordion.rc-sub-accordion > summary { padding: 0.75rem 1rem !important; font-size: 1rem !important; font-weight: 600 !important; color: var(--text-primary) !important; background: var(--surface-ground, rgba(128, 128, 128, 0.06)) !important; border-radius: var(--border-radius, 0.5rem) !important; display: flex !important; flex-wrap: wrap !important; align-items: center !important; justify-content: space-between !important; gap: 0.75rem !important; cursor: pointer !important; user-select: none !important; list-style: none !important; }
details.hubitat-accordion.rc-sub-accordion[open] > summary { border-bottom: 1px solid var(--surface-border, var(--border-color)) !important; border-bottom-left-radius: 0 !important; border-bottom-right-radius: 0 !important; padding-bottom: 0.75rem !important; }
.rc-sub-accordion-body { padding: 1.25rem !important; display: flex !important; flex-direction: column !important; gap: 1.25rem !important; width: 100% !important; box-sizing: border-box !important; background: var(--bg-primary) !important; border-bottom-left-radius: var(--border-radius, 0.5rem) !important; border-bottom-right-radius: var(--border-radius, 0.5rem) !important; }
.rc-cfg-native-heading-hidden { display: none !important; height: 0 !important; margin: 0 !important; padding: 0 !important; }
.rc-config-section-card .mdl-grid { margin: 0 !important; padding: 0 !important; width: 100% !important; max-width: 100% !important; display: flex !important; flex-direction: column !important; gap: 1.25rem !important; box-sizing: border-box !important; overflow: visible !important; position: relative !important; }
.rc-config-section-card .mdl-grid:not(:has(.mdl-cell:not(.capability):not(.native-config-hidden)):not(:has(.rc-cfg-native-heading-hidden))):not(:has(details.rc-sub-accordion)) { display: none !important; margin: 0 !important; padding: 0 !important; height: 0 !important; }
.rc-config-section-card :is(.mdl-grid, .rc-sub-accordion-body) > .form-group:not(:has(.mdl-cell)):not(:has(input:not([type="hidden"]))) { position: absolute !important; width: 0 !important; height: 0 !important; margin: 0 !important; padding: 0 !important; overflow: hidden !important; pointer-events: none !important; }
.rc-cfg-accordion-body :is(.mdl-cell, [class*="mdl-cell--"], .col-12, .col-xs-12, .col-sm-12, .col-md-12, .field, .p-field) { margin: 0 !important; padding: 0 !important; width: 100% !important; max-width: 100% !important; flex: 0 0 auto !important; min-height: unset !important; display: block !important; box-sizing: border-box !important; overflow: visible !important; }
.rc-cfg-accordion-body .mdl-cell:has(> .rc-cfg-native-heading-hidden) { display: none !important; margin: 0 !important; }
.rc-config-section-card :is(.form-group, .mdl-textfield, .mdl-selectfield, .input-field, .he-input-wrapper, .SumoSelect) { margin: 0 !important; padding: 0 !important; width: 100% !important; max-width: 100% !important; display: block !important; position: relative !important; box-sizing: border-box !important; }
.rc-config-section-card :is(.mdl-textfield:after, .mdl-textfield:before, .mdl-selectfield:after, .mdl-selectfield:before, .mdl-textfield__label:after, .mdl-selectfield__icon, .mdl-selectfield > i, .SumoSelect > .CaptionCont, .SumoSelect > .optWrapper, .select-wrapper span.caret, .req-ind, .required-indicator) { display: none !important; content: none !important; }
.rc-config-section-card .p-dropdown.w-full { max-width: min(620px, 100%) !important; height: 2.75rem !important; min-height: 2.75rem !important; }
.rc-config-section-card .p-dropdown.w-full .p-dropdown-label { padding: 0 0.25rem 0 1rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; }
.rc-config-section-card :is(.control-label, label.mdl-textfield__label, label.mdl-selectfield__label, .mdl-cell > label, .form-group > label, .mdl-textfield > label, .field > label, .p-field > label):not(.mdl-switch):not(.mdl-checkbox):not(.rc-pv-switch-label) { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; font-weight: 600 !important; color: var(--text-primary) !important; margin: 0 0 0.375rem 0 !important; padding: 0 0 0 0.25rem !important; display: flex !important; align-items: center !important; position: static !important; top: auto !important; left: auto !important; transform: none !important; pointer-events: auto !important; width: 100% !important; line-height: 1.4 !important; }
.rc-config-section-card input[type="number"], .rc-config-section-card input[type="text"]:not(.rc-picker-q):not(.rc-tpl-title-input) { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; height: 2.75rem !important; min-height: 2.75rem !important; padding: 0.5rem 1rem !important; border-radius: 1.5rem !important; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--bg-primary) !important; color: var(--text-primary) !important; width: 100% !important; max-width: 380px !important; box-sizing: border-box !important; -moz-appearance: textfield !important; }
.rc-config-section-card input[type="number"]::-webkit-outer-spin-button, .rc-config-section-card input[type="number"]::-webkit-inner-spin-button { -webkit-appearance: none !important; margin: 0 !important; }
.rc-config-section-card div.flex.align-items-center.py-1 { padding: 0 !important; }
.rc-cfg-picker-box { border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background: var(--surface-ground, rgba(128, 128, 128, 0.04)); padding: 1rem; display: flex; flex-direction: column; gap: 0.75rem; }
.rc-cfg-picker-top { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 0.5rem; }
.rc-cfg-picker-list { display: flex; flex-direction: column; gap: 0.5rem; max-height: 280px; overflow-y: auto; padding-right: 0.25rem; }
.rc-cfg-dev-row { display: flex; align-items: center; justify-content: space-between; gap: 0.75rem; min-height: 2.75rem; padding: 0.5rem 0.75rem; border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background: var(--bg-primary); cursor: pointer; user-select: none; box-sizing: border-box; }
.rc-cfg-dev-row:hover { background: var(--surface-hover, rgba(128, 128, 128, 0.08)); }
.rc-cfg-dup-id-link { color: var(--primary-color, #3f51b5); font-size: 0.875rem; font-weight: 600; text-decoration: none; flex-shrink: 0; }
.rc-cfg-dup-id-link:hover { text-decoration: underline; }
.rc-tpl-box { border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background: var(--surface-ground, rgba(128, 128, 128, 0.04)); padding: 1.25rem; display: flex; flex-direction: column; gap: 1rem; margin: 0; }
.rc-tpl-hdr { display: flex !important; flex-wrap: wrap !important; align-items: center !important; justify-content: space-between !important; gap: 0.5rem !important; width: 100% !important; }
.rc-tpl-hdr > .rc-tpl-label { width: auto !important; max-width: 100% !important; flex: 1 1 auto !important; margin: 0 !important; }
.rc-tpl-hdr > div { margin-left: auto !important; flex: 0 0 auto !important; }
.rc-tpl-title { font-size: 1rem; font-weight: 700; color: var(--text-primary); display: inline-flex; align-items: center; gap: 0.5rem; }
.rc-tpl-field { display: flex; flex-direction: column; gap: 0.375rem; width: 100%; }
.rc-tpl-label { font-size: 1rem; font-weight: 600; color: var(--text-primary); padding-left: 0.25rem; margin: 0; }
.rc-tpl-title-input { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; height: 2.75rem !important; min-height: 2.75rem !important; padding: 0.5rem 1rem !important; border-radius: 1.5rem !important; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--bg-primary) !important; color: var(--text-primary) !important; width: 100% !important; box-sizing: border-box !important; }
.rc-tpl-body-textarea { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; line-height: 1.5 !important; min-height: 6rem !important; padding: 0.75rem 1rem !important; border-radius: var(--border-radius, 0.5rem) !important; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--bg-primary) !important; color: var(--text-primary) !important; width: 100% !important; resize: vertical !important; box-sizing: border-box !important; }
.rc-tpl-title-input:focus, .rc-tpl-body-textarea:focus { outline: none !important; border-color: var(--primary-color, #3f51b5) !important; }
.rc-tpl-chips-group { display: flex; flex-direction: column; gap: 0.5rem; }
.rc-tpl-chips-lbl { font-size: 0.75rem; font-weight: 600; color: var(--text-secondary); text-transform: uppercase; letter-spacing: 0.03em; padding-left: 0.25rem; }
.rc-tpl-chips-row { display: flex; flex-wrap: wrap; align-items: center; gap: 0.5rem; }
.rc-tpl-chip { display: inline-flex; align-items: center; justify-content: center; vertical-align: middle; gap: 0.25rem; font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; font-size: 0.75rem; line-height: 1.25; padding: 0.25rem 0.65rem; border-radius: 999px; border: 1px solid var(--surface-border, var(--border-color)); background: var(--bg-primary); color: var(--text-primary); cursor: pointer; user-select: none; transition: border-color 0.12s ease, background-color 0.12s ease; }
.rc-tpl-chip:hover { border-color: var(--primary-color, #3f51b5); background: var(--surface-hover, rgba(128, 128, 128, 0.1)); }
.rc-tpl-chip.is-icon-chip { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; padding: 0.25rem 0.65rem; }
.rc-tpl-preview { border: 1px dashed var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background: var(--bg-primary); padding: 1rem; display: flex; flex-direction: column; gap: 0.5rem; }
.rc-tpl-preview-hdr { font-size: 0.75rem; font-weight: 600; color: var(--text-secondary); text-transform: uppercase; letter-spacing: 0.03em; }
.rc-tpl-preview-body { font-size: 0.875rem; line-height: 1.5; color: var(--text-primary); white-space: pre-wrap; word-break: break-word; }
.hbm-test-btn-wrap { display: inline-flex; align-items: center; }
.hbm-test-btn-wrap.is-disabled-wrap { cursor: not-allowed; }
.hbm-test-btn-wrap.is-disabled-wrap > button { pointer-events: none !important; opacity: 0.55 !important; }
.hbm-test-err-txt { font-size: 0.875rem; color: var(--red-600, #dc2626); line-height: 1.35; word-break: break-word; }
[data-theme="dark"] .hbm-test-err-txt, [data-hubitat-theme="dark"] .hbm-test-err-txt { color: var(--red-400, #f87171); }
'''
    }
}

// ============================================================================
// COMPARE SUB-PAGE (UI2 DYNAMIC PAGE) & STANDALONE FULLSCREEN PAGE (/compare)
// ============================================================================

String buildComparePageBodyHtml(Map snap, Boolean isStandaloneFullscreen) {
    String rawTok = (state.accessToken ?: "").toString()
    String editorKeySafe = (isStandaloneFullscreen == true) ? "" : (state.editorKey ?: "").toString()
    String tokEnc = rawTok ? URLEncoder.encode(rawTok, "UTF-8") : ""
    String fullscreenHref = rawTok ? "/apps/api/${app.id}/compare?access_token=${tokEnc}" : "#"
    String subPageHref = "/installedapp/configure/${app.id}/comparePage"
    String mainPageHref = "/installedapp/configure/${app.id}/mainPage"

    Map bootMap = [
        appId         : (app.id ?: "").toString(),
        appLabel      : app.getLabel() ?: "Hub Battery Monitor",
        version       : APP_VERSION,
        apiBase       : "/apps/api/${app.id}",
        accessToken   : rawTok,
        editorKey     : editorKeySafe,
        isFullscreen  : (isStandaloneFullscreen == true),
        fullscreenHref: fullscreenHref,
        subPageHref   : subPageHref,
        mainPageHref  : mainPageHref,
        initialData   : snap
    ]
    String bootJson = safeInlineJson(bootMap)
    String mountFn = "_rcMountBatteryCompare_${STATIC_BUNDLE_VERSION}"
    String jsUrl = getStaticAssetApiUrl("compare_js")
    String hostBackBootJs = "try{if(!b.isFullscreen){var bar=document.getElementById('divAppUISettings');if(bar&&!document.getElementById('rcBackToParentWrap')){var pUrl=b.mainPageHref||('/installedapp/configure/'+encodeURIComponent(String(b.appId))+'/mainPage'),w=document.createElement('div'),a=document.createElement('a'),ic=document.createElement('i'),ttl='Back to '+(b.appLabel||'Hub Battery Monitor')+' (Esc)',tEl=document.getElementById('divAppUIAppTitle');w.id='rcBackToParentWrap';w.className='p-2';a.id='rcBackToParentLink';a.href=pUrl;a.title=ttl;a.setAttribute('aria-label',ttl);a.className='no-underline';a.addEventListener('click',function(ev){if(ev&&(ev.ctrlKey||ev.metaKey||ev.shiftKey||ev.altKey||(ev.button!=null&&ev.button!==0)))return;if(ev){ev.preventDefault();ev.stopPropagation();}if(typeof window._hbmCompareNavigateBack==='function'){window._hbmCompareNavigateBack();return;}window.location.href=pUrl;});ic.className='fa-regular fa-arrow-left text-2xl';a.appendChild(ic);w.appendChild(a);if(tEl&&tEl.parentElement===bar)bar.insertBefore(w,tEl.nextSibling);else{var fIc=bar.querySelector('a[href*=\"/installedapp/status/\"], #divExpandAppUI, a[href*=\"/logs\"]'),rW=fIc?(fIc.parentElement===bar?fIc:fIc.parentElement):bar.firstChild;bar.insertBefore(w,rW);}}}}catch(eB){}"
    String scriptBlockHtml = jsUrl
        ? """<script>(function(){var b=${bootJson},fn='${mountFn}',u='${jsUrl}';${hostBackBootJs}if(typeof window[fn]==='function'){window[fn](b);return;}var s=document.createElement('script');s.src=u;s.async=false;s.onload=function(){if(typeof window[fn]==='function')window[fn](b);};document.head.appendChild(s);})();</script>"""
        : """<script>(function(){var b=${bootJson};${hostBackBootJs}${getComparePageBundleJs()}\nwindow['${mountFn}'](b);})();</script>"""

    String modeActionBtn = isStandaloneFullscreen
        ? """<a id="cmpExitFullscreenBtn" href="${subPageHref}" class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button app-button-link flex-shrink-0" title="Return to Hubitat UI2 sub-page view" aria-label="Exit Fullscreen" data-pc-name="button" data-pc-section="root"><span class="p-button-icon fa-regular fa-compress" data-pc-section="icon"></span><span class="p-button-label" data-pc-section="label">&nbsp;</span></a>"""
        : """<button type="button" id="cmpOpenFullscreenBtn" class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button flex-shrink-0" title="Toggle Fullscreen (Esc to exit)" aria-label="Toggle Fullscreen" data-pc-name="button" data-pc-section="root"><span id="cmpFullscreenBtnIcon" class="p-button-icon fa-regular fa-expand" data-pc-section="icon"></span><span class="p-button-label" data-pc-section="label">&nbsp;</span></button>"""

    String headStyles = isStandaloneFullscreen ? "" : renderParentPageHeadStyles()

    return stripLibraryMarkers("""
${headStyles}
<div id="hbmCompareRoot" class="reliability-center w-full${isStandaloneFullscreen ? ' hbm-is-fullscreen' : ''}">
  <div class="rc-hub-topbar flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
    <div id="compareInlineLeftBar" class="hbm-cmp-fs-titlebar">
      <button type="button" id="compareBackBtn" class="rc-blue-back-btn flex-shrink-0" title="Back to Hub Battery Monitor (Esc)" aria-label="Back to Hub Battery Monitor">
        <i class="fa-regular fa-arrow-left text-2xl"></i>
      </button>
      <span class="text-xl font-bold text-900">Battery History Comparison</span>
    </div>
    <div class="rc-hub-topbar-actions flex flex-wrap align-items-center gap-2 ml-auto">
      ${modeActionBtn}
      <span class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button flex-shrink-0 rc-help-trigger rc-topbar-help-trigger" tabindex="0" aria-label="Comparison Guide" data-pc-name="button" data-pc-section="root">
        <span class="p-button-icon fa-regular fa-circle-question" data-pc-section="icon"></span>
        <span class="p-button-label" data-pc-section="label">&nbsp;</span>
        <span class="rc-help-popup rc-topbar-help-popup surface-card border-1 surface-border border-round-lg p-3">
          <span class="block font-semibold text-base text-900 mb-2">Battery Comparison Guide</span>
          <span class="block text-sm text-600 line-height-3 mb-2">Overlay and compare battery discharge curves across any combination of devices, rooms, and device types.</span>
          <ol class="mt-2 pt-2 pl-4 mb-0 text-sm text-900 line-height-3 border-top-1 surface-border">
            <li class="mb-1"><strong>Toggle Devices On &amp; Off:</strong> Flip any row&rsquo;s <strong>Compare</strong> toggle switch (or click a device name) in the table below to add or remove that device from the chart immediately.</li>
            <li class="mb-1"><strong>Master Toggle &amp; Low &amp; Critical:</strong> Use the master toggle switch in the <strong>Compare</strong> column header to enable or disable all currently visible devices at once, or click <strong>Low &amp; Critical</strong> next to <strong>Reset</strong> to focus on batteries needing replacement.</li>
            <li class="mb-1"><strong>Sort &amp; Filter Any Column:</strong> Filter by <strong>Status</strong> or <code>%</code> range, <strong>Trend</strong> drain state, <strong>Device</strong> search/driver, <strong>Type</strong>, <strong>Room</strong>, or <strong>Last Activity</strong>, and click any column title to sort.</li>
            <li><strong>Fullscreen &amp; Embed URLs:</strong> Click <strong>Fullscreen</strong> in the top bar for an expanded full-viewport chart, or expand <strong>Fullscreen and SVG Image URLs</strong> right below the chart.</li>
          </ol>
        </span>
      </span>
    </div>
  </div>

  <section id="compareGraphCard" class="p-card p-component border-1 surface-border border-round-lg shadow-none mb-3" data-pc-name="card" data-pc-section="root">
    <div class="rc-accordion-body" style="padding-top:1.25rem;">
      <div class="hbm-graph-toolbar">
        <div id="hbmCompareRangeWrap" class="hbm-graph-range-wrap"></div>
        <div id="hbmCompareLatestTrend" class="hbm-graph-trend-wrap"></div>
      </div>

      <div id="hbmCompareStage" class="hbm-cmp-chart-stage">
        <canvas id="hbmCompareCanvas"></canvas>
        <div id="hbmCompareFallbackBox" style="display:none;width:100%;height:100%;"></div>
      </div>

      <details id="cmpUrlsAccordion" class="hbm-modal-urls-acc">
        <summary>
          <span>Fullscreen and SVG Image URLs</span>
          <span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span>
        </summary>
        <div class="hbm-modal-urls-body">
          <div class="flex flex-column gap-1">
            <label for="cmpSvgParamUrl" class="font-bold pl-2 flex align-items-center text-sm">
              <span>SVG URL (Parameterized)</span>
              <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question"></i><span class="rc-help-popup">Standalone vector SVG URL with selected devices, time range, curve style, threshold guides, and theme embedded directly in the query string.</span></span>
            </label>
            <div class="flex align-items-center gap-2 w-full">
              <input type="text" id="cmpSvgParamUrl" class="p-inputtext p-component w-full border-round-3xl flex-1" data-pc-name="inputtext" data-pc-section="root" readonly>
              <button type="button" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0 hbm-copy-url-btn" data-copy-target="cmpSvgParamUrl"><span class="p-button-icon p-button-icon-left fa-regular fa-copy"></span><span class="p-button-label">Copy</span></button>
            </div>
          </div>
          <div class="flex flex-column gap-1">
            <label for="cmpFsParamUrl" class="font-bold pl-2 flex align-items-center text-sm">
              <span>Fullscreen URL (Parameterized)</span>
              <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question"></i><span class="rc-help-popup">Interactive Chart.js fullscreen chart URL with selected devices, time range, curve style, threshold guides, and theme embedded directly in the query string.</span></span>
            </label>
            <div class="flex align-items-center gap-2 w-full">
              <input type="text" id="cmpFsParamUrl" class="p-inputtext p-component w-full border-round-3xl flex-1" data-pc-name="inputtext" data-pc-section="root" readonly>
              <button type="button" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0 hbm-copy-url-btn" data-copy-target="cmpFsParamUrl"><span class="p-button-icon p-button-icon-left fa-regular fa-copy"></span><span class="p-button-label">Copy</span></button>
            </div>
          </div>
        </div>
      </details>
    </div>
  </section>

  <section id="compareDevicesCard" class="p-card p-component border-1 surface-border border-round-lg shadow-none mb-3" data-pc-name="card" data-pc-section="root">
    <div class="hbm-static-card-header">
      <div class="hubitat-summary-left flex align-items-center">
        <span>Devices</span>
        <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question text-base"></i><span class="rc-help-popup">Toggle switches control which devices are plotted on the comparison graph above. Filter any column to narrow down candidates, flip the master toggle in the <strong>Compare</strong> column header to enable or disable all visible devices at once, or click <strong>Reset</strong> to clear all filters and re-select all devices.</span></span>
      </div>
      <div class="hubitat-summary-right">
        <button type="button" id="cmpSelectLowCritBtn" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn white-space-nowrap" title="Toggle ON only Low and Critical battery devices">
          <span class="p-button-icon p-button-icon-left fa-regular fa-battery-quarter"></span><span class="p-button-label">Low &amp; Critical</span>
        </button>
        <button type="button" id="cmpResetFiltersBtn" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn white-space-nowrap" title="Clear all filters, select all devices, and update graph">
          <span class="p-button-icon p-button-icon-left fa-regular fa-filter-slash"></span><span class="p-button-label">Reset</span>
        </button>
      </div>
    </div>

    <div class="rc-accordion-body">
      <div class="hbm-table-scroll p-datatable p-component p-datatable-sm p-datatable-hoverable-rows border-1 surface-border border-round-lg">
        <table id="compareTable" class="hbm-table p-datatable-table">
          <thead id="compareThead" class="p-datatable-thead"></thead>
          <tbody id="compareTbody" class="p-datatable-tbody"></tbody>
        </table>
      </div>
      <div class="flex flex-wrap align-items-center justify-content-between gap-2 px-1 text-sm text-600">
        <span id="cmpShowingCountTxt">Loading battery devices...</span>
        <span id="cmpInlineSaveStatusTxt"></span>
      </div>
    </div>
  </section>
</div>
${scriptBlockHtml}
""")
}

Map comparePage(Map params = null) {
    debugLog("comparePage loaded.")
    ensureAccessToken()
    ensureInitialInstallDefaults()
    ensureStaticPrewarmScheduled(1)
    Map snap = evaluateAllMonitoredDevices()

    dynamicPage(name: "comparePage", title: "", install: false, uninstall: false) {
        section {
            href name: "backToMainFromCompare",
                 title: "Back to Hub Battery Monitor",
                 page: "mainPage",
                 description: ""
            paragraph buildComparePageBodyHtml(snap, false)
        }
    }
}

def handleRenderStandaloneCompare() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) {
        warnLog("Rejected unauthorized request to /compare")
        return render(status: 401, contentType: "text/html; charset=utf-8", data: "<h3>401 Unauthorized &mdash; Invalid or missing OAuth access_token.</h3>")
    }
    ensureInitialInstallDefaults()
    ensureStaticPrewarmScheduled(1)
    Map snap = evaluateAllMonitoredDevices()
    String cssUrl = getStaticAssetApiUrl("parent_css")
    String cssLinkOrInline = cssUrl
        ? """<style class="rc-critical-style">${getCriticalAntiFoucCss()}</style><link rel="stylesheet" href="${cssUrl}">"""
        : """<style class="rc-theme-style">${getSharedCssBlock()}</style>"""
    String bodyHtml = buildComparePageBodyHtml(snap, true)

    String html = stripLibraryMarkers("""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="referrer" content="same-origin">
<title>Battery History Comparison &mdash; Hub Battery Monitor</title>
<link id="hbmStandaloneThemeCss" rel="stylesheet" href="/ui2/themes/mdc-light-indigo/theme.css">
<link rel="stylesheet" href="/ui2/css/vue-hub2.min.css">
<link rel="stylesheet" href="/ui2/css/primevue.min.css">
<link rel="stylesheet" href="/ui2/css/primeflex.min.css">
<link rel="stylesheet" href="/ui2/css/fontawesome.min.css">
<link rel="stylesheet" href="/ui2/css/fontawesome-regular.min.css">
<link rel="preconnect" href="https://cdn.jsdelivr.net" crossorigin>
<link rel="preload" href="https://cdn.jsdelivr.net/npm/chart.js@4.4.3/dist/chart.umd.min.js" as="script" integrity="sha384-JUh163oCRItcbPme8pYnROHQMC6fNKTBWtRG3I3I0erJkzNgL7uxKlNwcrcFKeqF" crossorigin="anonymous">
<script>(function(){try{var d=false,ls=window.localStorage;if(ls){for(var i=0;i<ls.length;i++){var k=ls.key(i)||"",v=String(ls.getItem(k)||"").toLowerCase();if((k.toLowerCase().indexOf("theme")>=0||k.toLowerCase().indexOf("dark")>=0)&&(v==="dark"||v==="true"||v.indexOf("mdc-dark")>=0)){d=true;break;}}}if(d){document.documentElement.setAttribute("data-theme","dark");var tl=document.getElementById("hbmStandaloneThemeCss");if(tl)tl.href="/ui2/themes/mdc-dark-indigo/theme.css";}}catch(e){}})();</script>
${cssLinkOrInline}
<style>html{font-size:14px;}body{margin:0;padding:0;background:var(--surface-ground,var(--bg-primary));color:var(--text-primary);font-family:var(--font-family,Roboto,Helvetica,Arial,sans-serif);}</style>
</head>
<body>
<div class="hbm-cmp-page-shell hbm-is-fullscreen">
${bodyHtml}
</div>
</body>
</html>""")
    return render(status: 200, contentType: "text/html; charset=utf-8", data: html)
}

// ============================================================================
// PARAMETERIZED /fullscreen AND /svg ENDPOINTS (MATCHING GRAPHING APPS)
// ============================================================================

Map parseBatteryGraphQuerySpec(Map snap) {
    String rawDevs = (params?.devices ?: params?.ids ?: params?.deviceId ?: "").toString().trim()
    List<String> reqIds = []
    if (rawDevs) {
        rawDevs.split(",").each { String part ->
            String clean = part.trim()
            if (clean && SAFE_ID_TOKEN_PATTERN.matcher(clean).matches() && !reqIds.contains(clean)) {
                reqIds.add(clean)
            }
        }
    }
    String rangeReq = (params?.range ?: "1y").toString().trim().toLowerCase()
    if (rangeReq in ["year", "1yr"]) rangeReq = "1y"
    else if (rangeReq in ["1m", "month"]) rangeReq = "30d"
    else if (rangeReq in ["1w", "week"]) rangeReq = "7d"
    if (!(rangeReq in ["all", "1y", "90d", "30d", "7d"])) rangeReq = "1y"

    String defaultCurve = normalizeGraphSmoothingMode(snap?.graphSmoothing ?: getGraphSmoothingSetting(), "smooth")
    String curveReq = normalizeGraphSmoothingMode(params?.curve ?: params?.smoothing ?: defaultCurve, defaultCurve)
    if (params?.stepped?.toString() in ["1", "true"]) curveReq = "stepped"
    boolean isStepped = (curveReq == "stepped")

    String defaultYScale = normalizeGraphYScaleMode(snap?.graphYScale ?: getGraphYScaleSetting(), "adjusted")
    String yScaleReq = normalizeGraphYScaleMode(params?.yScale ?: params?.yscale ?: defaultYScale, defaultYScale)

    boolean showThresholds = (params?.thresholds == null) || !(params.thresholds.toString().trim().toLowerCase() in ["false", "0", "no"])
    boolean showTitle = (params?.title == null) || !(params.title.toString().trim().toLowerCase() in ["false", "0", "no"])

    String themeReq = (params?.theme ?: "auto").toString().trim().toLowerCase()
    if (!(themeReq in ["auto", "light", "dark"])) themeReq = "auto"

    return [
        deviceIds     : reqIds,
        rangeKey      : rangeReq,
        curve         : curveReq,
        yScale        : yScaleReq,
        stepped       : isStepped,
        showThresholds: showThresholds,
        showTitle     : showTitle,
        theme         : themeReq
    ]
}

def handleRenderParameterizedFullscreen() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) {
        warnLog("Rejected unauthorized request to /fullscreen")
        return render(status: 401, contentType: "text/html; charset=utf-8", data: "<h3>401 Unauthorized &mdash; Invalid or missing OAuth access_token.</h3>")
    }
    ensureInitialInstallDefaults()
    ensureStaticPrewarmScheduled(1)
    Map snap = evaluateAllMonitoredDevices()
    Map spec = parseBatteryGraphQuerySpec(snap)

    String rawTok = (state.accessToken ?: "").toString()
    Map bootMap = [
        appId      : (app.id ?: "").toString(),
        appLabel   : app.getLabel() ?: "Hub Battery Monitor",
        apiBase    : "/apps/api/${app.id}",
        accessToken: rawTok,
        spec       : spec,
        initialData: snap
    ]
    String bootJson = safeInlineJson(bootMap)
    String mountFn = "_rcMountBatteryEmbed_${STATIC_BUNDLE_VERSION}"
    String cssUrl = getStaticAssetApiUrl("parent_css")
    String jsUrl = getStaticAssetApiUrl("embed_js")
    String themeHref = (spec.theme == "dark") ? "/ui2/themes/mdc-dark-indigo/theme.css" : "/ui2/themes/mdc-light-indigo/theme.css"
    String htmlThemeAttr = (spec.theme == "dark") ? ' data-theme="dark"' : ((spec.theme == "light") ? ' data-theme="light"' : "")
    String cssLinkOrInline = cssUrl
        ? """<style class="rc-critical-style">${getCriticalAntiFoucCss()}</style><link rel="stylesheet" href="${cssUrl}">"""
        : """<style class="rc-theme-style">${getSharedCssBlock()}</style>"""
    String scriptHtml = jsUrl
        ? """<script>(function(){var b=${bootJson},fn='${mountFn}',u='${jsUrl}';if(typeof window[fn]==='function'){window[fn](b);return;}var s=document.createElement('script');s.src=u;s.async=false;s.onload=function(){if(typeof window[fn]==='function')window[fn](b);};document.head.appendChild(s);})();</script>"""
        : """<script>(function(){${getFullscreenEmbedBundleJs()}\nwindow['${mountFn}'](${bootJson});})();</script>"""

    String html = stripLibraryMarkers("""<!DOCTYPE html>
<html lang="en"${htmlThemeAttr}>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="referrer" content="same-origin">
<title>Battery History &mdash; Hub Battery Monitor</title>
<link id="hbmEmbedThemeCss" rel="stylesheet" href="${themeHref}">
<link rel="stylesheet" href="/ui2/css/vue-hub2.min.css">
<link rel="stylesheet" href="/ui2/css/primevue.min.css">
<link rel="stylesheet" href="/ui2/css/primeflex.min.css">
<link rel="stylesheet" href="/ui2/css/fontawesome.min.css">
<link rel="stylesheet" href="/ui2/css/fontawesome-regular.min.css">
<link rel="preconnect" href="https://cdn.jsdelivr.net" crossorigin>
<link rel="preload" href="https://cdn.jsdelivr.net/npm/chart.js@4.4.3/dist/chart.umd.min.js" as="script" integrity="sha384-JUh163oCRItcbPme8pYnROHQMC6fNKTBWtRG3I3I0erJkzNgL7uxKlNwcrcFKeqF" crossorigin="anonymous">
<script>(function(){try{var req='${spec.theme}';if(req==='auto'){var d=false,ls=window.localStorage;if(ls){for(var i=0;i<ls.length;i++){var k=ls.key(i)||"",v=String(ls.getItem(k)||"").toLowerCase();if((k.toLowerCase().indexOf("theme")>=0||k.toLowerCase().indexOf("dark")>=0)&&(v==="dark"||v==="true"||v.indexOf("mdc-dark")>=0)){d=true;break;}}}if(!d&&window.matchMedia&&window.matchMedia('(prefers-color-scheme: dark)').matches)d=true;if(d){document.documentElement.setAttribute("data-theme","dark");var tl=document.getElementById("hbmEmbedThemeCss");if(tl)tl.href="/ui2/themes/mdc-dark-indigo/theme.css";}}}catch(e){}})();</script>
${cssLinkOrInline}
<style>
html{font-size:14px;}
html,body{margin:0;padding:0;height:100%;background:var(--surface-ground,var(--bg-primary));color:var(--text-primary);font-family:var(--font-family,Roboto,Helvetica,Arial,sans-serif);}
#chartsContainer{box-sizing:border-box;width:100%;height:100vh;padding:12px 14px;display:flex;flex-direction:column;}
.hbm-embed-card{flex:1 1 auto;min-height:0;background:var(--bg-primary);border:1px solid var(--surface-border,var(--border-color));border-radius:var(--border-radius,0.6rem);padding:0.85rem 1rem;display:flex;flex-direction:column;gap:0.65rem;box-sizing:border-box;}
.hbm-embed-stage{flex:1 1 auto;min-height:180px;position:relative;width:100%;}
</style>
</head>
<body>
<div id="chartsContainer">
  <div class="hbm-embed-card">
    <div id="hbmEmbedHeader" class="flex flex-wrap align-items-center justify-content-between gap-2">
      <div id="hbmEmbedTitle" class="flex flex-wrap align-items-center gap-2 min-w-0"></div>
    </div>
    <div class="hbm-graph-toolbar">
      <div id="hbmEmbedRangeWrap" class="hbm-graph-range-wrap"></div>
      <div id="hbmEmbedLatestTrend" class="hbm-graph-trend-wrap"></div>
    </div>
    <div class="hbm-embed-stage">
      <canvas id="hbmEmbedCanvas"></canvas>
      <div id="hbmEmbedFallback" style="display:none;width:100%;height:100%;"></div>
    </div>
    <div id="hbmEmbedLegend" class="hbm-legend-wrap" style="display:none;"></div>
  </div>
</div>
${scriptHtml}
</body>
</html>""")
    return render(status: 200, contentType: "text/html; charset=utf-8", data: html)
}

List<List<Double>> smoothBatterySvgWindowPoints(List<List<Long>> winPts, String curveMode) {
    int n = (winPts != null) ? winPts.size() : 0
    if (n == 0) return []
    List<Double> ys = winPts.collect { List<Long> pt -> (double) pt[1] }
    if (n >= 3 && curveMode == "filtered") {
        int medR = 2
        int avgR = 2
        List<Double> despiked = new ArrayList<Double>(n)
        for (int i = 0; i < n; i++) {
            int lo = Math.max(0, i - medR)
            int hi = Math.min(n - 1, i + medR)
            List<Double> w = new ArrayList<Double>(hi - lo + 1)
            for (int j = lo; j <= hi; j++) w.add(ys[j])
            w.sort()
            int m = w.size()
            despiked.add((m % 2 == 1) ? w[(int) ((m - 1) / 2)] : ((w[(int) (m / 2) - 1] + w[(int) (m / 2)]) * 0.5d))
        }
        Closure<List<Double>> boxcar = { List<Double> src, int r ->
            List<Double> out = new ArrayList<Double>(n)
            for (int i = 0; i < n; i++) {
                int lo = Math.max(0, i - r)
                int hi = Math.min(n - 1, i + r)
                double sum = 0.0d
                for (int j = lo; j <= hi; j++) sum += src[j]
                out.add(Math.max(0.0d, Math.min(100.0d, sum / (double) (hi - lo + 1))))
            }
            return out
        }
        List<Double> p1 = boxcar(despiked, avgR)
        List<Double> p2 = boxcar(p1, avgR)
        p2[n - 1] = ys[n - 1]
        ys = p2
    }
    List<List<Double>> outPts = new ArrayList<List<Double>>(n)
    for (int i = 0; i < n; i++) {
        outPts.add([(double) winPts[i][0], ys[i]])
    }
    return outPts
}

String buildSmoothOrSteppedSvgPath(List<List<Double>> coords, String curveMode) {
    int n = coords != null ? coords.size() : 0
    if (n == 0) return ""
    boolean isStepped = (curveMode == "stepped")
    String fmt0x = String.format(Locale.US, "%.1f", coords[0][0])
    String fmt0y = String.format(Locale.US, "%.1f", coords[0][1])
    if (n == 1) return "M ${fmt0x},${fmt0y}"
    StringBuilder sb = new StringBuilder(n * 28)
    sb.append("M ").append(fmt0x).append(",").append(fmt0y)

    if (isStepped || n == 2) {
        for (int i = 1; i < n; i++) {
            String xi = String.format(Locale.US, "%.1f", coords[i][0])
            String yi = String.format(Locale.US, "%.1f", coords[i][1])
            if (isStepped) {
                String prevY = String.format(Locale.US, "%.1f", coords[i - 1][1])
                sb.append(" L ").append(xi).append(",").append(prevY)
            }
            sb.append(" L ").append(xi).append(",").append(yi)
        }
        return sb.toString()
    }

    double[] dx = new double[n - 1]
    double[] dy = new double[n - 1]
    double[] slopes = new double[n - 1]
    for (int i = 0; i < n - 1; i++) {
        dx[i] = Math.max(0.001d, coords[i + 1][0] - coords[i][0])
        dy[i] = coords[i + 1][1] - coords[i][1]
        slopes[i] = dy[i] / dx[i]
    }
    double[] tangents = new double[n]
    tangents[0] = slopes[0]
    tangents[n - 1] = slopes[n - 2]
    for (int i = 1; i < n - 1; i++) {
        if (slopes[i - 1] * slopes[i] <= 0.0d) {
            tangents[i] = 0.0d
        } else {
            double avg = (slopes[i - 1] + slopes[i]) * 0.5d
            double maxMag = 3.0d * Math.min(Math.abs(slopes[i - 1]), Math.abs(slopes[i]))
            tangents[i] = Math.max(-maxMag, Math.min(maxMag, avg))
        }
    }
    for (int i = 0; i < n - 1; i++) {
        double seg = dx[i] / 3.0d
        double c1x = coords[i][0] + seg
        double c1y = coords[i][1] + (tangents[i] * seg)
        double c2x = coords[i + 1][0] - seg
        double c2y = coords[i + 1][1] - (tangents[i + 1] * seg)
        sb.append(String.format(Locale.US, " C %.1f,%.1f %.1f,%.1f %.1f,%.1f", c1x, c1y, c2x, c2y, coords[i + 1][0], coords[i + 1][1]))
    }
    return sb.toString()
}

Map computeBatterySvgYAxisBounds(double dataMin, double dataMax, boolean hasData, String yScaleMode) {
    if (!hasData || dataMin > dataMax || yScaleMode != "adjusted") {
        return [min: 0, max: 100, stepSize: 20]
    }
    double padMin = Math.max(0.0d, dataMin - 10.0d)
    double padMax = Math.min(100.0d, dataMax + 10.0d)
    if ((padMax - padMin) < 20.0d) {
        if (padMax >= 100.0d) padMin = 80.0d
        else if (padMin <= 0.0d) padMax = 20.0d
        else {
            double mid = (padMin + padMax) * 0.5d
            padMin = Math.max(0.0d, mid - 10.0d)
            padMax = Math.min(100.0d, padMin + 20.0d)
        }
    }
    double rawSpan = padMax - padMin
    int step = (rawSpan <= 35.0d) ? 5 : ((rawSpan <= 70.0d) ? 10 : 20)
    int yMin = Math.max(0, (int) (Math.floor(padMin / (double) step) * step))
    int yMax = Math.min(100, (int) (Math.ceil(padMax / (double) step) * step))
    int snapSpan = yMax - yMin
    if (step == 5 && snapSpan > 40) {
        step = 10
        yMin = Math.max(0, (int) (Math.floor(padMin / (double) step) * step))
        yMax = Math.min(100, (int) (Math.ceil(padMax / (double) step) * step))
        snapSpan = yMax - yMin
    }
    if (step == 10 && snapSpan > 80) {
        step = 20
        yMin = 0
        yMax = 100
    }
    if (yMax <= yMin) {
        yMin = 0
        yMax = 100
        step = 20
    }
    return [min: yMin, max: yMax, stepSize: step]
}

def handleRenderParameterizedSvg() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) {
        warnLog("Rejected unauthorized request to /svg")
        return render(status: 401, contentType: "text/html; charset=utf-8", data: "<h3>401 Unauthorized &mdash; Invalid or missing OAuth access_token.</h3>")
    }
    ensureInitialInstallDefaults()
    Map snap = evaluateAllMonitoredDevices()
    Map histStore = getOrLoadHistoryCacheMap()
    Map spec = parseBatteryGraphQuerySpec(snap)

    List<Map> allRows = (List<Map>) (snap.devices ?: [])
    List<String> reqIds = (List<String>) spec.deviceIds
    List<Map> targetRows = reqIds.isEmpty()
        ? allRows
        : allRows.findAll { Map r -> reqIds.contains(r.id?.toString()) }
    if (targetRows.isEmpty() && !allRows.isEmpty()) targetRows = allRows

    int retDays = getHistoryRetentionDays()
    int lowThr = (snap.lowThresholdPct instanceof Number) ? ((Number) snap.lowThresholdPct).intValue() : 25
    int critThr = (snap.criticalThresholdPct instanceof Number) ? ((Number) snap.criticalThresholdPct).intValue() : 10
    long nowSec = (long) (now() / 1000L)

    int reqDays = retDays
    if (spec.rangeKey == "7d") reqDays = 7
    else if (spec.rangeKey == "30d") reqDays = 30
    else if (spec.rangeKey == "90d") reqDays = 90
    else if (spec.rangeKey == "1y") reqDays = 365
    reqDays = Math.min(Math.max(1, retDays), reqDays)
    long windowSec = (long) reqDays * 86400L

    Map seriesMap = (histStore?.series instanceof Map) ? (Map) histStore.series : [:]
    long minDataSec = nowSec
    for (Map r : targetRows) {
        def pts = seriesMap.get(r.id?.toString())
        if (pts instanceof List && !((List) pts).isEmpty()) {
            def firstPt = ((List) pts)[0]
            if (firstPt instanceof List && ((List) firstPt).size() >= 2) {
                long ep = (((List) firstPt)[0] as Number).longValue()
                if (ep < minDataSec) minDataSec = ep
            }
        }
    }
    long effectiveMinSec = Math.max(nowSec - windowSec, Math.min(minDataSec, nowSec - 86400L))
    long histSpanSec = Math.max(86400L, nowSec - effectiveMinSec)
    long maxFwdCapSec = Math.max(3L * 86400L, (long) Math.round((double) histSpanSec * 0.75d))
    long bestFwdSec = 0L
    if (targetRows.size() == 1) {
        Map rOnly = targetRows[0]
        double dpd = (rOnly.drainPerDay instanceof Number) ? ((Number) rOnly.drainPerDay).doubleValue() : 0.0d
        Integer cPct = (rOnly.batteryPct instanceof Number) ? ((Number) rOnly.batteryPct).intValue() : null
        boolean isDrainingRow = (rOnly.trendState in ["fast", "draining"]) && dpd > 0.0001d
        if (isDrainingRow && cPct != null && cPct > critThr) {
            long secToCrit = (long) Math.round((((double) (cPct - critThr)) / dpd) * 86400.0d)
            if (secToCrit > 1800L) {
                bestFwdSec = Math.min(secToCrit, maxFwdCapSec)
            }
        }
    }
    long maxAxisSec = (bestFwdSec > 0L) ? (nowSec + Math.min(maxFwdCapSec, (long) Math.round((double) bestFwdSec * 1.04d))) : nowSec
    long spanSec = Math.max(3600L, maxAxisSec - effectiveMinSec)

    boolean isDark = (spec.theme == "dark")
    String bgCol = isDark ? "#1e1e24" : "#ffffff"
    String textCol = isDark ? "#dedede" : "#212529"
    String subCol = isDark ? "#9ca3af" : "#6c757d"
    String gridCol = isDark ? "rgba(255,255,255,0.09)" : "rgba(0,0,0,0.08)"
    String borderCol = isDark ? "#383842" : "#dee2e6"
    List<String> palette = ["#007bff", "#e83e8c", "#20c997", "#fd7e14", "#6f42c1", "#17a2b8", "#28a745", "#dc3545", "#6610f2", "#0dcaf0", "#d97706", "#198754"]

    int w = 980
    int baseH = 420
    int padL = 48
    int padR = 20
    int padT = (spec.showTitle == true) ? 52 : 22
    int basePadB = (targetRows.size() > 1) ? 56 : 36
    double plotW = (double) (w - padL - padR)
    double plotH = (double) (baseH - padT - basePadB)

    List<Map> svgLegendItems = []
    int svgLegendRows = 0
    if (targetRows.size() > 1) {
        double lxCur = (double) padL
        int legRowIdx = 0
        for (int i = 0; i < targetRows.size(); i++) {
            String col = palette[i % palette.size()]
            String nm = (targetRows[i].name ?: "Device").toString()
            int cpLen = nm.codePointCount(0, nm.length())
            double itemW = (cpLen * 6.5d) + 26.0d
            if (lxCur > (double) padL && (lxCur + itemW) > (double) (w - padR)) {
                legRowIdx++
                lxCur = (double) padL
            }
            svgLegendItems.add([col: col, nm: nm, lx: lxCur, row: legRowIdx])
            lxCur += itemW
        }
        svgLegendRows = legRowIdx + 1
    }
    int extraLegH = (svgLegendRows > 1) ? ((svgLegendRows - 1) * 18) : 0
    int padB = basePadB + extraLegH
    int h = baseH + extraLegH

    StringBuilder svg = new StringBuilder(16384)
    svg.append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${w} ${h}" width="100%" height="100%" style="display:block;max-height:100vh;font-family:Roboto,Helvetica,Arial,sans-serif;">""")
    svg.append("""<rect x="0.5" y="0.5" width="${w - 1}" height="${h - 1}" rx="10" fill="${bgCol}" stroke="${borderCol}"/>""")

    if (spec.showTitle == true) {
        String titleTxt = (targetRows.size() == 1)
            ? "${targetRows[0].name}"
            : "Battery History Comparison"
        svg.append("""<text x="${padL}" y="30" font-size="15" font-weight="700" fill="${textCol}">${escapeHtml(titleTxt)}</text>""")

        String svgTrendTxt = ""
        String svgTrendCol = subCol
        if (targetRows.size() == 1) {
            Map r0 = targetRows[0]
            String st0 = (r0.trendState ?: "collecting").toString()
            double dpd0 = (r0.drainPerDay instanceof Number) ? ((Number) r0.drainPerDay).doubleValue() : 0.0d
            double wk0 = dpd0 * 7.0d
            String wkFmt0 = (wk0 <= 0.005d) ? "0.0% / week" : ("-" + ((wk0 >= 10.0d) ? String.valueOf(Math.round(wk0)) : String.format(Locale.US, (wk0 >= 0.1d ? "%.1f" : "%.2f"), wk0)) + "% / week")
            if (st0 == "collecting") {
                svgTrendTxt = "Latest trend: Collecting"
                svgTrendCol = subCol
            } else if (st0 == "fast") {
                svgTrendTxt = "Latest trend: ${wkFmt0}"
                svgTrendCol = isDark ? "#f87171" : "#b91c1c"
            } else if (st0 == "draining" && dpd0 > 0.0d) {
                svgTrendTxt = "Latest trend: ${wkFmt0}"
                svgTrendCol = isDark ? "#fde047" : "#92400e"
            } else {
                svgTrendTxt = "Latest trend: ${wkFmt0} (Stable)"
                svgTrendCol = isDark ? "#4ade80" : "#15803d"
            }
        } else if (targetRows.size() > 1) {
            List<Map> evalList = targetRows.findAll { Map rx -> (rx.trendState ?: "collecting").toString() != "collecting" }
            if (evalList.isEmpty()) {
                svgTrendTxt = "Latest trend: Collecting"
            } else {
                double avgDpd = (evalList.collect { Map rx -> (rx.drainPerDay instanceof Number) ? Math.max(0.0d, ((Number) rx.drainPerDay).doubleValue()) : 0.0d }.sum() as double) / (double) evalList.size()
                double avgWk = avgDpd * 7.0d
                String avgFmt = (avgWk <= 0.005d) ? "0.0% / week" : ("-" + ((avgWk >= 10.0d) ? String.valueOf(Math.round(avgWk)) : String.format(Locale.US, (avgWk >= 0.1d ? "%.1f" : "%.2f"), avgWk)) + "% / week")
                svgTrendTxt = "Latest trend: Avg ${avgFmt}"
                double fastW = (snap.fastDrainRatePerWeek instanceof Number) ? ((Number) snap.fastDrainRatePerWeek).doubleValue() : 2.0d
                double drainW = (snap.drainingRatePerWeek instanceof Number) ? ((Number) snap.drainingRatePerWeek).doubleValue() : 0.25d
                svgTrendCol = (avgWk >= fastW) ? (isDark ? "#f87171" : "#b91c1c") : ((avgWk >= drainW) ? (isDark ? "#fde047" : "#92400e") : (isDark ? "#4ade80" : "#15803d"))
            }
        }
        if (svgTrendTxt) {
            svg.append("""<text x="${w - padR}" y="30" text-anchor="end" font-size="12.25" font-weight="600" fill="${svgTrendCol}">${escapeHtml(svgTrendTxt)}</text>""")
        }
    }

    String cMode = (spec.curve ?: "smooth").toString()
    List<Map> preparedSeries = []
    double svgDataMin = 101.0d
    double svgDataMax = -1.0d
    boolean svgHasData = false
    targetRows.eachWithIndex { Map r, int idx ->
        String col = (targetRows.size() == 1)
            ? (r.isCritical ? "#dc2626" : (r.isLow ? "#d97706" : "#007bff"))
            : palette[idx % palette.size()]
        List rawPts = (seriesMap.get(r.id?.toString()) instanceof List) ? (List) seriesMap.get(r.id.toString()) : []
        List<List<Long>> winPts = []
        List<Long> carry = null
        for (def pObj : rawPts) {
            if (!(pObj instanceof List) || ((List) pObj).size() < 2) continue
            long ep = (((List) pObj)[0] as Number).longValue()
            long val = Math.max(0L, Math.min(100L, (((List) pObj)[1] as Number).longValue()))
            if (ep < effectiveMinSec) carry = [ep, val]
            else if (ep <= nowSec + 60L) winPts.add([ep, val])
        }
        if (carry != null && (winPts.isEmpty() || winPts[0][0] > effectiveMinSec + 60L)) {
            winPts.add(0, [effectiveMinSec, carry[1]])
        }
        if (r.batteryPct instanceof Number) {
            long curClamped = Math.max(0L, Math.min(100L, ((Number) r.batteryPct).longValue()))
            if (winPts.isEmpty()) {
                winPts.add([effectiveMinSec, curClamped])
                winPts.add([nowSec, curClamped])
            } else if (nowSec - winPts[winPts.size() - 1][0] > 30L || winPts[winPts.size() - 1][1] != curClamped) {
                winPts.add([nowSec, curClamped])
            }
        }
        if (!winPts.isEmpty()) {
            List<List<Double>> smoothedPts = smoothBatterySvgWindowPoints(winPts, cMode)
            for (List<Double> pt : smoothedPts) {
                double pv = Math.max(0.0d, Math.min(100.0d, pt[1]))
                if (pv < svgDataMin) svgDataMin = pv
                if (pv > svgDataMax) svgDataMax = pv
                svgHasData = true
            }
            double dpd = (r.drainPerDay instanceof Number) ? ((Number) r.drainPerDay).doubleValue() : 0.0d
            Double endFPctObj = null
            Long endFSecObj = null
            if (maxAxisSec > nowSec && dpd >= 0.035d && r.batteryPct instanceof Number && ((Number) r.batteryPct).intValue() > critThr) {
                double curP = ((Number) r.batteryPct).doubleValue()
                long secToCrit = (long) Math.round(((curP - (double) critThr) / dpd) * 86400.0d)
                long endFSec = Math.min(nowSec + secToCrit, maxAxisSec)
                double endFPct = Math.max((double) critThr, curP - (dpd * ((double) (endFSec - nowSec) / 86400.0d)))
                endFSecObj = endFSec
                endFPctObj = endFPct
                if (endFPct < svgDataMin) svgDataMin = endFPct
                if (endFPct > svgDataMax) svgDataMax = endFPct
            }
            preparedSeries.add([row: r, col: col, smoothedPts: smoothedPts, endFSec: endFSecObj, endFPct: endFPctObj])
        }
    }

    Map yBounds = computeBatterySvgYAxisBounds(svgDataMin, svgDataMax, svgHasData, (spec.yScale ?: "adjusted").toString())
    int yAxisMin = (yBounds.min as Integer)
    int yAxisMax = (yBounds.max as Integer)
    int yAxisStep = (yBounds.stepSize as Integer)
    double yAxisSpan = (double) Math.max(1, yAxisMax - yAxisMin)
    Closure<Double> svgYOf = { double pctVal ->
        double clamped = Math.max((double) yAxisMin, Math.min((double) yAxisMax, pctVal))
        return (double) (padT + ((1.0d - ((clamped - (double) yAxisMin) / yAxisSpan)) * plotH))
    }

    for (int yv = yAxisMin; yv <= yAxisMax; yv += yAxisStep) {
        double py = svgYOf((double) yv)
        String pyStr = String.format(Locale.US, "%.1f", py)
        svg.append("""<line x1="${padL}" y1="${pyStr}" x2="${w - padR}" y2="${pyStr}" stroke="${gridCol}" stroke-width="1"/>""")
        svg.append("""<text x="${padL - 8}" y="${String.format(Locale.US, '%.1f', py + 4.0d)}" text-anchor="end" font-size="11" fill="${subCol}">${yv}%</text>""")
    }

    if (spec.showThresholds == true) {
        if (lowThr >= yAxisMin && lowThr <= yAxisMax) {
            double yLow = svgYOf((double) lowThr)
            svg.append("""<line x1="${padL}" y1="${String.format(Locale.US, '%.1f', yLow)}" x2="${w - padR}" y2="${String.format(Locale.US, '%.1f', yLow)}" stroke="#d97706" stroke-dasharray="5,4" stroke-width="1.3"/>""")
            svg.append("""<text x="${padL + 6}" y="${String.format(Locale.US, '%.1f', Math.max((double) padT + 11.0d, yLow - 4.0d))}" font-size="10.5" font-weight="600" fill="#d97706">Low ${lowThr}%</text>""")
        }
        if (critThr >= yAxisMin && critThr <= yAxisMax) {
            double yCrit = svgYOf((double) critThr)
            svg.append("""<line x1="${padL}" y1="${String.format(Locale.US, '%.1f', yCrit)}" x2="${w - padR}" y2="${String.format(Locale.US, '%.1f', yCrit)}" stroke="#dc2626" stroke-dasharray="5,4" stroke-width="1.3"/>""")
            svg.append("""<text x="${padL + 6}" y="${String.format(Locale.US, '%.1f', Math.max((double) padT + 11.0d, yCrit - 4.0d))}" font-size="10.5" font-weight="600" fill="#dc2626">Critical ${critThr}%</text>""")
        }
    }

    List<List<List<Double>>> svgAnnotRows = [[]]
    List<Double> svgLastLabelRight = [-9999.0d]
    if (maxAxisSec > nowSec) {
        double nowPx = padL + (((double) (nowSec - effectiveMinSec) / (double) spanSec) * plotW)
        String nowPxStr = String.format(Locale.US, "%.1f", nowPx)
        double nowEndX = Math.max((double) padL + 26.0d, nowPx - 4.0d)
        svg.append("""<line x1="${nowPxStr}" y1="${padT}" x2="${nowPxStr}" y2="${padT + plotH}" stroke="${subCol}" stroke-opacity="0.45" stroke-dasharray="3,3" stroke-width="1"/>""")
        svg.append("""<text x="${String.format(Locale.US, '%.1f', nowEndX)}" y="${padT + 11}" text-anchor="end" font-size="10" fill="${subCol}">Now</text>""")
        svgAnnotRows[0].add([nowEndX - 26.0d, nowEndX + 2.0d])
        svgLastLabelRight[0] = nowEndX + 2.0d
    }

    if (targetRows.size() == 1) {
        Map rSingle = targetRows[0]
        List singleSwaps = (rSingle.swapEvents instanceof List) ? (List) rSingle.swapEvents : []
        List<List> validSwaps = []
        for (def swObj : singleSwaps) {
            if (!(swObj instanceof List) || ((List) swObj).size() < 3) continue
            long swEp = (((List) swObj)[0] as Number).longValue()
            if (swEp < effectiveMinSec || swEp > nowSec + 120L) continue
            validSwaps.add((List) swObj)
        }
        validSwaps.sort { List a, List b -> Long.compare((a[0] as Number).longValue(), (b[0] as Number).longValue()) }
        String swapCol = isDark ? "#4ade80" : "#16a34a"
        for (List swItem : validSwaps) {
            long swEp = (swItem[0] as Number).longValue()
            long swFrom = (swItem[1] as Number).longValue()
            long swTo = (swItem[2] as Number).longValue()
            double swPx = padL + (((double) (swEp - effectiveMinSec) / (double) spanSec) * plotW)
            String swPxStr = String.format(Locale.US, "%.1f", swPx)
            String swapTxt = "Replaced ${swFrom}%→${swTo}%"
            double estW = (swapTxt.codePointCount(0, swapTxt.length()) * 6.3d) + 6.0d
            String anchor = ((swPx + 5.0d + estW) > (double) (w - padR - 2)) ? "end" : "start"
            double lblX = (anchor == "end")
                ? Math.max((double) padL + estW + 2.0d, swPx - 5.0d)
                : Math.min((double) (w - padR) - estW - 2.0d, Math.max((double) padL + 2.0d, swPx + 5.0d))
            double boxLeft = (anchor == "end") ? (lblX - estW) : lblX
            double boxRight = (anchor == "end") ? lblX : (lblX + estW)
            int tier = 0
            while (true) {
                while (svgAnnotRows.size() <= tier) {
                    svgAnnotRows.add([])
                    svgLastLabelRight.add(-9999.0d)
                }
                boolean hit = svgAnnotRows[tier].any { List<Double> iv -> (boxLeft < (iv[1] + 6.0d)) && ((boxRight + 6.0d) > iv[0]) }
                if (!hit) break
                tier++
            }
            svg.append("""<line x1="${swPxStr}" y1="${padT}" x2="${swPxStr}" y2="${padT + plotH}" stroke="${swapCol}" stroke-dasharray="4,3" stroke-width="1.35"/>""")
            double lblY = (double) padT + 12.0d + ((double) tier * 15.0d)
            if (lblY <= (double) padT + plotH - 6.0d) {
                svgAnnotRows[tier].add([boxLeft, boxRight])
                svgLastLabelRight[tier] = Math.max(svgLastLabelRight[tier], boxRight)
                svg.append("""<text x="${String.format(Locale.US, '%.1f', lblX)}" y="${String.format(Locale.US, '%.1f', lblY)}" text-anchor="${anchor}" font-size="10.5" font-weight="600" fill="${swapCol}">${escapeHtml(swapTxt)}</text>""")
            }
        }
    }

    preparedSeries.each { Map ps ->
        Map r = (Map) ps.row
        String col = (String) ps.col
        List<List<Double>> smoothedPts = (List<List<Double>>) ps.smoothedPts
        List<List<Double>> pxCoords = smoothedPts.collect { List<Double> pt ->
            double px = padL + (((pt[0] - (double) effectiveMinSec) / (double) spanSec) * plotW)
            double py = svgYOf(pt[1])
            return [px, py]
        }
        String pathD = buildSmoothOrSteppedSvgPath(pxCoords, cMode)
        if (targetRows.size() == 1 && pxCoords.size() >= 2) {
            String fillD = "${pathD} L ${String.format(Locale.US, '%.1f', pxCoords[pxCoords.size() - 1][0])},${String.format(Locale.US, '%.1f', padT + plotH)} L ${String.format(Locale.US, '%.1f', pxCoords[0][0])},${String.format(Locale.US, '%.1f', padT + plotH)} Z"
            svg.append("""<path d="${fillD}" fill="${col}" fill-opacity="0.11"/>""")
        }
        svg.append("""<path d="${pathD}" fill="none" stroke="${col}" stroke-width="${targetRows.size() == 1 ? '2.4' : '2.0'}" stroke-linecap="round" stroke-linejoin="round"/>""")
        if (ps.endFSec != null && ps.endFPct != null && r.batteryPct instanceof Number) {
            double curP = ((Number) r.batteryPct).doubleValue()
            long endFSec = (ps.endFSec as Long)
            double endFPct = (ps.endFPct as Double)
            double fx1 = padL + (((double) (nowSec - effectiveMinSec) / (double) spanSec) * plotW)
            double fy1 = svgYOf(curP)
            double fx2 = padL + (((double) (endFSec - effectiveMinSec) / (double) spanSec) * plotW)
            double fy2 = svgYOf(endFPct)
            svg.append(String.format(Locale.US, '<line x1="%.1f" y1="%.1f" x2="%.1f" y2="%.1f" stroke="%s" stroke-width="2.0" stroke-dasharray="6,4" stroke-linecap="round"/>', fx1, fy1, fx2, fy2, col))
            svg.append(String.format(Locale.US, '<circle cx="%.1f" cy="%.1f" r="3.3" fill="%s" stroke="%s" stroke-width="2"/>', fx2, fy2, bgCol, col))
        }
    }

    TimeZone tz = location?.timeZone ?: TimeZone.getDefault()
    String fmtPattern = (spanSec <= 2L * 86400L) ? "MMM d HH:mm" : ((spanSec <= 370L * 86400L) ? "MMM d" : "yyyy-MM-dd")
    String startLbl = new Date((long) (effectiveMinSec * 1000L)).format(fmtPattern, tz)
    long midEpochSec = (effectiveMinSec + maxAxisSec).intdiv(2L) as long
    String midLbl = new Date((long) (midEpochSec * 1000L)).format(fmtPattern, tz)
    String endLbl = new Date((long) (maxAxisSec * 1000L)).format(fmtPattern, tz)
    double axisTextY = padT + plotH + 18.0d
    svg.append("""<text x="${padL}" y="${String.format(Locale.US, '%.1f', axisTextY)}" font-size="11" fill="${subCol}">${escapeHtml(startLbl)}</text>""")
    svg.append("""<text x="${String.format(Locale.US, '%.1f', padL + (plotW * 0.5d))}" y="${String.format(Locale.US, '%.1f', axisTextY)}" text-anchor="middle" font-size="11" fill="${subCol}">${escapeHtml(midLbl)}</text>""")
    svg.append("""<text x="${w - padR}" y="${String.format(Locale.US, '%.1f', axisTextY)}" text-anchor="end" font-size="11" fill="${subCol}">${escapeHtml(endLbl)}</text>""")

    if (!svgLegendItems.isEmpty()) {
        double baseLegY = padT + plotH + 42.0d
        for (Map leg : svgLegendItems) {
            double lx = (leg.lx as Double)
            double ly = baseLegY + (((leg.row as Integer) * 18) as double)
            String col = (leg.col as String)
            String nm = (leg.nm as String)
            svg.append("""<circle cx="${String.format(Locale.US, '%.1f', lx + 4.0d)}" cy="${String.format(Locale.US, '%.1f', ly - 4.0d)}" r="4" fill="${col}"/>""")
            svg.append("""<text x="${String.format(Locale.US, '%.1f', lx + 12.0d)}" y="${String.format(Locale.US, '%.1f', ly)}" font-size="10.5" fill="${textCol}">${escapeHtml(nm)}</text>""")
        }
    }
    svg.append("</svg>")
    String svgMarkup = svg.toString()

    Map<String, String> noCacheHeaders = [
        "Cache-Control": "no-store, no-cache, must-revalidate, max-age=0",
        "Pragma"       : "no-cache"
    ]
    String acceptHdr = ""
    try {
        def foundAcc = request?.headers?.find { k, v -> k?.toString()?.equalsIgnoreCase("Accept") }?.value
        acceptHdr = ((foundAcc instanceof List) ? (foundAcc ? foundAcc[0]?.toString() : "") : (foundAcc?.toString() ?: "")).toLowerCase()
    } catch (Exception ignored) {}
    boolean wantsRawSvg = (params?.raw?.toString() in ["1", "true"]) || (params?.format?.toString()?.equalsIgnoreCase("svg")) || (acceptHdr.contains("image/svg+xml") && !acceptHdr.contains("text/html"))
    if (wantsRawSvg) {
        return render(status: 200, contentType: "image/svg+xml; charset=utf-8", headers: noCacheHeaders, data: svgMarkup)
    }

    Integer rawRefresh = parseIntOrNull(params?.refresh)
    int refreshSec = (rawRefresh == null) ? 60 : ((rawRefresh <= 0) ? 0 : Math.max(15, Math.min(3600, rawRefresh)))
    String autoRefreshScript = (refreshSec > 0)
        ? """<script>(function(){var iv=${refreshSec * 1000};var tmr=setInterval(function(){if(document.hidden)return;var c=document.getElementById("svgContainer");if(!c){clearInterval(tmr);return;}var u=new URL(window.location.href);u.searchParams.set("raw","1");u.searchParams.set("_ts",String(Date.now()));fetch(u.toString(),{cache:"no-store"}).then(function(r){return r.ok?r.text():"";}).then(function(t){if(t&&t.indexOf("<svg")!==-1){var el=document.getElementById("svgContainer");if(el)el.innerHTML=t;}}).catch(function(){});},iv);window.addEventListener("pagehide",function(){clearInterval(tmr);});})();</script>"""
        : ""

    String htmlPage = stripLibraryMarkers("""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="referrer" content="same-origin">
<title>Battery SVG &mdash; Hub Battery Monitor</title>
<style>html,body{margin:0;padding:0;height:100%;background:${bgCol};font-family:Roboto,Helvetica,Arial,sans-serif;display:flex;align-items:center;justify-content:center;box-sizing:border-box;}#svgContainer{width:100%;height:100%;padding:10px;box-sizing:border-box;display:flex;align-items:center;justify-content:center;}</style>
</head>
<body>
<div id="svgContainer">${svgMarkup}</div>
${autoRefreshScript}
</body>
</html>""")
    return render(status: 200, contentType: "text/html; charset=utf-8", headers: noCacheHeaders, data: htmlPage)
}
