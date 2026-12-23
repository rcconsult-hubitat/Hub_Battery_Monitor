import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import groovy.transform.Field
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

#include rcHubBatteryMonitor.HubBatteryMonitorCore
#include rcHubBatteryMonitor.HubBatteryMonitorUI
#include rcHubBatteryMonitor.HubBatteryMonitorJS

@Field static ConcurrentHashMap<String, String> STATIC_ASSET_CACHE = new ConcurrentHashMap<String, String>()
@Field static ConcurrentHashMap<String, Object> HISTORY_RUNTIME_CACHE = new ConcurrentHashMap<String, Object>()
@Field static final String APP_VERSION = "1.1.1"
@Field static final String STATIC_BUNDLE_VERSION = "hbm61"
@Field static final Boolean FEATURE_SHOW_BATTERY_TYPE = false
@Field static final int DEFAULT_REPLACEMENT_BADGE_DAYS = 3
@Field static final int DEFAULT_REPLACEMENT_JUMP_PCT = 20
@Field static final int DEFAULT_LOW_REPLACEMENT_JUMP_PCT = 8
@Field static final int DEFAULT_COLLECTING_MIN_DAYS = 3
@Field static final int MAX_SWAP_EVENTS_PER_DEVICE = 16
@Field static final String BATTERY_HISTORY_FILE = "rc_battery_monitor_history.json.gz"
@Field static final int DEFAULT_HISTORY_RETENTION_DAYS = 365
@Field static final int MAX_HISTORY_RETENTION_DAYS = 3650
@Field static final int MAX_HISTORY_POINTS_PER_DEVICE = 2500
@Field static final int MAX_DEVICE_META_ENTRIES = 500
@Field static final int MAX_STATIC_CACHE_ENTRIES = 32
@Field static final Set<String> SYNTHETIC_DRIVER_ATTRS = [
    "checkinterval", "healthstatus", "ias", "networkrejoincount",
    "numberofbuttons", "powersource", "rtt"
] as Set

@Field static final List<Map> DEVICE_POOL_CATALOG = [
    [input: "allBatteryDevices", cap: "capability.battery", title: "All Battery Devices"]
]

@Field static final List<String> BATTERY_TYPE_CATALOG = [
    "18650",
    "9V",
    "AA",
    "AAA",
    "AAAA",
    "CR123A",
    "CR14250",
    "CR2",
    "CR2016",
    "CR2025",
    "CR2032",
    "CR2430",
    "CR2450",
    "CR2477",
    "ER14250",
    "LR44",
    "Rechargeable / USB"
]

@Field static final List<Map> DEVICE_TYPE_CATALOG = [
    [label: "Air Quality Sensor", icon: "fa-wind"],
    [label: "Button / Remote", icon: "fa-hand-pointer"],
    [label: "Carbon Monoxide Sensor", icon: "fa-triangle-exclamation"],
    [label: "Contact Sensor", icon: "fa-door-open"],
    [label: "Fan", icon: "fa-fan"],
    [label: "Garage Door", icon: "fa-warehouse"],
    [label: "Illuminance Sensor", icon: "fa-sun"],
    [label: "Light", icon: "fa-lightbulb"],
    [label: "Lock", icon: "fa-lock"],
    [label: "Motion Sensor", icon: "fa-person-walking"],
    [label: "Other", icon: "fa-microchip"],
    [label: "Presence Sensor", icon: "fa-location-dot"],
    [label: "Shade / Blind", icon: "fa-blinds"],
    [label: "Siren / Chime", icon: "fa-bell"],
    [label: "Smoke Sensor", icon: "fa-fire"],
    [label: "Sound / Glass Break Sensor", icon: "fa-volume-high"],
    [label: "Switch / Outlet", icon: "fa-plug"],
    [label: "Temperature Sensor", icon: "fa-temperature-half"],
    [label: "Thermostat", icon: "fa-temperature-arrow-up"],
    [label: "Valve", icon: "fa-faucet-drip"],
    [label: "Vibration / Tilt Sensor", icon: "fa-arrows-up-down-left-right"],
    [label: "Water Leak Sensor", icon: "fa-droplet"]
]

@Field static final Pattern LIB_MARKER_PATTERN = ~/ \/\/ library marker [A-Za-z0-9_.:-]+, line \d+/
@Field static final Pattern LINE_EDGE_WS_PATTERN = ~/(?m)^[ \t]+|[ \t]+$/
@Field static final Pattern BLANK_LINES_PATTERN = ~/\r?\n(?:\r?\n)+/
@Field static final Pattern LOG_TOKEN_REDACT_PATTERN = Pattern.compile('(?i)(access_token|editor_key|token|api_key|apikey|authorization|secret|password)(\\s*[=:]\\s*)(Bearer\\s+)?([^\\s&",;\'\\}]+)')
@Field static final Pattern SAFE_ID_TOKEN_PATTERN = ~/^[A-Za-z0-9_-]{1,64}$/
@Field static final Pattern SAFE_BATTERY_TYPE_PATTERN = ~/^[\p{L}0-9 +\/._()-]{0,28}$/
@Field static final Pattern SUMMARY_HOUR_PATTERN = ~/^(?:[01]\d|2[0-3]):[0-5]\d$/
@Field static final Pattern MULTI_NEWLINE_PATTERN = ~/\n{3,}/
@Field static final Pattern DEVICE_GRAPHING_FILE_PATTERN = ~/^rc_device_metrics_\d{4}-\d{2}-\d{2}\.json(?:\.gz)?$/

definition(
    name: "Hub Battery Monitor",
    namespace: "rcHubBatteryMonitor",
    author: "Rasmus Christiansen",
    description: "Clean UI2 battery and stale-activity monitor with automatic battery device discovery, Low & Critical thresholds, and independent configurable scheduled summaries and immediate critical alerts.",
    category: "Utility",
    menu: "Apps",
    version: "1.1.1",
    iconUrl: "",
    iconX2Url: "",
    installOnOpen: true,
    singleInstance: true,
    singleThreaded: true,
    oauth: true
)

preferences {
    page(name: "mainPage")
    page(name: "comparePage")
    page(name: "configPage")
}

mappings {
    path("/dashboard") { action: [GET: "handleRenderDashboardRedirect"] }
    path("/compare") { action: [GET: "handleRenderStandaloneCompare"] }
    path("/fullscreen") { action: [GET: "handleRenderParameterizedFullscreen"] }
    path("/svg") { action: [GET: "handleRenderParameterizedSvg"] }
    path("/api/asset") { action: [GET: "handleApiStaticAsset"] }
    path("/api/bootstrap") { action: [GET: "handleApiBootstrap"] }
    path("/api/history") { action: [GET: "handleApiBatteryHistory"] }
    path("/api/device/meta") { action: [POST: "handleApiUpdateDeviceMeta"] }
    path("/api/templates/save") { action: [POST: "handleApiSaveTemplates"] }
    path("/api/notify/test") { action: [POST: "handleApiSendSummaryNow"] }
    path("/api/notify/testAlert") { action: [POST: "handleApiSendAlertTestNow"] }
}

// ============================================================================
// LOGGING, TOKEN SECURITY & LIFECYCLE
// ============================================================================

Boolean isDebugEnabled() {
    return (settings?.enableDebug == true)
}

Boolean isInfoEnabled() {
    return (settings?.enableInfo != false)
}

String sanitizeLogMessage(def rawMsg) {
    if (rawMsg == null) return ""
    String s = rawMsg.toString()
    s = LOG_TOKEN_REDACT_PATTERN.matcher(s).replaceAll('$1$2[REDACTED]')
    String tok = (state?.accessToken ?: "").toString()
    if (tok && tok.length() >= 8) s = s.replace(tok, "[REDACTED]")
    String edKey = (state?.editorKey ?: "").toString()
    if (edKey && edKey.length() >= 8) s = s.replace(edKey, "[REDACTED]")
    return s
}

void infoLog(String msg) {
    if (isInfoEnabled()) log.info "[Hub Battery Monitor #${app.id}] ${sanitizeLogMessage(msg)}"
}

void debugLog(String msg) {
    if (isDebugEnabled()) log.debug "[Hub Battery Monitor #${app.id}] ${sanitizeLogMessage(msg)}"
}

void warnLog(String msg) {
    log.warn "[Hub Battery Monitor #${app.id}] ${sanitizeLogMessage(msg)}"
}

void errorLog(String msg) {
    log.error "[Hub Battery Monitor #${app.id}] ${sanitizeLogMessage(msg)}"
}

void logsOff() {
    app.updateSetting("enableDebug", [value: "false", type: "bool"])
    infoLog("Debug logging automatically disabled after 30 minutes.")
}

String nordicSortKey(def raw) {
    String s = (raw ?: "").toString().toLowerCase()
    if (s.indexOf((int) 0x00E6) < 0 && s.indexOf((int) 0x00F8) < 0 && s.indexOf((int) 0x00E5) < 0) return s
    return s.replace("\u00E6", "\uE001").replace("\u00F8", "\uE002").replace("\u00E5", "\uE003")
}

Boolean isTokenMatch(String expectedToken, String providedToken) {
    if (!expectedToken || !providedToken) return false
    byte[] a = expectedToken.getBytes("UTF-8")
    byte[] b = providedToken.getBytes("UTF-8")
    if (a.length != b.length) return false
    int diff = 0
    for (int i = 0; i < a.length; i++) {
        diff |= (a[i] ^ b[i])
    }
    return (diff == 0)
}

Boolean isConstantTimeTokenValid(String providedToken) {
    return isTokenMatch(state?.accessToken as String, providedToken)
}

Boolean isEditorKeyValid(String providedKey) {
    return isTokenMatch(state?.editorKey as String, providedKey)
}

Boolean ensureAccessToken() {
    if (state.accessToken) return true
    try {
        createAccessToken()
        if (state.accessToken) debugLog("Generated initial OAuth access token.")
        return (state.accessToken != null)
    } catch (Exception e) {
        warnLog("OAuth is not enabled in Apps Code for Hub Battery Monitor (${sanitizeLogMessage(e.message)})")
        return false
    }
}

void ensureInitialInstallDefaults() {
    if (!state.editorKey) {
        state.editorKey = UUID.randomUUID().toString().replace("-", "")
    }
    if (!(state.deviceMeta instanceof Map)) {
        state.deviceMeta = [:]
    }
    if (!(state.criticalAlertedIds instanceof Map)) {
        state.criticalAlertedIds = [:]
    }
    if (settings?.lowThresholdPct == null) {
        app.updateSetting("lowThresholdPct", [value: 25, type: "number"])
    }
    if (settings?.criticalThresholdPct == null) {
        app.updateSetting("criticalThresholdPct", [value: 10, type: "number"])
    }
    if (settings?.staleHours == null) {
        app.updateSetting("staleHours", [value: 24, type: "number"])
    }
    if (settings?.replacementBadgeDays == null) {
        app.updateSetting("replacementBadgeDays", [value: DEFAULT_REPLACEMENT_BADGE_DAYS, type: "number"])
    }
    if (settings?.replacementJumpPct == null) {
        app.updateSetting("replacementJumpPct", [value: DEFAULT_REPLACEMENT_JUMP_PCT, type: "number"])
    }
    if (settings?.lowLevelReplacementJumpPct == null) {
        app.updateSetting("lowLevelReplacementJumpPct", [value: DEFAULT_LOW_REPLACEMENT_JUMP_PCT, type: "number"])
    }
    if (settings?.historyRetentionDays == null) {
        app.updateSetting("historyRetentionDays", [value: DEFAULT_HISTORY_RETENTION_DAYS, type: "number"])
    }
    if (settings?.graphSmoothing == null) {
        app.updateSetting("graphSmoothing", [value: "smooth", type: "enum"])
    }
    if (settings?.graphYScale == null) {
        app.updateSetting("graphYScale", [value: "adjusted", type: "enum"])
    }
    if (settings?.fastDrainRatePerWeek == null) {
        app.updateSetting("fastDrainRatePerWeek", [value: 2.0, type: "decimal"])
    }
    if (settings?.drainingRatePerWeek == null) {
        app.updateSetting("drainingRatePerWeek", [value: 0.25, type: "decimal"])
    }
    if (settings?.collectingMinDays == null) {
        app.updateSetting("collectingMinDays", [value: DEFAULT_COLLECTING_MIN_DAYS, type: "number"])
    }
    if (settings?.enableScheduledSummary == null) {
        app.updateSetting("enableScheduledSummary", [value: "false", type: "bool"])
    }
    if (settings?.summaryFrequency == null) {
        app.updateSetting("summaryFrequency", [value: "daily", type: "enum"])
    }
    if (settings?.summaryHour == null) {
        app.updateSetting("summaryHour", [value: "08:00", type: "enum"])
    }
    if (settings?.includeStaleInSummary == null) {
        app.updateSetting("includeStaleInSummary", [value: "true", type: "bool"])
    }
    if (settings?.skipSummaryWhenAllHealthy == null) {
        app.updateSetting("skipSummaryWhenAllHealthy", [value: "true", type: "bool"])
    }
    if (settings?.enableImmediateCritical == null) {
        app.updateSetting("enableImmediateCritical", [value: "false", type: "bool"])
    }
    if (settings?.excludeDisabledDevices == null) {
        app.updateSetting("excludeDisabledDevices", [value: "true", type: "bool"])
    }
    if (settings?.enableInfo == null) {
        app.updateSetting("enableInfo", [value: "true", type: "bool"])
    }
}

void installed() {
    infoLog("Installed v${APP_VERSION}")
    ensureAccessToken()
    ensureInitialInstallDefaults()
    initialize()
}

void updated() {
    infoLog("Updated configuration (v${APP_VERSION})")
    ensureAccessToken()
    syncTrendRateThresholdSettings()
    initialize()
}

void initialize() {
    ensureInitialInstallDefaults()
    unschedule("logsOff")
    unschedule("importSharedDeviceGraphingArchivesAsync")
    state?.remove("importedSharedGraphArchives")
    state?.remove("lastSyncedDrainingBoundary")
    try { app.removeSetting("stableMaxRatePerWeek") } catch (Exception ignored) {}
    if (isDebugEnabled()) {
        runIn(1800, "logsOff")
    }
    pruneStaleStaticCaches()
    configureSubscriptionsAndSchedules()
    pruneOrphanedDeviceState()
    pruneBatteryHistoryToRetention(true)
    if (!state.initialHistoryBackfillDone && !getAllPoolBatteryDevicesSorted().isEmpty()) {
        runIn(2, "runInitialHistoryBackfillAsync", [overwrite: true])
    }
    scheduleStaticPrewarm(1)
}

void uninstalled() {
    try { flushBatteryHistoryToDisk() } catch (Exception e) { debugLog("Uninstall history flush note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try { unschedule() } catch (Exception e) { debugLog("Uninstall unschedule note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try { unsubscribe() } catch (Exception e) { debugLog("Uninstall unsubscribe note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try { removeAllInUseGlobalVar() } catch (Exception e) { debugLog("Uninstall globalVar note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try {
        getChildApps()?.each { def ca ->
            try { deleteChildApp(ca.id) } catch (Exception ce) { warnLog("Uninstall child app #${ca?.id} cleanup note: ${sanitizeLogMessage(ce.message ?: ce.class.simpleName)}") }
        }
    } catch (Exception e) { debugLog("Uninstall childApps enumeration note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try {
        getChildDevices()?.each { def cd ->
            try { deleteChildDevice(cd.deviceNetworkId) } catch (Exception de) {
                warnLog("Uninstall child device ${formatDeviceLogRef(cd, cd?.id ?: cd?.deviceNetworkId, 'Child device')} cleanup note: ${sanitizeLogMessage(de.message ?: de.class.simpleName)}")
            }
        }
    } catch (Exception e) { debugLog("Uninstall childDevices enumeration note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    pruneStaleStaticCaches()
    String appCacheKey = getHistoryRuntimeCacheKey()
    HISTORY_RUNTIME_CACHE.remove(appCacheKey)
    try { state.clear() } catch (Exception e) { debugLog("Uninstall state.clear note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    infoLog("Uninstalled Hub Battery Monitor and cleaned up all schedules, subscriptions, static caches, and state.")
}

void pruneStaleStaticCaches() {
    String prefix = "${STATIC_BUNDLE_VERSION}:"
    List<String> staleKeys = STATIC_ASSET_CACHE.keySet().findAll { String k -> !k.startsWith(prefix) }.toList()
    staleKeys.each { String k -> STATIC_ASSET_CACHE.remove(k) }
    if (STATIC_ASSET_CACHE.size() > MAX_STATIC_CACHE_ENTRIES) {
        STATIC_ASSET_CACHE.clear()
    }
}

void appButtonHandler(String btn) {
    if (btn == "regenerateTokenBtn") {
        try {
            createAccessToken()
            state.editorKey = UUID.randomUUID().toString().replace("-", "")
            infoLog("OAuth access token and write editor key regenerated.")
        } catch (Exception e) {
            errorLog("Failed to regenerate OAuth token: ${sanitizeLogMessage(e.message)}")
        }
    }
}

// ============================================================================
// IMMUTABLE STATIC ASSET BUNDLING & HTML/JSON ESCAPING
// ============================================================================

String stripLibraryMarkers(String s) {
    return s ? LIB_MARKER_PATTERN.matcher(s).replaceAll("") : ""
}

String compactStaticAsset(String raw) {
    if (!raw) return ""
    String clean = stripLibraryMarkers(raw)
    clean = LINE_EDGE_WS_PATTERN.matcher(clean).replaceAll("")
    clean = BLANK_LINES_PATTERN.matcher(clean).replaceAll("\n")
    return clean.trim()
}

String getCachedStaticString(String cacheKey, Closure<String> generator) {
    String fullKey = "${STATIC_BUNDLE_VERSION}:${cacheKey}"
    String hit = STATIC_ASSET_CACHE.get(fullKey)
    if (hit != null) return hit
    String built = compactStaticAsset(generator.call())
    if (STATIC_ASSET_CACHE.size() > MAX_STATIC_CACHE_ENTRIES) pruneStaleStaticCaches()
    STATIC_ASSET_CACHE.put(fullKey, built)
    return built
}

void scheduleStaticPrewarm(int delaySec = 1) {
    runIn(delaySec, "prewarmStaticCaches", [overwrite: true])
}

Boolean isStaticCacheWarm() {
    String p = "${STATIC_BUNDLE_VERSION}:"
    return STATIC_ASSET_CACHE.containsKey("${p}sharedCssBlock") &&
           STATIC_ASSET_CACHE.containsKey("${p}parentDashboardBundleJs") &&
           STATIC_ASSET_CACHE.containsKey("${p}comparePageBundleJs") &&
           STATIC_ASSET_CACHE.containsKey("${p}fullscreenEmbedBundleJs") &&
           STATIC_ASSET_CACHE.containsKey("${p}configPageCssBlock") &&
           STATIC_ASSET_CACHE.containsKey("${p}configPageBundleJs")
}

void ensureStaticPrewarmScheduled(int delaySec = 1) {
    if (!isStaticCacheWarm()) {
        scheduleStaticPrewarm(delaySec)
    }
}

void prewarmStaticCaches() {
    pruneStaleStaticCaches()
    getSharedCssBlock()
    getParentDashboardBundleJs()
    getComparePageBundleJs()
    getFullscreenEmbedBundleJs()
    getConfigPageCssBlock()
    getConfigPageBundleJs()
}

String escapeHtml(String s) {
    if (s == null) return ""
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace('"', "&quot;").replace("'", "&#39;")
}

String safeInlineJson(def obj) {
    String raw = groovy.json.JsonOutput.toJson(obj)
    return raw.replace("</", "<\\/").replace("<!--", "<\\!--").replace("\u2028", "\\u2028").replace("\u2029", "\\u2029")
}

String getStaticAssetApiUrl(String key) {
    if (!state.accessToken) return null
    String tokEnc = URLEncoder.encode(state.accessToken.toString(), "UTF-8")
    return "/apps/api/${app.id}/api/asset?k=${URLEncoder.encode(key, 'UTF-8')}&v=${STATIC_BUNDLE_VERSION}&access_token=${tokEnc}"
}

// ============================================================================
// OAUTH API HANDLERS (CONSTANT-TIME AUTH + WRITE EDITOR_KEY SEPARATION)
// ============================================================================

private String extractProvidedOAuthToken() {
    String authHdr = null
    try {
        Map hdrs = request?.headers
        if (hdrs) {
            def found = hdrs.find { k, v -> k?.toString()?.equalsIgnoreCase("Authorization") }?.value
            authHdr = (found instanceof List) ? (found ? found[0]?.toString() : null) : found?.toString()
        }
    } catch (Exception e) {
        debugLog("Auth header parse fallback: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
    }
    if (authHdr && authHdr.regionMatches(true, 0, "Bearer ", 0, 7)) {
        String bearer = authHdr.substring(7).trim()
        if (bearer) return bearer
    }
    return (params?.access_token ?: "").toString().trim()
}

private Map parseJsonBody() {
    try {
        if (request?.JSON instanceof Map) return (Map) request.JSON
        String raw = request?.body?.toString()
        if (raw) {
            if (raw.startsWith("\uFEFF")) raw = raw.substring(1)
            def parsed = new groovy.json.JsonSlurper().parseText(raw)
            if (parsed instanceof Map) return (Map) parsed
        }
    } catch (Exception e) {
        warnLog("Invalid JSON request body (${sanitizeLogMessage(e.message)})")
    }
    return [:]
}

private def rejectUnauthorized(String endpointName) {
    warnLog("Rejected unauthorized request to ${endpointName}")
    return render(status: 401, contentType: "application/json; charset=utf-8", data: groovy.json.JsonOutput.toJson([ok: false, error: "Unauthorized"]))
}

private def rejectForbiddenEditor(String endpointName) {
    warnLog("Rejected write request with missing or invalid editor_key on ${endpointName}")
    return render(status: 403, contentType: "application/json; charset=utf-8", data: groovy.json.JsonOutput.toJson([ok: false, error: "Forbidden: invalid editor_key"]))
}

private Boolean checkWriteEditorKey(Map body = null) {
    String hdrKey = ""
    try {
        def foundHdr = request?.headers?.find { k, v -> k?.toString()?.equalsIgnoreCase("X-Editor-Key") }?.value
        hdrKey = ((foundHdr instanceof List) ? (foundHdr ? foundHdr[0]?.toString() : "") : (foundHdr?.toString() ?: "")).trim()
    } catch (Exception e) {
        debugLog("Editor key header parse fallback: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
    }
    String key = (body?.editor_key ?: hdrKey ?: "").toString().trim()
    return isEditorKeyValid(key)
}

private def jsonResponse(Map payload, int statusCode = 200) {
    return render(status: statusCode, contentType: "application/json; charset=utf-8", data: groovy.json.JsonOutput.toJson(payload))
}

def handleApiStaticAsset() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/asset")
    String key = (params?.k ?: "").toString().trim()
    String content = null
    String cType = "text/plain; charset=utf-8"
    if (key == "parent_css") {
        cType = "text/css; charset=utf-8"
        content = getSharedCssBlock()
    } else if (key == "parent_js") {
        cType = "application/javascript; charset=utf-8"
        content = getParentDashboardBundleJs()
    } else if (key == "compare_js") {
        cType = "application/javascript; charset=utf-8"
        content = getComparePageBundleJs()
    } else if (key == "embed_js") {
        cType = "application/javascript; charset=utf-8"
        content = getFullscreenEmbedBundleJs()
    } else if (key == "config_css") {
        cType = "text/css; charset=utf-8"
        content = getConfigPageCssBlock()
    } else if (key == "config_js") {
        cType = "application/javascript; charset=utf-8"
        content = getConfigPageBundleJs()
    } else {
        return render(status: 404, contentType: "text/plain; charset=utf-8", data: "Unknown asset key")
    }
    return render(status: 200, contentType: cType, headers: ["Cache-Control": "private, max-age=31536000, immutable"], data: content ?: "")
}

def handleApiBootstrap() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/bootstrap")
    ensureInitialInstallDefaults()
    ensureRuntimeSchedulesAndSubscriptionsSynced()
    return jsonResponse(buildBatteryBootstrapPayload())
}

def handleApiBatteryHistory() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/history")
    String rawDevs = (params?.devices ?: params?.deviceId ?: "").toString().trim()
    Set<String> devIds = new LinkedHashSet<String>()
    if (rawDevs) {
        for (String part : rawDevs.split(",")) {
            String clean = part.trim()
            if (!clean) continue
            if (!SAFE_ID_TOKEN_PATTERN.matcher(clean).matches()) {
                return jsonResponse([ok: false, error: "Invalid deviceId parameter"], 400)
            }
            devIds.add(clean)
        }
    }
    Integer daysFilter = null
    if (params?.days != null && params.days.toString().trim() != "") {
        daysFilter = parseIntOrNull(params.days)
        if (daysFilter == null || daysFilter < 1) {
            return jsonResponse([ok: false, error: "Invalid days parameter"], 400)
        }
        daysFilter = Math.min(MAX_HISTORY_RETENTION_DAYS, daysFilter)
    }
    return jsonResponse(buildBatteryHistoryApiPayload(devIds, daysFilter))
}

def handleApiUpdateDeviceMeta() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/device/meta")
    Map body = parseJsonBody()
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/device/meta")
    Map res = saveDeviceBatteryMetadata(body)
    return jsonResponse(res, (res.ok == false) ? 400 : 200)
}

def handleApiSaveTemplates() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/templates/save")
    Map body = parseJsonBody()
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/templates/save")
    Map res = saveMessageTemplatesPayload(body)
    return jsonResponse(res, (res.ok == false) ? 400 : 200)
}

def handleApiSendSummaryNow() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/notify/test")
    Map body = parseJsonBody()
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/notify/test")
    if (body?.templates instanceof Map) {
        saveMessageTemplatesPayload((Map) body.templates)
    }
    Map res = sendSummaryNotificationNow(true)
    return jsonResponse(res, 200)
}

def handleApiSendAlertTestNow() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/notify/testAlert")
    Map body = parseJsonBody()
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/notify/testAlert")
    if (body?.templates instanceof Map) {
        saveMessageTemplatesPayload((Map) body.templates)
    }
    Map res = sendTestCriticalAlertNow()
    return jsonResponse(res, 200)
}
