(() => {
  let wallEl = null;
  let hudEl = null;
  let lastUrl = location.href;
  let lastState = null;

  function formatClock(sec) {
    const s = Math.max(0, sec | 0);
    const m = Math.floor(s / 60);
    const r = s % 60;
    return `${m}:${String(r).padStart(2, "0")}`;
  }

  function isShortUrl(url) {
    try {
      const u = new URL(url);
      const h = u.hostname.toLowerCase();
      const p = u.pathname.toLowerCase();
      if (h.includes("youtube.com") && p.startsWith("/watch")) return false;
      if (h.includes("youtube.com") && p.startsWith("/shorts")) return true;
      if (h.includes("instagram.com") && (p.startsWith("/reels") || p.startsWith("/reel/"))) return true;
      if (h.includes("tiktok.com")) return true;
      if (h.includes("xiaohongshu.com")) return true;
      if (h.includes("douyin.com")) return true;
      if (h.includes("facebook.com") && (p.includes("/reel") || p.includes("/watch"))) return true;
    } catch {}
    return false;
  }

  function pauseAllVideos() {
    document.querySelectorAll("video").forEach(v => {
      try { v.pause(); } catch {}
    });
  }

  function wallTitle(s) {
    if (s.customWallMessage && s.customWallMessage.trim()) return s.customWallMessage.trim();
    if (s.lang === "en") return "Today's short-video quota is used up.";
    if (s.lang === "zh-TW") return "夠鐘了啦，今天短影片收攤。";
    return "夠鐘喇喂，今日短片收檔。";
  }

  function wallSubtitle(s) {
    if (s.lang === "en") return "This page can still be viewed, but short videos are blocked. Go to Settings and add time to unlock.";
    if (s.lang === "zh-TW") return "這一頁仍可看，但就是不給看短影片，進設定加時認輸就會還給你。";
    return "呢一頁仍可睇，但就係唔畀睇短片，入設定加時認輸就會畀返你睇。";
  }

  function removeWall() {
    if (wallEl) {
      wallEl.remove();
      wallEl = null;
    }
  }

  function removeHud() {
    if (hudEl) {
      hudEl.remove();
      hudEl = null;
    }
  }

  function renderHud(s, rem) {
    if (!s.showHud) {
      removeHud();
      return;
    }
    if (!hudEl) {
      hudEl = document.createElement("div");
      hudEl.id = "mizaailuk-hud";
      Object.assign(hudEl.style, {
        position: "fixed",
        top: `${(s.hudPos && s.hudPos.y) || 80}px`,
        left: `${(s.hudPos && s.hudPos.x) || 24}px`,
        zIndex: "2147483646",
        background: "rgba(36, 37, 38, 0.92)",
        color: "#E4E6EB",
        padding: "6px 12px",
        borderRadius: "12px",
        fontSize: "13px",
        fontWeight: "700",
        cursor: "grab",
        userSelect: "none",
        boxShadow: "0 4px 12px rgba(0,0,0,0.35)"
      });

      let dragging = false, sx = 0, sy = 0, ox = 0, oy = 0;
      hudEl.addEventListener("mousedown", (e) => {
        dragging = true;
        sx = e.clientX;
        sy = e.clientY;
        const rect = hudEl.getBoundingClientRect();
        ox = rect.left;
        oy = rect.top;
        hudEl.style.cursor = "grabbing";
      });
      window.addEventListener("mousemove", (e) => {
        if (!dragging || !hudEl) return;
        const nx = Math.max(0, Math.min(window.innerWidth - hudEl.offsetWidth, ox + (e.clientX - sx)));
        const ny = Math.max(0, Math.min(window.innerHeight - hudEl.offsetHeight, oy + (e.clientY - sy)));
        hudEl.style.left = `${nx}px`;
        hudEl.style.top = `${ny}px`;
      });
      window.addEventListener("mouseup", () => {
        if (!dragging || !hudEl) return;
        dragging = false;
        hudEl.style.cursor = "grab";
        const rect = hudEl.getBoundingClientRect();
        chrome.runtime.sendMessage({
          type: "SAVE_STATE",
          patch: { hudPos: { x: Math.round(rect.left), y: Math.round(rect.top) } }
        }).catch(() => {});
      });

      document.body.appendChild(hudEl);
    }
    hudEl.textContent = s.lang === "en" ? `${formatClock(rem)} left` : `剩餘 ${formatClock(rem)}`;
  }

  function renderWall(s) {
    pauseAllVideos();
    // Do not recreate overlay on every video swipe while already displayed
    if (wallEl) return;

    wallEl = document.createElement("div");
    wallEl.id = "mizaailuk-block-wall";
    Object.assign(wallEl.style, {
      position: "fixed",
      inset: "0",
      zIndex: "2147483647",
      background: "rgba(24, 25, 26, 0.88)",
      display: "flex",
      alignItems: "center",
      justifyContent: "center",
      padding: "24px",
      fontFamily: "system-ui, -apple-system, sans-serif"
    });

    const card = document.createElement("div");
    Object.assign(card.style, {
      maxWidth: "420px",
      width: "100%",
      background: "#242526",
      color: "#E4E6EB",
      borderRadius: "20px",
      padding: "24px",
      textAlign: "center",
      boxShadow: "0 16px 40px rgba(0,0,0,0.5)"
    });

    const h2 = document.createElement("div");
    h2.textContent = wallTitle(s);
    Object.assign(h2.style, { fontSize: "21px", fontWeight: "700", marginBottom: "10px" });

    const p = document.createElement("div");
    p.textContent = wallSubtitle(s);
    Object.assign(p.style, { fontSize: "14px", color: "#D0D4DC", marginBottom: "18px", lineHeight: "1.5" });

    const btnRow = document.createElement("div");
    Object.assign(btnRow.style, { display: "flex", gap: "10px", justifyContent: "center" });

    const homeBtn = document.createElement("button");
    homeBtn.textContent = s.lang === "en" ? "Leave Page" : "離開短片";
    Object.assign(homeBtn.style, {
      background: "#7FA9A5",
      color: "#18191A",
      border: "none",
      borderRadius: "999px",
      padding: "10px 18px",
      fontWeight: "700",
      cursor: "pointer"
    });
    homeBtn.onclick = () => {
      if (location.hostname.includes("youtube.com")) {
        location.href = "https://www.youtube.com/";
      } else if (location.hostname.includes("instagram.com")) {
        location.href = "https://www.instagram.com/";
      } else {
        history.back();
      }
    };

    const optBtn = document.createElement("button");
    optBtn.textContent = s.lang === "en" ? "Open Settings" : "打開設定加時";
    Object.assign(optBtn.style, {
      background: "transparent",
      color: "#E4E6EB",
      border: "1px solid #4E4F50",
      borderRadius: "999px",
      padding: "10px 18px",
      cursor: "pointer"
    });
    optBtn.onclick = () => {
      chrome.runtime.sendMessage({ type: "OPEN_OPTIONS" }).catch(() => {});
    };

    btnRow.appendChild(homeBtn);
    btnRow.appendChild(optBtn);
    card.appendChild(h2);
    card.appendChild(p);
    card.appendChild(btnRow);
    wallEl.appendChild(card);
    document.body.appendChild(wallEl);
  }

  chrome.runtime.onMessage.addListener((msg) => {
    if (msg.type !== "MIZAAILUK_STATE") return;
    lastState = msg.state;
    if (!isShortUrl(location.href)) {
      removeWall();
      removeHud();
      return;
    }
    if (msg.blocking) {
      removeHud();
      renderWall(msg.state);
    } else {
      removeWall();
      renderHud(msg.state, msg.remainingSeconds);
    }
  });

  // Watch SPA navigation (e.g., switching from Shorts to a long /watch video)
  setInterval(() => {
    if (location.href !== lastUrl) {
      lastUrl = location.href;
      if (!isShortUrl(lastUrl)) {
        removeWall();
        removeHud();
      } else if (lastState) {
        chrome.runtime.sendMessage({ type: "GET_STATE" }, (res) => {
          if (!res) return;
          if (res.blocking) renderWall(res.state);
          else renderHud(res.state, res.remainingSeconds);
        });
      }
    }
  }, 500);
})();
