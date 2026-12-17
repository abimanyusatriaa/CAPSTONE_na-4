/* ============================================
   API Configuration & Utilities (Subdirectory-Safe)
   ============================================ */
window.resolveAppBase = () => {
  const meta = document.querySelector('meta[name="api-base"]')?.getAttribute("content");
  if (meta !== null && meta !== undefined && meta.trim() !== "") {
    return meta.trim().replace(/\/+$/, "");
  }
  if (typeof window.APP_API_BASE === "string" && window.APP_API_BASE.trim() !== "") {
    return window.APP_API_BASE.trim().replace(/\/+$/, "");
  }
  // Deteksi otomatis base path jika aplikasi dijalankan di dalam subdirectory (misal /posyandu/bidan/...)
  const pathname = window.location.pathname || "";
  const bidanIdx = pathname.toLowerCase().lastIndexOf("/bidan/");
  if (bidanIdx >= 0) {
    return pathname.slice(0, bidanIdx);
  }
  return "";
};

window.API_BASE = window.resolveAppBase();
window.API_URL = (path) => `${window.API_BASE}/api/${path.replace(/^\/+/, "")}`;
window.getToken = () => localStorage.getItem("posyandu_token");
window.getUser = () => {
  try { return JSON.parse(localStorage.getItem("posyandu_user") || "{}"); } catch { return {}; }
};

window.apiFetch = async (path, options = {}) => {
  const headers = { Accept: "application/json", ...(options.headers || {}) };
  const token = window.getToken();
  if (token) headers.Authorization = `Bearer ${token}`;
  if (options.body && !(options.body instanceof FormData)) headers["Content-Type"] = "application/json";
  const response = await fetch(window.API_URL(path), { ...options, headers });
  const data = await response.json().catch(() => ({}));
  if (response.status === 401) {
    localStorage.removeItem("posyandu_token");
    localStorage.removeItem("posyandu_user");
    if (!location.pathname.endsWith("login.html")) location.href = "login.html";
  }
  if (!response.ok) {
    const err = new Error(data.message || "Permintaan gagal.");
    err.status = response.status;
    err.errors = data.errors || {};
    err.data = data;
    throw err;
  }
  return data;
};

window.unwrap = (d) => d?.data ?? d?.results ?? d;
window.toArray = (d) => {
  if (Array.isArray(d)) return d;
  for (const k of ["data", "results", "items"]) if (Array.isArray(d?.[k])) return d[k];
  return [];
};

window.requireAuth = () => {
  if (!window.getToken()) { location.href = "login.html"; return false; }
  return true;
};

window.formatDate = (d) => {
  if (!d) return "â€”";
  const date = new Date(d);
  return date.toLocaleDateString("id-ID", { day: "numeric", month: "short", year: "numeric" });
};

window.formatDateTime = (d) => {
  if (!d) return "â€”";
  const date = new Date(d);
  return date.toLocaleDateString("id-ID", { day: "numeric", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit" });
};

window.esc = (v) => String(v ?? "â€”").replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

window.showToast = (msg, type = "success") => {
  let container = document.getElementById("toastContainer");
  if (!container) {
    container = document.createElement("div");
    container.id = "toastContainer";
    container.className = "page-toast";
    document.body.appendChild(container);
  }
  const el = document.createElement("div");
  el.className = `toast-item ${type}`;
  el.innerHTML = `<span>${msg}</span>`;
  container.appendChild(el);
  setTimeout(() => { el.style.opacity = "0"; setTimeout(() => el.remove(), 300); }, 3500);
};

/* Sidebar & topbar init */
window.initShell = () => {
  const user = window.getUser();
  const name = user.name || user.nama || "User";
  const initial = name.trim().charAt(0).toUpperCase();
  const role = user.role === "bidan" ? "Bidan" : "Kader";

  document.querySelectorAll(".js-user-name").forEach(el => el.textContent = name);
  document.querySelectorAll(".js-user-role").forEach(el => el.textContent = role);
  document.querySelectorAll(".js-user-initial").forEach(el => el.textContent = initial);

  const todayEl = document.getElementById("todayDate");
  if (todayEl) todayEl.textContent = new Date().toLocaleDateString("id-ID", { weekday: "long", day: "numeric", month: "long", year: "numeric" });

  // Mobile menu
  const menuBtn = document.getElementById("menuButton");
  const sidebar = document.getElementById("sidebar");
  const overlay = document.getElementById("sidebarOverlay");
  if (menuBtn && sidebar) {
    menuBtn.addEventListener("click", () => {
      sidebar.classList.toggle("open");
      overlay?.classList.toggle("show");
    });
    overlay?.addEventListener("click", () => {
      sidebar.classList.remove("open");
      overlay.classList.remove("show");
    });
  }

  // Synchronize Sidebar Footer (Settings & Logout) on all pages
  if (sidebar) {
    let footer = sidebar.querySelector(".sidebar-footer");
    if (!footer) {
      footer = document.createElement("div");
      footer.className = "sidebar-footer";
      sidebar.appendChild(footer);
    }
    footer.innerHTML = `
      <a href="settings.html" class="nav-link" data-page="settings" style="margin-bottom: 8px;"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg> Settings</a>
      <button class="logout-btn" id="logoutButton"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/></svg> Keluar</button>
    `;
  }

  // Logout
  document.getElementById("logoutButton")?.addEventListener("click", async () => {
    try { await window.apiFetch("logout", { method: "POST" }); } catch (_) {}
    localStorage.removeItem("posyandu_token");
    localStorage.removeItem("posyandu_user");
    location.href = "login.html";
  });

  // Dynamically render sidebar menu for consistency across all pages
  const navContainer = document.querySelector(".side-nav");
  if (navContainer) {
    navContainer.innerHTML = `
      <a class="nav-link" href="dashboard.html" data-page="dashboard"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/></svg> Dashboard</a>
      <a class="nav-link" href="monitoring.html" data-page="monitoring"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg> Data &amp; Monitoring</a>
      <a class="nav-link" href="kunjungan.html" data-page="kunjungan"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg> Jadwal Kunjungan</a>
      <a class="nav-link" href="validasi.html" data-page="validasi"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="9 11 12 14 22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/></svg> Validasi Data</a>
      <a class="nav-link" href="tindak-lanjut.html" data-page="tindak-lanjut"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 12h-4l-3 9L9 3l-3 9H2"/></svg> Tindak Lanjut</a>
      <a class="nav-link" href="kader.html" data-page="kader"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg> Data Kader</a>
      <a class="nav-link" href="posyandu.html" data-page="posyandu"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg> Unit Posyandu</a>
      <a class="nav-link" href="laporan.html" data-page="laporan"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg> Laporan Bulanan</a>
    `;
  }

  // Active nav
  const currentPage = location.pathname.split("/").pop() || "dashboard.html";
  document.querySelectorAll(".nav-link").forEach(link => {
    const page = link.getAttribute("data-page");
    const href = link.getAttribute("href");

    let isActive = currentPage.startsWith(href.replace(".html", ""));
    // Highlight "Data & Monitoring Anak" when viewing child forms or details
    if (page === "monitoring" && (currentPage.startsWith("anak") || currentPage.startsWith("monitoring"))) {
      isActive = true;
    }

    if (isActive) {
      link.classList.add("active");
    } else {
      link.classList.remove("active");
    }
  });

  // Topbar avatar klik -> langsung ke halaman Settings
  document.querySelectorAll(".topbar-avatar").forEach(av => {
    av.title = "Pengaturan Akun";
    av.addEventListener("click", () => {
      if (!location.pathname.endsWith("settings.html")) {
        location.href = "settings.html";
      }
    });
  });

  // Real-time Topbar Notification Bell (aktif di semua halaman Bidan)
  const bellBtn = document.querySelector(".topbar-icon-btn");
  if (bellBtn && !bellBtn.dataset.notifBound) {
    bellBtn.dataset.notifBound = "1";
    const wrapper = document.createElement("div");
    wrapper.className = "notif-wrapper";
    bellBtn.parentNode.insertBefore(wrapper, bellBtn);
    wrapper.appendChild(bellBtn);

    const dropdown = document.createElement("div");
    dropdown.className = "notif-dropdown";
    dropdown.id = "bidanNotifDropdown";
    dropdown.innerHTML = `
      <div class="notif-dropdown-header">
        <h4>Notifikasi <span class="notif-count-pill" id="bidanNotifCount">0</span></h4>
        <button type="button" class="notif-refresh-btn" id="bidanNotifRefresh">Segarkan</button>
      </div>
      <div class="notif-dropdown-body" id="bidanNotifList">
        <div class="notif-empty">Memuat notifikasi terbaru...</div>
      </div>
      <div class="notif-dropdown-footer">
        <a href="validasi.html">Lihat Validasi Data</a>
        <a href="kunjungan.html">Jadwal Kunjungan</a>
      </div>
    `;
    wrapper.appendChild(dropdown);

    const dotEl = bellBtn.querySelector(".notification-dot");
    const countEl = dropdown.querySelector("#bidanNotifCount");
    const listEl = dropdown.querySelector("#bidanNotifList");
    const refreshBtn = dropdown.querySelector("#bidanNotifRefresh");

    const loadBidanNotifications = async () => {
      if (!window.getToken()) return;
      try {
        listEl.innerHTML = '<div class="notif-empty">Memuat notifikasi...</div>';
        const [valRes, tlRes, kunjRes] = await Promise.allSettled([
          window.apiFetch("pemeriksaan?status_validasi=menunggu"),
          window.apiFetch("tindak-lanjut"),
          window.apiFetch("kunjungan?status=terjadwal")
        ]);

        const items = [];

        if (valRes.status === "fulfilled") {
          const pending = window.toArray(valRes.value);
          pending.slice(0, 6).forEach(p => {
            const anakName = p.anak?.nama || p.anak?.name || "Anak";
            const kaderName = p.kader?.name || "Kader";
            const posName = p.anak?.posyandu?.nama_posyandu || "Posyandu";
            items.push({
              type: "warn",
              icon: "!",
              title: `Menunggu Validasi: ${anakName}`,
              desc: `Input oleh ${kaderName} (${posName}) â€¢ BB ${p.berat_badan ?? "-"} kg, TB ${p.tinggi_badan ?? "-"} cm`,
              time: window.formatDate(p.tanggal_pemeriksaan || p.created_at),
              href: "validasi.html"
            });
          });
        }

        if (tlRes.status === "fulfilled") {
          const tlList = window.toArray(tlRes.value).filter(t => {
            const st = String(t.status || t.status_tindak_lanjut || "").toLowerCase();
            return st !== "selesai";
          });
          tlList.slice(0, 4).forEach(t => {
            const anakName = t.pemeriksaan?.anak?.nama || t.anak?.nama || "Anak";
            items.push({
              type: "danger",
              icon: "â™¥",
              title: `Perlu Tindak Lanjut: ${anakName}`,
              desc: t.jenis_tindakan || t.rekomendasi || t.catatan || "Pemantauan kondisi gizi & rujukan",
              time: window.formatDate(t.tanggal_tindak_lanjut || t.created_at),
              href: "tindak-lanjut.html"
            });
          });
        }

        if (kunjRes.status === "fulfilled") {
          const scheds = window.toArray(kunjRes.value);
          scheds.slice(0, 4).forEach(k => {
            const kaderName = k.kader?.name || "Kader";
            const lok = k.lokasi || k.posyandu?.nama_posyandu || "Posyandu";
            items.push({
              type: "info",
              icon: "ðŸ“…",
              title: `Jadwal Kunjungan Aktif: ${lok}`,
              desc: `Petugas: ${kaderName} â€¢ ${k.waktu_mulai ? k.waktu_mulai.slice(0, 5) : "08:00"} WIB`,
              time: window.formatDate(k.tanggal_kunjungan),
              href: "kunjungan.html"
            });
          });
        }

        countEl.textContent = String(items.length);
        if (dotEl) {
          dotEl.classList.toggle("hidden", items.length === 0);
        }

        if (items.length === 0) {
          listEl.innerHTML = '<div class="notif-empty">Semua beres! Tidak ada notifikasi baru saat ini.</div>';
        } else {
          listEl.innerHTML = items.map(it => `
            <a class="notif-item" href="${it.href}">
              <div class="notif-item-icon ${it.type}">${it.icon}</div>
              <div class="notif-item-content">
                <div class="notif-item-title">${window.esc(it.title)}</div>
                <div class="notif-item-desc">${window.esc(it.desc)}</div>
                <div class="notif-item-time">${window.esc(it.time)}</div>
              </div>
            </a>
          `).join("");
        }
      } catch (err) {
        listEl.innerHTML = `<div class="notif-empty">Gagal memuat notifikasi: ${window.esc(err.message)}</div>`;
      }
    };

    bellBtn.addEventListener("click", (e) => {
      e.stopPropagation();
      const willOpen = !dropdown.classList.contains("open");
      dropdown.classList.toggle("open", willOpen);
      if (willOpen) loadBidanNotifications();
    });

    refreshBtn.addEventListener("click", (e) => {
      e.stopPropagation();
      loadBidanNotifications();
    });

    document.addEventListener("click", (e) => {
      if (!wrapper.contains(e.target)) {
        dropdown.classList.remove("open");
      }
    });

    // Muat ringkasan awal supaya dot merah akurat real-time
    loadBidanNotifications();
  }
};
