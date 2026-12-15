/* ==========================================================
   Wilayah Helper — Puskesmas Gamping 1
   Memuat GET /api/wilayah sekali (cache di memori) lalu
   menyediakan helper dropdown berjenjang & label posyandu.
   ========================================================== */
(function (window) {
  let _cachePromise = null;
  let _data = []; // array of kalurahan objects
  let _kalMap = new Map();
  let _dusunMap = new Map();
  let _posyanduMap = new Map();

  function esc(val) {
    return window.esc ? window.esc(val) : String(val ?? "").replace(/[&<>"']/g, s => ({
      "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    }[s]));
  }

  function indexData(list) {
    _data = Array.isArray(list) ? list : [];
    _kalMap = new Map();
    _dusunMap = new Map();
    _posyanduMap = new Map();

    _data.forEach(kal => {
      _kalMap.set(String(kal.id), kal);

      (kal.dusun || []).forEach(d => {
        _dusunMap.set(String(d.id), { ...d, kalurahan: kal });
      });

      (kal.posyandu || []).forEach(p => {
        _posyanduMap.set(String(p.id), { ...p, kalurahan: kal });
      });
    });
  }

  /**
   * Memuat data wilayah dari GET /api/wilayah sekali (cached di memori).
   * Pass { force: true } untuk memuat ulang bila diperlukan (mis. setelah tambah posyandu).
   */
  async function loadWilayah(options = {}) {
    if (_cachePromise && !options.force) {
      return _cachePromise;
    }

    _cachePromise = (async () => {
      const res = await window.apiFetch("wilayah");
      const list = window.toArray(window.unwrap(res));
      indexData(list);
      return _data;
    })().catch(err => {
      _cachePromise = null;
      throw err;
    });

    return _cachePromise;
  }

  function getKalurahans() {
    return _data;
  }

  function getKalurahanById(id) {
    if (id === null || id === undefined || id === "") return null;
    return _kalMap.get(String(id)) || null;
  }

  function getDusunById(id) {
    if (id === null || id === undefined || id === "") return null;
    return _dusunMap.get(String(id)) || null;
  }

  function getPosyanduById(id) {
    if (id === null || id === undefined || id === "") return null;
    return _posyanduMap.get(String(id)) || null;
  }

  function getAllPosyandus() {
    return Array.from(_posyanduMap.values());
  }

  /**
   * Mengembalikan label posyandu tidak ambigu: "{nama} ({kalurahan})"
   * Bisa menerima objek posyandu (dari API list/detail) atau id posyandu.
   */
  function getPosyanduLabel(posyanduOrId) {
    if (posyanduOrId === null || posyanduOrId === undefined || posyanduOrId === "") {
      return "—";
    }

    if (typeof posyanduOrId === "object") {
      if (posyanduOrId.nama_lengkap) return posyanduOrId.nama_lengkap;
      if (posyanduOrId.label) return posyanduOrId.label;

      const nama = posyanduOrId.nama_posyandu || posyanduOrId.nama || "";
      const kal = posyanduOrId.kalurahan?.nama || posyanduOrId.kelurahan || "";
      if (nama && kal) return `${nama} (${kal})`;

      if (posyanduOrId.id) {
        const cached = getPosyanduById(posyanduOrId.id);
        if (cached?.label) return cached.label;
      }
      return nama || "—";
    }

    const found = getPosyanduById(posyanduOrId);
    if (found) {
      return found.label || `${found.nama} (${found.kalurahan?.nama || ""})`;
    }
    return "—";
  }

  /**
   * Label posyandu untuk mode bebas: "Matahari 1 — RW 01" atau "Balita Ria — Mejing Kidul"
   */
  function getPosyanduBebasLabel(p) {
    if (!p) return "";
    const nama = p.nama || p.nama_posyandu || "";
    const ket = (p.keterangan_wilayah || "").trim();
    return ket ? `${nama} — ${ket}` : nama;
  }

  /**
   * Mengisi dropdown Kalurahan.
   */
  function populateKalurahanSelect(selectEl, opts = {}) {
    if (!selectEl) return;
    const {
      placeholder = "Pilih kalurahan",
      selectedValue = "",
    } = opts;

    const html = [`<option value="">${esc(placeholder)}</option>`];
    _data.forEach(kal => {
      html.push(`<option value="${esc(kal.id)}">${esc(kal.nama)}</option>`);
    });

    selectEl.innerHTML = html.join("");
    if (selectedValue !== "" && selectedValue !== null && selectedValue !== undefined) {
      selectEl.value = String(selectedValue);
    }
  }

  /**
   * Mengisi dropdown Dusun berdasarkan kalurahanId.
   */
  function populateDusunSelect(selectEl, kalurahanId, opts = {}) {
    if (!selectEl) return;
    const {
      placeholder = "Pilih dusun",
      emptyPlaceholder = "Pilih kalurahan terlebih dahulu",
      selectedValue = "",
      disableWhenEmpty = true,
    } = opts;

    const kal = getKalurahanById(kalurahanId);
    if (!kal) {
      selectEl.innerHTML = `<option value="">${esc(emptyPlaceholder)}</option>`;
      if (disableWhenEmpty) selectEl.disabled = true;
      selectEl.value = "";
      return;
    }

    const html = [`<option value="">${esc(placeholder)}</option>`];
    (kal.dusun || []).forEach(d => {
      html.push(`<option value="${esc(d.id)}">${esc(d.nama)}</option>`);
    });

    selectEl.innerHTML = html.join("");
    selectEl.disabled = false;

    if (selectedValue !== "" && selectedValue !== null && selectedValue !== undefined) {
      selectEl.value = String(selectedValue);
    }
  }

  /**
   * Mengisi dropdown Posyandu (bisa bergrup optgroup per kalurahan atau terfilter kalurahanId).
   * Di dalam optgroup, teks opsi cukup nama posyandu (tanpa mengulang nama kalurahan).
   */
  function populatePosyanduSelect(selectEl, kalurahanId, opts = {}) {
    if (!selectEl) return;
    const {
      placeholder = "Pilih posyandu",
      grouped = true,
      showKeterangan = false,
      selectedValue = "",
      valueKey = "id", // "id" atau "label"
    } = opts;

    const html = [`<option value="">${esc(placeholder)}</option>`];
    const kal = getKalurahanById(kalurahanId);

    if (kal) {
      (kal.posyandu || []).forEach(p => {
        const val = valueKey === "label" ? (p.label || `${p.nama} (${kal.nama})`) : p.id;
        const text = showKeterangan ? getPosyanduBebasLabel(p) : p.nama;
        html.push(`<option value="${esc(val)}">${esc(text)}</option>`);
      });
    } else if (grouped) {
      _data.forEach(k => {
        html.push(`<optgroup label="${esc(k.nama)}">`);
        (k.posyandu || []).forEach(p => {
          const val = valueKey === "label" ? (p.label || `${p.nama} (${k.nama})`) : p.id;
          const text = showKeterangan ? getPosyanduBebasLabel(p) : p.nama;
          html.push(`<option value="${esc(val)}">${esc(text)}</option>`);
        });
        html.push(`</optgroup>`);
      });
    } else {
      getAllPosyandus().forEach(p => {
        const val = valueKey === "label" ? (p.label || `${p.nama} (${p.kalurahan?.nama || ""})`) : p.id;
        const text = p.label || `${p.nama} (${p.kalurahan?.nama || ""})`;
        html.push(`<option value="${esc(val)}">${esc(text)}</option>`);
      });
    }

    selectEl.innerHTML = html.join("");

    if (selectedValue !== "" && selectedValue !== null && selectedValue !== undefined) {
      selectEl.value = String(selectedValue);
    }
  }

  /**
   * Mengecek apakah sebuah string lokasi cocok dengan salah satu label posyandu valid.
   */
  function isValidPosyanduLabel(labelStr) {
    if (!labelStr) return false;
    const target = String(labelStr).trim().toLowerCase();
    return getAllPosyandus().some(p => (p.label || "").trim().toLowerCase() === target);
  }

  /**
   * Helper menampilkan daftar pesan error validasi 422 di bawah input terkait.
   */
  function clearFieldErrors(formEl) {
    if (!formEl) return;
    formEl.querySelectorAll(".wilayah-field-error").forEach(el => el.remove());
    formEl.querySelectorAll(".is-invalid").forEach(el => el.classList.remove("is-invalid"));
  }

  function showFieldError(inputEl, message) {
    if (!inputEl) return;
    inputEl.classList.add("is-invalid");
    const err = document.createElement("div");
    err.className = "wilayah-field-error";
    err.style.cssText = "color: var(--danger, #DC2626); font-size: 12px; margin-top: 4px; font-weight: 500;";
    err.textContent = message;
    inputEl.insertAdjacentElement("afterend", err);
  }

  window.Wilayah = {
    loadWilayah,
    getKalurahans,
    getKalurahanById,
    getDusunById,
    getPosyanduById,
    getAllPosyandus,
    getPosyanduLabel,
    getPosyanduBebasLabel,
    populateKalurahanSelect,
    populateDusunSelect,
    populatePosyanduSelect,
    isValidPosyanduLabel,
    clearFieldErrors,
    showFieldError,
  };
})(window);
