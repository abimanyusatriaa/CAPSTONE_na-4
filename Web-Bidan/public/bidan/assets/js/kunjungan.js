document.addEventListener("DOMContentLoaded", async () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const getE = (id) => document.getElementById(id);
  const currentUser = window.getUser();
  const isKader = currentUser.role === "kader";
  const isBidan = currentUser.role === "bidan";
  const isAdmin = currentUser.role === "admin";

  let posyanduList = [];
  let posyanduNamesSet = new Set();
  let kaderMap = {};
  let currentRecords = [];
  let modalMode = "create";
  let activeEditId = null;
  let cancelTargetId = null;

  // DOM Elements
  const tbody = getE("dataRows");
  const modal = getE("dataModal");
  const modalTitle = getE("modalTitle");
  const dataForm = getE("dataForm");
  const addButton = getE("addButton");
  const refreshButton = getE("refreshButton");
  const fieldKader = getE("field_kader_id");
  const fieldPosyanduDisplay = getE("field_posyandu_display");
  const fieldPosyanduId = getE("field_posyandu_id");
  const fieldLokasi = getE("field_lokasi");
  const fieldTanggal = getE("field_tanggal_kunjungan");
  const fieldStatus = getE("field_status");
  const groupStatusEdit = getE("group_status_edit");
  const fieldKeterangan = getE("field_keterangan");
  const saveButton = getE("saveButton");

  // Filters
  const searchInput = getE("searchInput");
  const filterStatus = getE("filterStatus");
  const filterKalurahan = getE("filterKalurahan");
  const filterPosyandu = getE("filterPosyandu");
  const filterTanggalDari = getE("filterTanggalDari");
  const filterTanggalSampai = getE("filterTanggalSampai");
  const btnResetFilter = getE("btnResetFilter");

  // Cancel Confirmation Modal
  const cancelModal = getE("cancelConfirmModal");
  const cancelModalKader = getE("cancelModalKader");
  const cancelModalTanggal = getE("cancelModalTanggal");
  const btnAbortCancel = getE("btnAbortCancel");
  const btnDoCancel = getE("btnDoCancel");

  // Show Add button for Bidan and Admin
  if (isBidan || isAdmin) {
    if (addButton) addButton.style.display = "inline-flex";
  }

  // Hide Kalurahan & Posyandu filter for Kader since they are scoped to their own
  if (isKader && getE("groupFilterKalurahan")) {
    getE("groupFilterKalurahan").style.display = "none";
  }
  if (isKader && getE("groupFilterPosyandu")) {
    getE("groupFilterPosyandu").style.display = "none";
  }

  // 1. Initial Data Fetching (Posyandu & Kader)
  await loadReferenceData();
  await loadKunjunganList();
  updateFilterVisuals();

  async function loadReferenceData() {
    try {
      await window.Wilayah.loadWilayah();
      posyanduList = window.Wilayah.getAllPosyandus();
      posyanduNamesSet = new Set(posyanduList.map(p => (p.label || "").trim().toLowerCase()));

      // Populate cascading Kalurahan -> Posyandu filter
      if (filterKalurahan) {
        window.Wilayah.populateKalurahanSelect(filterKalurahan, {
          placeholder: "Semua Kalurahan",
        });
      }
      if (filterPosyandu) {
        window.Wilayah.populatePosyanduSelect(filterPosyandu, "", {
          placeholder: "Semua Posyandu",
          grouped: true,
        });
      }
      updateFilterVisuals();

      // Populate form lokasi dropdown grouped per kalurahan, value = label tidak ambigu
      if (fieldLokasi) {
        window.Wilayah.populatePosyanduSelect(fieldLokasi, "", {
          placeholder: "Pilih Lokasi dari Daftar Posyandu",
          grouped: true,
          valueKey: "label",
        });
      }

      // Active Kaders only for form assignment
      const resKad = await window.apiFetch("kader");
      const allKaders = window.toArray(window.unwrap(resKad));
      const activeKaders = allKaders.filter(k => k.status_aktif === "aktif");

      kaderMap = {};
      activeKaders.forEach(k => { kaderMap[k.id] = k; });

      if (fieldKader) {
        fieldKader.innerHTML = '<option value="">Pilih Kader Aktif</option>' +
          activeKaders.map(k => {
            const posLabel = window.Wilayah.getPosyanduLabel(k.posyandu || k.posyandu_id);
            return `<option value="${k.id}">${window.esc(k.name)} — ${window.esc(posLabel)}</option>`;
          }).join("");
      }
    } catch (e) {
      console.error("Gagal memuat data referensi:", e);
    }
  }

  // Auto-fill Posyandu and default Lokasi when Kader changed
  fieldKader?.addEventListener("change", () => {
    const kid = fieldKader.value;
    const k = kaderMap[kid];
    if (k) {
      const posLabel = window.Wilayah.getPosyanduLabel(k.posyandu || k.posyandu_id);
      fieldPosyanduDisplay.value = posLabel;
      fieldPosyanduId.value = k.posyandu_id || "";

      // Default Lokasi to kader's posyandu label if not already changed
      if (modalMode === "create" || !fieldLokasi.value) {
        fieldLokasi.value = posLabel;
      }
    } else {
      fieldPosyanduDisplay.value = "";
      fieldPosyanduId.value = "";
    }
    clearError("kader_id");
    clearError("posyandu_id");
  });

  // 2. Load Kunjungan List
  async function loadKunjunganList() {
    tbody.innerHTML = '<tr><td colspan="7" class="empty-state">Memuat data jadwal kunjungan...</td></tr>';

    try {
      const params = new URLSearchParams();
      if (filterStatus?.value) params.set("status", filterStatus.value);
      if (filterKalurahan?.value) params.set("kalurahan_id", filterKalurahan.value);
      if (filterPosyandu?.value) params.set("posyandu_id", filterPosyandu.value);
      if (filterTanggalDari?.value) params.set("tanggal_dari", filterTanggalDari.value);
      if (filterTanggalSampai?.value) params.set("tanggal_sampai", filterTanggalSampai.value);
      if (searchInput?.value.trim()) params.set("search", searchInput.value.trim());

      const res = await window.apiFetch(`kunjungan?${params.toString()}`);
      currentRecords = window.toArray(window.unwrap(res));

      updateStats(currentRecords);
      renderTable(currentRecords);
    } catch (err) {
      tbody.innerHTML = `<tr><td colspan="7" class="empty-state" style="color:var(--danger)">Gagal memuat jadwal: ${window.esc(err.message)}</td></tr>`;
    }
  }

  function updateStats(records) {
    const total = records.length;
    const terjadwal = records.filter(r => r.status === "terjadwal").length;
    const selesai = records.filter(r => r.status === "selesai").length;
    const dibatalkan = records.filter(r => r.status === "dibatalkan").length;

    if (getE("statTotal")) getE("statTotal").textContent = total;
    if (getE("statTerjadwal")) getE("statTerjadwal").textContent = terjadwal;
    if (getE("statSelesai")) getE("statSelesai").textContent = selesai;
    if (getE("statDibatalkan")) getE("statDibatalkan").textContent = dibatalkan;
  }

  function renderTable(records) {
    if (!records.length) {
      tbody.innerHTML = '<tr><td colspan="7" class="empty-state"><p>Tidak ada jadwal kunjungan ditemukan.</p></td></tr>';
      return;
    }

    tbody.innerHTML = records.map(r => {
      const posNama = r.posyandu ? window.Wilayah.getPosyanduLabel(r.posyandu) : "—";
      const kaderNama = r.kader ? r.kader.name : "—";
      const kaderNik = r.kader?.nik ? `NIK: ${r.kader.nik}` : "";
      const bidanNama = r.bidan ? r.bidan.name : "Bidan Puskesmas";

      // Date formatting
      const dateObj = new Date(r.tanggal_kunjungan);
      const dayName = dateObj.toLocaleDateString("id-ID", { weekday: "short" });
      const dateFormatted = window.formatDate(r.tanggal_kunjungan);

      // Time formatting
      const tMulai = r.waktu_mulai ? r.waktu_mulai.substring(0, 5) : "";
      const tSelesai = r.waktu_selesai ? r.waktu_selesai.substring(0, 5) : "";
      const timeText = tMulai ? `${tMulai} - ${tSelesai || "selesai"} WIB` : "—";

      // Location & legacy free-text detection
      const lokasiStr = (r.lokasi || "").trim();
      const isLegacyFreeText = lokasiStr && !posyanduNamesSet.has(lokasiStr.toLowerCase());

      let lokasiHtml = `<div style="font-weight:700; color:var(--text-primary); font-size:13px;">${window.esc(posNama)}</div>`;
      if (lokasiStr && isLegacyFreeText) {
        lokasiHtml += `<div style="font-size:12px; color:var(--text-secondary); margin-top:2px;">
          ${window.esc(lokasiStr)}
          <span class="badge-legacy-loc" title="Lokasi belum sesuai pilihan posyandu standar">⚠️ perlu diperbarui</span>
        </div>`;
      } else if (lokasiStr && lokasiStr.toLowerCase() !== posNama.toLowerCase()) {
        lokasiHtml += `<div style="font-size:11px; color:var(--text-muted); margin-top:2px;">Lokasi: ${window.esc(lokasiStr)}</div>`;
      }

      // Status Badge (Abu-abu untuk dibatalkan, kuning terjadwal, hijau selesai)
      let statusBadge = "";
      if (r.status === "selesai") {
        statusBadge = `<span class="badge badge-success"><span class="badge-dot"></span>Selesai</span>`;
      } else if (r.status === "berlangsung") {
        statusBadge = `<span class="badge badge-info"><span class="badge-dot"></span>Berlangsung</span>`;
      } else if (r.status === "dibatalkan") {
        statusBadge = `<span class="badge badge-muted"><span class="badge-dot"></span>Dibatalkan</span>`;
      } else {
        statusBadge = `<span class="badge badge-warning"><span class="badge-dot"></span>Terjadwal</span>`;
      }

      // Action buttons inside card group
      let actionButtons = "";
      if (isBidan || isAdmin) {
        let buttonsHtml = "";

        // Edit button
        buttonsHtml += `
          <button type="button" class="act-btn act-btn-edit" onclick="window.editKunjungan(${r.id})" title="Ubah Jadwal Kunjungan">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
          </button>
        `;

        // Mark complete button (if not already completed or cancelled)
        if (r.status !== "selesai" && r.status !== "dibatalkan") {
          buttonsHtml += `
            <button type="button" class="act-btn act-btn-done" onclick="window.selesaikanKunjungan(${r.id})" title="Tandai Kunjungan Selesai">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="20 6 9 17 4 12"/></svg>
            </button>
          `;
        }

        // Cancel button (if not already cancelled or completed)
        if (r.status !== "dibatalkan" && r.status !== "selesai") {
          buttonsHtml += `
            <button type="button" class="act-btn act-btn-cancel" onclick="window.confirmCancelKunjungan(${r.id}, '${kaderNama.replace(/'/g, "\\'")}', '${dateFormatted}')" title="Batalkan Jadwal Kunjungan">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="4.93" y1="4.93" x2="19.07" y2="19.07"/></svg>
            </button>
          `;
        }

        actionButtons = `<div class="action-card-group">${buttonsHtml}</div>`;
      } else if (isKader && (r.status === "terjadwal" || r.status === "berlangsung")) {
        // Kader can mark their own visit as complete
        actionButtons = `
          <div class="action-card-group">
            <button type="button" class="btn btn-sm btn-primary" style="font-size:11px; padding:4px 10px; font-weight:600;" onclick="window.selesaikanKunjungan(${r.id})">
              Tandai Selesai
            </button>
          </div>
        `;
      } else {
        actionButtons = `<span style="font-size:11px; color:var(--text-muted)">—</span>`;
      }

      return `<tr>
        <td style="padding-left:24px;">
          <div class="kunjungan-date-badge">
            <span class="kunjungan-date-main">${dateFormatted}</span>
            <span class="kunjungan-date-sub">${dayName}</span>
          </div>
        </td>
        <td>
          <span class="kunjungan-time-text">${timeText}</span>
        </td>
        <td>${lokasiHtml}</td>
        <td>
          <div style="font-weight:600; color:var(--text-primary); font-size:13px;">${window.esc(kaderNama)}</div>
          <div style="font-size:11px; color:var(--text-muted);">${window.esc(kaderNik)}</div>
        </td>
        <td>
          <div style="font-weight:600; color:var(--text-primary); font-size:13px;">${window.esc(bidanNama)}</div>
          <div style="font-size:11px; color:var(--text-muted); margin-top:2px;">Bidan Puskesmas</div>
        </td>
        <td style="text-align:center;">${statusBadge}</td>
        <td style="text-align:center;">
          <div class="table-actions" style="justify-content:center;">
            ${actionButtons}
          </div>
        </td>
      </tr>`;
    }).join("");
  }

  // 3. Filter Listeners & Dynamic Styling
  function updateFilterVisuals() {
    if (filterStatus) {
      if (!filterStatus.value) filterStatus.classList.add("is-empty");
      else filterStatus.classList.remove("is-empty");
    }
    if (filterKalurahan) {
      if (!filterKalurahan.value) filterKalurahan.classList.add("is-empty");
      else filterKalurahan.classList.remove("is-empty");
    }
    if (filterPosyandu) {
      if (!filterPosyandu.value) filterPosyandu.classList.add("is-empty");
      else filterPosyandu.classList.remove("is-empty");
    }
    if (filterTanggalDari) {
      if (filterTanggalDari.value) filterTanggalDari.classList.add("has-value");
      else filterTanggalDari.classList.remove("has-value");
    }
    if (filterTanggalSampai) {
      if (filterTanggalSampai.value) filterTanggalSampai.classList.add("has-value");
      else filterTanggalSampai.classList.remove("has-value");
    }
  }

  filterKalurahan?.addEventListener("change", () => {
    const kalId = filterKalurahan.value;
    if (filterPosyandu) {
      window.Wilayah.populatePosyanduSelect(filterPosyandu, kalId, {
        placeholder: "Semua Posyandu",
        grouped: true,
      });
      filterPosyandu.value = "";
    }
    updateFilterVisuals();
    loadKunjunganList();
  });

  [filterStatus, filterPosyandu, filterTanggalDari, filterTanggalSampai].forEach(el => {
    el?.addEventListener("change", () => {
      updateFilterVisuals();
      loadKunjunganList();
    });
    el?.addEventListener("input", updateFilterVisuals);
  });

  searchInput?.addEventListener("input", debounce(loadKunjunganList, 300));

  btnResetFilter?.addEventListener("click", () => {
    if (filterStatus) filterStatus.value = "";
    if (filterKalurahan) filterKalurahan.value = "";
    if (filterPosyandu) {
      window.Wilayah.populatePosyanduSelect(filterPosyandu, "", {
        placeholder: "Semua Posyandu",
        grouped: true,
      });
      filterPosyandu.value = "";
    }
    if (filterTanggalDari) filterTanggalDari.value = "";
    if (filterTanggalSampai) filterTanggalSampai.value = "";
    if (searchInput) searchInput.value = "";
    updateFilterVisuals();
    loadKunjunganList();
  });

  refreshButton?.addEventListener("click", () => {
    updateFilterVisuals();
    loadKunjunganList();
    window.showToast("Data kunjungan disegarkan.");
  });

  // 4. Form Modal Handlers
  function openModal(mode, data = null) {
    modalMode = mode;
    activeEditId = data?.id || null;
    clearAllErrors();

    if (mode === "create") {
      modalTitle.textContent = "Tambah Jadwal Kunjungan";
      saveButton.textContent = "Simpan Jadwal";
      groupStatusEdit.style.display = "none";

      dataForm.reset();
      fieldPosyanduDisplay.value = "";
      fieldPosyanduId.value = "";

      // Default date to today, set min date to today for create
      const todayStr = new Date().toISOString().split("T")[0];
      fieldTanggal.min = todayStr;
      fieldTanggal.value = todayStr;
    } else {
      modalTitle.textContent = "Ubah Jadwal Kunjungan";
      saveButton.textContent = "Simpan Perubahan";
      groupStatusEdit.style.display = "block";
      fieldTanggal.removeAttribute("min"); // Allow original date on edit

      fieldKader.value = data.kader_id || "";
      fieldPosyanduId.value = data.posyandu_id || "";
      fieldPosyanduDisplay.value = data.posyandu ? window.Wilayah.getPosyanduLabel(data.posyandu) : "";
      fieldLokasi.value = data.lokasi || (data.posyandu ? window.Wilayah.getPosyanduLabel(data.posyandu) : "");
      fieldTanggal.value = data.tanggal_kunjungan ? data.tanggal_kunjungan.substring(0, 10) : "";
      fieldStatus.value = data.status || "terjadwal";
      fieldKeterangan.value = data.keterangan || "";
    }

    modal.classList.add("show");
  }

  function closeModal() {
    modal.classList.remove("show");
    clearAllErrors();
    activeEditId = null;
  }

  addButton?.addEventListener("click", () => openModal("create"));
  getE("closeModal")?.addEventListener("click", closeModal);
  getE("cancelModal")?.addEventListener("click", closeModal);

  // 5. Form Submission with Validation
  dataForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAllErrors();

    // Client-side validation
    let hasError = false;

    if (!fieldKader.value) {
      showError("kader_id", "Kader yang bertugas wajib dipilih.");
      hasError = true;
    }
    if (!fieldPosyanduId.value) {
      showError("posyandu_id", "Posyandu kader belum terisi.");
      hasError = true;
    }
    if (!fieldLokasi.value) {
      showError("lokasi", "Lokasi kunjungan wajib dipilih dari daftar Posyandu.");
      hasError = true;
    }
    if (!fieldTanggal.value) {
      showError("tanggal_kunjungan", "Tanggal kunjungan wajib diisi.");
      hasError = true;
    } else if (modalMode === "create") {
      const todayStr = new Date().toISOString().split("T")[0];
      if (fieldTanggal.value < todayStr) {
        showError("tanggal_kunjungan", "Tanggal jadwal kunjungan baru tidak boleh di masa lalu.");
        hasError = true;
      }
    }

    if (hasError) return;

    saveButton.disabled = true;
    const origText = saveButton.textContent;
    saveButton.textContent = "Menyimpan...";

    const payload = {
      kader_id: parseInt(fieldKader.value, 10),
      posyandu_id: parseInt(fieldPosyanduId.value, 10),
      lokasi: fieldLokasi.value.trim(),
      tanggal_kunjungan: fieldTanggal.value,
      keterangan: fieldKeterangan.value.trim() || null,
    };

    if (modalMode === "edit") {
      payload.status = fieldStatus.value;
    }

    try {
      const endpoint = modalMode === "edit" ? `kunjungan/${activeEditId}` : "kunjungan";
      const method = modalMode === "edit" ? "PUT" : "POST";

      await window.apiFetch(endpoint, {
        method,
        body: JSON.stringify(payload),
      });

      window.showToast(`Jadwal kunjungan berhasil ${modalMode === "edit" ? "diperbarui" : "dibuat"}!`);
      closeModal();
      await loadKunjunganList();
    } catch (err) {
      // Server validation handling
      if (err.errors) {
        Object.entries(err.errors).forEach(([field, msgs]) => {
          showError(field, msgs[0]);
        });
      } else {
        window.showToast(err.message, "error");
      }
    } finally {
      saveButton.disabled = false;
      saveButton.textContent = origText;
    }
  });

  // Global Actions
  window.editKunjungan = (id) => {
    const k = currentRecords.find(item => item.id === id);
    if (!k) {
      window.showToast("Jadwal tidak ditemukan", "error");
      return;
    }
    openModal("edit", k);
  };

  window.selesaikanKunjungan = async (id) => {
    if (!confirm("Tandai jadwal kunjungan ini sebagai 'Selesai'?")) return;
    try {
      await window.apiFetch(`kunjungan/${id}/selesaikan`, { method: "POST" });
      window.showToast("Jadwal kunjungan ditandai selesai.");
      await loadKunjunganList();
    } catch (err) {
      window.showToast(err.message, "error");
    }
  };

  window.confirmCancelKunjungan = (id, kaderName, tanggalFormatted) => {
    cancelTargetId = id;
    cancelModalKader.textContent = kaderName;
    cancelModalTanggal.textContent = tanggalFormatted;
    cancelModal.classList.add("show");
  };

  btnAbortCancel?.addEventListener("click", () => {
    cancelModal.classList.remove("show");
    cancelTargetId = null;
  });

  btnDoCancel?.addEventListener("click", async () => {
    if (!cancelTargetId) return;
    btnDoCancel.disabled = true;
    btnDoCancel.textContent = "Membatalkan...";

    try {
      await window.apiFetch(`kunjungan/${cancelTargetId}/batalkan`, { method: "POST" });
      window.showToast("Jadwal kunjungan telah dibatalkan.");
      cancelModal.classList.remove("show");
      cancelTargetId = null;
      await loadKunjunganList();
    } catch (err) {
      window.showToast(err.message, "error");
    } finally {
      btnDoCancel.disabled = false;
      btnDoCancel.textContent = "Ya, Batalkan";
    }
  });

  // Helper Functions
  function showError(field, msg) {
    const errEl = getE(`err_${field}`);
    const inputEl = getE(`field_${field}`);
    if (errEl) {
      errEl.textContent = msg;
      errEl.classList.add("show");
    }
    if (inputEl) {
      inputEl.classList.add("is-invalid");
    }
  }

  function clearError(field) {
    const errEl = getE(`err_${field}`);
    const inputEl = getE(`field_${field}`);
    if (errEl) {
      errEl.textContent = "";
      errEl.classList.remove("show");
    }
    if (inputEl) {
      inputEl.classList.remove("is-invalid");
    }
  }

  function clearAllErrors() {
    document.querySelectorAll(".field-error").forEach(el => {
      el.textContent = "";
      el.classList.remove("show");
    });
    document.querySelectorAll(".form-control.is-invalid").forEach(el => {
      el.classList.remove("is-invalid");
    });
  }

  function debounce(func, wait) {
    let timeout;
    return (...args) => {
      clearTimeout(timeout);
      timeout = setTimeout(() => func.apply(this, args), wait);
    };
  }
});
