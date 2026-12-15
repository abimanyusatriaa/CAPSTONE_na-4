/* ============================================
   Dashboard Page Logic with Leaflet Nutritional Map
   ============================================ */

/**
 * Ambang batas status warna sebaran posyandu:
 * - MERAH: gizi buruk >= 2 anak ATAU gizi buruk >= 10%
 * - KUNING: gizi (kurang + buruk) >= 20%
 * - HIJAU: selain kondisi di atas (mayoritas normal)
 * Catatan: Angka ambang batas ini adalah asumsi kerja dan dapat disesuaikan sesuai konfirmasi Bidan.
 */
const MAP_THRESHOLDS = {
  MIN_BURUK_COUNT: 2,
  MIN_BURUK_PCT: 0.10,
  MIN_WARNING_PCT: 0.20
};

let mapInstance = null;

document.addEventListener("DOMContentLoaded", () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const user = window.getUser();
  const welcomeEl = document.getElementById("welcomeTitle");
  if (welcomeEl && user.name) welcomeEl.textContent = `Halo, ${user.name}! 👋`;

  loadDashboard();

  document.getElementById("refreshButton")?.addEventListener("click", loadDashboard);
  window.addEventListener("resize", () => {
    if (mapInstance) mapInstance.invalidateSize();
  });
});

async function loadDashboard() {
  await Promise.all([
    loadStats(),
    loadPeta(),
    loadValidation(),
    loadKunjungan(),
    loadDiagnosisChart()
  ]);
}

/**
 * Memuat data ringkasan kartu statistik utama
 */
async function loadStats() {
  try {
    const result = await window.apiFetch("dashboard");
    const data = result.data ?? result;

    setText("totalAnak", data.total_anak ?? 0);
    setText("totalKader", data.total_kader ?? 0);
    setText("totalKunjungan", data.total_kunjungan ?? 0);
    setText("totalValidasi", data.total_pemeriksaan_menunggu ?? 0);

    // Update nav badge
    const badge = document.getElementById("navValidasiCount");
    if (badge) {
      const count = data.total_pemeriksaan_menunggu ?? 0;
      badge.textContent = count;
      badge.style.display = count > 0 ? "" : "none";
    }
  } catch (e) {
    console.error("Dashboard stats error:", e);
  }
}

/**
 * Menentukan warna pin peta berdasarkan data agregat posyandu
 */
function getPosyanduMarkerColor(p) {
  const total = p.total_terukur > 0 ? p.total_terukur : p.total_anak;
  if (!total) return "green";

  const pctBuruk = p.gizi_buruk / total;
  const pctWarning = (p.gizi_kurang + p.gizi_buruk) / total;

  if (p.gizi_buruk >= MAP_THRESHOLDS.MIN_BURUK_COUNT || pctBuruk >= MAP_THRESHOLDS.MIN_BURUK_PCT) {
    return "red";
  }
  if (pctWarning >= MAP_THRESHOLDS.MIN_WARNING_PCT) {
    return "yellow";
  }
  return "green";
}

/**
 * Menginisialisasi dan memuat peta Leaflet sebaran kondisi gizi posyandu
 */
async function loadPeta() {
  const mapEl = document.getElementById("mapLeaflet");
  const emptyOverlay = document.getElementById("mapEmptyOverlay");
  if (!mapEl) return;

  try {
    const res = await window.apiFetch("dashboard/peta");
    const json = window.unwrap(res) || {};
    const posyandus = json.posyandu || [];
    const ringkasan = json.ringkasan || {};

    // Perbarui kartu angka ringkasan di bawah peta
    setText("mapTotalAnak", ringkasan.total_anak ?? 0);
    setText("mapTotalNormal", ringkasan.total_gizi_normal ?? 0);
    setText("mapTotalKurang", ringkasan.total_gizi_kurang ?? 0);
    setText("mapTotalBuruk", ringkasan.total_gizi_buruk ?? 0);

    const terpetakan = ringkasan.total_posyandu_terpetakan ?? 0;
    const totalPos = ringkasan.total_posyandu ?? posyandus.length;
    const badgeTerpetakan = document.getElementById("badgeTerpetakan");
    if (badgeTerpetakan) {
      badgeTerpetakan.textContent = `${terpetakan} dari ${totalPos} Posyandu Terpetakan`;
      badgeTerpetakan.className = terpetakan > 0 ? "badge badge-info" : "badge badge-warning";
    }

    // Inisialisasi peta Leaflet jika belum dibuat
    if (!mapInstance) {
      // Default pusatkan di Kecamatan Gamping, Sleman
      mapInstance = L.map("mapLeaflet", {
        center: [-7.792, 110.328],
        zoom: 13,
        scrollWheelZoom: false
      });

      L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
        maxZoom: 19,
        attribution: '&copy; <a href="https://openstreetmap.org/copyright">OpenStreetMap</a>'
      }).addTo(mapInstance);
    }

    // Hapus layer penanda sebelumnya jika ada
    if (window._markerGroup) {
      mapInstance.removeLayer(window._markerGroup);
      window._markerGroup = null;
    }

    const markerGroup = L.featureGroup();
    let markerCount = 0;

    posyandus.forEach(p => {
      if (p.has_coordinates && p.latitude && p.longitude) {
        const color = getPosyanduMarkerColor(p); // 'green' | 'yellow' | 'red'
        const customIcon = L.divIcon({
          className: "leaflet-custom-marker",
          html: `<div class="marker-pin ${color}"></div>`,
          iconSize: [30, 42],
          iconAnchor: [15, 36],
          popupAnchor: [0, -32]
        });

        const bbText = (p.rata_rata_bb !== null && p.rata_rata_bb !== undefined) ? `${p.rata_rata_bb} kg` : "—";
        const tbText = (p.rata_rata_tb !== null && p.rata_rata_tb !== undefined) ? `${p.rata_rata_tb} cm` : "—";
        const statusLabel = color === "red" ? "Gizi Buruk (Urgen)" : (color === "yellow" ? "Gizi Kurang" : "Mayoritas Normal");
        const statusBadgeClass = color === "red" ? "color:#DC2626" : (color === "yellow" ? "color:#D97706" : "color:#059669");

        const popupContent = `
          <div class="pos-popup-card">
            <div class="pos-popup-title">${window.esc(p.nama_lengkap || p.nama_posyandu)}</div>
            <div class="pos-popup-sub">${window.esc(p.dusun || "")}, ${window.esc(p.kelurahan || "Gamping")} · <span style="${statusBadgeClass}; font-weight:700;">${statusLabel}</span></div>
            <div class="pos-popup-stats">
              <div class="pos-stat-col" style="color:#059669">
                <small>Normal</small>
                <b>${p.gizi_normal}</b>
              </div>
              <div class="pos-stat-col" style="color:#D97706">
                <small>Kurang</small>
                <b>${p.gizi_kurang}</b>
              </div>
              <div class="pos-stat-col" style="color:#DC2626">
                <small>Buruk</small>
                <b>${p.gizi_buruk}</b>
              </div>
            </div>
            <div class="pos-popup-metrics">
              Rata-rata Terakhir: <b>${bbText}</b> · <b>${tbText}</b>
            </div>
            <div style="margin-top:6px;">
              <a href="anak.html?posyandu_id=${p.id}" class="pos-popup-link">
                Lihat anak di posyandu ini →
              </a>
            </div>
          </div>
        `;

        const marker = L.marker([p.latitude, p.longitude], { icon: customIcon });
        marker.bindPopup(popupContent);
        markerGroup.addLayer(marker);
        markerCount++;
      }
    });

    if (markerCount > 0) {
      markerGroup.addTo(mapInstance);
      window._markerGroup = markerGroup;
      mapInstance.fitBounds(markerGroup.getBounds(), { padding: [35, 35], maxZoom: 15 });
      if (emptyOverlay) emptyOverlay.style.display = "none";
    } else {
      // Tidak ada koordinat sama sekali, tampilkan pesan kosong
      if (emptyOverlay) emptyOverlay.style.display = "flex";
    }

    setTimeout(() => {
      if (mapInstance) mapInstance.invalidateSize();
    }, 250);
    setTimeout(() => {
      if (mapInstance) mapInstance.invalidateSize();
    }, 700);

  } catch (e) {
    console.error("Gagal memuat peta posyandu:", e);
    if (emptyOverlay) emptyOverlay.style.display = "flex";
  }
}

/**
 * Memuat daftar pemeriksaan masuk yang menunggu validasi Bidan
 */
async function loadValidation() {
  const container = document.getElementById("validationList");
  if (!container) return;

  try {
    const result = await window.apiFetch("pemeriksaan?status_validasi=menunggu");
    const items = window.toArray(window.unwrap(result)).slice(0, 5);

    if (!items.length) {
      container.innerHTML = '<div class="empty-state"><p>Tidak ada data menunggu validasi.</p></div>';
      return;
    }

    container.innerHTML = '<div class="activity-list">' + items.map(item => {
      const nama = item.anak?.nama ?? "Anak";
      const kader = item.kader?.name ?? "Kader";
      const tgl = window.formatDate(item.tanggal_pemeriksaan);
      const initial = nama.charAt(0).toUpperCase();
      return `
        <div class="activity-item">
          <div class="activity-avatar">${window.esc(initial)}</div>
          <div class="activity-info">
            <b>${window.esc(nama)}</b>
            <small>Diperiksa oleh ${window.esc(kader)}</small>
          </div>
          <div class="activity-meta">
            <span class="badge badge-warning"><span class="badge-dot"></span> Menunggu</span>
            <div class="time" style="margin-top:4px">${tgl}</div>
          </div>
        </div>`;
    }).join("") + '</div>';
  } catch (e) {
    container.innerHTML = `<div class="empty-state"><p>Gagal memuat data validasi.</p></div>`;
  }
}

/**
 * Memuat jadwal kunjungan terbaru
 */
async function loadKunjungan() {
  const tbody = document.getElementById("visitRows");
  if (!tbody) return;

  try {
    const result = await window.apiFetch("kunjungan");
    const items = window.toArray(window.unwrap(result)).slice(0, 5);

    if (!items.length) {
      tbody.innerHTML = '<tr><td colspan="4" class="empty-state">Belum ada jadwal kunjungan.</td></tr>';
      return;
    }

    tbody.innerHTML = items.map(item => {
      const tgl = window.formatDate(item.tanggal_kunjungan);
      const posyandu = item.posyandu?.nama_posyandu ?? "—";
      const kader = item.kader?.name ?? "—";
      const status = item.status || "terjadwal";
      const badgeClass = status === "selesai" ? "badge-success"
        : status === "berlangsung" ? "badge-info"
        : status === "dibatalkan" ? "badge-danger"
        : "badge-warning";
      const statusLabel = status.charAt(0).toUpperCase() + status.slice(1);
      return `
        <tr>
          <td>${tgl}</td>
          <td>${window.esc(posyandu)}</td>
          <td>${window.esc(kader)}</td>
          <td><span class="badge ${badgeClass}"><span class="badge-dot"></span> ${statusLabel}</span></td>
        </tr>`;
    }).join("");
  } catch (e) {
    tbody.innerHTML = '<tr><td colspan="4" class="empty-state">Gagal memuat data kunjungan.</td></tr>';
  }
}

/**
 * Memuat diagram status diagnosis tumbuh kembang
 */
async function loadDiagnosisChart() {
  const chartEl = document.getElementById("chartBars");
  if (!chartEl) return;

  try {
    const result = await window.apiFetch("diagnosis");
    const items = window.toArray(window.unwrap(result));

    const counts = { sehat: 0, sakit: 0, kurang_gizi: 0, perlu_penanganan: 0, kondisi_gawat: 0 };
    items.forEach(d => { if (d.status && counts.hasOwnProperty(d.status)) counts[d.status]++; });

    const max = Math.max(...Object.values(counts), 1);
    const colors = { sehat: "#10B981", sakit: "#F59E0B", kurang_gizi: "#F59E0B", perlu_penanganan: "#DC3545", kondisi_gawat: "#DC3545" };
    const labels = { sehat: "Sehat", sakit: "Sakit", kurang_gizi: "Kurang Gizi", perlu_penanganan: "Perlu Penanganan", kondisi_gawat: "Kondisi Gawat" };

    chartEl.innerHTML = Object.entries(counts).map(([key, val]) =>
      `<div class="chart-bar-item">
        <div class="chart-bar-value">${val}</div>
        <div class="chart-bar" style="height:${Math.max((val/max)*140, 4)}px;background:${colors[key]}"></div>
        <div class="chart-bar-label">${labels[key]}</div>
      </div>`
    ).join("");
  } catch (e) {
    chartEl.innerHTML = '<div class="empty-state"><p>Data grafik belum tersedia.</p></div>';
  }
}

function setText(id, val) {
  const el = document.getElementById(id);
  if (el) el.textContent = val;
}
