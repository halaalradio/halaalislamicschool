
const STORAGE_KEY = "halaal_media_fm_state_v1";

const DEFAULT_STATE = {
  placeLabel: "Adaamaa, Ethiopia",
  latitude: 8.54,
  longitude: 39.27,
  streamUrl: "https://stream.zeno.fm/rqx24qj7offvv",
  news: [
    {
      id: "n-1",
      title: "Baga nagaan gara Halaal Radio FM dhuftan",
      body: "Odeeffannoo, yeroo salaataa fi tamsaasa raadiyoo bakka tokkotti hordofaa.",
      imageUrl:
        "https://images.unsplash.com/photo-1540962351504-03099e0a754b?auto=format&fit=crop&w=900&q=70",
      date: "2026-12-13"
    }
  ]
};

const PRAYER_LABELS = {
  subhii: "Subhii",
  zuhrii: "Zuhrii",
  asrii: "Asrii",
  maghrib: "Maghrib",
  ishaa: "Ishaa"
};

function loadState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return structuredClone(DEFAULT_STATE);
    const parsed = JSON.parse(raw);
    return {
      ...structuredClone(DEFAULT_STATE),
      ...parsed,
      streamUrl: parsed.streamUrl || DEFAULT_STATE.streamUrl,
      latitude: Number.isFinite(Number(parsed.latitude))
        ? Number(parsed.latitude)
        : DEFAULT_STATE.latitude,
      longitude: Number.isFinite(Number(parsed.longitude))
        ? Number(parsed.longitude)
        : DEFAULT_STATE.longitude,
      news:
        Array.isArray(parsed.news) && parsed.news.length
          ? parsed.news
          : structuredClone(DEFAULT_STATE.news)
    };
  } catch (_) {
    return structuredClone(DEFAULT_STATE);
  }
}

let state = loadState();
let isPlaying = false;

function saveState() {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
}

function showToast(msg) {
  const el = document.getElementById("toast");
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(window._t);
  window._t = setTimeout(() => el.classList.add("hidden"), 2400);
}

const deg2rad = (d) => (d * Math.PI) / 180;
const rad2deg = (r) => (r * 180) / Math.PI;
const sinDeg = (d) => Math.sin(deg2rad(d));
const cosDeg = (d) => Math.cos(deg2rad(d));
const tanDeg = (d) => Math.tan(deg2rad(d));
const acosDeg = (x) => rad2deg(Math.acos(Math.max(-1, Math.min(1, x))));
const asinDeg = (x) => rad2deg(Math.asin(Math.max(-1, Math.min(1, x))));
const atan2Deg = (y, x) => rad2deg(Math.atan2(y, x));
const fixHour = (h) => ((h % 24) + 24) % 24;

function julianDate(year, month, day) {
  let y = year,
    m = month;
  if (m <= 2) {
    y -= 1;
    m += 12;
  }
  const A = Math.floor(y / 100);
  const B = 2 - A + Math.floor(A / 4);
  return (
    Math.floor(365.25 * (y + 4716)) +
    Math.floor(30.6001 * (m + 1)) +
    day +
    B -
    1524.5
  );
}

function sunPosition(jd) {
  const D = jd - 2451545.0;
  const g = (((357.529 + 0.98560028 * D) % 360) + 360) % 360;
  const q = (((280.459 + 0.98564736 * D) % 360) + 360) % 360;
  const L = (((q + 1.915 * sinDeg(g) + 0.02 * sinDeg(2 * g)) % 360) + 360) % 360;
  const e = 23.439 - 0.00000036 * D;
  const RA = atan2Deg(cosDeg(e) * sinDeg(L), cosDeg(L)) / 15;
  const eqt = q / 15 - fixHour(RA);
  const decl = asinDeg(sinDeg(e) * sinDeg(L));
  return { decl, eqt };
}

function hoursToDate(baseDate, hoursFloat) {
  const d = new Date(
    baseDate.getFullYear(),
    baseDate.getMonth(),
    baseDate.getDate()
  );
  d.setMinutes(Math.round(fixHour(hoursFloat) * 60));
  return d;
}

function calculatePrayers(lat, lng, dateObj) {
  const tzOffset = -dateObj.getTimezoneOffset() / 60;
  const jd =
    julianDate(dateObj.getFullYear(), dateObj.getMonth() + 1, dateObj.getDate()) -
    lng / (15 * 24);
  const { decl, eqt } = sunPosition(jd);
  const dhuhr = fixHour(12 + tzOffset - lng / 15 - eqt);
  const angleTime = (ang) =>
    acosDeg(
      (-sinDeg(ang) - sinDeg(lat) * sinDeg(decl)) /
        (cosDeg(lat) * cosDeg(decl))
    ) / 15;

  const subhiiH = dhuhr - angleTime(18);
  const asrCot = 1 + tanDeg(Math.abs(lat - decl));
  const asrH = dhuhr + rad2deg(Math.atan(1 / asrCot)) / 15;
  const maghribH = dhuhr + angleTime(0.833);
  const ishaaH = dhuhr + angleTime(17);

  return [
    { key: "subhii", date: hoursToDate(dateObj, subhiiH) },
    { key: "zuhrii", date: hoursToDate(dateObj, dhuhr) },
    { key: "asrii", date: hoursToDate(dateObj, asrH) },
    { key: "maghrib", date: hoursToDate(dateObj, maghribH) },
    { key: "ishaa", date: hoursToDate(dateObj, ishaaH) }
  ];
}

function fmt12(date) {
  return date.toLocaleTimeString("en-US", {
    hour: "2-digit",
    minute: "2-digit",
    hour12: true
  });
}

function fmtCountdown(ms) {
  const totalSec = Math.max(0, Math.floor(ms / 1000));
  const h = String(Math.floor(totalSec / 3600)).padStart(2, "0");
  const m = String(Math.floor((totalSec % 3600) / 60)).padStart(2, "0");
  const s = String(totalSec % 60).padStart(2, "0");
  return `${h}:${m}:${s}`;
}

function updateClockAndPrayers() {
  const now = new Date();
  document.getElementById("clockDisplay").textContent = now.toLocaleTimeString(
    "en-US",
    {
      hour: "2-digit",
      minute: "2-digit",
      second: "2-digit",
      hour12: true
    }
  );

  const weekdays = ["Dil", "Wix", "Qam", "Rob", "Kam", "Jima", "San"];
  const months = [
    "Ama",
    "Gur",
    "Bit",
    "Ebl",
    "Caa",
    "Wax",
    "Ado",
    "Hag",
    "Ful",
    "Onk",
    "Sad",
    "Mud"
  ];
  document.getElementById("dateDisplay").textContent =
    `${weekdays[now.getDay()]}, ${now.getDate()} ${months[now.getMonth()]} ${now.getFullYear()}`;
  document.getElementById("locationDisplay").textContent =
    `📍 ${state.placeLabel}`;

  const prayers = calculatePrayers(state.latitude, state.longitude, now);
  const nextIdx = prayers.findIndex((p) => p.date.getTime() > now.getTime());

  let nextName = "Subhii";
  let nextDate;
  if (nextIdx >= 0) {
    nextName = PRAYER_LABELS[prayers[nextIdx].key];
    nextDate = prayers[nextIdx].date;
  } else {
    const tomorrow = new Date(now);
    tomorrow.setDate(tomorrow.getDate() + 1);
    const tPrayers = calculatePrayers(state.latitude, state.longitude, tomorrow);
    nextName = "Subhii";
    nextDate = tPrayers[0].date;
  }

  document.getElementById("nextPrayerTitle").textContent =
    `${nextName} — ${fmt12(nextDate)}`;
  document.getElementById("countdownText").textContent =
    `Yeroo hafte: ${fmtCountdown(nextDate.getTime() - now.getTime())}`;

  document.getElementById("prayerRingsRow").innerHTML = prayers
    .map(
      (p, idx) => `
      <div class="prayer-ring-item ${idx === nextIdx ? "next" : ""}">
        <div class="p-name">${PRAYER_LABELS[p.key]}</div>
        <div class="p-time">${fmt12(p.date)}</div>
      </div>
    `
    )
    .join("");
}

function escapeHtml(s) {
  return String(s).replace(/[&<>"']/g, (c) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;"
  }[c]));
}

function renderNews() {
  const top = state.news[0] || DEFAULT_STATE.news[0];
  document.getElementById("featuredHeadline").textContent = top.title;
  document.getElementById("featuredSub").textContent =
    `${top.body} • ${top.date || ""}`;
  if (top.imageUrl) {
    document.getElementById("newsHeroImg").src = top.imageUrl;
  }
  document.getElementById("hatattamaTicker").textContent = top.title;

  const rest = state.news.slice(1);
  document.getElementById("extraNewsList").innerHTML = rest
    .map(
      (n) => `
      <div style="margin-top:10px; padding-top:8px; border-top:1px dashed #e5e1d2;">
        <div style="font-size:13px; font-weight:700;">${escapeHtml(n.title)}</div>
        <div style="font-size:11.5px; color:#5d6a63;">${escapeHtml(n.body)}</div>
      </div>
    `
    )
    .join("");
}

function switchTab(tab) {
  document.querySelectorAll(".pill-nav-btn").forEach((b) => {
    b.classList.toggle("active", b.dataset.tab === tab);
  });
  document.getElementById("tab-home").classList.toggle("hidden", tab !== "home");
  document.getElementById("tab-admin").classList.toggle("hidden", tab !== "admin");
  document.getElementById("tab-data").classList.toggle("hidden", tab !== "data");

  if (tab === "admin") {
    document.getElementById("inputPlace").value = state.placeLabel;
    document.getElementById("inputLat").value = state.latitude;
    document.getElementById("inputLng").value = state.longitude;
    document.getElementById("inputStreamUrl").value = state.streamUrl;
  }
  if (tab === "data") {
    document.getElementById("jsonBox").value = JSON.stringify(state, null, 2);
  }
}

document.querySelectorAll(".pill-nav-btn").forEach((btn) => {
  btn.addEventListener("click", () => switchTab(btn.dataset.tab));
});
document.getElementById("btnTopMenu").addEventListener("click", () => switchTab("admin"));

const audioEl = document.getElementById("radioAudio");
const subEl = document.getElementById("onAirSub");
const playBtn = document.getElementById("btnToggleRadio");

function syncRadioUi() {
  subEl.textContent = isPlaying ? "ON AIR" : "PAUSED";
  subEl.classList.toggle("paused", !isPlaying);
  playBtn.textContent = isPlaying ? "⏸" : "▶";
}

playBtn.addEventListener("click", async () => {
  if (!isPlaying) {
    const url = state.streamUrl || DEFAULT_STATE.streamUrl;
    try {
      audioEl.src = url;
      await audioEl.play();
      isPlaying = true;
      syncRadioUi();
    } catch (_) {
      isPlaying = false;
      syncRadioUi();
      showToast("Stream banuu hin dandeenye.");
    }
  } else {
    audioEl.pause();
    isPlaying = false;
    syncRadioUi();
  }
});

document.getElementById("btnUseBrowserGps").addEventListener("click", () => {
  if (!navigator.geolocation) return showToast("GPS hin deeggaramu.");
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      state.latitude = Number(pos.coords.latitude.toFixed(5));
      state.longitude = Number(pos.coords.longitude.toFixed(5));
      document.getElementById("inputLat").value = state.latitude;
      document.getElementById("inputLng").value = state.longitude;
      saveState();
      updateClockAndPrayers();
      showToast("Bakki GPS argameera.");
    },
    () => showToast("Hayyama GPS kenni.")
  );
});

document.getElementById("btnSaveSettings").addEventListener("click", () => {
  const place = document.getElementById("inputPlace").value.trim();
  const lat = Number(document.getElementById("inputLat").value);
  const lng = Number(document.getElementById("inputLng").value);
  const url = document.getElementById("inputStreamUrl").value.trim();
  if (place) state.placeLabel = place;
  if (Number.isFinite(lat) && lat >= -90 && lat <= 90) state.latitude = lat;
  if (Number.isFinite(lng) && lng >= -180 && lng <= 180) state.longitude = lng;
  state.streamUrl = url || DEFAULT_STATE.streamUrl;
  saveState();
  updateClockAndPrayers();
  showToast("Ol-kaa'ameera.");
});

document.getElementById("btnResetDefaults").addEventListener("click", () => {
  state = structuredClone(DEFAULT_STATE);
  saveState();
  renderNews();
  updateClockAndPrayers();
  switchTab("admin");
  showToast("Default tti deebi'eera.");
});

document.getElementById("btnAddNews").addEventListener("click", () => {
  const title = document.getElementById("newsTitle").value.trim();
  const body = document.getElementById("newsBody").value.trim();
  const img = document.getElementById("newsImage").value.trim();
  if (!title || !body) return showToast("Mata-duree fi gabaasa galchi.");
  state.news.unshift({
    id: "n-" + Date.now(),
    title,
    body,
    imageUrl: img || DEFAULT_STATE.news[0].imageUrl,
    date: new Date().toISOString().slice(0, 10)
  });
  saveState();
  document.getElementById("newsTitle").value = "";
  document.getElementById("newsBody").value = "";
  document.getElementById("newsImage").value = "";
  renderNews();
  showToast("Oduun dabalameera.");
});

document.getElementById("btnRefreshJson").addEventListener("click", () => {
  document.getElementById("jsonBox").value = JSON.stringify(state, null, 2);
});

document.getElementById("btnCopyJson").addEventListener("click", async () => {
  const box = document.getElementById("jsonBox");
  box.value = JSON.stringify(state, null, 2);
  try {
    await navigator.clipboard.writeText(box.value);
  } catch (_) {
    box.select();
    document.execCommand("copy");
  }
  showToast("JSON kopii ta'eera.");
});

document.getElementById("btnApplyJson").addEventListener("click", () => {
  try {
    const next = JSON.parse(document.getElementById("jsonBox").value);
    state = {
      ...structuredClone(DEFAULT_STATE),
      ...next,
      streamUrl: next.streamUrl || DEFAULT_STATE.streamUrl,
      latitude: Number.isFinite(Number(next.latitude))
        ? Number(next.latitude)
        : state.latitude,
      longitude: Number.isFinite(Number(next.longitude))
        ? Number(next.longitude)
        : state.longitude,
      news:
        Array.isArray(next.news) && next.news.length
          ? next.news
          : state.news
    };
    saveState();
    renderNews();
    updateClockAndPrayers();
    showToast("JSON hojiirra ooleera.");
  } catch (_) {
    showToast("JSON dogoggoraa dha.");
  }
});

syncRadioUi();
renderNews();
updateClockAndPrayers();
setInterval(updateClockAndPrayers, 1000);
