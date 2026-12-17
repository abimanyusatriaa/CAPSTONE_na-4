document.addEventListener("DOMContentLoaded", async () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const urlParams = new URLSearchParams(window.location.search);
  const detailId = urlParams.get('id');

  if (!detailId) {
    window.location.href = "anak.html";
    return;
  }

  const getE = id => document.getElementById(id);

  // Set edit button link
  getE("btnEditAnak").href = `anak-form.html?id=${detailId}`;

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
   * Badge Kategori Usia (biru, hijau toska, ungu, abu-abu).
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
   * Badge Status Gizi: Hijau (Normal), Kuning (Kurang), Merah (Buruk).
   * MERAH HANYA UNTUK GIZI BURUK.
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

  function formatNumber(val) {
    if (val === null || val === undefined || isNaN(val)) return "—";
    const num = Number(val);
    return num.toLocaleString("id-ID", { minimumFractionDigits: 0, maximumFractionDigits: 1 });
  }

  function formatDateShort(dateStr) {
    if (!dateStr) return null;
    const d = new Date(dateStr);
    if (isNaN(d)) return null;
    const months = ["Jan","Feb","Mar","Apr","Mei","Jun","Jul","Agu","Sep","Okt","Nov","Des"];
    return `${d.getDate()} ${months[d.getMonth()]} ${d.getFullYear()}`;
  }

  async function loadDetail() {
    try {
      const res = await window.apiFetch(`anak/${detailId}`);
      const anak = window.unwrap(res);

      if (!anak || !anak.id) {
        window.showToast("Data anak tidak ditemukan", "error");
        return;
      }

      // Populate fields
      getE("detInitials").textContent = getInitials(anak.nama);
      getE("detId").textContent = `ID: ${String(anak.id).padStart(6, '0')}`;
      if (getE("detIdVal")) getE("detIdVal").textContent = `ANAK-${String(anak.id).padStart(5, '0')}`;
      getE("detNama").textContent = anak.nama || "—";
      getE("detJk").textContent = anak.jenis_kelamin || "—";
      getE("detTglLahir").textContent = anak.tanggal_lahir ? window.formatDate(anak.tanggal_lahir) : "—";
      getE("detUsia").textContent = formatUsia(anak.usia_bulan, anak.tanggal_lahir);

      // Kategori usia badge
      const katEl = getE("detKategoriBadge");
      if (katEl) katEl.innerHTML = kategoriBadge(anak.kategori_usia);

      // Status pertumbuhan & gizi
      const bbEl = getE("detBb");
      if (bbEl) bbEl.textContent = formatNumber(anak.bb_terakhir);

      const tbEl = getE("detTb");
      if (tbEl) tbEl.textContent = formatNumber(anak.tb_terakhir);

      const giziEl = getE("detStatusGiziBadge");
      if (giziEl) giziEl.innerHTML = statusGiziBadge(anak.status_gizi_terakhir);

      const tglEl = getE("detTglPeriksa");
      if (tglEl) {
        const tglStr = formatDateShort(anak.tanggal_ukur_terakhir);
        tglEl.textContent = tglStr ? `Pemeriksaan terakhir: ${tglStr}` : "Pemeriksaan terakhir: Belum ada data";
      }

      // Orang tua & Alamat
      getE("detOrtu").textContent = anak.nama_orang_tua || "—";
      getE("detTelp").textContent = anak.no_telepon_orang_tua || "—";

      getE("detKelurahan").textContent = anak.kelurahan || "—";
      getE("detDusun").textContent = anak.dusun || "—";
      getE("detRt").textContent = anak.rt || "—";
      getE("detRw").textContent = anak.rw || "—";
      getE("detPosyandu").textContent = anak.posyandu?.nama_posyandu || "—";

    } catch (e) {
      window.showToast("Gagal memuat detail anak: " + e.message, "error");
    }
  }

  loadDetail();
});
