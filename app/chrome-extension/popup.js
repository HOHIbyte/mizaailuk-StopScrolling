function refresh() {
  chrome.runtime.sendMessage({ type: "GET_STATE" }, (res) => {
    if (!res) return;
    const s = res.state;
    const usedMin = Math.round((s.usedSeconds || 0) / 60);
    const allowMin = Math.round((res.allowanceSeconds || 900) / 60);
    const bonusMin = Math.round((s.bonusSeconds || 0) / 60);
    document.getElementById("dayLine").textContent = `v1.6.1 · ${s.dayKey} · 由 HOHI 整`;
    document.getElementById("quotaLine").textContent = `已用 ${usedMin} 分鐘 / 今日額度 ${allowMin} 分鐘`;
    document.getElementById("bonusLine").textContent = `已加 ${bonusMin}/30 分鐘`;
    const pct = allowMin > 0 ? Math.min(100, Math.round((usedMin / allowMin) * 100)) : 0;
    document.getElementById("barFill").style.width = `${pct}%`;

    const capReached = (s.bonusSeconds || 0) >= 30 * 60;
    document.getElementById("add5").disabled = capReached;
    document.getElementById("add10").disabled = capReached;
  });
}

document.getElementById("add5").onclick = () => {
  chrome.runtime.sendMessage({ type: "EXTEND_MINUTES", minutes: 5 }, () => refresh());
};
document.getElementById("add10").onclick = () => {
  chrome.runtime.sendMessage({ type: "EXTEND_MINUTES", minutes: 10 }, () => refresh());
};
document.getElementById("openOptions").onclick = () => {
  chrome.runtime.openOptionsPage();
};
document.getElementById("copyFps").onclick = async () => {
  await navigator.clipboard.writeText("165841024");
  document.getElementById("copyFps").textContent = "已抄低 FPS 165841024！";
};

refresh();
