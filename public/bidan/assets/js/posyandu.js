document.addEventListener("DOMContentLoaded", () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const getE = (id) => document.getElementById(id);
  const tbody = getE("posyanduList");
  let records = [];
  let currentSort = "nama_asc"; // default

  loadData();

  async function loadData() {
    tbody.innerHTML = '<tr><td colspan="8" class="empty-state">Memuat data unit posyandu...</td></tr>';
    try {
      const [, result] = await Promise.all([
        window.Wilayah.loadWilayah(),
        window.apiFetch("posyandu"),
      ]);
      records = window.toArray(window.unwrap(result));

      // Calculate stats
      const totalUnits = records.length;
      const totalKader = records.reduce((acc, r) => acc + (parseInt(r.kader_count, 10) || 0), 0);
      const totalAnak = records.reduce((acc, r) => acc + (parseInt(r.anak_dipantau_count, 10) || 0), 0);

      getE("statTotalUnit").textContent = totalUnits;
      getE("statTotalKader").textContent = totalKader;
      getE("statTotalAnak").textContent = totalAnak;

      // Populate filter Kalurahan
      populateKalurahanOptions();

      // Update ranking stats & banner
      updateRankingOverview();

      renderTable();
    } catch (e) {
      tbody.innerHTML = `<tr><td colspan="8" class="empty-state" style="color:var(--danger)">Gagal memuat data: ${window.esc(e.message)}</td></tr>`;
    }
  }

  function populateKalurahanOptions() {
    const selKal = getE("filterKalurahan");
    if (!selKal) return;
    window.Wilayah.populateKalurahanSelect(selKal, {
      placeholder: "Semua Kalurahan",
    });
    updateKalurahanState();
  }

  function updateKalurahanState() {
    const selKal = getE("filterKalurahan");
    if (!selKal) return;
    if (!selKal.value) {
      selKal.classList.add("is-placeholder");
    } else {
      selKal.classList.remove("is-placeholder");
    }
  }

  function updateRankingOverview() {
    if (!records.length) return;

    // Cari posyandu dengan kasus gizi buruk tertinggi
    const sortedByGizi = [...records].sort((a, b) => (Number(b.gizi_buruk_count) || 0) - (Number(a.gizi_buruk_count) || 0));
    const topGizi = sortedByGizi[0];
    const maxGizi = Number(topGizi?.gizi_buruk_count) || 0;

    // Cari posyandu dengan stunting tertinggi
    const sortedByStunting = [...records].sort((a, b) => (Number(b.stunting_count) || 0) - (Number(a.stunting_count) || 0));
    const topStunting = sortedByStunting[0];
    const maxStunting = Number(topStunting?.stunting_count) || 0;

    const banner = getE("rankingBanner");
    const bannerText = getE("rankingBannerText");
    const statTopVal = getE("statTopPosyanduVal");
    const statTopDesc = getE("statTopPosyanduDesc");

    if (maxGizi > 0 || maxStunting > 0) {
      if (banner) banner.style.display = "block";

      const displayGiziName = window.Wilayah.getPosyanduLabel(topGizi);
      const displayStunName = window.Wilayah.getPosyanduLabel(topStunting);

      let message = "";
      if (maxGizi > 0) {
        message = `<b>${window.esc(displayGiziName)}</b>: <button type="button" onclick="window.showKasusModal(${topGizi.id}, '${window.esc(displayGiziName).replace(/'/g, "\'")}', 'buruk')" style="background:none; border:none; padding:0; color:#DC2626; font-weight:700; text-decoration:underline; cursor:pointer;" title="Klik untuk lihat nama anak">${maxGizi} kasus gizi buruk</button>, tertinggi di wilayah kerja`;
        if (Number(topGizi.stunting_count) > 0) {
          message += ` (<button type="button" onclick="window.showKasusModal(${topGizi.id}, '${window.esc(displayGiziName).replace(/'/g, "\'")}', 'stunting')" style="background:none; border:none; padding:0; color:#D97706; font-weight:700; text-decoration:underline; cursor:pointer;" title="Klik untuk lihat nama anak">${topGizi.stunting_count} stunting</button>)`;
        }
        message += `.`;
      } else {
        message = `<b>${window.esc(displayStunName)}</b>: <button type="button" onclick="window.showKasusModal(${topStunting.id}, '${window.esc(displayStunName).replace(/'/g, "\'")}', 'stunting')" style="background:none; border:none; padding:0; color:#D97706; font-weight:700; text-decoration:underline; cursor:pointer;" title="Klik untuk lihat nama anak">${maxStunting} kasus stunting</button>, tertinggi di wilayah kerja.`;
      }

      if (bannerText) bannerText.innerHTML = message;
      if (statTopVal) {
        statTopVal.innerHTML = `<button type="button" onclick="window.showKasusModal(${topGizi.id}, '${window.esc(displayGiziName).replace(/'/g, "\'")}', 'buruk')" style="background:none; border:none; padding:0; color:var(--danger); font-size:24px; font-weight:800; cursor:pointer;" title="Klik untuk lihat nama anak">${maxGizi} Kasus</button>`;
      }
      if (statTopDesc) statTopDesc.innerHTML = `<span style="cursor:pointer;" onclick="window.showKasusModal(${topGizi.id}, '${window.esc(displayGiziName).replace(/'/g, "\'")}', 'buruk')">${window.esc(displayGiziName)} (Klik lihat anak)</span>`;
    } else {
      if (banner) banner.style.display = "none";
      if (statTopVal) statTopVal.textContent = "0 Kasus";
      if (statTopDesc) statTopDesc.textContent = "Tidak ada kasus gizi buruk aktif";
    }
  }

  function updateSortIcons() {
    const iconGizi = getE("iconSortGizi");
    const iconStunting = getE("iconSortStunting");

    if (iconGizi) {
      if (currentSort === "gizi_desc") iconGizi.textContent = "▼";
      else if (currentSort === "gizi_asc") iconGizi.textContent = "▲";
      else iconGizi.textContent = "⇅";
    }

    if (iconStunting) {
      if (currentSort === "stunting_desc") iconStunting.textContent = "▼";
      else if (currentSort === "stunting_asc") iconStunting.textContent = "▲";
      else iconStunting.textContent = "⇅";
    }

    const selSort = getE("filterSort");
    if (selSort && selSort.value !== currentSort) {
      // Set dropdown value if available
      const opt = selSort.querySelector(`option[value="${currentSort}"]`);
      if (opt) selSort.value = currentSort;
    }
  }

  function renderTable() {
    const q = (getE("searchVal")?.value || "").toLowerCase().trim();
    const fKal = getE("filterKalurahan")?.value || "";

    let filtered = records.filter((r) => {
      // 1. Search filter
      if (q) {
        const dusunNames = Array.isArray(r.dusuns) ? r.dusuns.map(d => d.nama).join(" ") : "";
        const text = `${r.nama_posyandu || ""} ${r.nama_lengkap || ""} ${r.keterangan_wilayah || ""} ${r.alamat || ""} ${r.dusun || ""} ${dusunNames} ${r.kalurahan?.nama || r.kelurahan || ""} ${r.kecamatan || ""} ${r.nama_pic || ""}`.toLowerCase();
        if (!text.includes(q)) return false;
      }

      // 2. Kalurahan filter
      if (fKal && String(r.kalurahan_id || "") !== String(fKal)) {
        return false;
      }

      return true;
    });

    // Cari kasus max untuk highlight badge tertinggi
    const maxGiziInFiltered = Math.max(0, ...filtered.map(r => Number(r.gizi_buruk_count) || 0));
    const maxStuntingInFiltered = Math.max(0, ...filtered.map(r => Number(r.stunting_count) || 0));

    // Sorting
    filtered.sort((a, b) => {
      const giziA = Number(a.gizi_buruk_count) || 0;
      const giziB = Number(b.gizi_buruk_count) || 0;
      const stunA = Number(a.stunting_count) || 0;
      const stunB = Number(b.stunting_count) || 0;
      const anakA = Number(a.anak_dipantau_count) || 0;
      const anakB = Number(b.anak_dipantau_count) || 0;
      const kaderA = Number(a.kader_count) || 0;
      const kaderB = Number(b.kader_count) || 0;
      const namaA = (a.nama_posyandu || "").toLowerCase();
      const namaB = (b.nama_posyandu || "").toLowerCase();

      switch (currentSort) {
        case "gizi_desc":
          return giziB - giziA || stunB - stunA || namaA.localeCompare(namaB);
        case "gizi_asc":
          return giziA - giziB || stunA - stunB || namaA.localeCompare(namaB);
        case "stunting_desc":
          return stunB - stunA || giziB - giziA || namaA.localeCompare(namaB);
        case "stunting_asc":
          return stunA - stunB || giziA - giziB || namaA.localeCompare(namaB);
        case "anak_desc":
          return anakB - anakA || namaA.localeCompare(namaB);
        case "kader_desc":
          return kaderB - kaderA || namaA.localeCompare(namaB);
        case "nama_asc":
        default:
          return namaA.localeCompare(namaB);
      }
    });

    updateSortIcons();

    if (!filtered.length) {
      tbody.innerHTML = `<tr><td colspan="8" class="empty-state"><p>Tidak ada data unit posyandu ditemukan.</p></td></tr>`;
      return;
    }

    const isSortingByGizi = currentSort.startsWith("gizi");
    const isSortingByStunting = currentSort.startsWith("stunting");

    tbody.innerHTML = filtered.map((r, index) => {
      const rank = index + 1;
      const name = window.esc(r.nama_posyandu || "—");
      const fullLabel = window.esc(window.Wilayah.getPosyanduLabel(r));
      const alamat = window.esc(r.alamat || "—");
      const dusunList = Array.isArray(r.dusuns) && r.dusuns.length > 0
        ? r.dusuns.map(d => d.nama).join(", ")
        : (r.keterangan_wilayah || r.dusun || "—");
      const dusun = window.esc(dusunList);
      const kalurahan = window.esc(r.kalurahan?.nama || r.kelurahan || "—");
      const kecamatan = window.esc(r.kecamatan || "Gamping");
      const pic = window.esc(r.nama_pic || "—");
      const telp = window.esc(r.no_telepon || "—");
      const kaderCount = r.kader_count ?? 0;
      const anakCount = r.anak_dipantau_count ?? 0;
      const giziBuruk = Number(r.gizi_buruk_count) || 0;
      const stunting = Number(r.stunting_count) || 0;

      // Ranking badge next to posyandu name if sorted by cases
      let rankPill = "";
      if (isSortingByGizi && giziBuruk > 0) {
        const bg = rank === 1 ? "#DC2626" : (rank <= 3 ? "#EF4444" : "#9CA3AF");
        rankPill = `<span style="background:${bg}; color:#fff; font-size:10px; font-weight:800; padding:2px 7px; border-radius:10px; margin-right:6px; display:inline-block;">#${rank}</span>`;
      } else if (isSortingByStunting && stunting > 0) {
        const bg = rank === 1 ? "#D97706" : (rank <= 3 ? "#F59E0B" : "#9CA3AF");
        rankPill = `<span style="background:${bg}; color:#fff; font-size:10px; font-weight:800; padding:2px 7px; border-radius:10px; margin-right:6px; display:inline-block;">#${rank}</span>`;
      }

      // Gizi Buruk Badge (Clickable)
      let giziBadge = "";
      if (giziBuruk > 0) {
        const isTop = (giziBuruk === maxGiziInFiltered && maxGiziInFiltered > 0);
        giziBadge = `<button type="button" onclick="window.showKasusModal(${r.id}, '${name.replace(/'/g, "\'")}', 'buruk')" class="badge badge-danger" title="Klik untuk lihat daftar anak gizi buruk" style="border:none; cursor:pointer; ${isTop ? 'font-weight:800; background:#FEE2E2; border:1px solid #FCA5A5;' : ''}">
          <span class="badge-dot"></span> ${giziBuruk} Kasus ${isTop ? '<small style="margin-left:2px; font-weight:800;">(Tertinggi)</small>' : ''}
        </button>`;
      } else {
        giziBadge = `<span class="badge badge-muted" style="opacity:0.7;">0 Kasus</span>`;
      }

      // Stunting Badge (Clickable)
      let stuntingBadge = "";
      if (stunting > 0) {
        const isTop = (stunting === maxStuntingInFiltered && maxStuntingInFiltered > 0);
        stuntingBadge = `<button type="button" onclick="window.showKasusModal(${r.id}, '${name.replace(/'/g, "\'")}', 'stunting')" class="badge badge-warning" title="Klik untuk lihat daftar anak stunting" style="border:none; cursor:pointer; ${isTop ? 'font-weight:800; background:#FEF3C7; border:1px solid #FCD34D;' : ''}">
          <span class="badge-dot"></span> ${stunting} Kasus ${isTop ? '<small style="margin-left:2px; font-weight:800;">(Tertinggi)</small>' : ''}
        </button>`;
      } else {
        stuntingBadge = `<span class="badge badge-muted" style="opacity:0.7;">0 Kasus</span>`;
      }

      return `<tr>
        <td style="padding-left:24px;">
          <div style="display:flex; align-items:center;">
            ${rankPill}
            <div>
              <div class="posyandu-card-title">${name}</div>
              <div class="posyandu-sub">Kecamatan ${kecamatan}</div>
            </div>
          </div>
        </td>
        <td>
          <div style="font-weight:600; color:var(--text-primary); font-size:13px;">${kalurahan}</div>
          <div class="posyandu-sub">Dusun / Wilayah: ${dusun}</div>
        </td>
        <td>
          <div style="font-weight:600; color:var(--text-primary); font-size:13px;">${pic}</div>
          <div class="posyandu-sub">${telp}</div>
        </td>
        <td style="text-align:center;">
          <span class="badge-count badge-kader">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/></svg>
            ${kaderCount}
          </span>
        </td>
        <td style="text-align:center;">
          <span class="badge-count badge-anak">
            <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/></svg>
            ${anakCount}
          </span>
        </td>
        <td style="text-align:center;">
          ${giziBadge}
        </td>
        <td style="text-align:center;">
          ${stuntingBadge}
        </td>
        <td style="text-align:right; padding-right:24px;">
          <div class="table-actions" style="justify-content:flex-end">
            <a href="posyandu-form.html?id=${r.id}" class="btn-icon btn-icon-edit" title="Edit Posyandu">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
            </a>
            <button class="btn-icon btn-icon-delete" onclick="window.removePosyandu(${r.id}, '${fullLabel.replace(/'/g, "\\'")}')" title="Hapus Posyandu">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
            </button>
          </div>
        </td>
      </tr>`;
    }).join("");
  }

  // Event Listeners for Filters & Search
  getE("searchVal")?.addEventListener("input", renderTable);
  getE("filterKalurahan")?.addEventListener("change", () => {
    updateKalurahanState();
    renderTable();
  });

  getE("filterSort")?.addEventListener("change", (e) => {
    currentSort = e.target.value;
    renderTable();
  });

  // Table header click to sort (Gizi Buruk)
  getE("thGiziBuruk")?.addEventListener("click", () => {
    if (currentSort === "gizi_desc") {
      currentSort = "gizi_asc";
    } else {
      currentSort = "gizi_desc";
    }
    renderTable();
  });

  // Table header click to sort (Stunting)
  getE("thStunting")?.addEventListener("click", () => {
    if (currentSort === "stunting_desc") {
      currentSort = "stunting_asc";
    } else {
      currentSort = "stunting_desc";
    }
    renderTable();
  });

  // Banner Quick Sort Buttons
  getE("btnSortGiziBuruk")?.addEventListener("click", () => {
    currentSort = "gizi_desc";
    renderTable();
    getE("posyanduList")?.scrollIntoView({ behavior: "smooth" });
  });

  getE("btnSortStunting")?.addEventListener("click", () => {
    currentSort = "stunting_desc";
    renderTable();
    getE("posyanduList")?.scrollIntoView({ behavior: "smooth" });
  });

  // ---------- Modal Detail Kasus Anak (Gizi Buruk / Stunting) ----------
  function initKasusModal() {
    if (getE("kasusModal")) return;
    const modalHTML = `
      <div class="modal-overlay" id="kasusModal">
        <div class="modal-content" style="max-width: 720px; width: 92%; padding: 0; border-radius: 14px; overflow: hidden; max-height: 88vh; display: flex; flex-direction: column;">
          <div style="padding: 18px 24px; border-bottom: 1px solid var(--border-light); display: flex; align-items: center; justify-content: space-between; background: #fff;">
            <div>
              <div id="kasusModalEyebrow" style="font-size: 11px; font-weight: 800; letter-spacing: 0.8px; text-transform: uppercase; color: var(--danger);">DAFTAR KASUS GIZI BURUK</div>
              <h3 id="kasusModalTitle" style="font-size: 16px; font-weight: 800; margin: 3px 0 0; color: var(--text-primary);">Posyandu</h3>
            </div>
            <button type="button" id="btnCloseKasusModal" style="border: none; background: #F3F4F6; width: 32px; height: 32px; border-radius: 8px; cursor: pointer; display: flex; align-items: center; justify-content: center; color: var(--text-muted);">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
            </button>
          </div>
          <div id="kasusModalBody" style="padding: 20px 24px; overflow-y: auto; flex: 1;">
            <div style="text-align: center; padding: 24px; color: var(--text-muted);">Memuat data balita...</div>
          </div>
          <div style="padding: 14px 24px; border-top: 1px solid var(--border-light); background: #F9FAFB; display: flex; justify-content: space-between; align-items: center;">
            <a id="btnBukaMonitoring" href="monitoring.html" class="btn btn-sm btn-secondary" style="background: #fff; font-size: 12.5px; font-weight: 600;">
              Buka di Data &amp; Monitoring &rarr;
            </a>
            <button type="button" id="btnTutupKasusModal" class="btn btn-sm btn-secondary" style="font-size: 12.5px;">Tutup</button>
          </div>
        </div>
      </div>
    `;
    document.body.insertAdjacentHTML("beforeend", modalHTML);

    getE("btnCloseKasusModal")?.addEventListener("click", () => getE("kasusModal")?.classList.remove("show"));
    getE("btnTutupKasusModal")?.addEventListener("click", () => getE("kasusModal")?.classList.remove("show"));
    getE("kasusModal")?.addEventListener("click", (e) => {
      if (e.target.id === "kasusModal") getE("kasusModal")?.classList.remove("show");
    });
  }

  window.showKasusModal = async (posyanduId, posyanduName, tipe) => {
    initKasusModal();
    const modal = getE("kasusModal");
    const eyebrow = getE("kasusModalEyebrow");
    const title = getE("kasusModalTitle");
    const body = getE("kasusModalBody");
    const btnMon = getE("btnBukaMonitoring");

    const isStunting = (tipe === "stunting");
    eyebrow.textContent = isStunting ? "DAFTAR BALITA STUNTING / BERISIKO" : "DAFTAR BALITA GIZI BURUK";
    eyebrow.style.color = isStunting ? "#D97706" : "var(--danger)";
    title.textContent = posyanduName;

    btnMon.href = isStunting
      ? `monitoring.html?posyandu_id=${posyanduId}&stunting=1`
      : `monitoring.html?posyandu_id=${posyanduId}&status_gizi=buruk`;

    body.innerHTML = `
      <div style="text-align:center; padding:32px 16px; color:var(--text-muted);">
        <div class="spinner" style="margin:0 auto 10px;"></div>
        <p style="font-size:13px;">Mengambil data balita dari ${window.esc(posyanduName)}...</p>
      </div>`;

    modal.classList.add("show");

    try {
      const res = await window.apiFetch(`monitoring?posyandu_id=${posyanduId}`);
      const monData = window.unwrap(res);
      const list = Array.isArray(monData) ? monData : (monData?.data || []);

      let filteredChildren = [];
      if (isStunting) {
        filteredChildren = list.filter(c => c.is_stunting || c.klasifikasi_kondisi === "berisiko");
      } else {
        filteredChildren = list.filter(c => c.status_gizi === "buruk");
      }

      if (!filteredChildren.length) {
        body.innerHTML = `
          <div style="text-align:center; padding:32px 16px;">
            <div style="width:48px; height:48px; border-radius:50%; background:#F3F4F6; color:var(--text-muted); display:flex; align-items:center; justify-content:center; margin:0 auto 12px;">
              <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20 6 9 17 4 12"/></svg>
            </div>
            <h4 style="font-size:15px; font-weight:700; color:var(--text-primary); margin-bottom:4px;">Tidak Ada Kasus Terdeteksi</h4>
            <p style="font-size:12.5px; color:var(--text-muted);">Seluruh anak di posyandu ini tercatat dalam batas normal atau belum diukur.</p>
          </div>`;
        return;
      }

      body.innerHTML = `
        <div style="margin-bottom:14px; font-size:13px; color:var(--text-secondary);">
          Ditemukan <b>${filteredChildren.length} balita</b> dengan status ${isStunting ? 'stunting / berisiko' : 'gizi buruk'}:
        </div>
        <div class="table-wrap" style="border: 1px solid var(--border-light); border-radius: 8px;">
          <table style="width:100%; font-size:12.5px;">
            <thead style="background:#F9FAFB;">
              <tr>
                <th style="padding:10px 14px; width:40px;">#</th>
                <th style="padding:10px 14px;">NAMA ANAK</th>
                <th style="padding:10px 14px; text-align:center;">USIA</th>
                <th style="padding:10px 14px; text-align:center;">BB / TB</th>
                <th style="padding:10px 14px; text-align:center;">STATUS</th>
                <th style="padding:10px 14px; text-align:center; width:90px;">AKSI</th>
              </tr>
            </thead>
            <tbody>
              ${filteredChildren.map((c, idx) => {
                const berat = c.bb_terakhir ? `${c.bb_terakhir} kg` : '—';
                const tinggi = c.tb_terakhir ? `${c.tb_terakhir} cm` : '—';
                const usia = c.usia_teks || `${c.usia_bulan || 0} bln`;
                const statusBadge = isStunting
                  ? `<span class="badge" style="background:#FEF3C7; color:#B45309; font-weight:700; font-size:11px;">Stunting / Berisiko</span>`
                  : `<span class="badge badge-danger" style="font-weight:700; font-size:11px;"><span class="badge-dot"></span> Gizi Buruk</span>`;

                return `
                  <tr style="border-top:1px solid var(--border-light);">
                    <td style="padding:10px 14px; color:var(--text-muted);">${idx + 1}</td>
                    <td style="padding:10px 14px;">
                      <div style="font-weight:700; color:var(--text-primary); font-size:13px;">${window.esc(c.nama)}</div>
                      <div style="font-size:11.5px; color:var(--text-muted); font-family:ui-monospace,monospace;">NIK: ${window.esc(c.nik || '—')}</div>
                    </td>
                    <td style="padding:10px 14px; text-align:center; font-weight:600;">${window.esc(usia)}</td>
                    <td style="padding:10px 14px; text-align:center; font-size:12px; color:var(--text-secondary);">${berat} / ${tinggi}</td>
                    <td style="padding:10px 14px; text-align:center;">${statusBadge}</td>
                    <td style="padding:10px 14px; text-align:center;">
                      <a href="monitoring-detail.html?id=${c.id}" class="btn btn-sm btn-primary" style="padding:4px 10px; font-size:11.5px; text-decoration:none; display:inline-block;" title="Lihat Rekam Medis & Grafik">
                        Detail
                      </a>
                    </td>
                  </tr>
                `;
              }).join("")}
            </tbody>
          </table>
        </div>
      `;
    } catch (e) {
      body.innerHTML = `
        <div style="padding:24px; text-align:center; color:var(--danger);">
          <p>Gagal memuat daftar anak: ${window.esc(e.message)}</p>
        </div>`;
    }
  };

  // ---------- Delete Modal Setup ----------
  let deleteCallback = null;
  function initConfirmModal() {
    if (getE("confirmModalPosyandu")) return;
    const modalHTML = `
      <div class="modal-overlay" id="confirmModalPosyandu">
        <div class="modal-content" style="max-width: 440px; padding: 0; border-radius: 12px; overflow: hidden;">
          <div class="confirm-dialog" style="padding: 32px; margin: 0 auto; text-align: center;">
            <div style="width: 56px; height: 56px; border-radius: 50%; background: #FEF2F2; color: var(--danger); margin: 0 auto 20px; display: flex; align-items: center; justify-content: center;">
              <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>
            </div>
            <h3 style="font-size:18px; font-weight:800; margin-bottom:12px; color:var(--text-primary);">Hapus Data Posyandu?</h3>
            <p style="font-size:13px; color:var(--text-muted); line-height:1.6; margin-bottom:24px;">
              Tindakan ini tidak dapat dibatalkan. Menghapus <b id="delPosyanduName" style="color:var(--text-primary)"></b> hanya dapat dilakukan jika posyandu belum memiliki data kader atau anak terdaftar.
            </p>

            <div style="display:flex; gap:12px;">
              <button class="btn btn-secondary" style="flex:1; height:44px; font-size:14px; background:#F3F4F6; color:#4B5563; border-color:#E5E7EB;" id="btnCancelDeletePosyandu">Batal</button>
              <button class="btn btn-secondary" style="flex:1; height:44px; font-size:14px; background:#FEF2F2; color:var(--danger); border-color:#FECACA;" id="btnConfirmDeletePosyandu">Ya, Hapus</button>
            </div>
          </div>
        </div>
      </div>
    `;
    document.body.insertAdjacentHTML("beforeend", modalHTML);

    getE("btnCancelDeletePosyandu").addEventListener("click", () => {
      getE("confirmModalPosyandu").classList.remove("show");
      deleteCallback = null;
    });

    getE("btnConfirmDeletePosyandu").addEventListener("click", async () => {
      const btn = getE("btnConfirmDeletePosyandu");
      btn.disabled = true;
      btn.innerHTML = "Menghapus...";
      if (deleteCallback) await deleteCallback();
      getE("confirmModalPosyandu").classList.remove("show");
      btn.disabled = false;
      btn.innerHTML = "Ya, Hapus";
    });
  }

  window.removePosyandu = (id, name) => {
    initConfirmModal();
    getE("delPosyanduName").textContent = name;
    getE("confirmModalPosyandu").classList.add("show");

    deleteCallback = async () => {
      try {
        await window.apiFetch(`posyandu/${id}`, { method: "DELETE" });
        window.showToast("Data Posyandu berhasil dihapus.");
        await loadData();
      } catch (e) {
        window.showToast(e.message, "error");
      }
    };
  };
});