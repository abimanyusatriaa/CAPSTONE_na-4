document.addEventListener("DOMContentLoaded", async () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const urlParams = new URLSearchParams(window.location.search);
  const editId = urlParams.get("id");
  const isEdit = !!editId;

  const getE = (id) => document.getElementById(id);

  const form = getE("posyanduForm");
  const pageTitle = getE("pageTitle");
  const pageDesc = getE("pageDesc");
  const breadcrumb = getE("pageBreadcrumb");
  const btnSubmit = getE("btnSubmit");
  const editStatPills = getE("editStatPills");
  const kalurahanSel = getE("field_kalurahan_id");
  const dusunChecklist = getE("dusunChecklist");
  const labelDusunIds = getE("label_dusun_ids");
  const hintDusunIds = getE("hint_dusun_ids");

  try {
    await window.Wilayah.loadWilayah();
    window.Wilayah.populateKalurahanSelect(kalurahanSel, {
      placeholder: "Pilih kalurahan",
    });
  } catch (e) {
    console.error("Gagal memuat master wilayah:", e);
    window.showToast("Gagal memuat daftar wilayah: " + e.message, "error");
  }

  function renderDusunChecklist(kalId, checkedIds = []) {
    const kal = window.Wilayah.getKalurahanById(kalId);
    const checkedSet = new Set(checkedIds.map(String));

    if (!kal) {
      dusunChecklist.innerHTML = `<div style="color:var(--text-muted); font-size:12px; grid-column:1/-1;">Pilih kalurahan terlebih dahulu untuk menampilkan daftar dusun.</div>`;
      labelDusunIds.innerHTML = `Dusun yang Dilayani <span class="text-muted" style="font-weight:normal">(opsional)</span>`;
      hintDusunIds.textContent = "Pilih dusun yang dilayani oleh posyandu ini. Wajib dipilih minimal satu untuk Kalurahan Balecatur.";
      return;
    }

    const isRequired = kal.mode_posyandu === "terikat_dusun";
    labelDusunIds.innerHTML = isRequired
      ? `Dusun yang Dilayani <span class="required" style="color:var(--danger)">*</span>`
      : `Dusun yang Dilayani <span class="text-muted" style="font-weight:normal">(opsional)</span>`;
    hintDusunIds.textContent = isRequired
      ? `Wajib pilih minimal satu dusun binaan di Kalurahan ${kal.nama}.`
      : `Opsional untuk Kalurahan ${kal.nama} (mode bebas).`;

    const dusuns = kal.dusun || [];
    if (!dusuns.length) {
      dusunChecklist.innerHTML = `<div style="color:var(--text-muted); font-size:12px; grid-column:1/-1;">Belum ada data dusun untuk kalurahan ini.</div>`;
      return;
    }

    dusunChecklist.innerHTML = dusuns.map(d => {
      const checked = checkedSet.has(String(d.id)) ? "checked" : "";
      return `
        <label style="display:flex; align-items:center; gap:8px; font-size:13px; font-weight:500; cursor:pointer; padding:4px 6px; border-radius:6px; background:#fff; border:1px solid var(--border-light);">
          <input type="checkbox" class="js-dusun-checkbox" value="${d.id}" ${checked}>
          <span>${window.esc(d.nama)}</span>
        </label>
      `;
    }).join("");
  }

  function getSelectedDusunIds() {
    return Array.from(dusunChecklist.querySelectorAll(".js-dusun-checkbox:checked"))
      .map(el => Number(el.value));
  }

  kalurahanSel.addEventListener("change", () => {
    window.Wilayah.clearFieldErrors(form);
    renderDusunChecklist(kalurahanSel.value, []);
  });

  // Setup UI for mode
  if (isEdit) {
    breadcrumb.innerHTML = `Manajemen / <a href="posyandu.html">Kelola Posyandu</a> / <span>Edit Posyandu</span>`;
    pageTitle.textContent = "Edit Data Unit Posyandu";
    pageDesc.textContent = "Perbarui informasi alamat, penanggung jawab, dan wilayah kerja unit Posyandu.";

    btnSubmit.innerHTML = `<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2"><path d="M19 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11l5 5v11a2 2 0 0 1-2 2z"/><polyline points="17 21 17 13 7 13 7 21"/><polyline points="7 3 7 8 15 8"/></svg> Simpan Perubahan`;

    if (editStatPills) editStatPills.style.display = "flex";

    await loadPosyanduData(editId);
  }

  // Load Posyandu Data
  async function loadPosyanduData(id) {
    try {
      const res = await window.apiFetch(`posyandu/${id}`);
      const p = window.unwrap(res);

      if (p) {
        const kalId = p.kalurahan_id || "";
        kalurahanSel.value = kalId ? String(kalId) : "";
        const linkedDusunIds = Array.isArray(p.dusuns) ? p.dusuns.map(d => d.id) : [];
        renderDusunChecklist(kalId, linkedDusunIds);

        getE("field_nama_posyandu").value = p.nama_posyandu || "";
        getE("field_keterangan_wilayah").value = p.keterangan_wilayah || "";
        getE("field_alamat").value = p.alamat || "";
        getE("field_kecamatan").value = p.kecamatan || "Gamping";
        getE("field_no_telepon").value = p.no_telepon || "";
        getE("field_nama_pic").value = p.nama_pic || "";
        getE("field_latitude").value = p.latitude ?? "";
        getE("field_longitude").value = p.longitude ?? "";

        if (getE("statKaderVal")) {
          getE("statKaderVal").textContent = `${p.kader_count ?? 0} Kader`;
        }
        if (getE("statAnakVal")) {
          getE("statAnakVal").textContent = `${p.anak_dipantau_count ?? 0} Anak`;
        }
      } else {
        window.showToast("Data posyandu tidak ditemukan", "error");
      }
    } catch (e) {
      window.showToast("Gagal mengambil data: " + e.message, "error");
    }
  }

  const fieldElementMap = {
    kalurahan_id: () => kalurahanSel,
    nama_posyandu: () => getE("field_nama_posyandu"),
    keterangan_wilayah: () => getE("field_keterangan_wilayah"),
    dusun_ids: () => dusunChecklist,
    alamat: () => getE("field_alamat"),
    no_telepon: () => getE("field_no_telepon"),
    nama_pic: () => getE("field_nama_pic"),
    latitude: () => getE("field_latitude"),
    longitude: () => getE("field_longitude"),
  };

  // Form Submit
  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    window.Wilayah.clearFieldErrors(form);

    const kal = window.Wilayah.getKalurahanById(kalurahanSel.value);
    if (!kal) {
      window.Wilayah.showFieldError(kalurahanSel, "Kalurahan wajib dipilih.");
      kalurahanSel.focus();
      return;
    }

    const dusunIds = getSelectedDusunIds();
    if (kal.mode_posyandu === "terikat_dusun" && dusunIds.length === 0) {
      window.Wilayah.showFieldError(dusunChecklist, `Untuk Kalurahan ${kal.nama}, minimal satu dusun binaan wajib dipilih.`);
      return;
    }

    btnSubmit.disabled = true;
    const origText = btnSubmit.innerHTML;
    btnSubmit.textContent = "Menyimpan...";

    const payload = {
      kalurahan_id: Number(kalurahanSel.value),
      nama_posyandu: getE("field_nama_posyandu").value.trim(),
      keterangan_wilayah: getE("field_keterangan_wilayah").value.trim() || null,
      dusun_ids: dusunIds,
      alamat: getE("field_alamat").value.trim(),
      kecamatan: getE("field_kecamatan").value.trim() || "Gamping",
      no_telepon: getE("field_no_telepon").value.trim(),
      nama_pic: getE("field_nama_pic").value.trim(),
      latitude: getE("field_latitude").value ? parseFloat(getE("field_latitude").value) : null,
      longitude: getE("field_longitude").value ? parseFloat(getE("field_longitude").value) : null,
    };

    try {
      const endpoint = isEdit ? `posyandu/${editId}` : "posyandu";
      const method = isEdit ? "PUT" : "POST";
      await window.apiFetch(endpoint, { method, body: JSON.stringify(payload) });

      window.showToast(`Unit Posyandu berhasil ${isEdit ? "diperbarui" : "ditambahkan"}!`);
      setTimeout(() => {
        window.location.href = "posyandu.html";
      }, 1000);
    } catch (err) {
      if (err.errors && typeof err.errors === "object") {
        Object.entries(err.errors).forEach(([key, messages]) => {
          const el = fieldElementMap[key]?.();
          const msg = Array.isArray(messages) ? messages[0] : String(messages);
          if (el && msg) window.Wilayah.showFieldError(el, msg);
        });
      }
      window.showToast(err.message || "Gagal menyimpan data posyandu.", "error");
      btnSubmit.disabled = false;
      btnSubmit.innerHTML = origText;
    }
  });
});
