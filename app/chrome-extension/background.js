const DEFAULT_STATE = {
  dayKey: todayKey(),
  deviceId: "chrome-desktop",
  weekdayLimitSeconds: 15 * 60,
  weekendLimitEnabled: false,
  weekendLimitSeconds: 30 * 60,
  quotaLockUntilMs: 0,
  quotaLockBundled: true,
  curfewEnabled: false,
  curfewStartMinutes: 23 * 60 + 30,
  curfewEndMinutes: 7 * 60,
  extendFrictionEnabled: false,
  customWallMessage: "",
  usedSeconds: 0,
  bonusSeconds: 0,
  extendCount: 0,
  usedByTarget: {},
  enabledTargets: ["yt_shorts", "ig_reels", "tiktok", "xhs", "douyin"],
  customDomains: [],
  tone: "tease",
  lang: "zh-HK",
  showHud: true,
  hudPos: { x: 24, y: 80 },
  history: []
};

const MAX_BONUS_SECONDS = 30 * 60;

function todayKey() {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

function isWeekend() {
  const dow = new Date().getDay();
  return dow === 0 || dow === 6;
}

function activeBaseLimitSeconds(s) {
  return s.weekendLimitEnabled && isWeekend() ? s.weekendLimitSeconds : s.weekdayLimitSeconds;
}

function allowanceSeconds(s) {
  return activeBaseLimitSeconds(s) + Math.min(s.bonusSeconds || 0, MAX_BONUS_SECONDS);
}

function isCurfewActive(s) {
  if (!s.curfewEnabled) return false;
  const now = new Date();
  const cur = now.getHours() * 60 + now.getMinutes();
  const st = s.curfewStartMinutes;
  const en = s.curfewEndMinutes;
  if (st === en) return false;
  return st > en ? (cur >= st || cur < en) : (cur >= st && cur < en);
}

function isBlocking(s) {
  const rem = Math.max(0, allowanceSeconds(s) - (s.usedSeconds || 0));
  return rem <= 0 || isCurfewActive(s);
}

async function loadState() {
  const res = await chrome.storage.local.get("mizaailuk_state");
  let s = Object.assign({}, DEFAULT_STATE, res.mizaailuk_state || {});
  const now = Date.now();
  if (s.quotaLockUntilMs > 0 && now >= s.quotaLockUntilMs) {
    s.quotaLockUntilMs = 0;
  }
  const today = todayKey();
  if (s.dayKey !== today) {
    const archived = {
      dayKey: s.dayKey,
      usedSeconds: s.usedSeconds || 0,
      limitSeconds: activeBaseLimitSeconds(s),
      bonusSeconds: s.bonusSeconds || 0,
      extendCount: s.extendCount || 0
    };
    s.history = [...(s.history || []).filter(h => h.dayKey !== s.dayKey), archived].slice(-730);
    s.dayKey = today;
    s.usedSeconds = 0;
    s.bonusSeconds = 0;
    s.extendCount = 0;
    s.usedByTarget = {};
    await saveState(s);
  }
  return s;
}

async function saveState(s) {
  s.bonusSeconds = Math.max(0, Math.min(s.bonusSeconds || 0, MAX_BONUS_SECONDS));
  await chrome.storage.local.set({ mizaailuk_state: s });
  return s;
}

function classifyUrl(rawUrl, state) {
  if (!rawUrl) return null;
  let u;
  try {
    u = new URL(rawUrl);
  } catch {
    return null;
  }
  const host = u.hostname.toLowerCase();
  const path = u.pathname.toLowerCase();

  // Never block standard YouTube long-video watch pages
  if (host.includes("youtube.com") && path.startsWith("/watch")) {
    return null;
  }

  for (const dom of (state.customDomains || [])) {
    const token = dom.trim().toLowerCase();
    if (!token) continue;
    if (token === "facebook" || token === "fb") {
      if (host.includes("facebook.com") && (path.includes("/reel") || path.includes("/watch"))) {
        return "custom:facebook";
      }
    } else if (host.includes(token)) {
      return `custom:${token}`;
    }
  }

  if (host.includes("youtube.com") && path.startsWith("/shorts")) {
    return state.enabledTargets.includes("yt_shorts") ? "yt_shorts" : null;
  }
  if (host.includes("instagram.com") && (path.startsWith("/reels") || path.startsWith("/reel/"))) {
    return state.enabledTargets.includes("ig_reels") ? "ig_reels" : null;
  }
  if (host.includes("tiktok.com")) {
    return state.enabledTargets.includes("tiktok") ? "tiktok" : null;
  }
  if (host.includes("xiaohongshu.com")) {
    return state.enabledTargets.includes("xhs") ? "xhs" : null;
  }
  if (host.includes("douyin.com")) {
    return state.enabledTargets.includes("douyin") ? "douyin" : null;
  }
  return null;
}

async function broadcastToAllShortTabs(state) {
  const tabs = await chrome.tabs.query({});
  for (const tab of tabs) {
    if (!tab.id || !tab.url) continue;
    const target = classifyUrl(tab.url, state);
    if (target) {
      chrome.tabs.sendMessage(tab.id, {
        type: "MIZAAILUK_STATE",
        state,
        target,
        blocking: isBlocking(state),
        remainingSeconds: Math.max(0, allowanceSeconds(state) - state.usedSeconds)
      }).catch(() => {});
    }
  }
}

// Tick every 1 second when active tab is on a short-video URL
setInterval(async () => {
  const [activeTab] = await chrome.tabs.query({ active: true, lastFocusedWindow: true });
  if (!activeTab || !activeTab.url) return;
  const s = await loadState();
  const target = classifyUrl(activeTab.url, s);
  if (!target) return;

  if (!isBlocking(s)) {
    s.usedSeconds = (s.usedSeconds || 0) + 1;
    s.usedByTarget = s.usedByTarget || {};
    s.usedByTarget[target] = (s.usedByTarget[target] || 0) + 1;
    await saveState(s);
  }
  await broadcastToAllShortTabs(s);
}, 1000);

// Prevent opening new tabs/windows to bypass active block
chrome.tabs.onUpdated.addListener(async (tabId, changeInfo, tab) => {
  if (changeInfo.url || changeInfo.status === "complete") {
    const s = await loadState();
    const target = classifyUrl(tab.url, s);
    if (target) {
      chrome.tabs.sendMessage(tabId, {
        type: "MIZAAILUK_STATE",
        state: s,
        target,
        blocking: isBlocking(s),
        remainingSeconds: Math.max(0, allowanceSeconds(s) - s.usedSeconds)
      }).catch(() => {});
    }
  }
});

chrome.runtime.onMessage.addListener((msg, _sender, sendResponse) => {
  (async () => {
    const s = await loadState();
    if (msg.type === "GET_STATE") {
      sendResponse({
        state: s,
        blocking: isBlocking(s),
        remainingSeconds: Math.max(0, allowanceSeconds(s) - s.usedSeconds),
        allowanceSeconds: allowanceSeconds(s)
      });
      return;
    }
    if (msg.type === "EXTEND_MINUTES") {
      const capRem = Math.max(0, MAX_BONUS_SECONDS - (s.bonusSeconds || 0));
      const reqSec = Math.min(Math.max(1, msg.minutes || 5), 10) * 60;
      const applied = Math.min(reqSec, capRem);
      if (applied > 0) {
        s.bonusSeconds = (s.bonusSeconds || 0) + applied;
        s.extendCount = (s.extendCount || 0) + 1;
        await saveState(s);
        await broadcastToAllShortTabs(s);
      }
      sendResponse({ state: s, addedMinutes: Math.round(applied / 60) });
      return;
    }
    if (msg.type === "SAVE_STATE") {
      const next = await saveState(Object.assign({}, s, msg.patch || {}));
      await broadcastToAllShortTabs(next);
      sendResponse({ state: next });
      return;
    }
    if (msg.type === "OPEN_OPTIONS") {
      chrome.runtime.openOptionsPage();
      sendResponse({ ok: true });
      return;
    }
    if (msg.type === "EXPORT_JSON") {
      const payload = {
        schemaVersion: 1,
        dayKey: s.dayKey,
        updatedAt: Date.now(),
        devices: {
          [s.deviceId]: {
            label: "Chrome Desktop",
            usedSeconds: s.usedSeconds,
            bonusSeconds: s.bonusSeconds,
            extendCount: s.extendCount,
            updatedAt: Date.now()
          }
        }
      };
      sendResponse({ json: JSON.stringify(payload, null, 2) });
      return;
    }
    if (msg.type === "MERGE_JSON") {
      try {
        const obj = JSON.parse(msg.rawJson);
        if (obj.dayKey !== s.dayKey || !obj.devices) {
          sendResponse({ ok: false });
          return;
        }
        let maxUsed = s.usedSeconds;
        let maxBonus = s.bonusSeconds;
        let maxExt = s.extendCount;
        for (const [id, d] of Object.entries(obj.devices)) {
          if (id === s.deviceId) continue;
          maxUsed = Math.max(maxUsed, d.usedSeconds || 0);
          maxBonus = Math.max(maxBonus, Math.min(d.bonusSeconds || 0, MAX_BONUS_SECONDS));
          maxExt = Math.max(maxExt, d.extendCount || 0);
        }
        const next = await saveState(Object.assign({}, s, {
          usedSeconds: maxUsed,
          bonusSeconds: maxBonus,
          extendCount: maxExt
        }));
        await broadcastToAllShortTabs(next);
        sendResponse({ ok: true, state: next });
      } catch {
        sendResponse({ ok: false });
      }
      return;
    }
  })();
  return true;
});
