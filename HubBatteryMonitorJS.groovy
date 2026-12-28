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
  if (typeof window._rcBatteryCfgSpaCleanup === "function") {
    try { window._rcBatteryCfgSpaCleanup(); } catch (eCfgClean) {}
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
    isReloading: false,
    autoRefreshTimer: null,
    lastReloadMs: Date.now()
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
        var form = document.getElementById("formApp") || document.querySelector('form[action*="/installedapp/"]') || document.querySelector("form");
        document.querySelectorAll('input.rc-synced-cap-hidden[data-cap-input="' + cat.input + '"]').forEach(function(el0) {
          if (el0.parentNode) el0.parentNode.removeChild(el0);
        });
        var nativeHids = document.querySelectorAll('input[type="hidden"]:not(.rc-synced-cap-hidden)[name="settings[' + cat.input + ']"]');
        var sel = document.querySelector('select[name="settings[' + cat.input + ']"], select[name="' + cat.input + '"]');
        if (sel) {
          var want = {};
          var existMap = {};
          ids.forEach(function(id) { want[String(id)] = true; });
          for (var i = 0; i < sel.options.length; i++) {
            var ov = String(sel.options[i].value || "").trim();
            if (ov) existMap[ov] = true;
          }
          ids.forEach(function(id) {
            if (!existMap[String(id)]) {
              var opt = document.createElement("option");
              opt.value = String(id);
              opt.textContent = String(id);
              sel.appendChild(opt);
            }
          });
          for (var j = 0; j < sel.options.length; j++) {
            sel.options[j].selected = Boolean(want[String(sel.options[j].value || "").trim()]);
          }
        } else if (nativeHids && nativeHids.length > 0) {
          var csv = ids.map(String).join(",");
          nativeHids.forEach(function(hEl) {
            hEl.disabled = false;
            hEl.removeAttribute("disabled");
            hEl.value = csv;
            hEl.setAttribute("value", csv);
          });
        } else if (form) {
          var hid = document.createElement("input");
          hid.type = "hidden";
          hid.className = "rc-synced-cap-hidden";
          hid.setAttribute("data-cap-input", cat.input);
          hid.name = "settings[" + cat.input + "]";
          hid.value = ids.map(String).join(",");
          form.appendChild(hid);
        }
      });
    })).then(function() {
      document.querySelectorAll('input[name="settings[devicePoolConfiguredFlag]"], input[name="settings[notifyDevicesConfiguredFlag]"]').forEach(function(flagIn) {
        flagIn.value = "true";
        if (flagIn.type === "checkbox") flagIn.checked = true;
      });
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
            var clean = ids.map(function(x) { return String(x || "").trim(); }).filter(Boolean);
            var hasMultiSel = Boolean(doc.querySelector('select[multiple][name="settings[' + cat.input + ']"]'));
            if (!bodyParams.get(cat.input + ".type")) bodyParams.set(cat.input + ".type", cat.cap);
            if (!bodyParams.get(cat.input + ".multiple")) bodyParams.set(cat.input + ".multiple", "true");
            if (clean.length === 0) bodyParams.set("settings[" + cat.input + "]", "");
            else if (hasMultiSel) clean.forEach(function(id) { bodyParams.append("settings[" + cat.input + "]", id); });
            else bodyParams.set("settings[" + cat.input + "]", clean.join(","));
          });
        })).then(function() {
          bodyParams.set("settings[devicePoolConfiguredFlag]", "true");
          bodyParams.set("id", String(BOOT.appId));
          if (!bodyParams.get("formAction")) bodyParams.set("formAction", "update");
          if (!bodyParams.get("_action_update")) bodyParams.set("_action_update", "Done");
          return fetch("/installedapp/update/json", {
            method: "POST",
            credentials: "same-origin",
            headers: { "Accept": "application/json, text/javascript, */*; q=0.01", "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8", "X-Requested-With": "XMLHttpRequest" },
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
      if (liveIds.length === 0) return false;
      var liveSig = liveIds.map(String).sort().join(",");
      var poolArr = (state.data && Array.isArray(state.data.poolIds)) ? state.data.poolIds.map(String).sort() : [];
      var poolSig = poolArr.join(",");
      var expectedPoolCnt = Number((state.data && state.data.poolCount) || 0);
      if (expectedPoolCnt === 0 || liveIds.length !== expectedPoolCnt || (poolArr.length > 0 && liveSig !== poolSig)) {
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
    var critThr = Number(d.criticalThresholdPct || 10);
    var staleHrs = Number(d.staleHours || 24);
    var thrTxtEl = el("statusThresholdsTxt");
    if (thrTxtEl) {
      thrTxtEl.innerHTML = "Low &le; " + lowThr + "% &middot; Critical &le; " + critThr + "% &middot; Stale &gt; " + staleHrs + "h";
    }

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
    return window.matchesHbmBatteryExpr(pctVal, rawExpr);
  }

  function matchesActivityFilter(row, actKey) {
    return window.matchesHbmActivityFilter(row, actKey, (state.data && state.data.generatedAt) || Date.now());
  }

  function matchesFilters(row) {
    var st = state.filters.status;
    if (st === "attention" && !row.needsAttention) return false;
    if (st === "needs_battery" && !row.needsBattery) return false;
    if (st === "critical" && !row.isCritical) return false;
    if (st === "low" && !row.isLow) return false;
    if (st === "replaced" && !row.isRecentlyReplaced) return false;
    if (st === "stale" && !row.isStale) return false;
    if (st === "ok" && (row.needsAttention || row.isUnknown)) return false;

    var tf = state.filters.trend;
    if (tf === "fast" && row.trendState !== "fast") return false;
    if (tf === "draining" && row.trendState !== "draining") return false;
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
      var hay = (String(row.name || "") + " #" + String(row.id || "") + " " + String(row.room || "") + " " + String(row.deviceType || "") + typeHay + " " + String(row.statusLabel || "") + " " + String(row.driver || "")).toLowerCase();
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
      if (cmp === 0) {
        var ea = (a.estLifetimeDays !== null && a.estLifetimeDays !== undefined) ? Number(a.estLifetimeDays) : 999999;
        var eb = (b.estLifetimeDays !== null && b.estLifetimeDays !== undefined) ? Number(b.estLifetimeDays) : 999999;
        cmp = ea - eb;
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
      { key: "battery", label: "Status", sortable: true, colCls: "hbm-col-battery" },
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

    // 1. Status combined filter (single PrimeVue dropdown with % expression box inside panel)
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
        '<input type="text" id="hbmSearchInput" class="p-inputtext p-component hbm-hdr-in" placeholder="Search..." value="' + esc(state.filters.search || "") + '" aria-label="Search device, room, driver">' +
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
        ariaLabel: "Filter by status or percentage",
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
          { value: "replaced", label: "Recently Replaced", shortLabel: "New", icon: "fa-arrows-rotate", iconCls: "is-ok" },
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
  function renderCombinedBatteryPill(r) {
    return window.renderHbmCombinedBatteryPill(r, (state.data && state.data.replacementBadgeDays !== undefined) ? state.data.replacementBadgeDays : 3);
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
    var hasCompound = filtered.some(function(r) { var sl = String(r.statusLabel || ""); return sl.indexOf("·") !== -1 || sl.length > 8; });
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
        ? window.renderHbmTrendCellHtml(r, state.trendUnit, (state.data && state.data.criticalThresholdPct) || 10, (state.data && state.data.drainingRatePerWeek) || 0.25, (state.data && state.data.collectingMinDays) || 3)
        : "";
      tr.appendChild(tdTrend);

      // 2. Device column
      var tdDev = document.createElement("td");
      var tipParts = ["Click to view battery history graph", "Device #" + r.id];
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
        var typeWrap = document.createElement("div");
        typeWrap.className = "hbm-type-cell-wrap";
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
        typeWrap.appendChild(typeSel);
        typeWrap.appendChild(tickSpan);
        tdType.appendChild(typeWrap);
        tr.appendChild(tdType);
        typeSel.addEventListener("change", function() {
          saveInlineDeviceMeta(r.id, typeSel.value, tickSpan);
        });
      }

      // 5. Last Activity column
      var tdAct = document.createElement("td");
      var actCls = r.isStale ? "hbm-act-stale" : "";
      var exactTip = r.lastActivityText ? (' title="Last event/activity: ' + esc(r.lastActivityText) + '"') : "";
      tdAct.innerHTML = '<span class="white-space-nowrap' + (actCls ? (" " + actCls) : "") + '"' + exactTip + '>' + esc(r.lastActivityRel || "No activity") + '</span>';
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
  function reloadBootstrapData() {
    if (state.isReloading || !BOOT.accessToken) return Promise.resolve(false);
    state.isReloading = true;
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
          state.lastReloadMs = Date.now();
          graphState.historyCache = null;
          graphState.byDeviceCache = {};
          syncFilterDropdownOptions();
          updateKpiAndRollupUi();
          renderTable();
          if (graphState.isOpen && graphState.singleDeviceId) {
            fetchBatteryHistoryPayload(graphState.singleDeviceId).then(function(hp) {
              if (graphState.isOpen && hp && hp.ok) renderActiveGraphInModal(hp);
            });
          }
          return true;
        }
        return false;
      })
      .catch(function(err) {
        state.isReloading = false;
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Reload failed:", err);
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

  function isMainAutoRefreshDeferred() {
    if (document.hidden) return true;
    if (document.querySelector(".p-dropdown.p-overlay-open")) return true;
    var ae = document.activeElement;
    if (ae && (ae.tagName === "INPUT" || ae.tagName === "SELECT" || ae.tagName === "TEXTAREA")) {
      var card = document.getElementById("batteryDevicesCard");
      if (card && card.contains(ae)) return true;
    }
    return false;
  }

  state.autoRefreshTimer = setInterval(function() {
    if (!document.getElementById("batteryDevicesCard")) {
      if (typeof window._rcBatteryMonitorSpaCleanup === "function") window._rcBatteryMonitorSpaCleanup();
      return;
    }
    if (isMainAutoRefreshDeferred()) return;
    reloadBootstrapData();
  }, 60000);

  if (window._hbmMainVisHandler) {
    document.removeEventListener("visibilitychange", window._hbmMainVisHandler);
    window._hbmMainVisHandler = null;
  }
  window._hbmMainVisHandler = function() {
    if (!document.hidden && (Date.now() - Number(state.lastReloadMs || 0)) >= 58000 && !isMainAutoRefreshDeferred()) {
      reloadBootstrapData();
    }
  };
  document.addEventListener("visibilitychange", window._hbmMainVisHandler);

  window._rcBatteryMonitorSpaCleanup = function() {
    try { spaRouteObs.disconnect(); } catch (e0) {}
    if (state.autoRefreshTimer) {
      clearInterval(state.autoRefreshTimer);
      state.autoRefreshTimer = null;
    }
    if (window._hbmMainVisHandler) {
      document.removeEventListener("visibilitychange", window._hbmMainVisHandler);
      window._hbmMainVisHandler = null;
    }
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
  var CHART_PALETTE = window.HBM_CHART_PALETTE;

  var graphState = {
    isOpen: false,
    singleDeviceId: "",
    hiddenIds: {},
    rangeKey: "1y",
    curveMode: String((state.data && state.data.graphSmoothing) || "smooth"),
    yScaleMode: String((state.data && state.data.graphYScale) || "adjusted"),
    historyCache: null,
    byDeviceCache: {},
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

  var ensureChartJsLoaded = window.ensureHbmChartJsLoaded;
  var isDarkUiTheme = window.isHbmDarkUiTheme;
  var formatFullTs = window.formatHbmFullTs;
  var formatAxisTs = window.formatHbmAxisTs;
  var sliceDeviceSeriesToWindow = window.sliceHbmSeriesToWindow;
  var copyInputUrlWithFeedback = window.copyHbmInputUrl;

  function fetchBatteryHistoryPayload(targetDevId) {
    var did = String(targetDevId || graphState.singleDeviceId || "").trim();
    if (!BOOT.accessToken) {
      return Promise.resolve({ ok: false, error: "Enable OAuth in Apps Code to load battery history." });
    }
    if (did && graphState.byDeviceCache[did] && graphState.byDeviceCache[did].ok) {
      graphState.historyCache = graphState.byDeviceCache[did];
      return Promise.resolve(graphState.historyCache);
    }
    var path = did ? ("/api/history?devices=" + encodeURIComponent(did)) : "/api/history";
    return fetch(apiUrl(path), { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return isHubSessionRespValid(r, true) ? r.json() : { ok: false, error: "Failed loading battery history." }; })
      .then(function(data) {
        if (data && data.ok) {
          if (did) graphState.byDeviceCache[did] = data;
          graphState.historyCache = data;
        }
        return data || { ok: false };
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] History fetch failed:", err);
        return { ok: false, error: "Network error loading battery history." };
      });
  }

  function resolveRangeWindowSeconds(rangeKey, retDays) {
    return window.resolveHbmRangeSeconds ? window.resolveHbmRangeSeconds(rangeKey, retDays) : (Math.max(1, Number(retDays || 365)) * 86400);
  }
''' + "\n" + '''
  function buildParameterizedGraphUrls(devIds, rangeKey, curveMode, yScaleMode) {
    return window.buildHbmParameterizedGraphUrls(BOOT, devIds, rangeKey, curveMode, yScaleMode);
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
            '<div id="hbmGraphRangeWrap" class="hbm-graph-range-wrap"></div>' +
            '<div id="hbmGraphLatestTrend" class="hbm-graph-trend-wrap"></div>' +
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
    graphState.singleDeviceId = String(row.id);
    graphState.curveMode = String((state.data && state.data.graphSmoothing) || "smooth");
    graphState.yScaleMode = String((state.data && state.data.graphYScale) || "adjusted");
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
    var activeDid = String(graphState.singleDeviceId || "").trim();
    var hasCached = Boolean(activeDid && graphState.byDeviceCache[activeDid]);
    if (fb && cv && !hasCached) {
      cv.style.display = "none";
      fb.style.display = "flex";
      fb.style.alignItems = "center";
      fb.style.justifyContent = "center";
      fb.innerHTML = '<span class="text-sm text-600"><i class="fa-regular fa-spinner fa-spin mr-2"></i>Loading battery history...</span>';
    }

    Promise.all([
      fetchBatteryHistoryPayload(activeDid),
      new Promise(function(resolve) { ensureChartJsLoaded(resolve); })
    ]).then(function(res) {
      if (!graphState.isOpen) return;
      renderActiveGraphInModal(res[0], res[1]);
    });
  }

  function renderSvgFallbackChart(boxEl, datasets, minSec, maxSec, lowThr, critThr, swapsArg, yScaleArg) {
    window.renderHbmSvgFallbackChart(boxEl, datasets, minSec, maxSec, lowThr, critThr, 860, 285, swapsArg, yScaleArg);
  }
''' + "\n" + '''
  function renderActiveGraphInModal(payloadArg, chartReadyArg) {
    var payload = payloadArg || graphState.historyCache;
    var hasChartJs = (chartReadyArg !== undefined) ? chartReadyArg : (typeof window.Chart === "function");
    var titleBox = document.getElementById("hbmGraphModalTitle");
    var rangeWrap = document.getElementById("hbmGraphRangeWrap");
    var trendBox = document.getElementById("hbmGraphLatestTrend");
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
    var swapsMap = payload.swaps || {};

    graphState.rangeKey = window.normalizeHbmRangeKey ? window.normalizeHbmRangeKey(graphState.rangeKey) : "1y";
    if (rangeWrap && window.mountOrSyncHbmRangeDropdown) {
      window.mountOrSyncHbmRangeDropdown(rangeWrap, "hbmModalRangeSelect", graphState.rangeKey, function(nextKey) {
        graphState.rangeKey = nextKey;
        renderActiveGraphInModal();
      });
    }

    var targetRows = [];
    var sRow = state.devices.find(function(d) { return String(d.id) === String(graphState.singleDeviceId); });
    if (sRow) targetRows.push(sRow);

    if (trendBox && window.renderHbmGraphLatestTrendHtml) {
      trendBox.innerHTML = window.renderHbmGraphLatestTrendHtml(
        targetRows,
        state.trendUnit,
        critThr,
        (state.data && state.data.drainingRatePerWeek) || 0.25,
        (state.data && state.data.fastDrainRatePerWeek) || 2.0,
        (state.data && state.data.collectingMinDays) || 3
      );
    }

    var activeCurveMode = String(payload.graphSmoothing || (state.data && state.data.graphSmoothing) || graphState.curveMode || "smooth");
    graphState.curveMode = activeCurveMode;
    var activeYScale = String(payload.graphYScale || (state.data && state.data.graphYScale) || graphState.yScaleMode || "adjusted");
    graphState.yScaleMode = activeYScale;

    if (targetRows.length === 1) {
      var r0 = targetRows[0];
      titleBox.innerHTML = '<i class="fa-regular fa-chart-line text-primary"></i><span class="p-dialog-title">' + esc(r0.name) + '</span>';
    }
    if (legendBox) legendBox.style.display = "none";

    var paramUrls = buildParameterizedGraphUrls(
      targetRows.map(function(r) { return String(r.id); }),
      graphState.rangeKey,
      activeCurveMode,
      activeYScale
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

    var visibleSwaps = (targetRows.length === 1 && window.getHbmDeviceSwapsInWindow)
      ? window.getHbmDeviceSwapsInWindow(targetRows[0], swapsMap, effectiveMinSec, nowSec)
      : [];

    if (!hasChartJs) {
      cv.style.display = "none";
      fb.style.display = "block";
      renderSvgFallbackChart(fb, datasets, effectiveMinSec, nowSec, lowThr, critThr, visibleSwaps, activeYScale);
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
    var modalYBounds = window.computeHbmYAxisBounds ? window.computeHbmYAxisBounds(chartDatasets, activeYScale) : { min: 0, max: 100, stepSize: 20 };

    var thresholdGuidePlugin = {
      id: "hbmThresholdGuides",
      afterDraw: function(chart) {
        var yScale = chart.scales && chart.scales.y;
        var xScale = chart.scales && chart.scales.x;
        var area = chart.chartArea;
        if (!yScale || !area) return;
        var ctx = chart.ctx;
        ctx.save();
        var nowBox = null;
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
            ctx.font = "500 11px Roboto, Helvetica, Arial, sans-serif";
            var nowW = ctx.measureText("Now").width;
            var nowX = Math.max(area.left + 4, nowPx - nowW - 4);
            ctx.fillText("Now", nowX, area.top + 12);
            nowBox = [nowX - 2, nowX + nowW + 2];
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
            ctx.font = "600 11px Roboto, Helvetica, Arial, sans-serif";
            ctx.fillText(spec[2], area.left + 6, Math.max(area.top + 12, py - 4));
          }
        });
        if (window.drawHbmSwapAnnotations && visibleSwaps.length > 0 && xScale) {
          window.drawHbmSwapAnnotations(ctx, xScale, area, visibleSwaps, dark, nowBox);
        }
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

    if (window.applyHbmChartFontDefaults) window.applyHbmChartFontDefaults();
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
            min: modalYBounds.min,
            max: modalYBounds.max,
            grid: { color: gridCol },
            ticks: {
              color: tickCol,
              stepSize: modalYBounds.stepSize,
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
              },
              afterBody: function(items) {
                if (!items || items.length === 0 || !window.findHbmSwapNearPoint || visibleSwaps.length === 0) return [];
                var xVal = items[0].parsed ? items[0].parsed.x : null;
                var hit = (xVal !== null) ? window.findHbmSwapNearPoint(visibleSwaps, xVal) : null;
                return hit ? ["Battery replaced: " + hit.fromPct + "% -> " + hit.toPct + "%"] : [];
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
  if (typeof window._rcBatteryMonitorSpaCleanup === "function") {
    try { window._rcBatteryMonitorSpaCleanup(); } catch (eMainClean) {}
  }
  if (typeof window._rcBatteryCompareSpaCleanup === "function") {
    try { window._rcBatteryCompareSpaCleanup(); } catch (eCmpClean) {}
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

  function parseCfgJsonResp(r) {
    if (!r || (r.redirected && r.url && r.url.indexOf("/login") !== -1)) {
      return Promise.resolve({ ok: false, error: "Hub session expired — please reload the page." });
    }
    var ct = (r.headers && r.headers.get) ? String(r.headers.get("content-type") || "").toLowerCase() : "";
    if (r.json && (ct.indexOf("json") !== -1 || r.ok)) {
      return r.json().catch(function() {
        return { ok: false, error: "HTTP " + (r.status || 0) };
      });
    }
    return Promise.resolve({ ok: false, error: "HTTP " + (r.status || 0) });
  }

  function esc(s) { return escapeHtml(s); }

  function syncSettingIdsToHubitat(inputName, ids) {
    var cleanIds = [];
    var wantMap = {};
    (Array.isArray(ids) ? ids : []).forEach(function(rawId) {
      var s = String(rawId || "").trim();
      if (s && !wantMap[s]) {
        wantMap[s] = true;
        cleanIds.push(s);
      }
    });
    cleanIds.sort();
    var csvVal = cleanIds.join(",");

    document.querySelectorAll('input.rc-synced-cap-hidden[data-cap-input="' + inputName + '"]').forEach(function(oldHid) {
      if (oldHid.parentNode) oldHid.parentNode.removeChild(oldHid);
    });

    var sel = document.querySelector('select[name="settings[' + inputName + ']"], select[name="' + inputName + '"], select[id="settings[' + inputName + ']"]');
    if (sel && sel.options) {
      sel.disabled = false;
      sel.removeAttribute("disabled");
      var existingOpts = {};
      for (var oi = 0; oi < sel.options.length; oi++) {
        existingOpts[String(sel.options[oi].value || "").trim()] = true;
      }
      cleanIds.forEach(function(id) {
        if (!existingOpts[id]) {
          var opt = document.createElement("option");
          opt.value = id;
          opt.textContent = id;
          sel.appendChild(opt);
        }
      });
      for (var si = 0; si < sel.options.length; si++) {
        var o = sel.options[si];
        var ov = String(o.value || "").trim();
        if (!ov || ov === "null" || o.disabled) continue;
        var isSel = Boolean(wantMap[ov]);
        o.selected = isSel;
        if (isSel) o.setAttribute("selected", "selected");
        else o.removeAttribute("selected");
      }
      try { sel.dispatchEvent(new Event("input", { bubbles: true })); } catch (e0) {}
      try { sel.dispatchEvent(new Event("change", { bubbles: true })); } catch (e1) {}
      try { if (window.jQuery) window.jQuery(sel).trigger("change"); } catch (e2) {}
      return;
    }

    var nativeHids = document.querySelectorAll('input[type="hidden"]:not(.rc-synced-cap-hidden)[name="settings[' + inputName + ']"]');
    if (nativeHids && nativeHids.length > 0) {
      nativeHids.forEach(function(hEl) {
        hEl.disabled = false;
        hEl.removeAttribute("disabled");
        hEl.value = csvVal;
        hEl.setAttribute("value", csvVal);
        try { hEl.dispatchEvent(new Event("input", { bubbles: true })); } catch (e3) {}
        try { hEl.dispatchEvent(new Event("change", { bubbles: true })); } catch (e4) {}
        try { if (window.jQuery) window.jQuery(hEl).trigger("change"); } catch (e5) {}
      });
      var btn = document.querySelector('button.btn-device[data-elemname="' + inputName + '"]');
      if (btn) {
        btn.classList.toggle("device-btn-filled", cleanIds.length > 0);
        btn.classList.toggle("device-btn-empty", cleanIds.length === 0);
      }
      return;
    }

    var typeMarker = document.querySelector('input[name="' + inputName + '.type"]');
    var targetHost = (typeMarker && typeMarker.parentElement)
      ? typeMarker.parentElement
      : (document.getElementById("formApp") || document.querySelector('form[action*="/installedapp/"]') || document.querySelector("form"));
    if (targetHost) {
      var hid = document.createElement("input");
      hid.type = "hidden";
      hid.className = "rc-synced-cap-hidden";
      hid.setAttribute("data-cap-input", inputName);
      hid.id = "settings[" + inputName + "]";
      hid.name = "settings[" + inputName + "]";
      hid.value = csvVal;
      hid.setAttribute("value", csvVal);
      targetHost.appendChild(hid);
    }
  }

  var roomsLoadedPromise = null;
  function ensureAllHubRoomsLoaded() {
    if (roomsLoadedPromise) return roomsLoadedPromise;
    roomsLoadedPromise = fetch("/hub2/devicesList", { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return (r && r.ok && (!r.redirected || !r.url || r.url.indexOf("/login") === -1)) ? r.json() : null; })
      .then(function(data) {
        function walk(node) {
          if (!node) return;
          if (Array.isArray(node)) { node.forEach(walk); return; }
          if (typeof node === "object") {
            var dObj = (node.data && typeof node.data === "object") ? node.data : node;
            var rn = String(dObj.roomName || dObj.room || "").trim();
            if (dObj.id !== null && dObj.id !== undefined && rn) {
              var k0 = String(dObj.id).trim();
              if (k0 && !roomsById[k0]) roomsById[k0] = rn;
            }
            if (Array.isArray(node.devices)) walk(node.devices);
            if (Array.isArray(node.rooms)) walk(node.rooms);
            if (Array.isArray(node.children)) walk(node.children);
          }
        }
        walk(data);
        return roomsById;
      })
      .catch(function() { return roomsById; });
    return roomsLoadedPromise;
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
            if (id) list.push({ id: id, name: nm || "Unnamed Device", room: rm, isDup: false });
          });
        }
        var nameCounts = {};
        list.forEach(function(it) {
          var nk = String(it.name || "").trim().toLowerCase();
          nameCounts[nk] = (nameCounts[nk] || 0) + 1;
        });
        list.forEach(function(it) {
          var nk = String(it.name || "").trim().toLowerCase();
          if (nameCounts[nk] > 1 && it.name.indexOf("(#" + it.id + ")") === -1) {
            it.isDup = true;
          }
        });
        list.sort(function(a, b) {
          var c = natCmp(a.name, b.name);
          return c !== 0 ? c : natCmp(a.id, b.id);
        });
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

  function markNotifyDevicesConfiguredDom() {
    BOOT.notifyConfigured = true;
    document.querySelectorAll('input[name="settings[notifyDevicesConfiguredFlag]"], input[id*="notifyDevicesConfiguredFlag"]').forEach(function(elFlag) {
      elFlag.value = "true";
      elFlag.setAttribute("value", "true");
      if (elFlag.type === "checkbox") {
        elFlag.checked = true;
        elFlag.setAttribute("aria-checked", "true");
      }
    });
  }

  function mountModernDevicePicker(mountId, inputName, capName, initialSelectedIds, emptyMsg, badgeNoun, showRoom) {
    var host = document.getElementById(mountId);
    if (!host || host._hbmMounted) return;
    host._hbmMounted = true;
    var includeRoomPill = (showRoom !== false);

    var selectedSet = {};
    (Array.isArray(initialSelectedIds) ? initialSelectedIds : []).forEach(function(id) {
      if (id) selectedSet[String(id)] = true;
    });

    var isExcludePicker = (badgeNoun === "excluded");
    host.innerHTML = '<div class="rc-cfg-picker-box">' +
      '<div class="rc-cfg-picker-top">' +
        '<div class="hbm-search-wrap" style="max-width:260px;">' +
          '<i class="fa-regular fa-magnifying-glass hbm-search-ico"></i>' +
          '<input type="text" class="p-inputtext p-component hbm-search-input rc-picker-q" placeholder="Filter devices...">' +
        '</div>' +
        '<div class="flex flex-wrap align-items-center gap-2">' +
          '<button type="button" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn white-space-nowrap rc-picker-bulk-on" disabled><span class="p-button-label">' + (isExcludePicker ? "Exclude All" : "Select All") + '</span></button>' +
          '<button type="button" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn white-space-nowrap rc-picker-bulk-off" disabled><span class="p-button-label">' + (isExcludePicker ? "Include All" : "Clear All") + '</span></button>' +
          '<span class="rc-meta-pill rc-picker-cnt">Loading...</span>' +
        '</div>' +
      '</div>' +
      '<div class="rc-cfg-picker-list"><div class="text-sm text-500 p-2">Loading devices...</div></div>' +
    '</div>';

    var qInput = host.querySelector(".rc-picker-q");
    var bulkOnBtn = host.querySelector(".rc-picker-bulk-on");
    var bulkOffBtn = host.querySelector(".rc-picker-bulk-off");
    var cntBadge = host.querySelector(".rc-picker-cnt");
    var listBox = host.querySelector(".rc-picker-list") || host.querySelector(".rc-cfg-picker-list");
    var allItems = [];

    function getFilteredItems() {
      var q = String((qInput && qInput.value) || "").trim().toLowerCase();
      return allItems.filter(function(it) {
        if (!q) return true;
        var hay = includeRoomPill ? (it.name + " #" + it.id + " " + (it.room || "")) : (it.name + " #" + it.id);
        return hay.toLowerCase().indexOf(q) >= 0;
      });
    }

    function syncBulkButtonsUi(shownList) {
      var q = String((qInput && qInput.value) || "").trim();
      var hasFilter = q.length > 0;
      var shown = Array.isArray(shownList) ? shownList : getFilteredItems();
      var onInShown = 0;
      shown.forEach(function(it) { if (selectedSet[it.id]) onInShown++; });
      if (bulkOnBtn) {
        var onLbl = bulkOnBtn.querySelector(".p-button-label") || bulkOnBtn;
        onLbl.textContent = isExcludePicker
          ? (hasFilter ? ("Exclude Filtered (" + shown.length + ")") : "Exclude All")
          : (hasFilter ? ("Select Filtered (" + shown.length + ")") : "Select All");
        bulkOnBtn.disabled = (shown.length === 0 || onInShown === shown.length);
      }
      if (bulkOffBtn) {
        var offLbl = bulkOffBtn.querySelector(".p-button-label") || bulkOffBtn;
        offLbl.textContent = isExcludePicker
          ? (hasFilter ? ("Include Filtered (" + onInShown + ")") : "Include All")
          : (hasFilter ? ("Clear Filtered (" + onInShown + ")") : "Clear All");
        bulkOffBtn.disabled = (shown.length === 0 || onInShown === 0);
      }
    }

    function flushSelection() {
      var activeIds = Object.keys(selectedSet).filter(function(k) { return selectedSet[k]; });
      syncSettingIdsToHubitat(inputName, activeIds);
      if (cntBadge) cntBadge.textContent = activeIds.length + " " + badgeNoun;
      if (inputName === "notificationDevices") {
        BOOT.notifyIds = activeIds;
        if (typeof refreshNotificationsSectionBadges === "function") refreshNotificationsSectionBadges();
        if (typeof syncTestNotificationButtonsState === "function") syncTestNotificationButtonsState();
      } else if (inputName === "excludedBatteryDevices") {
        BOOT.excludedIds = activeIds;
        if (typeof refreshExcludedSectionBadge === "function") refreshExcludedSectionBadge();
      }
      if (allItems.length > 0) syncBulkButtonsUi();
    }

    function renderRows() {
      var shown = getFilteredItems();
      syncBulkButtonsUi(shown);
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
        row.title = "Device #" + it.id;
        var roomPill = !includeRoomPill
          ? ""
          : (it.room
              ? ('<span class="rc-meta-pill rc-meta-room"><i class="fa-regular fa-bed-front"></i>' + esc(it.room) + '</span>')
              : '<span class="rc-meta-pill rc-meta-room is-unassigned">Unassigned</span>');
        var dupIdHtml = it.isDup
          ? ('<a href="/device/edit/' + esc(it.id) + '" target="_blank" rel="noopener" class="rc-cfg-dup-id-link" title="Open Hubitat device #' + esc(it.id) + ' in new tab">(#' + esc(it.id) + ')</a>')
          : "";
        var ariaName = it.isDup ? (it.name + " (#" + it.id + ")") : it.name;
        row.innerHTML = '<div class="flex align-items-center gap-2 min-w-0">' +
          '<div class="p-inputswitch p-component p-inputswitch-fixed-width' + (isOn ? " p-highlight" : "") + '" data-pc-name="inputswitch" data-pc-section="root" data-p-highlight="' + (isOn ? "true" : "false") + '" style="position:relative;">' +
            '<input type="checkbox" role="switch" class="p-inputswitch-input" aria-label="' + esc(ariaName) + '" aria-checked="' + (isOn ? "true" : "false") + '"' + (isOn ? " checked" : "") + '>' +
            '<span class="p-inputswitch-slider" data-pc-section="slider"></span>' +
          '</div>' +
          '<span class="text-base text-900 ml-1" style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">' + esc(it.name) + '</span>' +
          dupIdHtml +
        '</div>' + roomPill;
        var dupLink = row.querySelector(".rc-cfg-dup-id-link");
        if (dupLink) {
          dupLink.addEventListener("click", function(e) { e.stopPropagation(); });
        }
        var sw = row.querySelector(".p-inputswitch");
        var swCb = row.querySelector(".p-inputswitch-input");
        function applyRowState(nextOn) {
          var nowOn = Boolean(nextOn);
          selectedSet[it.id] = nowOn;
          if (inputName === "notificationDevices") markNotifyDevicesConfiguredDom();
          if (sw) {
            sw.classList.toggle("p-highlight", nowOn);
            sw.setAttribute("data-p-highlight", nowOn ? "true" : "false");
          }
          if (swCb) {
            swCb.checked = nowOn;
            swCb.setAttribute("aria-checked", nowOn ? "true" : "false");
          }
          flushSelection();
        }
        if (swCb) {
          swCb.addEventListener("click", function(e) { e.stopPropagation(); });
          swCb.addEventListener("change", function(e) { e.stopPropagation(); applyRowState(Boolean(swCb.checked)); });
        }
        row.addEventListener("click", function(e) {
          if (e.target === swCb) return;
          e.preventDefault();
          e.stopPropagation();
          applyRowState(!selectedSet[it.id]);
        });
        listBox.appendChild(row);
      });
    }

    if (qInput) {
      qInput.addEventListener("input", renderRows);
      qInput.addEventListener("keydown", function(e) { if (e.key === "Enter") { e.preventDefault(); e.stopPropagation(); } });
    }
    if (bulkOnBtn) {
      bulkOnBtn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        var shown = getFilteredItems();
        if (shown.length === 0) return;
        shown.forEach(function(it) { selectedSet[it.id] = true; });
        if (inputName === "notificationDevices") markNotifyDevicesConfiguredDom();
        flushSelection();
        renderRows();
      });
    }
    if (bulkOffBtn) {
      bulkOffBtn.addEventListener("click", function(e) {
        e.preventDefault();
        e.stopPropagation();
        var shown = getFilteredItems();
        if (shown.length === 0) return;
        shown.forEach(function(it) { delete selectedSet[it.id]; });
        if (inputName === "notificationDevices") markNotifyDevicesConfiguredDom();
        flushSelection();
        renderRows();
      });
    }

    flushSelection();
    var roomsTask = includeRoomPill ? ensureAllHubRoomsLoaded() : Promise.resolve(roomsById);
    Promise.all([roomsTask, fetchCapDevices(capName)]).then(function(resArr) {
      var items = resArr[1] || [];
      var validMap = {};
      items.forEach(function(it) {
        validMap[it.id] = true;
        if (includeRoomPill && !it.room && roomsById[it.id]) it.room = String(roomsById[it.id]).trim();
      });
      Object.keys(selectedSet).forEach(function(k) {
        if (!validMap[k]) delete selectedSet[k];
      });
      var autoSelectedDefaults = false;
      if (inputName === "notificationDevices" && BOOT.notifyConfigured !== true && items.length > 0) {
        items.forEach(function(it) { selectedSet[it.id] = true; });
        markNotifyDevicesConfiguredDom();
        autoSelectedDefaults = true;
      }
      allItems = items;
      flushSelection();
      renderRows();
      if (autoSelectedDefaults && window.commitHubitatAppFormNow) {
        window.commitHubitatAppFormNow(BOOT.appId, {
          notificationDevices: BOOT.notifyIds || [],
          excludedBatteryDevices: BOOT.excludedIds || []
        });
      }
    });
  }

  function upgradeNativeSelectsToPrimeDropdowns() {
    document.querySelectorAll('.rc-config-section-card input[type="number"], .rc-config-section-card input[type="text"]:not(.rc-picker-q):not(.rc-tpl-title-input)').forEach(function(inp) {
      if (inp.closest(".capability")) return;
      inp.classList.add("p-inputtext", "p-component", "border-round-3xl");
    });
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
      '<div class="rc-tpl-field">' +
        '<div class="rc-tpl-hdr">' +
          '<label class="rc-tpl-label">' + esc(spec.titleLabel) + '</label>' +
          '<div class="flex align-items-center gap-2">' +
            '<span class="text-sm font-medium rc-tpl-save-state"></span>' +
            '<button type="button" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn rc-tpl-reset-btn" title="Restore default Title and Main Section">' +
              '<span class="p-button-icon p-button-icon-left fa-regular fa-rotate-left"></span><span class="p-button-label">Reset Default</span>' +
            '</button>' +
          '</div>' +
        '</div>' +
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
      titleLabel: "Summary Title (supports text, status icons, and {variables})",
      bodyLabel: "Summary Main Section (supports multi-line text, status icons, and {variables})",
      titleKey: "summaryTitle",
      bodyKey: "summaryBody",
      previewVars: BOOT.summaryPreviewVars || {},
      variables: sumVars
    });

    mountTemplateBuilder({
      mountId: "rcAlertTemplateBuilder",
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

  var testBtnControllers = [];
  function syncTestNotificationButtonsState() {
    var curIds = Array.isArray(BOOT.notifyIds) ? BOOT.notifyIds.filter(function(x) { return String(x || "").trim() !== ""; }) : [];
    var hasDevs = curIds.length > 0;
    testBtnControllers.forEach(function(ctrl) {
      if (ctrl && typeof ctrl.syncAvailability === "function") ctrl.syncAvailability(hasDevs);
    });
  }

  function bindTestNotificationButton(btnId, wrapId, defaultIconCls, defaultLabel, endpointPath, sentLabel) {
    var btn = document.getElementById(btnId);
    var wrap = document.getElementById(wrapId) || (btn ? btn.parentElement : null);
    if (!btn || btn._rcBound) return;
    btn._rcBound = true;
    var icoEl = btn.querySelector(".p-button-icon");
    var lblEl = btn.querySelector(".p-button-label");
    var inFlight = false;
    var restoreTimer = null;
    var disabledHoverMsg = "Select at least one Notification Device above to enable " + defaultLabel + ".";
    var disabledHoverHtml = '<div class="text-sm line-height-3">Select at least one <strong>Notification Device</strong> above to enable <strong>' + esc(defaultLabel) + '</strong>.</div>';
    var errSpan = null;
    if (wrap && wrap.parentElement) {
      errSpan = wrap.parentElement.querySelector(".hbm-test-err-txt");
      if (!errSpan) {
        errSpan = document.createElement("span");
        errSpan.className = "hbm-test-err-txt";
        errSpan.style.display = "none";
        wrap.parentElement.insertBefore(errSpan, wrap);
      }
    }

    function setInlineErr(msg) {
      var m = String(msg || "").trim();
      if (errSpan) {
        errSpan.textContent = m;
        errSpan.style.display = m ? "inline" : "none";
      }
      if (m) btn.setAttribute("title", m);
      else btn.removeAttribute("title");
    }

    function setButtonContent(iconName, txt) {
      if (icoEl) icoEl.className = "p-button-icon p-button-icon-left fa-regular " + iconName;
      if (lblEl) lblEl.textContent = txt;
    }

    function scheduleRestore(delayMs) {
      if (restoreTimer) clearTimeout(restoreTimer);
      restoreTimer = setTimeout(function() {
        restoreTimer = null;
        if (!inFlight) {
          setInlineErr("");
          setButtonContent(defaultIconCls, defaultLabel);
        }
      }, delayMs);
    }

    function syncAvailability(hasDevs) {
      if (!hasDevs) {
        if (restoreTimer) { clearTimeout(restoreTimer); restoreTimer = null; }
        inFlight = false;
        setInlineErr("");
        setButtonContent(defaultIconCls, defaultLabel);
        btn.disabled = true;
        btn.classList.add("p-disabled");
        btn.setAttribute("aria-disabled", "true");
        if (wrap) {
          wrap.classList.add("is-disabled-wrap");
          wrap.setAttribute("title", disabledHoverMsg);
          wrap.setAttribute("data-hover-html", disabledHoverHtml);
        }
      } else {
        if (wrap) {
          wrap.classList.remove("is-disabled-wrap");
          wrap.removeAttribute("title");
          wrap.removeAttribute("data-hover-html");
        }
        if (typeof window.hideRcHelpPortal === "function") window.hideRcHelpPortal();
        if (!inFlight) {
          btn.disabled = false;
          btn.classList.remove("p-disabled");
          btn.setAttribute("aria-disabled", "false");
        }
      }
    }

    testBtnControllers.push({ syncAvailability: syncAvailability });
    var initIds = Array.isArray(BOOT.notifyIds) ? BOOT.notifyIds.filter(function(x) { return String(x || "").trim() !== ""; }) : [];
    syncAvailability(initIds.length > 0);

    btn.addEventListener("click", function(ev) {
      ev.preventDefault();
      ev.stopPropagation();
      if (inFlight) return;
      var curNotifyIds = Array.isArray(BOOT.notifyIds) ? BOOT.notifyIds.filter(function(x) { return String(x || "").trim() !== ""; }) : [];
      if (curNotifyIds.length === 0) {
        syncAvailability(false);
        return;
      }
      if (!BOOT.accessToken || !BOOT.editorKey) {
        setButtonContent("fa-triangle-exclamation", "Send failed");
        setInlineErr("Enable OAuth in Apps Code first.");
        scheduleRestore(4500);
        return;
      }
      if (restoreTimer) { clearTimeout(restoreTimer); restoreTimer = null; }
      inFlight = true;
      btn.disabled = true;
      setInlineErr("");
      setButtonContent("fa-spinner fa-spin", "Sending...");
      markNotifyDevicesConfiguredDom();
      syncSettingIdsToHubitat("notificationDevices", curNotifyIds);
      if (Array.isArray(BOOT.excludedIds)) syncSettingIdsToHubitat("excludedBatteryDevices", BOOT.excludedIds);
      var multiMap = { notificationDevices: curNotifyIds };
      if (Array.isArray(BOOT.excludedIds)) multiMap.excludedBatteryDevices = BOOT.excludedIds;
      var saveForm = window.commitHubitatAppFormNow ? window.commitHubitatAppFormNow(BOOT.appId, multiMap) : Promise.resolve(true);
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
        .then(parseCfgJsonResp)
        .then(function(res) {
          inFlight = false;
          syncTestNotificationButtonsState();
          if (res && res.ok) {
            setInlineErr("");
            setButtonContent("fa-circle-check", sentLabel);
            setTplSaveBadges("Saved", false);
            scheduleRestore(3200);
          } else {
            setButtonContent("fa-triangle-exclamation", "Send failed");
            setInlineErr((res && res.error) || "Request failed");
            scheduleRestore(4500);
          }
        })
        .catch(function(err) {
          if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Test notification failed:", err);
          inFlight = false;
          syncTestNotificationButtonsState();
          setButtonContent("fa-triangle-exclamation", "Send failed");
          setInlineErr("Request failed");
          scheduleRestore(4500);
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

  function formatExcludedConfigBadge(manualCnt, autoDisOn) {
    return manualCnt + " excluded · " + (autoDisOn ? "Disabled auto-excluded" : "Disabled included");
  }

  function refreshExcludedSectionBadge() {
    var eCnt = Array.isArray(BOOT.excludedIds) ? BOOT.excludedIds.length : 0;
    var disEl = document.querySelector('input[type="checkbox"][name="settings[excludeDisabledDevices]"], input[type="checkbox"][name="excludeDisabledDevices"], input[type="checkbox"][id*="excludeDisabledDevices"]');
    var autoDis = disEl ? Boolean(disEl.checked) : (BOOT.excludeDisabledDevices !== false);
    var exBadge = document.querySelector('details[data-sec-key="excluded battery devices (optional)"] > summary .rc-cfg-acc-badge');
    if (exBadge) exBadge.textContent = formatExcludedConfigBadge(eCnt, autoDis);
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
      document.querySelectorAll('input[name="settings[devicePoolConfiguredFlag]"], input[id*="devicePoolConfiguredFlag"], input[name="settings[notifyDevicesConfiguredFlag]"], input[id*="notifyDevicesConfiguredFlag"]').forEach(function(cfgFlagIn) {
        var flagCell = cfgFlagIn.closest(".mdl-cell") || cfgFlagIn.parentElement;
        if (flagCell && !flagCell.classList.contains("rc-config-section-card")) {
          flagCell.classList.add("native-config-hidden");
          flagCell.style.setProperty("display", "none", "important");
        }
      });

      var SECTION_TITLES = {
        "status and trend boundaries": true,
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
        if (s === "filtered") return "Curve: Filtered Smooth";
        if (s === "stepped") return "Curve: Stepped";
        return "Curve: Smooth";
      }

      function formatYScaleConfigBadge(ysVal) {
        return String(ysVal || "adjusted").toLowerCase() === "full" ? "Y-Axis: 0–100%" : "Y-Axis: ±10%";
      }

      function formatTrendUnitConfigBadge(uVal) {
        var u = String(uVal || "week").toLowerCase();
        return "Unit: " + (u === "day" ? "%/day" : (u === "month" ? "%/month" : "%/week"));
      }

      function formatTrendRateNum(n) {
        var v = Math.round(Number(n || 0) * 100) / 100;
        return String(v);
      }

      function formatStatusSubBadge(lVal, cVal, sVal, rDays, rJump, rLowJump) {
        var low = Math.max(5, Math.min(90, Number(lVal || 25)));
        var crit = Math.max(1, Math.min(Math.min(50, low - 1), Number(cVal || 10)));
        var stale = Math.max(1, Math.min(720, Number(sVal || 24)));
        var rd = Math.max(0, Math.min(30, Number(rDays !== undefined && rDays !== null ? rDays : 3)));
        var rj = Math.max(5, Math.min(80, Number(rJump || 20)));
        var rlj = Math.max(3, Math.min(Math.min(50, rj), Number(rLowJump || 8)));
        var newPart = rd > 0 ? ("New: " + rd + "d (+" + rj + "% / +" + rlj + "%)") : "New: Off";
        return "Low <= " + low + "% · Critical <= " + crit + "% · Stale > " + stale + "h · " + newPart;
      }

      function formatTrendThresholdsBadge(fastWk, drainWk, uVal, collectDays) {
        var f = Math.max(0.1, Number(fastWk || 2.0));
        var d = Math.max(0.05, Math.min(Math.max(0.05, f - 0.05), Number(drainWk || 0.25)));
        var cd = Math.max(2, Math.min(14, Number(collectDays || 3)));
        return formatTrendUnitConfigBadge(uVal) + " · Fast >= " + formatTrendRateNum(f) + "%/wk · Draining " + formatTrendRateNum(d) + "–" + formatTrendRateNum(f) + "%/wk · Collecting < " + cd + "d";
      }

      function formatCombinedBoundariesBadge(lVal, cVal, sVal, rDays, fastWk, drainWk) {
        var low = Math.max(5, Math.min(90, Number(lVal || 25)));
        var crit = Math.max(1, Math.min(Math.min(50, low - 1), Number(cVal || 10)));
        var stale = Math.max(1, Math.min(720, Number(sVal || 24)));
        var rd = Math.max(0, Math.min(30, Number(rDays !== undefined && rDays !== null ? rDays : 3)));
        var f = Math.max(0.1, Number(fastWk || 2.0));
        var d = Math.max(0.05, Math.min(Math.max(0.05, f - 0.05), Number(drainWk || 0.25)));
        return "Low <= " + low + "% · Crit <= " + crit + "% · Stale > " + stale + "h · " + (rd > 0 ? ("New " + rd + "d") : "New Off") + " · Fast >= " + formatTrendRateNum(f) + "%/wk · Drain >= " + formatTrendRateNum(d) + "%/wk";
      }

      function getInitialBadgeForSection(secKey) {
        if (secKey === "status and trend boundaries") {
          return formatCombinedBoundariesBadge(
            BOOT.lowThresholdPct || 25,
            BOOT.criticalThresholdPct || 10,
            BOOT.staleHours || 24,
            BOOT.replacementBadgeDays !== undefined ? BOOT.replacementBadgeDays : 3,
            BOOT.fastDrainRatePerWeek || 2.0,
            BOOT.drainingRatePerWeek || 0.25
          );
        }
        if (secKey === "battery history and graphing") {
          return formatRetentionConfigBadge(BOOT.historyRetentionDays || 365) + " · " + formatSmoothingConfigBadge(BOOT.graphSmoothing || "smooth") + " · " + formatYScaleConfigBadge(BOOT.graphYScale || "adjusted");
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
          return formatExcludedConfigBadge(eCnt, BOOT.excludeDisabledDevices !== false);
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

      ["status and trend boundaries", "notifications and alerts"].forEach(function(parentSecKey) {
        var secCardBody = document.querySelector('details[data-sec-key="' + parentSecKey + '"] > .rc-cfg-accordion-body');
        if (!secCardBody || secCardBody._rcSubWrapped) return;
        var markers = Array.prototype.slice.call(secCardBody.querySelectorAll(".rc-cfg-subsec-marker"));
        if (markers.length === 0) return;
        secCardBody._rcSubWrapped = true;
        var hostContainer = secCardBody;
        if (markers.length > 1) {
          var anc = markers[0].parentElement;
          while (anc && anc !== secCardBody && !anc.contains(markers[1])) {
            anc = anc.parentElement;
          }
          if (anc && secCardBody.contains(anc)) hostContainer = anc;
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
          var defOpen = mk.getAttribute("data-open") === "true";

          var subDet = document.createElement("details");
          subDet.className = "p-card p-component border-1 surface-border border-round-lg shadow-none hubitat-accordion rc-sub-accordion" +
            (subAccent === "summary" ? " rc-accent-summary" : (subAccent === "alert" ? " rc-accent-alert" : ""));
          subDet.setAttribute("data-subsec-key", subKey);
          if (defOpen) subDet.open = true;

          var initSubBadge = "";
          if (subKey === "statusBounds") {
            initSubBadge = formatStatusSubBadge(BOOT.lowThresholdPct, BOOT.criticalThresholdPct, BOOT.staleHours, BOOT.replacementBadgeDays, BOOT.replacementJumpPct, BOOT.lowLevelReplacementJumpPct);
          } else if (subKey === "trendBounds") {
            initSubBadge = formatTrendThresholdsBadge(BOOT.fastDrainRatePerWeek, BOOT.drainingRatePerWeek, BOOT.trendRateUnit, BOOT.collectingMinDays);
          } else if (subKey === "devices") {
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
      });
''' + "\n" + '''
      if (window.initHubitatPrimeSwitches) window.initHubitatPrimeSwitches(document);
      upgradeNativeSelectsToPrimeDropdowns();

      var renderStatusAndTrendBoundariesUi = function() {
        var lIn = document.querySelector('input[name="settings[lowThresholdPct]"], input[name="lowThresholdPct"], input[id*="lowThresholdPct"]');
        var cIn = document.querySelector('input[name="settings[criticalThresholdPct]"], input[name="criticalThresholdPct"], input[id*="criticalThresholdPct"]');
        var sIn = document.querySelector('input[name="settings[staleHours]"], input[name="staleHours"], input[id*="staleHours"]');
        var rdIn = document.querySelector('input[name="settings[replacementBadgeDays]"], input[name="replacementBadgeDays"], input[id*="replacementBadgeDays"]');
        var rjIn = document.querySelector('input[name="settings[replacementJumpPct]"], input[name="replacementJumpPct"], input[id*="replacementJumpPct"]');
        var rljIn = document.querySelector('input[name="settings[lowLevelReplacementJumpPct]"], input[name="lowLevelReplacementJumpPct"], input[id*="lowLevelReplacementJumpPct"]');

        var lRaw = (lIn && lIn.value !== "") ? Number(lIn.value) : Number(BOOT.lowThresholdPct || 25);
        var cRaw = (cIn && cIn.value !== "") ? Number(cIn.value) : Number(BOOT.criticalThresholdPct || 10);
        var sRaw = (sIn && sIn.value !== "") ? Number(sIn.value) : Number(BOOT.staleHours || 24);
        var rdRaw = (rdIn && rdIn.value !== "") ? Number(rdIn.value) : Number(BOOT.replacementBadgeDays !== undefined ? BOOT.replacementBadgeDays : 3);
        var rjRaw = (rjIn && rjIn.value !== "") ? Number(rjIn.value) : Number(BOOT.replacementJumpPct || 20);
        var rljRaw = (rljIn && rljIn.value !== "") ? Number(rljIn.value) : Number(BOOT.lowLevelReplacementJumpPct || 8);

        var lowVal = Math.max(5, Math.min(90, isNaN(lRaw) ? 25 : Math.round(lRaw)));
        var critVal = Math.max(1, Math.min(Math.min(50, lowVal - 1), isNaN(cRaw) ? 10 : Math.round(cRaw)));
        var staleVal = Math.max(1, Math.min(720, isNaN(sRaw) ? 24 : Math.round(sRaw)));
        var replDays = Math.max(0, Math.min(30, isNaN(rdRaw) ? 3 : Math.round(rdRaw)));
        var replJump = Math.max(5, Math.min(80, isNaN(rjRaw) ? 20 : Math.round(rjRaw)));
        var lowReplJump = Math.max(3, Math.min(Math.min(50, replJump), isNaN(rljRaw) ? 8 : Math.round(rljRaw)));

        var fIn = document.querySelector('input[name="settings[fastDrainRatePerWeek]"], input[name="fastDrainRatePerWeek"], input[id*="fastDrainRatePerWeek"]');
        var dIn = document.querySelector('input[name="settings[drainingRatePerWeek]"], input[name="drainingRatePerWeek"], input[id*="drainingRatePerWeek"]');
        var cdIn = document.querySelector('input[name="settings[collectingMinDays]"], input[name="collectingMinDays"], input[id*="collectingMinDays"]');
        var uEl = document.querySelector('select[name="settings[trendRateUnit]"], select[name="trendRateUnit"], select[id*="trendRateUnit"]');

        var fRaw = (fIn && fIn.value !== "") ? Number(String(fIn.value).replace(",", ".")) : Number(BOOT.fastDrainRatePerWeek || 2.0);
        var dRaw = (dIn && dIn.value !== "") ? Number(String(dIn.value).replace(",", ".")) : Number(BOOT.drainingRatePerWeek || 0.25);
        var cdRaw = (cdIn && cdIn.value !== "") ? Number(cdIn.value) : Number(BOOT.collectingMinDays || 3);
        var tu = uEl ? String(uEl.value || "week") : String(BOOT.trendRateUnit || "week");
        if (isNaN(fRaw) || fRaw <= 0) fRaw = 2.0;
        if (isNaN(dRaw) || dRaw <= 0) dRaw = 0.25;
        var fWk = Math.max(0.1, Math.min(100, fRaw));
        var dWk = Math.max(0.05, Math.min(Math.max(0.05, Math.round((fWk - 0.05) * 100) / 100), dRaw));
        var colDays = Math.max(2, Math.min(14, isNaN(cdRaw) ? 3 : Math.round(cdRaw)));

        var parentBoundsBadge = document.querySelector('details[data-sec-key="status and trend boundaries"] > summary .rc-cfg-acc-badge');
        if (parentBoundsBadge) {
          parentBoundsBadge.textContent = formatCombinedBoundariesBadge(lowVal, critVal, staleVal, replDays, fWk, dWk);
        }
        var stSubBadge = document.querySelector('details.rc-sub-accordion[data-subsec-key="statusBounds"] > summary .rc-cfg-sub-badge');
        if (stSubBadge) {
          stSubBadge.textContent = formatStatusSubBadge(lowVal, critVal, staleVal, replDays, replJump, lowReplJump);
        }
        var trSubBadge = document.querySelector('details.rc-sub-accordion[data-subsec-key="trendBounds"] > summary .rc-cfg-sub-badge');
        if (trSubBadge) {
          trSubBadge.textContent = formatTrendThresholdsBadge(fWk, dWk, tu, colDays);
        }

        var stPrevBox = document.getElementById("rcStatusBoundariesPreview");
        if (stPrevBox) {
          var lowBandTxt = (critVal + 1 === lowVal) ? (lowVal + "%") : ((critVal + 1) + "% &ndash; " + lowVal + "%");
          var newBandTxt = (replDays > 0)
            ? ('Shown for ' + replDays + (replDays === 1 ? ' day' : ' days') + ' on &ge; +' + replJump + '% jump <span class="text-600 font-normal">(or &ge; +' + lowReplJump + '% when starting &le; 15%)</span>')
            : '<span class="text-600 font-normal">Disabled (0 days) &mdash; swap events still reset trend cycles and graph annotations</span>';
          stPrevBox.innerHTML = '<div class="rc-tpl-preview">' +
            '<div class="rc-tpl-preview-hdr">Active Status &amp; Replacement Bands</div>' +
            '<div class="flex flex-column gap-2 text-sm">' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2">' +
                '<span class="hbm-trd-pop-badge is-stable"><i class="fa-regular fa-battery-full"></i><span>OK</span></span>' +
                '<span class="font-semibold text-900">&gt; ' + lowVal + '% <span class="text-600 font-normal">(' + (lowVal + 1) + '% &ndash; 100%, active within ' + staleVal + 'h)</span></span>' +
              '</div>' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2">' +
                '<span class="hbm-trd-pop-badge is-draining"><i class="fa-regular fa-battery-quarter"></i><span>Low</span></span>' +
                '<span class="font-semibold text-900">' + lowBandTxt + '</span>' +
              '</div>' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2">' +
                '<span class="hbm-trd-pop-badge is-fast"><i class="fa-regular fa-battery-empty"></i><span>Critical</span></span>' +
                '<span class="font-semibold text-900">&le; ' + critVal + '% <span class="text-600 font-normal">(0% &ndash; ' + critVal + '%)</span></span>' +
              '</div>' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2">' +
                '<span class="hbm-trd-pop-badge is-stale"><i class="fa-regular fa-clock"></i><span>Stale / Offline</span></span>' +
                '<span class="font-semibold text-900">&gt; ' + staleVal + 'h silent <span class="text-600 font-normal">(or immediate driver offline state)</span></span>' +
              '</div>' +
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2">' +
                '<span class="hbm-trd-pop-badge is-stable"><i class="fa-regular fa-arrows-rotate"></i><span>&middot; New</span></span>' +
                '<span class="font-semibold text-900">' + newBandTxt + '</span>' +
              '</div>' +
            '</div>' +
          '</div>';
        }

        var prevBox = document.getElementById("rcTrendThresholdsPreview");
        if (prevBox) {
          var fmtU = window.formatHbmThresholdInUnit || function(w, u) { return w + "%/week"; };
          prevBox.innerHTML = '<div class="rc-tpl-preview">' +
            '<div class="rc-tpl-preview-hdr">Active Trend Classification Bands (Per Week · Per Day · Per Month)</div>' +
            '<div class="flex flex-column gap-2 text-sm">' +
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
              '<div class="flex align-items-center justify-content-between flex-wrap gap-2">' +
                '<span class="hbm-trd-pop-badge is-collecting"><i class="fa-regular fa-clock"></i><span>Collecting</span></span>' +
                '<span class="font-semibold text-900">&lt; ' + colDays + ' distinct days <span class="text-600 font-normal">(post-install or post-replacement warm-up window)</span></span>' +
              '</div>' +
            '</div>' +
          '</div>';
        }
      };

      ["lowThresholdPct", "criticalThresholdPct", "staleHours", "replacementBadgeDays", "replacementJumpPct", "lowLevelReplacementJumpPct", "trendRateUnit", "fastDrainRatePerWeek", "drainingRatePerWeek", "collectingMinDays"].forEach(function(nm) {
        document.querySelectorAll('select[name="settings[' + nm + ']"], select[name="' + nm + '"], select[id*="' + nm + '"], input[name="settings[' + nm + ']"], input[name="' + nm + '"], input[id*="' + nm + '"]').forEach(function(inp) {
          if (inp._rcBoundsPreviewBound) return;
          inp._rcBoundsPreviewBound = true;
          inp.addEventListener("input", renderStatusAndTrendBoundariesUi);
          inp.addEventListener("change", renderStatusAndTrendBoundariesUi);
        });
      });
      renderStatusAndTrendBoundariesUi();

      var syncGraphingSectionBadge = function() {
        var rEl = document.querySelector('input[name="settings[historyRetentionDays]"], input[name="historyRetentionDays"], input[id*="historyRetentionDays"]');
        var sEl = document.querySelector('select[name="settings[graphSmoothing]"], select[name="graphSmoothing"], select[id*="graphSmoothing"]');
        var yEl = document.querySelector('select[name="settings[graphYScale]"], select[name="graphYScale"], select[id*="graphYScale"]');
        var v = (rEl && rEl.value !== "") ? Number(rEl.value) : Number(BOOT.historyRetentionDays || 365);
        var sm = sEl ? String(sEl.value || "smooth") : String(BOOT.graphSmoothing || "smooth");
        var ys = yEl ? String(yEl.value || "adjusted") : String(BOOT.graphYScale || "adjusted");
        var b = document.querySelector('details[data-sec-key="battery history and graphing"] > summary .rc-cfg-acc-badge');
        if (b && !isNaN(v)) b.textContent = formatRetentionConfigBadge(v) + " · " + formatSmoothingConfigBadge(sm) + " · " + formatYScaleConfigBadge(ys);
      };
      document.querySelectorAll('input[name="settings[historyRetentionDays]"], input[name="historyRetentionDays"], input[id*="historyRetentionDays"], select[name="settings[graphSmoothing]"], select[name="graphSmoothing"], select[id*="graphSmoothing"], select[name="settings[graphYScale]"], select[name="graphYScale"], select[id*="graphYScale"]').forEach(function(gIn) {
        if (gIn._rcRetBadgeBound) return;
        gIn._rcRetBadgeBound = true;
        gIn.addEventListener("input", syncGraphingSectionBadge);
        gIn.addEventListener("change", syncGraphingSectionBadge);
      });

      ["enableScheduledSummary", "summaryFrequency", "summaryHour", "enableImmediateCritical"].forEach(function(nm) {
        document.querySelectorAll('[name="settings[' + nm + ']"], [name="' + nm + '"], [id*="' + nm + '"]').forEach(function(ctrl) {
          if (ctrl._rcNotifBadgeBound) return;
          ctrl._rcNotifBadgeBound = true;
          ctrl.addEventListener("change", refreshNotificationsSectionBadges);
          ctrl.addEventListener("click", function() { setTimeout(refreshNotificationsSectionBadges, 10); });
        });
      });
      refreshNotificationsSectionBadges();

      mountModernDevicePicker("rcNotifyDevicePicker", "notificationDevices", "capability.notification", BOOT.notifyIds, "No Notification devices found on this hub.", "selected", false);
      mountModernDevicePicker("rcExcludedDevicePicker", "excludedBatteryDevices", "capability.battery", BOOT.excludedIds, "No Battery devices found on this hub.", "excluded", true);
      document.querySelectorAll('[name="settings[excludeDisabledDevices]"], [name="excludeDisabledDevices"], [id*="excludeDisabledDevices"]').forEach(function(ctrl) {
        if (ctrl._rcExclDisBound) return;
        ctrl._rcExclDisBound = true;
        ctrl.addEventListener("change", refreshExcludedSectionBadge);
        ctrl.addEventListener("click", function() { setTimeout(refreshExcludedSectionBadge, 10); });
      });
      refreshExcludedSectionBadge();
      mountAllNotificationTemplateBuilders();

      bindTestNotificationButton("sendTestSummaryBtn", "sendTestSummaryBtnWrap", "fa-paper-plane", "Send Test Summary", "/api/notify/test", "Summary sent!");
      bindTestNotificationButton("sendTestAlertBtn", "sendTestAlertBtnWrap", "fa-bell", "Send Test Critical Alert", "/api/notify/testAlert", "Critical alert sent!");
      syncTestNotificationButtonsState();

      var nativeRegen = null;
      document.querySelectorAll('.rc-config-section-card button, .rc-config-section-card input[type="button"], .rc-config-section-card input[type="submit"]').forEach(function(b) {
        if (b.id === "proxyRegenerateOAuthBtn" || b.id === "sendTestSummaryBtn" || b.id === "sendTestAlertBtn" || b.classList.contains("rc-tpl-chip") || b.classList.contains("rc-tpl-reset-btn") || b.closest(".capability")) return;
        var t = ((b.getAttribute("name") || "") + " " + (b.value || "") + " " + (b.textContent || "")).toLowerCase();
        if (t.indexOf("regeneratetokenbtn") !== -1 || t.indexOf("regenerate oauth token") !== -1) {
          nativeRegen = b;
          var cell = b.closest(".mdl-cell");
          if (cell && !cell.querySelector("#proxyRegenerateOAuthBtn")) {
            cell.classList.add("native-config-hidden");
            cell.style.setProperty("display", "none", "important");
            var grid = cell.closest(".mdl-grid");
            if (grid && !grid.querySelector("#proxyRegenerateOAuthBtn")) {
              grid.classList.add("native-config-hidden");
              grid.style.setProperty("display", "none", "important");
            }
          } else {
            b.classList.add("native-config-hidden");
            b.style.setProperty("display", "none", "important");
          }
        }
      });
      window._rcCfgNativeRegenBtn = nativeRegen;

      document.querySelectorAll('#btnNext, #Done, button[name*="_action_next"], input[name*="_action_next"]').forEach(function(doneBtn) {
        var lblSpan = doneBtn.querySelector ? doneBtn.querySelector(".p-button-label") : null;
        if (lblSpan && String(lblSpan.textContent || "").trim() === "Next") {
          lblSpan.textContent = "Done";
        } else if (!lblSpan && doneBtn.tagName === "BUTTON" && String(doneBtn.textContent || "").trim() === "Next") {
          doneBtn.textContent = "Done";
        } else if (doneBtn.tagName === "INPUT" && String(doneBtn.value || "").trim() === "Next") {
          doneBtn.value = "Done";
        }
      });

      var flushAllConfigStateBeforeSave = function() {
        if (Array.isArray(BOOT.notifyIds)) syncSettingIdsToHubitat("notificationDevices", BOOT.notifyIds);
        if (Array.isArray(BOOT.excludedIds)) syncSettingIdsToHubitat("excludedBatteryDevices", BOOT.excludedIds);
        document.querySelectorAll(".p-inputswitch").forEach(function(sw) {
          if (sw._pvSyncState) sw._pvSyncState();
        });
        if (typeof window._rcBatteryCfgFlushTpl === "function") window._rcBatteryCfgFlushTpl();
      };
      var cfgFormEl = document.getElementById("formApp") || document.querySelector("form");
      if (cfgFormEl && !cfgFormEl._rcCfgFlushBound) {
        cfgFormEl._rcCfgFlushBound = true;
        cfgFormEl.addEventListener("submit", flushAllConfigStateBeforeSave, true);
      }
      document.querySelectorAll('#btnNext, #Done, button[name*="_action"], input[name*="_action"]').forEach(function(actBtn) {
        if (actBtn.closest && actBtn.closest(".rc-config-section-card")) return;
        if (!actBtn._rcCfgFlushBound) {
          actBtn._rcCfgFlushBound = true;
          actBtn.addEventListener("click", flushAllConfigStateBeforeSave, true);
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

  function ensureConfigHostBackButton() {
    var bar = document.getElementById("divAppUISettings");
    var appIdStr = String((BOOT && BOOT.appId) || "").trim();
    if (!bar || !appIdStr || document.getElementById("rcBackToParentWrap")) return;
    var pUrl = "/installedapp/configure/" + encodeURIComponent(appIdStr) + "/mainPage";
    var ttl = "Back to Hub Battery Monitor";
    var w = document.createElement("div");
    w.id = "rcBackToParentWrap";
    w.className = "p-2";
    var a = document.createElement("a");
    a.id = "rcBackToParentLink";
    a.href = pUrl;
    a.title = ttl;
    a.setAttribute("aria-label", ttl);
    a.className = "no-underline";
    a.addEventListener("click", function(ev) {
      if (ev && (ev.ctrlKey || ev.metaKey || ev.shiftKey || ev.altKey || (ev.button != null && ev.button !== 0))) return;
      if (ev) { ev.preventDefault(); ev.stopPropagation(); }
      if (typeof window._rcBatteryCfgSpaCleanup === "function") window._rcBatteryCfgSpaCleanup();
      window.location.href = pUrl;
    });
    var ic = document.createElement("i");
    ic.className = "fa-regular fa-arrow-left text-2xl";
    a.appendChild(ic);
    w.appendChild(a);
    var tEl = document.getElementById("divAppUIAppTitle");
    if (tEl && tEl.parentElement === bar) bar.insertBefore(w, tEl.nextSibling);
    else {
      var fIc = bar.querySelector('a[href*="/installedapp/status/"], #divExpandAppUI, a[href*="/logs"]');
      var rW = fIc ? (fIc.parentElement === bar ? fIc : fIc.parentElement) : bar.firstChild;
      bar.insertBefore(w, rW);
    }
  }

  function initCfg() {
    var staleBackCfg = document.getElementById("rcBackToParentWrap");
    if (staleBackCfg && staleBackCfg.parentNode) staleBackCfg.parentNode.removeChild(staleBackCfg);
    ensureConfigHostBackButton();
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
      var cfgBk = document.getElementById("rcBackToParentWrap");
      if (cfgBk && cfgBk.parentNode) cfgBk.parentNode.removeChild(cfgBk);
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
    cfgLayoutTimer = setTimeout(function() { ensureConfigHostBackButton(); applyConfigLayout(); }, 180);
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
  if (typeof window._rcBatteryMonitorSpaCleanup === "function") {
    try { window._rcBatteryMonitorSpaCleanup(); } catch (eMainClean) {}
  }
  if (typeof window._rcBatteryCfgSpaCleanup === "function") {
    try { window._rcBatteryCfgSpaCleanup(); } catch (eCfgClean) {}
  }

  BOOT = BOOT || {};
  var snap = BOOT.initialData || {};
  var CHART_PALETTE = window.HBM_CHART_PALETTE;

  var cmpState = {
    data: snap,
    devices: Array.isArray(snap.devices) ? snap.devices : [],
    rooms: Array.isArray(snap.rooms) ? snap.rooms : [],
    deviceTypeCatalog: Array.isArray(snap.deviceTypeCatalog) ? snap.deviceTypeCatalog : [],
    colorById: {},
    selectedMap: {},
    rangeKey: "1y",
    curveMode: String(snap.graphSmoothing || "smooth"),
    yScaleMode: String(snap.graphYScale || "adjusted"),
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
    headerBuilt: false,
    isReloading: false,
    autoRefreshTimer: null,
    lastReloadMs: Date.now()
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
    cmpState.rangeKey = window.normalizeHbmRangeKey ? window.normalizeHbmRangeKey(cmpState.rangeKey) : "1y";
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
    return window.matchesHbmBatteryExpr(pctVal, rawExpr);
  }

  function matchesActivityFilter(row, actKey) {
    return window.matchesHbmActivityFilter(row, actKey, (cmpState.data && cmpState.data.generatedAt) || Date.now());
  }

  function matchesCmpFilters(row) {
    var f = cmpState.filters;
    var st = f.status;
    if (st === "attention" && !row.needsAttention) return false;
    if (st === "needs_battery" && !row.needsBattery) return false;
    if (st === "critical" && !row.isCritical) return false;
    if (st === "low" && !row.isLow) return false;
    if (st === "replaced" && !row.isRecentlyReplaced) return false;
    if (st === "stale" && !row.isStale) return false;
    if (st === "ok" && (row.needsAttention || row.isUnknown)) return false;

    var tf = f.trend;
    if (tf === "fast" && row.trendState !== "fast") return false;
    if (tf === "draining" && row.trendState !== "draining") return false;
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
      var hay = (String(row.name || "") + " #" + String(row.id || "") + " " + String(row.room || "") + " " + String(row.deviceType || "") + " " + String(row.statusLabel || "") + " " + String(row.driver || "")).toLowerCase();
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
      if (cmp === 0) {
        var ea2 = (a.estLifetimeDays !== null && a.estLifetimeDays !== undefined) ? Number(a.estLifetimeDays) : 999999;
        var eb2 = (b.estLifetimeDays !== null && b.estLifetimeDays !== undefined) ? Number(b.estLifetimeDays) : 999999;
        cmp = ea2 - eb2;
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
      { key: "battery", label: "Status", sortable: true, colCls: "hbm-col-battery" },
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

    // 2. Status combined filter (single PrimeVue dropdown with % expression box inside panel)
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
        '<input type="text" id="cmpSearchInput" class="p-inputtext p-component hbm-hdr-in" placeholder="Search..." value="" aria-label="Search device, room, type, driver">' +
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
        ariaLabel: "Filter by status or percentage",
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
          { value: "replaced", label: "Recently Replaced", shortLabel: "New", icon: "fa-arrows-rotate", iconCls: "is-ok" },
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
  function renderCombinedBatteryPill(r) {
    return window.renderHbmCombinedBatteryPill(r, (cmpState.data && cmpState.data.replacementBadgeDays !== undefined) ? cmpState.data.replacementBadgeDays : 3);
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
    var hasCmpCompound = filtered.some(function(r) { var sl = String(r.statusLabel || ""); return sl.indexOf("·") !== -1 || sl.length > 8; });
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
        ? window.renderHbmTrendCellHtml(r, cmpState.trendUnit, (cmpState.data && cmpState.data.criticalThresholdPct) || 10, (cmpState.data && cmpState.data.drainingRatePerWeek) || 0.25, (cmpState.data && cmpState.data.collectingMinDays) || 3)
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
      tdAct.innerHTML = '<span class="white-space-nowrap' + (actCls ? (" " + actCls) : "") + '"' + exactTip + '>' + esc(r.lastActivityRel || "No activity") + '</span>';
      tr.appendChild(tdAct);

      tbody.appendChild(tr);
    });
  }
''' + "\n" + '''
  var ensureChartJsLoaded = window.ensureHbmChartJsLoaded;
  var isDarkUiTheme = window.isHbmDarkUiTheme;
  var formatFullTs = window.formatHbmFullTs;
  var formatAxisTs = window.formatHbmAxisTs;
  var sliceSeriesToWindow = window.sliceHbmSeriesToWindow;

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

  function resolveRangeWindowSeconds(rangeKey, retDays) {
    return window.resolveHbmRangeSeconds ? window.resolveHbmRangeSeconds(rangeKey, retDays) : (Math.max(1, Number(retDays || 365)) * 86400);
  }

  function renderSvgFallback(boxEl, datasets, minSec, maxSec, lowThr, critThr, swapsArg, yScaleArg) {
    window.renderHbmSvgFallbackChart(boxEl, datasets, minSec, maxSec, lowThr, critThr, 960, 440, swapsArg, yScaleArg);
  }

  function updateCmpParamUrlFields() {
    var ids = alphaSorted.filter(function(r) { return Boolean(cmpState.selectedMap[String(r.id)]); }).map(function(r) { return String(r.id); });
    var curMode = String((cmpState.historyCache && cmpState.historyCache.graphSmoothing) || (cmpState.data && cmpState.data.graphSmoothing) || cmpState.curveMode || "smooth");
    var curYScale = String((cmpState.historyCache && cmpState.historyCache.graphYScale) || (cmpState.data && cmpState.data.graphYScale) || cmpState.yScaleMode || "adjusted");
    var urls = window.buildHbmParameterizedGraphUrls(BOOT, ids, cmpState.rangeKey || "1y", curMode, curYScale);
    var svgIn = el("cmpSvgParamUrl"), fsIn = el("cmpFsParamUrl");
    if (svgIn) svgIn.value = urls.svgUrl;
    if (fsIn) fsIn.value = urls.fullscreenUrl;
  }

  function renderCompareGraph() {
    var payload = cmpState.historyCache;
    var rangeWrap = el("hbmCompareRangeWrap");
    var trendBox = el("hbmCompareLatestTrend");
    var cv = el("hbmCompareCanvas");
    var fb = el("hbmCompareFallbackBox");
    if (!cv || !fb) return;

    cmpState.rangeKey = window.normalizeHbmRangeKey ? window.normalizeHbmRangeKey(cmpState.rangeKey) : "1y";
    if (rangeWrap && window.mountOrSyncHbmRangeDropdown) {
      window.mountOrSyncHbmRangeDropdown(rangeWrap, "hbmCompareRangeSelect", cmpState.rangeKey, function(nextKey) {
        cmpState.rangeKey = nextKey;
        persistCompareSelectionState();
        renderCompareGraph();
      });
    }

    var activeRows = alphaSorted.filter(function(r) { return Boolean(cmpState.selectedMap[String(r.id)]); });
    var critThrEarly = Number((payload && payload.criticalThresholdPct) || (cmpState.data && cmpState.data.criticalThresholdPct) || 10);
    if (trendBox && window.renderHbmGraphLatestTrendHtml) {
      trendBox.innerHTML = window.renderHbmGraphLatestTrendHtml(
        activeRows,
        cmpState.trendUnit,
        critThrEarly,
        (cmpState.data && cmpState.data.drainingRatePerWeek) || 0.25,
        (cmpState.data && cmpState.data.fastDrainRatePerWeek) || 2.0,
        (cmpState.data && cmpState.data.collectingMinDays) || 3
      );
    }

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
    var swapsMap = payload.swaps || {};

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
    var activeCmpYScale = String(payload.graphYScale || (cmpState.data && cmpState.data.graphYScale) || cmpState.yScaleMode || "adjusted");
    cmpState.yScaleMode = activeCmpYScale;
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

    var cmpSwapsByDev = {};
    activeRows.forEach(function(r) {
      cmpSwapsByDev[String(r.id)] = window.getHbmDeviceSwapsInWindow ? window.getHbmDeviceSwapsInWindow(r, swapsMap, effectiveMinSec, nowSec) : [];
    });
    var singleCmpSwaps = (activeRows.length === 1) ? (cmpSwapsByDev[String(activeRows[0].id)] || []) : [];

    if (typeof window.Chart !== "function") {
      cv.style.display = "none";
      fb.style.display = "block";
      renderSvgFallback(fb, datasets, effectiveMinSec, nowSec, lowThr, critThr, singleCmpSwaps, activeCmpYScale);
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
            ctx.font = "600 11px Roboto, Helvetica, Arial, sans-serif";
            ctx.fillText(spec[2], area.left + 6, Math.max(area.top + 12, py - 4));
          }
        });
        if (window.drawHbmSwapAnnotations && singleCmpSwaps.length > 0 && chart.scales && chart.scales.x) {
          window.drawHbmSwapAnnotations(ctx, chart.scales.x, area, singleCmpSwaps, dark);
        }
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

    var cmpYBounds = window.computeHbmYAxisBounds ? window.computeHbmYAxisBounds(datasets, activeCmpYScale) : { min: 0, max: 100, stepSize: 20 };
    if (window.applyHbmChartFontDefaults) window.applyHbmChartFontDefaults();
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
            min: cmpYBounds.min,
            max: cmpYBounds.max,
            grid: { color: gridCol },
            ticks: {
              color: tickCol,
              stepSize: cmpYBounds.stepSize,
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
              },
              afterBody: function(items) {
                if (!items || items.length === 0 || !window.findHbmSwapNearPoint) return [];
                var notes = [];
                items.forEach(function(it) {
                  var ds = it.dataset || {};
                  var devSwaps = cmpSwapsByDev[String(ds.devId || "")] || [];
                  var hit = (it.parsed && devSwaps.length > 0) ? window.findHbmSwapNearPoint(devSwaps, it.parsed.x) : null;
                  if (hit) notes.push((activeRows.length > 1 && ds.shortName ? (ds.shortName + " replaced: ") : "Battery replaced: ") + hit.fromPct + "% -> " + hit.toPct + "%");
                });
                return notes;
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

  function isCmpAutoRefreshDeferred() {
    if (document.hidden) return true;
    if (document.querySelector(".p-dropdown.p-overlay-open")) return true;
    var ae = document.activeElement;
    if (ae && (ae.tagName === "INPUT" || ae.tagName === "SELECT" || ae.tagName === "TEXTAREA")) {
      var root = document.getElementById("hbmCompareRoot");
      if (root && root.contains(ae)) return true;
    }
    return false;
  }

  function reloadCompareData() {
    if (cmpState.isReloading || !BOOT.accessToken) return Promise.resolve(false);
    cmpState.isReloading = true;
    var prevKnown = {};
    cmpState.devices.forEach(function(d) { prevKnown[String(d.id)] = true; });
    return Promise.all([
      fetch(apiUrl("/api/bootstrap"), { credentials: "same-origin", cache: "no-store" }).then(function(r) { return isHubSessionRespValid(r, true) ? r.json() : null; }),
      fetch(apiUrl("/api/history"), { credentials: "same-origin", cache: "no-store" }).then(function(r) { return isHubSessionRespValid(r, true) ? r.json() : null; })
    ]).then(function(res) {
      cmpState.isReloading = false;
      var bootData = res[0], histData = res[1];
      if (bootData && bootData.ok) {
        cmpState.data = bootData;
        if (bootData.trendRateUnit) cmpState.trendUnit = String(bootData.trendRateUnit);
        cmpState.devices = Array.isArray(bootData.devices) ? bootData.devices : cmpState.devices;
        cmpState.rooms = Array.isArray(bootData.rooms) ? bootData.rooms : cmpState.rooms;
        cmpState.deviceTypeCatalog = Array.isArray(bootData.deviceTypeCatalog) ? bootData.deviceTypeCatalog : cmpState.deviceTypeCatalog;
        alphaSorted = cmpState.devices.slice().sort(function(a, b) { return natCmp(a.name, b.name); });
        alphaSorted.forEach(function(d, idx) {
          var idStr = String(d.id);
          cmpState.colorById[idStr] = CHART_PALETTE[idx % CHART_PALETTE.length];
          if (!prevKnown[idStr]) cmpState.selectedMap[idStr] = true;
        });
      }
      if (histData && histData.ok) {
        cmpState.historyCache = histData;
      }
      cmpState.lastReloadMs = Date.now();
      if (!document.getElementById("hbmCompareRoot")) return false;
      syncCmpDropdownOptions();
      renderCmpTable();
      renderCompareGraph();
      return true;
    }).catch(function(err) {
      cmpState.isReloading = false;
      if (typeof console !== "undefined" && console.warn) console.warn("[Hub Battery Monitor] Compare reload failed:", err);
      return false;
    });
  }

  cmpState.autoRefreshTimer = setInterval(function() {
    if (!document.getElementById("hbmCompareRoot")) {
      if (typeof window._rcBatteryCompareSpaCleanup === "function") window._rcBatteryCompareSpaCleanup();
      return;
    }
    if (isCmpAutoRefreshDeferred()) return;
    reloadCompareData();
  }, 60000);

  if (window._hbmCmpVisHandler) {
    document.removeEventListener("visibilitychange", window._hbmCmpVisHandler);
    window._hbmCmpVisHandler = null;
  }
  window._hbmCmpVisHandler = function() {
    if (!document.hidden && (Date.now() - Number(cmpState.lastReloadMs || 0)) >= 58000 && !isCmpAutoRefreshDeferred()) {
      reloadCompareData();
    }
  };
  document.addEventListener("visibilitychange", window._hbmCmpVisHandler);

  window._rcBatteryCompareSpaCleanup = function() {
    try { cmpSpaObs.disconnect(); } catch (e0) {}
    if (cmpState.autoRefreshTimer) {
      clearInterval(cmpState.autoRefreshTimer);
      cmpState.autoRefreshTimer = null;
    }
    if (window._hbmCmpVisHandler) {
      document.removeEventListener("visibilitychange", window._hbmCmpVisHandler);
      window._hbmCmpVisHandler = null;
    }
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
  var CHART_PALETTE = window.HBM_CHART_PALETTE;

  var embState = {
    devices: Array.isArray(snap.devices) ? snap.devices : [],
    deviceIds: Array.isArray(spec.deviceIds) ? spec.deviceIds.map(String) : [],
    rangeKey: window.normalizeHbmRangeKey ? window.normalizeHbmRangeKey(spec.rangeKey || "1y", true) : "1y",
    curveMode: String(spec.curve || snap.graphSmoothing || "smooth"),
    yScaleMode: String(spec.yScale || snap.graphYScale || "adjusted"),
    trendUnit: String(snap.trendRateUnit || "week"),
    showThresholds: (spec.showThresholds !== false),
    showTitle: (spec.showTitle !== false),
    hiddenIds: {},
    historyCache: null,
    chartInstance: null,
    hoverX: null,
    pollTimer: null,
    lastReloadMs: Date.now()
  };

  function esc(s) { return escapeHtml(s); }
  function el(id) { return document.getElementById(id); }

  function apiUrl(path) {
    var base = String(BOOT.apiBase || ("/apps/api/" + BOOT.appId));
    var sep = path.indexOf("?") >= 0 ? "&" : "?";
    return base + path + sep + "access_token=" + encodeURIComponent(String(BOOT.accessToken || ""));
  }

  var ensureChartJsLoaded = window.ensureHbmChartJsLoaded;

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

  var formatFullTs = window.formatHbmFullTs;
  var formatAxisTs = window.formatHbmAxisTs;
  var slicePts = window.sliceHbmSeriesToWindow;
  function resolveWindowSec(rangeKey, retDays) {
    return window.resolveHbmRangeSeconds ? window.resolveHbmRangeSeconds(rangeKey, retDays) : (Math.max(1, Number(retDays || 365)) * 86400);
  }

  function renderEmbed() {
    var payload = embState.historyCache;
    var hdr = el("hbmEmbedHeader"), titleBox = el("hbmEmbedTitle"), rangeWrap = el("hbmEmbedRangeWrap"), trendBox = el("hbmEmbedLatestTrend"), legBox = el("hbmEmbedLegend");
    var cv = el("hbmEmbedCanvas"), fb = el("hbmEmbedFallback");
    if (!cv || !fb) return;

    if (hdr) hdr.style.display = embState.showTitle ? "flex" : "none";

    embState.rangeKey = window.normalizeHbmRangeKey ? window.normalizeHbmRangeKey(embState.rangeKey, true) : "1y";
    if (rangeWrap && window.mountOrSyncHbmRangeDropdown) {
      window.mountOrSyncHbmRangeDropdown(rangeWrap, "hbmEmbedRangeSelect", embState.rangeKey, function(nextKey) {
        embState.rangeKey = nextKey;
        var reqD = resolveQueryDaysForEmbedRange(embState.rangeKey);
        if (Number(embState.historyLoadedDays || 0) < reqD) {
          fetchHistory(true).then(function() { renderEmbed(); });
        } else {
          renderEmbed();
        }
      }, true);
    }

    var targetRows = embState.deviceIds.length > 0
      ? embState.devices.filter(function(d) { return embState.deviceIds.indexOf(String(d.id)) !== -1; })
      : embState.devices.slice();
    if (targetRows.length === 0) targetRows = embState.devices.slice();
    var visibleTargetRows = targetRows.filter(function(r) { return !embState.hiddenIds[String(r.id)]; });

    if (titleBox) {
      if (targetRows.length === 1) {
        var r0 = targetRows[0];
        titleBox.innerHTML = '<i class="fa-regular fa-chart-line text-primary"></i><span class="font-bold text-base">' + esc(r0.name) + '</span>';
      } else {
        titleBox.innerHTML = '<i class="fa-regular fa-chart-line text-primary"></i><span class="font-bold text-base">Battery History Comparison</span>';
      }
    }

    var critThrEarly = Number((payload && payload.criticalThresholdPct) || snap.criticalThresholdPct || 10);
    if (trendBox && window.renderHbmGraphLatestTrendHtml) {
      trendBox.innerHTML = window.renderHbmGraphLatestTrendHtml(
        visibleTargetRows.length > 0 ? visibleTargetRows : targetRows,
        embState.trendUnit,
        critThrEarly,
        Number((payload && payload.drainingRatePerWeek) || snap.drainingRatePerWeek || 0.25),
        Number((payload && payload.fastDrainRatePerWeek) || snap.fastDrainRatePerWeek || 2.0),
        Number((payload && payload.collectingMinDays) || snap.collectingMinDays || 3)
      );
    }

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
    var swapsMap = payload.swaps || {};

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

    var embSwapsByDev = {};
    targetRows.forEach(function(r) {
      embSwapsByDev[String(r.id)] = window.getHbmDeviceSwapsInWindow ? window.getHbmDeviceSwapsInWindow(r, swapsMap, effMinSec, nowSec) : [];
    });
    var singleEmbSwaps = (visibleTargetRows.length === 1) ? (embSwapsByDev[String(visibleTargetRows[0].id)] || []) : [];

    var embDsById = {};
    datasets.forEach(function(ds) { embDsById[String(ds.devId)] = ds; });
    var embFc = (visibleTargetRows.length === 1 && window.buildHbmForecastDatasets)
      ? window.buildHbmForecastDatasets(visibleTargetRows, embDsById, effMinSec, nowSec, critThr, dark)
      : { maxXSec: nowSec, forecasts: [] };
    var maxEmbXSec = embFc.maxXSec || nowSec;
    spanSec = Math.max(3600, maxEmbXSec - effMinSec);
    var allEmbDatasets = datasets.concat(embFc.forecasts || []);
    var embYScale = String(spec.yScale || (payload && payload.graphYScale) || snap.graphYScale || embState.yScaleMode || "adjusted");
    embState.yScaleMode = embYScale;
    var embYBounds = window.computeHbmYAxisBounds ? window.computeHbmYAxisBounds(allEmbDatasets, embYScale) : { min: 0, max: 100, stepSize: 20 };

    var thrPlugin = {
      id: "hbmEmbThr",
      afterDraw: function(chart) {
        var yScale = chart.scales && chart.scales.y, xScale = chart.scales && chart.scales.x, area = chart.chartArea;
        if (!yScale || !area) return;
        var ctx = chart.ctx;
        ctx.save();
        var nowBox = null;
        if (maxEmbXSec > nowSec && xScale) {
          var nowPx = xScale.getPixelForValue(nowSec);
          if (nowPx > area.left + 12 && nowPx < area.right - 8) {
            ctx.beginPath(); ctx.setLineDash([3, 3]); ctx.strokeStyle = dark ? "rgba(255,255,255,0.28)" : "rgba(0,0,0,0.22)";
            ctx.moveTo(nowPx, area.top); ctx.lineTo(nowPx, area.bottom); ctx.stroke(); ctx.setLineDash([]);
            ctx.fillStyle = tickCol; ctx.font = "500 11px Roboto, Helvetica, Arial, sans-serif";
            var nowW = ctx.measureText("Now").width;
            var nowX = Math.max(area.left + 4, nowPx - nowW - 4);
            ctx.fillText("Now", nowX, area.top + 12);
            nowBox = [nowX - 2, nowX + nowW + 2];
          }
        }
        if (embState.showThresholds) {
          [[lowThr, "#d97706", "Low " + lowThr + "%"], [critThr, "#dc2626", "Critical " + critThr + "%"]].forEach(function(s) {
            var py = yScale.getPixelForValue(s[0]);
            if (py >= area.top && py <= area.bottom) {
              ctx.beginPath(); ctx.setLineDash([5, 4]); ctx.strokeStyle = s[1]; ctx.lineWidth = 1.25;
              ctx.moveTo(area.left, py); ctx.lineTo(area.right, py); ctx.stroke(); ctx.setLineDash([]);
              ctx.fillStyle = s[1]; ctx.font = "600 11px Roboto, Helvetica, Arial, sans-serif";
              ctx.fillText(s[2], area.left + 6, Math.max(area.top + 12, py - 4));
            }
          });
        }
        if (window.drawHbmSwapAnnotations && singleEmbSwaps.length > 0 && xScale) {
          window.drawHbmSwapAnnotations(ctx, xScale, area, singleEmbSwaps, dark, nowBox);
        }
        if (embState.hoverX !== null && embState.hoverX >= area.left && embState.hoverX <= area.right) {
          ctx.beginPath(); ctx.setLineDash([3, 3]); ctx.strokeStyle = dark ? "rgba(255,255,255,0.28)" : "rgba(0,0,0,0.22)";
          ctx.moveTo(embState.hoverX, area.top); ctx.lineTo(embState.hoverX, area.bottom); ctx.stroke();
        }
        ctx.restore();
      }
    };

    if (window.applyHbmChartFontDefaults) window.applyHbmChartFontDefaults();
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
          y: { min: embYBounds.min, max: embYBounds.max, grid: { color: gridCol }, ticks: { color: tickCol, stepSize: embYBounds.stepSize, callback: function(v) { return v + "%"; } } }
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
              },
              afterBody: function(items) {
                if (!items || items.length === 0 || !window.findHbmSwapNearPoint) return [];
                var notes = [];
                items.forEach(function(it) {
                  var ds = it.dataset || {};
                  if (ds.isForecast) return;
                  var devSwaps = embSwapsByDev[String(ds.devId || "")] || [];
                  var hit = (it.parsed && devSwaps.length > 0) ? window.findHbmSwapNearPoint(devSwaps, it.parsed.x) : null;
                  if (hit) notes.push((visibleTargetRows.length > 1 && ds.shortName ? (ds.shortName + " replaced: ") : "Battery replaced: ") + hit.fromPct + "% -> " + hit.toPct + "%");
                });
                return notes;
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

  function pollEmbedLive() {
    if (document.hidden || document.querySelector(".p-dropdown.p-overlay-open")) return;
    Promise.all([
      fetch(apiUrl("/api/bootstrap"), { credentials: "same-origin", cache: "no-store" }).then(function(r) { return (r && r.ok && (!r.redirected || !r.url || r.url.indexOf("/login") === -1)) ? r.json() : null; }).catch(function() { return null; }),
      fetchHistory(true)
    ]).then(function(res) {
      var bootD = res[0], histD = res[1];
      if (bootD && bootD.ok) {
        snap = bootD;
        if (Array.isArray(bootD.devices)) embState.devices = bootD.devices;
        if (bootD.trendRateUnit) embState.trendUnit = String(bootD.trendRateUnit);
      }
      embState.lastReloadMs = Date.now();
      if ((bootD && bootD.ok) || (histD && histD.ok)) renderEmbed();
    });
  }

  embState.pollTimer = setInterval(function() {
    if (!document.getElementById("chartsContainer")) {
      if (embState.pollTimer) { clearInterval(embState.pollTimer); embState.pollTimer = null; }
      return;
    }
    pollEmbedLive();
  }, 60000);
  var embVisFn = function() {
    if (!document.hidden && (Date.now() - Number(embState.lastReloadMs || 0)) >= 58000) pollEmbedLive();
  };
  document.addEventListener("visibilitychange", embVisFn);
  var cleanupFn = function() {
    window.removeEventListener("pagehide", cleanupFn);
    window.removeEventListener("beforeunload", cleanupFn);
    document.removeEventListener("visibilitychange", embVisFn);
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
