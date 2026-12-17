/* ============================================
   Monitoring Detail - Single Child Growth & Vaccines
   ============================================ */
document.addEventListener("DOMContentLoaded", () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const $ = id => document.getElementById(id);

  // Read ?id= from URL
  const params = new URLSearchParams(location.search);
  const anakId = params.get("id");

  if (!anakId) {
    showError("ID anak tidak ditemukan. Silakan kembali ke daftar monitoring.");
    return;
  }

  let childData = null;
  let chartBeratInst = null;
  let chartTinggiInst = null;
  let filterUsia24Only = true;

  // Tab Switching
  $("tabBtnGizi")?.addEventListener("click", () => switchTab("gizi"));
  $("tabBtnVaksin")?.addEventListener("click", () => switchTab("vaksin"));

  function switchTab(tab) {
    if (tab === "gizi") {
      $("tabBtnGizi").classList.add("active");
      $("tabBtnVaksin").classList.remove("active");
      $("tabContentGizi").style.display = "block";
      $("tabContentVaksin").style.display = "none";
    } else {
      $("tabBtnVaksin").classList.add("active");
      $("tabBtnGizi").classList.remove("active");
      $("tabContentGizi").style.display = "none";
      $("tabContentVaksin").style.display = "block";
    }
  }

  // Age Filter Toggle in Vaccine Tab
  $("btnFilter24Bulan")?.addEventListener("click", () => {
    filterUsia24Only = true;
    $("btnFilter24Bulan").classList.add("active");
    $("btnFilterSemuaUsia").classList.remove("active");
    renderVaccineTables();
  });

  $("btnFilterSemuaUsia")?.addEventListener("click", () => {
    filterUsia24Only = false;
    $("btnFilterSemuaUsia").classList.add("active");
    $("btnFilter24Bulan").classList.remove("active");
    renderVaccineTables();
  });

  // Modal helpers
  const modalCatat = $("modalCatat");
  const modalTunda = $("modalTunda");

  $("closeModalCatat")?.addEventListener("click", () => modalCatat.classList.remove("open"));
  $("btnCancelCatat")?.addEventListener("click", () => modalCatat.classList.remove("open"));

  $("closeModalTunda")?.addEventListener("click", () => modalTunda.classList.remove("open"));
  $("btnCancelTunda")?.addEventListener("click", () => modalTunda.classList.remove("open"));

  // Initial Data Load
  loadDetail();

  async function loadDetail() {
    try {
      const res = await window.apiFetch(`monitoring/${anakId}`);
      const json = window.unwrap(res);

      if (!json || !json.anak) {
        showError("Data anak tidak ditemukan atau telah dihapus.");
        return;
      }

      childData = json;
      renderAll(json);
    } catch (e) {
      console.error(e);
      showError(e.message || "Gagal memuat detail monitoring anak.");
    }
  }

  function renderAll(data) {
    $("loadingState").style.display = "none";
    $("errorState").style.display = "none";
    $("detailContent").style.display = "block";

    const anak = data.anak;
    const gizi = data.gizi;
    const vaksin = data.vaksin;

    // 1. Profile Info
    document.title = `${anak.nama} - Monitoring | SiPosyandu Gamping`;
    $("breadcrumbNama").textContent = anak.nama;

    // Avatar Initial & Gender class
    const isFemale = (anak.jenis_kelamin || "").toLowerCase() === "perempuan";
    const initEl = $("monInit");
    if (initEl) {
      initEl.textContent = (anak.nama || "?").charAt(0).toUpperCase();
      initEl.className = "profile-avatar-lg " + (isFemale ? "gender-female" : "gender-male");
    }

    $("monNama").textContent = anak.nama;

    // Badges (Gender & Category)
    const jkBadge = $("monJkBadge");
    if (jkBadge) {
      jkBadge.className = "badge-pill " + (isFemale ? "badge-gender-female" : "badge-gender-male");
      jkBadge.innerHTML = isFemale
        ? '<svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.5"><circle cx="12" cy="8" r="5"/><path d="M12 13v8"/><path d="M9 18h6"/></svg> Perempuan'
        : '<svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.5"><circle cx="10" cy="14" r="5"/><path d="M19 5l-5.4 5.4"/><path d="M15 5h4v4"/></svg> Laki-laki';
    }

    const katBadge = $("monKategoriBadge");
    if (katBadge) {
      const kat = (anak.kategori_usia || "").toLowerCase();
      if (kat === "remaja" || (anak.usia_bulan >= 60)) {
        katBadge.className = "badge-pill badge-kategori-balita";
        katBadge.textContent = "Anak / Remaja (≥60 bln)";
      } else if (kat.includes("balita") || (anak.usia_bulan >= 12)) {
        katBadge.className = "badge-pill badge-kategori-balita";
        katBadge.textContent = "Balita (12–59 bln)";
      } else {
        katBadge.className = "badge-pill badge-kategori-bayi";
        katBadge.textContent = "Bayi (0–11 bln)";
      }
    }

    // NIK (dihapus sesuai format pendataan kader)
    if ($("monNik")) $("monNik").textContent = "";

    // Edit Button
    const editBtn = $("btnEditAnak");
    if (editBtn) {
      editBtn.href = `anak-form.html?id=${anak.id}`;
    }

    // Tile 1: Tanggal Lahir
    $("monTglLahir").textContent = anak.tanggal_lahir ? window.formatDate(anak.tanggal_lahir) : "—";

    // Tile 2: Usia Saat Ini & Bulan
    $("monUsia").textContent = anak.usia_teks || "—";
    const usiaBlnEl = $("monUsiaBulan");
    if (usiaBlnEl) {
      usiaBlnEl.textContent = `${anak.usia_bulan ?? 0} Bulan terdata`;
    }

    // Tile 3: Unit Posyandu & Wilayah
    $("monPosyandu").textContent = anak.nama_posyandu || "—";
    const wilEl = $("monWilayah");
    if (wilEl) {
      const dusun = anak.dusun && anak.dusun !== "—" ? `Dusun ${anak.dusun}` : "";
      const kel = anak.kelurahan && anak.kelurahan !== "—" ? `Kal. ${anak.kelurahan}` : "";
      const sep = dusun && kel ? ", " : "";
      wilEl.textContent = (dusun + sep + kel) || "Puskesmas Gamping";
    }

    // Tile 4: Orang Tua / Wali & Kontak
    $("monOrtu").textContent = anak.nama_orang_tua || "—";
    const telpEl = $("monTelpOrtu");
    if (telpEl) {
      if (anak.telepon_orang_tua && anak.telepon_orang_tua !== "—") {
        telpEl.innerHTML = `<a href="tel:${window.esc(anak.telepon_orang_tua)}" style="color:#4B5563; text-decoration:none; font-weight:600;">📞 ${window.esc(anak.telepon_orang_tua)}</a>`;
      } else {
        telpEl.textContent = "No. HP tidak terdata";
      }
    }

    // 2. Gizi Card
    renderGiziStatusCard(gizi);

    // 3. Growth Charts
    renderGrowthCharts(gizi.chart_data);

    // 4. Riwayat Pengukuran Table
    renderHistoryTable(gizi.riwayat_pengukuran);

    // 5. Vaccine Stats & Tables
    renderVaccineStats(vaksin.ringkasan);
    renderVaccineTables();
  }

  function renderGiziStatusCard(gizi) {
    const card = $("giziCard");
    const icon = $("giziIcon");
    const badge = $("giziBadge");
    const status = gizi.status_terkini || "belum_diukur";

    // Clean classes
    card.className = "gizi-status-card " + (status === "buruk" ? "buruk" : (status === "kurang" ? "kurang" : (status === "normal" ? "normal" : "nodata")));
    icon.className = "gizi-status-icon " + (status === "buruk" ? "buruk" : (status === "kurang" ? "kurang" : (status === "normal" ? "normal" : "nodata")));

    let labelText = "Normal";
    let badgeClass = "normal";

    if (status === "normal") {
      labelText = "Gizi Baik (Normal)";
      badgeClass = "normal";
    } else if (status === "kurang") {
      labelText = "Gizi Kurang";
      badgeClass = "kurang";
    } else if (status === "buruk") {
      labelText = "Gizi Buruk (Urgen / Perlu Rujukan)";
      badgeClass = "buruk"; // RED only for buruk
    } else if (status === "lebih") {
      labelText = "Gizi Lebih / Obesitas";
      badgeClass = "lebih";
    } else {
      labelText = "Belum Ada Pengukuran";
      badgeClass = "nodata";
    }

    badge.className = "status-gizi " + badgeClass;
    badge.textContent = labelText;

    $("giziKeterangan").textContent = gizi.keterangan || "Tidak ada catatan perkembangan.";
    $("metricBB").textContent = gizi.bb_terakhir !== null ? gizi.bb_terakhir : "—";
    $("metricTB").textContent = gizi.tb_terakhir !== null ? gizi.tb_terakhir : "—";

    const lastRiwayat = (gizi.riwayat_pengukuran && gizi.riwayat_pengukuran[0]) || null;
    $("metricTanggal").textContent = lastRiwayat ? window.formatDate(lastRiwayat.tanggal) : "Belum diukur";
  }

  function renderGrowthCharts(chartData) {
    const labels = chartData?.labels || [];
    const bbPoints = chartData?.bb || [];
    const tbPoints = chartData?.tb || [];

    // Chart Berat Badan
    if (chartBeratInst) chartBeratInst.destroy();
    const ctxBB = $("chartBeratCanvas")?.getContext("2d");
    if (ctxBB) {
      chartBeratInst = new Chart(ctxBB, {
        type: "line",
        data: {
          labels: labels.length ? labels : ["Belum ada data"],
          datasets: [{
            label: "Berat Badan (kg)",
            data: bbPoints,
            borderColor: "#059669",
            backgroundColor: "rgba(5, 150, 105, 0.12)",
            tension: 0.35,
            fill: true,
            pointBackgroundColor: "#059669",
            pointRadius: 5,
            pointHoverRadius: 7
          }]
        },
        options: {
          responsive: true,
          maintainAspectRatio: false,
          plugins: {
            legend: { display: false },
            tooltip: {
              callbacks: {
                label: ctx => ` ${ctx.parsed.y} kg`
              }
            }
          },
          scales: {
            y: {
              beginAtZero: false,
              title: { display: true, text: "Berat (kg)", font: { size: 11, weight: "bold" } },
              grid: { color: "#F3F4F6" }
            },
            x: {
              grid: { display: false }
            }
          }
        }
      });
    }

    // Chart Tinggi Badan
    if (chartTinggiInst) chartTinggiInst.destroy();
    const ctxTB = $("chartTinggiCanvas")?.getContext("2d");
    if (ctxTB) {
      chartTinggiInst = new Chart(ctxTB, {
        type: "line",
        data: {
          labels: labels.length ? labels : ["Belum ada data"],
          datasets: [{
            label: "Tinggi Badan (cm)",
            data: tbPoints,
            borderColor: "#2563EB",
            backgroundColor: "rgba(37, 99, 235, 0.12)",
            tension: 0.35,
            fill: true,
            pointBackgroundColor: "#2563EB",
            pointRadius: 5,
            pointHoverRadius: 7
          }]
        },
        options: {
          responsive: true,
          maintainAspectRatio: false,
          plugins: {
            legend: { display: false },
            tooltip: {
              callbacks: {
                label: ctx => ` ${ctx.parsed.y} cm`
              }
            }
          },
          scales: {
            y: {
              beginAtZero: false,
              title: { display: true, text: "Tinggi (cm)", font: { size: 11, weight: "bold" } },
              grid: { color: "#F3F4F6" }
            },
            x: {
              grid: { display: false }
            }
          }
        }
      });
    }
  }

  function renderHistoryTable(riwayat) {
    const tbody = $("historyRows");
    if (!riwayat || !riwayat.length) {
      tbody.innerHTML = '<tr><td colspan="8" class="empty-state">Belum ada riwayat pengukuran pertumbuhan anak.</td></tr>';
      return;
    }

    tbody.innerHTML = riwayat.map(r => {
      let sgCls = "nodata";
      let sgLbl = "Normal";
      if (r.status_gizi === "normal") { sgCls = "normal"; sgLbl = "Normal"; }
      else if (r.status_gizi === "kurang") { sgCls = "kurang"; sgLbl = "Kurang"; }
      else if (r.status_gizi === "buruk") { sgCls = "buruk"; sgLbl = "Buruk"; }
      else if (r.status_gizi === "lebih") { sgCls = "lebih"; sgLbl = "Lebih"; }

      return `<tr>
        <td><b>${window.formatDate(r.tanggal)}</b></td>
        <td>${window.esc(r.usia_saat_ukur)}</td>
        <td>${window.esc(r.berat_badan)}</td>
        <td>${window.esc(r.tinggi_badan)}</td>
        <td>${window.esc(r.lingkar_kepala)}</td>
        <td>${window.esc(r.lila)}</td>
        <td><span class="status-gizi ${sgCls}">${sgLbl}</span></td>
        <td>${window.esc(r.kader_nama)}</td>
      </tr>`;
    }).join("");
  }

  function renderVaccineStats(ringkasan) {
    const sudah = ringkasan?.wajib_sudah ?? 0;
    const terlewat = ringkasan?.wajib_terlewat ?? 0;
    const ditunda = ringkasan?.wajib_ditunda ?? 0;
    const segera = ringkasan?.wajib_segera ?? 0;
    const totalWajib = ringkasan?.total_wajib ?? 0;
    const wajibHarus = ringkasan?.wajib_harus ?? (sudah + terlewat + ditunda);

    $("statVaksinSudah").textContent    = sudah;
    $("statVaksinTerlewat").textContent = terlewat;
    $("statVaksinDitunda").textContent  = ditunda;
    $("statVaksinSegera").textContent   = segera;

    // Hitung persentase capaian vaksin sesuai target usia
    const persenUsia = ringkasan?.persen_usia !== undefined
      ? Number(ringkasan.persen_usia)
      : (wajibHarus > 0 ? Math.min(100, Math.round((sudah / wajibHarus) * 100)) : 100);

    const persenTotal = ringkasan?.persen_total !== undefined
      ? Number(ringkasan.persen_total)
      : (totalWajib > 0 ? Math.min(100, Math.round((sudah / totalWajib) * 100)) : 0);

    const elPercent = $("vaksinProgressPercentText");
    const elBar = $("vaksinProgressBar");
    const elDesc = $("vaksinProgressDesc");
    const elTag = $("vaksinStatusTag");
    const elTotalProg = $("vaksinTotalProgramText");

    if (elPercent) elPercent.textContent = `${persenUsia}%`;
    if (elBar) {
      elBar.style.width = `${persenUsia}%`;
      if (terlewat > 0) {
        elBar.style.background = "#EF4444"; // red
      } else if (ditunda > 0) {
        elBar.style.background = "#F59E0B"; // amber
      } else if (persenUsia < 100) {
        elBar.style.background = "#3B82F6"; // blue
      } else {
        elBar.style.background = "#10B981"; // green
      }
    }

    if (elDesc) {
      if (wajibHarus > 0) {
        elDesc.textContent = `${sudah} dari ${wajibHarus} vaksin wajib yang harus diterima pada usia ini telah diberikan (${persenTotal}% dari seluruh program imunisasi nasional).`;
      } else {
        elDesc.textContent = `Belum ada jadwal vaksin wajib yang jatuh tempo untuk usia saat ini.`;
      }
    }

    if (elTag) {
      if (terlewat > 0) {
        elTag.className = "badge badge-danger";
        elTag.textContent = `⚠️ ${terlewat} Vaksin Terlewat`;
      } else if (ditunda > 0) {
        elTag.className = "badge badge-warning";
        elTag.textContent = `⏳ ${ditunda} Vaksin Ditunda`;
      } else if (persenUsia >= 100) {
        elTag.className = "badge badge-success";
        elTag.textContent = `✓ Lengkap Sesuai Usia`;
      } else {
        elTag.className = "badge badge-info";
        elTag.textContent = `Jatuh Tempo Bulan Ini`;
      }
    }

    if (elTotalProg) {
      elTotalProg.textContent = `Total program imunisasi dasar: ${totalWajib} vaksin (${sudah} selesai)`;
    }
  }

  function renderVaccineTables() {
    if (!childData?.vaksin) return;

    let wajibList = childData.vaksin.jadwal_wajib || [];
    let anjuranList = childData.vaksin.jadwal_anjuran || [];

    if (filterUsia24Only) {
      wajibList = wajibList.filter(v => v.usia_ideal_bulan <= 24);
      anjuranList = anjuranList.filter(v => v.usia_ideal_bulan <= 24);
    }

    renderTableSection("wajibRows", wajibList, true);
    renderTableSection("anjuranRows", anjuranList, false);
  }

  function renderTableSection(containerId, list, isWajib) {
    const tbody = $(containerId);
    if (!list.length) {
      tbody.innerHTML = '<tr><td colspan="6" class="empty-state">Tidak ada vaksin pada rentang usia ini.</td></tr>';
      return;
    }

    tbody.innerHTML = list.map(item => {
      // Badge color
      let badgeCls = item.badge_color || "gray";
      // Urgency check: Red is strictly for wajib terlewat
      if (!isWajib && badgeCls === "red") {
        badgeCls = "amber";
      }

      const usiaText = formatUsiaIdeal(item.usia_ideal_bulan);

      let keteranganCol = "—";
      if (item.status === "sudah") {
        keteranganCol = `<span style="color:#059669;font-weight:600">Diberikan: ${window.formatDate(item.tanggal_pemberian)}</span>`;
      } else if (item.status === "ditunda") {
        keteranganCol = `<div style="color:#92400E;font-size:12px"><b>Alasan:</b> ${window.esc(item.alasan || 'Tidak ada alasan')}</div>`;
      } else if (item.keterangan) {
        keteranganCol = `<span style="color:var(--text-muted);font-size:12px">${window.esc(item.keterangan)}</span>`;
      }

      // Actions for Bidan
      let aksiHtml = "—";
      if (item.status !== "sudah") {
        aksiHtml = `
          <div style="display:flex;justify-content:flex-end;gap:6px">
            <button type="button" class="btn-act-catat js-btn-catat" data-id="${item.vaksin_id}" data-nama="${window.esc(item.nama)}">
              <svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="20 6 9 17 4 12"/></svg>
              Catat
            </button>
            <button type="button" class="btn-act-tunda js-btn-tunda" data-id="${item.vaksin_id}" data-nama="${window.esc(item.nama)}">
              <svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.5"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
              Tunda
            </button>
          </div>
        `;
      } else {
        aksiHtml = `
          <div style="display:flex;justify-content:flex-end;align-items:center;gap:4px;color:#059669;font-size:12px;font-weight:600">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="3"><polyline points="20 6 9 17 4 12"/></svg>
            Selesai
          </div>
        `;
      }

      return `<tr>
        <td><b>${usiaText}</b></td>
        <td>
          <div style="font-weight:600;font-size:13px">${window.esc(item.nama)}</div>
          ${item.keterangan && item.status === "sudah" ? `<small style="color:var(--text-muted)">${window.esc(item.keterangan)}</small>` : ""}
        </td>
        <td><span class="v-badge ${badgeCls}">${window.esc(item.status_label)}</span></td>
        <td>${keteranganCol}</td>
        <td>${window.esc(item.petugas || "—")}</td>
        <td style="text-align:right">${aksiHtml}</td>
      </tr>`;
    }).join("");

    // Attach click events
    tbody.querySelectorAll(".js-btn-catat").forEach(btn => {
      btn.addEventListener("click", () => {
        openCatatModal(btn.dataset.id, btn.dataset.nama);
      });
    });

    tbody.querySelectorAll(".js-btn-tunda").forEach(btn => {
      btn.addEventListener("click", () => {
        openTundaModal(btn.dataset.id, btn.dataset.nama);
      });
    });
  }

  function formatUsiaIdeal(bln) {
    if (bln === 0) return "0 bln (Lahir)";
    if (bln >= 12) {
      const y = Math.floor(bln / 12);
      const m = bln % 12;
      return m > 0 ? `${y} th ${m} bln` : `${y} tahun (${bln} bln)`;
    }
    return `${bln} bulan`;
  }

  // Handle Catat Modal
  function openCatatModal(vaksinId, vaksinNama) {
    $("catatVaksinId").value = vaksinId;
    $("modalCatatNamaAnak").textContent = childData?.anak?.nama || "—";
    $("modalCatatNamaVaksin").textContent = vaksinNama;
    $("errorTanggalPemberian").style.display = "none";

    // Set today as default date
    const todayStr = new Date().toISOString().split("T")[0];
    $("inputTanggalPemberian").value = todayStr;
    $("inputTanggalPemberian").max = todayStr;

    modalCatat.classList.add("open");
  }

  $("formCatatVaksin")?.addEventListener("submit", async e => {
    e.preventDefault();
    const vaksinId = $("catatVaksinId").value;
    const tgl = $("inputTanggalPemberian").value;
    const errBox = $("errorTanggalPemberian");
    const btnSubmit = $("btnSubmitCatat");

    if (!tgl) {
      errBox.textContent = "Tanggal pemberian wajib diisi.";
      errBox.style.display = "block";
      return;
    }

    try {
      btnSubmit.disabled = true;
      btnSubmit.textContent = "Menyimpan...";

      await window.apiFetch("imunisasi/catat", {
        method: "POST",
        body: JSON.stringify({
          anak_id: anakId,
          vaksin_id: vaksinId,
          tanggal_pemberian: tgl
        })
      });

      modalCatat.classList.remove("open");
      // Reload detail
      await loadDetail();
    } catch (err) {
      console.error(err);
      errBox.textContent = err.message || "Gagal menyimpan pencatatan vaksin.";
      errBox.style.display = "block";
    } finally {
      btnSubmit.disabled = false;
      btnSubmit.textContent = "Simpan Pemberian";
    }
  });

  // Handle Tunda Modal
  function openTundaModal(vaksinId, vaksinNama) {
    $("tundaVaksinId").value = vaksinId;
    $("modalTundaNamaAnak").textContent = childData?.anak?.nama || "—";
    $("modalTundaNamaVaksin").textContent = vaksinNama;
    $("inputAlasanTunda").value = "";
    $("errorAlasanTunda").style.display = "none";

    modalTunda.classList.add("open");
    setTimeout(() => $("inputAlasanTunda").focus(), 100);
  }

  $("formTundaVaksin")?.addEventListener("submit", async e => {
    e.preventDefault();
    const vaksinId = $("tundaVaksinId").value;
    const alasan = $("inputAlasanTunda").value.trim();
    const errBox = $("errorAlasanTunda");
    const btnSubmit = $("btnSubmitTunda");

    if (!alasan || alasan.length < 3) {
      errBox.textContent = "Alasan penundaan wajib diisi minimal 3 karakter (misal: 'Anak sedang demam').";
      errBox.style.display = "block";
      return;
    }

    try {
      btnSubmit.disabled = true;
      btnSubmit.textContent = "Menyimpan...";

      await window.apiFetch("imunisasi/tunda", {
        method: "POST",
        body: JSON.stringify({
          anak_id: anakId,
          vaksin_id: vaksinId,
          alasan: alasan
        })
      });

      modalTunda.classList.remove("open");
      // Reload detail
      await loadDetail();
    } catch (err) {
      console.error(err);
      errBox.textContent = err.message || "Gagal menyimpan penundaan vaksin.";
      errBox.style.display = "block";
    } finally {
      btnSubmit.disabled = false;
      btnSubmit.textContent = "Simpan Penundaan";
    }
  });

  function showError(msg) {
    $("loadingState").style.display = "none";
    $("detailContent").style.display = "none";
    $("errorState").style.display = "block";
    $("errorMsg").textContent = msg;
  }
});
