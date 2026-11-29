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
  function el(tag, cls, text) {
    var e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text) e.textContent = text;
    return e;
  }

  // Keeps only published releases that carry an APK, newest first.
  function usable(list) {
    return list.filter(function (r) { return !r.draft && !r.prerelease; }).map(function (r) {
      var apk = (r.assets || []).filter(function (a) {
        return /\.apk$/.test(a.name) && a.browser_download_url.indexOf("https://github.com/") === 0;
      })[0];
      return apk && { tag: r.tag_name, date: r.published_at, notes: r.html_url, url: apk.browser_download_url, bytes: apk.size };
    }).filter(Boolean);
  }

  function setText(sel, text) {
    document.querySelectorAll(sel).forEach(function (e) { e.textContent = text; });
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
    releases.forEach(function (r) {
      var li = el("li");
      var grow = el("span", "grow");
      grow.append(el("span", "title", "Curser " + version(r.tag)), el("span", "sub", day(r.date) + ", " + size(r.bytes)));
      var get = el("a", "get", "Download");
      get.href = r.url;
      get.setAttribute("aria-label", "Download Curser " + version(r.tag));
      li.append(grow, get);
      list.appendChild(li);
    });
  }

  function loadReleases() {
    if (!document.querySelector("[data-latest], #versions")) return;
    try {
      var cached = JSON.parse(sessionStorage.getItem(CACHE) || "null");
      if (cached) return show(cached);
    } catch (e) { /* storage blocked: fetch instead */ }
    // On failure the links already in the page stay.
    fetch(API, { headers: { Accept: "application/vnd.github+json" } })
      .then(function (res) { return res.ok ? res.json() : []; })
      .then(function (data) {
        var releases = usable(Array.isArray(data) ? data : []);
        try { sessionStorage.setItem(CACHE, JSON.stringify(releases)); } catch (e) { /* ignore */ }
        show(releases);
      })
      .catch(function () {});
  }

  // Trackpad demo. The slab copies the app's trackpad screen; the pointer it moves runs over this page.
  function demo() {
    var slab = document.querySelector(".slab");
    var pointer = document.querySelector(".vpointer");
    if (!slab || !pointer) return;
    var pill = document.querySelector(".pill");
    var pillText = pill.querySelector(".pill-text");
    var restingText = pillText.textContent;
    var glows = slab.querySelectorAll(".touch");
    var vp = { x: innerWidth / 2, y: innerHeight / 2 };
    var fingers = new Map();
    var gesture = null, hover = null, idleTimer = 0, pillTimer = 0;

    function place() {
      vp.x = Math.max(0, Math.min(innerWidth - 2, vp.x));
      vp.y = Math.max(0, Math.min(innerHeight - 2, vp.y));
      pointer.style.transform = "translate(" + vp.x + "px," + vp.y + "px)";
    }
    function wake() {
      pointer.classList.remove("idle");
      clearTimeout(idleTimer);
      idleTimer = setTimeout(function () { pointer.classList.add("idle"); }, 5000);
    }
    function label(text) {
      pillText.textContent = text;
      pill.classList.add("labelled");
      clearTimeout(pillTimer);
      // The app shows a gesture label for 900 ms, then the device name again.
      pillTimer = setTimeout(function () { pillText.textContent = restingText; pill.classList.remove("labelled"); }, 900);
    }
    function move(dx, dy) {
      var base = Math.max(1.2, Math.min(2.6, (innerWidth / slab.clientWidth) * 0.7));
      var gain = base * (1 + Math.min(Math.hypot(dx, dy) / 10, 1.5));
      vp.x += dx * gain;
      vp.y += dy * gain;
      place();
      wake();
    }
    function ring() {
      var r = el("span", "vclick");
      r.style.left = vp.x + "px";
      r.style.top = vp.y + "px";
      document.body.appendChild(r);
      setTimeout(function () { r.remove(); }, 450);
      wake();
      if (navigator.vibrate) navigator.vibrate(8);
    }
    function click() {
      ring();
      label("Click");
      var hit = document.elementFromPoint(vp.x, vp.y);
      var target = hit && hit.closest("a, button");
      if (target && !slab.contains(target)) target.click();
    }
    function rightClick() { ring(); label("Right Click"); }
    function glow(i, e) {
      var g = glows[i];
      if (!g) return;
      var r = slab.getBoundingClientRect();
      g.style.left = e.clientX - r.left + "px";
      g.style.top = e.clientY - r.top + "px";
      g.classList.add("on");
    }

    slab.addEventListener("contextmenu", function (e) { e.preventDefault(); });

    slab.addEventListener("pointerdown", function (e) {
      if (e.pointerType === "mouse" && e.button === 2) return rightClick();
      try { slab.setPointerCapture(e.pointerId); } catch (err) { /* pointer already gone */ }
      if (!fingers.size) gesture = { start: Date.now(), travel: 0, most: 0, scrolled: false };
      var used = []; fingers.forEach(function (f) { used.push(f.i); });
      var i = used.indexOf(0) < 0 ? 0 : 1;
      fingers.set(e.pointerId, { x: e.clientX, y: e.clientY, i: i });
      gesture.most = Math.max(gesture.most, fingers.size);
      glow(i, e);
      wake();
    });

    slab.addEventListener("pointermove", function (e) {
      var f = fingers.get(e.pointerId);
      if (!f) {
        // A mouse moves the pointer without a press, like a real trackpad.
        if (e.pointerType !== "mouse") return;
        if (hover) move(e.clientX - hover.x, e.clientY - hover.y);
        hover = { x: e.clientX, y: e.clientY };
        return;
      }
      var dx = e.clientX - f.x, dy = e.clientY - f.y;
      f.x = e.clientX;
      f.y = e.clientY;
      gesture.travel += Math.abs(dx) + Math.abs(dy);
      glow(f.i, e);
      if (fingers.size === 1) {
        move(dx, dy);
      } else {
        // Two fingers scroll the page; content follows the fingers.
        window.scrollBy(0, -dy * 2 / fingers.size);
        if (!gesture.scrolled && gesture.travel > 12) { gesture.scrolled = true; label("Scroll"); }
      }
    });

    function lift(e) {
      var f = fingers.get(e.pointerId);
      if (!f) return;
      fingers.delete(e.pointerId);
      if (glows[f.i]) glows[f.i].classList.remove("on");
      hover = e.pointerType === "mouse" ? { x: e.clientX, y: e.clientY } : null;
      if (fingers.size || !gesture) return;
      var quick = Date.now() - gesture.start < 300 && gesture.travel < 10;
      if (quick && gesture.most === 1) click();
      else if (quick && gesture.most === 2) rightClick();
      gesture = null;
    }
    slab.addEventListener("pointerup", lift);
    slab.addEventListener("pointercancel", lift);
    slab.addEventListener("pointerleave", function (e) { if (e.pointerType === "mouse") hover = null; });

    slab.addEventListener("keydown", function (e) {
      var step = 18, keys = { ArrowLeft: [-step, 0], ArrowRight: [step, 0], ArrowUp: [0, -step], ArrowDown: [0, step] };
      if (keys[e.key]) { vp.x += keys[e.key][0]; vp.y += keys[e.key][1]; place(); wake(); e.preventDefault(); }
      else if (e.key === "Enter" || e.key === " ") { click(); e.preventDefault(); }
      else if (e.key === "Escape") { pointer.classList.add("idle"); }
    });

    window.addEventListener("resize", place);
    place();
  }

  loadReleases();
  demo();
})();
