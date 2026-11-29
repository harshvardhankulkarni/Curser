// Curser site: live release links and the trackpad demo. The pages work without this script.
(function () {
  "use strict";

  var API = "https://api.github.com/repos/harshvardhankulkarni/Curser/releases?per_page=100";
  var CACHE = "curser-releases";

  function size(bytes) { return (bytes / 1e6).toFixed(1) + " MB"; }
  function day(iso) {
    return new Date(iso).toLocaleDateString("en-GB", { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" });
  }
  function version(tag) { return tag.replace(/^v/, ""); }

  // Keeps only published releases that carry an APK, newest first.
  function usable(list) {
    return list.filter(function (r) { return !r.draft && !r.prerelease; }).map(function (r) {
      var apk = (r.assets || []).filter(function (a) {
        return /\.apk$/.test(a.name) && a.browser_download_url.indexOf("https://github.com/") === 0;
      })[0];
      return apk && { tag: r.tag_name, date: r.published_at, notes: r.html_url, url: apk.browser_download_url, name: apk.name, bytes: apk.size };
    }).filter(Boolean);
  }

  function setText(sel, text) {
    document.querySelectorAll(sel).forEach(function (el) { el.textContent = text; });
  }

  function show(releases) {
    if (!releases.length) return;
    var latest = releases[0];
    document.querySelectorAll("[data-latest]").forEach(function (a) { a.href = latest.url; });
    document.querySelectorAll("[data-latest-notes]").forEach(function (a) { a.href = latest.notes; });
    setText("[data-latest-version]", version(latest.tag));
    setText("[data-latest-size]", size(latest.bytes));
    setText("[data-latest-date]", day(latest.date));

    var list = document.getElementById("versions");
    if (!list) return;
    list.textContent = "";
    releases.forEach(function (r, i) {
      var li = document.createElement("li");
      var tag = document.createElement("span");
      tag.className = "tag";
      tag.textContent = version(r.tag);
      if (i === 0) {
        var badge = document.createElement("span");
        badge.className = "badge";
        badge.textContent = "Latest";
        tag.appendChild(badge);
      }
      var meta = document.createElement("span");
      meta.className = "meta";
      meta.textContent = day(r.date) + ", " + size(r.bytes);
      var get = document.createElement("a");
      get.className = "get";
      get.href = r.url;
      get.textContent = "Download";
      get.setAttribute("aria-label", "Download Curser " + version(r.tag));
      li.append(tag, meta, get);
      list.appendChild(li);
    });
  }

  function loadReleases() {
    if (!document.querySelector("[data-latest], #versions")) return;
    try {
      var cached = JSON.parse(sessionStorage.getItem(CACHE) || "null");
      if (cached) return show(cached);
    } catch (e) { /* storage blocked: fetch instead */ }
    // On failure the links already in the page stay, so nothing else to do.
    fetch(API, { headers: { Accept: "application/vnd.github+json" } })
      .then(function (res) { return res.ok ? res.json() : []; })
      .then(function (data) {
        var releases = usable(Array.isArray(data) ? data : []);
        try { sessionStorage.setItem(CACHE, JSON.stringify(releases)); } catch (e) { /* ignore */ }
        show(releases);
      })
      .catch(function () {});
  }

  // Trackpad demo: drag on the slab, the pointer moves on the screen; a short tap clicks.
  function demo() {
    var pad = document.querySelector(".pad");
    var screen = document.querySelector(".screen");
    if (!pad || !screen) return;
    var pointer = screen.querySelector(".pointer");
    var touch = pad.querySelector(".touch");
    var hint = pad.querySelector("span");
    var wins = screen.querySelectorAll(".win");
    var x = 0, y = 0, last = null, start = null, travel = 0;

    function place() {
      var w = screen.clientWidth, h = screen.clientHeight;
      x = Math.max(0, Math.min(w - 4, x));
      y = Math.max(0, Math.min(h - 4, y));
      pointer.style.transform = "translate(" + x + "px," + y + "px)";
    }
    function centre() { x = screen.clientWidth * 0.62; y = screen.clientHeight * 0.3; place(); }

    function move(dx, dy) {
      // Faster finger, further pointer: the same idea as the app's acceleration.
      var gain = (screen.clientWidth / pad.clientWidth) * (1 + Math.min(Math.hypot(dx, dy) / 12, 1.2));
      x += dx * gain;
      y += dy * gain;
      place();
    }

    function click() {
      var ring = document.createElement("span");
      ring.className = "ripple";
      ring.style.left = x + "px";
      ring.style.top = y + "px";
      screen.appendChild(ring);
      setTimeout(function () { ring.remove(); }, 500);
      var s = screen.getBoundingClientRect();
      wins.forEach(function (win) {
        var r = win.getBoundingClientRect();
        var hit = x + s.left >= r.left && x + s.left <= r.right && y + s.top >= r.top && y + s.top <= r.bottom;
        win.classList.toggle("picked", hit);
      });
    }

    function glow(e) {
      var r = pad.getBoundingClientRect();
      touch.style.left = e.clientX - r.left + "px";
      touch.style.top = e.clientY - r.top + "px";
    }

    pad.addEventListener("pointerdown", function (e) {
      try { pad.setPointerCapture(e.pointerId); } catch (err) { /* pointer already gone */ }
      last = { x: e.clientX, y: e.clientY };
      start = Date.now();
      travel = 0;
      glow(e);
      pad.classList.add("active");
      if (hint) hint.hidden = true;
    });
    pad.addEventListener("pointermove", function (e) {
      if (!last) {
        // A mouse moves the pointer without a press, like a real trackpad.
        if (e.pointerType !== "mouse") return;
        last = { x: e.clientX, y: e.clientY };
        return;
      }
      var dx = e.clientX - last.x, dy = e.clientY - last.y;
      last = { x: e.clientX, y: e.clientY };
      travel += Math.abs(dx) + Math.abs(dy);
      if (pad.classList.contains("active")) glow(e);
      move(dx, dy);
    });
    function end() {
      if (start && travel < 8 && Date.now() - start < 300) click();
      start = null;
      last = null;
      pad.classList.remove("active");
    }
    pad.addEventListener("pointerup", end);
    pad.addEventListener("pointercancel", end);
    pad.addEventListener("pointerleave", function (e) { if (e.pointerType === "mouse" && !start) last = null; });

    pad.addEventListener("keydown", function (e) {
      var step = 14, keys = { ArrowLeft: [-step, 0], ArrowRight: [step, 0], ArrowUp: [0, -step], ArrowDown: [0, step] };
      if (keys[e.key]) { x += keys[e.key][0]; y += keys[e.key][1]; place(); e.preventDefault(); }
      else if (e.key === "Enter" || e.key === " ") { click(); e.preventDefault(); }
    });

    centre();
    window.addEventListener("resize", place);
  }

  loadReleases();
  demo();
})();
