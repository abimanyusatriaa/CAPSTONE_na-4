document.addEventListener("DOMContentLoaded", async () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const urlParams = new URLSearchParams(window.location.search);
  const editId = urlParams.get("id");
  const isEdit = !!editId;

  const getE = (id) => document.getElementById(id);

  // DOM Elements
  const pageWrapper = getE("pageWrapper");
  const pageTitle = getE("pageTitle");
  const pageDesc = getE("pageDesc");
  const breadcrumb = getE("pageBreadcrumb");
  const posyanduSel = getE("field_posyandu_id");
  const fieldWilayah = getE("field_wilayah_kerja");
  const fieldNik = getE("field_nik");
  const fieldPassword = getE("field_password");
  const labelPassword = getE("label_password");
  const hintPassword = getE("hint_password");
  const btnSubmit = getE("btnSubmit");

  let posyanduMap = {};
  let currentKaderData = null;

  // Set default tanggal bergabung for create
  if (!isEdit) {
    const today = new Date().toISOString().split("T")[0];
    getE("field_tanggal_bergabung").value = today;
  }

  // Load Posyandu Options grouped by Kalurahan
  try {
    await window.Wilayah.loadWilayah();
    window.Wilayah.populatePosyanduSelect(posyanduSel, "", {
      placeholder: "Pilih Unit Posyandu",
      grouped: true,
      showKeterangan: false,
    });
    window.Wilayah.getAllPosyandus().forEach(p => {
      posyanduMap[p.id] = p;
    });
  } catch (e) {
    console.error("Gagal memuat daftar wilayah/posyandu:", e);
  }

  function syncKalurahanFromPosyandu() {
    const p = window.Wilayah.getPosyanduById(posyanduSel.value);
    fieldWilayah.value = p?.kalurahan?.nama || "";
  }

  // Auto-populate Kalurahan (readonly) when Posyandu changed
  posyanduSel.addEventListener("change", syncKalurahanFromPosyandu);

  // Setup UI mode
  if (isEdit) {
    pageWrapper.classList.remove("mode-create");
    pageWrapper.classList.add("mode-edit");

    breadcrumb.innerHTML = `Kelola Pengguna / <a href="kader.html">Data Kader</a> / <span>Edit Profil Kader</span>`;
    pageTitle.textContent = "Edit Data Kader";
    pageDesc.textContent = "Perbarui data diri, penugasan wilayah, dan status keanggotaan kader.";

    getE("editProfileHeader").style.display = "flex";
    btnSubmit.innerHTML = `<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><path d="M19 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11l5 5v11a2 2 0 0 1-2 2z"/><polyline points="17 21 17 13 7 13 7 21"/><polyline points="7 3 7 8 15 8"/></svg> Simpan Perubahan`;

    // Password is optional during edit
    fieldPassword.required = false;
    labelPassword.innerHTML = `Kata Sandi Baru <span class="text-muted" style="font-weight:normal">(opsional)</span>`;
    hintPassword.textContent = "Biarkan kosong jika tidak ingin mengubah kata sandi kader.";

    await loadKaderDetail(editId);
    setupEditActionButtons();
  } else {
    pageWrapper.classList.add("mode-create");
    pageWrapper.classList.remove("mode-edit");
  }

  // Load Kader Detail
  async function loadKaderDetail(id) {
    try {
      const res = await window.apiFetch(`kader/${id}`);
      const kader = window.unwrap(res);
      if (!kader) throw new Error("Data kader tidak ditemukan");

      currentKaderData = kader;

      getE("field_name").value = kader.name || "";
      getE("field_nik").value = kader.nik || "";
      getE("field_email").value = kader.email || "";
      getE("field_no_telepon").value = kader.no_telepon || "";
      posyanduSel.value = kader.posyandu_id || "";
      const pObj = window.Wilayah.getPosyanduById(kader.posyandu_id);
      getE("field_wilayah_kerja").value = pObj?.kalurahan?.nama || kader.posyandu?.kalurahan?.nama || kader.posyandu?.kelurahan || "";
      getE("field_tanggal_bergabung").value = kader.tanggal_bergabung ? kader.tanggal_bergabung.substring(0, 10) : "";
      getE("field_status_aktif").value = kader.status_aktif || "aktif";
      getE("field_alamat").value = kader.alamat || "";

      // Header info
      getE("epName").textContent = kader.name || "—";
      const initials = (kader.name || "KD")
        .split(" ")
        .map(w => w[0])
        .slice(0, 2)
        .join("")
        .toUpperCase();
      getE("epAvatar").textContent = initials;
      getE("epSub").textContent = `NIK: ${kader.nik || "—"} • Bergabung sejak ${window.formatDate(kader.tanggal_bergabung)}`;

      updateSidebarAndBadgeStatus(kader);
    } catch (err) {
      window.showToast("Gagal mengambil data kader: " + err.message, "error");
    }
  }

  function updateSidebarAndBadgeStatus(kader) {
    const isAktif = kader.status_aktif === "aktif";
    const statusText = isAktif ? "Aktif" : "Tidak Aktif";

    // Header badges
    const statusBadge = getE("epStatusBadge");
    statusBadge.textContent = statusText;
    statusBadge.className = isAktif ? "badge badge-success" : "badge badge-muted";

    const posBadge = getE("epPosyanduBadge");
    posBadge.textContent = kader.posyandu ? window.Wilayah.getPosyanduLabel(kader.posyandu) : "Unit Posyandu";

    // Side widget
    const swAlert = getE("swStatusAlert");
    swAlert.className = `status-alert ${isAktif ? "aktif" : "tidak_aktif"}`;
    getE("swStatusText").textContent = statusText;
    getE("swStatusSub").textContent = isAktif ? "Kader aktif terverifikasi" : "Status kader dinonaktifkan";

    getE("swKunjunganVal").textContent = `${kader.kunjungan_bulan_ini ?? 0} kunjungan`;
    getE("swBalitaVal").textContent = `${kader.balita_ditangani ?? 0} balita`;
    getE("swWilayahVal").textContent = kader.posyandu?.kalurahan?.nama || kader.posyandu?.kelurahan || window.Wilayah.getPosyanduById(kader.posyandu_id)?.kalurahan?.nama || "—";

    // Button label
    const labelToggle = getE("labelToggleStatus");
    if (labelToggle) {
      labelToggle.textContent = isAktif ? "Nonaktifkan Kader" : "Aktifkan Kembali Kader";
    }
  }

  function setupEditActionButtons() {
    const btnReset = getE("btnResetPassword");
    const btnToggle = getE("btnToggleStatus");

    if (btnReset) {
      btnReset.addEventListener("click", async () => {
        if (!confirm(`Apakah Anda yakin ingin mereset kata sandi kader "${currentKaderData?.name}"?\nKata sandi baru akan diatur ke default "password123".`)) {
          return;
        }

        btnReset.disabled = true;
        btnReset.textContent = "Mereset...";
        try {
          const res = await window.apiFetch(`kader/${editId}/reset-password`, {
            method: "POST",
            body: JSON.stringify({ password: "password123" }),
          });
          window.showToast(res.message || "Kata sandi kader berhasil direset menjadi 'password123'.");
        } catch (err) {
          window.showToast("Gagal mereset kata sandi: " + err.message, "error");
        } finally {
          btnReset.disabled = false;
          btnReset.innerHTML = `<svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg> Reset Kata Sandi`;
        }
      });
    }

    if (btnToggle) {
      btnToggle.addEventListener("click", async () => {
        const isCurrentlyAktif = currentKaderData?.status_aktif === "aktif";
        const actionWord = isCurrentlyAktif ? "menonaktifkan" : "mengaktifkan kembali";

        if (!confirm(`Apakah Anda yakin ingin ${actionWord} kader "${currentKaderData?.name}"?`)) {
          return;
        }

        btnToggle.disabled = true;
        try {
          const res = await window.apiFetch(`kader/${editId}/toggle-status`, {
            method: "POST",
          });
          window.showToast(res.message || "Status kader berhasil diperbarui.");
          if (res.data) {
            currentKaderData.status_aktif = res.data.status_aktif;
            getE("field_status_aktif").value = res.data.status_aktif;
            updateSidebarAndBadgeStatus(currentKaderData);
          }
        } catch (err) {
          window.showToast("Gagal mengubah status: " + err.message, "error");
        } finally {
          btnToggle.disabled = false;
        }
      });
    }
  }

  // Form Submit
  getE("kaderForm").addEventListener("submit", async (e) => {
    e.preventDefault();

    const nikVal = fieldNik.value.trim();
    if (!/^\d{16}$/.test(nikVal)) {
      window.showToast("NIK harus berupa 16 digit angka.", "error");
      fieldNik.focus();
      return;
    }

    btnSubmit.disabled = true;
    const originalText = btnSubmit.innerHTML;
    btnSubmit.textContent = "Menyimpan...";

    const selPos = window.Wilayah.getPosyanduById(posyanduSel.value);
    const kalNama = selPos?.kalurahan?.nama || fieldWilayah.value.trim();

    const payload = {
      name: getE("field_name").value.trim(),
      nik: nikVal,
      email: getE("field_email").value.trim(),
      no_telepon: getE("field_no_telepon").value.trim(),
      posyandu_id: posyanduSel.value,
      wilayah_kerja: kalNama,
      tanggal_bergabung: getE("field_tanggal_bergabung").value,
      status_aktif: getE("field_status_aktif").value,
      alamat: getE("field_alamat").value.trim() || null,
    };

    if (!isEdit) {
      payload.password = fieldPassword.value;
    } else if (fieldPassword.value.trim()) {
      payload.password = fieldPassword.value.trim();
    }

    try {
      const endpoint = isEdit ? `kader/${editId}` : "kader";
      const method = isEdit ? "PUT" : "POST";
      const res = await window.apiFetch(endpoint, {
        method,
        body: JSON.stringify(payload),
      });

      window.showToast(`Data kader berhasil ${isEdit ? "diperbarui" : "ditambahkan"}!`);
      setTimeout(() => {
        window.location.href = "kader.html";
      }, 1200);
    } catch (err) {
      window.showToast(err.message, "error");
      btnSubmit.disabled = false;
      btnSubmit.innerHTML = originalText;
    }
  });
});
