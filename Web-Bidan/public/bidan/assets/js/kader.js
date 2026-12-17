document.addEventListener("DOMContentLoaded", () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const getE = id => document.getElementById(id);
  const tbody = getE("kaderList");
  let records = [];
  let serverRingkasan = null;
  let posyanduLoaded = false;

  loadPosyandus();
  loadData();

  async function loadPosyandus() {
    if (posyanduLoaded) return;
    try {
      await window.Wilayah.loadWilayah();
      const selKal = getE("filterKalurahan");
      if (selKal) {
        window.Wilayah.populateKalurahanSelect(selKal, {
          placeholder: "Semua Kalurahan",
        });
      }
      const sel = getE("filterPosyandu");
      if (sel) {
        window.Wilayah.populatePosyanduSelect(sel, "", {
          placeholder: "Semua Posyandu",
          grouped: true,
        });
      }
      posyanduLoaded = true;
    } catch (e) {
      console.warn("Gagal memuat wilayah:", e);
    }
  }

  async function loadData() {
    tbody.innerHTML = '<tr><td colspan="7" class="empty-state">Memuat data kader...</td></tr>';
    try {
      const result = await window.apiFetch("kader");
      records = window.toArray(window.unwrap(result));
      serverRingkasan = result.ringkasan || null;

      updateStats();
      renderTable();
    } catch (e) {
      tbody.innerHTML = `<tr><td colspan="7" class="empty-state" style="color:var(--danger)">Gagal memuat data: ${window.esc(e.message)}</td></tr>`;
      const infoEl = getE("tableInfo");
      if (infoEl) infoEl.textContent = "Gagal memuat data kader.";
    }
  }

  function updateStats() {
    const activeKaders = records.filter(r => r.status_aktif === "aktif");
    const totalAktif = serverRingkasan?.total_kader_aktif ?? activeKaders.length;
    const avgKunjungan = serverRingkasan?.rata_rata_kunjungan ??
      (activeKaders.length > 0
        ? (activeKaders.reduce((acc, r) => acc + (Number(r.kunjungan_bulan_ini) || 0), 0) / activeKaders.length)
        : 0);
    const belumBerkunjung = serverRingkasan?.kader_belum_berkunjung ??
      activeKaders.filter(r => (Number(r.kunjungan_bulan_ini) || 0) === 0).length;

    const elAktif = getE("statAktif");
    if (elAktif) elAktif.textContent = totalAktif;

    const elAvg = getE("statRataRata");
    if (elAvg) {
      elAvg.textContent = Number(avgKunjungan).toLocaleString("id-ID", {
        minimumFractionDigits: 1,
        maximumFractionDigits: 1
      });
    }

    const elBelum = getE("statBelumBerkunjung");
    if (elBelum) elBelum.textContent = belumBerkunjung;
  }

  function getInitials(name) {
    if (!name) return "?";
    const parts = name.trim().split(" ");
    if (parts.length > 1) return (parts[0][0] + parts[1][0]).toUpperCase();
    return name.substring(0, 2).toUpperCase();
  }

  function renderTable() {
    const q = (getE("searchVal")?.value || "").trim().toLowerCase();
    const fPos = getE("filterPosyandu")?.value || "";
    const fKal = getE("filterKalurahan")?.value || "";
    const fStatus = getE("filterStatus")?.value || "";
    const fSort = getE("filterSort")?.value || "terbaru";

    let filtered = records.filter(r => {
      // 1. Pencarian nama / NIK / email
      if (q) {
        const text = `${r.name || ""} ${r.nik || ""} ${r.email || ""}`.toLowerCase();
        if (!text.includes(q)) return false;
      }

      // 2. Filter Posyandu
      if (fPos && String(r.posyandu_id) !== String(fPos)) {
        return false;
      }

      // 3. Filter Kalurahan (berdasarkan kalurahan_id dari relasi posyandu)
      if (fKal) {
        const itemKalId = r.posyandu?.kalurahan_id ?? window.Wilayah.getPosyanduById(r.posyandu_id)?.kalurahan_id ?? "";
        if (String(itemKalId) !== String(fKal)) return false;
      }

      // 4. Filter Status
      if (fStatus && r.status_aktif !== fStatus) {
        return false;
      }

      return true;
    });

    // Pengurutan
    filtered.sort((a, b) => {
      const kunja = Number(a.kunjungan_bulan_ini) || 0;
      const kunjb = Number(b.kunjungan_bulan_ini) || 0;
      const bala = Number(a.balita_ditangani) || 0;
      const balb = Number(b.balita_ditangani) || 0;
      const namaA = (a.name || "").toLowerCase();
      const namaB = (b.name || "").toLowerCase();

      switch (fSort) {
        case "kunjungan_desc":
          return kunjb - kunja || (Number(b.id) - Number(a.id));
        case "kunjungan_asc":
          return kunja - kunjb || namaA.localeCompare(namaB);
        case "balita_desc":
          return balb - bala || (Number(b.id) - Number(a.id));
        case "nama_asc":
          return namaA.localeCompare(namaB);
        case "terbaru":
        default: {
          const ta = new Date(a.created_at || 0).getTime();
          const tb = new Date(b.created_at || 0).getTime();
          return tb - ta || (Number(b.id) - Number(a.id));
        }
      }
    });

    const infoEl = getE("tableInfo");
    if (infoEl) {
      infoEl.textContent = `Menampilkan ${filtered.length} dari ${records.length} Kader`;
    }

    if (!filtered.length) {
      tbody.innerHTML = `<tr><td colspan="7" class="empty-state"><p>Tidak ada data kader yang sesuai dengan filter.</p></td></tr>`;
      return;
    }

    tbody.innerHTML = filtered.map(r => {
      const name = window.esc(r.name || "—");
      const initials = getInitials(r.name);
      const nik = window.esc(r.nik || "Belum ada NIK");
      const posyandu = window.esc(window.Wilayah.getPosyanduLabel(r.posyandu || r.posyandu_id));
      const kalurahan = window.esc(r.posyandu?.kalurahan?.nama || r.posyandu?.kelurahan || window.Wilayah.getPosyanduById(r.posyandu_id)?.kalurahan?.nama || "—");
      const kunjungan = Number(r.kunjungan_bulan_ini) || 0;
      const balita = Number(r.balita_ditangani) || 0;
      const isAktif = r.status_aktif === "aktif";

      // Kolom Status
      const statusBadge = isAktif
        ? '<span class="badge badge-success"><span class="badge-dot"></span> Aktif</span>'
        : '<span class="badge badge-muted"><span class="badge-dot"></span> Tidak Aktif</span>';

      // Kolom Kunjungan Bulan Ini (Penanda amber jika aktif tapi 0 kunjungan)
      let kunjunganCell = "";
      if (isAktif && kunjungan === 0) {
        kunjunganCell = `
          <div style="display:flex; flex-direction:column; gap:4px; align-items:flex-start;">
            <span style="font-weight:600; font-size:13px; color:var(--text-primary);">0 kunjungan</span>
            <span class="badge badge-warning" style="font-size:10px;"><span class="badge-dot"></span> Belum ada kunjungan bulan ini</span>
          </div>`;
      } else {
        kunjunganCell = `<span style="font-weight:600; font-size:13px; color:var(--text-primary);">${kunjungan} kunjungan</span>`;
      }

      return `<tr>
        <td style="padding-left:24px;">
          <div style="font-weight:700; font-size:13.5px; color:var(--text-primary); line-height:1.3;">${name}</div>
          <div style="font-size:12px; color:var(--text-muted); font-family:ui-monospace,SFMono-Regular,Menlo,Monaco,Consolas,monospace; margin-top:2px; letter-spacing:0.3px; white-space:nowrap;">NIK: ${nik}</div>
        </td>
        <td><span style="font-size:13px; font-weight:500;">${posyandu}</span></td>
        <td><span style="font-size:13px; color:var(--text-secondary);">${kalurahan}</span></td>
        <td>${kunjunganCell}</td>
        <td><span style="font-weight:600; font-size:13px; color:var(--text-primary);">${balita} balita</span></td>
        <td>${statusBadge}</td>
        <td style="text-align:center;">
          <div class="table-actions" style="justify-content:center; gap:6px;">
            <a href="kader-form.html?id=${r.id}" class="btn-icon btn-icon-edit" title="Edit Profil Kader">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
            </a>
            <button class="btn-icon btn-icon-delete" onclick="window.removeKader(${r.id}, '${name.replace(/'/g, "\\'")}', '${posyandu.replace(/'/g, "\\'")}')" title="Hapus Kader">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
            </button>
          </div>
        </td>
      </tr>`;
    }).join("");
  }

  // Filter & Search Events
  getE("searchVal")?.addEventListener("input", renderTable);
  getE("filterKalurahan")?.addEventListener("change", () => {
    const kalId = getE("filterKalurahan").value;
    if (getE("filterPosyandu")) {
      window.Wilayah.populatePosyanduSelect(getE("filterPosyandu"), kalId, {
        placeholder: "Semua Posyandu",
        grouped: true,
      });
      getE("filterPosyandu").value = "";
    }
    renderTable();
  });
  getE("filterPosyandu")?.addEventListener("change", renderTable);
  getE("filterStatus")?.addEventListener("change", renderTable);
  getE("filterSort")?.addEventListener("change", renderTable);

  // ---------- Delete Modal Setup ----------
  let deleteCallback = null;
  function initConfirmModal() {
    if (getE("confirmModal")) return;
    const modalHTML = `
      <div class="modal-overlay" id="confirmModal">
        <div class="modal-content" style="max-width: 420px; padding: 0; border-radius:12px; overflow:hidden;">
          <div class="confirm-dialog" style="padding: 32px 24px; margin: 0 auto; text-align: center;">
            <div class="confirm-icon danger" style="width:56px; height:56px; border-radius:50%; background:#FEF2F2; color:var(--danger); margin:0 auto 16px; display:flex; align-items:center; justify-content:center;">
              <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/><line x1="10" y1="11" x2="10" y2="17"/><line x1="14" y1="11" x2="14" y2="17"/></svg>
            </div>
            <h3 style="font-size:18px; font-weight:800; margin-bottom:8px; color:var(--text-primary);">Hapus Data Kader?</h3>
            <p style="font-size:13px; color:var(--text-muted); line-height:1.5;">Apakah Anda yakin ingin menghapus data kader ini?<br>Tindakan ini tidak dapat dibatalkan jika kader memiliki riwayat data.</p>

            <div class="confirm-info" style="background:#F9FAFB; padding:16px; border-radius:12px; margin:20px 0; border:1px solid var(--border);">
              <div class="confirm-info-row" style="display:flex; justify-content:space-between; font-size:13px; margin-bottom: 8px;">
                <span class="label" style="color:var(--text-muted);">Nama Kader</span>
                <span class="value" id="confirmDataName" style="font-weight:700; color:var(--text-primary);"></span>
              </div>
              <div class="confirm-info-row" style="display:flex; justify-content:space-between; font-size:13px;">
                <span class="label" style="color:var(--text-muted);">Area Penugasan</span>
                <span class="value" id="confirmDataPosyandu" style="font-weight:700; color:var(--text-primary);"></span>
              </div>
            </div>
            <div style="display:flex; gap:12px;">
              <button class="btn btn-secondary" id="btnCancelDelete" style="flex:1; height:44px; font-size:14px; background:#F3F4F6; color:#4B5563; border-color:#E5E7EB;">Batal</button>
              <button class="btn btn-danger" id="btnConfirmDelete" style="flex:1; height:44px; font-size:14px;"><svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"/></svg> Ya, Hapus</button>
            </div>
          </div>
        </div>
      </div>
    `;
    document.body.insertAdjacentHTML('beforeend', modalHTML);

    getE("btnCancelDelete").addEventListener("click", () => {
      getE("confirmModal").classList.remove("show");
      deleteCallback = null;
    });

    getE("btnConfirmDelete").addEventListener("click", async () => {
      const btn = getE("btnConfirmDelete");
      btn.disabled = true;
      btn.innerHTML = "Menghapus...";
      if (deleteCallback) await deleteCallback();
      getE("confirmModal").classList.remove("show");
      btn.disabled = false;
      btn.innerHTML = `<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"/></svg> Ya, Hapus`;
    });
  }

  window.removeKader = (id, name, posyandu) => {
    initConfirmModal();
    getE("confirmDataName").textContent = name;
    getE("confirmDataPosyandu").textContent = posyandu;
    getE("confirmModal").classList.add("show");

    deleteCallback = async () => {
      try {
        await window.apiFetch(`kader/${id}`, { method: "DELETE" });
        window.showToast(`Kader berhasil dihapus.`);
        await loadData();
      } catch (e) {
        window.showToast(e.message, "error");
      }
    };
  };

});
