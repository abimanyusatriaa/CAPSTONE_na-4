document.addEventListener("DOMContentLoaded", async () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const urlParams = new URLSearchParams(window.location.search);
  const editId = urlParams.get("id");
  const isEdit = !!editId;

  const getE = (id) => document.getElementById(id);

  // DOM Elements
  const form = getE("anakForm");
  const pageWrapper = getE("pageWrapper");
  const pageTitle = getE("pageTitle");
  const pageDesc = getE("pageDesc");
  const breadcrumb = getE("pageBreadcrumb");
  const kalurahanSel = getE("field_kalurahan_id");
  const dusunSel = getE("field_dusun_id");
  const posyanduSel = getE("field_posyandu_id");
  const posyanduHint = getE("posyanduHint");
  const tglLahirInput = getE("field_tanggal_lahir");

  // Batasi tanggal lahir maksimal hari ini
  const now = new Date();
  const todayStr = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`;
  if (tglLahirInput) {
    tglLahirInput.max = todayStr;
  }

  // Load master wilayah sekali (cache di memori)
  try {
    await window.Wilayah.loadWilayah();
    window.Wilayah.populateKalurahanSelect(kalurahanSel, {
      placeholder: "Pilih kalurahan",
    });
  } catch (e) {
    console.error("Wilayah load error", e);
    window.showToast("Gagal memuat daftar wilayah: " + e.message, "error");
  }

  function applyKalurahanState(kalId, selectedDusunId = "", selectedPosyanduId = "") {
    const kal = window.Wilayah.getKalurahanById(kalId);

    if (!kal) {
      dusunSel.innerHTML = '<option value="">Pilih kalurahan terlebih dahulu</option>';
      dusunSel.disabled = true;
      dusunSel.value = "";

      posyanduSel.innerHTML = '<option value="">Pilih kalurahan terlebih dahulu</option>';
      posyanduSel.disabled = true;
      posyanduSel.value = "";

      posyanduHint.style.display = "none";
      posyanduHint.textContent = "";
      return;
    }

    // Isi dusun milik kalurahan tersebut
    window.Wilayah.populateDusunSelect(dusunSel, kal.id, {
      placeholder: "Pilih dusun",
      selectedValue: selectedDusunId,
    });

    if (kal.mode_posyandu === "terikat_dusun") {
      // Balecatur: posyandu diisi otomatis dari dusun & dikunci
      window.Wilayah.populatePosyanduSelect(posyanduSel, kal.id, {
        placeholder: "Pilih dusun terlebih dahulu",
        grouped: false,
        showKeterangan: false,
        selectedValue: "",
      });
      posyanduSel.disabled = true;
      posyanduHint.textContent = `Posyandu mengikuti dusun (${kal.nama})`;
      posyanduHint.style.display = "block";

      if (selectedDusunId) {
        syncPosyanduFromDusun(selectedDusunId);
      } else if (selectedPosyanduId) {
        posyanduSel.value = String(selectedPosyanduId);
      }
    } else {
      // Ambarketawang: mode bebas, tampilkan semua posyandu dengan keterangan wilayah
      window.Wilayah.populatePosyanduSelect(posyanduSel, kal.id, {
        placeholder: "Pilih posyandu",
        grouped: false,
        showKeterangan: true,
        selectedValue: selectedPosyanduId,
      });
      posyanduSel.disabled = false;
      posyanduHint.textContent = `Pilih posyandu sesuai wilayah pelayanan di Kalurahan ${kal.nama}.`;
      posyanduHint.style.display = "block";
    }
  }

  function syncPosyanduFromDusun(dusunId) {
    const kal = window.Wilayah.getKalurahanById(kalurahanSel.value);
    if (!kal || kal.mode_posyandu !== "terikat_dusun") return;

    const dusun = window.Wilayah.getDusunById(dusunId);
    const linkedPosIds = dusun?.posyandu_ids || [];

    if (linkedPosIds.length > 0) {
      posyanduSel.value = String(linkedPosIds[0]);
      posyanduSel.disabled = true;
      posyanduHint.textContent = `Posyandu mengikuti dusun (${kal.nama})`;
      posyanduHint.style.display = "block";
    } else {
      posyanduSel.value = "";
      posyanduSel.disabled = true;
    }
  }

  // Event ganti Kalurahan -> reset dusun & posyandu
  kalurahanSel.addEventListener("change", () => {
    window.Wilayah.clearFieldErrors(form);
    applyKalurahanState(kalurahanSel.value, "", "");
  });

  // Event ganti Dusun -> auto-isi & kunci posyandu jika mode terikat_dusun
  dusunSel.addEventListener("change", () => {
    window.Wilayah.clearFieldErrors(form);
    syncPosyanduFromDusun(dusunSel.value);
  });

  posyanduSel.addEventListener("change", () => {
    window.Wilayah.clearFieldErrors(form);
  });

  // Setup UI for mode
  if (isEdit) {
    pageWrapper.classList.remove("mode-create");
    pageWrapper.classList.add("mode-edit");

    breadcrumb.innerHTML = `<a href="monitoring.html" style="color:var(--text-muted);text-decoration:none;">Data & Monitoring</a> / <a href="monitoring-detail.html?id=${editId}" style="color:var(--text-muted);text-decoration:none;">Detail Anak</a> / <span>Edit Profil</span>`;
    pageTitle.textContent = "Edit Data Profil Anak";
    pageDesc.textContent = "Perbarui informasi detail identitas anak dan orang tua/wali.";
    getE("btnSubmit").innerHTML = "Simpan Perubahan";

    await loadAnakData(editId);
  } else {
    breadcrumb.innerHTML = `<a href="monitoring.html" style="color:var(--text-muted);text-decoration:none;">Data & Monitoring</a> / <span>Tambah Anak Baru</span>`;
    pageWrapper.classList.add("mode-create");
    pageWrapper.classList.remove("mode-edit");
  }

  // Cancel Button
  getE("btnCancel")?.addEventListener("click", () => {
    if (isEdit) {
      window.location.href = `monitoring-detail.html?id=${editId}`;
    } else {
      window.location.href = "monitoring.html";
    }
  });

  // Map API field keys -> form DOM elements for 422 inline errors
  const fieldElementMap = {
    nama: () => getE("field_nama"),
    jenis_kelamin: () => getE("jk_l"),
    tanggal_lahir: () => getE("field_tanggal_lahir"),
    nama_orang_tua: () => getE("field_nama_orang_tua"),
    no_telepon_orang_tua: () => getE("field_no_telepon"),
    kalurahan_id: () => kalurahanSel,
    kelurahan: () => kalurahanSel,
    dusun_id: () => dusunSel,
    dusun: () => dusunSel,
    posyandu_id: () => posyanduSel,
    rt: () => getE("field_rt"),
    rw: () => getE("field_rw"),
  };

  // Form Submit
  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    window.Wilayah.clearFieldErrors(form);

    const tglLahirVal = getE("field_tanggal_lahir").value;
    if (!tglLahirVal || tglLahirVal > todayStr) {
      window.Wilayah.showFieldError(getE("field_tanggal_lahir"), "Tanggal lahir anak tidak boleh melebihi hari ini.");
      window.showToast("Tanggal lahir anak tidak boleh melebihi hari ini.", "error");
      return;
    }

    if (!kalurahanSel.value) {
      window.Wilayah.showFieldError(kalurahanSel, "Kalurahan wajib dipilih.");
      kalurahanSel.focus();
      return;
    }
    if (!dusunSel.value) {
      window.Wilayah.showFieldError(dusunSel, "Dusun wajib dipilih.");
      dusunSel.focus();
      return;
    }
    if (!posyanduSel.value) {
      window.Wilayah.showFieldError(posyanduSel, "Posyandu wajib dipilih.");
      if (!posyanduSel.disabled) posyanduSel.focus();
      return;
    }

    const btn = getE("btnSubmit");
    btn.disabled = true;
    btn.textContent = "Menyimpan...";

    // Kirim dusun_id dan posyandu_id (tetap terbaca meskipun select posyandu disabled)
    const payload = {
      nama: getE("field_nama").value.trim(),
      jenis_kelamin: getE("jk_l").checked ? "Laki-laki" : "Perempuan",
      tanggal_lahir: tglLahirVal,
      nama_orang_tua: getE("field_nama_orang_tua").value.trim(),
      no_telepon_orang_tua: getE("field_no_telepon").value.trim() || null,
      dusun_id: Number(dusunSel.value),
      posyandu_id: Number(posyanduSel.value),
      rt: getE("field_rt").value.trim() || null,
      rw: getE("field_rw").value.trim() || null,
    };

    try {
      const endpoint = isEdit ? `anak/${editId}` : "anak";
      const method = isEdit ? "PUT" : "POST";
      await window.apiFetch(endpoint, { method, body: JSON.stringify(payload) });

      window.showToast(`Data anak berhasil ${isEdit ? "diperbarui" : "ditambahkan"}!`);
      setTimeout(() => {
        if (isEdit) {
          window.location.href = `monitoring-detail.html?id=${editId}`;
        } else {
          window.location.href = "monitoring.html";
        }
      }, 1000);
    } catch (err) {
      if (err.errors && typeof err.errors === "object") {
        Object.entries(err.errors).forEach(([key, messages]) => {
          const el = fieldElementMap[key]?.();
          const msg = Array.isArray(messages) ? messages[0] : String(messages);
          if (el && msg) {
            window.Wilayah.showFieldError(el, msg);
          }
        });
      }
      window.showToast(err.message || "Gagal menyimpan data anak.", "error");
      btn.disabled = false;
      btn.textContent = isEdit ? "Simpan Perubahan" : "Simpan Data";
    }
  });

  async function loadAnakData(id) {
    try {
      const res = await window.apiFetch(`anak/${id}`);
      const anak = window.unwrap(res);

      if (anak && anak.id) {
        getE("field_nama").value = anak.nama || "";
        if ((anak.jenis_kelamin || "").toLowerCase() === "laki-laki") getE("jk_l").checked = true;
        else if ((anak.jenis_kelamin || "").toLowerCase() === "perempuan") getE("jk_p").checked = true;

        getE("field_tanggal_lahir").value = anak.tanggal_lahir ? anak.tanggal_lahir.substring(0, 10) : "";
        getE("field_nama_orang_tua").value = anak.nama_orang_tua || "";
        getE("field_no_telepon").value = anak.no_telepon_orang_tua || "";
        getE("field_rt").value = anak.rt || "";
        getE("field_rw").value = anak.rw || "";

        // Tentukan kalurahan_id dari relasi posyandu / dusunRef
        const kalId = anak.posyandu?.kalurahan_id || anak.dusun_ref?.kalurahan_id || "";
        const dusunId = anak.dusun_id || anak.dusun_ref?.id || "";
        const posId = anak.posyandu_id || "";

        kalurahanSel.value = kalId ? String(kalId) : "";
        applyKalurahanState(kalId, dusunId, posId);
      } else {
        window.showToast("Data anak tidak ditemukan", "error");
      }
    } catch (e) {
      window.showToast("Gagal mengambil data: " + e.message, "error");
    }
  }
});
