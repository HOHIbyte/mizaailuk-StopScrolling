const SURRENDER_PHRASE = "我認輸，我今日真係忍唔住要碌短片";
let currentState = null;

function load() {
  chrome.runtime.sendMessage({ type: "GET_STATE" }, (res) => {
    if (!res) return;
    currentState = res.state;
    const locked = (currentState.quotaLockUntilMs || 0) > Date.now();
    document.getElementById("weekdayMin").value = Math.round((currentState.weekdayLimitSeconds || 900) / 60);
    document.getElementById("weekendEnabled").checked = !!currentState.weekendLimitEnabled;
    document.getElementById("weekendMin").value = Math.round((currentState.weekendLimitSeconds || 1800) / 60);
    document.getElementById("curfewEnabled").checked = !!currentState.curfewEnabled;
    document.getElementById("showHud").checked = currentState.showHud !== false;
    document.getElementById("customWall").value = currentState.customWallMessage || "";

    document.getElementById("lockStatus").textContent = locked
      ? "🔒 鎖緊中：只准調低上限，解鎖要認輸。"
      : "目前未上鎖";
    document.getElementById("lockControls").style.display = locked ? "none" : "block";
    document.getElementById("unlockControls").style.display = locked ? "block" : "none";
  });
}

document.getElementById("saveBtn").onclick = () => {
  const locked = (currentState.quotaLockUntilMs || 0) > Date.now();
  let wDay = Math.max(1, Math.min(120, Number(document.getElementById("weekdayMin").value) || 15));
  let wEnd = Math.max(1, Math.min(180, Number(document.getElementById("weekendMin").value) || 30));
  if (locked) {
    wDay = Math.min(wDay, Math.round(currentState.weekdayLimitSeconds / 60));
    wEnd = Math.min(wEnd, Math.round(currentState.weekendLimitSeconds / 60));
  }
  chrome.runtime.sendMessage({
    type: "SAVE_STATE",
    patch: {
      weekdayLimitSeconds: wDay * 60,
      weekendLimitEnabled: document.getElementById("weekendEnabled").checked,
      weekendLimitSeconds: wEnd * 60,
      curfewEnabled: locked && currentState.curfewEnabled ? true : document.getElementById("curfewEnabled").checked,
      showHud: document.getElementById("showHud").checked,
      customWallMessage: document.getElementById("customWall").value.trim().slice(0, 60)
    }
  }, () => {
    document.getElementById("saveStatus").textContent = "改好晒，儲存咗。";
    load();
  });
};

function lockDays(days) {
  chrome.runtime.sendMessage({
    type: "SAVE_STATE",
    patch: { quotaLockUntilMs: Date.now() + days * 24 * 3600 * 1000 }
  }, () => load());
}

document.getElementById("lock1").onclick = () => lockDays(1);
document.getElementById("lock7").onclick = () => lockDays(7);
document.getElementById("lockForever").onclick = () => lockDays(3650);

document.getElementById("unlockBtn").onclick = () => {
  const val = document.getElementById("surrenderInput").value.trim();
  if (val !== SURRENDER_PHRASE) {
    alert("未打啱成句認輸字句，再打多次。");
    return;
  }
  chrome.runtime.sendMessage({
    type: "SAVE_STATE",
    patch: { quotaLockUntilMs: 0 }
  }, () => {
    document.getElementById("surrenderInput").value = "";
    load();
  });
};

document.getElementById("exportBtn").onclick = () => {
  chrome.runtime.sendMessage({ type: "EXPORT_JSON" }, (res) => {
    if (res && res.json) document.getElementById("syncBox").value = res.json;
  });
};

document.getElementById("mergeBtn").onclick = () => {
  const rawJson = document.getElementById("syncBox").value.trim();
  if (!rawJson) return;
  chrome.runtime.sendMessage({ type: "MERGE_JSON", rawJson }, (res) => {
    document.getElementById("syncStatus").textContent = res && res.ok ? "合併咗。" : "JSON 格式唔啱或者唔係今日紀錄。";
    load();
  });
};

load();
