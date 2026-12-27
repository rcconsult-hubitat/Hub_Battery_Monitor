library(
    name: "HubBatteryMonitorCore",
    namespace: "rcHubBatteryMonitor",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Battery device discovery, threshold evaluation, driver-aware offline detection, event subscriptions, and scheduled summaries for Hub Battery Monitor."
)

// ============================================================================
// THRESHOLD & SCHEDULE SETTINGS HELPERS
// ============================================================================

Integer getLowThresholdPct() {
    Integer v = parseIntOrNull(settings?.lowThresholdPct)
    if (v == null) v = 25
    return Math.max(5, Math.min(90, v))
}

Integer getCriticalThresholdPct() {
    Integer low = getLowThresholdPct()
    Integer v = parseIntOrNull(settings?.criticalThresholdPct)
    if (v == null) v = 10
    v = Math.max(1, Math.min(50, v))
    if (v >= low) v = Math.max(1, low - 1)
    return v
}

Integer getStaleThresholdHours() {
    Integer v = parseIntOrNull(settings?.staleHours)
    if (v == null) v = 24
    return Math.max(1, Math.min(720, v))
}

Integer getReplacementBadgeDays() {
    Integer v = parseIntOrNull(settings?.replacementBadgeDays)
    if (v == null) v = DEFAULT_REPLACEMENT_BADGE_DAYS
    return Math.max(0, Math.min(30, v))
}

Integer getReplacementJumpPct() {
    Integer v = parseIntOrNull(settings?.replacementJumpPct)
    if (v == null) v = DEFAULT_REPLACEMENT_JUMP_PCT
    return Math.max(5, Math.min(80, v))
}

Integer getLowLevelReplacementJumpPct() {
    int stdJump = getReplacementJumpPct()
    Integer v = parseIntOrNull(settings?.lowLevelReplacementJumpPct)
    if (v == null) v = DEFAULT_LOW_REPLACEMENT_JUMP_PCT
    return Math.max(3, Math.min(Math.min(50, stdJump), v))
}

Integer getCollectingMinDays() {
    Integer v = parseIntOrNull(settings?.collectingMinDays)
    if (v == null) v = DEFAULT_COLLECTING_MIN_DAYS
    return Math.max(2, Math.min(14, v))
}

Integer getHistoryRetentionDays() {
    Integer v = parseIntOrNull(settings?.historyRetentionDays)
    if (v == null) v = DEFAULT_HISTORY_RETENTION_DAYS
    return Math.max(1, Math.min(MAX_HISTORY_RETENTION_DAYS, v))
}

String normalizeGraphSmoothingMode(def rawMode, String fallbackMode = "smooth") {
    String s = (rawMode ?: "").toString().trim().toLowerCase()
    return (s in ["filtered", "smooth", "stepped"]) ? s : fallbackMode
}

String getGraphSmoothingSetting() {
    return normalizeGraphSmoothingMode(settings?.graphSmoothing, "smooth")
}

String normalizeGraphYScaleMode(def rawMode, String fallbackMode = "adjusted") {
    String s = (rawMode ?: "").toString().trim().toLowerCase()
    if (s in ["full", "0-100", "0_100"]) return "full"
    if (s in ["adjusted", "auto", "10", "pm10"]) return "adjusted"
    return (fallbackMode in ["full", "adjusted"]) ? fallbackMode : "adjusted"
}

String getGraphYScaleSetting() {
    return normalizeGraphYScaleMode(settings?.graphYScale, "adjusted")
}

String getTrendRateUnitSetting() {
    String u = (settings?.trendRateUnit ?: "week").toString().trim().toLowerCase()
    return (u in ["day", "week", "month"]) ? u : "week"
}

Double getFastDrainRatePerWeek() {
    Double v = parseDoubleOrNull(settings?.fastDrainRatePerWeek)
    if (v == null) v = 2.0d
    return Math.round(Math.max(0.10d, Math.min(100.0d, v)) * 100.0d) / 100.0d
}

Double getDrainingRatePerWeek() {
    double fast = getFastDrainRatePerWeek()
    Double dVal = parseDoubleOrNull(settings?.drainingRatePerWeek)
    if (dVal == null) dVal = parseDoubleOrNull(settings?.stableMaxRatePerWeek)
    if (dVal == null) dVal = 0.25d
    double maxAllowed = Math.max(0.05d, Math.round((fast - 0.05d) * 100.0d) / 100.0d)
    return Math.round(Math.max(0.05d, Math.min(maxAllowed, dVal)) * 100.0d) / 100.0d
}

void syncTrendRateThresholdSettings() {
    int low = getLowThresholdPct()
    int crit = getCriticalThresholdPct()
    int stale = getStaleThresholdHours()
    int replDays = getReplacementBadgeDays()
    int replJump = getReplacementJumpPct()
    int lowReplJump = getLowLevelReplacementJumpPct()
    double fast = getFastDrainRatePerWeek()
    double boundary = getDrainingRatePerWeek()
    int collectDays = getCollectingMinDays()
    app.updateSetting("lowThresholdPct", [value: low, type: "number"])
    app.updateSetting("criticalThresholdPct", [value: crit, type: "number"])
    app.updateSetting("staleHours", [value: stale, type: "number"])
    app.updateSetting("replacementBadgeDays", [value: replDays, type: "number"])
    app.updateSetting("replacementJumpPct", [value: replJump, type: "number"])
    app.updateSetting("lowLevelReplacementJumpPct", [value: lowReplJump, type: "number"])
    app.updateSetting("fastDrainRatePerWeek", [value: fast, type: "decimal"])
    app.updateSetting("drainingRatePerWeek", [value: boundary, type: "decimal"])
    app.updateSetting("collectingMinDays", [value: collectDays, type: "number"])
    try { app.removeSetting("stableMaxRatePerWeek") } catch (Exception ignored) {}
    state?.remove("lastSyncedDrainingBoundary")
}

String getSummaryFrequencySetting() {
    String f = (settings?.summaryFrequency ?: "daily").toString().trim().toLowerCase()
    return (f in ["daily", "every2days", "weekly"]) ? f : "daily"
}

String getSummaryHourSetting() {
    String h = (settings?.summaryHour ?: "08:00").toString().trim()
    return SUMMARY_HOUR_PATTERN.matcher(h).matches() ? h : "08:00"
}

Boolean isScheduledSummaryEnabled() {
    return (settings?.enableScheduledSummary == true)
}

Boolean isImmediateCriticalEnabled() {
    return (settings?.enableImmediateCritical == true)
}

Boolean isIncludeStaleInSummary() {
    return (settings?.includeStaleInSummary != false)
}

Boolean isSkipSummaryWhenAllHealthy() {
    return (settings?.skipSummaryWhenAllHealthy != false)
}

Boolean isExcludeDisabledDevicesEnabled() {
    return (settings?.excludeDisabledDevices != false)
}

Boolean isHubitatDeviceDisabled(def dev) {
    if (dev == null) return false
    try {
        return (dev.isDisabled() == true)
    } catch (Exception ignored) {
        return false
    }
}

Boolean isNotifyDevicesConfigured() {
    return (settings?.notifyDevicesConfiguredFlag == true) || !getNotificationDeviceList().isEmpty()
}

private Integer parseIntOrNull(def raw) {
    if (raw == null) return null
    if (raw instanceof Number) return ((Number) raw).intValue()
    String s = raw.toString().trim()
    if (!s) return null
    try {
        return new BigDecimal(s).setScale(0, BigDecimal.ROUND_HALF_UP).intValue()
    } catch (Exception ignored) {
        return null
    }
}

private Double parseDoubleOrNull(def raw) {
    if (raw == null) return null
    if (raw instanceof Number) return ((Number) raw).doubleValue()
    String s = raw.toString().trim().replace(",", ".")
    if (!s) return null
    try {
        return new BigDecimal(s).doubleValue()
    } catch (Exception ignored) {
        return null
    }
}

// ============================================================================
// DEVICE POOL DISCOVERY & OPTIONAL EXCLUSION LIST
// ============================================================================

Boolean isDevicePoolConfigured() {
    return (settings?.devicePoolConfiguredFlag == true) || hasAnyPoolBatteryDevice()
}

Boolean hasAnyPoolBatteryDevice() {
    def list = settings?.allBatteryDevices
    return (list instanceof Collection) ? !list.isEmpty() : (list != null)
}

Set<String> getExcludedDeviceIdSet() {
    Set<String> out = new LinkedHashSet<String>()
    def exList = settings?.excludedBatteryDevices
    if (exList instanceof Collection) {
        for (def d : exList) {
            String id = d?.id?.toString()?.trim()
            if (id) out.add(id)
        }
    } else if (exList != null) {
        String id = exList?.id?.toString()?.trim()
        if (id) out.add(id)
    }
    return out
}

List<Object> getAllPoolBatteryDevicesSorted() {
    Map<String, Object> byId = new LinkedHashMap<String, Object>()
    def pool = settings?.allBatteryDevices
    if (pool instanceof Collection) {
        for (def d : pool) {
            String id = d?.id?.toString()?.trim()
            if (id && !byId.containsKey(id)) byId.put(id, d)
        }
    } else if (pool != null) {
        String id = pool?.id?.toString()?.trim()
        if (id) byId.put(id, pool)
    }
    List<Object> items = new ArrayList<Object>(byId.values())
    items.sort { a, b ->
        String na = nordicSortKey(a?.displayName ?: a?.label ?: a?.name ?: "")
        String nb = nordicSortKey(b?.displayName ?: b?.label ?: b?.name ?: "")
        int cmp = na <=> nb
        return (cmp != 0) ? cmp : ((a?.id?.toString() ?: "") <=> (b?.id?.toString() ?: ""))
    }
    return items
}

List<Object> getMonitoredBatteryDevicesSorted() {
    Set<String> excludedIds = getExcludedDeviceIdSet()
    boolean exclDisabled = isExcludeDisabledDevicesEnabled()
    if (excludedIds.isEmpty() && !exclDisabled) return getAllPoolBatteryDevicesSorted()
    return getAllPoolBatteryDevicesSorted().findAll { def d ->
        String id = d?.id?.toString()?.trim()
        if (!id || excludedIds.contains(id)) return false
        if (exclDisabled && isHubitatDeviceDisabled(d)) return false
        return true
    }
}

List<Object> getNotificationDeviceList() {
    List<Object> out = new ArrayList<Object>()
    def nd = settings?.notificationDevices
    if (nd instanceof Collection) {
        for (def d : nd) {
            if (d != null) out.add(d)
        }
    } else if (nd != null) {
        out.add(nd)
    }
    return out
}

void pruneOrphanedDeviceState() {
    Set<String> validPoolIds = new LinkedHashSet<String>()
    for (def d : getAllPoolBatteryDevicesSorted()) {
        String id = d?.id?.toString()?.trim()
        if (id) validPoolIds.add(id)
    }
    if (validPoolIds.isEmpty() && !isDevicePoolConfigured()) return

    if (state.deviceMeta instanceof Map) {
        Map metaMap = (Map) state.deviceMeta
        List<String> orphanMeta = metaMap.keySet().collect { it.toString() }.findAll { String k -> !validPoolIds.contains(k) }
        orphanMeta.each { String k -> metaMap.remove(k) }
        if (metaMap.size() > MAX_DEVICE_META_ENTRIES) {
            List<String> extra = new ArrayList<String>(metaMap.keySet().collect { it.toString() }).subList(MAX_DEVICE_META_ENTRIES, metaMap.size())
            extra.each { String k -> metaMap.remove(k) }
        }
    }
    if (state.criticalAlertedIds instanceof Map) {
        Set<String> excludedIds = getExcludedDeviceIdSet()
        boolean exclDisabled = isExcludeDisabledDevicesEnabled()
        Set<String> disabledPoolIds = new LinkedHashSet<String>()
        if (exclDisabled) {
            for (def d : getAllPoolBatteryDevicesSorted()) {
                String did = d?.id?.toString()?.trim()
                if (did && isHubitatDeviceDisabled(d)) disabledPoolIds.add(did)
            }
        }
        Map critMap = (Map) state.criticalAlertedIds
        List<String> orphanCrit = critMap.keySet().collect { it.toString() }.findAll { String k -> !validPoolIds.contains(k) || excludedIds.contains(k) || disabledPoolIds.contains(k) }
        orphanCrit.each { String k -> critMap.remove(k) }
        if (critMap.size() > MAX_DEVICE_META_ENTRIES) {
            List<String> extraCrit = new ArrayList<String>(critMap.keySet().collect { it.toString() }).subList(MAX_DEVICE_META_ENTRIES, critMap.size())
            extraCrit.each { String k -> critMap.remove(k) }
        }
    }
    if (state.prevCycleRates instanceof Map) {
        Map prevMap = (Map) state.prevCycleRates
        List<String> orphanPrev = prevMap.keySet().collect { it.toString() }.findAll { String k -> !validPoolIds.contains(k) }
        orphanPrev.each { String k -> prevMap.remove(k) }
        if (prevMap.size() > MAX_DEVICE_META_ENTRIES) {
            List<String> extraPrev = new ArrayList<String>(prevMap.keySet().collect { it.toString() }).subList(MAX_DEVICE_META_ENTRIES, prevMap.size())
            extraPrev.each { String k -> prevMap.remove(k) }
        }
    }
    if (state.lastReplacedInfo instanceof Map) {
        Map replMap = (Map) state.lastReplacedInfo
        List<String> orphanRepl = replMap.keySet().collect { it.toString() }.findAll { String k -> !validPoolIds.contains(k) }
        orphanRepl.each { String k -> replMap.remove(k) }
        if (replMap.size() > MAX_DEVICE_META_ENTRIES) {
            List<String> extraRepl = new ArrayList<String>(replMap.keySet().collect { it.toString() }).subList(MAX_DEVICE_META_ENTRIES, replMap.size())
            extraRepl.each { String k -> replMap.remove(k) }
        }
    }
}

Boolean isBatteryReplacementJump(long prevVal, long newVal) {
    long delta = newVal - prevVal
    long stdJump = (long) getReplacementJumpPct()
    long lowJump = (long) getLowLevelReplacementJumpPct()
    if (delta >= stdJump) return true
    if (prevVal <= 15L && delta >= lowJump) return true
    return false
}

Boolean isTwoStepBatteryReplacementJump(long prev2Val, long newVal) {
    long delta2 = newVal - prev2Val
    long stdJump2 = Math.min(85L, (long) getReplacementJumpPct() + 5L)
    long lowJump2 = Math.min(60L, (long) getLowLevelReplacementJumpPct() + 2L)
    if (delta2 >= stdJump2) return true
    if (prev2Val <= 15L && delta2 >= lowJump2) return true
    return false
}

List<List<Long>> extractBatterySwapsFromSeries(List<List<Long>> rawPts, Integer currentPct, long nowSec) {
    List<List<Long>> swaps = new ArrayList<List<Long>>()
    int rawSz = (rawPts != null) ? rawPts.size() : 0
    if (rawSz == 0) return swaps

    List<List<Long>> work = new ArrayList<List<Long>>(rawSz + 1)
    for (int i = 0; i < rawSz; i++) {
        List<Long> p = rawPts.get(i)
        if (p != null && p.size() >= 2) {
            long ep = (p[0] as Number).longValue()
            if (ep <= nowSec + 120L) {
                work.add([ep, Math.max(0L, Math.min(100L, (p[1] as Number).longValue()))])
            }
        }
    }
    if (currentPct != null && !work.isEmpty()) {
        long curClamped = (long) Math.max(0, Math.min(100, currentPct))
        List<Long> tail = work.get(work.size() - 1)
        if ((nowSec - (tail[0] as Long)) > 60L || (tail[1] as Long) != curClamped) {
            work.add([nowSec, curClamped])
        }
    }

    int wSz = work.size()
    for (int i = 1; i < wSz; i++) {
        long ep = (work.get(i)[0] as Long)
        long val = (work.get(i)[1] as Long)
        long prevEp = (work.get(i - 1)[0] as Long)
        long prevVal = (work.get(i - 1)[1] as Long)

        if (!swaps.isEmpty()) {
            List<Long> lastSwap = swaps.get(swaps.size() - 1)
            long lastSwapEp = (lastSwap[0] as Long)
            long lastSwapTo = (lastSwap[2] as Long)
            if ((ep - lastSwapEp) >= 0L && (ep - lastSwapEp) <= 21600L && val > lastSwapTo) {
                lastSwap.set(2, val)
                continue
            }
        }

        boolean matched1 = isBatteryReplacementJump(prevVal, val)
        long fromVal = prevVal
        boolean matched2 = false
        if (!matched1 && i >= 2) {
            long prev2Ep = (work.get(i - 2)[0] as Long)
            long prev2Val = (work.get(i - 2)[1] as Long)
            boolean prevWasAlreadySwap = (!swaps.isEmpty() && Math.abs((swaps.get(swaps.size() - 1)[0] as Long) - prevEp) <= 3600L)
            if (!prevWasAlreadySwap && (ep - prev2Ep) <= 129600L && val > prevVal && prevVal >= prev2Val && isTwoStepBatteryReplacementJump(prev2Val, val)) {
                matched2 = true
                fromVal = prev2Val
            }
        }

        if (matched1 || matched2) {
            swaps.add([ep, fromVal, val])
        }
    }

    if (swaps.size() > MAX_SWAP_EVENTS_PER_DEVICE) {
        return new ArrayList<List<Long>>(swaps.subList(swaps.size() - MAX_SWAP_EVENTS_PER_DEVICE, swaps.size()))
    }
    return swaps
}

// ============================================================================
// CONFIGURABLE MESSAGE TEMPLATES (STATUS ICONS + VARIABLES FOR SUMMARY & ALERT)
// ============================================================================

Map<String, String> getStatusIconMap() {
    return [
        critical: "\uD83D\uDD34",
        low     : "\uD83D\uDFE1",
        stale   : "\uD83D\uDFE0",
        ok      : "\uD83D\uDFE2",
        siren   : "\uD83D\uDEA8",
        lowBat  : "\uD83E\uDEAB",
        fullBat : "\uD83D\uDD0B",
        cart    : "\uD83D\uDED2"
    ]
}

Map<String, String> getDefaultMessageTemplates() {
    Map<String, String> ic = getStatusIconMap()
    String sumBody = FEATURE_SHOW_BATTERY_TYPE
        ? "{attention_list}\n${ic.cart} To replace: {replace_list}"
        : "{attention_list}"
    String alBody = FEATURE_SHOW_BATTERY_TYPE
        ? "Room: {room}\nBattery: {battery}% (Critical <= {critical_threshold}%)\nBattery type: {battery_type}"
        : "Room: {room}\nBattery: {battery}% (Critical <= {critical_threshold}%)\nLast activity: {last_activity}"
    return [
        summaryTitle: "{status_icon} Hub Battery Monitor ({attention_count} attention)",
        summaryBody : sumBody,
        alertTitle  : "${ic.siren} {critical_icon} Critical Battery: {device_name} ({battery}%)",
        alertBody   : alBody
    ]
}

Map<String, String> getEffectiveMessageTemplates() {
    Map<String, String> defs = getDefaultMessageTemplates()
    Map stored = (state?.messageTemplates instanceof Map) ? (Map) state.messageTemplates : [:]
    String sTitle = (stored.containsKey("summaryTitle") && stored.summaryTitle != null) ? sanitizeTemplateField(stored.summaryTitle, 300) : defs.summaryTitle
    String sBody  = (stored.containsKey("summaryBody") && stored.summaryBody != null) ? sanitizeTemplateField(stored.summaryBody, 2000) : defs.summaryBody
    String aTitle = (stored.containsKey("alertTitle") && stored.alertTitle != null) ? sanitizeTemplateField(stored.alertTitle, 300) : defs.alertTitle
    String aBody  = (stored.containsKey("alertBody") && stored.alertBody != null) ? sanitizeTemplateField(stored.alertBody, 2000) : defs.alertBody

    if (!FEATURE_SHOW_BATTERY_TYPE) {
        if (sBody.contains("{replace_list}") || sBody.contains("{replace_count}")) sBody = defs.summaryBody
        if (aBody.contains("{battery_type}")) aBody = defs.alertBody
    }
    return [
        summaryTitle: sTitle,
        summaryBody : sBody,
        alertTitle  : aTitle,
        alertBody   : aBody
    ]
}

private String sanitizeTemplateField(def raw, int maxLen) {
    if (raw == null) return ""
    String s = raw.toString().replace("\r\n", "\n").replace("\r", "\n")
    return (s.length() > maxLen) ? s.substring(0, maxLen) : s
}

Map saveMessageTemplatesPayload(Map body) {
    Map<String, String> cur = getEffectiveMessageTemplates()
    if (body?.containsKey("summaryTitle")) cur.summaryTitle = sanitizeTemplateField(body.summaryTitle, 300)
    if (body?.containsKey("summaryBody"))  cur.summaryBody  = sanitizeTemplateField(body.summaryBody, 2000)
    if (body?.containsKey("alertTitle"))   cur.alertTitle   = sanitizeTemplateField(body.alertTitle, 300)
    if (body?.containsKey("alertBody"))    cur.alertBody    = sanitizeTemplateField(body.alertBody, 2000)
    state.messageTemplates = cur
    debugLog("Saved notification message templates.")
    return [ok: true, templates: cur]
}

String renderTemplateTokens(String templateStr, Map<String, String> vars) {
    if (!templateStr) return ""
    String out = templateStr
    if (vars) {
        for (Map.Entry<String, String> entry : vars.entrySet()) {
            String k = entry.key
            String v = (entry.value != null) ? entry.value.toString() : ""
            out = out.replace("{" + k + "}", v).replace("%" + k + "%", v)
        }
    }
    return out
}

String composeTitleAndBodyMessage(String titleTpl, String bodyTpl, Map<String, String> vars) {
    String t = renderTemplateTokens(titleTpl, vars).trim()
    String b = renderTemplateTokens(bodyTpl, vars).trim()
    String combined
    if (t && b) {
        combined = t + "\n" + b
    } else if (t) {
        combined = t
    } else if (b) {
        combined = b
    } else {
        combined = "Hub Battery Monitor notification"
    }
    return MULTI_NEWLINE_PATTERN.matcher(combined).replaceAll("\n\n").trim()
}

private String formatSummaryDeviceBullet(String icon, Map row, boolean showActivityInsteadOfPct = false) {
    String roomPart = row.room ? " (${row.room})" : ""
    String valPart = showActivityInsteadOfPct
        ? ((row.isOffline == true) ? "Offline (${row.lastActivityRel ?: 'No activity'})" : (row.lastActivityRel ?: "No activity").toString())
        : ((row.batteryPct != null) ? "${row.batteryPct}%" : "No report")
    String typePart = (FEATURE_SHOW_BATTERY_TYPE && row.batteryType) ? " [${row.batteryType}]" : ""
    return "${icon} ${row.name}${roomPart}: ${valPart}${typePart}"
}

Map<String, String> buildSummaryTemplateContext(Map snap) {
    Map<String, String> ic = getStatusIconMap()
    List<Map> devices = (List<Map>) (snap?.devices ?: [])
    boolean incStale = isIncludeStaleInSummary()

    List<Map> criticalList = devices.findAll { it.isCritical == true }
    List<Map> lowList = devices.findAll { it.isLow == true }
    List<Map> staleOnlyList = incStale ? devices.findAll { it.isStale == true && it.isCritical != true && it.isLow != true } : []
    List<Map> allStaleList = devices.findAll { it.isStale == true }

    int critCnt = criticalList.size()
    int lowCnt = lowList.size()
    int staleCnt = incStale ? allStaleList.size() : 0
    int totalFlagged = critCnt + lowCnt + staleOnlyList.size()
    int okCnt = (snap?.counts?.ok instanceof Number) ? ((Number) snap.counts.ok).intValue() : 0

    String overallIcon = (critCnt > 0) ? ic.critical : ((lowCnt > 0) ? ic.low : ((staleOnlyList.size() > 0) ? ic.stale : ic.ok))

    String critLines = criticalList.isEmpty() ? "None" : criticalList.collect { formatSummaryDeviceBullet(ic.critical, it, false) }.join("\n")
    String lowLines = lowList.isEmpty() ? "None" : lowList.collect { formatSummaryDeviceBullet(ic.low, it, false) }.join("\n")
    String staleLines = staleOnlyList.isEmpty() ? "None" : staleOnlyList.collect { formatSummaryDeviceBullet(ic.stale, it, true) }.join("\n")

    List<String> attBullets = new ArrayList<String>()
    criticalList.each { attBullets.add(formatSummaryDeviceBullet(ic.critical, it, false)) }
    lowList.each { attBullets.add(formatSummaryDeviceBullet(ic.low, it, false)) }
    staleOnlyList.each { attBullets.add(formatSummaryDeviceBullet(ic.stale, it, true)) }
    String attentionLines = attBullets.isEmpty()
        ? "${ic.ok} All ${devices.size()} monitored battery devices are healthy"
        : attBullets.join("\n")

    List<Map> rollup = (List<Map>) (snap?.replacementRollup ?: [])
    String replaceTxt = (FEATURE_SHOW_BATTERY_TYPE && rollup && !rollup.isEmpty())
        ? rollup.collect { "${it.count}x ${it.type}" }.join(", ")
        : "None"

    TimeZone tz = location?.timeZone ?: TimeZone.getDefault()
    Date nowDate = new Date()

    Map<String, String> ctx = [
        attention_count   : totalFlagged.toString(),
        attention_list    : attentionLines,
        critical_count    : critCnt.toString(),
        critical_icon     : ic.critical,
        critical_list     : critLines,
        critical_threshold: (snap?.criticalThresholdPct ?: getCriticalThresholdPct()).toString(),
        date              : nowDate.format("yyyy-MM-dd", tz),
        healthy_count     : okCnt.toString(),
        low_count         : lowCnt.toString(),
        low_icon          : ic.low,
        low_list          : lowLines,
        low_threshold     : (snap?.lowThresholdPct ?: getLowThresholdPct()).toString(),
        ok_icon           : ic.ok,
        stale_count       : staleCnt.toString(),
        stale_hours       : (snap?.staleHours ?: getStaleThresholdHours()).toString(),
        stale_icon        : ic.stale,
        stale_list        : staleLines,
        status_icon       : overallIcon,
        time              : nowDate.format("HH:mm", tz),
        total_count       : devices.size().toString()
    ]
    if (FEATURE_SHOW_BATTERY_TYPE) {
        ctx.replace_count = (snap?.totalCellsNeeded ?: 0).toString()
        ctx.replace_list = replaceTxt
    }
    return ctx
}

Map<String, String> buildAlertTemplateContext(String devLabel, String roomName, Integer pct, Map meta, String driverName, String lastActRel) {
    Map<String, String> ic = getStatusIconMap()
    Integer critThr = getCriticalThresholdPct()
    Integer lowThr = getLowThresholdPct()
    String bType = (meta?.type ?: "").toString().trim()
    String stIcon = (pct != null && pct <= critThr) ? ic.critical : ((pct != null && pct <= lowThr) ? ic.low : ic.ok)

    TimeZone tz = location?.timeZone ?: TimeZone.getDefault()
    Date nowDate = new Date()

    Map<String, String> ctx = [
        battery           : (pct != null ? pct.toString() : "0"),
        critical_icon     : ic.critical,
        critical_threshold: critThr.toString(),
        date              : nowDate.format("yyyy-MM-dd", tz),
        device_name       : (devLabel ?: "Unknown Device"),
        driver            : (driverName ?: "Unknown"),
        last_activity     : (lastActRel ?: "Just now"),
        low_icon          : ic.low,
        low_threshold     : lowThr.toString(),
        ok_icon           : ic.ok,
        room              : (roomName ?: "Unassigned"),
        stale_icon        : ic.stale,
        status_icon       : stIcon,
        time              : nowDate.format("HH:mm", tz)
    ]
    if (FEATURE_SHOW_BATTERY_TYPE) {
        ctx.battery_type = (bType ?: "Unassigned")
    }
    return ctx
}

// ============================================================================
// SUBSCRIPTIONS, REAL-TIME CRITICAL ALERTS & SCHEDULED SUMMARIES
// ============================================================================

void configureSubscriptionsAndSchedules() {
    unsubscribe()
    unschedule("scheduledSummaryHandler")
    unschedule("dailyHistoryCheckpointHandler")

    List<Object> monitored = getMonitoredBatteryDevicesSorted()
    if (!monitored.isEmpty()) {
        subscribe(monitored, "battery", "batteryEventHandler")
        debugLog("Subscribed to real-time battery events across ${monitored.size()} monitored device(s) for history & alerts.")
    }

    schedule("0 17 3 * * ? *", "dailyHistoryCheckpointHandler")

    if (isScheduledSummaryEnabled()) {
        String hhmm = getSummaryHourSetting()
        String[] parts = hhmm.split(":")
        int hr = Integer.parseInt(parts[0])
        int mn = Integer.parseInt(parts[1])
        String freq = getSummaryFrequencySetting()
        String cronExpr
        if (freq == "every2days") {
            cronExpr = "0 ${mn} ${hr} 1/2 * ? *"
        } else if (freq == "weekly") {
            cronExpr = "0 ${mn} ${hr} ? * MON *"
        } else {
            cronExpr = "0 ${mn} ${hr} * * ? *"
        }
        schedule(cronExpr, "scheduledSummaryHandler")
        debugLog("Scheduled battery summary (${freq} at ${hhmm}) via cron '${cronExpr}'.")
    }
    state.lastRuntimeSyncSig = buildRuntimeScheduleSyncSignature()
}

String buildRuntimeScheduleSyncSignature() {
    List<String> monIds = getMonitoredBatteryDevicesSorted().collect { it?.id?.toString()?.trim() ?: "" }.findAll { it }
    return "${APP_VERSION}|${isScheduledSummaryEnabled()}|${getSummaryFrequencySetting()}|${getSummaryHourSetting()}|${isDebugEnabled()}|${getHistoryRetentionDays()}|${monIds.join(',')}"
}

void ensureRuntimeSchedulesAndSubscriptionsSynced() {
    String wantSig = buildRuntimeScheduleSyncSignature()
    if (state?.lastRuntimeSyncSig == wantSig) return
    syncTrendRateThresholdSettings()
    unschedule("logsOff")
    state?.remove("lastSyncedDrainingBoundary")
    try { app.removeSetting("stableMaxRatePerWeek") } catch (Exception ignored) {}
    if (isDebugEnabled()) {
        runIn(1800, "logsOff")
    }
    configureSubscriptionsAndSchedules()
    pruneOrphanedDeviceState()
    pruneBatteryHistoryToRetention(true)
    if (!state.initialHistoryBackfillDone && !getAllPoolBatteryDevicesSorted().isEmpty()) {
        runIn(2, "runInitialHistoryBackfillAsync", [overwrite: true])
    }
    state.lastRuntimeSyncSig = buildRuntimeScheduleSyncSignature()
    infoLog("Synchronized runtime subscriptions and schedules (${isScheduledSummaryEnabled() ? ('summary ' + getSummaryFrequencySetting() + ' at ' + getSummaryHourSetting()) : 'scheduled summary off'}).")
}

String formatDeviceLogRef(def dev, def fallbackId = null, String fallbackName = null) {
    String nm = (dev?.displayName ?: dev?.label ?: dev?.name ?: fallbackName ?: "Battery device").toString().trim()
    String id = (dev?.id ?: fallbackId ?: "").toString().trim()
    return id ? "'${nm}' (#${id})" : "'${nm}'"
}

void batteryEventHandler(def evt) {
    try {
        String devId = evt?.deviceId?.toString()?.trim()
        if (!devId) return
        if (getExcludedDeviceIdSet().contains(devId)) return
        if (isExcludeDisabledDevicesEnabled()) {
            def checkDev = evt?.device ?: getAllPoolBatteryDevicesSorted().find { it?.id?.toString() == devId }
            if (isHubitatDeviceDisabled(checkDev)) return
        }

        Integer pct = parseIntOrNull(evt?.value)
        if (pct == null) return
        pct = Math.max(0, Math.min(100, pct))

        long evtMs = (evt?.date instanceof Date) ? ((Date) evt.date).getTime() : now()
        recordBatteryHistoryPoint(devId, pct, evtMs, true)

        Integer critThr = getCriticalThresholdPct()
        Map alertedMap = (state.criticalAlertedIds instanceof Map) ? (Map) state.criticalAlertedIds : [:]
        boolean needsCritHandling = (pct <= critThr)
        boolean needsRecoveryClear = (!needsCritHandling && pct > Math.min(99, critThr + 2) && alertedMap.containsKey(devId))
        if (!needsCritHandling && !needsRecoveryClear) return

        def devObj = evt?.device ?: getMonitoredBatteryDevicesSorted().find { it?.id?.toString() == devId }
        String devLabel = (devObj?.displayName ?: evt?.displayName ?: "Battery device").toString().trim()
        String devLogRef = formatDeviceLogRef(devObj, devId, devLabel)

        if (pct <= critThr) {
            if (!isImmediateCriticalEnabled()) return
            if (alertedMap.containsKey(devId)) {
                debugLog("Critical battery event for ${devLogRef} (${pct}%) suppressed (already alerted during current dip).")
                return
            }
            alertedMap.put(devId, now())
            state.criticalAlertedIds = alertedMap

            List<Object> notifyDevs = getNotificationDeviceList()
            if (notifyDevs.isEmpty()) {
                warnLog("${devLogRef} dropped to critical battery (${pct}%), but no Notification Devices are selected.")
                return
            }

            String roomName = ""
            try { roomName = (devObj?.getRoomName() ?: "").toString().trim() } catch (Exception ignored) {}
            String driverName = ""
            try { driverName = (devObj?.getTypeName() ?: "").toString().trim() } catch (Exception ignored) {}
            String lastActRel = "Just now"
            try {
                Map actInfo = resolveDeviceActivityAndHealth(devObj)
                if (actInfo.lastActivityMs instanceof Number) {
                    lastActRel = formatRelativeDuration(now() - ((Number) actInfo.lastActivityMs).longValue())
                }
            } catch (Exception ignored) {}
            Map meta = getDeviceMetaEntry(devId)

            Map<String, String> tpls = getEffectiveMessageTemplates()
            Map<String, String> ctx = buildAlertTemplateContext(devLabel, roomName, pct, meta, driverName, lastActRel)
            String finalAlertMsg = composeTitleAndBodyMessage(tpls.alertTitle, tpls.alertBody, ctx)

            dispatchPushMessage(finalAlertMsg)
            state.lastAlertSentAt = now()
            infoLog("Sent immediate critical battery alert for ${devLogRef} (${pct}%).")
        } else if (pct > Math.min(99, critThr + 2)) {
            if (alertedMap.containsKey(devId)) {
                alertedMap.remove(devId)
                state.criticalAlertedIds = alertedMap
                debugLog("Cleared critical alert latch for ${devLogRef} (recovered to ${pct}%).")
            }
        }
    } catch (Exception e) {
        errorLog("batteryEventHandler failed: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
    }
}

void scheduledSummaryHandler() {
    if (!isScheduledSummaryEnabled()) return
    sendSummaryNotificationNow(false)
}

Map sendSummaryNotificationNow(Boolean isManualTrigger = false) {
    List<Object> notifyDevs = getNotificationDeviceList()
    if (notifyDevs.isEmpty()) {
        String err = "No Notification Devices are configured in Settings."
        if (!isManualTrigger) warnLog("Scheduled summary skipped: ${err}")
        return [ok: false, sent: false, error: err]
    }

    Map snap = evaluateAllMonitoredDevices(false)
    List<Map> devices = (List<Map>) snap.devices
    boolean incStale = isIncludeStaleInSummary()

    List<Map> criticalList = devices.findAll { it.isCritical == true }
    List<Map> lowList = devices.findAll { it.isLow == true }
    List<Map> staleOnlyList = incStale ? devices.findAll { it.isStale == true && it.isCritical != true && it.isLow != true } : []

    int totalFlagged = criticalList.size() + lowList.size() + staleOnlyList.size()
    if (totalFlagged == 0 && !isManualTrigger && isSkipSummaryWhenAllHealthy()) {
        debugLog("Scheduled summary skipped: all ${devices.size()} monitored battery devices are healthy.")
        return [ok: true, sent: false, message: "All monitored devices are healthy."]
    }

    Map<String, String> tpls = getEffectiveMessageTemplates()
    Map<String, String> ctx = buildSummaryTemplateContext(snap)
    String finalMsg = composeTitleAndBodyMessage(tpls.summaryTitle, tpls.summaryBody, ctx)

    dispatchPushMessage(finalMsg)
    state.lastSummarySentAt = now()
    infoLog("Sent battery summary notification (${totalFlagged} flagged device(s)) to ${notifyDevs.size()} notification device(s).")
    return [ok: true, sent: true, flaggedCount: totalFlagged, lastSummarySentAt: state.lastSummarySentAt, message: finalMsg]
}

Map sendTestCriticalAlertNow() {
    List<Object> notifyDevs = getNotificationDeviceList()
    if (notifyDevs.isEmpty()) {
        return [ok: false, sent: false, error: "No Notification Devices are configured in Settings."]
    }
    Map snap = evaluateAllMonitoredDevices(false)
    List<Map> rows = (List<Map>) (snap?.devices ?: [])
    Map sample = null
    if (!rows.isEmpty()) {
        List<Map> withPct = rows.findAll { it.batteryPct != null }
        if (!withPct.isEmpty()) {
            sample = withPct.min { (it.batteryPct as Integer) }
        } else {
            sample = rows[0]
        }
    }
    String dName = sample ? (sample.name ?: "Sample Sensor").toString() : "Sample Sensor"
    String rName = sample ? (sample.room ?: "Unassigned").toString() : "Living Room"
    Integer pct = (sample && sample.batteryPct != null) ? (sample.batteryPct as Integer) : getCriticalThresholdPct()
    Map meta = [type: (sample?.batteryType ?: "CR2032")]
    String drv = sample ? (sample.driver ?: "Generic Zigbee Sensor").toString() : "Generic Zigbee Sensor"
    String act = sample ? (sample.lastActivityRel ?: "Just now").toString() : "Just now"

    Map<String, String> tpls = getEffectiveMessageTemplates()
    Map<String, String> ctx = buildAlertTemplateContext(dName, rName, pct, meta, drv, act)
    String finalAlertMsg = composeTitleAndBodyMessage(tpls.alertTitle, tpls.alertBody, ctx)

    dispatchPushMessage(finalAlertMsg)
    state.lastAlertSentAt = now()
    String sampleLogRef = (sample?.id != null && sample.id.toString().trim()) ? "'${dName}' (#${sample.id})" : "'${dName}'"
    infoLog("Sent test critical battery alert using sample device ${sampleLogRef} (${pct}%).")
    return [ok: true, sent: true, message: finalAlertMsg]
}

private void dispatchPushMessage(String messageText) {
    List<Object> notifyDevs = getNotificationDeviceList()
    for (def nd : notifyDevs) {
        try {
            nd.deviceNotification(messageText)
        } catch (Exception e) {
            warnLog("Failed sending notification to ${formatDeviceLogRef(nd, nd?.id, 'Notification device')}: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
        }
    }
}

// ============================================================================
// BATTERY METADATA STORAGE & SNAPSHOT EVALUATION
// ============================================================================

Map getDeviceMetaEntry(String devId) {
    if (!devId || !(state.deviceMeta instanceof Map)) return [type: "", deviceType: ""]
    def raw = ((Map) state.deviceMeta).get(devId)
    if (!(raw instanceof Map)) return [type: "", deviceType: ""]
    String t = (raw.type ?: "").toString().trim()
    String dt = (raw.deviceType ?: "").toString().trim()
    return [type: t, deviceType: dt]
}

String detectDefaultDeviceType(def dev) {
    if (dev == null) return "Other"
    Set<String> caps = new HashSet<String>()
    try {
        (dev.getCapabilities() ?: []).each { def c ->
            String cn = (c?.name ?: "").toString().trim().toLowerCase()
            if (cn) caps.add(cn)
        }
    } catch (Exception ignored) {}

    if (caps.contains("smokedetector")) return "Smoke Sensor"
    if (caps.contains("carbonmonoxidedetector")) return "Carbon Monoxide Sensor"
    if (caps.contains("watersensor")) return "Water Leak Sensor"
    if (caps.contains("lock")) return "Lock"
    if (caps.contains("garagedoorcontrol") || caps.contains("doorcontrol")) return "Garage Door"
    if (caps.contains("valve")) return "Valve"
    if (caps.contains("windowshade")) return "Shade / Blind"
    if (caps.contains("thermostat") || caps.contains("thermostatheatingsetpoint") || caps.contains("thermostatcoolingsetpoint")) return "Thermostat"
    if (caps.contains("alarm") || caps.contains("chime")) return "Siren / Chime"
    if (caps.contains("contactsensor")) return "Contact Sensor"
    if (caps.contains("motionsensor")) return "Motion Sensor"
    if (caps.contains("pushablebutton") || caps.contains("holdablebutton") || caps.contains("doubletapablebutton") || caps.contains("releasablebutton")) return "Button / Remote"
    if (caps.contains("presencesensor")) return "Presence Sensor"
    if (caps.contains("accelerationsensor") || caps.contains("shocksensor")) return "Vibration / Tilt Sensor"
    if (caps.contains("colortemperature") || caps.contains("colorcontrol") || caps.contains("light") || (caps.contains("switchlevel") && !caps.contains("fancontrol"))) return "Light"
    if (caps.contains("fancontrol")) return "Fan"
    if (caps.contains("switch") || caps.contains("outlet")) return "Switch / Outlet"
    if (caps.contains("carbondioxidemeasurement") || caps.contains("airquality")) return "Air Quality Sensor"
    if (caps.contains("soundsensor")) return "Sound / Glass Break Sensor"
    if (caps.contains("temperaturemeasurement") || caps.contains("relativehumiditymeasurement")) return "Temperature Sensor"
    if (caps.contains("illuminancemeasurement")) return "Illuminance Sensor"
    return "Other"
}

String lookupDeviceTypeIcon(String typeLabel) {
    String needle = (typeLabel ?: "").toString().trim()
    Map found = DEVICE_TYPE_CATALOG.find { Map m -> (m.label ?: "").toString().equalsIgnoreCase(needle) }
    return (found?.icon ?: "fa-microchip").toString()
}

Map saveDeviceBatteryMetadata(Map body) {
    String devId = (body?.deviceId ?: "").toString().trim()
    if (!devId || !SAFE_ID_TOKEN_PATTERN.matcher(devId).matches()) {
        return [ok: false, error: "Invalid deviceId"]
    }
    def foundDev = getAllPoolBatteryDevicesSorted().find { it?.id?.toString() == devId }
    if (!foundDev) {
        return [ok: false, error: "Selected device is not in the battery device pool"]
    }

    Map existing = getDeviceMetaEntry(devId)
    String bType = (body != null && body.containsKey("batteryType"))
        ? (body.batteryType != null ? body.batteryType.toString().trim() : "")
        : (existing.type ?: "")
    if (bType.length() > 28 || !SAFE_BATTERY_TYPE_PATTERN.matcher(bType).matches()) {
        return [ok: false, error: "Invalid batteryType value"]
    }

    String autoDevType = detectDefaultDeviceType(foundDev)

    Map metaMap = (state.deviceMeta instanceof Map) ? new LinkedHashMap((Map) state.deviceMeta) : new LinkedHashMap()
    if (!bType) {
        metaMap.remove(devId)
    } else {
        if (!metaMap.containsKey(devId) && metaMap.size() >= MAX_DEVICE_META_ENTRIES) {
            return [ok: false, error: "Metadata storage limit reached"]
        }
        Map entry = new LinkedHashMap()
        entry.put("type", bType)
        metaMap.put(devId, entry)
    }
    state.deviceMeta = metaMap
    debugLog("Saved battery metadata for ${formatDeviceLogRef(foundDev, devId)}: autoDeviceType='${autoDevType}', batteryType='${bType ?: 'Unassigned'}'")

    Map snap = evaluateAllMonitoredDevices(false)
    return [
        ok                 : true,
        deviceId           : devId,
        batteryType        : bType,
        deviceType         : autoDevType,
        autoDeviceType     : autoDevType,
        hasCustomDeviceType: false,
        deviceTypeIcon     : lookupDeviceTypeIcon(autoDevType),
        counts             : snap.counts,
        replacementRollup  : snap.replacementRollup,
        totalCellsNeeded   : snap.totalCellsNeeded,
        untypedNeedCount   : snap.untypedNeedCount
    ]
}

String formatRelativeDuration(long ageMs) {
    if (ageMs < 0L) ageMs = 0L
    double minsExact = (double) ageMs / 60000.0d
    long mins = Math.max(1L, (long) Math.round(minsExact))
    if (mins < 60L) {
        return "${mins} ${mins == 1L ? 'minute' : 'minutes'} ago"
    }
    double hrsExact = (double) ageMs / 3600000.0d
    long hrs = Math.max(1L, (long) Math.round(hrsExact))
    if (hrs < 24L) {
        return "${hrs} ${hrs == 1L ? 'hour' : 'hours'} ago"
    }
    double daysExact = hrsExact / 24.0d
    long days = Math.max(1L, (long) Math.round(daysExact))
    if (days < 7L) {
        return "${days} ${days == 1L ? 'day' : 'days'} ago"
    }
    if (daysExact < 30.4375d) {
        long wks = Math.max(1L, (long) Math.round(daysExact / 7.0d))
        if (wks < 5L) {
            return "${wks} ${wks == 1L ? 'week' : 'weeks'} ago"
        }
    }
    if (daysExact < 365.25d) {
        long mos = Math.max(1L, (long) Math.round(daysExact / 30.4375d))
        if (mos < 12L) {
            return "${mos} ${mos == 1L ? 'month' : 'months'} ago"
        }
    }
    long yrs = Math.max(1L, (long) Math.round(daysExact / 365.25d))
    return "${yrs} ${yrs == 1L ? 'year' : 'years'} ago"
}

Map resolveDeviceActivityAndHealth(def dev) {
    boolean isDriverOffline = false
    boolean hasLastBatteryAttr = false
    Date maxPhysicalAttrDate = null
    Date rawLastAct = null

    try {
        String hsVal = (dev?.currentValue("healthStatus") ?: "").toString().trim().toLowerCase()
        isDriverOffline = (hsVal == "offline")
    } catch (Exception ignored) {}

    try {
        def curStates = dev?.getCurrentStates()
        if (curStates instanceof Collection) {
            for (def st : curStates) {
                String aName = (st?.getName() ?: "").toString().trim().toLowerCase()
                if (!aName) continue
                if (aName == "lastbattery") hasLastBatteryAttr = true
                if (SYNTHETIC_DRIVER_ATTRS.contains(aName)) continue
                Date stDt = st?.getDate()
                if (stDt != null && (maxPhysicalAttrDate == null || stDt.after(maxPhysicalAttrDate))) {
                    maxPhysicalAttrDate = stDt
                }
            }
        }
    } catch (Exception ignored) {}

    try {
        rawLastAct = dev?.getLastActivity()
    } catch (Exception ignored) {}

    Date effectiveDate = ((hasLastBatteryAttr || isDriverOffline) && maxPhysicalAttrDate != null)
        ? maxPhysicalAttrDate
        : (rawLastAct ?: maxPhysicalAttrDate)

    return [
        isDriverOffline: isDriverOffline,
        effectiveDate  : effectiveDate,
        lastActivityMs : (effectiveDate != null) ? effectiveDate.getTime() : null
    ]
}

Map evaluateAllMonitoredDevices(Boolean includeTrendsAndSparklines = true) {
    Integer lowThr = getLowThresholdPct()
    Integer critThr = getCriticalThresholdPct()
    Integer staleHrs = getStaleThresholdHours()
    double fastRateWk = getFastDrainRatePerWeek()
    double drainRateWk = getDrainingRatePerWeek()
    int replBadgeDays = getReplacementBadgeDays()
    int replJumpPct = getReplacementJumpPct()
    int lowReplJumpPct = getLowLevelReplacementJumpPct()
    int collectMinDays = getCollectingMinDays()
    long staleLimitMs = (long) staleHrs * 3600000L
    long nowMs = now()
    long nowEpochSec = nowMs.intdiv(1000L)
    long hourBucket = nowEpochSec.intdiv(3600L)
    TimeZone tz = location?.timeZone ?: TimeZone.getDefault()

    List<Object> allPool = getAllPoolBatteryDevicesSorted()
    Map<String, Integer> poolNameCounts = new HashMap<String, Integer>()
    for (def pd : allPool) {
        String pName = (pd?.displayName ?: pd?.label ?: pd?.name ?: "Unnamed Battery Device").toString().trim().toLowerCase()
        poolNameCounts.put(pName, (poolNameCounts.get(pName) ?: 0) + 1)
    }
    Set<String> manualExcludedIds = getExcludedDeviceIdSet()
    boolean exclDisabled = isExcludeDisabledDevicesEnabled()
    int manualPoolExcludedCnt = 0
    int disabledOnlyExcludedCnt = 0
    List<Object> monitored = new ArrayList<Object>(allPool.size())
    for (def d : allPool) {
        String did = d?.id?.toString()?.trim()
        if (!did) continue
        if (manualExcludedIds.contains(did)) {
            manualPoolExcludedCnt++
            continue
        }
        if (exclDisabled && isHubitatDeviceDisabled(d)) {
            disabledOnlyExcludedCnt++
            continue
        }
        monitored.add(d)
    }
    int totalExcludedCnt = manualPoolExcludedCnt + disabledOnlyExcludedCnt
    Map historyStore = includeTrendsAndSparklines ? ensureBatteryHistoryInitialized(monitored) : getOrLoadHistoryCacheMap()
    Map<String, List> historySeriesMap = (historyStore?.series instanceof Map) ? (Map<String, List>) historyStore.series : [:]
    if (!(historyStore?.trendMemo instanceof Map)) historyStore.trendMemo = new LinkedHashMap<String, Map>()
    Map<String, Map> trendMemoMap = (Map<String, Map>) historyStore.trendMemo
    if (trendMemoMap.size() > MAX_DEVICE_META_ENTRIES) trendMemoMap.clear()
    long sparkCutoffSec = nowEpochSec - (30L * 86400L)
    Set<String> roomSet = new LinkedHashSet<String>()
    Map<String, Integer> rollupByType = new LinkedHashMap<String, Integer>()

    int okCnt = 0
    int lowCnt = 0
    int critCnt = 0
    int staleCnt = 0
    int attentionCnt = 0
    int unknownCnt = 0
    int replacedCnt = 0
    int untypedNeedCnt = 0
    long replacementWindowMs = (long) replBadgeDays * 86400000L
    Map storedReplacedMap = (state?.lastReplacedInfo instanceof Map) ? (Map) state.lastReplacedInfo : [:]

    List<Map> rows = new ArrayList<Map>(monitored.size())
    for (def dev : monitored) {
        String id = dev?.id?.toString()?.trim()
        if (!id) continue

        String rawName = (dev?.displayName ?: dev?.label ?: dev?.name ?: "Unnamed Battery Device").toString().trim()
        boolean isDupName = ((poolNameCounts.get(rawName.toLowerCase()) ?: 0) > 1) && !rawName.contains("(#${id})")
        String name = isDupName ? "${rawName} (#${id})" : rawName
        String room = ""
        try { room = (dev?.getRoomName() ?: "").toString().trim() } catch (Exception ignored) {}
        if (room) roomSet.add(room)

        String driverName = ""
        try { driverName = (dev?.getTypeName() ?: "").toString().trim() } catch (Exception ignored) {}

        Integer pct = null
        try {
            pct = parseIntOrNull(dev.currentValue("battery"))
            if (pct != null) pct = Math.max(0, Math.min(100, pct))
        } catch (Exception ignored) {}

        Map actInfo = resolveDeviceActivityAndHealth(dev)
        boolean isDriverOffline = (actInfo.isDriverOffline == true)
        Date effDate = (Date) actInfo.effectiveDate
        Long lastActMs = (Long) actInfo.lastActivityMs
        String lastActFormatted = (effDate != null) ? effDate.format("yyyy-MM-dd HH:mm", tz) : "Never"
        String lastActRel = (lastActMs != null) ? formatRelativeDuration(nowMs - lastActMs) : "No activity"

        boolean isAgeStale = (lastActMs == null) || ((nowMs - lastActMs) > staleLimitMs)
        boolean isStale = isDriverOffline || isAgeStale
        boolean isCrit = (pct != null && pct <= critThr)
        boolean isLow = (pct != null && !isCrit && pct <= lowThr)
        boolean isUnknown = (pct == null)

        String statusKey
        String statusLabel
        int statusSeverity
        if (isCrit) {
            statusKey = "critical"
            statusLabel = isDriverOffline ? "Critical · Offline" : (isAgeStale ? "Critical · Stale" : "Critical")
            statusSeverity = 4
        } else if (isStale) {
            statusKey = "stale"
            statusLabel = isLow
                ? (isDriverOffline ? "Low · Offline" : "Low · Stale")
                : (isDriverOffline ? "Offline" : "Stale")
            statusSeverity = 3
        } else if (isLow) {
            statusKey = "low"
            statusLabel = "Low"
            statusSeverity = 2
        } else if (isUnknown) {
            statusKey = "unknown"
            statusLabel = "No Report"
            statusSeverity = 1
        } else {
            statusKey = "ok"
            statusLabel = "OK"
            statusSeverity = 0
        }

        if (isCrit) critCnt++
        if (isLow) lowCnt++
        if (isStale) staleCnt++
        if (isUnknown) unknownCnt++
        if (isCrit || isLow || isStale) {
            attentionCnt++
        } else if (!isUnknown) {
            okCnt++
        }

        String bType = ""
        if (FEATURE_SHOW_BATTERY_TYPE) {
            Map meta = getDeviceMetaEntry(id)
            bType = (meta.type ?: "").toString()
            if (isCrit || isLow) {
                if (bType) {
                    rollupByType.put(bType, (rollupByType.get(bType) ?: 0) + 1)
                } else {
                    untypedNeedCnt++
                }
            }
        }

        List<List<Long>> devHist = (historySeriesMap.get(id) instanceof List) ? (List<List<Long>>) historySeriesMap.get(id) : []
        int histSize = devHist.size()
        long lastHistEp = (histSize > 0) ? (devHist.get(histSize - 1)[0] as Long) : 0L
        long lastHistVal = (histSize > 0) ? (devHist.get(histSize - 1)[1] as Long) : -1L

        String autoDevType
        String devTypeIcon
        List<List<Long>> sparkPts = []
        List<List<Long>> swapPts = []
        Map trendInfo
        if (includeTrendsAndSparklines) {
            String memoSig = "${driverName}:${histSize}:${lastHistEp}:${lastHistVal}:${pct}:${critThr}:${fastRateWk}:${drainRateWk}:${replJumpPct}:${lowReplJumpPct}:${collectMinDays}:${hourBucket}"
            Map memoHit = trendMemoMap.get(id)
            if (memoHit != null && memoHit.sig == memoSig && memoHit.swapPts != null) {
                autoDevType = (String) memoHit.autoDevType
                devTypeIcon = (String) memoHit.devTypeIcon
                sparkPts = (List<List<Long>>) memoHit.sparkPts
                swapPts = (List<List<Long>>) memoHit.swapPts
                trendInfo = (Map) memoHit.trendInfo
            } else {
                autoDevType = detectDefaultDeviceType(dev)
                devTypeIcon = lookupDeviceTypeIcon(autoDevType)
                sparkPts = buildCompactSparklinePoints(devHist, sparkCutoffSec, pct, nowEpochSec)
                swapPts = extractBatterySwapsFromSeries(devHist, pct, nowEpochSec)
                trendInfo = computeDeviceBatteryTrend(devHist, pct, critThr, nowEpochSec, tz, fastRateWk, drainRateWk, collectMinDays)
                trendMemoMap.put(id, [
                    sig        : memoSig,
                    autoDevType: autoDevType,
                    devTypeIcon: devTypeIcon,
                    sparkPts   : sparkPts,
                    swapPts    : swapPts,
                    trendInfo  : trendInfo
                ])
            }
        } else {
            autoDevType = detectDefaultDeviceType(dev)
            devTypeIcon = lookupDeviceTypeIcon(autoDevType)
            swapPts = extractBatterySwapsFromSeries(devHist, pct, nowEpochSec)
            trendInfo = [
                trendState          : "collecting",
                trendSeverity       : 0,
                drainPerDay         : 0.0d,
                daysToCritical      : null,
                trendSpanDays       : 0.0d,
                fullCycleSpanDays   : 0.0d,
                fullCycleDropPct    : 0.0d,
                fullCycleDrainPerDay: 0.0d,
                histPrevCycleRate   : null
            ]
        }

        Long lastReplacedMs = null
        Integer replacedFromPct = null
        Integer replacedToPct = null
        if (!swapPts.isEmpty()) {
            List<Long> latestHistSwap = swapPts.get(swapPts.size() - 1)
            lastReplacedMs = ((latestHistSwap[0] as Long) * 1000L)
            replacedFromPct = (latestHistSwap[1] as Long).intValue()
            replacedToPct = (latestHistSwap[2] as Long).intValue()
        }
        def storedRepl = storedReplacedMap.get(id)
        if (storedRepl instanceof Map && storedRepl.ts instanceof Number) {
            long sMs = ((Number) storedRepl.ts).longValue()
            int sFrom = (storedRepl.fromPct instanceof Number) ? ((Number) storedRepl.fromPct).intValue() : (replacedFromPct ?: 0)
            int sTo = (storedRepl.toPct instanceof Number) ? ((Number) storedRepl.toPct).intValue() : (replacedToPct ?: (pct ?: 100))
            if (lastReplacedMs == null || sMs > lastReplacedMs + 21600000L) {
                lastReplacedMs = sMs
                replacedFromPct = sFrom
                replacedToPct = sTo
                long sEp = Math.max(1L, (long) (sMs / 1000L))
                swapPts = new ArrayList<List<Long>>(swapPts)
                swapPts.add([sEp, (long) sFrom, (long) sTo])
            } else if (Math.abs(sMs - lastReplacedMs) <= 21600000L) {
                if (replacedFromPct == null || sFrom < replacedFromPct) replacedFromPct = sFrom
                if (replacedToPct == null || sTo > replacedToPct) replacedToPct = sTo
            }
        }
        boolean isRecentlyReplaced = (replBadgeDays > 0 && lastReplacedMs != null && (nowMs - lastReplacedMs) >= -120000L && (nowMs - lastReplacedMs) <= replacementWindowMs)
        String lastReplacedText = (lastReplacedMs != null) ? new Date(lastReplacedMs).format("yyyy-MM-dd HH:mm", tz) : null
        String lastReplacedRel = (lastReplacedMs != null) ? formatRelativeDuration(Math.max(0L, nowMs - lastReplacedMs)) : null
        if (isRecentlyReplaced) {
            replacedCnt++
            statusLabel = "${statusLabel} · New"
        }

        Map rowMap = [
            id                  : id,
            name                : name,
            rawName             : rawName,
            room                : room,
            driver              : driverName,
            deviceType          : autoDevType,
            deviceTypeIcon      : devTypeIcon,
            batteryPct          : pct,
            status              : statusKey,
            statusLabel         : statusLabel,
            statusSeverity      : statusSeverity,
            isCritical          : isCrit,
            isLow               : isLow,
            isStale             : isStale,
            isOffline           : isDriverOffline,
            isUnknown           : isUnknown,
            isRecentlyReplaced  : isRecentlyReplaced,
            lastReplacedMs      : lastReplacedMs,
            lastReplacedText    : lastReplacedText,
            lastReplacedRel     : lastReplacedRel,
            replacedFromPct     : replacedFromPct,
            replacedToPct       : replacedToPct,
            swapEvents          : swapPts,
            needsAttention      : (isCrit || isLow || isStale),
            needsBattery        : (isCrit || isLow),
            lastActivityMs      : lastActMs,
            lastActivityText    : lastActFormatted,
            lastActivityRel     : lastActRel,
            sparkline           : sparkPts,
            historyCount        : devHist.size(),
            trendState          : trendInfo.trendState,
            trendSeverity       : trendInfo.trendSeverity,
            drainPerDay         : trendInfo.drainPerDay,
            daysToCritical      : trendInfo.daysToCritical,
            trendSpanDays       : trendInfo.trendSpanDays,
            fullCycleSpanDays   : trendInfo.fullCycleSpanDays,
            fullCycleDropPct    : trendInfo.fullCycleDropPct,
            fullCycleDrainPerDay: trendInfo.fullCycleDrainPerDay,
            histPrevCycleRate   : trendInfo.histPrevCycleRate
        ]
        if (FEATURE_SHOW_BATTERY_TYPE) {
            rowMap.batteryType = bType
        }
        rows.add(rowMap)
    }

    if (includeTrendsAndSparklines) {
        applyStableLifetimeEstimates(rows, critThr, fastRateWk, drainRateWk)
    }
    for (Map cleanRow : rows) {
        cleanRow.remove("fullCycleSpanDays")
        cleanRow.remove("fullCycleDropPct")
        cleanRow.remove("fullCycleDrainPerDay")
        cleanRow.remove("histPrevCycleRate")
    }

    List<String> sortedRooms = new ArrayList<String>(roomSet)
    sortedRooms.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }

    Map resultPayload = [
        ok                  : true,
        generatedAt         : nowMs,
        showBatteryType     : FEATURE_SHOW_BATTERY_TYPE,
        lowThresholdPct           : lowThr,
        criticalThresholdPct      : critThr,
        staleHours                : staleHrs,
        replacementBadgeDays      : replBadgeDays,
        replacementJumpPct        : replJumpPct,
        lowLevelReplacementJumpPct: lowReplJumpPct,
        historyRetentionDays      : getHistoryRetentionDays(),
        graphSmoothing            : getGraphSmoothingSetting(),
        graphYScale               : getGraphYScaleSetting(),
        trendRateUnit             : getTrendRateUnitSetting(),
        fastDrainRatePerWeek      : fastRateWk,
        drainingRatePerWeek       : drainRateWk,
        collectingMinDays         : collectMinDays,
        excludeDisabledDevices    : exclDisabled,
        excludedCount         : totalExcludedCnt,
        manualExcludedCount   : manualPoolExcludedCnt,
        disabledExcludedCount : disabledOnlyExcludedCnt,
        poolCount             : allPool.size(),
        poolIds             : allPool.collect { it?.id?.toString()?.trim() ?: "" }.findAll { it }.sort(),
        notifyDeviceCount   : getNotificationDeviceList().size(),
        scheduledSummaryOn  : isScheduledSummaryEnabled(),
        summaryFrequency    : getSummaryFrequencySetting(),
        summaryHour         : getSummaryHourSetting(),
        includeStaleSummary : isIncludeStaleInSummary(),
        immediateCriticalOn : isImmediateCriticalEnabled(),
        lastSummarySentAt   : (state?.lastSummarySentAt instanceof Number) ? ((Number) state.lastSummarySentAt).longValue() : null,
        counts              : [
            total    : rows.size(),
            ok       : okCnt,
            attention: attentionCnt,
            critical : critCnt,
            low      : lowCnt,
            stale    : staleCnt,
            unknown  : unknownCnt,
            replaced : replacedCnt,
            rooms    : sortedRooms.size()
        ],
        rooms               : sortedRooms,
        deviceTypeCatalog   : DEVICE_TYPE_CATALOG,
        devices             : rows
    ]
    if (FEATURE_SHOW_BATTERY_TYPE) {
        List<String> rollupKeys = new ArrayList<String>(rollupByType.keySet())
        rollupKeys.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
        List<Map> replacementRollup = new ArrayList<Map>()
        int totalCellsNeeded = 0
        for (String k : rollupKeys) {
            int cnt = rollupByType.get(k) ?: 0
            totalCellsNeeded += cnt
            replacementRollup.add([type: k, count: cnt])
        }
        List<String> typeCatalog = new ArrayList<String>(BATTERY_TYPE_CATALOG)
        for (Map r : rows) {
            String customT = (r.batteryType ?: "").toString()
            if (customT && !typeCatalog.contains(customT)) typeCatalog.add(customT)
        }
        typeCatalog.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
        resultPayload.replacementRollup = replacementRollup
        resultPayload.totalCellsNeeded = totalCellsNeeded
        resultPayload.untypedNeedCount = untypedNeedCnt
        resultPayload.batteryTypeCatalog = typeCatalog
    }
    return resultPayload
}

Map buildBatteryBootstrapPayload() {
    return evaluateAllMonitoredDevices(true)
}

// ============================================================================
// BATTERY HISTORY GZIP FILE MANAGER STORAGE, BACKFILL & SPARKLINES (1d..10y)
// ============================================================================

String getHistoryRuntimeCacheKey() {
    return "store:${app?.id ?: 'default'}"
}

private Boolean parseHistoryBytesIntoSeries(byte[] rawBytes, Map<String, List<List<Long>>> loadedSeries) {
    if (rawBytes == null || rawBytes.length == 0) return false
    boolean compactedAny = false
    String jsonText
    if (rawBytes.length >= 2 && rawBytes[0] == (byte) 0x1F && rawBytes[1] == (byte) 0x8B) {
        ByteArrayInputStream bais = new ByteArrayInputStream(rawBytes)
        GZIPInputStream gzis = new GZIPInputStream(bais)
        ByteArrayOutputStream baos = new ByteArrayOutputStream(Math.max(1024, rawBytes.length * 3))
        try {
            byte[] buf = new byte[4096]
            int n
            while ((n = gzis.read(buf)) > 0) {
                baos.write(buf, 0, n)
            }
        } finally {
            try { gzis.close() } catch (Exception ignored) {}
        }
        jsonText = new String(baos.toByteArray(), "UTF-8")
    } else {
        jsonText = new String(rawBytes, "UTF-8")
    }
    if (jsonText && jsonText.startsWith("\uFEFF")) jsonText = jsonText.substring(1)
    def parsed = new JsonSlurper().parseText(jsonText ?: "{}")
    if (parsed instanceof Map && parsed.series instanceof Map) {
        long cutoffSec = Math.max(0L, (long) (now() / 1000L) - ((long) getHistoryRetentionDays() * 86400L))
        for (Map.Entry entry : ((Map) parsed.series).entrySet()) {
            if (loadedSeries.size() >= MAX_DEVICE_META_ENTRIES) break
            String devId = (entry.key ?: "").toString().trim()
            def pts = entry.value
            if (!devId || !SAFE_ID_TOKEN_PATTERN.matcher(devId).matches() || !(pts instanceof Collection)) continue
            List<List<Long>> rawPts = new ArrayList<List<Long>>()
            for (def pt : (Collection) pts) {
                if (pt instanceof List && ((List) pt).size() >= 2) {
                    Long ep = (((List) pt)[0] instanceof Number) ? ((Number) ((List) pt)[0]).longValue() : null
                    Integer pv = parseIntOrNull(((List) pt)[1])
                    if (ep != null && ep > 0L && pv != null) {
                        rawPts.add([ep, (long) Math.max(0, Math.min(100, pv))])
                    }
                }
            }
            if (!rawPts.isEmpty()) {
                rawPts.sort { a, b -> (a[0] as Long) <=> (b[0] as Long) }
                List<List<Long>> cleanPts = new ArrayList<List<Long>>()
                for (List<Long> pair : rawPts) {
                    appendPointIntoSeriesList(cleanPts, pair[0], (pair[1] as int))
                }
                trimDeviceHistoryList(cleanPts, cutoffSec)
                if (cleanPts.size() < rawPts.size()) compactedAny = true
                if (!cleanPts.isEmpty()) loadedSeries.put(devId, cleanPts)
            }
        }
    }
    return compactedAny
}

private void scheduleHistoryFlushIfNeeded(Map store, boolean immediate) {
    if (store == null) return
    long nowMs = now()
    if (immediate) {
        store.flushPending = true
        store.flushScheduledAtMs = nowMs
        try {
            runIn(15, "flushBatteryHistoryToDisk", [overwrite: true])
        } catch (Exception eFl) {
            debugLog("Immediate flush schedule note: ${sanitizeLogMessage(eFl.message ?: eFl.class.simpleName)}")
            flushBatteryHistoryToDisk()
        }
        return
    }
    long lastSched = (store.flushScheduledAtMs instanceof Number) ? ((Number) store.flushScheduledAtMs).longValue() : 0L
    if (store.flushPending == true && (nowMs - lastSched) < 3700000L) return
    store.flushPending = true
    store.flushScheduledAtMs = nowMs
    try {
        runIn(3600, "flushBatteryHistoryToDisk", [overwrite: true])
    } catch (Exception eFl) {
        debugLog("Hourly flush schedule note: ${sanitizeLogMessage(eFl.message ?: eFl.class.simpleName)}")
        flushBatteryHistoryToDisk()
    }
}

synchronized Map getOrLoadHistoryCacheMap() {
    String cacheKey = getHistoryRuntimeCacheKey()
    Object cached = HISTORY_RUNTIME_CACHE.get(cacheKey)
    if (cached instanceof Map && ((Map) cached).series instanceof Map) {
        return (Map) cached
    }
    Map<String, List<List<Long>>> loadedSeries = new LinkedHashMap<String, List<List<Long>>>()
    boolean fileFound = false
    boolean compactedOnLoad = false
    try {
        byte[] rawBytes = downloadHubFile(BATTERY_HISTORY_FILE)
        if (rawBytes != null && rawBytes.length > 0) {
            fileFound = true
            compactedOnLoad = parseHistoryBytesIntoSeries(rawBytes, loadedSeries)
        }
    } catch (java.nio.file.NoSuchFileException ignored) {
    } catch (Exception e) {
        String msg = (e.message ?: e.class.simpleName).toString()
        if (!msg.contains("NoSuchFileException")) {
            warnLog("Could not load ${BATTERY_HISTORY_FILE}: ${sanitizeLogMessage(msg)}")
        }
    }

    Map store = [
        dirty             : compactedOnLoad,
        flushPending      : false,
        flushScheduledAtMs: 0L,
        fileExisted       : fileFound,
        lastLoadedMs      : now(),
        series            : loadedSeries,
        backfilledIds     : new LinkedHashSet<String>(),
        trendMemo         : new LinkedHashMap<String, Map>()
    ]
    HISTORY_RUNTIME_CACHE.put(cacheKey, store)
    if (compactedOnLoad) {
        scheduleHistoryFlushIfNeeded(store, false)
    }
    return store
}

synchronized Boolean flushBatteryHistoryToDisk(Boolean force = false) {
    Map store = (Map) HISTORY_RUNTIME_CACHE.get(getHistoryRuntimeCacheKey())
    if (store == null || !(store.series instanceof Map)) return false
    store.flushPending = false
    if (!force && store.dirty != true && store.fileExisted == true) return true
    try {
        Map payload = [
            v        : 1,
            updatedAt: now(),
            series   : store.series
        ]
        byte[] utf8Bytes = JsonOutput.toJson(payload).getBytes("UTF-8")
        ByteArrayOutputStream baos = new ByteArrayOutputStream(Math.max(512, (int) (utf8Bytes.length / 2)))
        GZIPOutputStream gzos = new GZIPOutputStream(baos)
        gzos.write(utf8Bytes)
        gzos.finish()
        gzos.close()
        byte[] gzBytes = baos.toByteArray()
        uploadHubFile(BATTERY_HISTORY_FILE, gzBytes)
        store.dirty = false
        store.fileExisted = true
        debugLog("Flushed ${BATTERY_HISTORY_FILE} (${gzBytes.length} bytes, ${((Map) store.series).size()} device series).")
        return true
    } catch (Exception e) {
        errorLog("Failed writing ${BATTERY_HISTORY_FILE}: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
        return false
    }
}

private void appendPointIntoSeriesList(List<List<Long>> pts, long epSec, int clampedPct) {
    if (epSec <= 0L) return
    long rawSec = Math.max(1L, epSec)
    long bucketSec = Math.max(1L, rawSec.intdiv(3600L) * 3600L)
    long valL = (long) Math.max(0, Math.min(100, clampedPct))
    int sz = pts.size()
    if (sz == 0) {
        pts.add([bucketSec, valL])
        return
    }
    List<Long> lastPt = pts.get(sz - 1)
    long lastEp = (lastPt[0] as Long)
    long lastVal = (lastPt[1] as Long)
    long lastBucket = Math.max(1L, lastEp.intdiv(3600L) * 3600L)

    if (bucketSec == lastBucket) {
        if (isBatteryReplacementJump(lastVal, valL)) {
            if (lastEp > bucketSec) lastPt.set(0, bucketSec)
            long jumpSec = Math.min(bucketSec + 3599L, Math.max(bucketSec + 1L, rawSec))
            pts.add([jumpSec, valL])
            return
        }
        lastPt.set(1, valL)
        return
    }
    if (bucketSec < lastBucket) {
        for (int i = 0; i < sz; i++) {
            long curEp = (pts.get(i)[0] as Long)
            long curVal = (pts.get(i)[1] as Long)
            long curBucket = Math.max(1L, curEp.intdiv(3600L) * 3600L)
            if (curBucket == bucketSec) {
                if (isBatteryReplacementJump(curVal, valL) || isBatteryReplacementJump(valL, curVal)) {
                    if (rawSec < curEp) {
                        pts.add(i, [bucketSec, valL])
                    } else {
                        pts.add(i + 1, [Math.min(bucketSec + 3599L, Math.max(curEp + 1L, rawSec)), valL])
                    }
                } else if (rawSec >= curEp) {
                    pts.get(i).set(1, valL)
                }
                return
            }
            if (curBucket > bucketSec) {
                pts.add(i, [bucketSec, valL])
                return
            }
        }
        pts.add([bucketSec, valL])
        return
    }
    if (sz >= 2 && lastVal == valL && (pts.get(sz - 2)[1] as Long) == valL) {
        long anchorEp = (pts.get(sz - 2)[0] as Long)
        if ((bucketSec - anchorEp) < (7L * 86400L)) {
            lastPt.set(0, bucketSec)
            return
        }
    }
    pts.add([bucketSec, valL])
}

private void trimDeviceHistoryList(List<List<Long>> pts, long cutoffSec) {
    if (pts == null || pts.isEmpty()) return
    if (cutoffSec > 0L && (pts.get(0)[0] as Long) < cutoffSec) {
        int dropIdx = 0
        int curSz = pts.size()
        while (dropIdx < curSz && (pts.get(dropIdx)[0] as Long) < cutoffSec) {
            dropIdx++
        }
        List<Long> carryBeforeCutoff = (dropIdx > 0) ? pts.get(dropIdx - 1) : null
        if (dropIdx > 0) {
            pts.subList(0, dropIdx).clear()
        }
        if (carryBeforeCutoff != null && (pts.isEmpty() || (pts.get(0)[0] as Long) > cutoffSec + 3600L)) {
            pts.add(0, [cutoffSec, (carryBeforeCutoff[1] as Long)])
        }
    }
    if (pts.size() > MAX_HISTORY_POINTS_PER_DEVICE) {
        int dropCnt = pts.size() - MAX_HISTORY_POINTS_PER_DEVICE
        pts.subList(0, dropCnt).clear()
    }
}

synchronized void recordBatteryHistoryPoint(String devId, Integer pct, long epochMs, boolean queueFlush = true) {
    if (!devId || pct == null) return
    Map store = getOrLoadHistoryCacheMap()
    Map<String, List<List<Long>>> seriesMap = (Map<String, List<List<Long>>>) store.series
    List<List<Long>> pts = seriesMap.get(devId)
    if (pts == null) {
        if (seriesMap.size() >= MAX_DEVICE_META_ENTRIES) return
        pts = new ArrayList<List<Long>>()
        seriesMap.put(devId, pts)
    }
    long epSec = Math.max(1L, (long) (epochMs / 1000L))
    int clampedNew = Math.max(0, Math.min(100, pct))
    long prevValL = !pts.isEmpty() ? (pts.get(pts.size() - 1)[1] as Long) : -1L
    boolean isReplacementJump = (!pts.isEmpty() && isBatteryReplacementJump(prevValL, (long) clampedNew))
    if (isReplacementJump) {
        Double completedRate = extractCompletedCycleDrainRate(pts, pts.size() - 1)
        if (completedRate != null && completedRate >= 0.005d) {
            Map prevRates = (state.prevCycleRates instanceof Map) ? new LinkedHashMap((Map) state.prevCycleRates) : new LinkedHashMap()
            if (prevRates.containsKey(devId) || prevRates.size() < MAX_DEVICE_META_ENTRIES) {
                prevRates.put(devId, completedRate)
                state.prevCycleRates = prevRates
            }
        }
        Map replMap = (state.lastReplacedInfo instanceof Map) ? new LinkedHashMap((Map) state.lastReplacedInfo) : new LinkedHashMap()
        if (replMap.containsKey(devId) || replMap.size() < MAX_DEVICE_META_ENTRIES) {
            long nowReplMs = epSec * 1000L
            int fromStore = (int) prevValL
            def oldEntry = replMap.get(devId)
            if (oldEntry instanceof Map && oldEntry.ts instanceof Number && Math.abs(nowReplMs - ((Number) oldEntry.ts).longValue()) <= 21600000L) {
                if (oldEntry.fromPct instanceof Number) {
                    fromStore = Math.min(fromStore, ((Number) oldEntry.fromPct).intValue())
                }
            }
            replMap.put(devId, [ts: nowReplMs, fromPct: fromStore, toPct: clampedNew])
            state.lastReplacedInfo = replMap
        }
    }
    appendPointIntoSeriesList(pts, epSec, clampedNew)
    if (store?.trendMemo instanceof Map) ((Map) store.trendMemo).remove(devId)
    long cutoffSec = Math.max(0L, (long) (now() / 1000L) - ((long) getHistoryRetentionDays() * 86400L))
    trimDeviceHistoryList(pts, cutoffSec)
    store.dirty = true
    if (queueFlush) {
        scheduleHistoryFlushIfNeeded(store, isReplacementJump)
    }
}

synchronized void pruneBatteryHistoryToRetention(boolean queueFlush = false) {
    Map store = getOrLoadHistoryCacheMap()
    Map<String, List<List<Long>>> seriesMap = (Map<String, List<List<Long>>>) store.series
    long cutoffSec = Math.max(0L, (long) (now() / 1000L) - ((long) getHistoryRetentionDays() * 86400L))
    Set<String> validPoolIds = new LinkedHashSet<String>()
    for (def d : getAllPoolBatteryDevicesSorted()) {
        String id = d?.id?.toString()?.trim()
        if (id) validPoolIds.add(id)
    }
    boolean changed = false
    if (!validPoolIds.isEmpty()) {
        List<String> orphanIds = seriesMap.keySet().findAll { String k -> !validPoolIds.contains(k) }.toList()
        orphanIds.each { String k -> seriesMap.remove(k); changed = true }
    }
    seriesMap.values().each { List<List<Long>> pts ->
        int before = pts.size()
        trimDeviceHistoryList(pts, cutoffSec)
        if (pts.size() != before) changed = true
    }
    if (changed) {
        store.dirty = true
        if (queueFlush) {
            try {
                runIn(5, "flushBatteryHistoryToDisk", [overwrite: true])
            } catch (Exception eFl) {
                debugLog("Retention flush schedule note: ${sanitizeLogMessage(eFl.message ?: eFl.class.simpleName)}")
                flushBatteryHistoryToDisk()
            }
        }
    }
}

private int backfillSingleDeviceEventsIntoList(def dev, List<List<Long>> pts, Date startDate, long cutoffSec, long nowMs) {
    if (dev == null) return 0
    int added = 0
    try {
        def curSt = dev.currentState("battery")
        Date stDate = curSt?.getDate()
        Integer stPct = parseIntOrNull(curSt?.getValue())
        if (stDate != null && stPct != null) {
            long stSec = Math.max(cutoffSec, (long) (stDate.getTime() / 1000L))
            appendPointIntoSeriesList(pts, stSec, stPct)
            added++
        }
    } catch (Exception ignored) {}

    def evts = null
    try {
        evts = dev.eventsSince(startDate, [max: 2000])
    } catch (Exception ignored) {
        try {
            evts = dev.eventsSince(startDate)
        } catch (Exception e2) {
            debugLog("History eventsSince note for ${formatDeviceLogRef(dev)}: ${sanitizeLogMessage(e2.message ?: e2.class.simpleName)}")
        }
    }
    if (evts instanceof Collection) {
        List<List<Long>> rawEvts = new ArrayList<List<Long>>()
        for (def ev : (Collection) evts) {
            if (ev?.name?.toString() != "battery") continue
            long epMs = (ev?.unixTime instanceof Number) ? ((Number) ev.unixTime).longValue() : ((ev?.date instanceof Date) ? ((Date) ev.date).getTime() : 0L)
            Integer pv = parseIntOrNull(ev?.value)
            if (epMs > 0L && pv != null) {
                long epSec = (long) (epMs / 1000L)
                if (epSec >= cutoffSec) rawEvts.add([epSec, (long) Math.max(0, Math.min(100, pv))])
            }
        }
        rawEvts.sort { a, b -> (a[0] as Long) <=> (b[0] as Long) }
        for (List<Long> pair : rawEvts) {
            appendPointIntoSeriesList(pts, pair[0], (pair[1] as int))
            added++
        }
    }

    try {
        Integer livePct = parseIntOrNull(dev.currentValue("battery"))
        if (livePct != null) {
            appendPointIntoSeriesList(pts, (long) (nowMs / 1000L), livePct)
            added++
        }
    } catch (Exception ignored) {}

    trimDeviceHistoryList(pts, cutoffSec)
    return added
}

synchronized Map ensureBatteryHistoryInitialized(List<Object> monitoredDevices = null) {
    Map store = getOrLoadHistoryCacheMap()
    Map<String, List<List<Long>>> seriesMap = (Map<String, List<List<Long>>>) store.series
    List<Object> devs = (monitoredDevices != null) ? monitoredDevices : getMonitoredBatteryDevicesSorted()
    if (devs.isEmpty()) return store

    long nowMs = now()
    long retSec = (long) getHistoryRetentionDays() * 86400L
    long cutoffSec = Math.max(0L, (long) (nowMs / 1000L) - retSec)
    Date startDate = new Date(Math.max(0L, nowMs - (retSec * 1000L)))
    if (!(store.backfilledIds instanceof Set)) store.backfilledIds = new LinkedHashSet<String>()
    Set<String> backfilledIds = (Set<String>) store.backfilledIds
    boolean didSeedAny = false
    List<String> newlyBackfilledIds = new ArrayList<String>()

    for (def dev : devs) {
        String id = dev?.id?.toString()?.trim()
        if (!id) continue
        List<List<Long>> pts = seriesMap.get(id)
        if ((pts == null || pts.isEmpty()) && !backfilledIds.contains(id)) {
            if (pts == null) {
                if (seriesMap.size() >= MAX_DEVICE_META_ENTRIES) continue
                pts = new ArrayList<List<Long>>()
                seriesMap.put(id, pts)
            }
            backfilledIds.add(id)
            newlyBackfilledIds.add(id)
            if (backfillSingleDeviceEventsIntoList(dev, pts, startDate, cutoffSec, nowMs) > 0) {
                didSeedAny = true
            }
        } else if (pts != null && !pts.isEmpty()) {
            try {
                Integer curPct = parseIntOrNull(dev.currentValue("battery"))
                if (curPct != null) {
                    List<Long> tail = pts.get(pts.size() - 1)
                    long nowSec = (long) (nowMs / 1000L)
                    if ((tail[1] as int) != Math.max(0, Math.min(100, curPct)) || (nowSec - (tail[0] as Long)) >= 86400L) {
                        appendPointIntoSeriesList(pts, nowSec, curPct)
                        trimDeviceHistoryList(pts, cutoffSec)
                        didSeedAny = true
                    }
                }
            } catch (Exception ignored) {}
        }
    }

    if (!newlyBackfilledIds.isEmpty() && store.fileExisted) {
        if (importBatteryPointsFromDeviceGraphingFiles(120, new LinkedHashSet<String>(newlyBackfilledIds)) > 0) {
            didSeedAny = true
        }
    }

    if (didSeedAny) {
        store.dirty = true
        if (!store.fileExisted) {
            flushBatteryHistoryToDisk()
        } else {
            scheduleHistoryFlushIfNeeded(store, false)
        }
    }
    return store
}

void dailyHistoryCheckpointHandler() {
    List<Object> devs = getMonitoredBatteryDevicesSorted()
    long nowMs = now()
    for (def dev : devs) {
        String id = dev?.id?.toString()?.trim()
        if (!id) continue
        Integer pct = null
        try { pct = parseIntOrNull(dev.currentValue("battery")) } catch (Exception ignored) {}
        if (pct != null) {
            recordBatteryHistoryPoint(id, pct, nowMs, false)
        }
    }
    pruneBatteryHistoryToRetention(false)
    flushBatteryHistoryToDisk()
}

void runInitialHistoryBackfillAsync() {
    if (getAllPoolBatteryDevicesSorted().isEmpty()) return
    state.initialHistoryBackfillDone = true
    runFullBatteryHistoryBackfillNow()
}

synchronized int importBatteryPointsFromDeviceGraphingFiles(int maxFilesToScan = 120, Set<String> onlyDeviceIds = null) {
    List<Object> poolDevs = getAllPoolBatteryDevicesSorted()
    if (poolDevs.isEmpty()) return 0
    Set<String> wantedIds = new LinkedHashSet<String>()
    poolDevs.each { def d ->
        String id = d?.id?.toString()?.trim()
        if (id && (onlyDeviceIds == null || onlyDeviceIds.isEmpty() || onlyDeviceIds.contains(id))) {
            wantedIds.add(id)
        }
    }
    if (wantedIds.isEmpty()) return 0

    List<String> metricFiles = new ArrayList<String>()
    try {
        def allFiles = getHubFiles()
        if (allFiles instanceof Collection) {
            for (def f : (Collection) allFiles) {
                String fn = (f?.name ?: "").toString().trim()
                if (DEVICE_GRAPHING_FILE_PATTERN.matcher(fn).matches()) {
                    metricFiles.add(fn)
                }
            }
        }
    } catch (Exception e) {
        debugLog("Shared graphing archive scan note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}")
        return 0
    }
    if (metricFiles.isEmpty()) return 0

    metricFiles.sort()
    if (metricFiles.size() > maxFilesToScan) {
        metricFiles = metricFiles.subList(metricFiles.size() - maxFilesToScan, metricFiles.size())
    }

    Map store = getOrLoadHistoryCacheMap()
    Map<String, List<List<Long>>> seriesMap = (Map<String, List<List<Long>>>) store.series
    long cutoffSec = Math.max(0L, (long) (now() / 1000L) - ((long) getHistoryRetentionDays() * 86400L))
    int importedPts = 0
    JsonSlurper slurper = new JsonSlurper()

    for (String fn : metricFiles) {
        try {
            byte[] raw = downloadHubFile(fn)
            if (raw == null || raw.length == 0) continue
            String content
            if (fn.endsWith(".gz") || (raw.length >= 2 && raw[0] == (byte) 0x1F && raw[1] == (byte) 0x8B)) {
                GZIPInputStream gzis = new GZIPInputStream(new ByteArrayInputStream(raw))
                ByteArrayOutputStream baos = new ByteArrayOutputStream(Math.max(1024, raw.length * 3))
                try {
                    byte[] buf = new byte[4096]
                    int r
                    while ((r = gzis.read(buf)) > 0) baos.write(buf, 0, r)
                } finally {
                    try { gzis.close() } catch (Exception ignored) {}
                }
                content = new String(baos.toByteArray(), "UTF-8")
            } else {
                content = new String(raw, "UTF-8")
            }
            if (content && content.startsWith("\uFEFF")) content = content.substring(1)
            if (!content || !content.contains("_battery")) continue

            for (String line : content.split(/\r?\n/)) {
                if (!line || !line.contains("_battery")) continue
                def obj = slurper.parseText(line)
                if (!(obj instanceof Map)) continue
                Map m = (Map) obj
                Long epMs = (m.epoch instanceof Number) ? ((Number) m.epoch).longValue() : ((m.t instanceof Number) ? ((Number) m.t).longValue() : null)
                if (epMs == null || epMs <= 0L) continue
                long epSec = (epMs > 100000000000L) ? (long) (epMs / 1000L) : epMs
                if (epSec < cutoffSec) continue
                m.each { def k, def v ->
                    String ks = (k ?: "").toString()
                    if (ks.startsWith("s_") && ks.endsWith("_battery")) {
                        String dId = ks.substring(2, ks.length() - 8)
                        if (wantedIds.contains(dId)) {
                            Integer pv = (v instanceof Map) ? parseIntOrNull(((Map) v).latest ?: ((Map) v).v) : parseIntOrNull(v)
                            if (pv != null) {
                                List<List<Long>> pts = seriesMap.get(dId)
                                if (pts == null) {
                                    if (seriesMap.size() >= MAX_DEVICE_META_ENTRIES) return
                                    pts = new ArrayList<List<Long>>()
                                    seriesMap.put(dId, pts)
                                }
                                appendPointIntoSeriesList(pts, epSec, pv)
                                importedPts++
                            }
                        }
                    }
                }
            }
        } catch (Exception eFile) {
            debugLog("Shared archive parse note for ${fn}: ${sanitizeLogMessage(eFile.message ?: eFile.class.simpleName)}")
        }
    }

    if (importedPts > 0) {
        seriesMap.values().each { List<List<Long>> pts -> trimDeviceHistoryList(pts, cutoffSec) }
        store.dirty = true
        flushBatteryHistoryToDisk()
        infoLog("Imported ${importedPts} historical battery data point(s) from shared Hub Device Graphing archives.")
    }
    return importedPts
}

synchronized Map runFullBatteryHistoryBackfillNow() {
    List<Object> devs = getAllPoolBatteryDevicesSorted()
    Map store = getOrLoadHistoryCacheMap()
    if (store?.backfilledIds instanceof Set) ((Set) store.backfilledIds).clear()
    if (store?.trendMemo instanceof Map) ((Map) store.trendMemo).clear()
    Map<String, List<List<Long>>> seriesMap = (Map<String, List<List<Long>>>) store.series
    long nowMs = now()
    long retSec = (long) getHistoryRetentionDays() * 86400L
    long cutoffSec = Math.max(0L, (long) (nowMs / 1000L) - retSec)
    Date startDate = new Date(Math.max(0L, nowMs - (retSec * 1000L)))
    int evtTouches = 0

    for (def dev : devs) {
        String id = dev?.id?.toString()?.trim()
        if (!id) continue
        List<List<Long>> pts = seriesMap.get(id)
        if (pts == null) {
            pts = new ArrayList<List<Long>>()
            seriesMap.put(id, pts)
        }
        evtTouches += backfillSingleDeviceEventsIntoList(dev, pts, startDate, cutoffSec, nowMs)
    }
    int sharedPts = importBatteryPointsFromDeviceGraphingFiles(365)
    pruneBatteryHistoryToRetention(false)
    flushBatteryHistoryToDisk()

    int totalPts = 0
    seriesMap.values().each { List<List<Long>> pts -> totalPts += pts.size() }
    infoLog("Completed battery history sync across ${devs.size()} device(s) (${totalPts} stored points).")
    return [
        ok                  : true,
        devicesScanned      : devs.size(),
        eventPointsProcessed: evtTouches,
        sharedArchivePoints : sharedPts,
        totalStoredPoints   : totalPts,
        retentionDays       : getHistoryRetentionDays()
    ]
}

Double computeWideBaselineSlopePerDay(List<List<Double>> dayPts) {
    int m = (dayPts != null) ? dayPts.size() : 0
    if (m < 2) return 0.0d
    double totalSpan = Math.max(0.0d, dayPts[m - 1][0] - dayPts[0][0])
    if (totalSpan < 0.75d) return 0.0d
    double minDt = Math.max(1.4d, totalSpan * 0.35d)

    List<Double> slopes = new ArrayList<Double>()
    for (int i = 0; i < m - 1; i++) {
        double t1 = dayPts[i][0]
        double y1 = dayPts[i][1]
        for (int j = i + 1; j < m; j++) {
            double dt = dayPts[j][0] - t1
            if (dt >= minDt) {
                slopes.add((dayPts[j][1] - y1) / dt)
            }
        }
    }
    if (slopes.isEmpty()) {
        for (int i = 0; i < m - 1; i++) {
            double t1 = dayPts[i][0]
            double y1 = dayPts[i][1]
            for (int j = i + 1; j < m; j++) {
                double dt = dayPts[j][0] - t1
                if (dt >= 0.75d) {
                    slopes.add((dayPts[j][1] - y1) / dt)
                }
            }
        }
    }
    if (slopes.isEmpty()) return 0.0d
    slopes.sort()
    int sn = slopes.size()
    double tsMed = (sn % 2 == 1)
        ? slopes[(int) ((sn - 1) / 2)]
        : ((slopes[(int) (sn / 2) - 1] + slopes[(int) (sn / 2)]) * 0.5d)

    int grp = Math.max(1, (int) Math.floor(m / 3.0d))
    List<Double> headY = new ArrayList<Double>(grp)
    List<Double> tailY = new ArrayList<Double>(grp)
    double headT = 0.0d
    double tailT = 0.0d
    for (int i = 0; i < grp; i++) {
        headT += dayPts[i][0]
        headY.add(dayPts[i][1])
        tailT += dayPts[m - 1 - i][0]
        tailY.add(dayPts[m - 1 - i][1])
    }
    headY.sort()
    tailY.sort()
    double hMed = (grp % 2 == 1) ? headY[(int) ((grp - 1) / 2)] : ((headY[(int) (grp / 2) - 1] + headY[(int) (grp / 2)]) * 0.5d)
    double tMed = (grp % 2 == 1) ? tailY[(int) ((grp - 1) / 2)] : ((tailY[(int) (grp / 2) - 1] + tailY[(int) (grp / 2)]) * 0.5d)
    double dtTert = (tailT - headT) / (double) grp
    if (dtTert >= 1.0d) {
        double tertSlope = (tMed - hMed) / dtTert
        if (tsMed == 0.0d && tertSlope < -0.01d) {
            return tertSlope * 0.75d
        }
        return (tsMed * 0.65d) + (tertSlope * 0.35d)
    }
    return tsMed
}

private Double extractCompletedCycleDrainRate(List<List<Long>> pts, int endIdx) {
    if (pts == null || endIdx < 1 || endIdx >= pts.size()) return null
    int startIdx = 0
    for (int i = endIdx; i >= 1; i--) {
        long ep = (pts.get(i)[0] as Long)
        long jump1 = (pts.get(i)[1] as Long) - (pts.get(i - 1)[1] as Long)
        long jump2 = 0L
        if (i >= 2 && (ep - (pts.get(i - 2)[0] as Long)) <= 129600L) {
            jump2 = (pts.get(i)[1] as Long) - (pts.get(i - 2)[1] as Long)
        }
        if (jump1 >= 25L || jump2 >= 30L) {
            startIdx = i
            break
        }
    }
    long startEp = (pts.get(startIdx)[0] as Long)
    long endEp = (pts.get(endIdx)[0] as Long)
    double spanDays = ((double) (endEp - startEp)) / 86400.0d
    if (spanDays < 14.0d) return null
    long maxPct = (pts.get(startIdx)[1] as Long)
    int headCount = Math.min(3, endIdx - startIdx + 1)
    for (int k = 0; k < headCount; k++) {
        long v = (pts.get(startIdx + k)[1] as Long)
        if (v > maxPct) maxPct = v
    }
    long endPct = (pts.get(endIdx)[1] as Long)
    long drop = maxPct - endPct
    if (drop < 10L) return null
    double rate = ((double) drop) / spanDays
    return Math.round(Math.max(0.005d, Math.min(5.0d, rate)) * 10000.0d) / 10000.0d
}

double getDeviceTypePriorDrainPerDay(String deviceType) {
    String dt = (deviceType ?: "").toString().trim()
    if (dt in ["Lock", "Shade / Blind", "Siren / Chime", "Thermostat", "Valve", "Garage Door"]) return 0.18d
    if (dt in ["Motion Sensor", "Temperature Sensor", "Illuminance Sensor", "Presence Sensor", "Air Quality Sensor"]) return 0.15d
    return 0.12d
}

private double medianOfDoubleList(List<Double> vals) {
    int n = (vals != null) ? vals.size() : 0
    if (n == 0) return 0.0d
    List<Double> copy = new ArrayList<Double>(vals)
    copy.sort()
    return (n % 2 == 1) ? copy[(int) ((n - 1) / 2)] : ((copy[(int) (n / 2) - 1] + copy[(int) (n / 2)]) * 0.5d)
}

void applyStableLifetimeEstimates(List<Map> rows, int critThr, double fastRateWk, double drainRateWk) {
    if (rows == null || rows.isEmpty()) return
    double fastPerDayCap = Math.max(0.02d, fastRateWk / 7.0d)
    Map<String, List<Double>> driverPeerRates = new LinkedHashMap<String, List<Double>>()
    Map<String, List<Double>> typePeerRates = new LinkedHashMap<String, List<Double>>()

    for (Map r : rows) {
        if (r.isOffline == true) continue
        String tSt = (r.trendState ?: "").toString()
        double dpd = (r.drainPerDay instanceof Number) ? ((Number) r.drainPerDay).doubleValue() : 0.0d
        double fRate = (r.fullCycleDrainPerDay instanceof Number) ? ((Number) r.fullCycleDrainPerDay).doubleValue() : 0.0d
        double peerCandidate = (tSt == "draining" && dpd >= 0.01d) ? dpd : ((tSt == "stable" && fRate >= 0.01d) ? fRate : 0.0d)
        if (peerCandidate >= 0.01d && peerCandidate < fastPerDayCap) {
            String drvKey = (r.driver ?: "").toString().trim().toLowerCase()
            if (drvKey) {
                List<Double> dList = driverPeerRates.get(drvKey)
                if (dList == null) { dList = new ArrayList<Double>(); driverPeerRates.put(drvKey, dList) }
                dList.add(peerCandidate)
            }
            String typKey = (r.deviceType ?: "").toString().trim()
            if (typKey) {
                List<Double> tList = typePeerRates.get(typKey)
                if (tList == null) { tList = new ArrayList<Double>(); typePeerRates.put(typKey, tList) }
                tList.add(peerCandidate)
            }
        }
    }

    Map persistedPrev = (state?.prevCycleRates instanceof Map) ? (Map) state.prevCycleRates : [:]
    double priorWeightDays = 30.0d

    for (Map r : rows) {
        String tSt = (r.trendState ?: "collecting").toString()
        Integer curPct = (r.batteryPct instanceof Number) ? ((Number) r.batteryPct).intValue() : null
        r.estLifetimeDays = r.daysToCritical
        r.isEstimatedLifetime = false
        r.lifetimeBasis = ""

        if (tSt in ["fast", "draining"]) {
            if (r.daysToCritical != null) {
                r.lifetimeBasis = "Measured current-cycle drain rate"
            }
            continue
        }
        if (tSt != "stable" || curPct == null) continue
        boolean atOrBelowCrit = (curPct <= critThr)
        if (atOrBelowCrit) {
            r.daysToCritical = 0.0d
        }

        double remPct = atOrBelowCrit ? Math.max(1.0d, (double) curPct) : (double) (curPct - critThr)
        double maxCapTier1 = atOrBelowCrit ? 45.0d : 1460.0d
        double maxCapTier2 = atOrBelowCrit ? 45.0d : 1095.0d
        double maxCapPlateau = atOrBelowCrit ? 45.0d : 730.0d
        double minFloorDays = atOrBelowCrit ? 2.0d : 14.0d
        double fullSpan = (r.fullCycleSpanDays instanceof Number)
            ? ((Number) r.fullCycleSpanDays).doubleValue()
            : ((r.trendSpanDays instanceof Number) ? ((Number) r.trendSpanDays).doubleValue() : 0.0d)
        double obsSpan = Math.max(0.0d, fullSpan)
        int dispDays = Math.max(3, (int) Math.round(obsSpan))
        double fullDrop = (r.fullCycleDropPct instanceof Number) ? Math.max(0.0d, ((Number) r.fullCycleDropPct).doubleValue()) : 0.0d
        double fullRate = (r.fullCycleDrainPerDay instanceof Number) ? ((Number) r.fullCycleDrainPerDay).doubleValue() : 0.0d
        Double prevRate = parseDoubleOrNull(persistedPrev.get(r.id)) ?: parseDoubleOrNull(r.histPrevCycleRate)

        String drvKey = (r.driver ?: "").toString().trim().toLowerCase()
        String typKey = (r.deviceType ?: "Other").toString().trim()
        List<Double> drvPeers = drvKey ? driverPeerRates.get(drvKey) : null
        List<Double> typPeers = typKey ? typePeerRates.get(typKey) : null

        double estDays
        String basis
        if (fullRate >= 0.002d) {
            // Tier 1: Measured long-horizon full-cycle slope (>45d or gentle sub-Draining slope)
            estDays = Math.min(maxCapTier1, Math.max(minFloorDays, Math.round((remPct / fullRate) * 10.0d) / 10.0d))
            basis = "Full-cycle measured slope (${dispDays}d)"
        } else if (prevRate != null && prevRate >= 0.005d) {
            // Tier 2: Completed previous battery cycle on this exact device + current plateau shrinkage
            double effRate = ((priorWeightDays * prevRate) + fullDrop) / (priorWeightDays + obsSpan)
            estDays = Math.min(maxCapTier2, Math.max(minFloorDays, Math.round((remPct / Math.max(0.005d, effRate)) * 10.0d) / 10.0d))
            basis = "Prior battery cycle + ${dispDays}d plateau"
        } else if (drvPeers != null && !drvPeers.isEmpty()) {
            // Tier 3a: Healthy peers sharing the exact same Hubitat driver
            double peerMed = medianOfDoubleList(drvPeers)
            double effRate = ((priorWeightDays * peerMed) + fullDrop) / (priorWeightDays + obsSpan)
            estDays = Math.min(maxCapPlateau, Math.max(minFloorDays, Math.round((remPct / Math.max(0.01d, effRate)) * 10.0d) / 10.0d))
            int pCnt = drvPeers.size()
            basis = "Peer baseline (${pCnt} same-driver ${pCnt == 1 ? 'device' : 'devices'} + ${dispDays}d plateau)"
        } else if (typPeers != null && !typPeers.isEmpty()) {
            // Tier 3b: Healthy peers sharing the same device capability category
            double peerMed = medianOfDoubleList(typPeers)
            double effRate = ((priorWeightDays * peerMed) + fullDrop) / (priorWeightDays + obsSpan)
            estDays = Math.min(maxCapPlateau, Math.max(minFloorDays, Math.round((remPct / Math.max(0.01d, effRate)) * 10.0d) / 10.0d))
            int pCnt = typPeers.size()
            basis = "Peer baseline (${pCnt} ${typKey}${pCnt == 1 ? '' : 's'} + ${dispDays}d plateau)"
        } else {
            // Tier 4: Device-type chemistry baseline + 1% quantization plateau bound
            double chemPrior = getDeviceTypePriorDrainPerDay(typKey)
            double effRate = ((priorWeightDays * chemPrior) + fullDrop) / (priorWeightDays + obsSpan)
            if (obsSpan >= 14.0d && fullDrop < 0.5d) {
                effRate = Math.min(effRate, 1.0d / obsSpan)
            }
            estDays = Math.min(maxCapPlateau, Math.max(minFloorDays, Math.round((remPct / Math.max(0.01d, effRate)) * 10.0d) / 10.0d))
            basis = "${typKey} baseline + ${dispDays}d flat plateau"
        }

        r.estLifetimeDays = estDays
        r.isEstimatedLifetime = true
        r.lifetimeBasis = basis
    }
}

Map computeDeviceBatteryTrend(List<List<Long>> rawPts, Integer currentPct, int critThr, long nowSec, TimeZone tz, double fastRateWk = 2.0d, double drainingRateWk = 0.25d, Integer collectMinDaysArg = null) {
    int minCollectDays = (collectMinDaysArg != null) ? Math.max(2, Math.min(14, collectMinDaysArg.intValue())) : getCollectingMinDays()
    double minCollectSpanDays = Math.max(1.0d, (double) minCollectDays - 0.5d)
    Map emptyRes = [
        trendState          : "collecting",
        trendSeverity       : 0,
        drainPerDay         : 0.0d,
        daysToCritical      : null,
        trendSpanDays       : 0.0d,
        fullCycleSpanDays   : 0.0d,
        fullCycleDropPct    : 0.0d,
        fullCycleDrainPerDay: 0.0d,
        histPrevCycleRate   : null
    ]
    if (currentPct == null) return emptyRes
    int rawSz = (rawPts != null) ? rawPts.size() : 0
    long curVal = (long) Math.max(0, Math.min(100, currentPct))
    if (rawSz == 0) return emptyRes

    // Walk backwards to find both the 45-day trend horizon AND the full current battery cycle boundary
    long minHorizonSec = nowSec - (46L * 86400L)
    int startIdx = rawSz - 1
    int fullCycleStartIdx = 0
    int cycleStartIdx = -1
    for (int i = rawSz - 1; i >= 0; i--) {
        List<Long> p = rawPts.get(i)
        long ep = (p[0] as Long)
        if (ep > nowSec + 120L) continue
        startIdx = i
        if (cycleStartIdx < 0 && ep < minHorizonSec) {
            cycleStartIdx = i
        }
        if (i >= 1) {
            List<Long> prev1 = rawPts.get(i - 1)
            long curPtVal = (p[1] as Long)
            long prev1Val = (prev1[1] as Long)
            boolean isJump1 = isBatteryReplacementJump(prev1Val, curPtVal)
            boolean isJump2 = false
            if (!isJump1 && i >= 2) {
                List<Long> prev2 = rawPts.get(i - 2)
                if ((ep - (prev2[0] as Long)) <= 129600L && curPtVal > prev1Val && prev1Val >= (prev2[1] as Long)) {
                    isJump2 = isTwoStepBatteryReplacementJump((prev2[1] as Long), curPtVal)
                }
            }
            if (isJump1 || isJump2) {
                fullCycleStartIdx = i
                if (cycleStartIdx < 0 || cycleStartIdx < i) cycleStartIdx = i
                break
            }
        }
    }
    if (cycleStartIdx < 0) cycleStartIdx = fullCycleStartIdx
    if (startIdx < fullCycleStartIdx) fullCycleStartIdx = startIdx
    if (startIdx < cycleStartIdx) cycleStartIdx = startIdx

    Double histPrevRate = (fullCycleStartIdx >= 2) ? extractCompletedCycleDrainRate(rawPts, fullCycleStartIdx - 1) : null

    List<Long> tailStored = rawPts.get(rawSz - 1)
    boolean appendLive = ((nowSec - (tailStored[0] as Long)) > 60L || (tailStored[1] as Long) != curVal)
    if (appendLive && isBatteryReplacementJump((tailStored[1] as Long), curVal)) {
        Double justEndedRate = extractCompletedCycleDrainRate(rawPts, rawSz - 1)
        return emptyRes + [histPrevCycleRate: justEndedRate]
    }
    int effectiveCount = (rawSz - cycleStartIdx) + (appendLive ? 1 : 0)
    if (effectiveCount < 2) {
        return emptyRes + [histPrevCycleRate: histPrevRate]
    }

    // Track full current-cycle span, drop, and daily medians (for Tier 1 >45d Stable devices)
    long tzOffSec = (tz != null) ? (long) (tz.getOffset(nowSec * 1000L).intdiv(1000L)) : 0L
    Map<Long, List<List<Long>>> fullByDay = new LinkedHashMap<Long, List<List<Long>>>()
    long fullFirstEp = -1L
    long fullLastEp = -1L
    long fullMaxHeadVal = curVal
    int headCheckLimit = Math.min(rawSz, fullCycleStartIdx + 5)
    for (int i = fullCycleStartIdx; i < rawSz; i++) {
        List<Long> pt = rawPts.get(i)
        long ep = (pt[0] as Long)
        if (ep > nowSec + 120L) continue
        if (fullFirstEp < 0L) fullFirstEp = ep
        fullLastEp = ep
        if (i < headCheckLimit && (pt[1] as Long) > fullMaxHeadVal) fullMaxHeadVal = (pt[1] as Long)
        long dKey = (ep + tzOffSec).intdiv(86400L)
        List<List<Long>> fBucket = fullByDay.get(dKey)
        if (fBucket == null) { fBucket = new ArrayList<List<Long>>(); fullByDay.put(dKey, fBucket) }
        fBucket.add(pt)
    }
    if (appendLive) {
        if (fullFirstEp < 0L) fullFirstEp = nowSec
        fullLastEp = nowSec
        long liveDayKey = (nowSec + tzOffSec).intdiv(86400L)
        List<List<Long>> fLive = fullByDay.get(liveDayKey)
        if (fLive == null) { fLive = new ArrayList<List<Long>>(); fullByDay.put(liveDayKey, fLive) }
        fLive.add([nowSec, curVal])
    }
    double fullSpanDays = (fullFirstEp > 0L && fullLastEp > fullFirstEp) ? ((double) (fullLastEp - fullFirstEp) / 86400.0d) : 0.0d
    double fullDropPct = (double) Math.max(0L, fullMaxHeadVal - curVal)

    long cutoff45Sec = Math.max((rawPts.get(cycleStartIdx)[0] as Long), nowSec - (45L * 86400L))
    Map<Long, List<List<Long>>> byDay = new LinkedHashMap<Long, List<List<Long>>>()
    long firstEp = -1L
    long lastEp = -1L
    for (int i = cycleStartIdx; i < rawSz; i++) {
        List<Long> pt = rawPts.get(i)
        long ep = (pt[0] as Long)
        if (ep < cutoff45Sec || ep > nowSec + 120L) continue
        if (firstEp < 0L) firstEp = ep
        lastEp = ep
        long dKey = (ep + tzOffSec).intdiv(86400L)
        List<List<Long>> bucket = byDay.get(dKey)
        if (bucket == null) {
            bucket = new ArrayList<List<Long>>()
            byDay.put(dKey, bucket)
        }
        bucket.add(pt)
    }
    if (appendLive) {
        if (firstEp < 0L) firstEp = nowSec
        lastEp = nowSec
        long liveDayKey = (nowSec + tzOffSec).intdiv(86400L)
        List<List<Long>> liveBucket = byDay.get(liveDayKey)
        if (liveBucket == null) {
            liveBucket = new ArrayList<List<Long>>()
            byDay.put(liveDayKey, liveBucket)
        }
        liveBucket.add([nowSec, curVal])
    }

    double spanDays = (firstEp > 0L && lastEp > firstEp) ? ((double) (lastEp - firstEp) / 86400.0d) : 0.0d
    if (byDay.size() < minCollectDays || spanDays < minCollectSpanDays) {
        return emptyRes + [
            trendSpanDays    : Math.round(spanDays * 10.0d) / 10.0d,
            fullCycleSpanDays: Math.round(fullSpanDays * 10.0d) / 10.0d,
            fullCycleDropPct : fullDropPct,
            histPrevCycleRate: histPrevRate
        ]
    }

    List<List<Double>> daily30 = new ArrayList<List<Double>>()
    List<List<Double>> daily14 = new ArrayList<List<Double>>()
    double cut30Days = -30.5d
    double cut14Days = -14.5d

    List<Long> dayKeys = new ArrayList<Long>(byDay.keySet())
    dayKeys.sort()
    for (int i = 0; i < dayKeys.size(); i++) {
        List<List<Long>> b = byDay.get(dayKeys[i])
        int bn = b.size()
        double sumEp = 0.0d
        List<Double> vals = new ArrayList<Double>(bn)
        for (int j = 0; j < bn; j++) {
            sumEp += (double) b[j][0]
            vals.add((double) b[j][1])
        }
        vals.sort()
        double medVal = (bn % 2 == 1) ? vals[(int) ((bn - 1) / 2)] : ((vals[(int) (bn / 2) - 1] + vals[(int) (bn / 2)]) * 0.5d)
        double relDays = ((sumEp / (double) bn) - (double) nowSec) / 86400.0d
        if (relDays >= cut30Days) daily30.add([relDays, medVal])
        if (relDays >= cut14Days) daily14.add([relDays, medVal])
    }

    if (daily30.size() < minCollectDays) {
        return emptyRes + [
            trendSpanDays    : Math.round(spanDays * 10.0d) / 10.0d,
            fullCycleSpanDays: Math.round(fullSpanDays * 10.0d) / 10.0d,
            fullCycleDropPct : fullDropPct,
            histPrevCycleRate: histPrevRate
        ]
    }

    double slopePerDay = computeWideBaselineSlopePerDay(daily30)
    if (daily14.size() >= 4 && (daily14[daily14.size() - 1][0] - daily14[0][0]) >= 3.0d) {
        double slope14 = computeWideBaselineSlopePerDay(daily14)
        if (slope14 < slopePerDay - 0.10d && daily14[daily14.size() - 1][1] < daily14[0][1]) {
            slopePerDay = Math.min(slopePerDay, (slope14 * 0.75d) + (slopePerDay * 0.25d))
        }
    }

    double minSlopeFloor = Math.max(0.002d, Math.min(0.01d, (drainingRateWk / 7.0d) * 0.5d))
    double drainPerDay = (slopePerDay < -minSlopeFloor) ? (-slopePerDay) : 0.0d
    drainPerDay = Math.round(drainPerDay * 10000.0d) / 10000.0d
    double drainPerWeek = drainPerDay * 7.0d

    Double daysToCrit = null
    if (currentPct <= critThr) {
        daysToCrit = 0.0d
    } else if (drainPerWeek >= drainingRateWk && drainPerDay > 0.0001d) {
        double rawDtc = ((double) (currentPct - critThr)) / drainPerDay
        daysToCrit = Math.min(3650.0d, Math.round(rawDtc * 10.0d) / 10.0d)
    }

    String tState = "stable"
    int tSev = 1
    if (drainPerWeek >= fastRateWk) {
        tState = "fast"
        tSev = 3
    } else if (drainPerWeek >= drainingRateWk) {
        tState = "draining"
        tSev = 2
    }

    // Compute Tier 1 full-cycle slope when 30d window is Stable
    double fullCycleRate = (tState == "stable" && drainPerDay >= 0.002d) ? drainPerDay : 0.0d
    if (tState == "stable" && fullCycleRate < 0.002d && fullSpanDays > 30.5d && fullByDay.size() >= 4) {
        List<Long> fKeys = new ArrayList<Long>(fullByDay.keySet())
        fKeys.sort()
        List<List<Double>> dailyFull = new ArrayList<List<Double>>(fKeys.size())
        for (int i = 0; i < fKeys.size(); i++) {
            List<List<Long>> fb = fullByDay.get(fKeys[i])
            int fbn = fb.size()
            double fSumEp = 0.0d
            List<Double> fVals = new ArrayList<Double>(fbn)
            for (int j = 0; j < fbn; j++) {
                fSumEp += (double) fb[j][0]
                fVals.add((double) fb[j][1])
            }
            fVals.sort()
            double fMed = (fbn % 2 == 1) ? fVals[(int) ((fbn - 1) / 2)] : ((fVals[(int) (fbn / 2) - 1] + fVals[(int) (fbn / 2)]) * 0.5d)
            double fRelDays = ((fSumEp / (double) fbn) - (double) nowSec) / 86400.0d
            dailyFull.add([fRelDays, fMed])
        }
        double fullSlope = computeWideBaselineSlopePerDay(dailyFull)
        if (-fullSlope >= 0.002d) {
            fullCycleRate = Math.round((-fullSlope) * 10000.0d) / 10000.0d
        } else if (fullDropPct >= 1.0d && fullSpanDays >= 14.0d) {
            fullCycleRate = Math.round(((fullDropPct / fullSpanDays) * 0.85d) * 10000.0d) / 10000.0d
        }
    }

    return [
        trendState          : tState,
        trendSeverity       : tSev,
        drainPerDay         : drainPerDay,
        daysToCritical      : daysToCrit,
        trendSpanDays       : Math.round(spanDays * 10.0d) / 10.0d,
        fullCycleSpanDays   : Math.round(fullSpanDays * 10.0d) / 10.0d,
        fullCycleDropPct    : fullDropPct,
        fullCycleDrainPerDay: fullCycleRate,
        histPrevCycleRate   : histPrevRate
    ]
}

List<List<Long>> buildCompactSparklinePoints(List<List<Long>> fullPts, long sparkCutoffSec, Integer currentPct, long nowSec) {
    List<List<Long>> windowPts = new ArrayList<List<Long>>()
    if (fullPts != null && !fullPts.isEmpty()) {
        int sz = fullPts.size()
        int firstInWin = sz
        for (int i = sz - 1; i >= 0; i--) {
            if ((fullPts.get(i)[0] as Long) >= sparkCutoffSec) {
                firstInWin = i
            } else {
                break
            }
        }
        List<Long> carry = (firstInWin > 0) ? fullPts.get(firstInWin - 1) : null
        for (int i = firstInWin; i < sz; i++) {
            List<Long> p = fullPts.get(i)
            windowPts.add([p[0] as Long, p[1] as Long])
        }
        if (carry != null && (windowPts.isEmpty() || (windowPts.get(0)[0] as Long) > sparkCutoffSec + 3600L)) {
            windowPts.add(0, [sparkCutoffSec, (carry[1] as Long)])
        } else if (windowPts.isEmpty()) {
            List<Long> tail = fullPts.get(sz - 1)
            windowPts.add([tail[0] as Long, tail[1] as Long])
        }
    }
    if (currentPct != null) {
        long clamped = (long) Math.max(0, Math.min(100, currentPct))
        if (windowPts.isEmpty()) {
            windowPts.add([Math.max(1L, nowSec - 86400L), clamped])
            windowPts.add([nowSec, clamped])
        } else {
            List<Long> lastP = windowPts.get(windowPts.size() - 1)
            if ((nowSec - (lastP[0] as Long)) > 60L || (lastP[1] as Long) != clamped) {
                windowPts.add([nowSec, clamped])
            } else if (windowPts.size() == 1) {
                windowPts.add(0, [Math.max(1L, (lastP[0] as Long) - 86400L), (lastP[1] as Long)])
            }
        }
    }
    if (windowPts.size() <= 20) return windowPts
    List<List<Long>> sampled = new ArrayList<List<Long>>(20)
    sampled.add(windowPts.get(0))
    double step = (double) (windowPts.size() - 1) / 19.0d
    for (int i = 1; i < 19; i++) {
        int idx = Math.min(windowPts.size() - 2, Math.max(1, (int) Math.round(i * step)))
        sampled.add(windowPts.get(idx))
    }
    sampled.add(windowPts.get(windowPts.size() - 1))
    return sampled
}

Map buildBatteryHistoryApiPayload(def filterDevSpec = null, Integer filterDays = null) {
    Set<String> filterIds = new LinkedHashSet<String>()
    if (filterDevSpec instanceof Collection) {
        for (def x : (Collection) filterDevSpec) {
            String s = (x ?: "").toString().trim()
            if (s) filterIds.add(s)
        }
    } else if (filterDevSpec != null) {
        String s = filterDevSpec.toString().trim()
        if (s) filterIds.add(s)
    }
    List<Object> monitored = getMonitoredBatteryDevicesSorted()
    Map store = ensureBatteryHistoryInitialized(monitored)
    Map<String, List<List<Long>>> seriesMap = (store?.series instanceof Map) ? (Map<String, List<List<Long>>>) store.series : [:]
    long nowSec = (long) (now() / 1000L)
    int retDays = getHistoryRetentionDays()
    int reqDays = (filterDays != null && filterDays > 0) ? Math.min(retDays, filterDays) : retDays
    long cutoffSec = Math.max(0L, nowSec - ((long) reqDays * 86400L))

    Map<String, List<List<Long>>> outSeries = new LinkedHashMap<String, List<List<Long>>>()
    Map<String, List<List<Long>>> outSwaps = new LinkedHashMap<String, List<List<Long>>>()
    for (def dev : monitored) {
        String id = dev?.id?.toString()?.trim()
        if (!id) continue
        if (!filterIds.isEmpty() && !filterIds.contains(id)) continue
        List<List<Long>> src = seriesMap.get(id) ?: []
        List<List<Long>> sliced = new ArrayList<List<Long>>()
        List<Long> carry = null
        for (List<Long> p : src) {
            long ep = (p[0] as Long)
            if (ep < cutoffSec) {
                carry = p
            } else {
                sliced.add([ep, (p[1] as Long)])
            }
        }
        if (carry != null && (sliced.isEmpty() || (sliced.get(0)[0] as Long) > cutoffSec + 3600L)) {
            sliced.add(0, [cutoffSec, (carry[1] as Long)])
        }
        Integer curPct = null
        try { curPct = parseIntOrNull(dev.currentValue("battery")) } catch (Exception ignored) {}
        if (curPct != null) {
            long clamped = (long) Math.max(0, Math.min(100, curPct))
            if (sliced.isEmpty()) {
                sliced.add([Math.max(1L, nowSec - 86400L), clamped])
                sliced.add([nowSec, clamped])
            } else {
                List<Long> tail = sliced.get(sliced.size() - 1)
                if ((nowSec - (tail[0] as Long)) > 60L || (tail[1] as Long) != clamped) {
                    sliced.add([nowSec, clamped])
                }
            }
        }
        outSeries.put(id, sliced)
        List<List<Long>> devSwaps = extractBatterySwapsFromSeries(src, curPct, nowSec).findAll { List<Long> sw -> (sw[0] as Long) >= cutoffSec }
        if (!devSwaps.isEmpty()) {
            outSwaps.put(id, devSwaps)
        }
    }

    return [
        ok                  : true,
        nowSec              : nowSec,
        retentionDays       : retDays,
        graphSmoothing      : getGraphSmoothingSetting(),
        graphYScale         : getGraphYScaleSetting(),
        trendRateUnit       : getTrendRateUnitSetting(),
        fastDrainRatePerWeek: getFastDrainRatePerWeek(),
        drainingRatePerWeek : getDrainingRatePerWeek(),
        collectingMinDays   : getCollectingMinDays(),
        replacementBadgeDays: getReplacementBadgeDays(),
        requestedDays       : reqDays,
        lowThresholdPct     : getLowThresholdPct(),
        criticalThresholdPct: getCriticalThresholdPct(),
        series              : outSeries,
        swaps               : outSwaps
    ]
}
