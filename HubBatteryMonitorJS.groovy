library(
    name: "HubBatteryMonitorJS",
    namespace: "rcHubBatteryMonitor",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Main-Page Interactive UI2 Battery DataTable Controller, Automatic Device Pool Sync, Inline Battery Type/Qty Saving, and Config Page Modern Pickers for Hub Battery Monitor."
)

// ============================================================================
// MAIN-PAGE DASHBOARD & BATTERY DATATABLE CONTROLLER BUNDLE
// ============================================================================

String getParentDashboardBundleJs() {
    return getCachedStaticString("parentDashboardBundleJs") {
        StringBuilder b = new StringBuilder(81920)
        b.append("(function(){\n")
        b.append(getSharedJsPrelude())
        b.append("\nwindow._rcMountBatteryMonitorMain_${STATIC_BUNDLE_VERSION}=function(BOOT){\n")
        b.append(getParentMainControllerJs())
        b.append("\n};\n})();")
        return b.toString()
    }
}

String getParentMainControllerJs() {
    return '''
  if (typeof window._rcBatteryMonitorSpaCleanup === "function") {
    try { window._rcBatteryMonitorSpaCleanup(); } catch (eClean) {}
  }
  if (typeof window._rcBatteryCompareSpaCleanup === "function") {
    try { window._rcBatteryCompareSpaCleanup(); } catch (eCmpClean) {}
  }
  var staleBackWrap = document.getElementById("rcBackToParentWrap");
  if (staleBackWrap && staleBackWrap.parentNode) staleBackWrap.parentNode.removeChild(staleBackWrap);

  BOOT = BOOT || {};
  var snap = BOOT.initialData || {};
  var state = {
    data: snap,
    showBatteryType: Boolean(snap.showBatteryType === true),
    devices: Array.isArray(snap.devices) ? snap.devices : [],
    rooms: Array.isArray(snap.rooms) ? snap.rooms : [],
    deviceTypeCatalog: Array.isArray(snap.deviceTypeCatalog) ? snap.deviceTypeCatalog : [],
    typeCatalog: Array.isArray(snap.batteryTypeCatalog) ? snap.batteryTypeCatalog : [],
    trendUnit: String(snap.trendRateUnit || "week"),
    filters: {
      search: "",
      driver: "",
      deviceType: "",
      status: "all",
      trend: "",
      room: "",
      batteryExpr: "",
      batteryType: "",
      activity: ""
    },
    sortCol: "name",
    sortDir: 1,
    headerBuiltForTypeFlag: null,
    batComboCtrl: null,
    isReloading: false
  };

  function esc(s) { return escapeHtml(s); }
  function el(id) { return document.getElementById(id); }

  function isHubSessionRespValid(r, requireJson) {
    if (!r || !r.ok) return false;
    if (r.redirected && r.url && r.url.indexOf("/login") !== -1) return false;
    if (requireJson) {
      var ct = (r.headers && r.headers.get) ? String(r.headers.get("content-type") || "").toLowerCase() : "";
      if (ct.indexOf("text/html") !== -1 || (ct && ct.indexOf("json") === -1)) return false;
    }
    return true;
  }

  function apiUrl(path) {
    var base = String(BOOT.apiBase || ("/apps/api/" + BOOT.appId));
    var sep = path.indexOf("?") >= 0 ? "&" : "?";
    return base + path + sep + "access_token=" + encodeURIComponent(String(BOOT.accessToken || ""));
  }

  function showInlineStatus(msg, isError) {
    var box = el("hbmInlineSaveStatusTxt");
    if (!box) return;
    if (box._hbmTimer) clearTimeout(box._hbmTimer);
    box.textContent = String(msg || "");
    box.style.color = isError ? "var(--red-600, #dc2626)" : "var(--green-600, #16a34a)";
    if (msg) {
      box._hbmTimer = setTimeout(function() {
        box.textContent = "";
      }, 3400);
    }
  }

  function fetchCapabilityDeviceIds(cap) {
    return fetch("/device/listJson?capability=" + encodeURIComponent(cap), { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return isHubSessionRespValid(r, true) ? r.json() : []; })
      .then(function(rows) {
        var ids = [];
        if (Array.isArray(rows)) {
          rows.forEach(function(r) {
            var id = Array.isArray(r) ? String(r[0] || "").trim() : String((r && r.id) || "").trim();
            if (id) ids.push(id);
          });
        }
        ids.sort();
        return ids;
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Device discovery failed:", err && err.message ? err.message : err);
        return [];
      });
  }

  function seedInlineDeviceInputsAndCommit() {
    var catalog = Array.isArray(BOOT.seedPoolCatalog) ? BOOT.seedPoolCatalog : [];
    if (catalog.length === 0 || !BOOT.appId) return Promise.resolve(false);
    return Promise.all(catalog.map(function(cat) {
      return fetchCapabilityDeviceIds(cat.cap).then(function(ids) {
        var csv = ids.join(",");
        document.querySelectorAll('input[name="settings[' + cat.input + ']"]').forEach(function(h) {
          h.value = csv;
          h.setAttribute("value", csv);
        });
        var sel = document.querySelector('select[name="settings[' + cat.input + ']"], select[name="' + cat.input + '"]');
        if (sel && sel.options) {
          var want = {};
          ids.forEach(function(id) { want[id] = true; });
          for (var i = 0; i < sel.options.length; i++) {
            sel.options[i].selected = Boolean(want[String(sel.options[i].value || "").trim()]);
          }
        }
      });
    })).then(function() {
      var flagIn = document.querySelector('input[name="settings[devicePoolConfiguredFlag]"]');
      if (flagIn) { flagIn.value = "true"; if (flagIn.type === "checkbox") flagIn.checked = true; }
      return window.commitHubitatAppFormNow ? window.commitHubitatAppFormNow(BOOT.appId) : false;
    });
  }

  function syncBackgroundDevicePoolViaHiddenPage() {
    var catalog = Array.isArray(BOOT.seedPoolCatalog) ? BOOT.seedPoolCatalog : [];
    if (catalog.length === 0 || !BOOT.appId) return Promise.resolve(false);
    var basePath = "/installedapp/configure/" + BOOT.appId + "/mainPage?syncDevices=1";
    return fetch(basePath, { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return isHubSessionRespValid(r, false) ? r.text() : ""; })
      .then(function(html) {
        if (!html || html.indexOf('action="/login"') >= 0) return false;
        var doc = new DOMParser().parseFromString(html, "text/html");
        var form = doc.querySelector('form[action*="/installedapp/"]') || doc.getElementById("formApp") || doc.querySelector("form");
        if (!form) return false;
        var bodyParams = new URLSearchParams();
        new FormData(form).forEach(function(val, key) {
          if (typeof val === "string") bodyParams.append(key, val);
        });
        return Promise.all(catalog.map(function(cat) {
          return fetchCapabilityDeviceIds(cat.cap).then(function(ids) {
            bodyParams.delete("settings[" + cat.input + "]");
            ids.forEach(function(id) { bodyParams.append("settings[" + cat.input + "]", id); });
          });
        })).then(function() {
          bodyParams.set("settings[devicePoolConfiguredFlag]", "true");
          bodyParams.set("id", String(BOOT.appId));
          bodyParams.set("formAction", "update");
          if (!bodyParams.get("_action_update")) bodyParams.set("_action_update", "Done");
          return fetch("/installedapp/update/json", {
            method: "POST",
            credentials: "same-origin",
            headers: { "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8", "X-Requested-With": "XMLHttpRequest" },
            body: bodyParams.toString()
          }).then(function(r2) { return isHubSessionRespValid(r2, false); });
        });
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Background pool sync failed:", err && err.message ? err.message : err);
        return false;
      });
  }

  function checkForNewlyAddedBatteryDevices() {
    return fetchCapabilityDeviceIds("capability.battery").then(function(liveIds) {
      var expectedPoolCnt = Number((state.data && state.data.poolCount) || 0);
      if (liveIds.length === 0) return false;
      if (expectedPoolCnt === 0 || liveIds.length !== expectedPoolCnt) {
        var syncFn = BOOT.inlinePoolSync ? seedInlineDeviceInputsAndCommit : syncBackgroundDevicePoolViaHiddenPage;
        return syncFn().then(function(ok) {
          if (ok) return reloadBootstrapData(false);
          return false;
        });
      }
      return false;
    });
  }
''' + "\n" + '''
  function hasAnyActiveFilter() {
    var f = state.filters;
    return Boolean(
      String(f.search || "").trim() !== "" ||
      f.driver !== "" ||
      f.deviceType !== "" ||
      (f.status && f.status !== "all") ||
      f.trend !== "" ||
      f.room !== "" ||
      String(f.batteryExpr || "").trim() !== "" ||
      (state.showBatteryType && f.batteryType !== "") ||
      f.activity !== ""
    );
  }

  function lookupDevTypeIcon(lbl) {
    var needle = String(lbl || "").trim().toLowerCase();
    for (var i = 0; i < state.deviceTypeCatalog.length; i++) {
      var m = state.deviceTypeCatalog[i];
      if (m && String(m.label || "").toLowerCase() === needle) return m.icon || "fa-microchip";
    }
    return "fa-microchip";
  }

  function syncFilterDropdownOptions() {
    ensureHeaderStructureBuilt();
    var drvSel = el("hbmDriverFilter");
    if (drvSel) {
      var curDrv = state.filters.driver;
      var drvMap = {};
      state.devices.forEach(function(d) {
        var dn = String(d.driver || "").trim();
        if (dn) drvMap[dn] = true;
      });
      var sortedDrvs = Object.keys(drvMap).sort(natCmp);
      var dHtml = '<option value="" data-icon="fa-microchip" data-icon-cls="is-muted">All Drivers</option>';
      sortedDrvs.forEach(function(dn) {
        dHtml += '<option value="' + esc(dn) + '" data-icon="fa-microchip"' + (curDrv === dn ? " selected" : "") + '>' + esc(dn) + '</option>';
      });
      drvSel.innerHTML = dHtml;
      if (drvSel.value !== curDrv) state.filters.driver = drvSel.value || "";
    }

    var devTypeSel = el("hbmDevTypeFilter");
    if (devTypeSel) {
      var curDt = state.filters.deviceType;
      var usedDtMap = {};
      state.devices.forEach(function(d) {
        var dt = String(d.deviceType || "Other").trim();
        if (dt) usedDtMap[dt] = true;
      });
      var usedDts = Object.keys(usedDtMap).sort(natCmp);
      var dtHtml = '<option value="" data-icon="fa-shapes" data-icon-cls="is-muted">All Types</option>';
      usedDts.forEach(function(dt) {
        var ic = lookupDevTypeIcon(dt);
        dtHtml += '<option value="' + esc(dt) + '" data-icon="' + esc(ic) + '"' + (curDt === dt ? " selected" : "") + '>' + esc(dt) + '</option>';
      });
      devTypeSel.innerHTML = dtHtml;
      if (devTypeSel.value !== curDt) state.filters.deviceType = devTypeSel.value || "";
    }

    var roomSel = el("hbmRoomFilter");
    if (roomSel) {
      var curRoom = state.filters.room;
      var rHtml = '<option value="" data-icon="fa-bed-front" data-icon-cls="is-muted">All Rooms</option>';
      var hasUnassigned = state.devices.some(function(d) { return !d.room; });
      state.rooms.forEach(function(rm) {
        rHtml += '<option value="' + esc(rm) + '" data-icon="fa-bed-front"' + (curRoom === rm ? " selected" : "") + '>' + esc(rm) + '</option>';
      });
      if (hasUnassigned) {
        rHtml += '<option value="__unassigned__" data-icon="fa-bed-front" data-icon-cls="is-muted"' + (curRoom === "__unassigned__" ? " selected" : "") + '>Unassigned</option>';
      }
      roomSel.innerHTML = rHtml;
      if (roomSel.value !== curRoom) state.filters.room = roomSel.value || "";
    }

    var typeSel = el("hbmTypeFilter");
    if (typeSel && state.showBatteryType) {
      var curType = state.filters.batteryType;
      var usedTypesMap = {};
      var hasUntyped = false;
      state.devices.forEach(function(d) {
        if (d.batteryType) usedTypesMap[d.batteryType] = true;
        else hasUntyped = true;
      });
      var usedTypes = Object.keys(usedTypesMap).sort(natCmp);
      var tHtml = '<option value="" data-icon="fa-battery-full" data-icon-cls="is-muted">All Battery Types</option>';
      usedTypes.forEach(function(tp) {
        tHtml += '<option value="' + esc(tp) + '" data-icon="fa-battery-full"' + (curType === tp ? " selected" : "") + '>' + esc(tp) + '</option>';
      });
      if (hasUntyped) {
        tHtml += '<option value="__unassigned__" data-icon="fa-battery-slash" data-icon-cls="is-muted"' + (curType === "__unassigned__" ? " selected" : "") + '>Unassigned Type</option>';
      }
      typeSel.innerHTML = tHtml;
      if (typeSel.value !== curType) state.filters.batteryType = typeSel.value || "";
    }

    if (window.initHubitatPrimeDropdowns && el("batteryThead")) {
      window.initHubitatPrimeDropdowns(el("batteryThead"));
    }
    syncHeaderFilterVisualStates();
  }

  function syncHeaderFilterVisualStates() {
    var f = state.filters;
    var sIn = el("hbmSearchInput");
    var sClr = el("hbmSearchClearBtn");
    if (sIn) sIn.classList.toggle("is-filled", String(f.search || "").trim() !== "");
    if (sClr) sClr.style.display = String(f.search || "").trim() !== "" ? "inline-flex" : "none";

    if (state.batComboCtrl) state.batComboCtrl.sync();

    [["hbmTrendFilter", f.trend], ["hbmDriverFilter", f.driver], ["hbmDevTypeFilter", f.deviceType], ["hbmRoomFilter", f.room], ["hbmTypeFilter", f.batteryType], ["hbmActivityFilter", f.activity]].forEach(function(pair) {
      var sel = el(pair[0]);
      if (!sel) return;
      if (sel.value !== String(pair[1] || "")) {
        sel.value = String(pair[1] || "");
      }
      sel.classList.toggle("is-filled", sel.value !== "");
      if (sel._pvSync) sel._pvSync();
    });

    var rstBtn = el("resetFiltersBtn");
    if (rstBtn) rstBtn.classList.toggle("rc-filter-toggle-active", hasAnyActiveFilter());
  }

  function updateKpiAndRollupUi() {
    var d = state.data || {};
    var c = d.counts || {};
    var total = Number(c.total || 0);
    var okCnt = Number(c.ok || 0);
    var critCnt = Number(c.critical || 0);
    var lowCnt = Number(c.low || 0);
    var staleCnt = Number(c.stale || 0);
    var roomCnt = Number(c.rooms || 0);
    var lowCritCnt = critCnt + lowCnt;
    var lowThr = Number(d.lowThresholdPct || 25);
    var staleHrs = Number(d.staleHours || 24);

    var mCnt = el("kpiMonitoredCnt");
    if (mCnt) mCnt.textContent = String(total);
    var mSub = el("kpiMonitoredSub");
    if (mSub) mSub.innerHTML = roomCnt + " room" + (roomCnt === 1 ? "" : "s") + " &middot; " + okCnt + " healthy";

    var aCnt = el("kpiAttentionCnt");
    if (aCnt) aCnt.textContent = String(lowCritCnt);
    var aSub = el("kpiAttentionSub");
    if (aSub) {
      aSub.innerHTML = (lowCritCnt === 0)
        ? ("All batteries above " + lowThr + "%")
        : (critCnt + " critical &middot; " + lowCnt + " low");
    }
    var aWrap = el("kpiAttentionIconWrap");
    var aIco = el("kpiAttentionIcon");
    if (aWrap && aIco) {
      var bCls = (critCnt > 0) ? "p-tag p-tag-danger" : ((lowCnt > 0) ? "p-tag p-tag-warning" : "reliability-healthy-icon");
      var iCls = (critCnt > 0) ? "fa-battery-empty" : ((lowCnt > 0) ? "fa-battery-quarter" : "fa-circle-check");
      aWrap.className = "flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem " + bCls;
      aIco.className = "fa-regular " + iCls + " text-xl";
    }

    var sCnt = el("kpiStaleCnt");
    if (sCnt) sCnt.textContent = String(staleCnt);
    var sSub = el("kpiStaleSub");
    if (sSub) {
      sSub.innerHTML = (staleCnt === 0)
        ? ("All devices active within " + staleHrs + "h")
        : (staleCnt + " offline or silent &gt; " + staleHrs + "h");
    }
    var sWrap = el("kpiStaleIconWrap");
    var sIco = el("kpiStaleIcon");
    if (sWrap && sIco) {
      var sbCls = (staleCnt > 0) ? "p-tag p-tag-warning" : "reliability-healthy-icon";
      var siCls = (staleCnt > 0) ? "fa-clock" : "fa-circle-check";
      sWrap.className = "flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem " + sbCls;
      sIco.className = "fa-regular " + siCls + " text-xl";
    }

    var k2 = el("kpiAttentionCard");
    var k3 = el("kpiStaleCard");
    if (k2) k2.classList.toggle("is-kpi-active", state.filters.status === "needs_battery");
    if (k3) k3.classList.toggle("is-kpi-active", state.filters.status === "stale");

    var bar = el("hbmShoppingRollupBar");
    if (bar) {
      var rollup = Array.isArray(d.replacementRollup) ? d.replacementRollup : [];
      var untypedNeed = Number(d.untypedNeedCount || 0);
      if (state.showBatteryType && (rollup.length > 0 || untypedNeed > 0)) {
        var chips = rollup.map(function(x) {
          return '<span class="rc-meta-pill"><strong>' + Number(x.count || 0) + '&times;</strong> ' + esc(x.type) + '</span>';
        }).join(" ");
        if (untypedNeed > 0) {
          chips += ' <span class="rc-meta-pill is-unassigned">' + untypedNeed + ' low/critical device' + (untypedNeed === 1 ? "" : "s") + ' unassigned</span>';
        }
        bar.innerHTML = '<i class="fa-regular fa-cart-shopping text-600"></i><strong class="mr-1">Replacement shopping list:</strong> ' + chips;
        bar.style.display = "flex";
      } else {
        bar.style.display = "none";
        bar.innerHTML = "";
      }
    }
  }

  function matchesBatteryExpr(pctVal, rawExpr) {
    var expr = String(rawExpr || "").trim().replace(/%/g, "").trim();
    if (!expr) return true;
    var low = expr.toLowerCase();
    if (low === "n/a" || low === "none" || low === "null") return (pctVal === null || pctVal === undefined);
    if (pctVal === null || pctVal === undefined) return false;
    var num = Number(pctVal);
    var rng = expr.match(/^(-?\\d+(?:\\.\\d+)?)\\s*-\\s*(-?\\d+(?:\\.\\d+)?)$/);
    if (rng) {
      var rMin = Number(rng[1]), rMax = Number(rng[2]);
      return num >= Math.min(rMin, rMax) && num <= Math.max(rMin, rMax);
    }
    var cmpM = expr.match(/^(<=|>=|!=|==|=|<|>)\\s*(-?\\d+(?:\\.\\d+)?)$/);
    if (cmpM) {
      var op = cmpM[1], target = Number(cmpM[2]);
      if (op === "<=") return num <= target;
      if (op === ">=") return num >= target;
      if (op === "<") return num < target;
      if (op === ">") return num > target;
      if (op === "!=") return num !== target;
      return num === target;
    }
    if (/^-?\\d+(?:\\.\\d+)?$/.test(expr)) {
      return String(num).indexOf(expr) === 0 || num === Number(expr);
    }
    return false;
  }

  function matchesActivityFilter(row, actKey) {
    if (!actKey) return true;
    if (actKey === "offline") return Boolean(row.isOffline === true);
    var nowMs = Number((state.data && state.data.generatedAt) || Date.now());
    var laMs = (row.lastActivityMs === null || row.lastActivityMs === undefined) ? null : Number(row.lastActivityMs);
    var ageHrs = (laMs !== null) ? ((nowMs - laMs) / 3600000.0) : 999999;
    if (actKey === "le_1") return !row.isOffline && ageHrs <= 1;
    if (actKey === "le_6") return !row.isOffline && ageHrs <= 6;
    if (actKey === "le_24") return !row.isOffline && ageHrs <= 24;
    if (actKey === "gt_12") return Boolean(row.isOffline) || ageHrs > 12;
    if (actKey === "gt_24") return Boolean(row.isOffline) || ageHrs > 24;
    return true;
  }

  function matchesFilters(row) {
    var st = state.filters.status;
    if (st === "attention" && !row.needsAttention) return false;
    if (st === "needs_battery" && !row.needsBattery) return false;
    if (st === "critical" && !row.isCritical) return false;
    if (st === "low" && !row.isLow) return false;
    if (st === "stale" && !row.isStale) return false;
    if (st === "ok" && (row.needsAttention || row.isUnknown)) return false;

    var tf = state.filters.trend;
    if (tf === "fast" && row.trendState !== "fast") return false;
    if (tf === "draining" && !(Number(row.drainPerDay || 0) > 0)) return false;
    if (tf === "stable" && row.trendState !== "stable") return false;
    if (tf === "collecting" && row.trendState !== "collecting") return false;

    if (state.filters.driver && String(row.driver || "") !== state.filters.driver) return false;
    if (state.filters.deviceType && String(row.deviceType || "Other") !== state.filters.deviceType) return false;

    var rm = state.filters.room;
    if (rm === "__unassigned__") {
      if (row.room) return false;
    } else if (rm && row.room !== rm) {
      return false;
    }

    if (!matchesBatteryExpr(row.batteryPct, state.filters.batteryExpr)) return false;

    if (state.showBatteryType) {
      var tp = state.filters.batteryType;
      if (tp === "__unassigned__") {
        if (row.batteryType) return false;
      } else if (tp && row.batteryType !== tp) {
        return false;
      }
    }

    if (!matchesActivityFilter(row, state.filters.activity)) return false;

    var q = String(state.filters.search || "").trim().toLowerCase();
    if (q) {
      var typeHay = state.showBatteryType ? (" " + String(row.batteryType || "")) : "";
      var hay = (String(row.name || "") + " " + String(row.room || "") + " " + String(row.deviceType || "") + typeHay + " " + String(row.statusLabel || "") + " " + String(row.driver || "")).toLowerCase();
      if (hay.indexOf(q) === -1) return false;
    }
    return true;
  }
''' + "\n" + '''
  function compareRows(a, b) {
    var col = state.sortCol;
    var dir = state.sortDir;
    var cmp = 0;
    if (col === "room") {
      if (!a.room && b.room) return 1;
      if (a.room && !b.room) return -1;
      cmp = natCmp(a.room, b.room);
    } else if (col === "deviceType") {
      cmp = natCmp(a.deviceType || "Other", b.deviceType || "Other");
    } else if (col === "battery") {
      cmp = Number(b.statusSeverity || 0) - Number(a.statusSeverity || 0);
      if (cmp === 0) {
        var pa = (a.batteryPct === null || a.batteryPct === undefined) ? -1 : Number(a.batteryPct);
        var pb = (b.batteryPct === null || b.batteryPct === undefined) ? -1 : Number(b.batteryPct);
        cmp = pa - pb;
      }
    } else if (col === "trend") {
      cmp = Number(b.drainPerDay || 0) - Number(a.drainPerDay || 0);
      if (cmp === 0) {
        cmp = Number(b.trendSeverity || 0) - Number(a.trendSeverity || 0);
      }
    } else if (col === "batteryType" && state.showBatteryType) {
      if (!a.batteryType && b.batteryType) return 1;
      if (a.batteryType && !b.batteryType) return -1;
      cmp = natCmp(a.batteryType, b.batteryType);
    } else if (col === "lastActivity") {
      var la = (a.lastActivityMs === null || a.lastActivityMs === undefined) ? 0 : Number(a.lastActivityMs);
      var lb = (b.lastActivityMs === null || b.lastActivityMs === undefined) ? 0 : Number(b.lastActivityMs);
      cmp = la - lb;
    } else {
      cmp = natCmp(a.name, b.name);
    }
    if (cmp !== 0) return cmp * dir;
    return natCmp(a.name, b.name);
  }

  function ensureHeaderStructureBuilt() {
    var thead = el("batteryThead");
    if (!thead) return;
    if (state.headerBuiltForTypeFlag === state.showBatteryType && thead.querySelector("tr.hbm-col-hdr-row")) {
      updateSortHeaderUi();
      return;
    }
    state.headerBuiltForTypeFlag = state.showBatteryType;

    var cols = [
      { key: "battery", label: "Battery Status", sortable: true, colCls: "hbm-col-battery" },
      { key: "trend", label: "Trend", sortable: true, colCls: "hbm-col-trend" },
      { key: "name", label: "Device", hasSub: true, sortable: true },
      { key: "deviceType", label: "Type", sortable: true },
      { key: "room", label: "Room", sortable: true }
    ];
    if (state.showBatteryType) {
      cols.push({ key: "batteryType", label: "Battery Type", sortable: true });
    }
    cols.push({ key: "lastActivity", label: "Last Activity", sortable: true });
    cols.push({ key: "graph", label: "Graph", sortable: false, colCls: "hbm-col-graph" });

    var trHdr = document.createElement("tr");
    trHdr.className = "hbm-col-hdr-row";
    cols.forEach(function(c) {
      var th = document.createElement("th");
      th.setAttribute("role", "columnheader");
      if (c.sortable !== false) {
        th.className = "rc-sortable-th p-sortable-column" + (c.colCls ? (" " + c.colCls) : "");
        th.setAttribute("data-sort-key", c.key);
        th.setAttribute("tabindex", "0");
        th.setAttribute("title", "Click to sort by " + c.label);
        th.innerHTML = '<div class="rc-th-inner"><span>' + esc(c.label) + '</span><i class="fa-regular fa-sort rc-sort-ico" aria-hidden="true"></i></div>' +
          (c.hasSub ? '<div id="hbmHdrDevSub" class="hbm-col-sub">&nbsp;</div>' : '');
        function toggleSort() {
          if (state.sortCol === c.key) {
            state.sortDir = state.sortDir * -1;
          } else {
            state.sortCol = c.key;
            state.sortDir = 1;
          }
          updateSortHeaderUi();
          renderTable();
        }
        th.addEventListener("click", toggleSort);
        th.addEventListener("keydown", function(e) {
          if (e.key === "Enter" || e.key === " ") { e.preventDefault(); toggleSort(); }
        });
      } else {
        if (c.colCls) th.className = c.colCls;
        th.innerHTML = '<div class="rc-th-inner"><span>' + esc(c.label) + '</span></div>';
      }
      trHdr.appendChild(th);
    });

    var trFlt = document.createElement("tr");
    trFlt.className = "hbm-col-flt-row";

    // 1. Battery Status combined filter (single PrimeVue dropdown with % expression box inside panel)
    var thBatFlt = document.createElement("th");
    thBatFlt.className = "hbm-col-battery";
    thBatFlt.innerHTML = '<div class="hbm-hdr-flt-group"><div id="hbmBatComboHost" class="hbm-hdr-flt-dd is-bat-combo"></div></div>';
    trFlt.appendChild(thBatFlt);

    // 2. Trend column filter (PrimeVue dropdown; display unit is configured on configPage)
    var thTrendFlt = document.createElement("th");
    thTrendFlt.className = "hbm-col-trend";
    thTrendFlt.innerHTML = '<div class="hbm-hdr-flt-group"><div class="hbm-hdr-flt-dd">' +
      '<select id="hbmTrendFilter" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by battery drain trend">' +
        '<option value="" data-icon="fa-filter" data-icon-cls="is-muted" selected>All Trends</option>' +
        '<option value="collecting" data-icon="fa-clock" data-icon-cls="is-muted">Collecting</option>' +
        '<option value="draining" data-icon="fa-arrow-down" data-icon-cls="is-low">Draining</option>' +
        '<option value="fast" data-icon="fa-triangle-exclamation" data-icon-cls="is-crit">Fast Drain</option>' +
        '<option value="stable" data-icon="fa-arrow-right" data-icon-cls="is-ok">Stable</option>' +
      '</select>' +
    '</div></div>';
    trFlt.appendChild(thTrendFlt);

    // 3. Device column filter: Search input (with magnifying-glass icon) + Driver dropdown (with microchip icon)
    var thDevFlt = document.createElement("th");
    thDevFlt.innerHTML = '<div class="hbm-hdr-flt-group">' +
      '<div class="hbm-hdr-in-wrap">' +
        '<i class="fa-regular fa-magnifying-glass hbm-hdr-in-ico" aria-hidden="true"></i>' +
        '<input type="text" id="hbmSearchInput" class="hbm-hdr-in" placeholder="Search..." value="' + esc(state.filters.search || "") + '" aria-label="Search device, room, driver">' +
        '<button type="button" id="hbmSearchClearBtn" class="hbm-hdr-clear-btn" title="Clear search" aria-label="Clear search"><i class="fa-regular fa-xmark"></i></button>' +
      '</div>' +
      '<div class="hbm-hdr-flt-dd">' +
        '<select id="hbmDriverFilter" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by driver">' +
          '<option value="" data-icon="fa-microchip" data-icon-cls="is-muted">All Drivers</option>' +
        '</select>' +
      '</div>' +
    '</div>';
    trFlt.appendChild(thDevFlt);

    // 3. Device Type column filter
    var thDevTypeFlt = document.createElement("th");
    thDevTypeFlt.innerHTML = '<div class="hbm-hdr-flt-group"><div class="hbm-hdr-flt-dd">' +
      '<select id="hbmDevTypeFilter" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by device type">' +
        '<option value="" data-icon="fa-shapes" data-icon-cls="is-muted">All Types</option>' +
      '</select>' +
    '</div></div>';
    trFlt.appendChild(thDevTypeFlt);

    // 4. Room column filter (with fa-bed-front icon)
    var thRoomFlt = document.createElement("th");
    thRoomFlt.innerHTML = '<div class="hbm-hdr-flt-group"><div class="hbm-hdr-flt-dd">' +
      '<select id="hbmRoomFilter" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by room">' +
        '<option value="" data-icon="fa-bed-front" data-icon-cls="is-muted">All Rooms</option>' +
      '</select>' +
    '</div></div>';
    trFlt.appendChild(thRoomFlt);

    // 4. Optional Battery Type column filter
    if (state.showBatteryType) {
      var thTypeFlt = document.createElement("th");
      thTypeFlt.innerHTML = '<div class="hbm-hdr-flt-group"><div class="hbm-hdr-flt-dd">' +
        '<select id="hbmTypeFilter" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by battery type">' +
          '<option value="" data-icon="fa-battery-full" data-icon-cls="is-muted">All Battery Types</option>' +
        '</select>' +
      '</div></div>';
      trFlt.appendChild(thTypeFlt);
    }

    // 5. Last Activity column filter (alphabetical options with icons)
    var thActFlt = document.createElement("th");
    thActFlt.innerHTML = '<div class="hbm-hdr-flt-group"><div class="hbm-hdr-flt-dd">' +
      '<select id="hbmActivityFilter" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by last activity">' +
        '<option value="" data-icon="fa-clock" data-icon-cls="is-muted" selected>All Activity</option>' +
        '<option value="le_1" data-icon="fa-circle-check" data-icon-cls="is-ok">Active &lt;= 1h</option>' +
        '<option value="le_6" data-icon="fa-circle-check" data-icon-cls="is-ok">Active &lt;= 6h</option>' +
        '<option value="le_24" data-icon="fa-circle-check" data-icon-cls="is-ok">Active &lt;= 24h</option>' +
        '<option value="offline" data-icon="fa-triangle-exclamation" data-icon-cls="is-stale">Offline Only</option>' +
        '<option value="gt_12" data-icon="fa-clock" data-icon-cls="is-low">Silent &gt; 12h</option>' +
        '<option value="gt_24" data-icon="fa-clock" data-icon-cls="is-stale">Silent &gt; 24h</option>' +
      '</select>' +
    '</div></div>';
    trFlt.appendChild(thActFlt);

    // 6. Graph column header action: Compare button
    var thGraphFlt = document.createElement("th");
    thGraphFlt.id = "thGraphFlt";
    thGraphFlt.className = "hbm-col-graph";
    thGraphFlt.innerHTML = '<div class="hbm-hdr-flt-group">' +
      '<button type="button" id="compareGraphsBtn" class="hbm-hdr-cmp-btn" title="Open Battery History Comparison sub-page for currently visible (filtered) devices">' +
        '<i class="fa-regular fa-chart-line" aria-hidden="true"></i><span>Compare</span>' +
      '</button>' +
    '</div>';
    trFlt.appendChild(thGraphFlt);

    thead.innerHTML = "";
    thead.appendChild(trHdr);
    thead.appendChild(trFlt);

    bindHeaderFilterEvents();
    updateSortHeaderUi();

    var tbl = el("batteryTable");
    if (tbl && trHdr.offsetHeight) {
      tbl.style.setProperty("--hbm-hdr-r1-h", trHdr.offsetHeight + "px");
    }
  }

  function updateSortHeaderUi() {
    var thead = el("batteryThead");
    if (!thead) return;
    thead.querySelectorAll("tr.hbm-col-hdr-row th[data-sort-key]").forEach(function(th) {
      var key = th.getAttribute("data-sort-key");
      var isSorted = (state.sortCol === key);
      th.classList.toggle("is-sorted", isSorted);
      th.classList.toggle("p-highlight", isSorted);
      th.setAttribute("aria-sort", isSorted ? (state.sortDir === 1 ? "ascending" : "descending") : "none");
      var icoEl = th.querySelector(".rc-sort-ico");
      if (icoEl) {
        icoEl.className = "fa-regular " + (isSorted ? (state.sortDir === 1 ? "fa-arrow-up" : "fa-arrow-down") : "fa-sort") + " rc-sort-ico";
      }
    });
  }

  function bindHeaderFilterEvents() {
    var searchIn = el("hbmSearchInput");
    var clearBtn = el("hbmSearchClearBtn");
    if (searchIn) {
      searchIn.addEventListener("input", function() {
        state.filters.search = searchIn.value || "";
        syncHeaderFilterVisualStates();
        updateKpiAndRollupUi();
        renderTable();
      });
      searchIn.addEventListener("keydown", function(e) {
        if (e.key === "Enter") { e.preventDefault(); e.stopPropagation(); }
      });
    }
    if (clearBtn) {
      clearBtn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        state.filters.search = "";
        if (searchIn) { searchIn.value = ""; searchIn.focus(); }
        syncHeaderFilterVisualStates();
        updateKpiAndRollupUi();
        renderTable();
      });
    }

    if (window.mountHbmComboHeaderFilter) {
      state.batComboCtrl = window.mountHbmComboHeaderFilter(el("hbmBatComboHost"), {
        kind: "battery",
        dropdownId: "hbmBatteryComboDd",
        ariaLabel: "Filter by battery status or percentage",
        exprInputId: "hbmBatteryFilter",
        exprClearId: "hbmBatteryClearBtn",
        defaultValue: "all",
        options: [
          { value: "all", label: "All", shortLabel: "All", icon: "fa-filter", iconCls: "is-muted" },
          { value: "attention", label: "Attention Needed", shortLabel: "Attention", icon: "fa-triangle-exclamation", iconCls: "is-stale" },
          { value: "critical", label: "Critical Only", shortLabel: "Critical", icon: "fa-battery-empty", iconCls: "is-crit" },
          { value: "ok", label: "Healthy (OK)", shortLabel: "OK", icon: "fa-circle-check", iconCls: "is-ok" },
          { value: "needs_battery", label: "Low & Critical", shortLabel: "Low & Crit", icon: "fa-battery-quarter", iconCls: "is-low" },
          { value: "low", label: "Low Only", shortLabel: "Low", icon: "fa-battery-quarter", iconCls: "is-low" },
          { value: "stale", label: "Stale / Offline Only", shortLabel: "Stale", icon: "fa-clock", iconCls: "is-stale" }
        ],
        getValue: function() { return state.filters.status || "all"; },
        getExpr: function() { return state.filters.batteryExpr || ""; },
        onSelect: function(val) {
          state.filters.status = val || "all";
          if (state.filters.status === "all") state.filters.batteryExpr = "";
          syncHeaderFilterVisualStates();
          updateKpiAndRollupUi();
          renderTable();
        },
        onExprChange: function(exprVal) {
          state.filters.batteryExpr = exprVal || "";
          syncHeaderFilterVisualStates();
          updateKpiAndRollupUi();
          renderTable();
        }
      });
    }

    var trdSel = el("hbmTrendFilter");
    if (trdSel) {
      trdSel.addEventListener("change", function() {
        state.filters.trend = trdSel.value || "";
        syncHeaderFilterVisualStates();
        updateKpiAndRollupUi();
        renderTable();
      });
    }

    var drvSel = el("hbmDriverFilter");
    if (drvSel) {
      drvSel.addEventListener("change", function() {
        state.filters.driver = drvSel.value || "";
        syncHeaderFilterVisualStates();
        updateKpiAndRollupUi();
        renderTable();
      });
    }

    var dtSel = el("hbmDevTypeFilter");
    if (dtSel) {
      dtSel.addEventListener("change", function() {
        state.filters.deviceType = dtSel.value || "";
        syncHeaderFilterVisualStates();
        updateKpiAndRollupUi();
        renderTable();
      });
    }

    var rmSel = el("hbmRoomFilter");
    if (rmSel) {
      rmSel.addEventListener("change", function() {
        state.filters.room = rmSel.value || "";
        syncHeaderFilterVisualStates();
        updateKpiAndRollupUi();
        renderTable();
      });
    }

    var tpSel = el("hbmTypeFilter");
    if (tpSel) {
      tpSel.addEventListener("change", function() {
        state.filters.batteryType = tpSel.value || "";
        syncHeaderFilterVisualStates();
        updateKpiAndRollupUi();
        renderTable();
      });
    }

    var actSel = el("hbmActivityFilter");
    if (actSel) {
      actSel.addEventListener("change", function() {
        state.filters.activity = actSel.value || "";
        syncHeaderFilterVisualStates();
        updateKpiAndRollupUi();
        renderTable();
      });
    }

    var hdrCmpBtn = el("compareGraphsBtn");
    if (hdrCmpBtn) {
      hdrCmpBtn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        var visible = state.devices.filter(matchesFilters);
        if (visible.length === 0) visible = state.devices;
        navigateToComparePage(visible.map(function(d) { return String(d.id); }), graphState.rangeKey);
      });
    }
  }
''' + "\n" + '''
  function batteryIconForRow(r) {
    if (r.isCritical) return { ico: "fa-battery-empty", cls: "is-crit" };
    if (r.isLow) return { ico: "fa-battery-quarter", cls: "is-low" };
    if (r.isStale) return { ico: "fa-clock", cls: "is-stale" };
    var pct = (r.batteryPct === null || r.batteryPct === undefined) ? null : Number(r.batteryPct);
    if (pct === null) return { ico: "fa-battery-slash", cls: "is-stale" };
    if (pct >= 85) return { ico: "fa-battery-full", cls: "is-ok" };
    if (pct >= 55) return { ico: "fa-battery-three-quarters", cls: "is-ok" };
    return { ico: "fa-battery-half", cls: "is-ok" };
  }

  function renderCombinedBatteryPill(r) {
    var bi = batteryIconForRow(r);
    var stCls = "st-" + String(r.status || "ok");
    var stLbl = esc(r.statusLabel || "OK");
    var pctTxt = (r.batteryPct === null || r.batteryPct === undefined)
      ? "&mdash;"
      : (Math.max(0, Math.min(100, Number(r.batteryPct))) + "%");
    return '<span class="hbm-status-pill ' + esc(stCls) + '">' +
      '<span class="hbm-pill-left"><i class="fa-regular ' + bi.ico + '" aria-hidden="true"></i><span>' + stLbl + '</span></span>' +
      '<span class="hbm-pill-pct">' + pctTxt + '</span>' +
    '</span>';
  }

  function saveInlineDeviceMeta(devId, newType, tickEl) {
    if (!BOOT.accessToken || !BOOT.editorKey) {
      showInlineStatus("Enable OAuth in Apps Code to save Battery Type.", true);
      return;
    }
    fetch(apiUrl("/api/device/meta"), {
      method: "POST",
      credentials: "same-origin",
      headers: { "Content-Type": "application/json; charset=UTF-8" },
      body: JSON.stringify({
        editor_key: String(BOOT.editorKey),
        deviceId: String(devId),
        batteryType: String(newType || "")
      })
    })
      .then(function(r) { return isHubSessionRespValid(r, true) ? r.json() : { ok: false, error: "HTTP " + (r ? r.status : 0) }; })
      .then(function(res) {
        if (!res || res.ok === false) {
          showInlineStatus("Failed to save: " + ((res && res.error) || "Unknown error"), true);
          return;
        }
        state.devices.forEach(function(d) {
          if (String(d.id) === String(devId)) {
            d.batteryType = res.batteryType || "";
          }
        });
        if (res.counts) state.data.counts = res.counts;
        if (Array.isArray(res.replacementRollup)) state.data.replacementRollup = res.replacementRollup;
        if (typeof res.totalCellsNeeded === "number") state.data.totalCellsNeeded = res.totalCellsNeeded;
        if (typeof res.untypedNeedCount === "number") state.data.untypedNeedCount = res.untypedNeedCount;
        updateKpiAndRollupUi();
        syncFilterDropdownOptions();
        if (tickEl) {
          tickEl.classList.add("is-visible");
          setTimeout(function() { tickEl.classList.remove("is-visible"); }, 1600);
        }
        showInlineStatus("Saved battery type.", false);
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Meta save error:", err);
        showInlineStatus("Network error while saving battery type.", true);
      });
  }

  function renderTable() {
    ensureHeaderStructureBuilt();
    var tbody = el("batteryTbody");
    var countTxt = el("hbmShowingCountTxt");
    var hdrSub = el("hbmHdrDevSub");
    if (!tbody) return;

    var filtered = state.devices.filter(matchesFilters).slice().sort(compareRows);
    tbody.innerHTML = "";
    var hasCompound = filtered.some(function(r) { return String(r.statusLabel || "").length > 10; });
    tbody.classList.toggle("is-compound-status", hasCompound);

    var totalCnt = state.devices.length;
    if (hdrSub) {
      hdrSub.textContent = (filtered.length === totalCnt)
        ? (totalCnt + " device" + (totalCnt === 1 ? "" : "s"))
        : (filtered.length + " of " + totalCnt + " devices");
    }
    if (countTxt) {
      countTxt.textContent = "Showing " + filtered.length + " of " + totalCnt + " monitored battery device" + (totalCnt === 1 ? "" : "s");
    }

    if (filtered.length === 0) {
      var colCnt = state.showBatteryType ? 8 : 7;
      var emptyTr = document.createElement("tr");
      emptyTr.innerHTML = '<td colspan="' + colCnt + '" class="p-4 text-center text-600 text-sm">' +
        (totalCnt === 0
          ? "Discovering battery-powered devices on your hub..."
          : "No battery devices match the active header filters. Adjust any column filter above or click <strong>Reset</strong>.") +
        "</td>";
      tbody.appendChild(emptyTr);
      return;
    }

    var catalog = state.typeCatalog.length > 0 ? state.typeCatalog : ["AA", "AAA", "CR2032", "CR2450", "CR2477", "CR123A"];
    filtered.forEach(function(r) {
      var tr = document.createElement("tr");

      // 1. Battery + Status combined pill column (Status first, then %)
      var tdBat = document.createElement("td");
      tdBat.className = "hbm-col-battery";
      tdBat.innerHTML = '<div class="hbm-bat-cell">' + renderCombinedBatteryPill(r) + '</div>';
      tr.appendChild(tdBat);

      // 2. Trend column (drain rate in selectable %/d, %/wk, %/mo + Est. time to Critical)
      var tdTrend = document.createElement("td");
      tdTrend.className = "hbm-col-trend";
      tdTrend.innerHTML = window.renderHbmTrendCellHtml
        ? window.renderHbmTrendCellHtml(r, state.trendUnit, (state.data && state.data.criticalThresholdPct) || 10, (state.data && state.data.stableMaxRatePerWeek) || 0.25)
        : "";
      tr.appendChild(tdTrend);

      // 2. Device column
      var tdDev = document.createElement("td");
      var tipParts = ["Click to view battery history graph"];
      if (r.driver) tipParts.push("Driver: " + r.driver);
      var devTip = ' title="' + esc(tipParts.join(" · ")) + '"';
      tdDev.innerHTML = '<button type="button" class="hbm-dev-link" data-open-graph-id="' + esc(r.id) + '"' + devTip + '>' + esc(r.name) + '</button>';
      tr.appendChild(tdDev);

      // 3. Auto-detected read-only Device Type pill
      var tdDevType = document.createElement("td");
      var curDevType = String(r.deviceType || "Other");
      var curDevTypeIco = String(r.deviceTypeIcon || lookupDevTypeIcon(curDevType) || "fa-microchip");
      tdDevType.innerHTML = '<span class="rc-meta-pill rc-meta-type"><i class="fa-regular ' + esc(curDevTypeIco) + '" aria-hidden="true"></i>' + esc(curDevType) + '</span>';
      tr.appendChild(tdDevType);

      // 4. Room column
      var tdRoom = document.createElement("td");
      tdRoom.innerHTML = r.room
        ? '<span class="rc-meta-pill rc-meta-room"><i class="fa-regular fa-bed-front"></i>' + esc(r.room) + '</span>'
        : '<span class="rc-meta-pill rc-meta-room is-unassigned">Unassigned</span>';
      tr.appendChild(tdRoom);

      // 4. Optional Battery Type column
      if (state.showBatteryType) {
        var tdType = document.createElement("td");
        var typeSel = document.createElement("select");
        typeSel.className = "rc-pv-select rc-pv-select-cell";
        typeSel.setAttribute("aria-label", "Battery type for " + r.name);
        var optHtml = '<option value=""' + (!r.batteryType ? " selected" : "") + '>Unassigned</option>';
        var seenCur = false;
        catalog.forEach(function(tp) {
          if (tp === r.batteryType) seenCur = true;
          optHtml += '<option value="' + esc(tp) + '"' + (tp === r.batteryType ? " selected" : "") + '>' + esc(tp) + '</option>';
        });
        if (r.batteryType && !seenCur) {
          optHtml += '<option value="' + esc(r.batteryType) + '" selected>' + esc(r.batteryType) + '</option>';
        }
        typeSel.innerHTML = optHtml;
        var tickSpan = document.createElement("span");
        tickSpan.className = "hbm-saved-tick";
        tickSpan.innerHTML = '<i class="fa-regular fa-circle-check"></i>';
        tdType.appendChild(typeSel);
        tdType.appendChild(tickSpan);
        tr.appendChild(tdType);
        typeSel.addEventListener("change", function() {
          saveInlineDeviceMeta(r.id, typeSel.value, tickSpan);
        });
      }

      // 5. Last Activity column
      var tdAct = document.createElement("td");
      var actCls = r.isStale ? "hbm-act-stale" : "";
      var exactTip = r.lastActivityText ? (' title="Last event/activity: ' + esc(r.lastActivityText) + '"') : "";
      tdAct.innerHTML = '<div class="flex flex-column line-height-2"' + exactTip + '>' +
        '<span class="' + actCls + '">' + esc(r.lastActivityRel || "No activity") + '</span>' +
        '<span class="text-xs text-500">' + esc(r.lastActivityText || "") + '</span>' +
        '</div>';
      tr.appendChild(tdAct);

      // 6. Graph column (Last Column)
      var tdGraph = document.createElement("td");
      tdGraph.className = "hbm-col-graph";
      var graphBtnHtml = '<button type="button" class="hbm-row-graph-btn" data-open-graph-id="' + esc(r.id) + '" title="Open battery history graph for ' + esc(r.name) + '" aria-label="Open battery history graph for ' + esc(r.name) + '"><i class="fa-regular fa-chart-line" aria-hidden="true"></i></button>';
      var sparkHtml = (r.batteryPct === null || r.batteryPct === undefined) ? "" : renderInlineSparklineButtonHtml(r);
      tdGraph.innerHTML = '<div class="hbm-graph-cell">' + sparkHtml + graphBtnHtml + '</div>';
      tr.appendChild(tdGraph);

      tbody.appendChild(tr);
    });

    if (state.showBatteryType && window.initHubitatPrimeDropdowns) {
      window.initHubitatPrimeDropdowns(tbody);
    }
  }
''' + "\n" + '''
  function reloadBootstrapData(showBtnFeedback) {
    if (state.isReloading || !BOOT.accessToken) return Promise.resolve(false);
    state.isReloading = true;
    var btn = el("refreshStateBtn");
    var ico = el("refreshStateBtnIcon");
    var lbl = el("refreshStateBtnLabel");
    if (showBtnFeedback && ico && lbl) {
      ico.className = "p-button-icon p-button-icon-left fa-regular fa-spinner fa-spin";
      lbl.textContent = "Reloading...";
    }
    return fetch(apiUrl("/api/bootstrap"), { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return isHubSessionRespValid(r, true) ? r.json() : null; })
      .then(function(payload) {
        state.isReloading = false;
        if (payload && payload.ok) {
          state.data = payload;
          state.showBatteryType = Boolean(payload.showBatteryType === true);
          if (payload.trendRateUnit) state.trendUnit = String(payload.trendRateUnit);
          state.devices = Array.isArray(payload.devices) ? payload.devices : [];
          state.rooms = Array.isArray(payload.rooms) ? payload.rooms : [];
          state.deviceTypeCatalog = Array.isArray(payload.deviceTypeCatalog) ? payload.deviceTypeCatalog : state.deviceTypeCatalog;
          state.typeCatalog = Array.isArray(payload.batteryTypeCatalog) ? payload.batteryTypeCatalog : state.typeCatalog;
          graphState.historyCache = null;
          syncFilterDropdownOptions();
          updateKpiAndRollupUi();
          renderTable();
          if (showBtnFeedback && ico && lbl) {
            ico.className = "p-button-icon p-button-icon-left fa-regular fa-check";
            lbl.textContent = "Updated";
            setTimeout(function() {
              if (ico) ico.className = "p-button-icon p-button-icon-left fa-regular fa-arrows-rotate";
              if (lbl) lbl.textContent = "Reload";
            }, 1300);
          }
          return true;
        }
        if (ico && lbl) {
          ico.className = "p-button-icon p-button-icon-left fa-regular fa-arrows-rotate";
          lbl.textContent = "Reload";
        }
        return false;
      })
      .catch(function(err) {
        state.isReloading = false;
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Reload failed:", err);
        if (ico && lbl) {
          ico.className = "p-button-icon p-button-icon-left fa-regular fa-arrows-rotate";
          lbl.textContent = "Reload";
        }
        return false;
      });
  }

  function navigateToConfigPage() {
    var nativeLink = document.querySelector('a[href*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn), button[name*="toConfigPage"], input[name*="toConfigPage"]');
    if (nativeLink) {
      nativeLink.click();
      return;
    }
    window.location.href = "/installedapp/configure/" + encodeURIComponent(String(BOOT.appId)) + "/configPage";
  }

  function navigateToComparePage(selectedIds, rangeKeyOpt) {
    var ids = Array.isArray(selectedIds) ? selectedIds.map(String) : [];
    try {
      if (window.sessionStorage) {
        window.sessionStorage.setItem("hbm_compare_state_" + String(BOOT.appId), JSON.stringify({
          ids: ids,
          rangeKey: String(rangeKeyOpt || graphState.rangeKey || "1y"),
          ts: Date.now()
        }));
      }
    } catch (eSt) {}
    var nativeCmp = document.querySelector('a[href*="comparePage"]:not(#compareGraphsBtn), button[name*="toComparePage"], input[name*="toComparePage"]');
    if (nativeCmp) {
      nativeCmp.click();
      return;
    }
    window.location.href = "/installedapp/configure/" + encodeURIComponent(String(BOOT.appId)) + "/comparePage";
  }

  function setStatusFilterAndRender(val) {
    state.filters.status = val;
    syncHeaderFilterVisualStates();
    updateKpiAndRollupUi();
    renderTable();
  }

  function resetAllFiltersAndSort(keepSort) {
    state.filters = {
      search: "",
      driver: "",
      deviceType: "",
      status: "all",
      trend: "",
      room: "",
      batteryExpr: "",
      batteryType: "",
      activity: ""
    };
    if (!keepSort) {
      state.sortCol = "name";
      state.sortDir = 1;
    }
    var sIn = el("hbmSearchInput");
    if (sIn) sIn.value = "";
    var bIn = el("hbmBatteryFilter");
    if (bIn) bIn.value = "";
    updateSortHeaderUi();
    syncHeaderFilterVisualStates();
    updateKpiAndRollupUi();
    renderTable();
  }

  function bindEvents() {
    var hdrActions = el("hbmHeaderActions");
    if (hdrActions) {
      hdrActions.addEventListener("click", function(e) { e.stopPropagation(); });
    }

    var topGear = el("topGearConfigBtn");
    if (topGear) {
      topGear.addEventListener("click", function(e) { e.preventDefault(); e.stopPropagation(); navigateToConfigPage(); });
    }
    var cfgBtn = el("openConfigPageBtn");
    if (cfgBtn) {
      cfgBtn.addEventListener("click", function(e) { e.preventDefault(); e.stopPropagation(); navigateToConfigPage(); });
    }

    var k1 = el("dataCollectionProxyCard");
    if (k1) {
      k1.addEventListener("click", function(e) {
        if (e.target && e.target.closest && e.target.closest("#openConfigPageBtn")) return;
        resetAllFiltersAndSort(true);
      });
    }
    var k2 = el("kpiAttentionCard");
    if (k2) {
      k2.addEventListener("click", function() {
        setStatusFilterAndRender(state.filters.status === "needs_battery" ? "all" : "needs_battery");
      });
    }
    var k3 = el("kpiStaleCard");
    if (k3) {
      k3.addEventListener("click", function() {
        setStatusFilterAndRender(state.filters.status === "stale" ? "all" : "stale");
      });
    }

    var tbodyEl = el("batteryTbody");
    if (tbodyEl) {
      tbodyEl.addEventListener("click", function(e) {
        var trig = e.target && e.target.closest ? e.target.closest("[data-open-graph-id]") : null;
        if (trig) {
          e.preventDefault();
          e.stopPropagation();
          var gId = trig.getAttribute("data-open-graph-id");
          if (gId) openSingleDeviceGraphModal(gId);
        }
      });
    }

    var resetBtn = el("resetFiltersBtn");
    if (resetBtn) {
      resetBtn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        resetAllFiltersAndSort(false);
      });
    }
  }

  var spaRouteObs = new MutationObserver(function() {
    if (!document.getElementById("batteryDevicesCard")) {
      if (typeof window._rcBatteryMonitorSpaCleanup === "function") {
        window._rcBatteryMonitorSpaCleanup();
      }
    }
  });
  if (document.body) spaRouteObs.observe(document.body, { childList: true, subtree: true });

  window._rcBatteryMonitorSpaCleanup = function() {
    try { spaRouteObs.disconnect(); } catch (e0) {}
    if (window._hbmGraphEscHandler) {
      window.removeEventListener("keydown", window._hbmGraphEscHandler, true);
      window._hbmGraphEscHandler = null;
    }
    if (typeof destroyGraphModalAndChart === "function") destroyGraphModalAndChart();
    if (typeof window.hideRcHelpPortal === "function") window.hideRcHelpPortal();
    document.querySelectorAll(".p-dropdown-panel").forEach(function(p) {
      if (p._pvOwnerSelect && !document.body.contains(p._pvOwnerSelect) && p.parentNode) {
        p.parentNode.removeChild(p);
      }
    });
  };
''' + "\n" + '''
  // ==========================================================================
  // OPTION C: INLINE SPARKLINES + INTERACTIVE CHART.JS BATTERY HISTORY MODAL
  // ==========================================================================
  var CHART_JS_CDN_URL = "https://cdn.jsdelivr.net/npm/chart.js@4.4.3/dist/chart.umd.min.js";
  var CHART_JS_SRI = "sha384-JUh163oCRItcbPme8pYnROHQMC6fNKTBWtRG3I3I0erJkzNgL7uxKlNwcrcFKeqF";
  var CHART_PALETTE = ["#007bff", "#e83e8c", "#20c997", "#fd7e14", "#6f42c1", "#17a2b8", "#28a745", "#dc3545", "#6610f2", "#0dcaf0", "#ffc107", "#198754"];

  var graphState = {
    isOpen: false,
    mode: "single",
    singleDeviceId: "",
    compareIds: [],
    hiddenIds: {},
    rangeKey: "1y",
    curveMode: String((state.data && state.data.graphSmoothing) || "smooth"),
    historyCache: null,
    chartInstance: null,
    hoverX: null
  };

  if (window._hbmGraphEscHandler) {
    window.removeEventListener("keydown", window._hbmGraphEscHandler, true);
    window._hbmGraphEscHandler = null;
  }
  window._hbmGraphEscHandler = function(e) {
    var k = e && (e.key || e.code || "");
    if ((k === "Escape" || k === "Esc" || (e && e.keyCode === 27)) && graphState.isOpen) {
      e.preventDefault();
      e.stopPropagation();
      closeGraphModal();
    }
  };
  window.addEventListener("keydown", window._hbmGraphEscHandler, true);

  function renderInlineSparklineButtonHtml(row) {
    var pts = Array.isArray(row.sparkline) ? row.sparkline : [];
    if (pts.length < 2) return "";
    var w = 56, h = 18, pad = 2;
    var minX = Number(pts[0][0] || 0), maxX = Number(pts[pts.length - 1][0] || 0);
    var spanX = Math.max(1, maxX - minX);
    var coords = [];
    for (var i = 0; i < pts.length; i++) {
      var px = pad + (((Number(pts[i][0] || 0) - minX) / spanX) * (w - pad * 2));
      var pct = Math.max(0, Math.min(100, Number(pts[i][1] || 0)));
      var py = (h - pad) - ((pct / 100.0) * (h - pad * 2));
      coords.push(px.toFixed(1) + "," + py.toFixed(1));
    }
    var strokeCol = row.isCritical ? "#dc2626" : (row.isLow ? "#d97706" : (row.isStale ? "#f97316" : "#16a34a"));
    var lastPair = coords[coords.length - 1].split(",");
    return '<button type="button" class="hbm-spark-btn" data-open-graph-id="' + esc(row.id) + '" title="30-day battery curve for ' + esc(row.name) + ' — click to open full history graph" aria-label="Open battery history graph for ' + esc(row.name) + '">' +
      '<svg viewBox="0 0 56 18" class="hbm-spark-svg" aria-hidden="true">' +
        '<polyline fill="none" stroke="' + strokeCol + '" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" points="' + coords.join(" ") + '"></polyline>' +
        '<circle cx="' + lastPair[0] + '" cy="' + lastPair[1] + '" r="2" fill="' + strokeCol + '"></circle>' +
      '</svg>' +
    '</button>';
  }

  function ensureChartJsLoaded(cb) {
    if (typeof window.Chart === "function") { cb(true); return; }
    var existing = document.querySelector('script[src="' + CHART_JS_CDN_URL + '"]');
    if (existing) {
      if (existing.getAttribute("data-loaded") === "true") { cb(typeof window.Chart === "function"); return; }
      existing.addEventListener("load", function() { cb(typeof window.Chart === "function"); }, { once: true });
      existing.addEventListener("error", function() { cb(false); }, { once: true });
      return;
    }
    var s = document.createElement("script");
    s.src = CHART_JS_CDN_URL;
    s.integrity = CHART_JS_SRI;
    s.crossOrigin = "anonymous";
    s.async = true;
    s.onload = function() { s.setAttribute("data-loaded", "true"); cb(typeof window.Chart === "function"); };
    s.onerror = function() { cb(false); };
    document.head.appendChild(s);
  }

  function fetchBatteryHistoryPayload() {
    if (graphState.historyCache && graphState.historyCache.ok) {
      return Promise.resolve(graphState.historyCache);
    }
    if (!BOOT.accessToken) {
      return Promise.resolve({ ok: false, error: "Enable OAuth in Apps Code to load battery history." });
    }
    return fetch(apiUrl("/api/history"), { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return isHubSessionRespValid(r, true) ? r.json() : { ok: false, error: "Failed loading battery history." }; })
      .then(function(data) {
        if (data && data.ok) graphState.historyCache = data;
        return data || { ok: false };
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] History fetch failed:", err);
        return { ok: false, error: "Network error loading battery history." };
      });
  }

  function isDarkUiTheme() {
    var htmlEl = document.documentElement;
    var bodyEl = document.body;
    var dt = (htmlEl.getAttribute("data-theme") || htmlEl.getAttribute("data-hubitat-theme") || (bodyEl && bodyEl.getAttribute("data-theme")) || "").toLowerCase();
    if (dt === "dark") return true;
    if (dt === "light") return false;
    try {
      var bg = window.getComputedStyle(bodyEl || htmlEl).backgroundColor || "";
      var m = bg.match(/\\d+/g);
      if (m && m.length >= 3) {
        var lum = (0.299 * Number(m[0])) + (0.587 * Number(m[1])) + (0.114 * Number(m[2]));
        return lum < 110;
      }
    } catch (eT) {}
    return false;
  }

  function pad2(n) { return n < 10 ? ("0" + n) : String(n); }

  function formatFullTs(epSec) {
    var d = new Date(Number(epSec) * 1000);
    return d.getFullYear() + "-" + pad2(d.getMonth() + 1) + "-" + pad2(d.getDate()) + " " + pad2(d.getHours()) + ":" + pad2(d.getMinutes());
  }

  function formatAxisTs(epSec, spanSec) {
    var d = new Date(Number(epSec) * 1000);
    var months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
    if (spanSec <= 2 * 86400) return months[d.getMonth()] + " " + d.getDate() + " " + pad2(d.getHours()) + ":" + pad2(d.getMinutes());
    if (spanSec <= 370 * 86400) return months[d.getMonth()] + " " + d.getDate();
    return d.getFullYear() + "-" + pad2(d.getMonth() + 1) + "-" + pad2(d.getDate());
  }

  function resolveRangeWindowSeconds(rangeKey, retDays) {
    return window.resolveHbmRangeSeconds ? window.resolveHbmRangeSeconds(rangeKey, retDays) : (Math.max(1, Number(retDays || 365)) * 86400);
  }
''' + "\n" + '''
  function buildReversedRangePresets(retDays) {
    return window.buildHbmRangePresets ? window.buildHbmRangePresets(retDays) : [{ key: "1y", lbl: "1y", days: 365 }, { key: "90d", lbl: "90d", days: 90 }, { key: "30d", lbl: "30d", days: 30 }, { key: "7d", lbl: "7d", days: 7 }];
  }

  function buildParameterizedGraphUrls(devIds, rangeKey, curveMode) {
    var origin = (typeof window !== "undefined" && window.location && window.location.origin) ? window.location.origin : "";
    var base = origin + String(BOOT.apiBase || ("/apps/api/" + BOOT.appId));
    var idsCsv = (Array.isArray(devIds) ? devIds : []).map(String).filter(Boolean).join(",");
    var curveStr = String(curveMode || "smooth").toLowerCase();
    var qs = "devices=" + encodeURIComponent(idsCsv) +
      "&range=" + encodeURIComponent(String(rangeKey || "1y")) +
      "&curve=" + encodeURIComponent(curveStr) +
      "&thresholds=true&title=true&theme=auto" +
      (BOOT.accessToken ? ("&access_token=" + encodeURIComponent(String(BOOT.accessToken))) : "");
    return {
      svgUrl: base + "/svg?" + qs,
      fullscreenUrl: base + "/fullscreen?" + qs
    };
  }

  function copyInputUrlWithFeedback(btn) {
    var targetId = btn ? btn.getAttribute("data-copy-target") : "";
    var inp = targetId ? document.getElementById(targetId) : null;
    if (!inp) return;
    inp.select();
    if (navigator.clipboard && window.isSecureContext) {
      navigator.clipboard.writeText(inp.value);
    } else {
      try { document.execCommand("copy"); } catch (eCp) {}
    }
    var orig = btn.getAttribute("data-orig-html") || btn.innerHTML;
    btn.setAttribute("data-orig-html", orig);
    btn.innerHTML = '<span class="p-button-icon p-button-icon-left fa-regular fa-check"></span><span class="p-button-label">Copied!</span>';
    setTimeout(function() {
      btn.innerHTML = orig;
    }, 1500);
  }

  function ensureGraphModalDom() {
    var m = document.getElementById("hbmGraphModal");
    if (m) return m;
    m = document.createElement("div");
    m.id = "hbmGraphModal";
    m.className = "p-dialog-mask p-component-overlay p-component-overlay-enter rc-modal-overlay";
    m.innerHTML =
      '<div id="hbmGraphDialogBox" class="p-dialog p-component hubitat-confirm-dialog hbm-graph-dialog" role="dialog" aria-modal="true" aria-labelledby="hbmGraphModalTitle" tabindex="-1" style="display:flex;flex-direction:column;pointer-events:auto;outline:none;">' +
        '<div class="p-dialog-header">' +
          '<div id="hbmGraphModalTitle" class="flex flex-wrap align-items-center gap-2 min-w-0"></div>' +
          '<div class="flex align-items-center gap-2 flex-shrink-0">' +
            '<button id="hbmGraphCloseBtn" class="p-dialog-header-icon p-dialog-header-close p-link" aria-label="Close" type="button"><i class="fa-regular fa-xmark"></i></button>' +
          '</div>' +
        '</div>' +
        '<div class="p-dialog-content">' +
          '<div class="hbm-graph-toolbar">' +
            '<div id="hbmGraphRangePills" class="hbm-range-pills"></div>' +
          '</div>' +
          '<div id="hbmChartStage" class="hbm-chart-stage">' +
            '<canvas id="hbmHistoryCanvas"></canvas>' +
            '<div id="hbmChartFallbackBox" style="display:none;width:100%;height:100%;"></div>' +
          '</div>' +
          '<div id="hbmGraphLegendWrap" class="hbm-legend-wrap" style="display:none;"></div>' +
          '<details id="hbmModalUrlsAccordion" class="hbm-modal-urls-acc">' +
            '<summary><span>Fullscreen and SVG Image URLs</span><span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span></summary>' +
            '<div class="hbm-modal-urls-body">' +
              '<div class="flex flex-column gap-1">' +
                '<label for="hbmModalSvgParamUrl" class="font-bold pl-2 flex align-items-center text-sm"><span>SVG URL (Parameterized)</span><span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question"></i><span class="rc-help-popup">Standalone vector SVG URL with device ID, time range, curve style, threshold guides, and theme embedded directly in the query string.</span></span></label>' +
                '<div class="flex align-items-center gap-2 w-full">' +
                  '<input type="text" id="hbmModalSvgParamUrl" class="p-inputtext p-component w-full border-round-3xl flex-1" data-pc-name="inputtext" data-pc-section="root" readonly>' +
                  '<button type="button" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0 hbm-copy-url-btn" data-copy-target="hbmModalSvgParamUrl"><span class="p-button-icon p-button-icon-left fa-regular fa-copy"></span><span class="p-button-label">Copy</span></button>' +
                '</div>' +
              '</div>' +
              '<div class="flex flex-column gap-1">' +
                '<label for="hbmModalFsParamUrl" class="font-bold pl-2 flex align-items-center text-sm"><span>Fullscreen URL (Parameterized)</span><span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question"></i><span class="rc-help-popup">Interactive Chart.js fullscreen chart URL with device ID, time range, curve style, threshold guides, and theme embedded directly in the query string.</span></span></label>' +
                '<div class="flex align-items-center gap-2 w-full">' +
                  '<input type="text" id="hbmModalFsParamUrl" class="p-inputtext p-component w-full border-round-3xl flex-1" data-pc-name="inputtext" data-pc-section="root" readonly>' +
                  '<button type="button" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0 hbm-copy-url-btn" data-copy-target="hbmModalFsParamUrl"><span class="p-button-icon p-button-icon-left fa-regular fa-copy"></span><span class="p-button-label">Copy</span></button>' +
                '</div>' +
              '</div>' +
            '</div>' +
          '</details>' +
        '</div>' +
      '</div>';
    document.body.appendChild(m);

    var dialogBox = document.getElementById("hbmGraphDialogBox");
    if (dialogBox) {
      dialogBox.addEventListener("click", function(e) {
        e.stopPropagation();
      });
    }

    document.getElementById("hbmGraphCloseBtn").addEventListener("click", function(e) {
      e.preventDefault();
      e.stopPropagation();
      closeGraphModal();
    });
    m.addEventListener("click", function(e) {
      if (e.target === m) closeGraphModal();
    });

    m.querySelectorAll(".hbm-copy-url-btn").forEach(function(btn) {
      btn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        copyInputUrlWithFeedback(btn);
      });
    });

    return m;
  }

  function closeGraphModal() {
    graphState.isOpen = false;
    var m = document.getElementById("hbmGraphModal");
    if (m) {
      m.classList.remove("rc-modal-open");
      m.style.display = "none";
    }
  }

  function destroyGraphModalAndChart() {
    graphState.isOpen = false;
    if (graphState.chartInstance) {
      try { graphState.chartInstance.destroy(); } catch (eD) {}
      graphState.chartInstance = null;
    }
    var m = document.getElementById("hbmGraphModal");
    if (m && m.parentNode) m.parentNode.removeChild(m);
  }

  function openSingleDeviceGraphModal(devId) {
    var row = state.devices.find(function(d) { return String(d.id) === String(devId); });
    if (!row) return;
    graphState.mode = "single";
    graphState.singleDeviceId = String(row.id);
    graphState.curveMode = String((state.data && state.data.graphSmoothing) || "smooth");
    graphState.hiddenIds = {};
    showAndLoadGraphModal();
  }

  function showAndLoadGraphModal() {
    var m = ensureGraphModalDom();
    graphState.isOpen = true;
    m.style.display = "flex";
    m.classList.add("rc-modal-open");
    setTimeout(function() {
      var cb = document.getElementById("hbmGraphCloseBtn");
      if (cb && cb.focus) {
        try { cb.focus({ preventScroll: true }); } catch (eF) { cb.focus(); }
      }
    }, 0);

    var fb = document.getElementById("hbmChartFallbackBox");
    var cv = document.getElementById("hbmHistoryCanvas");
    if (fb && cv && !graphState.historyCache) {
      cv.style.display = "none";
      fb.style.display = "flex";
      fb.style.alignItems = "center";
      fb.style.justifyContent = "center";
      fb.innerHTML = '<span class="text-sm text-600"><i class="fa-regular fa-spinner fa-spin mr-2"></i>Loading battery history...</span>';
    }

    Promise.all([
      fetchBatteryHistoryPayload(),
      new Promise(function(resolve) { ensureChartJsLoaded(resolve); })
    ]).then(function(res) {
      if (!graphState.isOpen) return;
      renderActiveGraphInModal(res[0], res[1]);
    });
  }

  function sliceDeviceSeriesToWindow(rawPts, startSec, nowSec, curPct) {
    var src = Array.isArray(rawPts) ? rawPts : [];
    var out = [];
    var carry = null;
    for (var i = 0; i < src.length; i++) {
      var ep = Number(src[i][0] || 0);
      var val = Math.max(0, Math.min(100, Number(src[i][1] || 0)));
      if (ep < startSec) {
        carry = [ep, val];
      } else if (ep <= nowSec + 60) {
        out.push({ x: ep, y: val });
      }
    }
    if (carry !== null && (out.length === 0 || out[0].x > startSec + 60)) {
      out.unshift({ x: Math.max(startSec, carry[0] < startSec ? startSec : carry[0]), y: carry[1] });
    }
    if (curPct !== null && curPct !== undefined) {
      var clamped = Math.max(0, Math.min(100, Number(curPct)));
      if (out.length === 0) {
        out.push({ x: startSec, y: clamped });
        out.push({ x: nowSec, y: clamped });
      } else if (nowSec - out[out.length - 1].x > 30 || out[out.length - 1].y !== clamped) {
        out.push({ x: nowSec, y: clamped });
      }
    }
    return out;
  }

  function renderSvgFallbackChart(boxEl, datasets, minSec, maxSec, lowThr, critThr) {
    var w = 860, h = 285, padL = 42, padR = 16, padT = 14, padB = 28;
    var plotW = w - padL - padR, plotH = h - padT - padB;
    var spanX = Math.max(1, maxSec - minSec);
    function xOf(ep) { return padL + (((ep - minSec) / spanX) * plotW); }
    function yOf(pct) { return padT + ((1.0 - (Math.max(0, Math.min(100, pct)) / 100.0)) * plotH); }

    var svg = '<svg viewBox="0 0 ' + w + ' ' + h + '" style="width:100%;height:100%;display:block;">';
    [0, 20, 40, 60, 80, 100].forEach(function(yv) {
      var py = yOf(yv).toFixed(1);
      svg += '<line x1="' + padL + '" y1="' + py + '" x2="' + (w - padR) + '" y2="' + py + '" stroke="rgba(128,128,128,0.2)" stroke-width="1"/>';
      svg += '<text x="' + (padL - 6) + '" y="' + (Number(py) + 4) + '" text-anchor="end" font-size="11" fill="currentColor" opacity="0.7">' + yv + '%</text>';
    });
    var yLow = yOf(lowThr).toFixed(1), yCrit = yOf(critThr).toFixed(1);
    svg += '<line x1="' + padL + '" y1="' + yLow + '" x2="' + (w - padR) + '" y2="' + yLow + '" stroke="#d97706" stroke-dasharray="5,4" stroke-width="1.3"/>';
    svg += '<line x1="' + padL + '" y1="' + yCrit + '" x2="' + (w - padR) + '" y2="' + yCrit + '" stroke="#dc2626" stroke-dasharray="5,4" stroke-width="1.3"/>';

    datasets.forEach(function(ds) {
      if (ds.hidden || !ds.data || ds.data.length === 0) return;
      var pts = ds.data.map(function(p) { return xOf(p.x).toFixed(1) + "," + yOf(p.y).toFixed(1); }).join(" ");
      svg += '<polyline fill="none" stroke="' + ds.borderColor + '" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" points="' + pts + '"/>';
    });
    svg += '<text x="' + padL + '" y="' + (h - 6) + '" font-size="11" fill="currentColor" opacity="0.7">' + esc(formatAxisTs(minSec, spanX)) + '</text>';
    svg += '<text x="' + (w - padR) + '" y="' + (h - 6) + '" text-anchor="end" font-size="11" fill="currentColor" opacity="0.7">' + esc(formatAxisTs(maxSec, spanX)) + '</text>';
    svg += '</svg>';
    boxEl.innerHTML = svg;
  }
''' + "\n" + '''
  function renderActiveGraphInModal(payloadArg, chartReadyArg) {
    var payload = payloadArg || graphState.historyCache;
    var hasChartJs = (chartReadyArg !== undefined) ? chartReadyArg : (typeof window.Chart === "function");
    var titleBox = document.getElementById("hbmGraphModalTitle");
    var pillsBox = document.getElementById("hbmGraphRangePills");
    var legendBox = document.getElementById("hbmGraphLegendWrap");
    var cv = document.getElementById("hbmHistoryCanvas");
    var fb = document.getElementById("hbmChartFallbackBox");
    if (!titleBox || !cv || !fb) return;

    if (!payload || !payload.ok) {
      cv.style.display = "none";
      fb.style.display = "flex";
      fb.innerHTML = '<span class="text-sm text-600">' + esc((payload && payload.error) || "Unable to load battery history.") + '</span>';
      return;
    }

    var retDays = Number(payload.retentionDays || (state.data && state.data.historyRetentionDays) || 365);
    var lowThr = Number(payload.lowThresholdPct || (state.data && state.data.lowThresholdPct) || 25);
    var critThr = Number(payload.criticalThresholdPct || (state.data && state.data.criticalThresholdPct) || 10);
    var nowSec = Number(payload.nowSec || Math.floor(Date.now() / 1000));
    var seriesMap = payload.series || {};

    // Build range pills in reversed order (longest -> shortest)
    var presets = buildReversedRangePresets(retDays);
    if (!presets.some(function(p) { return p.key === graphState.rangeKey; })) {
      graphState.rangeKey = presets[0].key;
    }

    var presetSig = presets.map(function(p) { return p.key + ":" + p.lbl; }).join("|");
    if (pillsBox.getAttribute("data-preset-sig") !== presetSig) {
      pillsBox.setAttribute("data-preset-sig", presetSig);
      pillsBox.innerHTML = presets.map(function(p) {
        var act = (p.key === graphState.rangeKey) ? " is-active" : "";
        return '<button type="button" class="hbm-range-pill' + act + '" data-range-key="' + p.key + '">' + esc(p.lbl) + '</button>';
      }).join("");
      pillsBox.querySelectorAll("[data-range-key]").forEach(function(btn) {
        btn.addEventListener("click", function(e) {
          e.preventDefault();
          e.stopPropagation();
          graphState.rangeKey = btn.getAttribute("data-range-key");
          renderActiveGraphInModal();
        });
      });
    } else {
      pillsBox.querySelectorAll("[data-range-key]").forEach(function(btn) {
        btn.classList.toggle("is-active", btn.getAttribute("data-range-key") === graphState.rangeKey);
      });
    }

    var targetRows = [];
    var sRow = state.devices.find(function(d) { return String(d.id) === String(graphState.singleDeviceId); });
    if (sRow) targetRows.push(sRow);

    var activeCurveMode = String(payload.graphSmoothing || (state.data && state.data.graphSmoothing) || graphState.curveMode || "smooth");
    graphState.curveMode = activeCurveMode;

    if (targetRows.length === 1) {
      var r0 = targetRows[0];
      titleBox.innerHTML = '<i class="fa-regular fa-chart-line text-primary"></i><span class="p-dialog-title">' + esc(r0.name) + '</span>';
    }
    if (legendBox) legendBox.style.display = "none";

    var paramUrls = buildParameterizedGraphUrls(
      targetRows.map(function(r) { return String(r.id); }),
      graphState.rangeKey,
      activeCurveMode
    );
    var svgInp = document.getElementById("hbmModalSvgParamUrl");
    var fsInp = document.getElementById("hbmModalFsParamUrl");
    if (svgInp) svgInp.value = paramUrls.svgUrl;
    if (fsInp) fsInp.value = paramUrls.fullscreenUrl;

    var windowSec = resolveRangeWindowSeconds(graphState.rangeKey, retDays);
    var minDataSec = nowSec;
    targetRows.forEach(function(r) {
      var pts = seriesMap[String(r.id)] || [];
      if (pts.length > 0 && Number(pts[0][0]) < minDataSec) minDataSec = Number(pts[0][0]);
    });
    var rangeFloorSec = nowSec - windowSec;
    var effectiveMinSec = Math.max(rangeFloorSec, Math.min(minDataSec, nowSec - 86400));
    var spanSec = Math.max(3600, nowSec - effectiveMinSec);

    var datasets = targetRows.map(function(r, idx) {
      var col = (targetRows.length === 1)
        ? (r.isCritical ? "#dc2626" : (r.isLow ? "#d97706" : "#007bff"))
        : CHART_PALETTE[idx % CHART_PALETTE.length];
      var rawPts = sliceDeviceSeriesToWindow(seriesMap[String(r.id)], effectiveMinSec, nowSec, r.batteryPct);
      var curved = window.applyHbmCurveSmoothing ? window.applyHbmCurveSmoothing(rawPts, activeCurveMode) : { data: rawPts, stepped: false, cubic: "monotone", tension: 0.3 };
      var pts = curved.data;
      var isHid = Boolean(graphState.hiddenIds[String(r.id)]);
      return {
        devId: String(r.id),
        label: r.name,
        shortName: r.name,
        data: pts,
        hidden: isHid,
        borderColor: col,
        backgroundColor: (targetRows.length === 1) ? (col + "22") : "transparent",
        fill: (targetRows.length === 1),
        borderWidth: (targetRows.length === 1) ? 2.4 : 2.0,
        stepped: curved.stepped,
        cubicInterpolationMode: curved.cubic,
        tension: curved.tension,
        pointRadius: pts.length <= 45 ? 2.8 : 1.2,
        pointHoverRadius: 5
      };
    });

    if (!hasChartJs) {
      cv.style.display = "none";
      fb.style.display = "block";
      renderSvgFallbackChart(fb, datasets, effectiveMinSec, nowSec, lowThr, critThr);
      return;
    }

    fb.style.display = "none";
    cv.style.display = "block";
    if (graphState.chartInstance) {
      try { graphState.chartInstance.destroy(); } catch (eOld) {}
      graphState.chartInstance = null;
    }

    var dark = isDarkUiTheme();
    var gridCol = dark ? "rgba(255,255,255,0.09)" : "rgba(0,0,0,0.08)";
    var tickCol = dark ? "#9ca3af" : "#6c757d";

    var dsMapById = {};
    datasets.forEach(function(ds) { dsMapById[String(ds.devId)] = ds; });
    var fcSpec = window.buildHbmForecastDatasets
      ? window.buildHbmForecastDatasets(targetRows, dsMapById, effectiveMinSec, nowSec, critThr, dark)
      : { maxXSec: nowSec, forecasts: [] };
    var maxChartXSec = fcSpec.maxXSec || nowSec;
    spanSec = Math.max(3600, maxChartXSec - effectiveMinSec);
    var chartDatasets = datasets.concat(fcSpec.forecasts || []);

    var thresholdGuidePlugin = {
      id: "hbmThresholdGuides",
      afterDraw: function(chart) {
        var yScale = chart.scales && chart.scales.y;
        var xScale = chart.scales && chart.scales.x;
        var area = chart.chartArea;
        if (!yScale || !area) return;
        var ctx = chart.ctx;
        ctx.save();
        if (maxChartXSec > nowSec && xScale) {
          var nowPx = xScale.getPixelForValue(nowSec);
          if (nowPx > area.left + 12 && nowPx < area.right - 8) {
            ctx.beginPath();
            ctx.setLineDash([3, 3]);
            ctx.strokeStyle = dark ? "rgba(255,255,255,0.28)" : "rgba(0,0,0,0.22)";
            ctx.lineWidth = 1;
            ctx.moveTo(nowPx, area.top);
            ctx.lineTo(nowPx, area.bottom);
            ctx.stroke();
            ctx.setLineDash([]);
            ctx.fillStyle = tickCol;
            ctx.font = "500 10px system-ui, -apple-system, sans-serif";
            ctx.fillText("Now", Math.max(area.left + 4, nowPx - 24), area.top + 11);
          }
        }
        [[lowThr, "#d97706", "Low " + lowThr + "%"], [critThr, "#dc2626", "Critical " + critThr + "%"]].forEach(function(spec) {
          var py = yScale.getPixelForValue(spec[0]);
          if (py >= area.top && py <= area.bottom) {
            ctx.beginPath();
            ctx.setLineDash([5, 4]);
            ctx.strokeStyle = spec[1];
            ctx.lineWidth = 1.25;
            ctx.moveTo(area.left, py);
            ctx.lineTo(area.right, py);
            ctx.stroke();
            ctx.setLineDash([]);
            ctx.fillStyle = spec[1];
            ctx.font = "600 10.5px system-ui, -apple-system, sans-serif";
            ctx.fillText(spec[2], area.left + 6, Math.max(area.top + 11, py - 4));
          }
        });
        if (graphState.hoverX !== null && graphState.hoverX >= area.left && graphState.hoverX <= area.right) {
          ctx.beginPath();
          ctx.setLineDash([3, 3]);
          ctx.strokeStyle = dark ? "rgba(255,255,255,0.28)" : "rgba(0,0,0,0.22)";
          ctx.lineWidth = 1;
          ctx.moveTo(graphState.hoverX, area.top);
          ctx.lineTo(graphState.hoverX, area.bottom);
          ctx.stroke();
        }
        ctx.restore();
      }
    };

    graphState.chartInstance = new window.Chart(cv.getContext("2d"), {
      type: "line",
      data: { datasets: chartDatasets },
      plugins: [thresholdGuidePlugin],
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: false,
        parsing: false,
        interaction: { mode: "nearest", axis: "x", intersect: false },
        onHover: function(evt, activeEls) {
          var nextX = (activeEls && activeEls.length > 0 && activeEls[0].element) ? activeEls[0].element.x : null;
          if (graphState.hoverX !== nextX) {
            graphState.hoverX = nextX;
            if (graphState.chartInstance) graphState.chartInstance.draw();
          }
        },
        scales: {
          x: {
            type: "linear",
            min: effectiveMinSec,
            max: maxChartXSec,
            grid: { color: gridCol },
            ticks: {
              color: tickCol,
              maxTicksLimit: 7,
              callback: function(val) { return formatAxisTs(val, spanSec); }
            }
          },
          y: {
            min: 0,
            max: 100,
            grid: { color: gridCol },
            ticks: {
              color: tickCol,
              stepSize: 20,
              callback: function(val) { return val + "%"; }
            }
          }
        },
        plugins: {
          legend: { display: false },
          tooltip: {
            callbacks: {
              title: function(items) {
                return (items && items.length > 0 && items[0].parsed) ? formatFullTs(items[0].parsed.x) : "";
              },
              label: function(context) {
                var ds = context.dataset || {};
                var yv = (context.parsed && context.parsed.y !== undefined) ? context.parsed.y : "--";
                if (ds.isForecast) {
                  var eDays = Number(ds.etaDays || 1);
                  return (ds.shortName ? (ds.shortName + " Forecast: ") : "Forecast: ") + yv + "% (Est. Critical " + ds.critThr + "% in ~" + eDays + (eDays === 1 ? " day)" : " days)");
                }
                var lbl = ds.label || "";
                return (lbl ? (lbl + ": ") : "") + yv + "%";
              }
            }
          }
        }
      }
    });
  }

  syncFilterDropdownOptions();
  updateKpiAndRollupUi();
  renderTable();
  bindEvents();

  if (BOOT.inlinePoolSync) {
    seedInlineDeviceInputsAndCommit().then(function(ok) {
      if (ok) reloadBootstrapData(false);
    });
  } else {
    checkForNewlyAddedBatteryDevices();
  }
'''
}

// ============================================================================
// CONFIG PAGE JS BUNDLE (AUTO POOL SYNC, PRIMEVUE SWITCHES/DROPDOWNS & PICKERS)
// ============================================================================

String getConfigPageBundleJs() {
    return getCachedStaticString("configPageBundleJs") {
        StringBuilder b = new StringBuilder(32768)
        b.append("(function(){\n")
        b.append(getSharedJsPrelude())
        b.append("\nwindow._rcMountBatteryConfig_${STATIC_BUNDLE_VERSION}=function(BOOT){\n")
        b.append(getConfigPageControllerJs())
        b.append("\n};\n})();")
        return b.toString()
    }
}

String getConfigPageControllerJs() {
    return '''
  if (typeof window._rcBatteryCfgSpaCleanup === "function") {
    try { window._rcBatteryCfgSpaCleanup(); } catch (eCfgClean) {}
  }

  BOOT = BOOT || {};
  var poolCatalog = Array.isArray(BOOT.poolCatalog) ? BOOT.poolCatalog : [];
  var roomsById = BOOT.roomsById || {};
  var isMutating = false;
  var preloadDone = false;
  var cfgLayoutTimer = null;

  function isCfgRespValid(r) {
    return Boolean(r && r.ok && r.json && (!r.redirected || !r.url || r.url.indexOf("/login") === -1));
  }

  function esc(s) { return escapeHtml(s); }

  function syncSettingIdsToHubitat(inputName, ids) {
    var cleanIds = Array.isArray(ids) ? ids.slice().sort() : [];
    var csv = cleanIds.join(",");
    document.querySelectorAll('input[name="settings[' + inputName + ']"]').forEach(function(h) {
      if (h.type === "checkbox") {
        h.checked = cleanIds.indexOf(String(h.value || "").trim()) >= 0;
      } else {
        h.value = csv;
        h.setAttribute("value", csv);
      }
      try { h.dispatchEvent(new Event("change", { bubbles: true })); } catch (e1) {}
    });
    var sel = document.querySelector('select[name="settings[' + inputName + ']"], select[name="' + inputName + '"]');
    if (sel && sel.options) {
      var want = {};
      cleanIds.forEach(function(id) { want[String(id)] = true; });
      for (var i = 0; i < sel.options.length; i++) {
        sel.options[i].selected = Boolean(want[String(sel.options[i].value || "").trim()]);
      }
      try { sel.dispatchEvent(new Event("change", { bubbles: true })); } catch (e2) {}
    }
  }

  function fetchCapDevices(cap) {
    return fetch("/device/listJson?capability=" + encodeURIComponent(cap), { credentials: "same-origin", cache: "no-store" })
      .then(function(r) {
        if (!r || !r.ok || (r.redirected && r.url && r.url.indexOf("/login") !== -1)) return [];
        var ct = (r.headers && r.headers.get) ? String(r.headers.get("content-type") || "").toLowerCase() : "";
        if (ct.indexOf("text/html") !== -1 || (ct && ct.indexOf("json") === -1)) return [];
        return r.json();
      })
      .then(function(rows) {
        var list = [];
        if (Array.isArray(rows)) {
          rows.forEach(function(r) {
            var id = Array.isArray(r) ? String(r[0] || "").trim() : String((r && r.id) || "").trim();
            var nm = Array.isArray(r) ? String(r[1] || "").trim() : String((r && (r.label || r.displayName || r.name)) || "").trim();
            var rm = (!Array.isArray(r) && r && r.roomName) ? String(r.roomName).trim() : String(roomsById[id] || "");
            if (id) list.push({ id: id, name: nm || "Unnamed Device", room: rm });
          });
        }
        list.sort(function(a, b) { return natCmp(a.name, b.name); });
        return list;
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Config device list fetch failed:", err);
        return [];
      });
  }

  function autoSyncBatteryPool() {
    if (preloadDone || typeof window.fetch !== "function") return;
    preloadDone = true;
    poolCatalog.forEach(function(cat) {
      fetchCapDevices(cat.cap).then(function(list) {
        syncSettingIdsToHubitat(cat.input, list.map(function(x) { return x.id; }));
      });
    });
  }

  function mountModernDevicePicker(mountId, inputName, capName, initialSelectedIds, emptyMsg, badgeNoun) {
    var host = document.getElementById(mountId);
    if (!host || host._hbmMounted) return;
    host._hbmMounted = true;

    var selectedSet = {};
    (Array.isArray(initialSelectedIds) ? initialSelectedIds : []).forEach(function(id) {
      if (id) selectedSet[String(id)] = true;
    });

    host.innerHTML = '<div class="rc-cfg-picker-box">' +
      '<div class="rc-cfg-picker-top">' +
        '<div class="hbm-search-wrap" style="max-width:260px;">' +
          '<i class="fa-regular fa-magnifying-glass hbm-search-ico"></i>' +
          '<input type="text" class="p-inputtext p-component hbm-search-input rc-picker-q" placeholder="Filter devices...">' +
        '</div>' +
        '<span class="rc-meta-pill rc-picker-cnt">Loading...</span>' +
      '</div>' +
      '<div class="rc-cfg-picker-list"><div class="text-sm text-500 p-2">Loading devices...</div></div>' +
    '</div>';

    var qInput = host.querySelector(".rc-picker-q");
    var cntBadge = host.querySelector(".rc-picker-cnt");
    var listBox = host.querySelector(".rc-cfg-picker-list");
    var allItems = [];

    function flushSelection() {
      var activeIds = Object.keys(selectedSet).filter(function(k) { return selectedSet[k]; });
      syncSettingIdsToHubitat(inputName, activeIds);
      if (cntBadge) cntBadge.textContent = activeIds.length + " " + badgeNoun;
      if (inputName === "notificationDevices") {
        BOOT.notifyIds = activeIds;
        if (typeof refreshNotificationsSectionBadges === "function") refreshNotificationsSectionBadges();
      } else if (inputName === "excludedBatteryDevices") {
        BOOT.excludedIds = activeIds;
        var exBadge = document.querySelector('details[data-sec-key="excluded battery devices (optional)"] > summary .rc-cfg-acc-badge');
        if (exBadge) exBadge.textContent = activeIds.length + " excluded";
      }
    }

    function renderRows() {
      var q = String((qInput && qInput.value) || "").trim().toLowerCase();
      var shown = allItems.filter(function(it) {
        if (!q) return true;
        return (it.name + " " + (it.room || "")).toLowerCase().indexOf(q) >= 0;
      });
      if (allItems.length === 0) {
        listBox.innerHTML = '<div class="text-sm text-500 p-2">' + esc(emptyMsg) + '</div>';
        return;
      }
      if (shown.length === 0) {
        listBox.innerHTML = '<div class="text-sm text-500 p-2">No devices match your filter.</div>';
        return;
      }
      listBox.innerHTML = "";
      shown.forEach(function(it) {
        var isOn = Boolean(selectedSet[it.id]);
        var row = document.createElement("div");
        row.className = "rc-cfg-dev-row";
        var roomPill = it.room
          ? ('<span class="rc-meta-pill rc-meta-room"><i class="fa-regular fa-bed-front"></i>' + esc(it.room) + '</span>')
          : '<span class="rc-meta-pill rc-meta-room is-unassigned">Unassigned</span>';
        row.innerHTML = '<div class="flex align-items-center gap-2 min-w-0">' +
          '<div class="p-inputswitch p-component p-inputswitch-fixed-width' + (isOn ? " p-highlight" : "") + '" data-pc-name="inputswitch" data-pc-section="root" style="position:relative;">' +
            '<input type="checkbox" role="switch" class="p-inputswitch-input" aria-label="' + esc(it.name) + '" aria-checked="' + (isOn ? "true" : "false") + '"' + (isOn ? " checked" : "") + '>' +
            '<span class="p-inputswitch-slider" data-pc-section="slider"></span>' +
          '</div>' +
          '<span class="text-sm text-900 ml-1" style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">' + esc(it.name) + '</span>' +
        '</div>' + roomPill;
        row.addEventListener("click", function(e) {
          e.preventDefault();
          e.stopPropagation();
          selectedSet[it.id] = !selectedSet[it.id];
          var sw = row.querySelector(".p-inputswitch");
          var swCb = row.querySelector(".p-inputswitch-input");
          var nowOn = Boolean(selectedSet[it.id]);
          if (sw) sw.classList.toggle("p-highlight", nowOn);
          if (swCb) {
            swCb.checked = nowOn;
            swCb.setAttribute("aria-checked", nowOn ? "true" : "false");
          }
          flushSelection();
        });
        listBox.appendChild(row);
      });
    }

    if (qInput) {
      qInput.addEventListener("input", renderRows);
      qInput.addEventListener("keydown", function(e) { if (e.key === "Enter") { e.preventDefault(); e.stopPropagation(); } });
    }

    fetchCapDevices(capName).then(function(items) {
      allItems = items;
      flushSelection();
      renderRows();
    });
  }

  function upgradeNativeSelectsToPrimeDropdowns() {
    document.querySelectorAll('.rc-config-section-card select:not([multiple]):not(.rc-pv-select)').forEach(function(sel) {
      if (sel.closest(".capability")) return;
      sel.classList.add("rc-pv-select");
    });
    if (window.initHubitatPrimeDropdowns) window.initHubitatPrimeDropdowns(document);
  }
''' + "\n" + '''
  var tplDraft = {
    summaryTitle: String((BOOT.templates && BOOT.templates.summaryTitle) !== undefined ? BOOT.templates.summaryTitle : ""),
    summaryBody: String((BOOT.templates && BOOT.templates.summaryBody) !== undefined ? BOOT.templates.summaryBody : ""),
    alertTitle: String((BOOT.templates && BOOT.templates.alertTitle) !== undefined ? BOOT.templates.alertTitle : ""),
    alertBody: String((BOOT.templates && BOOT.templates.alertBody) !== undefined ? BOOT.templates.alertBody : "")
  };
  var defaultTpls = BOOT.defaultTemplates || {};
  var statusIcons = BOOT.statusIcons || {};
  var tplSaveTimer = null;
  var tplStatusEls = [];

  function setTplSaveBadges(txt, isErr) {
    tplStatusEls.forEach(function(el) {
      if (!el) return;
      el.textContent = txt;
      el.style.color = isErr ? "var(--red-600, #dc2626)" : "var(--green-600, #16a34a)";
    });
  }

  function persistTemplatesNow() {
    if (tplSaveTimer) { clearTimeout(tplSaveTimer); tplSaveTimer = null; }
    if (!BOOT.accessToken || !BOOT.editorKey) return Promise.resolve(false);
    setTplSaveBadges("Saving...", false);
    var u = String(BOOT.apiBase || ("/apps/api/" + BOOT.appId)) + "/api/templates/save?access_token=" + encodeURIComponent(String(BOOT.accessToken));
    return fetch(u, {
      method: "POST",
      credentials: "same-origin",
      headers: { "Content-Type": "application/json; charset=UTF-8" },
      body: JSON.stringify({
        editor_key: String(BOOT.editorKey),
        summaryTitle: tplDraft.summaryTitle,
        summaryBody: tplDraft.summaryBody,
        alertTitle: tplDraft.alertTitle,
        alertBody: tplDraft.alertBody
      })
    })
      .then(function(r) { return isCfgRespValid(r) ? r.json() : { ok: false }; })
      .then(function(res) {
        if (res && res.ok) {
          setTplSaveBadges("Saved", false);
          return true;
        }
        setTplSaveBadges("Save failed", true);
        return false;
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Template save failed:", err);
        setTplSaveBadges("Save failed", true);
        return false;
      });
  }

  function schedulePersistTemplates() {
    setTplSaveBadges("Unsaved...", false);
    if (tplSaveTimer) clearTimeout(tplSaveTimer);
    tplSaveTimer = setTimeout(function() { persistTemplatesNow(); }, 450);
  }

  function renderTokensJs(str, vars) {
    var out = String(str || "");
    if (vars) {
      Object.keys(vars).forEach(function(k) {
        var val = (vars[k] !== null && vars[k] !== undefined) ? String(vars[k]) : "";
        out = out.split("{" + k + "}").join(val).split("%" + k + "%").join(val);
      });
    }
    return out;
  }

  function composePreviewText(titleStr, bodyStr, vars) {
    var t = renderTokensJs(titleStr, vars).trim();
    var b = renderTokensJs(bodyStr, vars).trim();
    var combined = (t && b) ? (t + "\\n" + b) : (t || b || "Hub Battery Monitor notification");
    return combined.replace(/\\n{3,}/g, "\\n\\n").trim();
  }

  function insertAtCursor(inputEl, snippet) {
    if (!inputEl) return;
    inputEl.focus();
    var start = (typeof inputEl.selectionStart === "number") ? inputEl.selectionStart : inputEl.value.length;
    var end = (typeof inputEl.selectionEnd === "number") ? inputEl.selectionEnd : inputEl.value.length;
    var val = String(inputEl.value || "");
    inputEl.value = val.substring(0, start) + snippet + val.substring(end);
    var nextPos = start + snippet.length;
    try { inputEl.setSelectionRange(nextPos, nextPos); } catch (e0) {}
    inputEl.dispatchEvent(new Event("input", { bubbles: true }));
  }

  function mountTemplateBuilder(spec) {
    var host = document.getElementById(spec.mountId);
    if (!host || host._hbmTplMounted) return;
    host._hbmTplMounted = true;

    var iconButtons = [
      { ico: statusIcons.critical || "\uD83D\uDD34", lbl: "Critical" },
      { ico: statusIcons.low || "\uD83D\uDFE1", lbl: "Low" },
      { ico: statusIcons.stale || "\uD83D\uDFE0", lbl: "Stale" },
      { ico: statusIcons.ok || "\uD83D\uDFE2", lbl: "Healthy" },
      { ico: statusIcons.siren || "\uD83D\uDEA8", lbl: "Alert" },
      { ico: statusIcons.lowBat || "\uD83E\uDEAB", lbl: "Low Bat" },
      { ico: statusIcons.fullBat || "\uD83D\uDD0B", lbl: "Battery" }
    ];
    if (BOOT.showBatteryType === true) {
      iconButtons.push({ ico: statusIcons.cart || "\uD83D\uDED2", lbl: "Replace" });
    }

    var sortedVars = spec.variables.slice().sort(function(a, b) { return natCmp(a.token, b.token); });

    host.innerHTML = '<div class="rc-tpl-box">' +
      '<div class="rc-tpl-hdr">' +
        '<span class="rc-tpl-title"><i class="fa-regular ' + esc(spec.headerIcon) + '"></i><span>' + esc(spec.heading) + '</span></span>' +
        '<div class="flex align-items-center gap-2">' +
          '<span class="text-xs font-medium rc-tpl-save-state"></span>' +
          '<button type="button" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn rc-tpl-reset-btn" title="Restore default Title and Main Section">' +
            '<span class="p-button-icon p-button-icon-left fa-regular fa-rotate-left"></span><span class="p-button-label">Reset Default</span>' +
          '</button>' +
        '</div>' +
      '</div>' +
      '<div class="rc-tpl-field">' +
        '<label class="rc-tpl-label">' + esc(spec.titleLabel) + '</label>' +
        '<input type="text" class="p-inputtext p-component rc-tpl-title-input" maxlength="300" placeholder="Enter title text and {variables}...">' +
      '</div>' +
      '<div class="rc-tpl-field">' +
        '<label class="rc-tpl-label">' + esc(spec.bodyLabel) + '</label>' +
        '<textarea class="p-inputtext p-component rc-tpl-body-textarea" rows="4" maxlength="2000" placeholder="Enter multi-line main section text, status icons, and {variables}..."></textarea>' +
      '</div>' +
      '<div class="rc-tpl-chips-group">' +
        '<span class="rc-tpl-chips-lbl">Click to insert status icon into active field</span>' +
        '<div class="rc-tpl-chips-row rc-tpl-icons-row"></div>' +
      '</div>' +
      '<div class="rc-tpl-chips-group">' +
        '<span class="rc-tpl-chips-lbl">Click to insert variable into active field (works in both Title &amp; Main Section)</span>' +
        '<div class="rc-tpl-chips-row rc-tpl-vars-row"></div>' +
      '</div>' +
      '<div class="rc-tpl-preview">' +
        '<span class="rc-tpl-preview-hdr">Live Notification Preview (using current hub devices)</span>' +
        '<div class="rc-tpl-preview-body"></div>' +
      '</div>' +
    '</div>';

    var titleIn = host.querySelector(".rc-tpl-title-input");
    var bodyIn = host.querySelector(".rc-tpl-body-textarea");
    var iconsRow = host.querySelector(".rc-tpl-icons-row");
    var varsRow = host.querySelector(".rc-tpl-vars-row");
    var prevBox = host.querySelector(".rc-tpl-preview-body");
    var resetBtn = host.querySelector(".rc-tpl-reset-btn");
    var saveStateEl = host.querySelector(".rc-tpl-save-state");
    tplStatusEls.push(saveStateEl);

    titleIn.value = tplDraft[spec.titleKey] || "";
    bodyIn.value = tplDraft[spec.bodyKey] || "";
    var activeField = bodyIn;

    titleIn.addEventListener("focus", function() { activeField = titleIn; });
    bodyIn.addEventListener("focus", function() { activeField = bodyIn; });
    titleIn.addEventListener("keydown", function(e) { if (e.key === "Enter") { e.preventDefault(); e.stopPropagation(); } });

    function refreshPreview() {
      if (prevBox) {
        prevBox.textContent = composePreviewText(tplDraft[spec.titleKey], tplDraft[spec.bodyKey], spec.previewVars);
      }
    }

    titleIn.addEventListener("input", function() {
      tplDraft[spec.titleKey] = titleIn.value;
      refreshPreview();
      schedulePersistTemplates();
    });
    bodyIn.addEventListener("input", function() {
      tplDraft[spec.bodyKey] = bodyIn.value;
      refreshPreview();
      schedulePersistTemplates();
    });
    titleIn.addEventListener("blur", function() { if (tplSaveTimer) persistTemplatesNow(); });
    bodyIn.addEventListener("blur", function() { if (tplSaveTimer) persistTemplatesNow(); });

    iconButtons.forEach(function(ib) {
      var chip = document.createElement("button");
      chip.type = "button";
      chip.className = "rc-tpl-chip is-icon-chip";
      chip.title = "Insert " + ib.lbl + " icon";
      chip.innerHTML = '<span>' + esc(ib.ico) + '</span><span class="text-xs text-600">' + esc(ib.lbl) + '</span>';
      chip.addEventListener("mousedown", function(e) { e.preventDefault(); });
      chip.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        insertAtCursor(activeField || bodyIn, ib.ico);
      });
      iconsRow.appendChild(chip);
    });

    sortedVars.forEach(function(v) {
      var chip = document.createElement("button");
      chip.type = "button";
      chip.className = "rc-tpl-chip";
      chip.title = v.desc;
      chip.textContent = "{" + v.token + "}";
      chip.addEventListener("mousedown", function(e) { e.preventDefault(); });
      chip.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        insertAtCursor(activeField || bodyIn, "{" + v.token + "}");
      });
      varsRow.appendChild(chip);
    });

    if (resetBtn) {
      resetBtn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        tplDraft[spec.titleKey] = String(defaultTpls[spec.titleKey] || "");
        tplDraft[spec.bodyKey] = String(defaultTpls[spec.bodyKey] || "");
        titleIn.value = tplDraft[spec.titleKey];
        bodyIn.value = tplDraft[spec.bodyKey];
        refreshPreview();
        persistTemplatesNow();
      });
    }

    refreshPreview();
  }

  function mountAllNotificationTemplateBuilders() {
    var showType = Boolean(BOOT.showBatteryType === true);
    var sumVars = [
      { token: "attention_count", desc: "Total devices needing attention (Critical + Low + Stale)" },
      { token: "attention_list", desc: "Bulleted list of all flagged devices with status icons" },
      { token: "critical_count", desc: "Number of Critical battery devices" },
      { token: "critical_icon", desc: "Critical status icon" },
      { token: "critical_list", desc: "List of Critical devices with % and room" },
      { token: "critical_threshold", desc: "Configured Critical battery % threshold" },
      { token: "date", desc: "Current local date (yyyy-MM-dd)" },
      { token: "healthy_count", desc: "Number of healthy (OK) battery devices" },
      { token: "low_count", desc: "Number of Low battery devices" },
      { token: "low_icon", desc: "Low status icon" },
      { token: "low_list", desc: "List of Low devices with % and room" },
      { token: "low_threshold", desc: "Configured Low battery % threshold" },
      { token: "ok_icon", desc: "Healthy status icon" },
      { token: "stale_count", desc: "Number of Stale / Offline devices" },
      { token: "stale_hours", desc: "Configured Stale activity hours threshold" },
      { token: "stale_icon", desc: "Stale status icon" },
      { token: "stale_list", desc: "List of Stale devices with last activity" },
      { token: "status_icon", desc: "Dynamic overall status icon (Critical / Low / Stale / Healthy)" },
      { token: "time", desc: "Current local time (HH:mm)" },
      { token: "total_count", desc: "Total monitored battery devices" }
    ];
    if (showType) {
      sumVars.push({ token: "replace_count", desc: "Total replacement batteries needed" });
      sumVars.push({ token: "replace_list", desc: "Replacement shopping list by Battery Type" });
    }

    var alVars = [
      { token: "battery", desc: "Triggered device battery percentage" },
      { token: "critical_icon", desc: "Critical status icon" },
      { token: "critical_threshold", desc: "Configured Critical battery % threshold" },
      { token: "date", desc: "Current local date (yyyy-MM-dd)" },
      { token: "device_name", desc: "Triggered device display name" },
      { token: "driver", desc: "Device driver name" },
      { token: "last_activity", desc: "Relative last activity timestamp" },
      { token: "low_icon", desc: "Low status icon" },
      { token: "low_threshold", desc: "Configured Low battery % threshold" },
      { token: "ok_icon", desc: "Healthy status icon" },
      { token: "room", desc: "Device room name" },
      { token: "stale_icon", desc: "Stale status icon" },
      { token: "status_icon", desc: "Dynamic status icon for the device" },
      { token: "time", desc: "Current local time (HH:mm)" }
    ];
    if (showType) {
      alVars.push({ token: "battery_type", desc: "Configured battery type for this device" });
    }

    mountTemplateBuilder({
      mountId: "rcSummaryTemplateBuilder",
      heading: "Scheduled Summary Message Template",
      headerIcon: "fa-calendar-lines",
      titleLabel: "Summary Title (supports text, status icons, and {variables})",
      bodyLabel: "Summary Main Section (supports multi-line text, status icons, and {variables})",
      titleKey: "summaryTitle",
      bodyKey: "summaryBody",
      previewVars: BOOT.summaryPreviewVars || {},
      variables: sumVars
    });

    mountTemplateBuilder({
      mountId: "rcAlertTemplateBuilder",
      heading: "Immediate Critical Alert Message Template",
      headerIcon: "fa-bell-exclamation",
      titleLabel: "Alert Title (supports text, status icons, and {variables})",
      bodyLabel: "Alert Main Section (supports multi-line text, status icons, and {variables})",
      titleKey: "alertTitle",
      bodyKey: "alertBody",
      previewVars: BOOT.alertPreviewVars || {},
      variables: alVars
    });

    window._rcBatteryCfgFlushTpl = function() {
      if (tplSaveTimer) persistTemplatesNow();
    };
    if (!window._rcBatteryTplSubmitBound) {
      window._rcBatteryTplSubmitBound = true;
      document.addEventListener("submit", function() {
        if (typeof window._rcBatteryCfgFlushTpl === "function") window._rcBatteryCfgFlushTpl();
      }, true);
    }
  }

  function bindTestNotificationButton(btnId, statusId, endpointPath, sentLabel) {
    var btn = document.getElementById(btnId);
    var statusEl = document.getElementById(statusId);
    if (!btn || btn._rcBound) return;
    btn._rcBound = true;
    btn.addEventListener("click", function(ev) {
      ev.preventDefault();
      ev.stopPropagation();
      if (!BOOT.accessToken || !BOOT.editorKey) {
        if (statusEl) statusEl.textContent = "Enable OAuth in Apps Code first.";
        return;
      }
      if (statusEl) statusEl.textContent = "Saving settings & sending...";
      var saveForm = window.commitHubitatAppFormNow ? window.commitHubitatAppFormNow(BOOT.appId) : Promise.resolve(true);
      saveForm.then(function() {
        var u = String(BOOT.apiBase || ("/apps/api/" + BOOT.appId)) + endpointPath + "?access_token=" + encodeURIComponent(String(BOOT.accessToken));
        return fetch(u, {
          method: "POST",
          credentials: "same-origin",
          headers: { "Content-Type": "application/json; charset=UTF-8" },
          body: JSON.stringify({
            editor_key: String(BOOT.editorKey),
            templates: {
              summaryTitle: tplDraft.summaryTitle,
              summaryBody: tplDraft.summaryBody,
              alertTitle: tplDraft.alertTitle,
              alertBody: tplDraft.alertBody
            }
          })
        });
      })
        .then(function(r) { return isCfgRespValid(r) ? r.json() : { ok: false, error: "HTTP " + (r ? r.status : 0) }; })
        .then(function(res) {
          if (statusEl) {
            statusEl.textContent = (res && res.ok) ? sentLabel : ("Not sent: " + ((res && res.error) || "Select Notification Devices first"));
          }
          if (res && res.ok) setTplSaveBadges("Saved", false);
        })
        .catch(function(err) {
          if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Test notification failed:", err);
          if (statusEl) statusEl.textContent = "Failed sending test notification.";
        });
    });
  }
''' + "\n" + '''
  function formatSummaryBadgeLabel(isOn, freqVal, hourVal) {
    if (!isOn) return "Disabled";
    var f = freqVal === "every2days" ? "Every 2 days" : (freqVal === "weekly" ? "Weekly" : "Daily");
    return f + " " + String(hourVal || "08:00");
  }

  function refreshNotificationsSectionBadges() {
    var nCnt = Array.isArray(BOOT.notifyIds) ? BOOT.notifyIds.length : 0;
    var sumCb = document.querySelector('input[type="checkbox"][name="settings[enableScheduledSummary]"], input[type="checkbox"][id*="enableScheduledSummary"]');
    var sumOn = sumCb ? Boolean(sumCb.checked) : Boolean(BOOT.scheduledSummaryOn);
    var freqSel = document.querySelector('select[name="settings[summaryFrequency]"], select[name="summaryFrequency"]');
    var freqVal = freqSel ? String(freqSel.value || "daily") : String(BOOT.summaryFrequency || "daily");
    var hrSel = document.querySelector('select[name="settings[summaryHour]"], select[name="summaryHour"]');
    var hrVal = hrSel ? String(hrSel.value || "08:00") : String(BOOT.summaryHour || "08:00");
    var alCb = document.querySelector('input[type="checkbox"][name="settings[enableImmediateCritical]"], input[type="checkbox"][id*="enableImmediateCritical"]');
    var alOn = alCb ? Boolean(alCb.checked) : Boolean(BOOT.immediateCriticalOn);

    var devSubBadge = document.querySelector('details.rc-sub-accordion[data-subsec-key="devices"] > summary .rc-cfg-sub-badge');
    if (devSubBadge) devSubBadge.textContent = nCnt + " selected";
    var sumSubBadge = document.querySelector('details.rc-sub-accordion[data-subsec-key="summary"] > summary .rc-cfg-sub-badge');
    if (sumSubBadge) sumSubBadge.textContent = formatSummaryBadgeLabel(sumOn, freqVal, hrVal);
    var alSubBadge = document.querySelector('details.rc-sub-accordion[data-subsec-key="alert"] > summary .rc-cfg-sub-badge');
    if (alSubBadge) alSubBadge.textContent = alOn ? "Enabled" : "Disabled";

    var parentBadge = document.querySelector('details[data-sec-key="notifications and alerts"] > summary .rc-cfg-acc-badge');
    if (parentBadge) {
      var devWord = nCnt === 1 ? "1 device" : (nCnt + " devices");
      var sumPart = sumOn ? ("Summary: " + formatSummaryBadgeLabel(true, freqVal, hrVal)) : "Summary: Off";
      var alPart = alOn ? "Critical Alert: On" : "Critical Alert: Off";
      parentBadge.textContent = devWord + " · " + sumPart + " · " + alPart;
    }
  }

  function applyConfigLayout() {
    if (isMutating) return;
    isMutating = true;
    try {
      var headerCard = document.querySelector(".rc-header-card");
      if (headerCard) {
        var hdrCell = headerCard.closest(".mdl-cell");
        if (hdrCell) hdrCell.style.setProperty("display", "none", "important");
        var pCard = headerCard.closest(".mdl-card");
        if (pCard) pCard.classList.add("rc-header-section-wrapper");
      }
      var cfgFlagIn = document.querySelector('input[name="settings[devicePoolConfiguredFlag]"], input[id*="devicePoolConfiguredFlag"]');
      if (cfgFlagIn) {
        var flagCell = cfgFlagIn.closest(".mdl-cell") || cfgFlagIn.parentElement;
        if (flagCell && !flagCell.classList.contains("rc-config-section-card")) {
          flagCell.classList.add("native-config-hidden");
          flagCell.style.setProperty("display", "none", "important");
        }
      }

      var SECTION_TITLES = {
        "thresholds and stale detection": true,
        "trend and drain rate": true,
        "battery history and graphing": true,
        "notifications and alerts": true,
        "excluded battery devices (optional)": true,
        "security & oauth token": true,
        "logging": true
      };
      var isFooter = function(node) {
        if (!node) return false;
        return node.id === "Done" || node.id === "removeApp" || Boolean(node.querySelector && node.querySelector('#Done, #removeApp, button[name*="_action"], input[name*="_action"]'));
      };

      var headings = [];
      document.querySelectorAll("h2, h3, h4, h5, legend, .section-title, .mdl-card__title-text, .collapse-title").forEach(function(h) {
        if (h.closest(".rc-header-card, .capability")) return;
        var txt = String(h.textContent || "").replace(/\\s+/g, " ").trim().toLowerCase();
        if (SECTION_TITLES[txt] && headings.indexOf(h) === -1) headings.push(h);
      });

      function formatRetentionConfigBadge(daysVal) {
        var d = Math.max(1, Math.min(3650, Number(daysVal || 365)));
        if (d === 365) return "Retention: 1 year (365 days)";
        if (d % 365 === 0) return "Retention: " + (d / 365) + " years (" + d + " days)";
        return "Retention: " + d + (d === 1 ? " day" : " days");
      }

      function formatSmoothingConfigBadge(smVal) {
        var s = String(smVal || "smooth").toLowerCase();
        var map = { high: "High", light: "Light", medium: "Medium", off: "Off (Raw)", smooth: "Smooth", stepped: "Stepped" };
        return "Curve: " + (map[s] || "Smooth");
      }

      function formatTrendUnitConfigBadge(uVal) {
        var u = String(uVal || "week").toLowerCase();
        return "Unit: " + (u === "day" ? "%/day" : (u === "month" ? "%/month" : "%/week"));
      }

      function formatTrendRateNum(n) {
        var v = Math.round(Number(n || 0) * 100) / 100;
        return String(v);
      }

      function formatTrendThresholdsBadge(fastWk, drainWk, uVal) {
        var f = Math.max(0.1, Number(fastWk || 2.0));
        var d = Math.max(0.05, Math.min(Math.max(0.05, f - 0.05), Number(drainWk || 0.25)));
        return formatTrendUnitConfigBadge(uVal) + " · Fast >= " + formatTrendRateNum(f) + "%/week · Draining " + formatTrendRateNum(d) + "–" + formatTrendRateNum(f) + "%/week · Stable < " + formatTrendRateNum(d) + "%/week";
      }

      function getInitialBadgeForSection(secKey) {
        if (secKey === "thresholds and stale detection") {
          return "Low <= " + Number(BOOT.lowThresholdPct || 25) + "% · Critical <= " + Number(BOOT.criticalThresholdPct || 10) + "% · Stale > " + Number(BOOT.staleHours || 24) + "h";
        }
        if (secKey === "trend and drain rate") {
          return formatTrendThresholdsBadge(BOOT.fastDrainRatePerWeek || 2.0, BOOT.drainingRatePerWeek || 0.25, BOOT.trendRateUnit || "week");
        }
        if (secKey === "battery history and graphing") {
          return formatRetentionConfigBadge(BOOT.historyRetentionDays || 365) + " · " + formatSmoothingConfigBadge(BOOT.graphSmoothing || "smooth");
        }
        if (secKey === "notifications and alerts") {
          var nCnt = Array.isArray(BOOT.notifyIds) ? BOOT.notifyIds.length : 0;
          var devWord = nCnt === 1 ? "1 device" : (nCnt + " devices");
          var sumPart = BOOT.scheduledSummaryOn ? ("Summary: " + formatSummaryBadgeLabel(true, BOOT.summaryFrequency, BOOT.summaryHour)) : "Summary: Off";
          var alPart = BOOT.immediateCriticalOn ? "Critical Alert: On" : "Critical Alert: Off";
          return devWord + " · " + sumPart + " · " + alPart;
        }
        if (secKey === "excluded battery devices (optional)") {
          var eCnt = Array.isArray(BOOT.excludedIds) ? BOOT.excludedIds.length : 0;
          return eCnt + " excluded";
        }
        if (secKey === "security & oauth token") {
          return BOOT.accessToken ? "OAuth Active" : "OAuth Off";
        }
        if (secKey === "logging") {
          if (BOOT.enableDebug) return "Info + Debug";
          return (BOOT.enableInfo !== false) ? "Info On" : "Errors/Warnings Only";
        }
        return "";
      }

      headings.forEach(function(h) {
        if (h.closest(".rc-config-section-card")) return;
        var rawTitle = String(h.textContent || "").replace(/\\s+/g, " ").trim();
        var secKey = rawTitle.toLowerCase();
        var cur = h.parentElement;
        var topEl = h;
        while (cur && cur !== document.body && cur.tagName !== "FORM" && cur.tagName !== "MAIN") {
          if (cur.querySelector(".rc-header-card") || isFooter(cur)) break;
          var cnt = headings.filter(function(x) { return cur.contains(x); }).length;
          if (cnt > 1) break;
          topEl = cur;
          cur = cur.parentElement;
        }
        if (topEl && topEl.parentElement) {
          var det = document.createElement("details");
          det.className = "rc-config-section-card p-card p-component border-1 surface-border border-round-lg shadow-none mb-3 hubitat-accordion";
          det.setAttribute("data-sec-key", secKey);

          var sumEl = document.createElement("summary");
          var badgeTxt = getInitialBadgeForSection(secKey);
          var badgeHtml = badgeTxt ? ('<span class="rc-meta-pill rc-cfg-acc-badge">' + esc(badgeTxt) + '</span>') : "";
          sumEl.innerHTML = '<div class="hubitat-summary-left flex align-items-center"><span>' + esc(rawTitle) + '</span></div>' +
            '<div class="hubitat-summary-right">' + badgeHtml + '<span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span></div>';

          var bodyWrap = document.createElement("div");
          bodyWrap.className = "rc-accordion-body rc-cfg-accordion-body";

          det.appendChild(sumEl);
          det.appendChild(bodyWrap);
          topEl.parentElement.insertBefore(det, topEl);

          h.classList.add("rc-cfg-native-heading-hidden");
          var nx = topEl;
          while (nx) {
            var after = nx.nextElementSibling;
            if (nx !== topEl) {
              if (nx.classList && nx.classList.contains("rc-config-section-card")) break;
              var hitsOther = headings.some(function(sh) { return sh !== h && (nx === sh || nx.contains(sh)); });
              if (hitsOther || isFooter(nx)) break;
            }
            bodyWrap.appendChild(nx);
            nx = after;
          }
        }
      });

      var notifCardBody = document.querySelector('details[data-sec-key="notifications and alerts"] > .rc-cfg-accordion-body');
      if (notifCardBody && !notifCardBody._rcSubWrapped) {
        var markers = Array.prototype.slice.call(notifCardBody.querySelectorAll(".rc-cfg-subsec-marker"));
        if (markers.length > 0) {
          notifCardBody._rcSubWrapped = true;
          var hostContainer = notifCardBody;
          if (markers.length > 1) {
            var anc = markers[0].parentElement;
            while (anc && anc !== notifCardBody && !anc.contains(markers[1])) {
              anc = anc.parentElement;
            }
            if (anc && notifCardBody.contains(anc)) hostContainer = anc;
          }
          var findChildOfHost = function(node) {
            var curEl = node;
            while (curEl && curEl.parentElement && curEl.parentElement !== hostContainer) {
              curEl = curEl.parentElement;
            }
            return (curEl && curEl.parentElement === hostContainer) ? curEl : null;
          };

          var startCells = markers.map(function(mk) { return findChildOfHost(mk); });
          markers.forEach(function(mk, idx) {
            var startCell = startCells[idx];
            if (!startCell || !startCell.parentElement) return;
            var subKey = String(mk.getAttribute("data-subsec") || "");
            var subTitle = String(mk.getAttribute("data-title") || "Sub-Section");
            var subAccent = String(mk.getAttribute("data-accent") || "");

            var subDet = document.createElement("details");
            subDet.className = "p-card p-component border-1 surface-border border-round-lg shadow-none hubitat-accordion rc-sub-accordion" +
              (subAccent === "summary" ? " rc-accent-summary" : (subAccent === "alert" ? " rc-accent-alert" : ""));
            subDet.setAttribute("data-subsec-key", subKey);

            var initSubBadge = "";
            if (subKey === "devices") {
              initSubBadge = (Array.isArray(BOOT.notifyIds) ? BOOT.notifyIds.length : 0) + " selected";
            } else if (subKey === "summary") {
              initSubBadge = formatSummaryBadgeLabel(Boolean(BOOT.scheduledSummaryOn), BOOT.summaryFrequency, BOOT.summaryHour);
            } else if (subKey === "alert") {
              initSubBadge = BOOT.immediateCriticalOn ? "Enabled" : "Disabled";
            }

            var subSum = document.createElement("summary");
            subSum.innerHTML = '<div class="hubitat-summary-left flex align-items-center"><span>' + esc(subTitle) + '</span></div>' +
              '<div class="hubitat-summary-right">' +
              (initSubBadge ? ('<span class="rc-meta-pill rc-cfg-sub-badge">' + esc(initSubBadge) + '</span>') : '') +
              '<span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span></div>';

            var subBody = document.createElement("div");
            subBody.className = "rc-accordion-body rc-sub-accordion-body";

            subDet.appendChild(subSum);
            subDet.appendChild(subBody);
            hostContainer.insertBefore(subDet, startCell);

            var nextStart = (idx + 1 < startCells.length) ? startCells[idx + 1] : null;
            var curCell = startCell;
            while (curCell && curCell !== nextStart) {
              var nxtCell = curCell.nextElementSibling;
              if (curCell.classList && curCell.classList.contains("rc-sub-accordion")) break;
              subBody.appendChild(curCell);
              curCell = nxtCell;
            }
          });
        }
      }
''' + "\n" + '''
      if (window.initHubitatPrimeSwitches) window.initHubitatPrimeSwitches(document);
      upgradeNativeSelectsToPrimeDropdowns();

      ["lowThresholdPct", "criticalThresholdPct", "staleHours"].forEach(function(nm) {
        document.querySelectorAll('input[name="settings[' + nm + ']"], input[name="' + nm + '"], input[id*="' + nm + '"]').forEach(function(inp) {
          if (inp._rcThrBadgeBound) return;
          inp._rcThrBadgeBound = true;
          var syncThrBadge = function() {
            var lIn = document.querySelector('input[name="settings[lowThresholdPct]"], input[name="lowThresholdPct"]');
            var cIn = document.querySelector('input[name="settings[criticalThresholdPct]"], input[name="criticalThresholdPct"]');
            var sIn = document.querySelector('input[name="settings[staleHours]"], input[name="staleHours"]');
            var lVal = lIn && lIn.value !== "" ? Number(lIn.value) : Number(BOOT.lowThresholdPct || 25);
            var cVal = cIn && cIn.value !== "" ? Number(cIn.value) : Number(BOOT.criticalThresholdPct || 10);
            var sVal = sIn && sIn.value !== "" ? Number(sIn.value) : Number(BOOT.staleHours || 24);
            var thrBadge = document.querySelector('details[data-sec-key="thresholds and stale detection"] > summary .rc-cfg-acc-badge');
            if (thrBadge) thrBadge.textContent = "Low <= " + lVal + "% · Critical <= " + cVal + "% · Stale > " + sVal + "h";
          };
          inp.addEventListener("input", syncThrBadge);
          inp.addEventListener("change", syncThrBadge);
        });
      });

      var renderTrendThresholdsPreviewAndBadge = function(changedName) {
        var fIn = document.querySelector('input[name="settings[fastDrainRatePerWeek]"], input[name="fastDrainRatePerWeek"], input[id*="fastDrainRatePerWeek"]');
        var dIn = document.querySelector('input[name="settings[drainingRatePerWeek]"], input[name="drainingRatePerWeek"], input[id*="drainingRatePerWeek"]');
        var sIn = document.querySelector('input[name="settings[stableMaxRatePerWeek]"], input[name="stableMaxRatePerWeek"], input[id*="stableMaxRatePerWeek"]');
        var uEl = document.querySelector('select[name="settings[trendRateUnit]"], select[name="trendRateUnit"], select[id*="trendRateUnit"]');
        if (changedName === "drainingRatePerWeek" && dIn && sIn && dIn.value !== "") {
          sIn.value = dIn.value;
        } else if (changedName === "stableMaxRatePerWeek" && sIn && dIn && sIn.value !== "") {
          dIn.value = sIn.value;
        }
        var fRaw = (fIn && fIn.value !== "") ? Number(String(fIn.value).replace(",", ".")) : Number(BOOT.fastDrainRatePerWeek || 2.0);
        var dRaw = (dIn && dIn.value !== "") ? Number(String(dIn.value).replace(",", ".")) : Number(BOOT.drainingRatePerWeek || 0.25);
        var tu = uEl ? String(uEl.value || "week") : String(BOOT.trendRateUnit || "week");
        if (isNaN(fRaw) || fRaw <= 0) fRaw = 2.0;
        if (isNaN(dRaw) || dRaw <= 0) dRaw = 0.25;
        var fWk = Math.max(0.1, Math.min(100, fRaw));
        var dWk = Math.max(0.05, Math.min(Math.max(0.05, Math.round((fWk - 0.05) * 100) / 100), dRaw));

        var trBadge = document.querySelector('details[data-sec-key="trend and drain rate"] > summary .rc-cfg-acc-badge');
        if (trBadge) trBadge.textContent = formatTrendThresholdsBadge(fWk, dWk, tu);

        var prevBox = document.getElementById("rcTrendThresholdsPreview");
        if (prevBox) {
          var fmtU = window.formatHbmThresholdInUnit || function(w, u) { return w + "%/week"; };
          prevBox.innerHTML = '<div class="rc-tpl-preview mt-1">' +
            '<div class="rc-tpl-preview-hdr">Active Classification Bands (Per Week · Per Day · Per Month)</div>' +
            '<div class="flex flex-column gap-2 mt-1 text-sm">' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2">' +
                '<span class="hbm-trd-pop-badge is-fast"><i class="fa-regular fa-triangle-exclamation"></i><span>Fast Drain</span></span>' +
                '<span class="font-semibold text-900">&ge; ' + esc(fmtU(fWk, "week")) + ' <span class="text-600 font-normal">(&ge; ' + esc(fmtU(fWk, "day")) + ' &middot; &ge; ' + esc(fmtU(fWk, "month")) + ')</span></span>' +
              '</div>' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2">' +
                '<span class="hbm-trd-pop-badge is-draining"><i class="fa-regular fa-arrow-down"></i><span>Draining</span></span>' +
                '<span class="font-semibold text-900">' + esc(fmtU(dWk, "week")) + ' &ndash; &lt; ' + esc(fmtU(fWk, "week")) + ' <span class="text-600 font-normal">(' + esc(fmtU(dWk, "day")) + ' &ndash; &lt; ' + esc(fmtU(fWk, "day")) + ' &middot; ' + esc(fmtU(dWk, "month")) + ' &ndash; &lt; ' + esc(fmtU(fWk, "month")) + ')</span></span>' +
              '</div>' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2">' +
                '<span class="hbm-trd-pop-badge is-stable"><i class="fa-regular fa-arrow-right"></i><span>Stable</span></span>' +
                '<span class="font-semibold text-900">&lt; ' + esc(fmtU(dWk, "week")) + ' <span class="text-600 font-normal">(&lt; ' + esc(fmtU(dWk, "day")) + ' &middot; &lt; ' + esc(fmtU(dWk, "month")) + ')</span></span>' +
              '</div>' +
            '</div>' +
          '</div>';
        }
      };
      ["trendRateUnit", "fastDrainRatePerWeek", "drainingRatePerWeek", "stableMaxRatePerWeek"].forEach(function(nm) {
        document.querySelectorAll('select[name="settings[' + nm + ']"], select[name="' + nm + '"], select[id*="' + nm + '"], input[name="settings[' + nm + ']"], input[name="' + nm + '"], input[id*="' + nm + '"]').forEach(function(inp) {
          if (inp._rcTrdThrBound) return;
          inp._rcTrdThrBound = true;
          inp.addEventListener("input", function() { renderTrendThresholdsPreviewAndBadge(nm); });
          inp.addEventListener("change", function() { renderTrendThresholdsPreviewAndBadge(nm); });
        });
      });
      renderTrendThresholdsPreviewAndBadge("");

      var syncGraphingSectionBadge = function() {
        var rEl = document.querySelector('input[name="settings[historyRetentionDays]"], input[name="historyRetentionDays"], input[id*="historyRetentionDays"]');
        var sEl = document.querySelector('select[name="settings[graphSmoothing]"], select[name="graphSmoothing"], select[id*="graphSmoothing"]');
        var v = (rEl && rEl.value !== "") ? Number(rEl.value) : Number(BOOT.historyRetentionDays || 365);
        var sm = sEl ? String(sEl.value || "smooth") : String(BOOT.graphSmoothing || "smooth");
        var b = document.querySelector('details[data-sec-key="battery history and graphing"] > summary .rc-cfg-acc-badge');
        if (b && !isNaN(v)) b.textContent = formatRetentionConfigBadge(v) + " · " + formatSmoothingConfigBadge(sm);
      };
      document.querySelectorAll('input[name="settings[historyRetentionDays]"], input[name="historyRetentionDays"], input[id*="historyRetentionDays"], select[name="settings[graphSmoothing]"], select[name="graphSmoothing"], select[id*="graphSmoothing"]').forEach(function(gIn) {
        if (gIn._rcRetBadgeBound) return;
        gIn._rcRetBadgeBound = true;
        gIn.addEventListener("input", syncGraphingSectionBadge);
        gIn.addEventListener("change", syncGraphingSectionBadge);
      });

      var syncHistBtn = document.getElementById("syncBatteryHistoryBtn");
      var syncHistIco = document.getElementById("syncBatteryHistoryBtnIcon");
      var syncHistTxt = document.getElementById("syncHistoryStatusTxt");
      if (syncHistBtn && !syncHistBtn._rcBound) {
        syncHistBtn._rcBound = true;
        syncHistBtn.addEventListener("click", function(ev) {
          ev.preventDefault();
          ev.stopPropagation();
          if (!BOOT.accessToken || !BOOT.editorKey) {
            if (syncHistTxt) syncHistTxt.textContent = "Enable OAuth in Apps Code first.";
            return;
          }
          if (syncHistIco) syncHistIco.className = "p-button-icon p-button-icon-left fa-regular fa-spinner fa-spin";
          if (syncHistTxt) syncHistTxt.textContent = "Syncing history...";
          var commitFirst = window.commitHubitatAppFormNow ? window.commitHubitatAppFormNow(BOOT.appId) : Promise.resolve(true);
          commitFirst.then(function() {
            var u = String(BOOT.apiBase || ("/apps/api/" + BOOT.appId)) + "/api/history/backfill?access_token=" + encodeURIComponent(String(BOOT.accessToken));
            return fetch(u, {
              method: "POST",
              credentials: "same-origin",
              headers: { "Content-Type": "application/json; charset=UTF-8" },
              body: JSON.stringify({ editor_key: String(BOOT.editorKey) })
            });
          })
            .then(function(r) { return isCfgRespValid(r) ? r.json() : { ok: false }; })
            .then(function(res) {
              if (syncHistIco) syncHistIco.className = "p-button-icon p-button-icon-left fa-regular fa-clock-rotate-left";
              if (syncHistTxt) {
                syncHistTxt.textContent = (res && res.ok)
                  ? ("Synced " + Number(res.totalStoredPoints || 0) + " points across " + Number(res.devicesScanned || 0) + " devices")
                  : "History sync failed.";
              }
            })
            .catch(function(err) {
              if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] History sync failed:", err);
              if (syncHistIco) syncHistIco.className = "p-button-icon p-button-icon-left fa-regular fa-clock-rotate-left";
              if (syncHistTxt) syncHistTxt.textContent = "History sync failed.";
            });
        });
      }

      ["enableScheduledSummary", "summaryFrequency", "summaryHour", "enableImmediateCritical"].forEach(function(nm) {
        document.querySelectorAll('[name="settings[' + nm + ']"], [name="' + nm + '"], [id*="' + nm + '"]').forEach(function(ctrl) {
          if (ctrl._rcNotifBadgeBound) return;
          ctrl._rcNotifBadgeBound = true;
          ctrl.addEventListener("change", refreshNotificationsSectionBadges);
          ctrl.addEventListener("click", function() { setTimeout(refreshNotificationsSectionBadges, 10); });
        });
      });
      refreshNotificationsSectionBadges();

      mountModernDevicePicker("rcNotifyDevicePicker", "notificationDevices", "capability.notification", BOOT.notifyIds, "No Notification devices found on this hub.", "selected");
      mountModernDevicePicker("rcExcludedDevicePicker", "excludedBatteryDevices", "capability.battery", BOOT.excludedIds, "No Battery devices found on this hub.", "excluded");
      mountAllNotificationTemplateBuilders();

      bindTestNotificationButton("sendTestSummaryBtn", "testSummaryStatusTxt", "/api/notify/test", "Summary sent!");
      bindTestNotificationButton("sendTestAlertBtn", "testAlertStatusTxt", "/api/notify/testAlert", "Critical alert sent!");

      var nativeRegen = null;
      document.querySelectorAll('.rc-config-section-card button, .rc-config-section-card input[type="button"], .rc-config-section-card input[type="submit"]').forEach(function(b) {
        if (b.id === "proxyRegenerateOAuthBtn" || b.id === "sendTestSummaryBtn" || b.id === "sendTestAlertBtn" || b.id === "syncBatteryHistoryBtn" || b.classList.contains("rc-tpl-chip") || b.classList.contains("rc-tpl-reset-btn") || b.closest(".capability")) return;
        var t = ((b.getAttribute("name") || "") + " " + (b.value || "") + " " + (b.textContent || "")).toLowerCase();
        if (t.indexOf("regeneratetokenbtn") !== -1 || t.indexOf("regenerate oauth token") !== -1) {
          nativeRegen = b;
          var cell = b.closest(".mdl-cell");
          if (cell && !cell.querySelector("#proxyRegenerateOAuthBtn")) {
            cell.classList.add("native-config-hidden");
            cell.style.setProperty("display", "none", "important");
          } else {
            b.classList.add("native-config-hidden");
            b.style.setProperty("display", "none", "important");
          }
        }
      });
      window._rcCfgNativeRegenBtn = nativeRegen;

      document.querySelectorAll('#Done, button[name*="_action_next"], input[name*="_action_next"]').forEach(function(doneBtn) {
        var lblSpan = doneBtn.querySelector ? doneBtn.querySelector(".p-button-label") : null;
        if (lblSpan && String(lblSpan.textContent || "").trim() === "Next") {
          lblSpan.textContent = "Done";
        } else if (!lblSpan && doneBtn.tagName === "BUTTON" && String(doneBtn.textContent || "").trim() === "Next") {
          doneBtn.textContent = "Done";
        } else if (doneBtn.tagName === "INPUT" && String(doneBtn.value || "").trim() === "Next") {
          doneBtn.value = "Done";
        }
      });

      var regenProxy = document.getElementById("proxyRegenerateOAuthBtn");
      if (regenProxy && !regenProxy._rcBound) {
        regenProxy._rcBound = true;
        regenProxy.addEventListener("click", function(ev) {
          ev.preventDefault();
          ev.stopPropagation();
          var targetNative = window._rcCfgNativeRegenBtn || nativeRegen;
          if (!targetNative) return;
          var m = document.getElementById("rcCfgRegenModal");
          if (!m) {
            m = document.createElement("div");
            m.id = "rcCfgRegenModal";
            m.className = "p-dialog-mask p-component-overlay p-component-overlay-enter rc-modal-overlay";
            m.innerHTML = '<div class="p-dialog p-component p-confirm-dialog hubitat-confirm-dialog" role="alertdialog" aria-labelledby="rcCfgRegenTitle" aria-modal="true" style="display:flex;flex-direction:column;pointer-events:auto;"><div class="p-dialog-header"><span id="rcCfgRegenTitle" class="p-dialog-title">Regenerate OAuth Token</span><div class="p-dialog-header-icons"><button id="rcCfgRegenClose" class="p-dialog-header-icon p-dialog-header-close p-link" aria-label="Close" type="button"><i class="fa-regular fa-xmark"></i></button></div></div><div class="p-dialog-content"><span class="fa-regular fa-triangle-exclamation p-confirm-dialog-icon"></span><span class="p-confirm-dialog-message">This immediately rotates the OAuth access token and write editor key for Hub Battery Monitor. Continue?</span></div><div class="p-dialog-footer"><button id="rcCfgRegenNo" class="p-button p-component p-confirm-dialog-reject p-button-primary" type="button"><span class="p-button-label">Cancel</span></button><button id="rcCfgRegenYes" class="p-button p-component p-confirm-dialog-accept p-button-text" type="button"><span class="p-button-label">Regenerate</span></button></div></div>';
            document.body.appendChild(m);
            var cls = function() { m.classList.remove("rc-modal-open"); m.style.display = "none"; };
            m.addEventListener("click", function(e2) { if (e2.target === m) cls(); });
            if (window._rcCfgRegenKeyHandler) {
              document.removeEventListener("keydown", window._rcCfgRegenKeyHandler);
              window._rcCfgRegenKeyHandler = null;
            }
            window._rcCfgRegenKeyHandler = function(e2) {
              if ((e2.key === "Escape" || e2.key === "Esc") && m.classList.contains("rc-modal-open")) {
                e2.preventDefault();
                cls();
              }
            };
            document.addEventListener("keydown", window._rcCfgRegenKeyHandler);
            document.getElementById("rcCfgRegenClose").addEventListener("click", function(e2) { e2.preventDefault(); cls(); });
            document.getElementById("rcCfgRegenNo").addEventListener("click", function(e2) { e2.preventDefault(); cls(); });
            document.getElementById("rcCfgRegenYes").addEventListener("click", function(e2) { e2.preventDefault(); cls(); targetNative.click(); });
          }
          m.style.display = "flex";
          m.classList.add("rc-modal-open");
          var noBtn = document.getElementById("rcCfgRegenNo");
          if (noBtn) setTimeout(function() { try { noBtn.focus(); } catch (eF) {} }, 10);
        });
      }
    } finally {
      isMutating = false;
    }
  }

  function initCfg() {
    var staleBackCfg = document.getElementById("rcBackToParentWrap");
    if (staleBackCfg && staleBackCfg.parentNode) staleBackCfg.parentNode.removeChild(staleBackCfg);
    var staleModal = document.getElementById("rcCfgRegenModal");
    if (staleModal && staleModal.parentNode) staleModal.parentNode.removeChild(staleModal);
    var cfgObs = new MutationObserver(function() {
      if (!document.querySelector(".rc-header-card")) {
        if (typeof window._rcBatteryCfgSpaCleanup === "function") {
          window._rcBatteryCfgSpaCleanup();
        }
      }
    });
    if (document.body) cfgObs.observe(document.body, { childList: true, subtree: true });
    window._rcBatteryCfgSpaCleanup = function() {
      try { cfgObs.disconnect(); } catch (eO) {}
      if (tplSaveTimer) { clearTimeout(tplSaveTimer); tplSaveTimer = null; }
      if (cfgLayoutTimer) { clearTimeout(cfgLayoutTimer); cfgLayoutTimer = null; }
      window._rcBatteryCfgFlushTpl = null;
      if (window._rcCfgRegenKeyHandler) {
        document.removeEventListener("keydown", window._rcCfgRegenKeyHandler);
        window._rcCfgRegenKeyHandler = null;
      }
      var oldM = document.getElementById("rcCfgRegenModal");
      if (oldM && oldM.parentNode) oldM.parentNode.removeChild(oldM);
      if (typeof window.hideRcHelpPortal === "function") window.hideRcHelpPortal();
      document.querySelectorAll(".p-dropdown-panel").forEach(function(p) {
        if (p._pvOwnerSelect && !document.body.contains(p._pvOwnerSelect) && p.parentNode) {
          p.parentNode.removeChild(p);
        }
      });
    };
    applyConfigLayout();
    autoSyncBatteryPool();
    cfgLayoutTimer = setTimeout(applyConfigLayout, 180);
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", initCfg, { once: true });
  else initCfg();
'''
}

// ============================================================================
// COMPARE SUB-PAGE & STANDALONE FULLSCREEN JS BUNDLE
// ============================================================================

String getComparePageBundleJs() {
    return getCachedStaticString("comparePageBundleJs") {
        StringBuilder b = new StringBuilder(65536)
        b.append("(function(){\n")
        b.append(getSharedJsPrelude())
        b.append("\nwindow._rcMountBatteryCompare_${STATIC_BUNDLE_VERSION}=function(BOOT){\n")
        b.append(getComparePageControllerJs())
        b.append("\n};\n})();")
        return b.toString()
    }
}

String getComparePageControllerJs() {
    return '''
  if (typeof window._rcBatteryCompareSpaCleanup === "function") {
    try { window._rcBatteryCompareSpaCleanup(); } catch (eClean) {}
  }

  BOOT = BOOT || {};
  var snap = BOOT.initialData || {};
  var CHART_JS_CDN_URL = "https://cdn.jsdelivr.net/npm/chart.js@4.4.3/dist/chart.umd.min.js";
  var CHART_JS_SRI = "sha384-JUh163oCRItcbPme8pYnROHQMC6fNKTBWtRG3I3I0erJkzNgL7uxKlNwcrcFKeqF";
  var CHART_PALETTE = ["#007bff", "#e83e8c", "#20c997", "#fd7e14", "#6f42c1", "#17a2b8", "#28a745", "#dc3545", "#6610f2", "#0dcaf0", "#d97706", "#198754"];

  var cmpState = {
    data: snap,
    devices: Array.isArray(snap.devices) ? snap.devices : [],
    rooms: Array.isArray(snap.rooms) ? snap.rooms : [],
    deviceTypeCatalog: Array.isArray(snap.deviceTypeCatalog) ? snap.deviceTypeCatalog : [],
    colorById: {},
    selectedMap: {},
    rangeKey: "1y",
    curveMode: String(snap.graphSmoothing || "smooth"),
    trendUnit: String(snap.trendRateUnit || "week"),
    historyCache: null,
    chartInstance: null,
    chartReady: false,
    hoverX: null,
    filters: {
      status: "all",
      trend: "",
      batteryExpr: "",
      search: "",
      driver: "",
      deviceType: "",
      room: "",
      activity: ""
    },
    sortCol: "name",
    sortDir: 1,
    batComboCtrl: null,
    headerBuilt: false
  };

  function esc(s) { return escapeHtml(s); }
  function el(id) { return document.getElementById(id); }

  var alphaSorted = cmpState.devices.slice().sort(function(a, b) { return natCmp(a.name, b.name); });
  alphaSorted.forEach(function(d, idx) {
    cmpState.colorById[String(d.id)] = CHART_PALETTE[idx % CHART_PALETTE.length];
  });

  function isHubSessionRespValid(r, requireJson) {
    if (!r || !r.ok) return false;
    if (r.redirected && r.url && r.url.indexOf("/login") !== -1) return false;
    if (requireJson) {
      var ct = (r.headers && r.headers.get) ? String(r.headers.get("content-type") || "").toLowerCase() : "";
      if (ct.indexOf("text/html") !== -1 || (ct && ct.indexOf("json") === -1)) return false;
    }
    return true;
  }

  function apiUrl(path) {
    var base = String(BOOT.apiBase || ("/apps/api/" + BOOT.appId));
    var sep = path.indexOf("?") >= 0 ? "&" : "?";
    return base + path + sep + "access_token=" + encodeURIComponent(String(BOOT.accessToken || ""));
  }

  function showCmpStatus(msg, isError) {
    var box = el("cmpInlineSaveStatusTxt");
    if (!box) return;
    if (box._cmpTimer) clearTimeout(box._cmpTimer);
    box.textContent = String(msg || "");
    box.style.color = isError ? "var(--red-600, #dc2626)" : "var(--green-600, #16a34a)";
    if (msg) {
      box._cmpTimer = setTimeout(function() { box.textContent = ""; }, 3400);
    }
  }

  function lookupDevTypeIcon(lbl) {
    var needle = String(lbl || "").trim().toLowerCase();
    for (var i = 0; i < cmpState.deviceTypeCatalog.length; i++) {
      var m = cmpState.deviceTypeCatalog[i];
      if (m && String(m.label || "").toLowerCase() === needle) return m.icon || "fa-microchip";
    }
    return "fa-microchip";
  }

  function loadInitialSelectionState() {
    var validMap = {};
    cmpState.devices.forEach(function(d) { validMap[String(d.id)] = true; });
    var chosenIds = null;
    try {
      var sp = new URLSearchParams(window.location.search || "");
      if (sp.has("ids")) {
        var raw = String(sp.get("ids") || "").trim();
        chosenIds = raw ? raw.split(",").map(function(x) { return x.trim(); }).filter(function(x) { return validMap[x]; }) : [];
      }
      if (sp.get("range")) cmpState.rangeKey = String(sp.get("range"));
    } catch (eUrl) {}

    if (chosenIds === null) {
      try {
        if (window.sessionStorage) {
          var rawSt = window.sessionStorage.getItem("hbm_compare_state_" + String(BOOT.appId));
          if (rawSt) {
            var parsed = JSON.parse(rawSt);
            if (parsed && Array.isArray(parsed.ids)) {
              chosenIds = parsed.ids.map(String).filter(function(x) { return validMap[x]; });
            }
            if (parsed && parsed.rangeKey) cmpState.rangeKey = String(parsed.rangeKey);
          }
        }
      } catch (eSs) {}
    }

    if (chosenIds === null) {
      chosenIds = cmpState.devices.map(function(d) { return String(d.id); });
    }
    cmpState.selectedMap = {};
    chosenIds.forEach(function(id) { cmpState.selectedMap[String(id)] = true; });
  }

  function persistCompareSelectionState() {
    var ids = Object.keys(cmpState.selectedMap).filter(function(k) { return cmpState.selectedMap[k]; });
    try {
      if (window.sessionStorage) {
        window.sessionStorage.setItem("hbm_compare_state_" + String(BOOT.appId), JSON.stringify({
          ids: ids,
          rangeKey: cmpState.rangeKey,
          ts: Date.now()
        }));
      }
    } catch (eS) {}
  }
''' + "\n" + '''
  function hasAnyCmpFilter() {
    var f = cmpState.filters;
    return Boolean(
      (f.status && f.status !== "all") ||
      f.trend !== "" ||
      String(f.batteryExpr || "").trim() !== "" ||
      String(f.search || "").trim() !== "" ||
      f.driver !== "" ||
      f.deviceType !== "" ||
      f.room !== "" ||
      f.activity !== ""
    );
  }

  function matchesBatteryExpr(pctVal, rawExpr) {
    var expr = String(rawExpr || "").trim().replace(/%/g, "").trim();
    if (!expr) return true;
    var low = expr.toLowerCase();
    if (low === "n/a" || low === "none" || low === "null") return (pctVal === null || pctVal === undefined);
    if (pctVal === null || pctVal === undefined) return false;
    var num = Number(pctVal);
    var rng = expr.match(/^(-?\\d+(?:\\.\\d+)?)\\s*-\\s*(-?\\d+(?:\\.\\d+)?)$/);
    if (rng) {
      var rMin = Number(rng[1]), rMax = Number(rng[2]);
      return num >= Math.min(rMin, rMax) && num <= Math.max(rMin, rMax);
    }
    var cmpM = expr.match(/^(<=|>=|!=|==|=|<|>)\\s*(-?\\d+(?:\\.\\d+)?)$/);
    if (cmpM) {
      var op = cmpM[1], target = Number(cmpM[2]);
      if (op === "<=") return num <= target;
      if (op === "<") return num < target;
      if (op === ">=") return num >= target;
      if (op === ">") return num > target;
      if (op === "!=") return num !== target;
      return num === target;
    }
    var exact = Number(expr);
    if (!isNaN(exact)) return num === exact;
    return String(pctVal).indexOf(expr) !== -1;
  }

  function matchesActivityFilter(row, actKey) {
    if (!actKey) return true;
    if (actKey === "offline") return Boolean(row.isOffline);
    var nowMs = Number((cmpState.data && cmpState.data.generatedAt) || Date.now());
    var laMs = (row.lastActivityMs === null || row.lastActivityMs === undefined) ? null : Number(row.lastActivityMs);
    var ageHrs = (laMs !== null) ? ((nowMs - laMs) / 3600000.0) : 999999;
    if (actKey === "le_1") return !row.isOffline && ageHrs <= 1;
    if (actKey === "le_6") return !row.isOffline && ageHrs <= 6;
    if (actKey === "le_24") return !row.isOffline && ageHrs <= 24;
    if (actKey === "gt_12") return Boolean(row.isOffline) || ageHrs > 12;
    if (actKey === "gt_24") return Boolean(row.isOffline) || ageHrs > 24;
    return true;
  }

  function matchesCmpFilters(row) {
    var f = cmpState.filters;
    var st = f.status;
    if (st === "attention" && !row.needsAttention) return false;
    if (st === "needs_battery" && !row.needsBattery) return false;
    if (st === "critical" && !row.isCritical) return false;
    if (st === "low" && !row.isLow) return false;
    if (st === "stale" && !row.isStale) return false;
    if (st === "ok" && (row.needsAttention || row.isUnknown)) return false;

    var tf = f.trend;
    if (tf === "fast" && row.trendState !== "fast") return false;
    if (tf === "draining" && !(Number(row.drainPerDay || 0) > 0)) return false;
    if (tf === "stable" && row.trendState !== "stable") return false;
    if (tf === "collecting" && row.trendState !== "collecting") return false;

    if (!matchesBatteryExpr(row.batteryPct, f.batteryExpr)) return false;
    if (f.driver && String(row.driver || "") !== f.driver) return false;
    if (f.deviceType && String(row.deviceType || "Other") !== f.deviceType) return false;

    if (f.room === "__unassigned__") {
      if (row.room) return false;
    } else if (f.room && row.room !== f.room) {
      return false;
    }

    if (!matchesActivityFilter(row, f.activity)) return false;

    var q = String(f.search || "").trim().toLowerCase();
    if (q) {
      var hay = (String(row.name || "") + " " + String(row.room || "") + " " + String(row.deviceType || "") + " " + String(row.statusLabel || "") + " " + String(row.driver || "")).toLowerCase();
      if (hay.indexOf(q) === -1) return false;
    }
    return true;
  }

  function compareCmpRows(a, b) {
    var col = cmpState.sortCol;
    var dir = cmpState.sortDir;
    var cmp = 0;
    if (col === "selected") {
      var sa = cmpState.selectedMap[String(a.id)] ? 1 : 0;
      var sb = cmpState.selectedMap[String(b.id)] ? 1 : 0;
      cmp = sb - sa;
    } else if (col === "battery") {
      cmp = Number(b.statusSeverity || 0) - Number(a.statusSeverity || 0);
      if (cmp === 0) {
        var pa = (a.batteryPct === null || a.batteryPct === undefined) ? -1 : Number(a.batteryPct);
        var pb = (b.batteryPct === null || b.batteryPct === undefined) ? -1 : Number(b.batteryPct);
        cmp = pa - pb;
      }
    } else if (col === "trend") {
      cmp = Number(b.drainPerDay || 0) - Number(a.drainPerDay || 0);
      if (cmp === 0) {
        cmp = Number(b.trendSeverity || 0) - Number(a.trendSeverity || 0);
      }
    } else if (col === "deviceType") {
      cmp = natCmp(a.deviceType || "Other", b.deviceType || "Other");
    } else if (col === "room") {
      if (!a.room && b.room) return 1;
      if (a.room && !b.room) return -1;
      cmp = natCmp(a.room, b.room);
    } else if (col === "lastActivity") {
      var la = (a.lastActivityMs === null || a.lastActivityMs === undefined) ? 0 : Number(a.lastActivityMs);
      var lb = (b.lastActivityMs === null || b.lastActivityMs === undefined) ? 0 : Number(b.lastActivityMs);
      cmp = la - lb;
    } else {
      cmp = natCmp(a.name, b.name);
    }
    if (cmp !== 0) return cmp * dir;
    return natCmp(a.name, b.name);
  }
''' + "\n" + '''
  function ensureCmpHeaderBuilt() {
    var thead = el("compareThead");
    if (!thead) return;
    if (cmpState.headerBuilt && thead.querySelector("tr.hbm-col-hdr-row")) {
      updateCmpSortHeaderUi();
      return;
    }
    cmpState.headerBuilt = true;

    var cols = [
      { key: "selected", label: "Compare", sortable: true, colCls: "hbm-col-cmp-sel" },
      { key: "battery", label: "Battery Status", sortable: true, colCls: "hbm-col-battery" },
      { key: "trend", label: "Trend", sortable: true, colCls: "hbm-col-trend" },
      { key: "name", label: "Device", hasSub: true, sortable: true },
      { key: "deviceType", label: "Type", sortable: true },
      { key: "room", label: "Room", sortable: true },
      { key: "lastActivity", label: "Last Activity", sortable: true }
    ];

    var trHdr = document.createElement("tr");
    trHdr.className = "hbm-col-hdr-row";
    cols.forEach(function(c) {
      var th = document.createElement("th");
      th.className = "rc-sortable-th p-sortable-column" + (c.colCls ? (" " + c.colCls) : "");
      th.setAttribute("data-sort-key", c.key);
      th.setAttribute("role", "columnheader");
      th.setAttribute("tabindex", "0");
      th.setAttribute("title", "Click to sort by " + c.label);
      th.innerHTML = '<div class="rc-th-inner"><span>' + esc(c.label) + '</span><i class="fa-regular fa-sort rc-sort-ico" aria-hidden="true"></i></div>' +
        (c.hasSub ? '<div id="cmpHdrDevSub" class="hbm-col-sub">&nbsp;</div>' : '');
      function toggleSort() {
        if (cmpState.sortCol === c.key) cmpState.sortDir = cmpState.sortDir * -1;
        else { cmpState.sortCol = c.key; cmpState.sortDir = 1; }
        updateCmpSortHeaderUi();
        renderCmpTable();
      }
      th.addEventListener("click", toggleSort);
      th.addEventListener("keydown", function(e) {
        if (e.key === "Enter" || e.key === " ") { e.preventDefault(); toggleSort(); }
      });
      trHdr.appendChild(th);
    });

    var trFlt = document.createElement("tr");
    trFlt.className = "hbm-col-flt-row";

    // 1. Compare master toggle switch (enables/disables all currently visible devices)
    var thSelFlt = document.createElement("th");
    thSelFlt.className = "hbm-col-cmp-sel";
    thSelFlt.innerHTML = '<div class="hbm-cmp-toggle-cell">' +
      '<div id="cmpMasterSwitchWrap" class="p-inputswitch p-component p-inputswitch-fixed-width" data-pc-name="inputswitch" data-pc-section="root" style="position:relative;" title="Toggle all visible devices on or off">' +
        '<input type="checkbox" role="switch" id="cmpMasterToggle" class="p-inputswitch-input" aria-label="Toggle all visible devices on or off">' +
        '<span class="p-inputswitch-slider" data-pc-section="slider"></span>' +
      '</div>' +
    '</div>';
    trFlt.appendChild(thSelFlt);

    // 2. Battery Status combined filter (single PrimeVue dropdown with % expression box inside panel)
    var thBatFlt = document.createElement("th");
    thBatFlt.className = "hbm-col-battery";
    thBatFlt.innerHTML = '<div class="hbm-hdr-flt-group"><div id="cmpBatComboHost" class="hbm-hdr-flt-dd is-bat-combo"></div></div>';
    trFlt.appendChild(thBatFlt);

    // 3. Trend column filter (PrimeVue dropdown; display unit is configured on configPage)
    var thTrendFlt = document.createElement("th");
    thTrendFlt.className = "hbm-col-trend";
    thTrendFlt.innerHTML = '<div class="hbm-hdr-flt-group"><div class="hbm-hdr-flt-dd">' +
      '<select id="cmpTrendFilter" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by battery drain trend">' +
        '<option value="" data-icon="fa-filter" data-icon-cls="is-muted" selected>All Trends</option>' +
        '<option value="collecting" data-icon="fa-clock" data-icon-cls="is-muted">Collecting</option>' +
        '<option value="draining" data-icon="fa-arrow-down" data-icon-cls="is-low">Draining</option>' +
        '<option value="fast" data-icon="fa-triangle-exclamation" data-icon-cls="is-crit">Fast Drain</option>' +
        '<option value="stable" data-icon="fa-arrow-right" data-icon-cls="is-ok">Stable</option>' +
      '</select>' +
    '</div></div>';
    trFlt.appendChild(thTrendFlt);

    // 4. Device search + driver filter
    var thDevFlt = document.createElement("th");
    thDevFlt.innerHTML = '<div class="hbm-hdr-flt-group">' +
      '<div class="hbm-hdr-in-wrap">' +
        '<i class="fa-regular fa-magnifying-glass hbm-hdr-in-ico" aria-hidden="true"></i>' +
        '<input type="text" id="cmpSearchInput" class="hbm-hdr-in" placeholder="Search..." value="" aria-label="Search device, room, type, driver">' +
        '<button type="button" id="cmpSearchClearBtn" class="hbm-hdr-clear-btn" title="Clear search" aria-label="Clear search"><i class="fa-regular fa-xmark"></i></button>' +
      '</div>' +
      '<div class="hbm-hdr-flt-dd">' +
        '<select id="cmpDriverFilter" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by driver">' +
          '<option value="" data-icon="fa-microchip" data-icon-cls="is-muted">All Drivers</option>' +
        '</select>' +
      '</div>' +
    '</div>';
    trFlt.appendChild(thDevFlt);

    // 4. Device Type filter
    var thDtFlt = document.createElement("th");
    thDtFlt.innerHTML = '<div class="hbm-hdr-flt-group"><div class="hbm-hdr-flt-dd">' +
      '<select id="cmpDevTypeFilter" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by device type">' +
        '<option value="" data-icon="fa-shapes" data-icon-cls="is-muted">All Types</option>' +
      '</select>' +
    '</div></div>';
    trFlt.appendChild(thDtFlt);

    // 5. Room filter
    var thRoomFlt = document.createElement("th");
    thRoomFlt.innerHTML = '<div class="hbm-hdr-flt-group"><div class="hbm-hdr-flt-dd">' +
      '<select id="cmpRoomFilter" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by room">' +
        '<option value="" data-icon="fa-bed-front" data-icon-cls="is-muted">All Rooms</option>' +
      '</select>' +
    '</div></div>';
    trFlt.appendChild(thRoomFlt);

    // 6. Last Activity filter
    var thActFlt = document.createElement("th");
    thActFlt.innerHTML = '<div class="hbm-hdr-flt-group"><div class="hbm-hdr-flt-dd">' +
      '<select id="cmpActivityFilter" class="rc-pv-select rc-pv-select-bulk" aria-label="Filter by last activity">' +
        '<option value="" data-icon="fa-clock" data-icon-cls="is-muted" selected>All Activity</option>' +
        '<option value="le_1" data-icon="fa-circle-check" data-icon-cls="is-ok">Active &lt;= 1h</option>' +
        '<option value="le_6" data-icon="fa-circle-check" data-icon-cls="is-ok">Active &lt;= 6h</option>' +
        '<option value="le_24" data-icon="fa-circle-check" data-icon-cls="is-ok">Active &lt;= 24h</option>' +
        '<option value="offline" data-icon="fa-triangle-exclamation" data-icon-cls="is-stale">Offline Only</option>' +
        '<option value="gt_12" data-icon="fa-clock" data-icon-cls="is-low">Silent &gt; 12h</option>' +
        '<option value="gt_24" data-icon="fa-clock" data-icon-cls="is-stale">Silent &gt; 24h</option>' +
      '</select>' +
    '</div></div>';
    trFlt.appendChild(thActFlt);

    thead.innerHTML = "";
    thead.appendChild(trHdr);
    thead.appendChild(trFlt);
    bindCmpHeaderEvents();
    updateCmpSortHeaderUi();

    var tbl = el("compareTable");
    if (tbl && trHdr.offsetHeight) {
      tbl.style.setProperty("--hbm-hdr-r1-h", trHdr.offsetHeight + "px");
    }
  }

  function updateCmpSortHeaderUi() {
    var thead = el("compareThead");
    if (!thead) return;
    thead.querySelectorAll("tr.hbm-col-hdr-row th[data-sort-key]").forEach(function(th) {
      var key = th.getAttribute("data-sort-key");
      var isSorted = (cmpState.sortCol === key);
      th.classList.toggle("is-sorted", isSorted);
      th.classList.toggle("p-highlight", isSorted);
      th.setAttribute("aria-sort", isSorted ? (cmpState.sortDir === 1 ? "ascending" : "descending") : "none");
      var icoEl = th.querySelector(".rc-sort-ico");
      if (icoEl) {
        icoEl.className = "fa-regular " + (isSorted ? (cmpState.sortDir === 1 ? "fa-arrow-up" : "fa-arrow-down") : "fa-sort") + " rc-sort-ico";
      }
    });
  }

  function syncCmpDropdownOptions() {
    ensureCmpHeaderBuilt();
    var drvSel = el("cmpDriverFilter");
    if (drvSel) {
      var curDrv = cmpState.filters.driver;
      var drvMap = {};
      cmpState.devices.forEach(function(d) {
        var dn = String(d.driver || "").trim();
        if (dn) drvMap[dn] = true;
      });
      var dHtml = '<option value="" data-icon="fa-microchip" data-icon-cls="is-muted">All Drivers</option>';
      Object.keys(drvMap).sort(natCmp).forEach(function(dn) {
        dHtml += '<option value="' + esc(dn) + '" data-icon="fa-microchip"' + (curDrv === dn ? " selected" : "") + '>' + esc(dn) + '</option>';
      });
      drvSel.innerHTML = dHtml;
    }

    var dtSel = el("cmpDevTypeFilter");
    if (dtSel) {
      var curDt = cmpState.filters.deviceType;
      var dtMap = {};
      cmpState.devices.forEach(function(d) {
        var dt = String(d.deviceType || "Other").trim();
        if (dt) dtMap[dt] = true;
      });
      var dtHtml = '<option value="" data-icon="fa-shapes" data-icon-cls="is-muted">All Types</option>';
      Object.keys(dtMap).sort(natCmp).forEach(function(dt) {
        dtHtml += '<option value="' + esc(dt) + '" data-icon="' + esc(lookupDevTypeIcon(dt)) + '"' + (curDt === dt ? " selected" : "") + '>' + esc(dt) + '</option>';
      });
      dtSel.innerHTML = dtHtml;
    }

    var roomSel = el("cmpRoomFilter");
    if (roomSel) {
      var curRoom = cmpState.filters.room;
      var rHtml = '<option value="" data-icon="fa-bed-front" data-icon-cls="is-muted">All Rooms</option>';
      var hasUnassigned = cmpState.devices.some(function(d) { return !d.room; });
      cmpState.rooms.forEach(function(rm) {
        rHtml += '<option value="' + esc(rm) + '" data-icon="fa-bed-front"' + (curRoom === rm ? " selected" : "") + '>' + esc(rm) + '</option>';
      });
      if (hasUnassigned) {
        rHtml += '<option value="__unassigned__" data-icon="fa-bed-front" data-icon-cls="is-muted"' + (curRoom === "__unassigned__" ? " selected" : "") + '>Unassigned</option>';
      }
      roomSel.innerHTML = rHtml;
    }

    if (window.initHubitatPrimeDropdowns && el("compareThead")) {
      window.initHubitatPrimeDropdowns(el("compareThead"));
    }
    syncCmpFilterVisuals();
  }

  function areAllCmpDevicesSelected() {
    if (!Array.isArray(cmpState.devices) || cmpState.devices.length === 0) return true;
    return cmpState.devices.every(function(d) { return Boolean(cmpState.selectedMap[String(d.id)]); });
  }

  function syncCmpResetBtnState() {
    var rst = el("cmpResetFiltersBtn");
    if (rst) {
      rst.classList.toggle("rc-filter-toggle-active", hasAnyCmpFilter() || !areAllCmpDevicesSelected());
    }
  }

  function syncCmpFilterVisuals() {
    var f = cmpState.filters;
    var sIn = el("cmpSearchInput"), sClr = el("cmpSearchClearBtn");
    if (sIn) sIn.classList.toggle("is-filled", String(f.search || "").trim() !== "");
    if (sClr) sClr.style.display = String(f.search || "").trim() !== "" ? "inline-flex" : "none";

    if (cmpState.batComboCtrl) cmpState.batComboCtrl.sync();

    [
      ["cmpTrendFilter", f.trend, ""],
      ["cmpDriverFilter", f.driver, ""],
      ["cmpDevTypeFilter", f.deviceType, ""],
      ["cmpRoomFilter", f.room, ""],
      ["cmpActivityFilter", f.activity, ""]
    ].forEach(function(spec) {
      var sel = el(spec[0]);
      if (!sel) return;
      var defVal = spec[2];
      var val = String(spec[1] || defVal);
      if (sel.value !== val) sel.value = val;
      sel.classList.toggle("is-filled", sel.value !== defVal && sel.value !== "");
      if (sel._pvSync) sel._pvSync();
    });

    syncCmpResetBtnState();
  }

  function bindCmpHeaderEvents() {
    var sIn = el("cmpSearchInput"), sClr = el("cmpSearchClearBtn");
    if (sIn) {
      sIn.addEventListener("input", function() {
        cmpState.filters.search = sIn.value || "";
        syncCmpFilterVisuals();
        renderCmpTable();
      });
      sIn.addEventListener("keydown", function(e) { if (e.key === "Enter") { e.preventDefault(); e.stopPropagation(); } });
    }
    if (sClr) {
      sClr.addEventListener("click", function(e) {
        e.preventDefault(); e.stopPropagation();
        cmpState.filters.search = "";
        if (sIn) { sIn.value = ""; sIn.focus(); }
        syncCmpFilterVisuals();
        renderCmpTable();
      });
    }

    if (window.mountHbmComboHeaderFilter) {
      cmpState.batComboCtrl = window.mountHbmComboHeaderFilter(el("cmpBatComboHost"), {
        kind: "battery",
        dropdownId: "cmpBatteryComboDd",
        ariaLabel: "Filter by battery status or percentage",
        exprInputId: "cmpBatteryFilter",
        exprClearId: "cmpBatteryClearBtn",
        defaultValue: "all",
        options: [
          { value: "all", label: "All", shortLabel: "All", icon: "fa-filter", iconCls: "is-muted" },
          { value: "attention", label: "Attention Needed", shortLabel: "Attention", icon: "fa-triangle-exclamation", iconCls: "is-stale" },
          { value: "critical", label: "Critical Only", shortLabel: "Critical", icon: "fa-battery-empty", iconCls: "is-crit" },
          { value: "ok", label: "Healthy (OK)", shortLabel: "OK", icon: "fa-circle-check", iconCls: "is-ok" },
          { value: "needs_battery", label: "Low & Critical", shortLabel: "Low & Crit", icon: "fa-battery-quarter", iconCls: "is-low" },
          { value: "low", label: "Low Only", shortLabel: "Low", icon: "fa-battery-quarter", iconCls: "is-low" },
          { value: "stale", label: "Stale / Offline Only", shortLabel: "Stale", icon: "fa-clock", iconCls: "is-stale" }
        ],
        getValue: function() { return cmpState.filters.status || "all"; },
        getExpr: function() { return cmpState.filters.batteryExpr || ""; },
        onSelect: function(val) {
          cmpState.filters.status = val || "all";
          if (cmpState.filters.status === "all") cmpState.filters.batteryExpr = "";
          syncCmpFilterVisuals();
          renderCmpTable();
        },
        onExprChange: function(exprVal) {
          cmpState.filters.batteryExpr = exprVal || "";
          syncCmpFilterVisuals();
          renderCmpTable();
        }
      });
    }

    var cmpTrdSel = el("cmpTrendFilter");
    if (cmpTrdSel) {
      cmpTrdSel.addEventListener("change", function() {
        cmpState.filters.trend = cmpTrdSel.value || "";
        syncCmpFilterVisuals();
        renderCmpTable();
      });
    }

    var masterCb = el("cmpMasterToggle");
    if (masterCb) {
      masterCb.addEventListener("change", function() {
        var visible = cmpState.devices.filter(matchesCmpFilters);
        if (visible.length === 0) return;
        var allVisOn = visible.every(function(r) { return Boolean(cmpState.selectedMap[String(r.id)]); });
        var targetOn = !allVisOn;
        visible.forEach(function(r) {
          var k = String(r.id);
          if (targetOn) cmpState.selectedMap[k] = true;
          else delete cmpState.selectedMap[k];
        });
        persistCompareSelectionState();
        renderCmpTable();
        renderCompareGraph();
      });
    }

    [
      ["cmpDriverFilter", "driver", ""],
      ["cmpDevTypeFilter", "deviceType", ""],
      ["cmpRoomFilter", "room", ""],
      ["cmpActivityFilter", "activity", ""]
    ].forEach(function(spec) {
      var sel = el(spec[0]);
      if (!sel) return;
      sel.addEventListener("change", function() {
        cmpState.filters[spec[1]] = sel.value || spec[2];
        syncCmpFilterVisuals();
        renderCmpTable();
      });
    });
  }
''' + "\n" + '''
  function batteryIconForRow(r) {
    if (r.isCritical) return { ico: "fa-battery-empty", cls: "is-crit" };
    if (r.isLow) return { ico: "fa-battery-quarter", cls: "is-low" };
    if (r.isStale) return { ico: "fa-clock", cls: "is-stale" };
    var pct = (r.batteryPct === null || r.batteryPct === undefined) ? null : Number(r.batteryPct);
    if (pct === null) return { ico: "fa-battery-slash", cls: "is-stale" };
    if (pct >= 85) return { ico: "fa-battery-full", cls: "is-ok" };
    if (pct >= 55) return { ico: "fa-battery-three-quarters", cls: "is-ok" };
    return { ico: "fa-battery-half", cls: "is-ok" };
  }

  function renderCombinedBatteryPill(r) {
    var bi = batteryIconForRow(r);
    var stCls = "st-" + String(r.status || "ok");
    var stLbl = esc(r.statusLabel || "OK");
    var pctTxt = (r.batteryPct === null || r.batteryPct === undefined)
      ? "&mdash;"
      : (Math.max(0, Math.min(100, Number(r.batteryPct))) + "%");
    return '<span class="hbm-status-pill ' + esc(stCls) + '">' +
      '<span class="hbm-pill-left"><i class="fa-regular ' + bi.ico + '" aria-hidden="true"></i><span>' + stLbl + '</span></span>' +
      '<span class="hbm-pill-pct">' + pctTxt + '</span>' +
    '</span>';
  }

  function toggleDeviceSelected(devId, nextState) {
    var k = String(devId);
    var on = (nextState !== undefined) ? Boolean(nextState) : !cmpState.selectedMap[k];
    if (on) cmpState.selectedMap[k] = true;
    else delete cmpState.selectedMap[k];
    persistCompareSelectionState();
    renderCmpTable();
    renderCompareGraph();
  }

  function syncCmpMasterToggleUi(visibleRows) {
    var wrap = el("cmpMasterSwitchWrap");
    var cb = el("cmpMasterToggle");
    if (!wrap || !cb) return;
    var vis = Array.isArray(visibleRows) ? visibleRows : cmpState.devices.filter(matchesCmpFilters);
    var totalVis = vis.length;
    var selVis = vis.filter(function(r) { return Boolean(cmpState.selectedMap[String(r.id)]); }).length;
    if (totalVis === 0) {
      cb.disabled = true;
      cb.checked = false;
      cb.indeterminate = false;
      cb.setAttribute("aria-checked", "false");
      wrap.classList.remove("p-highlight", "is-partial");
      wrap.classList.add("p-disabled");
      wrap.setAttribute("title", "No visible devices to toggle");
    } else if (selVis === totalVis) {
      cb.disabled = false;
      cb.checked = true;
      cb.indeterminate = false;
      cb.setAttribute("aria-checked", "true");
      wrap.classList.add("p-highlight");
      wrap.classList.remove("is-partial", "p-disabled");
      wrap.setAttribute("title", "Disable all " + totalVis + " visible device" + (totalVis === 1 ? "" : "s"));
    } else if (selVis > 0) {
      cb.disabled = false;
      cb.checked = false;
      cb.indeterminate = true;
      cb.setAttribute("aria-checked", "mixed");
      wrap.classList.remove("p-highlight", "p-disabled");
      wrap.classList.add("is-partial");
      wrap.setAttribute("title", "Enable all " + totalVis + " visible devices (" + selVis + " currently enabled)");
    } else {
      cb.disabled = false;
      cb.checked = false;
      cb.indeterminate = false;
      cb.setAttribute("aria-checked", "false");
      wrap.classList.remove("p-highlight", "is-partial", "p-disabled");
      wrap.setAttribute("title", "Enable all " + totalVis + " visible device" + (totalVis === 1 ? "" : "s"));
    }
  }

  function renderCmpTable() {
    ensureCmpHeaderBuilt();
    var tbody = el("compareTbody");
    var hdrSub = el("cmpHdrDevSub");
    var countTxt = el("cmpShowingCountTxt");
    if (!tbody) return;

    var filtered = cmpState.devices.filter(matchesCmpFilters).slice().sort(compareCmpRows);
    syncCmpMasterToggleUi(filtered);
    tbody.innerHTML = "";
    var hasCmpCompound = filtered.some(function(r) { return String(r.statusLabel || "").length > 10; });
    tbody.classList.toggle("is-compound-status", hasCmpCompound);
    var totalCnt = cmpState.devices.length;
    var selCnt = cmpState.devices.filter(function(d) { return Boolean(cmpState.selectedMap[String(d.id)]); }).length;
    syncCmpResetBtnState();

    if (hdrSub) {
      hdrSub.textContent = (filtered.length === totalCnt)
        ? (totalCnt + " device" + (totalCnt === 1 ? "" : "s"))
        : (filtered.length + " of " + totalCnt + " devices");
    }
    if (countTxt) {
      countTxt.textContent = "Showing " + filtered.length + " of " + totalCnt + " devices (" + selCnt + " plotted on graph)";
    }

    if (filtered.length === 0) {
      var emptyTr = document.createElement("tr");
      emptyTr.innerHTML = '<td colspan="7" class="p-4 text-center text-600 text-sm">No devices match the active table filters. Adjust any column filter above or click <strong>Reset</strong>.</td>';
      tbody.appendChild(emptyTr);
      return;
    }

    filtered.forEach(function(r) {
      var idStr = String(r.id);
      var isOn = Boolean(cmpState.selectedMap[idStr]);
      var seriesCol = cmpState.colorById[idStr] || "#007bff";
      var tr = document.createElement("tr");
      if (!isOn) tr.className = "hbm-cmp-row-off";

      // 1. Compare PrimeVue Switch + Color Dot
      var tdSel = document.createElement("td");
      tdSel.className = "hbm-col-cmp-sel";
      var swWrap = document.createElement("div");
      swWrap.className = "hbm-cmp-toggle-cell";
      var pvSw = document.createElement("div");
      pvSw.className = "p-inputswitch p-component p-inputswitch-fixed-width" + (isOn ? " p-highlight" : "");
      pvSw.setAttribute("data-pc-name", "inputswitch");
      pvSw.setAttribute("data-pc-section", "root");
      pvSw.style.position = "relative";
      pvSw.setAttribute("title", (isOn ? "Hide " : "Plot ") + r.name + " on comparison graph");
      var cb = document.createElement("input");
      cb.type = "checkbox";
      cb.className = "p-inputswitch-input";
      cb.setAttribute("role", "switch");
      cb.checked = isOn;
      cb.setAttribute("aria-checked", isOn ? "true" : "false");
      cb.setAttribute("aria-label", "Toggle " + r.name + " in comparison graph");
      var slider = document.createElement("span");
      slider.className = "p-inputswitch-slider";
      slider.setAttribute("data-pc-section", "slider");
      pvSw.appendChild(cb);
      pvSw.appendChild(slider);
      var dot = document.createElement("span");
      dot.className = "hbm-cmp-series-dot" + (isOn ? "" : " is-off");
      if (isOn) dot.style.background = seriesCol;
      swWrap.appendChild(pvSw);
      swWrap.appendChild(dot);
      tdSel.appendChild(swWrap);
      tr.appendChild(tdSel);
      cb.addEventListener("change", function() {
        toggleDeviceSelected(idStr, cb.checked);
      });

      // 2. Battery + Status combined pill (Status first, then %)
      var tdBat = document.createElement("td");
      tdBat.className = "hbm-col-battery";
      tdBat.innerHTML = '<div class="hbm-bat-cell">' + renderCombinedBatteryPill(r) + '</div>';
      tr.appendChild(tdBat);

      // 3. Trend column (drain rate in selectable %/d, %/wk, %/mo + Est. time to Critical)
      var tdTrend = document.createElement("td");
      tdTrend.className = "hbm-col-trend";
      tdTrend.innerHTML = window.renderHbmTrendCellHtml
        ? window.renderHbmTrendCellHtml(r, cmpState.trendUnit, (cmpState.data && cmpState.data.criticalThresholdPct) || 10, (cmpState.data && cmpState.data.stableMaxRatePerWeek) || 0.25)
        : "";
      tr.appendChild(tdTrend);

      // 3. Device (click toggles on graph)
      var tdDev = document.createElement("td");
      var tip = r.driver ? (' title="Click to toggle on graph · Driver: ' + esc(r.driver) + '"') : ' title="Click to toggle on graph"';
      tdDev.innerHTML = '<button type="button" class="hbm-dev-link" data-cmp-toggle-id="' + esc(idStr) + '"' + tip + '>' + esc(r.name) + '</button>';
      tr.appendChild(tdDev);

      // 4. Auto-detected read-only Type pill
      var tdDt = document.createElement("td");
      var curDevType = String(r.deviceType || "Other");
      var curDevTypeIco = String(r.deviceTypeIcon || lookupDevTypeIcon(curDevType) || "fa-microchip");
      tdDt.innerHTML = '<span class="rc-meta-pill rc-meta-type"><i class="fa-regular ' + esc(curDevTypeIco) + '" aria-hidden="true"></i>' + esc(curDevType) + '</span>';
      tr.appendChild(tdDt);

      // 5. Room
      var tdRoom = document.createElement("td");
      tdRoom.innerHTML = r.room
        ? '<span class="rc-meta-pill rc-meta-room"><i class="fa-regular fa-bed-front"></i>' + esc(r.room) + '</span>'
        : '<span class="rc-meta-pill rc-meta-room is-unassigned">Unassigned</span>';
      tr.appendChild(tdRoom);

      // 6. Last Activity
      var tdAct = document.createElement("td");
      var actCls = r.isStale ? "hbm-act-stale" : "";
      var exactTip = r.lastActivityText ? (' title="Last event/activity: ' + esc(r.lastActivityText) + '"') : "";
      tdAct.innerHTML = '<div class="flex flex-column line-height-2"' + exactTip + '>' +
        '<span class="' + actCls + '">' + esc(r.lastActivityRel || "No activity") + '</span>' +
        '<span class="text-xs text-500">' + esc(r.lastActivityText || "") + '</span>' +
      '</div>';
      tr.appendChild(tdAct);

      tbody.appendChild(tr);
    });
  }
''' + "\n" + '''
  function ensureChartJsLoaded(cb) {
    if (typeof window.Chart === "function") { cb(true); return; }
    var existing = document.querySelector('script[src="' + CHART_JS_CDN_URL + '"]');
    if (existing) {
      if (existing.getAttribute("data-loaded") === "true") { cb(typeof window.Chart === "function"); return; }
      existing.addEventListener("load", function() { cb(typeof window.Chart === "function"); }, { once: true });
      existing.addEventListener("error", function() { cb(false); }, { once: true });
      return;
    }
    var s = document.createElement("script");
    s.src = CHART_JS_CDN_URL;
    s.integrity = CHART_JS_SRI;
    s.crossOrigin = "anonymous";
    s.async = true;
    s.onload = function() { s.setAttribute("data-loaded", "true"); cb(typeof window.Chart === "function"); };
    s.onerror = function() { cb(false); };
    document.head.appendChild(s);
  }

  function fetchHistoryPayload() {
    if (cmpState.historyCache && cmpState.historyCache.ok) return Promise.resolve(cmpState.historyCache);
    if (!BOOT.accessToken) return Promise.resolve({ ok: false, error: "Enable OAuth in Apps Code to load battery history." });
    return fetch(apiUrl("/api/history"), { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return isHubSessionRespValid(r, true) ? r.json() : { ok: false, error: "Failed loading battery history." }; })
      .then(function(data) {
        if (data && data.ok) cmpState.historyCache = data;
        return data || { ok: false };
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Compare history fetch failed:", err);
        return { ok: false, error: "Network error loading battery history." };
      });
  }

  function isDarkUiTheme() {
    var htmlEl = document.documentElement, bodyEl = document.body;
    var dt = (htmlEl.getAttribute("data-theme") || htmlEl.getAttribute("data-hubitat-theme") || (bodyEl && bodyEl.getAttribute("data-theme")) || "").toLowerCase();
    if (dt === "dark") return true;
    if (dt === "light") return false;
    try {
      var bg = window.getComputedStyle(bodyEl || htmlEl).backgroundColor || "";
      var m = bg.match(/\\d+/g);
      if (m && m.length >= 3) {
        var lum = (0.299 * Number(m[0])) + (0.587 * Number(m[1])) + (0.114 * Number(m[2]));
        return lum < 110;
      }
    } catch (eT) {}
    return false;
  }

  function pad2(n) { return n < 10 ? ("0" + n) : String(n); }
  function formatFullTs(epSec) {
    var d = new Date(Number(epSec) * 1000);
    return d.getFullYear() + "-" + pad2(d.getMonth() + 1) + "-" + pad2(d.getDate()) + " " + pad2(d.getHours()) + ":" + pad2(d.getMinutes());
  }
  function formatAxisTs(epSec, spanSec) {
    var d = new Date(Number(epSec) * 1000);
    var months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
    if (spanSec <= 2 * 86400) return months[d.getMonth()] + " " + d.getDate() + " " + pad2(d.getHours()) + ":" + pad2(d.getMinutes());
    if (spanSec <= 370 * 86400) return months[d.getMonth()] + " " + d.getDate();
    return d.getFullYear() + "-" + pad2(d.getMonth() + 1) + "-" + pad2(d.getDate());
  }
  function resolveRangeWindowSeconds(rangeKey, retDays) {
    return window.resolveHbmRangeSeconds ? window.resolveHbmRangeSeconds(rangeKey, retDays) : (Math.max(1, Number(retDays || 365)) * 86400);
  }

  function sliceSeriesToWindow(rawPts, startSec, nowSec, curPct) {
    var src = Array.isArray(rawPts) ? rawPts : [];
    var out = [], carry = null;
    for (var i = 0; i < src.length; i++) {
      var ep = Number(src[i][0] || 0);
      var val = Math.max(0, Math.min(100, Number(src[i][1] || 0)));
      if (ep < startSec) carry = [ep, val];
      else if (ep <= nowSec + 60) out.push({ x: ep, y: val });
    }
    if (carry !== null && (out.length === 0 || out[0].x > startSec + 60)) {
      out.unshift({ x: Math.max(startSec, carry[0]), y: carry[1] });
    }
    if (curPct !== null && curPct !== undefined) {
      var clamped = Math.max(0, Math.min(100, Number(curPct)));
      if (out.length === 0) {
        out.push({ x: startSec, y: clamped });
        out.push({ x: nowSec, y: clamped });
      } else if (nowSec - out[out.length - 1].x > 30 || out[out.length - 1].y !== clamped) {
        out.push({ x: nowSec, y: clamped });
      }
    }
    return out;
  }

  function renderSvgFallback(boxEl, datasets, minSec, maxSec, lowThr, critThr) {
    var w = 960, h = 440, padL = 42, padR = 16, padT = 14, padB = 28;
    var plotW = w - padL - padR, plotH = h - padT - padB, spanX = Math.max(1, maxSec - minSec);
    function xOf(ep) { return padL + (((ep - minSec) / spanX) * plotW); }
    function yOf(pct) { return padT + ((1.0 - (Math.max(0, Math.min(100, pct)) / 100.0)) * plotH); }
    var svg = '<svg viewBox="0 0 ' + w + ' ' + h + '" style="width:100%;height:100%;display:block;">';
    [0, 20, 40, 60, 80, 100].forEach(function(yv) {
      var py = yOf(yv).toFixed(1);
      svg += '<line x1="' + padL + '" y1="' + py + '" x2="' + (w - padR) + '" y2="' + py + '" stroke="rgba(128,128,128,0.2)" stroke-width="1"/>';
      svg += '<text x="' + (padL - 6) + '" y="' + (Number(py) + 4) + '" text-anchor="end" font-size="11" fill="currentColor" opacity="0.7">' + yv + '%</text>';
    });
    svg += '<line x1="' + padL + '" y1="' + yOf(lowThr).toFixed(1) + '" x2="' + (w - padR) + '" y2="' + yOf(lowThr).toFixed(1) + '" stroke="#d97706" stroke-dasharray="5,4" stroke-width="1.3"/>';
    svg += '<line x1="' + padL + '" y1="' + yOf(critThr).toFixed(1) + '" x2="' + (w - padR) + '" y2="' + yOf(critThr).toFixed(1) + '" stroke="#dc2626" stroke-dasharray="5,4" stroke-width="1.3"/>';
    datasets.forEach(function(ds) {
      if (!ds.data || ds.data.length === 0) return;
      var pts = ds.data.map(function(p) { return xOf(p.x).toFixed(1) + "," + yOf(p.y).toFixed(1); }).join(" ");
      svg += '<polyline fill="none" stroke="' + ds.borderColor + '" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" points="' + pts + '"/>';
    });
    svg += '<text x="' + padL + '" y="' + (h - 6) + '" font-size="11" fill="currentColor" opacity="0.7">' + esc(formatAxisTs(minSec, spanX)) + '</text>';
    svg += '<text x="' + (w - padR) + '" y="' + (h - 6) + '" text-anchor="end" font-size="11" fill="currentColor" opacity="0.7">' + esc(formatAxisTs(maxSec, spanX)) + '</text>';
    svg += '</svg>';
    boxEl.innerHTML = svg;
  }

  function buildCmpReversedPresets(retDays) {
    return window.buildHbmRangePresets ? window.buildHbmRangePresets(retDays) : [{ key: "1y", lbl: "1y", days: 365 }, { key: "90d", lbl: "90d", days: 90 }, { key: "30d", lbl: "30d", days: 30 }, { key: "7d", lbl: "7d", days: 7 }];
  }

  function updateCmpParamUrlFields() {
    var origin = (typeof window !== "undefined" && window.location && window.location.origin) ? window.location.origin : "";
    var base = origin + String(BOOT.apiBase || ("/apps/api/" + BOOT.appId));
    var idsCsv = alphaSorted.filter(function(r) { return Boolean(cmpState.selectedMap[String(r.id)]); }).map(function(r) { return String(r.id); }).join(",");
    var curMode = String((cmpState.historyCache && cmpState.historyCache.graphSmoothing) || (cmpState.data && cmpState.data.graphSmoothing) || cmpState.curveMode || "smooth");
    var qs = "devices=" + encodeURIComponent(idsCsv) +
      "&range=" + encodeURIComponent(String(cmpState.rangeKey || "1y")) +
      "&curve=" + encodeURIComponent(curMode) +
      "&thresholds=true&title=true&theme=auto" +
      (BOOT.accessToken ? ("&access_token=" + encodeURIComponent(String(BOOT.accessToken))) : "");
    var svgIn = el("cmpSvgParamUrl");
    var fsIn = el("cmpFsParamUrl");
    if (svgIn) svgIn.value = base + "/svg?" + qs;
    if (fsIn) fsIn.value = base + "/fullscreen?" + qs;
  }

  function renderCompareGraph() {
    var payload = cmpState.historyCache;
    var pillsBox = el("hbmCompareRangePills");
    var cv = el("hbmCompareCanvas");
    var fb = el("hbmCompareFallbackBox");
    if (!cv || !fb) return;

    updateCmpParamUrlFields();

    if (!payload) {
      cv.style.display = "none";
      fb.style.display = "flex";
      fb.style.alignItems = "center";
      fb.style.justifyContent = "center";
      fb.innerHTML = '<span class="text-sm text-600"><i class="fa-regular fa-spinner fa-spin mr-2"></i>Loading battery history...</span>';
      return;
    }
    if (!payload.ok) {
      cv.style.display = "none";
      fb.style.display = "flex";
      fb.style.alignItems = "center";
      fb.style.justifyContent = "center";
      fb.innerHTML = '<span class="text-sm text-600">' + esc(payload.error || "Unable to load battery history.") + '</span>';
      return;
    }

    var retDays = Number(payload.retentionDays || (cmpState.data && cmpState.data.historyRetentionDays) || 365);
    var lowThr = Number(payload.lowThresholdPct || (cmpState.data && cmpState.data.lowThresholdPct) || 25);
    var critThr = Number(payload.criticalThresholdPct || (cmpState.data && cmpState.data.criticalThresholdPct) || 10);
    var nowSec = Number(payload.nowSec || Math.floor(Date.now() / 1000));
    var seriesMap = payload.series || {};

    var presets = buildCmpReversedPresets(retDays);
    if (!presets.some(function(p) { return p.key === cmpState.rangeKey; })) {
      cmpState.rangeKey = presets[0].key;
    }
    updateCmpParamUrlFields();
    if (pillsBox) {
      var sig = presets.map(function(p) { return p.key + ":" + p.lbl; }).join("|");
      if (pillsBox.getAttribute("data-preset-sig") !== sig) {
        pillsBox.setAttribute("data-preset-sig", sig);
        pillsBox.innerHTML = presets.map(function(p) {
          var act = (p.key === cmpState.rangeKey) ? " is-active" : "";
          return '<button type="button" class="hbm-range-pill' + act + '" data-cmp-range="' + p.key + '">' + esc(p.lbl) + '</button>';
        }).join("");
        pillsBox.querySelectorAll("[data-cmp-range]").forEach(function(btn) {
          btn.addEventListener("click", function(e) {
            e.preventDefault();
            e.stopPropagation();
            cmpState.rangeKey = btn.getAttribute("data-cmp-range");
            persistCompareSelectionState();
            renderCompareGraph();
          });
        });
      } else {
        pillsBox.querySelectorAll("[data-cmp-range]").forEach(function(btn) {
          btn.classList.toggle("is-active", btn.getAttribute("data-cmp-range") === cmpState.rangeKey);
        });
      }
    }

    var activeRows = alphaSorted.filter(function(r) { return Boolean(cmpState.selectedMap[String(r.id)]); });
    if (activeRows.length === 0) {
      if (cmpState.chartInstance) {
        try { cmpState.chartInstance.destroy(); } catch (e0) {}
        cmpState.chartInstance = null;
      }
      cv.style.display = "none";
      fb.style.display = "flex";
      fb.style.alignItems = "center";
      fb.style.justifyContent = "center";
      fb.innerHTML = '<span class="text-sm text-600"><i class="fa-regular fa-chart-line mr-2"></i>No devices selected &mdash; toggle on one or more devices in the <strong>Compare</strong> column below.</span>';
      return;
    }

    var windowSec = resolveRangeWindowSeconds(cmpState.rangeKey, retDays);
    var minDataSec = nowSec;
    activeRows.forEach(function(r) {
      var pts = seriesMap[String(r.id)] || [];
      if (pts.length > 0 && Number(pts[0][0]) < minDataSec) minDataSec = Number(pts[0][0]);
    });
    var effectiveMinSec = Math.max(nowSec - windowSec, Math.min(minDataSec, nowSec - 86400));
    var spanSec = Math.max(3600, nowSec - effectiveMinSec);

    var activeCmpCurve = String(payload.graphSmoothing || (cmpState.data && cmpState.data.graphSmoothing) || cmpState.curveMode || "smooth");
    cmpState.curveMode = activeCmpCurve;
    var datasets = activeRows.map(function(r) {
      var col = cmpState.colorById[String(r.id)] || "#007bff";
      var rawPts = sliceSeriesToWindow(seriesMap[String(r.id)], effectiveMinSec, nowSec, r.batteryPct);
      var curved = window.applyHbmCurveSmoothing ? window.applyHbmCurveSmoothing(rawPts, activeCmpCurve) : { data: rawPts, stepped: false, cubic: "monotone", tension: 0.3 };
      var pts = curved.data;
      return {
        devId: String(r.id),
        label: r.name,
        shortName: r.name,
        data: pts,
        borderColor: col,
        backgroundColor: (activeRows.length === 1) ? (col + "22") : "transparent",
        fill: (activeRows.length === 1),
        borderWidth: (activeRows.length === 1) ? 2.4 : 2.0,
        stepped: curved.stepped,
        cubicInterpolationMode: curved.cubic,
        tension: curved.tension,
        pointRadius: pts.length <= 45 ? 2.8 : 1.2,
        pointHoverRadius: 5
      };
    });

    if (typeof window.Chart !== "function") {
      cv.style.display = "none";
      fb.style.display = "block";
      renderSvgFallback(fb, datasets, effectiveMinSec, nowSec, lowThr, critThr);
      return;
    }

    fb.style.display = "none";
    cv.style.display = "block";
    if (cmpState.chartInstance) {
      try { cmpState.chartInstance.destroy(); } catch (eOld) {}
      cmpState.chartInstance = null;
    }

    var dark = isDarkUiTheme();
    var gridCol = dark ? "rgba(255,255,255,0.09)" : "rgba(0,0,0,0.08)";
    var tickCol = dark ? "#9ca3af" : "#6c757d";

    var thresholdPlugin = {
      id: "hbmCompareThresholdGuides",
      afterDraw: function(chart) {
        var yScale = chart.scales && chart.scales.y;
        var area = chart.chartArea;
        if (!yScale || !area) return;
        var ctx = chart.ctx;
        ctx.save();
        [[lowThr, "#d97706", "Low " + lowThr + "%"], [critThr, "#dc2626", "Critical " + critThr + "%"]].forEach(function(spec) {
          var py = yScale.getPixelForValue(spec[0]);
          if (py >= area.top && py <= area.bottom) {
            ctx.beginPath();
            ctx.setLineDash([5, 4]);
            ctx.strokeStyle = spec[1];
            ctx.lineWidth = 1.25;
            ctx.moveTo(area.left, py);
            ctx.lineTo(area.right, py);
            ctx.stroke();
            ctx.setLineDash([]);
            ctx.fillStyle = spec[1];
            ctx.font = "600 10.5px system-ui, -apple-system, sans-serif";
            ctx.fillText(spec[2], area.left + 6, Math.max(area.top + 11, py - 4));
          }
        });
        if (cmpState.hoverX !== null && cmpState.hoverX >= area.left && cmpState.hoverX <= area.right) {
          ctx.beginPath();
          ctx.setLineDash([3, 3]);
          ctx.strokeStyle = dark ? "rgba(255,255,255,0.28)" : "rgba(0,0,0,0.22)";
          ctx.lineWidth = 1;
          ctx.moveTo(cmpState.hoverX, area.top);
          ctx.lineTo(cmpState.hoverX, area.bottom);
          ctx.stroke();
        }
        ctx.restore();
      }
    };

    cmpState.chartInstance = new window.Chart(cv.getContext("2d"), {
      type: "line",
      data: { datasets: datasets },
      plugins: [thresholdPlugin],
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: false,
        parsing: false,
        interaction: { mode: "nearest", axis: "x", intersect: false },
        onHover: function(evt, activeEls) {
          var nextX = (activeEls && activeEls.length > 0 && activeEls[0].element) ? activeEls[0].element.x : null;
          if (cmpState.hoverX !== nextX) {
            cmpState.hoverX = nextX;
            if (cmpState.chartInstance) cmpState.chartInstance.draw();
          }
        },
        scales: {
          x: {
            type: "linear",
            min: effectiveMinSec,
            max: nowSec,
            grid: { color: gridCol },
            ticks: {
              color: tickCol,
              maxTicksLimit: 7,
              callback: function(val) { return formatAxisTs(val, spanSec); }
            }
          },
          y: {
            min: 0,
            max: 100,
            grid: { color: gridCol },
            ticks: {
              color: tickCol,
              stepSize: 20,
              callback: function(val) { return val + "%"; }
            }
          }
        },
        plugins: {
          legend: { display: false },
          tooltip: {
            callbacks: {
              title: function(items) {
                return (items && items.length > 0 && items[0].parsed) ? formatFullTs(items[0].parsed.x) : "";
              },
              label: function(context) {
                var ds = context.dataset || {};
                var yv = (context.parsed && context.parsed.y !== undefined) ? context.parsed.y : "--";
                var lbl = ds.label || "";
                return (lbl ? (lbl + ": ") : "") + yv + "%";
              }
            }
          }
        }
      }
    });
  }
''' + "\n" + '''
  function resetCmpFiltersAndSort() {
    cmpState.filters = {
      status: "all",
      trend: "",
      batteryExpr: "",
      search: "",
      driver: "",
      deviceType: "",
      room: "",
      activity: ""
    };
    cmpState.sortCol = "name";
    cmpState.sortDir = 1;
    cmpState.selectedMap = {};
    cmpState.devices.forEach(function(d) {
      cmpState.selectedMap[String(d.id)] = true;
    });
    persistCompareSelectionState();
    var sIn = el("cmpSearchInput");
    if (sIn) sIn.value = "";
    var bIn = el("cmpBatteryFilter");
    if (bIn) bIn.value = "";
    document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(dd) {
      if (dd._pvClose) dd._pvClose();
    });
    updateCmpSortHeaderUi();
    syncCmpFilterVisuals();
    renderCmpTable();
    renderCompareGraph();
  }

  function setInlineFullscreenMode(enable) {
    var root = el("hbmCompareRoot");
    if (!root) return;
    var on = Boolean(enable);
    root.classList.toggle("hbm-inline-fullscreen", on);
    if (document.body) document.body.style.overflow = on ? "hidden" : "";
    var ico = el("cmpFullscreenBtnIcon");
    var btn = el("cmpOpenFullscreenBtn");
    if (ico) ico.className = "p-button-icon fa-regular " + (on ? "fa-compress" : "fa-expand");
    if (btn) btn.setAttribute("title", on ? "Exit Fullscreen (Esc)" : "Toggle Fullscreen (Esc to exit)");
    if (cmpState.chartInstance) {
      setTimeout(function() {
        try { cmpState.chartInstance.resize(); } catch (eR) {}
      }, 25);
    }
  }

  var cmpBackTimer1 = null;
  var cmpBackTimer2 = null;

  function ensureCompareHostBackButton() {
    var root = el("hbmCompareRoot");
    if (!root || BOOT.isFullscreen) return;
    var bar = document.getElementById("divAppUISettings");
    if (!bar) {
      if (root) root.classList.add("hbm-no-host-bar");
      return;
    }
    if (root) root.classList.remove("hbm-no-host-bar");
    var existing = document.getElementById("rcBackToParentLink");
    if (existing) return;
    var pUrl = BOOT.mainPageHref || ("/installedapp/configure/" + encodeURIComponent(String(BOOT.appId)) + "/mainPage");
    var ttl = "Back to " + (BOOT.appLabel || "Hub Battery Monitor") + " (Esc)";
    var w = document.createElement("div");
    w.id = "rcBackToParentWrap";
    w.className = "p-2";
    var a = document.createElement("a");
    a.id = "rcBackToParentLink";
    a.href = pUrl;
    a.title = ttl;
    a.setAttribute("aria-label", ttl);
    a.className = "no-underline";
    var goBack = function(ev) {
      if (ev && (ev.ctrlKey || ev.metaKey || ev.shiftKey || ev.altKey || (ev.button != null && ev.button !== 0))) return;
      if (ev) { ev.preventDefault(); ev.stopPropagation(); }
      navigateBackToMainPage();
    };
    a.addEventListener("click", goBack);
    a.addEventListener("keydown", function(ev) {
      if (ev && (ev.key === "Enter" || ev.key === " ")) goBack(ev);
    });
    var ic = document.createElement("i");
    ic.className = "fa-regular fa-arrow-left text-2xl";
    a.appendChild(ic);
    w.appendChild(a);
    var tEl = document.getElementById("divAppUIAppTitle");
    if (tEl && tEl.parentElement === bar) {
      bar.insertBefore(w, tEl.nextSibling);
    } else {
      var firstIcon = bar.querySelector('a[href*="/installedapp/status/"], #divExpandAppUI, a[href*="/logs"]');
      var refWrap = firstIcon ? (firstIcon.parentElement === bar ? firstIcon : firstIcon.parentElement) : bar.firstChild;
      bar.insertBefore(w, refWrap);
    }
  }

  function navigateBackToMainPage() {
    if (cmpBackTimer1) { clearTimeout(cmpBackTimer1); cmpBackTimer1 = null; }
    if (cmpBackTimer2) { clearTimeout(cmpBackTimer2); cmpBackTimer2 = null; }
    setInlineFullscreenMode(false);
    persistCompareSelectionState();
    var hostBack = document.getElementById("rcBackToParentWrap");
    if (hostBack && hostBack.parentNode) hostBack.parentNode.removeChild(hostBack);
    if (!BOOT.isFullscreen) {
      var spaBack = document.querySelector('a[href$="/mainPage"]:not(#compareBackBtn):not(#rcBackToParentLink), button[name*="backToMainFromCompare"], input[name*="backToMainFromCompare"]');
      if (spaBack) {
        spaBack.click();
        return;
      }
      if (window.location.pathname && window.location.pathname.indexOf("/mainPage/comparePage") !== -1 && window.history && window.history.length > 1) {
        window.history.back();
        return;
      }
    }
    window.location.assign(BOOT.mainPageHref || ("/installedapp/configure/" + encodeURIComponent(String(BOOT.appId)) + "/mainPage"));
  }
  window._hbmCompareNavigateBack = navigateBackToMainPage;

  function bindComparePageEvents() {
    ensureCompareHostBackButton();
    cmpBackTimer1 = setTimeout(ensureCompareHostBackButton, 50);
    cmpBackTimer2 = setTimeout(ensureCompareHostBackButton, 200);
    var backBtn = el("compareBackBtn");
    if (backBtn) {
      backBtn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        navigateBackToMainPage();
      });
    }

    var openFsBtn = el("cmpOpenFullscreenBtn");
    if (openFsBtn) {
      openFsBtn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        var root = el("hbmCompareRoot");
        var isNowFs = Boolean(root && root.classList.contains("hbm-inline-fullscreen"));
        setInlineFullscreenMode(!isNowFs);
      });
    }

    if (window._hbmCmpEscHandler) {
      window.removeEventListener("keydown", window._hbmCmpEscHandler, true);
      window._hbmCmpEscHandler = null;
    }
    window._hbmCmpEscHandler = function(e) {
      var k = e && (e.key || e.code || "");
      if (k !== "Escape" && k !== "Esc" && !(e && e.keyCode === 27)) return;
      var root = document.getElementById("hbmCompareRoot");
      if (!root) return;
      if (document.querySelector(".p-dropdown.p-overlay-open") || document.querySelector(".rc-help-open")) return;
      var ae = document.activeElement;
      if (ae && (ae.tagName === "INPUT" || ae.tagName === "TEXTAREA") && ae.type !== "checkbox") {
        ae.blur();
        e.preventDefault();
        e.stopPropagation();
        return;
      }
      e.preventDefault();
      e.stopPropagation();
      if (root.classList.contains("hbm-inline-fullscreen")) {
        setInlineFullscreenMode(false);
      } else if (!BOOT.isFullscreen) {
        navigateBackToMainPage();
      }
    };
    window.addEventListener("keydown", window._hbmCmpEscHandler, true);

    document.querySelectorAll("#hbmCompareRoot .hbm-copy-url-btn").forEach(function(btn) {
      btn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        var tid = btn.getAttribute("data-copy-target");
        var inp = tid ? el(tid) : null;
        if (!inp) return;
        inp.select();
        if (navigator.clipboard && window.isSecureContext) navigator.clipboard.writeText(inp.value);
        else { try { document.execCommand("copy"); } catch (eC) {} }
        var orig = btn.getAttribute("data-orig-html") || btn.innerHTML;
        btn.setAttribute("data-orig-html", orig);
        btn.innerHTML = '<span class="p-button-icon p-button-icon-left fa-regular fa-check"></span><span class="p-button-label">Copied!</span>';
        setTimeout(function() { btn.innerHTML = orig; }, 1500);
      });
    });

    var selLcBtn = el("cmpSelectLowCritBtn");
    if (selLcBtn) {
      selLcBtn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        cmpState.selectedMap = {};
        cmpState.devices.forEach(function(d) {
          if (d.isCritical || d.isLow) cmpState.selectedMap[String(d.id)] = true;
        });
        persistCompareSelectionState();
        renderCmpTable();
        renderCompareGraph();
      });
    }

    var rstBtn = el("cmpResetFiltersBtn");
    if (rstBtn) {
      rstBtn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        resetCmpFiltersAndSort();
      });
    }

    var tbodyEl = el("compareTbody");
    if (tbodyEl) {
      tbodyEl.addEventListener("click", function(e) {
        var trig = e.target && e.target.closest ? e.target.closest("[data-cmp-toggle-id]") : null;
        if (trig) {
          e.preventDefault();
          e.stopPropagation();
          toggleDeviceSelected(trig.getAttribute("data-cmp-toggle-id"));
        }
      });
    }
  }

  var cmpSpaObs = new MutationObserver(function() {
    if (!document.getElementById("hbmCompareRoot")) {
      if (typeof window._rcBatteryCompareSpaCleanup === "function") {
        window._rcBatteryCompareSpaCleanup();
      }
    }
  });
  if (document.body) cmpSpaObs.observe(document.body, { childList: true, subtree: true });

  window._rcBatteryCompareSpaCleanup = function() {
    try { cmpSpaObs.disconnect(); } catch (e0) {}
    if (cmpBackTimer1) { clearTimeout(cmpBackTimer1); cmpBackTimer1 = null; }
    if (cmpBackTimer2) { clearTimeout(cmpBackTimer2); cmpBackTimer2 = null; }
    window._hbmCompareNavigateBack = null;
    var hostBackEl = document.getElementById("rcBackToParentWrap");
    if (hostBackEl && hostBackEl.parentNode) hostBackEl.parentNode.removeChild(hostBackEl);
    if (window._hbmCmpEscHandler) {
      window.removeEventListener("keydown", window._hbmCmpEscHandler, true);
      window._hbmCmpEscHandler = null;
    }
    if (document.body) document.body.style.overflow = "";
    if (cmpState.chartInstance) {
      try { cmpState.chartInstance.destroy(); } catch (e1) {}
      cmpState.chartInstance = null;
    }
    if (typeof window.hideRcHelpPortal === "function") window.hideRcHelpPortal();
    document.querySelectorAll(".p-dropdown-panel").forEach(function(p) {
      if (p._pvOwnerSelect && !document.body.contains(p._pvOwnerSelect) && p.parentNode) {
        p.parentNode.removeChild(p);
      }
    });
  };

  loadInitialSelectionState();
  persistCompareSelectionState();
  syncCmpDropdownOptions();
  renderCmpTable();
  bindComparePageEvents();
  renderCompareGraph();

  Promise.all([
    fetchHistoryPayload(),
    new Promise(function(resolve) { ensureChartJsLoaded(resolve); })
  ]).then(function() {
    if (!document.getElementById("hbmCompareRoot")) return;
    renderCompareGraph();
  });
'''
}

// ============================================================================
// PARAMETERIZED FULLSCREEN EMBED JS BUNDLE (/fullscreen)
// ============================================================================

String getFullscreenEmbedBundleJs() {
    return getCachedStaticString("fullscreenEmbedBundleJs") {
        StringBuilder b = new StringBuilder(32768)
        b.append("(function(){\n")
        b.append(getSharedJsPrelude())
        b.append("\nwindow._rcMountBatteryEmbed_${STATIC_BUNDLE_VERSION}=function(BOOT){\n")
        b.append(getFullscreenEmbedControllerJs())
        b.append("\n};\n})();")
        return b.toString()
    }
}

String getFullscreenEmbedControllerJs() {
    return '''
  if (typeof window._rcBatteryEmbedSpaCleanup === "function") {
    try { window._rcBatteryEmbedSpaCleanup(); } catch (eEmbClean) {}
  }

  BOOT = BOOT || {};
  var snap = BOOT.initialData || {};
  var spec = BOOT.spec || {};
  var CHART_JS_CDN_URL = "https://cdn.jsdelivr.net/npm/chart.js@4.4.3/dist/chart.umd.min.js";
  var CHART_JS_SRI = "sha384-JUh163oCRItcbPme8pYnROHQMC6fNKTBWtRG3I3I0erJkzNgL7uxKlNwcrcFKeqF";
  var CHART_PALETTE = ["#007bff", "#e83e8c", "#20c997", "#fd7e14", "#6f42c1", "#17a2b8", "#28a745", "#dc3545", "#6610f2", "#0dcaf0", "#d97706", "#198754"];

  var embState = {
    devices: Array.isArray(snap.devices) ? snap.devices : [],
    deviceIds: Array.isArray(spec.deviceIds) ? spec.deviceIds.map(String) : [],
    rangeKey: String(spec.rangeKey || "1y"),
    curveMode: String(spec.curve || snap.graphSmoothing || "smooth"),
    showThresholds: (spec.showThresholds !== false),
    showTitle: (spec.showTitle !== false),
    hiddenIds: {},
    historyCache: null,
    chartInstance: null,
    hoverX: null,
    pollTimer: null
  };

  function esc(s) { return escapeHtml(s); }
  function el(id) { return document.getElementById(id); }

  function apiUrl(path) {
    var base = String(BOOT.apiBase || ("/apps/api/" + BOOT.appId));
    var sep = path.indexOf("?") >= 0 ? "&" : "?";
    return base + path + sep + "access_token=" + encodeURIComponent(String(BOOT.accessToken || ""));
  }

  function ensureChartJsLoaded(cb) {
    if (typeof window.Chart === "function") { cb(true); return; }
    var existing = document.querySelector('script[data-hbm-chartjs="1"]');
    if (existing) {
      existing.addEventListener("load", function() { cb(typeof window.Chart === "function"); });
      existing.addEventListener("error", function() { cb(false); });
      return;
    }
    var s = document.createElement("script");
    s.src = CHART_JS_CDN_URL;
    s.integrity = CHART_JS_SRI;
    s.crossOrigin = "anonymous";
    s.async = true;
    s.setAttribute("data-hbm-chartjs", "1");
    s.onload = function() { cb(typeof window.Chart === "function"); };
    s.onerror = function() { cb(false); };
    document.head.appendChild(s);
  }

  function resolveQueryDaysForEmbedRange(rk) {
    var ret = Math.max(1, Number(snap.historyRetentionDays || 365));
    if (rk === "7d") return Math.min(ret, 8);
    if (rk === "30d") return Math.min(ret, 32);
    if (rk === "90d") return Math.min(ret, 93);
    if (rk === "1y") return Math.min(ret, 367);
    return ret;
  }

  function fetchHistory(force) {
    var needDays = resolveQueryDaysForEmbedRange(embState.rangeKey);
    if (!force && embState.historyCache && embState.historyCache.ok && Number(embState.historyLoadedDays || 0) >= needDays) {
      return Promise.resolve(embState.historyCache);
    }
    var qs = ["days=" + encodeURIComponent(String(needDays))];
    if (embState.deviceIds.length > 0) {
      qs.push("devices=" + encodeURIComponent(embState.deviceIds.join(",")));
    }
    return fetch(apiUrl("/api/history?" + qs.join("&")), { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return (r && r.ok && (!r.redirected || !r.url || r.url.indexOf("/login") === -1)) ? r.json() : { ok: false }; })
      .then(function(d) {
        if (d && d.ok) {
          embState.historyCache = d;
          embState.historyLoadedDays = needDays;
        }
        return d || { ok: false };
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Embed history fetch failed:", err);
        return { ok: false };
      });
  }

  function pad2(n) { return n < 10 ? ("0" + n) : String(n); }
  function formatFullTs(epSec) {
    var d = new Date(Number(epSec) * 1000);
    return d.getFullYear() + "-" + pad2(d.getMonth() + 1) + "-" + pad2(d.getDate()) + " " + pad2(d.getHours()) + ":" + pad2(d.getMinutes());
  }
  function formatAxisTs(epSec, spanSec) {
    var d = new Date(Number(epSec) * 1000);
    var months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
    if (spanSec <= 2 * 86400) return months[d.getMonth()] + " " + d.getDate() + " " + pad2(d.getHours()) + ":" + pad2(d.getMinutes());
    if (spanSec <= 370 * 86400) return months[d.getMonth()] + " " + d.getDate();
    return d.getFullYear() + "-" + pad2(d.getMonth() + 1) + "-" + pad2(d.getDate());
  }
  function buildReversedPresets(retDays) {
    return window.buildHbmRangePresets ? window.buildHbmRangePresets(retDays) : [{ key: "1y", lbl: "1y", days: 365 }, { key: "90d", lbl: "90d", days: 90 }, { key: "30d", lbl: "30d", days: 30 }, { key: "7d", lbl: "7d", days: 7 }];
  }
  function resolveWindowSec(rangeKey, retDays) {
    return window.resolveHbmRangeSeconds ? window.resolveHbmRangeSeconds(rangeKey, retDays) : (Math.max(1, Number(retDays || 365)) * 86400);
  }
  function slicePts(rawPts, startSec, nowSec, curPct) {
    var src = Array.isArray(rawPts) ? rawPts : [], out = [], carry = null;
    for (var i = 0; i < src.length; i++) {
      var ep = Number(src[i][0] || 0), val = Math.max(0, Math.min(100, Number(src[i][1] || 0)));
      if (ep < startSec) carry = [ep, val];
      else if (ep <= nowSec + 60) out.push({ x: ep, y: val });
    }
    if (carry !== null && (out.length === 0 || out[0].x > startSec + 60)) out.unshift({ x: Math.max(startSec, carry[0]), y: carry[1] });
    if (curPct !== null && curPct !== undefined) {
      var c = Math.max(0, Math.min(100, Number(curPct)));
      if (out.length === 0) { out.push({ x: startSec, y: c }); out.push({ x: nowSec, y: c }); }
      else if (nowSec - out[out.length - 1].x > 30 || out[out.length - 1].y !== c) out.push({ x: nowSec, y: c });
    }
    return out;
  }

  function renderEmbed() {
    var payload = embState.historyCache;
    var hdr = el("hbmEmbedHeader"), titleBox = el("hbmEmbedTitle"), pillsBox = el("hbmEmbedRangePills"), legBox = el("hbmEmbedLegend");
    var cv = el("hbmEmbedCanvas"), fb = el("hbmEmbedFallback");
    if (!cv || !fb) return;

    if (hdr) hdr.style.display = embState.showTitle ? "flex" : "none";

    if (!payload || !payload.ok) {
      cv.style.display = "none";
      fb.style.display = "flex";
      fb.style.alignItems = "center";
      fb.style.justifyContent = "center";
      fb.innerHTML = '<span class="text-sm text-600"><i class="fa-regular fa-spinner fa-spin mr-2"></i>Loading battery history...</span>';
      return;
    }

    var retDays = Number(payload.retentionDays || snap.historyRetentionDays || 365);
    var lowThr = Number(payload.lowThresholdPct || snap.lowThresholdPct || 25);
    var critThr = Number(payload.criticalThresholdPct || snap.criticalThresholdPct || 10);
    var nowSec = Number(payload.nowSec || Math.floor(Date.now() / 1000));
    var seriesMap = payload.series || {};

    var presets = buildReversedPresets(retDays);
    if (!presets.some(function(p) { return p.key === embState.rangeKey; })) embState.rangeKey = presets[0].key;
    if (pillsBox) {
      var sig = presets.map(function(p) { return p.key + ":" + p.lbl; }).join("|");
      if (pillsBox.getAttribute("data-sig") !== sig) {
        pillsBox.setAttribute("data-sig", sig);
        pillsBox.innerHTML = presets.map(function(p) {
          return '<button type="button" class="hbm-range-pill' + (p.key === embState.rangeKey ? " is-active" : "") + '" data-emb-range="' + p.key + '">' + esc(p.lbl) + '</button>';
        }).join("");
        pillsBox.querySelectorAll("[data-emb-range]").forEach(function(btn) {
          btn.addEventListener("click", function(e) {
            e.preventDefault(); e.stopPropagation();
            embState.rangeKey = btn.getAttribute("data-emb-range");
            var reqD = resolveQueryDaysForEmbedRange(embState.rangeKey);
            if (Number(embState.historyLoadedDays || 0) < reqD) {
              fetchHistory(true).then(function() { renderEmbed(); });
            } else {
              renderEmbed();
            }
          });
        });
      } else {
        pillsBox.querySelectorAll("[data-emb-range]").forEach(function(btn) {
          btn.classList.toggle("is-active", btn.getAttribute("data-emb-range") === embState.rangeKey);
        });
      }
    }

    var targetRows = embState.deviceIds.length > 0
      ? embState.devices.filter(function(d) { return embState.deviceIds.indexOf(String(d.id)) !== -1; })
      : embState.devices.slice();
    if (targetRows.length === 0) targetRows = embState.devices.slice();

    if (titleBox) {
      if (targetRows.length === 1) {
        var r0 = targetRows[0];
        titleBox.innerHTML = '<i class="fa-regular fa-chart-line text-primary"></i><span class="font-bold text-base">' + esc(r0.name) + '</span>';
      } else {
        titleBox.innerHTML = '<i class="fa-regular fa-chart-line text-primary"></i><span class="font-bold text-base">Battery History Comparison</span>';
      }
    }

    var winSec = resolveWindowSec(embState.rangeKey, retDays);
    var minDataSec = nowSec;
    targetRows.forEach(function(r) {
      var pts = seriesMap[String(r.id)] || [];
      if (pts.length > 0 && Number(pts[0][0]) < minDataSec) minDataSec = Number(pts[0][0]);
    });
    var effMinSec = Math.max(nowSec - winSec, Math.min(minDataSec, nowSec - 86400));
    var spanSec = Math.max(3600, nowSec - effMinSec);

    var datasets = targetRows.map(function(r, idx) {
      var col = (targetRows.length === 1) ? (r.isCritical ? "#dc2626" : (r.isLow ? "#d97706" : "#007bff")) : CHART_PALETTE[idx % CHART_PALETTE.length];
      var rawPts = slicePts(seriesMap[String(r.id)], effMinSec, nowSec, r.batteryPct);
      var curved = window.applyHbmCurveSmoothing ? window.applyHbmCurveSmoothing(rawPts, embState.curveMode) : { data: rawPts, stepped: false, cubic: "monotone", tension: 0.3 };
      var pts = curved.data;
      return {
        devId: String(r.id),
        label: r.name,
        shortName: r.name,
        data: pts,
        hidden: Boolean(embState.hiddenIds[String(r.id)]),
        borderColor: col,
        backgroundColor: (targetRows.length === 1) ? (col + "22") : "transparent",
        fill: (targetRows.length === 1),
        borderWidth: (targetRows.length === 1) ? 2.4 : 2.0,
        stepped: curved.stepped,
        cubicInterpolationMode: curved.cubic,
        tension: curved.tension,
        pointRadius: pts.length <= 45 ? 2.6 : 1.1,
        pointHoverRadius: 5
      };
    });

    if (legBox) {
      if (targetRows.length > 1) {
        legBox.style.display = "flex";
        legBox.innerHTML = datasets.map(function(ds) {
          return '<button type="button" class="hbm-legend-chip' + (ds.hidden ? " is-hidden-series" : "") + '" data-emb-dev="' + esc(ds.devId) + '"><span class="hbm-legend-dot" style="background:' + ds.borderColor + ';"></span><span>' + esc(ds.shortName) + '</span></button>';
        }).join("");
        legBox.querySelectorAll("[data-emb-dev]").forEach(function(chip) {
          chip.addEventListener("click", function() {
            var id = chip.getAttribute("data-emb-dev");
            embState.hiddenIds[id] = !embState.hiddenIds[id];
            renderEmbed();
          });
        });
      } else {
        legBox.style.display = "none";
      }
    }

    if (typeof window.Chart !== "function") return;
    fb.style.display = "none";
    cv.style.display = "block";
    if (embState.chartInstance) {
      try { embState.chartInstance.destroy(); } catch (e0) {}
      embState.chartInstance = null;
    }

    var dark = (document.documentElement.getAttribute("data-theme") === "dark") || (document.documentElement.getAttribute("data-hubitat-theme") === "dark");
    var gridCol = dark ? "rgba(255,255,255,0.09)" : "rgba(0,0,0,0.08)";
    var tickCol = dark ? "#9ca3af" : "#6c757d";

    var embDsById = {};
    datasets.forEach(function(ds) { embDsById[String(ds.devId)] = ds; });
    var embFc = (targetRows.length === 1 && window.buildHbmForecastDatasets)
      ? window.buildHbmForecastDatasets(targetRows, embDsById, effMinSec, nowSec, critThr, dark)
      : { maxXSec: nowSec, forecasts: [] };
    var maxEmbXSec = embFc.maxXSec || nowSec;
    spanSec = Math.max(3600, maxEmbXSec - effMinSec);
    var allEmbDatasets = datasets.concat(embFc.forecasts || []);

    var thrPlugin = {
      id: "hbmEmbThr",
      afterDraw: function(chart) {
        var yScale = chart.scales && chart.scales.y, xScale = chart.scales && chart.scales.x, area = chart.chartArea;
        if (!yScale || !area) return;
        var ctx = chart.ctx;
        ctx.save();
        if (maxEmbXSec > nowSec && xScale) {
          var nowPx = xScale.getPixelForValue(nowSec);
          if (nowPx > area.left + 12 && nowPx < area.right - 8) {
            ctx.beginPath(); ctx.setLineDash([3, 3]); ctx.strokeStyle = dark ? "rgba(255,255,255,0.28)" : "rgba(0,0,0,0.22)";
            ctx.moveTo(nowPx, area.top); ctx.lineTo(nowPx, area.bottom); ctx.stroke(); ctx.setLineDash([]);
            ctx.fillStyle = tickCol; ctx.font = "500 10px system-ui, -apple-system, sans-serif";
            ctx.fillText("Now", Math.max(area.left + 4, nowPx - 24), area.top + 11);
          }
        }
        if (embState.showThresholds) {
          [[lowThr, "#d97706", "Low " + lowThr + "%"], [critThr, "#dc2626", "Critical " + critThr + "%"]].forEach(function(s) {
            var py = yScale.getPixelForValue(s[0]);
            if (py >= area.top && py <= area.bottom) {
              ctx.beginPath(); ctx.setLineDash([5, 4]); ctx.strokeStyle = s[1]; ctx.lineWidth = 1.25;
              ctx.moveTo(area.left, py); ctx.lineTo(area.right, py); ctx.stroke(); ctx.setLineDash([]);
              ctx.fillStyle = s[1]; ctx.font = "600 10.5px system-ui, -apple-system, sans-serif";
              ctx.fillText(s[2], area.left + 6, Math.max(area.top + 11, py - 4));
            }
          });
        }
        if (embState.hoverX !== null && embState.hoverX >= area.left && embState.hoverX <= area.right) {
          ctx.beginPath(); ctx.setLineDash([3, 3]); ctx.strokeStyle = dark ? "rgba(255,255,255,0.28)" : "rgba(0,0,0,0.22)";
          ctx.moveTo(embState.hoverX, area.top); ctx.lineTo(embState.hoverX, area.bottom); ctx.stroke();
        }
        ctx.restore();
      }
    };

    embState.chartInstance = new window.Chart(cv.getContext("2d"), {
      type: "line",
      data: { datasets: allEmbDatasets },
      plugins: [thrPlugin],
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: false,
        parsing: false,
        interaction: { mode: "nearest", axis: "x", intersect: false },
        onHover: function(evt, activeEls) {
          var nx = (activeEls && activeEls.length > 0 && activeEls[0].element) ? activeEls[0].element.x : null;
          if (embState.hoverX !== nx) { embState.hoverX = nx; if (embState.chartInstance) embState.chartInstance.draw(); }
        },
        scales: {
          x: { type: "linear", min: effMinSec, max: maxEmbXSec, grid: { color: gridCol }, ticks: { color: tickCol, maxTicksLimit: 8, callback: function(v) { return formatAxisTs(v, spanSec); } } },
          y: { min: 0, max: 100, grid: { color: gridCol }, ticks: { color: tickCol, stepSize: 20, callback: function(v) { return v + "%"; } } }
        },
        plugins: {
          legend: { display: false },
          tooltip: {
            callbacks: {
              title: function(items) { return (items && items.length > 0 && items[0].parsed) ? formatFullTs(items[0].parsed.x) : ""; },
              label: function(c) {
                var ds = c.dataset || {}, yv = (c.parsed && c.parsed.y !== undefined) ? c.parsed.y : "--";
                if (ds.isForecast) {
                  var embDays = Number(ds.etaDays || 1);
                  return (ds.shortName ? (ds.shortName + " Forecast: ") : "Forecast: ") + yv + "% (Est. Critical " + ds.critThr + "% in ~" + embDays + (embDays === 1 ? " day)" : " days)");
                }
                return (ds.label ? (ds.label + ": ") : "") + yv + "%";
              }
            }
          }
        }
      }
    });
  }

  renderEmbed();
  Promise.all([fetchHistory(false), new Promise(function(res) { ensureChartJsLoaded(res); })]).then(function() {
    renderEmbed();
  });

  embState.pollTimer = setInterval(function() {
    if (!document.getElementById("chartsContainer")) {
      if (embState.pollTimer) { clearInterval(embState.pollTimer); embState.pollTimer = null; }
      return;
    }
    if (document.hidden) return;
    fetchHistory(true).then(function(d) { if (d && d.ok) renderEmbed(); });
  }, 60000);
  var cleanupFn = function() {
    window.removeEventListener("pagehide", cleanupFn);
    window.removeEventListener("beforeunload", cleanupFn);
    if (embState.pollTimer) {
      clearInterval(embState.pollTimer);
      embState.pollTimer = null;
    }
    if (embState.chartInstance) {
      try { embState.chartInstance.destroy(); } catch (eD) {}
      embState.chartInstance = null;
    }
  };
  window._rcBatteryEmbedSpaCleanup = cleanupFn;
  window.addEventListener("pagehide", cleanupFn);
  window.addEventListener("beforeunload", cleanupFn);
'''
}
