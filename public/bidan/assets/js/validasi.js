/* ============================================
   Validasi Data Logic  (Opsi A)
   Klasifikasi kondisi anak dilakukan di sini.
   Jika bukan Normal => otomatis buat Tindak Lanjut.
   ============================================ */
document.addEventListener("DOMContentLoaded", () => {
  if (!window.requireAuth()) return;
  window.initShell();

  let records = [];
  let currentTab = "menunggu";
  let activeReviewId = null;
  let selectedKlas = null;   // "normal" | "dalam_pemantauan" | "berisiko"

  const $ = id => document.getElementById(id);
  const tbody = $("validasiList");

  // ── Init ──────────────────────────────────────────────
  loadData();

  // Tab switching
  document.querySelectorAll(".tab-btn").forEach(btn =>
    btn.addEventListener("click", () => {
      document.querySelectorAll(".tab-btn").forEach(b => b.classList.remove("active"));
      btn.classList.add("active");
      currentTab = btn.dataset.tab;
      renderTable();
    })
  );

  $("refreshBtn")?.addEventListener("click", loadData);
  $("searchVal")?.addEventListener("input", renderTable);

  // ── Load Data ──────────────────────────────────────────
  async function loadData() {
    tbody.innerHTML = '<tr><td colspan="9" class="empty-state"><div class="spinner" style="margin:0 auto"></div><p style="margin-top:8px">Memuat data...</p></td></tr>';
    try {
      const result = await window.apiFetch("pemeriksaan");
      records = window.toArray(window.unwrap(result));
      updateBadge();
      renderTable();
    } catch (e) {
      tbody.innerHTML = `<tr><td colspan="9" class="empty-state"><p style="color:var(--danger)">Gagal memuat: ${window.esc(e.message)}</p></td></tr>`;
    }
  }

  function updateBadge() {
    const n = records.filter(r => r.status_validasi === "menunggu").length;
    const el = $("badgeMenunggu");
    if (el) { el.textContent = n; el.style.display = n > 0 ? "inline-block" : "none"; }
  }

  // ── Render Table ──────────────────────────────────────
  function klasBadge(klas) {
    if (!klas || klas === "normal") return '<span class="badge badge-success"><span class="badge-dot"></span> Normal</span>';
    if (klas === "dalam_pemantauan") return '<span class="badge badge-warning"><span class="badge-dot"></span> Dalam Pemantauan</span>';
    if (klas === "berisiko") return '<span class="badge badge-danger"><span class="badge-dot"></span> Berisiko</span>';
    return '<span class="badge badge-neutral"><span class="badge-dot"></span> —</span>';
  }

  function renderTable() {
    const q = ($("searchVal")?.value || "").toLowerCase();

    const filtered = records.filter(r => {
      if (currentTab === "menunggu" && r.status_validasi !== "menunggu") return false;
      if (currentTab === "selesai"  && r.status_validasi === "menunggu") return false;
      const text = `${r.anak?.nama} ${r.kader?.name} ${r.anak?.posyandu?.nama_posyandu}`.toLowerCase();
      return text.includes(q);
    });

    // Pada tab Sudah Divalidasi, urutkan berdasarkan waktu validasi terbaru paling atas
    if (currentTab === "selesai") {
      filtered.sort((a, b) => {
        const ta = new Date(a.validasi?.tanggal_validasi || a.updated_at || a.tanggal_pemeriksaan || 0).getTime();
        const tb = new Date(b.validasi?.tanggal_validasi || b.updated_at || b.tanggal_pemeriksaan || 0).getTime();
        return tb - ta || (b.id - a.id);
      });
    } else {
      filtered.sort((a, b) => {
        const ta = new Date(a.created_at || a.tanggal_pemeriksaan || 0).getTime();
        const tb = new Date(b.created_at || b.tanggal_pemeriksaan || 0).getTime();
        return tb - ta || (b.id - a.id);
      });
    }

    if (!filtered.length) {
      tbody.innerHTML = `<tr><td colspan="9" class="empty-state"><p>Tidak ada data ditemukan.</p></td></tr>`;
      return;
    }

    tbody.innerHTML = filtered.map(r => {
      const tgl    = window.formatDate(r.tanggal_pemeriksaan);
      const nama   = window.esc(r.anak?.nama || "—");
      const kader  = window.esc(r.kader?.name || "—");
      const status = r.status_validasi || "menunggu";
      const klas   = r.klasifikasi_kondisi || null;

      let statusBadge = `<span class="badge badge-warning"><span class="badge-dot"></span> Menunggu</span>`;
      if (status === "disetujui") statusBadge = `<span class="badge badge-success"><span class="badge-dot"></span> Disetujui</span>`;
      if (status === "ditolak")   statusBadge = `<span class="badge badge-danger"><span class="badge-dot"></span> Dikembalikan</span>`;

      const actionBtn = currentTab === "menunggu"
        ? `<button class="btn btn-sm btn-primary" onclick="window.openReview(${r.id})">Tinjau</button>`
        : `<button class="btn btn-sm btn-secondary" onclick="window.openReview(${r.id})">Detail</button>`;

      return `<tr>
        <td>${tgl}</td>
        <td><b>${nama}</b></td>
        <td>${kader}</td>
        <td>${r.berat_badan ?? "—"}</td>
        <td>${r.tinggi_badan ?? "—"}</td>
        <td>${r.lingkar_kepala ?? "—"}</td>
        <td>${currentTab === "selesai" ? klasBadge(klas) : "—"}</td>
        <td>${statusBadge}</td>
        <td>${actionBtn}</td>
      </tr>`;
    }).join("");
  }

  // ── Classification Cards ──────────────────────────────
  ["klsNormal", "klsPantau", "klsBerisiko"].forEach(id => {
    $(id)?.addEventListener("click", () => {
      const klas = $(id).dataset.klas;
      selectKlas(klas);
    });
  });

  function selectKlas(klas) {
    selectedKlas = klas;
    ["klsNormal", "klsPantau", "klsBerisiko"].forEach(id => {
      const el = $(id);
      el.classList.remove("selected-normal", "selected-berisiko", "selected-pantau");
    });
    if (klas === "normal")            $("klsNormal").classList.add("selected-normal");
    if (klas === "dalam_pemantauan")  $("klsPantau").classList.add("selected-pantau");
    if (klas === "berisiko")          $("klsBerisiko").classList.add("selected-berisiko");

    // Show/hide Tindak Lanjut section
    const tlSection = $("tlSection");
    if (klas !== "normal") tlSection.classList.add("show");
    else tlSection.classList.remove("show");
  }

  // ── Open Review Modal ─────────────────────────────────
  window.openReview = (id) => {
    const r = records.find(x => x.id === Number(id));
    if (!r) return;

    activeReviewId = id;
    selectedKlas = null;

    // Reset classification
    ["klsNormal","klsPantau","klsBerisiko"].forEach(eid => {
      const el = $(eid);
      el.classList.remove("selected-normal","selected-berisiko","selected-pantau");
    });
    $("tlSection").classList.remove("show");
    $("tlMasalah").value = "";
    $("tlJenis").value = "";
    $("tlTanggalRencana").value = "";

    // Populate data
    $("rvNamaAnak").textContent  = r.anak?.nama || "—";
    $("rvJk").textContent        = (r.anak?.jenis_kelamin || "—").charAt(0).toUpperCase() + (r.anak?.jenis_kelamin || "").slice(1);
    $("rvTglLahir").textContent  = window.formatDate(r.anak?.tanggal_lahir);
    $("rvKader").textContent     = r.kader?.name || "—";
    $("rvTglPeriksa").textContent= window.formatDate(r.tanggal_pemeriksaan);
    $("rvPosyandu").textContent  = r.anak?.posyandu?.nama_posyandu || "—";
    $("rvBerat").textContent     = r.berat_badan ?? 0;
    $("rvTinggi").textContent    = r.tinggi_badan ?? 0;
    $("rvKepala").textContent    = r.lingkar_kepala ?? 0;

    $("catatanBidan").value = r.validasi?.catatan || r.catatan_bidan || "";

    const isEditable = r.status_validasi === "menunggu";
    $("modalActions").style.display   = isEditable ? "flex" : "none";
    $("klasifikasiSection").style.display = isEditable ? "block" : "none";
    $("catatanBidan").disabled        = !isEditable;

    // If already validated, show existing classification
    if (!isEditable && r.klasifikasi_kondisi) {
      selectKlas(r.klasifikasi_kondisi);
      ["klsNormal","klsPantau","klsBerisiko"].forEach(eid => $(eid).style.pointerEvents = "none");
    } else {
      ["klsNormal","klsPantau","klsBerisiko"].forEach(eid => $(eid).style.pointerEvents = "");
    }

    $("reviewModal").classList.add("show");
  };

  // Close
  $("closeReviewModal")?.addEventListener("click", () => $("reviewModal").classList.remove("show"));
  $("reviewModal")?.addEventListener("click", e => { if (e.target === $("reviewModal")) $("reviewModal").classList.remove("show"); });

  // ── Submit Validation ─────────────────────────────────
  async function submitValidation(status) {
    if (!activeReviewId) return;

    // Guard: require klasifikasi when approving
    if (status === "disetujui" && !selectedKlas) {
      window.showToast("Pilih klasifikasi kondisi anak terlebih dahulu.", "warning");
      return;
    }

    const btn = status === "disetujui" ? $("btnSetuju") : $("btnTolak");
    const origText = btn.innerHTML;
    const catatan  = $("catatanBidan").value.trim();

    btn.disabled = true;
    btn.textContent = "Memproses...";

    try {
      // 1. Validate the pemeriksaan
      await window.apiFetch("validasi", {
        method: "POST",
        body: JSON.stringify({
          pemeriksaan_id: activeReviewId,
          status: status,
          catatan: catatan,
          klasifikasi_kondisi: status === "disetujui" ? selectedKlas : null
        })
      });

      // 2. If approved & not normal → create a Tindak Lanjut
      if (status === "disetujui" && selectedKlas !== "normal") {
        const masalah      = $("tlMasalah").value.trim();
        const jenis        = $("tlJenis").value;
        const tglRencana   = $("tlTanggalRencana").value;

        await window.apiFetch("tindak-lanjut", {
          method: "POST",
          body: JSON.stringify({
            pemeriksaan_id: Number(activeReviewId),
            jenis_tindak_lanjut: jenis || "Pemantauan Rutin",
            keterangan: masalah,
            tanggal_rencana: tglRencana || null,
            status: "direncanakan"
          })
        }).catch(() => {}); // don't fail whole flow if TL already exists
      }

      const label = status === "disetujui" ? "disetujui" : "dikembalikan ke kader";
      window.showToast(`Pemeriksaan berhasil ${label}.`);
      $("reviewModal").classList.remove("show");
      await loadData();

    } catch (e) {
      window.showToast(e.message, "error");
    } finally {
      btn.disabled = false;
      btn.innerHTML = origText;
    }
  }

  $("btnSetuju")?.addEventListener("click", () => submitValidation("disetujui"));
  $("btnTolak")?.addEventListener("click",  () => submitValidation("ditolak"));
});
