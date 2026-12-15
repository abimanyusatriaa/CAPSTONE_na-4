/* ============================================
   Monitoring List - All Children Overview
   ============================================ */
document.addEventListener("DOMContentLoaded", () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const $ = id => document.getElementById(id);

  let rawData = [];
  let posyandus = [];

  function statusGiziBadge(status) {
    const s = String(status || "belum_diukur").toLowerCase();
    if (s === "normal" || s === "baik") {
      return '<span class="status-gizi normal">Normal</span>';
    }
    if (s === "kurang") {
      return '<span class="status-gizi kurang">Kurang</span>';
    }
    if (s === "buruk") {
      return '<span class="status-gizi buruk">Buruk</span>';
    }
    if (s === "lebih") {
      return '<span class="status-gizi lebih">Lebih</span>';
    }
    return '<span class="status-gizi nodata">Belum Diukur</span>';
  }

  function vaksinVisualCell(item) {
    const cls = item.vaksin_badge_class || "badge-gray";
    const text = item.vaksin_status_teks || "—";
    const sudah = Number(item.vaksin_wajib_sudah) || 0;
    const harus = Number(item.vaksin_wajib_harus) || 0;
    const persen = item.vaksin_persen !== undefined
      ? Number(item.vaksin_persen)
      : (harus > 0 ? Math.min(100, Math.round((sudah / harus) * 100)) : 100);

    let barColor = "#10B981"; // green (normal/lengkap)
    if (item.vaksin_wajib_terlewat > 0) {
      barColor = "#EF4444"; // red (terlewat)
    } else if (item.vaksin_wajib_ditunda > 0) {
      barColor = "#F59E0B"; // amber (ditunda)
    } else if (persen < 100) {
      barColor = "#3B82F6"; // blue
    }

    const subText = harus > 0 ? `${sudah} dari ${harus} target usia` : `${sudah} vaksin`;

    return `
      <div class="vaksin-visual-box" style="min-width: 155px; max-width: 190px;">
        <div style="display:flex; align-items:center; justify-content:space-between; gap:6px; margin-bottom:4px;">
          <span class="badge-vaksin ${cls}" style="font-size:10px; font-weight:700;">${window.esc(text)}</span>
          <b style="font-size:11px; color:var(--text-primary); font-weight:800;">${persen}%</b>
        </div>
        <div style="background:#E5E7EB; border-radius:999px; height:6px; overflow:hidden; width:100%;">
          <div style="background:${barColor}; width:${persen}%; height:100%; border-radius:999px; transition:width 0.4s ease;"></div>
        </div>
        <div style="font-size:10px; color:var(--text-muted); margin-top:3px;">
          ${subText}
        </div>
      </div>
    `;
  }

  async function loadData() {
    const tbody = $("dataRows");
    tbody.innerHTML = `<tr><td colspan="9" class="empty-state"><div class="spinner" style="margin:0 auto"></div><p style="margin-top:8px">Memuat data monitoring...</p></td></tr>`;

    try {
      // Load wilayah master and monitoring data concurrently
      const [resMon] = await Promise.all([
        window.apiFetch("monitoring"),
        window.Wilayah.loadWilayah(),
      ]);

      const monJson = window.unwrap(resMon);
      rawData = Array.isArray(monJson) ? monJson : (monJson?.data || []);
      const ringkasan = monJson?.ringkasan || {};

      // Populate cascading Kalurahan -> Posyandu filters
      if ($("filterKalurahan")) {
        window.Wilayah.populateKalurahanSelect($("filterKalurahan"), {
          placeholder: "Semua Kalurahan",
        });
      }
      if ($("filterPosyandu")) {
        window.Wilayah.populatePosyanduSelect($("filterPosyandu"), "", {
          placeholder: "Semua Posyandu",
          grouped: true,
        });
      }

      // Update summary cards
      $("statTotal").textContent  = ringkasan.total_anak ?? rawData.length;
      $("statNormal").textContent = ringkasan.gizi_normal ?? rawData.filter(d => d.status_gizi === 'normal').length;
      $("statKurang").textContent = ringkasan.gizi_kurang ?? rawData.filter(d => d.status_gizi === 'kurang').length;
      $("statBuruk").textContent  = ringkasan.gizi_buruk ?? rawData.filter(d => d.status_gizi === 'buruk').length;

      // Check query parameters to pre-fill filters
      const urlParams = new URLSearchParams(window.location.search);
      const paramKalurahan = urlParams.get("kalurahan_id");
      const paramPosyandu = urlParams.get("posyandu_id");
      const paramStatus = urlParams.get("status_gizi");

      if (paramKalurahan && $("filterKalurahan")) {
        $("filterKalurahan").value = paramKalurahan;
        window.Wilayah.populatePosyanduSelect($("filterPosyandu"), paramKalurahan, {
          placeholder: "Semua Posyandu",
          grouped: true,
        });
      }
      if (paramPosyandu && $("filterPosyandu")) {
        const pObj = window.Wilayah.getPosyanduById(paramPosyandu);
        if (pObj && !paramKalurahan && $("filterKalurahan")) {
          // Keep Semua Kalurahan so user sees grouped list with preselected posyandu
        }
        $("filterPosyandu").value = paramPosyandu;
      }
      if (paramStatus && $("filterStatus")) {
        $("filterStatus").value = paramStatus;
      }

      render();
    } catch (e) {
      console.error(e);
      tbody.innerHTML = `<tr><td colspan="9" class="empty-state"><p style="color:var(--danger)">Gagal memuat data: ${window.esc(e.message)}</p></td></tr>`;
    }
  }

  function render() {
    const query      = ($("searchInput")?.value || "").toLowerCase().trim();
    const kalFilter  = $("filterKalurahan")?.value || "";
    const posFilter  = $("filterPosyandu")?.value || "";
    const statFilter = $("filterStatus")?.value || "";
    const vakFilter  = $("filterVaksin")?.value || "";
    const urlParams  = new URLSearchParams(window.location.search);
    const isStuntingFilter = urlParams.get("stunting") === "1";

    const filtered = rawData.filter(item => {
      const searchStr = `${item.nama} ${item.nama_orang_tua || ""}`.toLowerCase();
      const matchSearch = !query || searchStr.includes(query);
      const itemKalId   = item.kalurahan_id ?? window.Wilayah.getPosyanduById(item.posyandu_id)?.kalurahan_id ?? "";
      const matchKal    = !kalFilter || String(itemKalId) === String(kalFilter);
      const matchPos    = !posFilter || String(item.posyandu_id) === String(posFilter);

      let matchStat = true;
      if (statFilter) {
        matchStat = (item.status_gizi === statFilter);
      } else if (isStuntingFilter) {
        matchStat = (item.is_stunting || item.klasifikasi_kondisi === "berisiko");
      }

      let matchVak = true;
      if (vakFilter === "terlewat") {
        matchVak = (item.vaksin_wajib_terlewat > 0);
      } else if (vakFilter === "ditunda") {
        matchVak = (item.vaksin_wajib_ditunda > 0);
      } else if (vakFilter === "lengkap") {
        matchVak = (item.vaksin_wajib_terlewat === 0 && item.vaksin_wajib_ditunda === 0);
      }

      return matchSearch && matchKal && matchPos && matchStat && matchVak;
    });

    const tbody = $("dataRows");
    if (!filtered.length) {
      tbody.innerHTML = `<tr><td colspan="9" class="empty-state"><p>Tidak ada data anak yang sesuai dengan filter.</p></td></tr>`;
      return;
    }

    tbody.innerHTML = filtered.map((a, i) => {
      const init = (a.nama || "?").charAt(0).toUpperCase();
      const posLabel = a.nama_posyandu_lengkap
        || window.Wilayah.getPosyanduLabel(a.posyandu_id)
        || (a.nama_posyandu && a.kelurahan ? `${a.nama_posyandu} (${a.kelurahan})` : a.nama_posyandu)
        || "—";
      const posyandu = window.esc(posLabel);
      const usia = a.usia_teks ? window.esc(a.usia_teks) : `${a.usia_bulan ?? 0} bln`;
      const berat = a.bb_terakhir ? `${a.bb_terakhir} kg` : "—";
      const tinggi = a.tb_terakhir ? `${a.tb_terakhir} cm` : "—";
      const jk = (a.jenis_kelamin || "").toLowerCase() === "perempuan" ? "Perempuan" : "Laki-laki";

      return `<tr>
        <td style="color:var(--text-muted)">${i + 1}</td>
        <td>
          <div style="font-weight:700;font-size:13.5px;color:var(--text-primary);line-height:1.3;">${window.esc(a.nama)}</div>
          <div style="font-size:12px;color:var(--text-muted);margin-top:2px;white-space:nowrap;">${jk}${a.nama_orang_tua ? ` · Ortu: ${window.esc(a.nama_orang_tua)}` : ''}</div>
        </td>
        <td>${posyandu}</td>
        <td style="white-space:nowrap;"><b>${usia}</b></td>
        <td style="white-space:nowrap;">${berat}</td>
        <td style="white-space:nowrap;">${tinggi}</td>
        <td>${statusGiziBadge(a.status_gizi)}</td>
        <td>${vaksinVisualCell(a)}</td>
        <td style="text-align:center;">
          <a href="monitoring-detail.html?id=${a.id}" class="btn-detail" title="Lihat Grafik dan Jadwal Vaksin">Detail</a>
        </td>
      </tr>`;
    }).join("");
  }

  // Events
  $("refreshButton")?.addEventListener("click", loadData);
  $("searchInput")?.addEventListener("input", render);
  $("filterKalurahan")?.addEventListener("change", () => {
    const kalId = $("filterKalurahan").value;
    if ($("filterPosyandu")) {
      window.Wilayah.populatePosyanduSelect($("filterPosyandu"), kalId, {
        placeholder: "Semua Posyandu",
        grouped: true,
      });
      $("filterPosyandu").value = "";
    }
    render();
  });
  $("filterPosyandu")?.addEventListener("change", render);
  $("filterStatus")?.addEventListener("change", render);
  $("filterVaksin")?.addEventListener("change", render);

  // Initial load
  loadData();
});
