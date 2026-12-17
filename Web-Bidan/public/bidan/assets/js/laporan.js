document.addEventListener("DOMContentLoaded", async () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const getE = (id) => document.getElementById(id);

  const BULAN_NAMES = [
    "", "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
  ];

  // DOM Elements
  const selKalurahan = getE("filterKalurahan");
  const selPosyandu = getE("filterPosyandu");
  const selKader = getE("filterKader");
  const selBulan = getE("filterBulan");
  const selTahun = getE("filterTahun");
  const btnReset = getE("btnResetFilter");
  const btnExportCsv = getE("btnExportCsv");
  const tbody = getE("reportRows");
  const printPeriode = getE("printPeriode");

  // Summary Elements
  const sumKunjungan = getE("sumKunjungan");
  const sumAnakDiperiksa = getE("sumAnakDiperiksa");
  const sumGiziNormal = getE("sumGiziNormal");
  const sumGiziKurang = getE("sumGiziKurang");
  const sumGiziBuruk = getE("sumGiziBuruk");
  const sumMenungguValidasi = getE("sumMenungguValidasi");
  const sumPerluTindakan = getE("sumPerluTindakan");

  let posyandus = [];
  let allKaders = [];
  let currentReportData = [];
  let currentRingkasan = {};

  // Setup Default Bulan & Tahun
  const now = new Date();
  // Default to October (month 10) or current system date month
  const defaultYear = 2026;
  const defaultMonth = 10; // Oktober 2026

  if (selTahun) selTahun.value = String(defaultYear);
  if (selBulan) selBulan.value = String(defaultMonth);

  // 1. Load Filter References (Posyandu & Kader)
  await loadFilterOptions();

  // 2. Initial automatic report generation
  await loadReport();

  // Load Kalurahan, Posyandu and Kader Lists
  async function loadFilterOptions() {
    try {
      const [, resKad] = await Promise.all([
        window.Wilayah.loadWilayah(),
        window.apiFetch("kader"),
      ]);

      posyandus = window.Wilayah.getAllPosyandus();
      allKaders = window.toArray(window.unwrap(resKad));

      if (selKalurahan) {
        window.Wilayah.populateKalurahanSelect(selKalurahan, {
          placeholder: "Semua Kalurahan",
        });
      }

      if (selPosyandu) {
        window.Wilayah.populatePosyanduSelect(selPosyandu, "", {
          placeholder: "Semua Posyandu",
          grouped: true,
        });
      }

      // Populate Kader based on Kalurahan / Posyandu
      updateKaderOptions();
    } catch (e) {
      console.error("Gagal memuat filter:", e);
    }
  }

  function updatePosyanduOptions() {
    if (!selPosyandu) return;
    const kalId = selKalurahan ? selKalurahan.value : "";
    const curPos = selPosyandu.value;
    window.Wilayah.populatePosyanduSelect(selPosyandu, kalId, {
      placeholder: "Semua Posyandu",
      grouped: true,
    });
    if (curPos) {
      const pObj = window.Wilayah.getPosyanduById(curPos);
      if (pObj && (!kalId || String(pObj.kalurahan_id) === String(kalId))) {
        selPosyandu.value = curPos;
      } else {
        selPosyandu.value = "";
      }
    }
  }

  function updateKaderOptions() {
    const selectedKalId = selKalurahan ? selKalurahan.value : "";
    const selectedPosId = selPosyandu ? selPosyandu.value : "";
    let filteredKaders = allKaders.filter(k => k.status_aktif === "aktif");

    if (selectedPosId) {
      filteredKaders = filteredKaders.filter(k => String(k.posyandu_id) === String(selectedPosId));
    } else if (selectedKalId) {
      filteredKaders = filteredKaders.filter(k => {
        const kKalId = k.posyandu?.kalurahan_id ?? window.Wilayah.getPosyanduById(k.posyandu_id)?.kalurahan_id ?? "";
        return String(kKalId) === String(selectedKalId);
      });
    }

    if (selKader) {
      const currentKaderVal = selKader.value;
      selKader.innerHTML = '<option value="">Semua Kader</option>' +
        filteredKaders.map(k => `<option value="${k.id}">${window.esc(k.name)}</option>`).join("");

      if (currentKaderVal && filteredKaders.some(k => String(k.id) === String(currentKaderVal))) {
        selKader.value = currentKaderVal;
      } else {
        selKader.value = "";
      }
    }
  }

  // Event Listeners for Filters (Instant update on change)
  selKalurahan?.addEventListener("change", () => {
    updatePosyanduOptions();
    updateKaderOptions();
    loadReport();
  });

  selPosyandu?.addEventListener("change", () => {
    updateKaderOptions();
    loadReport();
  });

  selKader?.addEventListener("change", loadReport);
  selBulan?.addEventListener("change", loadReport);
  selTahun?.addEventListener("change", loadReport);

  btnReset?.addEventListener("click", () => {
    if (selKalurahan) selKalurahan.value = "";
    updatePosyanduOptions();
    if (selPosyandu) selPosyandu.value = "";
    updateKaderOptions();
    if (selKader) selKader.value = "";
    if (selBulan) selBulan.value = String(defaultMonth);
    if (selTahun) selTahun.value = String(defaultYear);
    const searchEl = getE("searchReport");
    if (searchEl) searchEl.value = "";
    loadReport();
  });

  // 3. Main Report Fetcher
  async function loadReport() {
    tbody.innerHTML = '<tr><td colspan="11" class="empty-state">Menyusun laporan pelayanan posyandu...</td></tr>';

    const bulan = selBulan ? selBulan.value : defaultMonth;
    const tahun = selTahun ? selTahun.value : defaultYear;
    const kalurahanId = selKalurahan ? selKalurahan.value : "";
    const posyanduId = selPosyandu ? selPosyandu.value : "";
    const kaderId = selKader ? selKader.value : "";

    // Update Print Header
    let posName = "Seluruh Posyandu Wilayah Kerja Puskesmas Gamping I";
    if (posyanduId) {
      const pObj = window.Wilayah.getPosyanduById(posyanduId);
      posName = pObj ? window.Wilayah.getPosyanduLabel(pObj) : "Posyandu";
    } else if (kalurahanId) {
      const kObj = window.Wilayah.getKalurahanById(kalurahanId);
      if (kObj) posName = `Kalurahan ${kObj.nama}`;
    }
    const namaBulan = BULAN_NAMES[parseInt(bulan, 10)] || "Bulan " + bulan;
    if (printPeriode) {
      printPeriode.textContent = `Periode: ${namaBulan} ${tahun} | Lokasi: ${posName}`;
    }

    try {
      const params = new URLSearchParams({
        bulan: bulan,
        tahun: tahun,
      });
      if (kalurahanId) params.set("kalurahan_id", kalurahanId);
      if (posyanduId) params.set("posyandu_id", posyanduId);
      if (kaderId) params.set("kader_id", kaderId);

      const res = await window.apiFetch(`laporan?${params.toString()}`);
      currentRingkasan = res.ringkasan || {};
      currentReportData = window.toArray(res.data);
      const analisisGizi = res.analisis_gizi_buruk || {};

      renderSummary(currentRingkasan);
      renderAnalisisGiziBuruk(analisisGizi);
      renderTable(currentReportData);
    } catch (err) {
      tbody.innerHTML = `<tr><td colspan="11" class="empty-state" style="color:var(--danger)">Gagal memuat laporan: ${window.esc(err.message)}</td></tr>`;
    }
  }

  function renderSummary(s) {
    if (sumKunjungan) sumKunjungan.textContent = s.jumlah_kunjungan ?? 0;
    if (sumAnakDiperiksa) sumAnakDiperiksa.textContent = s.jumlah_anak_diperiksa ?? 0;

    const elGiziNormal = getE("sumGiziNormal");
    const elPerluPerhatian = getE("sumPerluPerhatian");
    const elDescPerluPerhatian = getE("descPerluPerhatian");

    if (elGiziNormal) elGiziNormal.textContent = s.gizi_normal ?? 0;
    const totalKurang = Number(s.gizi_kurang) || 0;
    const totalBuruk = Number(s.gizi_buruk) || 0;
    if (elPerluPerhatian) elPerluPerhatian.textContent = (totalKurang + totalBuruk);
    if (elDescPerluPerhatian) {
      elDescPerluPerhatian.textContent = `${totalKurang} gizi kurang, ${totalBuruk} gizi buruk`;
    }
  }

  function renderAnalisisGiziBuruk(analisis) {
    const badgeTotal = getE("badgeTotalGiziBuruk");
    const countBayi = getE("countBayiBuruk");
    const countBalita = getE("countBalitaBuruk");
    const tbodyBuruk = getE("giziBurukAnalysisRows");

    const totalKasus = analisis?.total_kasus ?? 0;
    const totalBayi = analisis?.total_bayi ?? 0;
    const totalBalita = analisis?.total_balita ?? 0;
    const daftarKasus = analisis?.daftar_kasus || [];

    if (badgeTotal) badgeTotal.textContent = `${totalKasus} Kasus Gizi Buruk`;
    if (countBayi) countBayi.textContent = `${totalBayi} Bayi`;
    if (countBalita) countBalita.textContent = `${totalBalita} Balita`;

    if (!tbodyBuruk) return;

    if (!daftarKasus.length) {
      tbodyBuruk.innerHTML = `<tr>
        <td colspan="7" class="empty-state" style="padding:28px 20px; color:#166534; background:#F0FDF4;">
          <div style="font-weight:700; font-size:13.5px; display:flex; align-items:center; justify-content:center; gap:8px;">
            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"/></svg>
            Tidak ada balita terindikasi gizi buruk pada periode dan wilayah ini.
          </div>
          <p style="color:#15803D; margin:4px 0 0; font-size:12px;">Seluruh balita yang diperiksa berada dalam batas normal atau pemantauan ringan.</p>
        </td>
      </tr>`;
      return;
    }

    tbodyBuruk.innerHTML = daftarKasus.map((k, idx) => {
      const nama = window.esc(k.nama_anak || "—");
      const usiaTeks = window.esc(k.usia_teks || "—");
      const kategori = (Number(k.usia_bulan) || 0) <= 11
        ? '<span class="badge badge-danger" style="font-size:10px;">Bayi (0–11 bln)</span>'
        : '<span class="badge badge-warning" style="font-size:10px;">Balita (12–59 bln)</span>';
      const bb = k.berat_badan ? `${k.berat_badan} kg` : "—";
      const tb = k.tinggi_badan ? `${k.tinggi_badan} cm` : "—";
      const faktor = window.esc(k.faktor_penyebab || "Riwayat defisit asupan gizi dan riwayat infeksi berulang.");
      const tindakan = window.esc(k.tindakan_detail || "Pemberian PMT Pemulihan & Rujukan Puskesmas.");
      const anakId = k.anak_id || k.id;

      return `<tr>
        <td style="padding-left:14px; font-weight:700; color:#DC2626;">${idx + 1}</td>
        <td>
          <div style="font-weight:700; font-size:13px; color:var(--text-primary);">${nama}</div>
        </td>
        <td>
          <div style="font-weight:600; font-size:12px;">${usiaTeks}</div>
          ${kategori}
        </td>
        <td>
          <div style="font-weight:700; font-size:12px; color:#DC2626;">${bb}</div>
          <small style="color:var(--text-muted); font-size:11px;">${tb}</small>
        </td>
        <td>
          <div style="font-size:12px; line-height:1.4; color:#991B1B; background:#FFF1F2; padding:6px 10px; border-radius:6px; border:1px solid #FECACA;">
            ${faktor}
          </div>
        </td>
        <td>
          <div style="font-size:12px; font-weight:600; color:var(--text-primary);">${tindakan}</div>
          <span class="badge badge-success" style="font-size:10px; margin-top:3px;"><span class="badge-dot"></span> Dalam Intervensi Bidan</span>
        </td>
        <td style="text-align:center; padding-right:14px;">
          <a href="monitoring-detail.html?id=${anakId}" class="btn-detail" title="Lihat Rekam Medis & Riwayat">Detail</a>
        </td>
      </tr>`;
    }).join("");
  }

  // Filter real-time pencarian anak di tabel
  getE("searchReport")?.addEventListener("input", () => {
    filterAndRenderTable();
  });

  function filterAndRenderTable() {
    const q = (getE("searchReport")?.value || "").toLowerCase().trim();
    let filtered = currentReportData;

    if (q) {
      filtered = currentReportData.filter(r => {
        const text = `${r.nama_anak || ''} ${r.nama_posyandu || ''} ${r.nama_kader || ''}`.toLowerCase();
        return text.includes(q);
      });
    }

    const countInfo = getE("reportCountInfo");
    if (countInfo) {
      countInfo.textContent = `Menampilkan ${filtered.length} dari ${currentReportData.length} balita`;
    }

    renderTableRows(filtered);
  }

  function renderTable(data) {
    filterAndRenderTable();
  }

  function renderTableRows(data) {
    if (!data.length) {
      tbody.innerHTML = `<tr>
        <td colspan="11" class="empty-state" style="padding: 48px 24px;">
          <div style="font-size: 15px; font-weight: 700; color: var(--text-primary); margin-bottom: 6px;">
            Tidak ada data yang sesuai
          </div>
          <p style="font-size: 12px; color: var(--text-muted); margin: 0;">
            Silakan periksa kata kunci pencarian atau sesuaikan pilihan filter di atas.
          </p>
        </td>
      </tr>`;
      return;
    }

    tbody.innerHTML = data.map((r, i) => {
      const nama = window.esc(r.nama_anak || "—");
      const usiaTeks = window.esc(r.usia_teks || "—");
      const posNama = window.esc(r.nama_posyandu_lengkap || window.Wilayah.getPosyanduLabel(r.posyandu_id) || r.nama_posyandu || "—");
      const kaderNama = window.esc(r.nama_kader || "—");
      const jmlPeriksa = r.jumlah_pemeriksaan ?? 1;
      const bb = r.berat_badan ? `${r.berat_badan} kg` : "—";
      const tb = r.tinggi_badan ? `${r.tinggi_badan} cm` : "—";
      const anakId = r.anak_id || r.id;

      // Status Gizi Badge
      let giziBadge = "";
      if (r.status_gizi === "normal") {
        giziBadge = `<span class="badge badge-success"><span class="badge-dot"></span>Normal</span>`;
      } else if (r.status_gizi === "kurang") {
        giziBadge = `<span class="badge badge-warning"><span class="badge-dot"></span>Kurang</span>`;
      } else if (r.status_gizi === "buruk") {
        giziBadge = `<span class="badge badge-danger"><span class="badge-dot"></span>Buruk</span>`;
      } else {
        giziBadge = `<span class="badge badge-neutral">—</span>`;
      }

      // Status Validasi Badge
      let validasiBadge = "";
      if (r.status_validasi === "disetujui") {
        validasiBadge = `<span class="badge badge-success"><span class="badge-dot"></span>Disetujui</span>`;
      } else if (r.status_validasi === "ditolak") {
        validasiBadge = `<span class="badge badge-muted"><span class="badge-dot"></span>Ditolak</span>`;
      } else {
        validasiBadge = `<span class="badge badge-warning"><span class="badge-dot"></span>Menunggu</span>`;
      }

      return `<tr>
        <td style="padding-left:20px; color:var(--text-muted);">${i + 1}</td>
        <td>
          <div class="child-name">${nama}</div>
        </td>
        <td style="white-space:nowrap; font-weight:600; color:var(--text-secondary);">${usiaTeks}</td>
        <td><div style="font-weight:600; color:var(--text-primary); font-size:12px;">${posNama}</div></td>
        <td><div style="font-size:12px; color:var(--text-secondary);">${kaderNama}</div></td>
        <td style="text-align:center;">
          <span class="badge badge-neutral" style="font-weight:700; font-size:11px;" title="${jmlPeriksa} kali diperiksa pada periode ini">${jmlPeriksa}x</span>
        </td>
        <td style="text-align:right; font-weight:600;">${bb}</td>
        <td style="text-align:right; font-weight:600;">${tb}</td>
        <td style="text-align:center;">${giziBadge}</td>
        <td style="text-align:center;">${validasiBadge}</td>
        <td style="text-align:center; padding-right:20px;">
          <a href="monitoring-detail.html?id=${anakId}" class="btn-detail" title="Lihat Rekam Medis & Riwayat">Detail</a>
        </td>
      </tr>`;
    }).join("");
  }

  // 4. Ekspor CSV Sederhana (tanpa package eksternal)
  btnExportCsv?.addEventListener("click", () => {
    if (!currentReportData.length) {
      window.showToast("Tidak ada data untuk diekspor pada periode ini.", "error");
      return;
    }

    const bulan = selBulan ? selBulan.value : defaultMonth;
    const tahun = selTahun ? selTahun.value : defaultYear;
    const posyanduId = selPosyandu ? selPosyandu.value : "";

    const namaBulan = BULAN_NAMES[parseInt(bulan, 10)] || `Bulan_${bulan}`;
    let posLabel = "Semua_Posyandu";
    if (posyanduId) {
      const p = window.Wilayah.getPosyanduById(posyanduId) || posyandus.find(item => String(item.id) === String(posyanduId));
      if (p) posLabel = (p.label || p.nama || p.nama_posyandu || "Posyandu").replace(/[^a-zA-Z0-9]/g, "_");
    } else if (selKalurahan?.value) {
      const k = window.Wilayah.getKalurahanById(selKalurahan.value);
      if (k) posLabel = `Kal_${k.nama}`.replace(/[^a-zA-Z0-9]/g, "_");
    }

    const filename = `Laporan_Posyandu_${posLabel}_${namaBulan}_${tahun}.csv`;

    // CSV Header
    const headers = [
      "No",
      "Nama Anak",
      "Usia",
      "Posyandu",
      "Kader",
      "Jumlah Pemeriksaan",
      "Berat Badan (kg)",
      "Tinggi Badan (cm)",
      "Lingkar Kepala (cm)",
      "Status Gizi",
      "Status Validasi",
      "Faktor Penyebab / Catatan Klinis",
      "Status Tindakan",
      "Detail Tindakan",
      "Tanggal Pemeriksaan Terakhir"
    ];

    const escapeCsv = (val) => {
      const s = String(val ?? "").replace(/"/g, '""');
      return `"${s}"`;
    };

    const csvRows = [headers.map(escapeCsv).join(",")];

    currentReportData.forEach((r, idx) => {
      const row = [
        idx + 1,
        r.nama_anak,
        r.usia_teks,
        r.nama_posyandu_lengkap || window.Wilayah.getPosyanduLabel(r.posyandu_id) || r.nama_posyandu,
        r.nama_kader,
        r.jumlah_pemeriksaan ?? 1,
        r.berat_badan,
        r.tinggi_badan,
        r.lingkar_kepala,
        r.status_gizi,
        r.status_validasi,
        r.faktor_penyebab || "—",
        r.tindakan_status,
        r.tindakan_detail,
        r.tanggal_pemeriksaan,
      ];
      csvRows.push(row.map(escapeCsv).join(","));
    });

    const csvContent = "\uFEFF" + csvRows.join("\r\n"); // UTF-8 BOM for Excel compatibility
    const blob = new Blob([csvContent], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.setAttribute("href", url);
    link.setAttribute("download", filename);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);

    window.showToast(`Laporan berhasil diekspor sebagai ${filename}`);
  });
});
