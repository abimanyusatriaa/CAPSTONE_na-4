document.addEventListener("DOMContentLoaded", () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const getE = id => document.getElementById(id);
  const tbody = getE("anakList");
  let records = [];
  let posyanduLoaded = false;

  // Initial load
  loadPosyandus();
  loadData();

  async function loadPosyandus() {
    if (posyanduLoaded) return;
    try {
      const res = await window.apiFetch("posyandu");
      const list = window.toArray(window.unwrap(res));
      const sel = getE("filterPosyandu");
      if (sel) {
        sel.innerHTML = '<option value="">Semua Posyandu</option>' +
          list.map(p => `<option value="${p.id}">${window.esc(p.nama_posyandu)}</option>`).join("");

        // Auto select posyandu if passed via URL param (?posyandu_id=X)
        const urlParams = new URLSearchParams(window.location.search);
        const urlPosId = urlParams.get("posyandu_id") || urlParams.get("posyandu");
        if (urlPosId) {
          sel.value = urlPosId;
          renderTable();
        }
      }
      posyanduLoaded = true;
    } catch (e) {
      console.warn("Gagal memuat daftar posyandu:", e);
    }
  }

  async function loadData() {
    tbody.innerHTML = '<tr><td colspan="6" class="empty-state">Memuat data anak...</td></tr>';
    const isArsip = getE("toggleArsip")?.checked;
    const endpoint = isArsip ? "anak?arsip=1" : "anak";

    try {
      const result = await window.apiFetch(endpoint);
      records = window.toArray(window.unwrap(result));
      renderTable();
    } catch (e) {
      tbody.innerHTML = `<tr><td colspan="6" class="empty-state" style="color:var(--danger)">Gagal memuat data: ${window.esc(e.message)}</td></tr>`;
      const sumEl = getE("tableSummary");
      if (sumEl) sumEl.textContent = "Gagal memuat data anak.";
    }
  }

  function getInitials(name) {
    if (!name) return "?";
    const parts = name.trim().split(" ");
    if (parts.length > 1) return (parts[0][0] + parts[1][0]).toUpperCase();
    return name.substring(0, 2).toUpperCase();
  }

  /**
   * Format usia dalam format mudah dibaca, mis. "2 th 4 bln", "8 bln".
   */
  function formatUsia(usiaBulan, birthDateString) {
    let months = usiaBulan;
    if (months == null && birthDateString) {
      const dob = new Date(birthDateString);
      const today = new Date();
      let y = today.getFullYear() - dob.getFullYear();
      let m = today.getMonth() - dob.getMonth();
      if (today.getDate() < dob.getDate()) m--;
      if (m < 0) { y--; m += 12; }
      months = y * 12 + m;
    }
    if (months == null || isNaN(months)) return "—";
    if (months <= 0) return "< 1 bln";

    const years = Math.floor(months / 12);
    const remMonths = months % 12;

    if (years > 0 && remMonths > 0) {
      return `${years} th ${remMonths} bln`;
    } else if (years > 0) {
      return `${years} th`;
    }
    return `${remMonths} bln`;
  }

  /**
   * Badge Kategori Usia:
   *  - Bayi (0-11 bulan): biru (badge-info)
   *  - Balita (12-59 bulan): hijau toska (badge-teal)
   *  - Remaja (60-200 bulan): ungu (badge-purple)
   *  - Melewati batas usia (>200 bulan): abu-abu (badge-muted)
   * DILARANG memakai merah atau kuning untuk kategori usia.
   */
  function kategoriBadge(kategori) {
    if (kategori === "bayi") {
      return '<span class="badge badge-info"><span class="badge-dot"></span> Bayi</span>';
    }
    if (kategori === "balita") {
      return '<span class="badge badge-teal"><span class="badge-dot"></span> Balita</span>';
    }
    if (kategori === "remaja") {
      return '<span class="badge badge-purple"><span class="badge-dot"></span> Remaja</span>';
    }
    if (kategori === "melewati_batas") {
      return '<span class="badge badge-muted"><span class="badge-dot"></span> Melewati batas usia</span>';
    }
    return '<span class="badge badge-muted"><span class="badge-dot"></span> —</span>';
  }

  /**
   * Badge Status Gizi (dari pemeriksaan terbaru):
   *  - Normal: hijau (badge-success)
   *  - Kurang: kuning (badge-warning)
   *  - Buruk: merah (badge-danger) -> MERAH HANYA UNTUK GIZI BURUK
   *  - Belum diukur: abu-abu (badge-muted)
   */
  function statusGiziBadge(status) {
    if (status === "normal") {
      return '<span class="badge badge-success"><span class="badge-dot"></span> Normal</span>';
    }
    if (status === "kurang") {
      return '<span class="badge badge-warning"><span class="badge-dot"></span> Kurang</span>';
    }
    if (status === "buruk") {
      return '<span class="badge badge-danger"><span class="badge-dot"></span> Buruk</span>';
    }
    return '<span class="badge badge-muted"><span class="badge-dot"></span> Belum Diukur</span>';
  }

  /**
   * Format angka desimal Indonesia (koma): 12.4 -> 12,4
   */
  function formatNumber(val) {
    if (val === null || val === undefined || isNaN(val)) return "—";
    const num = Number(val);
    return num.toLocaleString("id-ID", { minimumFractionDigits: 0, maximumFractionDigits: 1 });
  }

  /**
   * Format tanggal Indonesia ringkas: "15 Okt 2026"
   */
  function formatDateShort(dateStr) {
    if (!dateStr) return null;
    const d = new Date(dateStr);
    if (isNaN(d)) return null;
    const months = ["Jan","Feb","Mar","Apr","Mei","Jun","Jul","Agu","Sep","Okt","Nov","Des"];
    return `${d.getDate()} ${months[d.getMonth()]} ${d.getFullYear()}`;
  }

  function renderTable() {
    const q = (getE("searchVal")?.value || "").trim().toLowerCase();
    const fKategori = getE("filterKategoriUsia")?.value || "";
    const fGizi = getE("filterStatusGizi")?.value || "";
    const fPosyandu = getE("filterPosyandu")?.value || "";
    const isArsip = getE("toggleArsip")?.checked;

    const filtered = records.filter(r => {
      // 1. Text search (nama anak atau nama orang tua)
      if (q) {
        const text = `${r.nama || ""} ${r.nama_orang_tua || ""}`.toLowerCase();
        if (!text.includes(q)) return false;
      }

      // 2. Filter Kategori Usia
      if (fKategori && r.kategori_usia !== fKategori) {
        return false;
      }

      // 3. Filter Status Gizi
      if (fGizi) {
        if (fGizi === "belum") {
          if (r.status_gizi_terakhir) return false;
        } else {
          if (r.status_gizi_terakhir !== fGizi) return false;
        }
      }

      // 4. Filter Posyandu
      if (fPosyandu && String(r.posyandu_id) !== String(fPosyandu)) {
        return false;
      }

      return true;
    });

    // Update summary text
    const sumEl = getE("tableSummary");
    if (sumEl) {
      const arsipNote = isArsip ? " (termasuk arsip >200 bulan)" : " (rentang usia pemantauan ≤200 bulan)";
      sumEl.textContent = `Menampilkan ${filtered.length} dari ${records.length} anak${arsipNote}`;
    }

    if (!filtered.length) {
      tbody.innerHTML = `<tr><td colspan="6" class="empty-state"><p>Tidak ada data anak yang sesuai dengan filter.</p></td></tr>`;
      return;
    }

    tbody.innerHTML = filtered.map(r => {
      const name     = window.esc(r.nama || "—");
      const ortu     = window.esc(r.nama_orang_tua || "—");
      const dusun    = window.esc(r.dusun || r.kelurahan || "");
      const initials = getInitials(r.nama);
      const umur     = formatUsia(r.usia_bulan, r.tanggal_lahir);
      const kelamin  = window.esc(r.jenis_kelamin || "—");
      const posyandu = window.esc(r.posyandu?.nama_posyandu || "—");
      const kBadge   = kategoriBadge(r.kategori_usia);
      const gBadge   = statusGiziBadge(r.status_gizi_terakhir);

      // Status gizi cell dengan pengukuran terakhir
      let giziCell = "";
      if (r.status_gizi_terakhir || r.bb_terakhir || r.tb_terakhir) {
        const bbStr = formatNumber(r.bb_terakhir);
        const tbStr = formatNumber(r.tb_terakhir);
        const tglStr = formatDateShort(r.tanggal_ukur_terakhir || r.pemeriksaan_terakhir) || "Tanggal tidak tercatat";
        giziCell = `
          <div style="display:flex; flex-direction:column; gap:4px; align-items:flex-start;">
            ${gBadge}
            <span style="font-size:11px; color:var(--text-muted); line-height:1.4;">${bbStr} kg • ${tbStr} cm • ${tglStr}</span>
          </div>`;
      } else {
        giziCell = `
          <div style="display:flex; flex-direction:column; gap:4px; align-items:flex-start;">
            ${gBadge}
            <span style="font-size:11px; color:var(--text-muted);">Belum ada pemeriksaan</span>
          </div>`;
      }

      return `<tr>
        <td style="padding-left:24px;">
          <div class="anak-avatar-group">
            <div class="anak-avatar">${initials}</div>
            <div class="anak-info">
              <div class="anak-name">${name}</div>
              <div class="anak-meta">Ortu: ${ortu}${dusun ? ` • Dusun ${dusun}` : ""}</div>
            </div>
          </div>
        </td>
        <td>
          <div style="display:flex; flex-direction:column; gap:4px; align-items:flex-start;">
            <span style="font-weight:600; font-size:13px; color:var(--text-primary);">${umur}</span>
            ${kBadge}
          </div>
        </td>
        <td>${kelamin}</td>
        <td><span style="font-size:13px; font-weight:500;">${posyandu}</span></td>
        <td>${giziCell}</td>
        <td style="text-align:right; padding-right:24px;">
          <div class="table-actions" style="justify-content:flex-end">
            <a href="anak-detail.html?id=${r.id}" class="btn-icon" title="Lihat Detail" style="color:var(--text-muted)">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
            </a>
            <a href="anak-form.html?id=${r.id}" class="btn-icon btn-icon-edit" title="Edit Data">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
            </a>
            <button class="btn-icon btn-icon-delete" onclick="window.removeAnak(${r.id}, '${name.replace(/'/g, "\\'")}')" title="Hapus Data">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
            </button>
          </div>
        </td>
      </tr>`;
    }).join("");
  }

  // Event Listeners for Filters
  getE("searchVal")?.addEventListener("input", renderTable);
  getE("filterKategoriUsia")?.addEventListener("change", renderTable);
  getE("filterStatusGizi")?.addEventListener("change", renderTable);
  getE("filterPosyandu")?.addEventListener("change", renderTable);

  // Toggle Arsip reload from API
  getE("toggleArsip")?.addEventListener("change", () => {
    loadData();
  });

  // ---------- Delete Modal Setup ----------
  let deleteCallback = null;
  function initConfirmModal() {
    if (getE("confirmModalAnak")) return;
    const modalHTML = `
      <div class="modal-overlay" id="confirmModalAnak">
        <div class="modal-content" style="max-width: 440px; padding: 0; border-radius: 12px; overflow: hidden;">
          <div class="confirm-dialog" style="padding: 32px; margin: 0 auto; text-align: center;">
            <div style="width: 56px; height: 56px; border-radius: 50%; background: #FEF2F2; color: var(--danger); margin: 0 auto 20px; display: flex; align-items: center; justify-content: center;">
              <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>
            </div>
            <h3 style="font-size:18px; font-weight:800; margin-bottom:12px; color:var(--text-primary);">Hapus Data Anak?</h3>
            <p style="font-size:13px; color:var(--text-muted); line-height:1.6; margin-bottom:24px;">
              Tindakan ini tidak dapat dibatalkan. Menghapus data <b id="delAnakName" style="color:var(--text-primary)"></b> akan menghilangkan seluruh riwayat rekam medis dan tumbuh kembang secara permanen.
            </p>

            <div style="display:flex; gap:12px;">
              <button class="btn btn-secondary" style="flex:1; height:44px; font-size:14px; background:#F3F4F6; color:#4B5563; border-color:#E5E7EB;" id="btnCancelDeleteAnak">Batal</button>
              <button class="btn btn-danger" style="flex:1; height:44px; font-size:14px;" id="btnConfirmDeleteAnak">Ya, Hapus</button>
            </div>
          </div>
        </div>
      </div>
    `;
    document.body.insertAdjacentHTML('beforeend', modalHTML);

    getE("btnCancelDeleteAnak").addEventListener("click", () => {
      getE("confirmModalAnak").classList.remove("show");
      deleteCallback = null;
    });

    getE("btnConfirmDeleteAnak").addEventListener("click", async () => {
      const btn = getE("btnConfirmDeleteAnak");
      btn.disabled = true;
      btn.innerHTML = "Menghapus...";
      if (deleteCallback) await deleteCallback();
      getE("confirmModalAnak").classList.remove("show");
      btn.disabled = false;
      btn.innerHTML = `Ya, Hapus`;
    });
  }

  window.removeAnak = (id, name) => {
    initConfirmModal();
    getE("delAnakName").textContent = name;
    getE("confirmModalAnak").classList.add("show");

    deleteCallback = async () => {
      try {
        await window.apiFetch(`anak/${id}`, { method: "DELETE" });
        window.showToast(`Data Anak berhasil dihapus.`);
        await loadData();
      } catch (e) {
        window.showToast(e.message, "error");
      }
    };
  };

});
