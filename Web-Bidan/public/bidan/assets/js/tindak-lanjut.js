/* ============================================
   Tindak Lanjut – Redesigned Logic
   ============================================ */
document.addEventListener("DOMContentLoaded", () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const $ = id => document.getElementById(id);

  let allTL       = [];   // tindak-lanjut records
  let allPem      = [];   // pemeriksaan (approved)
  let allAnak     = [];   // anak list
  let currentTab  = "perlu";
  let activeId    = null; // active tindak-lanjut id

  const today = new Date(); today.setHours(0,0,0,0);

  // ── Helpers ───────────────────────────────────────────
  function ageMonths(tgl) {
    if (!tgl) return null;
    const b = new Date(tgl), n = new Date();
    return (n.getFullYear()-b.getFullYear())*12 + (n.getMonth()-b.getMonth());
  }

  function dateClass(tglStr) {
    if (!tglStr) return "";
    const d = new Date(tglStr); d.setHours(0,0,0,0);
    if (d < today) return "late";
    if (d.getTime() === today.getTime()) return "today";
    return "";
  }

  function kondisiBadge(klas) {
    if (klas === "berisiko")         return `<span class="badge badge-berisiko"><span class="badge-dot"></span> Berisiko</span>`;
    if (klas === "dalam_pemantauan") return `<span class="badge badge-pantau"><span class="badge-dot"></span> Dalam Pemantauan</span>`;
    return `<span class="badge badge-neutral"><span class="badge-dot"></span> —</span>`;
  }

  function statusBadge(s) {
    if (s === "selesai")     return `<span class="badge badge-success"><span class="badge-dot"></span> Selesai</span>`;
    if (s === "berjalan")    return `<span class="badge badge-info"><span class="badge-dot"></span> Berjalan</span>`;
    if (s === "direncanakan") return `<span class="badge badge-warning"><span class="badge-dot"></span> Direncanakan</span>`;
    return `<span class="badge badge-neutral"><span class="badge-dot"></span> ${s||"—"}</span>`;
  }

  function tabFilter(r) {
    const s = r.status || "direncanakan";
    if (currentTab === "perlu")    return s === "direncanakan";
    if (currentTab === "dipantau") return s === "berjalan";
    if (currentTab === "selesai")  return s === "selesai";
    return true;
  }

  // ── Load ──────────────────────────────────────────────
  async function load() {
    $("tlRows").innerHTML = `<tr><td colspan="8" class="empty-state"><div class="spinner" style="margin:0 auto"></div><p style="margin-top:8px">Memuat data...</p></td></tr>`;
    try {
      const [rTL, rPem, rAnak] = await Promise.all([
        window.apiFetch("tindak-lanjut"),
        window.apiFetch("pemeriksaan?status_validasi=disetujui"),
        window.apiFetch("anak")
      ]);
      allTL   = window.toArray(window.unwrap(rTL));
      allPem  = window.toArray(window.unwrap(rPem));
      allAnak = window.toArray(window.unwrap(rAnak));

      // Build posyandu filter
      const posyandus = [...new Map(
        allAnak.map(a => [a.posyandu_id, a.posyandu?.nama_posyandu]).filter(([k])=>k)
      ).entries()];
      $("filterPosyandu").innerHTML = '<option value="">Semua Posyandu</option>' +
        posyandus.map(([id,n])=>`<option value="${id}">${window.esc(n||'ID '+id)}</option>`).join("");

      updateSummary();
      render();
    } catch (e) {
      $("tlRows").innerHTML = `<tr><td colspan="8" class="empty-state"><p style="color:var(--danger)">${window.esc(e.message)}</p></td></tr>`;
    }
  }

  function updateSummary() {
    const thisMonth = new Date(); thisMonth.setDate(1); thisMonth.setHours(0,0,0,0);

    $("sumPerlu").textContent    = allTL.filter(r=>r.status==="direncanakan").length;
    $("sumDipantau").textContent = allTL.filter(r=>r.status==="berjalan").length;
    $("sumSelesai").textContent  = allTL.filter(r=>{
      if(r.status!=="selesai") return false;
      const d = new Date(r.updated_at||r.tanggal_rencana||"");
      return d >= thisMonth;
    }).length;

    const terlambat = allTL.filter(r=>{
      if (r.status==="selesai") return false;
      if (!r.tanggal_rencana) return false;
      const d = new Date(r.tanggal_rencana); d.setHours(0,0,0,0);
      return d <= today;
    }).length;
    $("sumTerlambat").textContent = terlambat;

    // Badge on tab
    const n = allTL.filter(r=>r.status==="direncanakan").length;
    const b = $("badgePerlu");
    if (b) { b.textContent = n; b.style.display = n>0?"inline-block":"none"; }
  }

  // ── Render Table ──────────────────────────────────────
  function render() {
    const q       = ($("searchInput")?.value||"").toLowerCase();
    const fPos    = $("filterPosyandu")?.value||"";
    const fStatus = $("filterStatus")?.value||"";
    const fJenis  = $("filterJenis")?.value||"";

    const filtered = allTL.filter(r => {
      if (!tabFilter(r)) return false;
      if (fStatus && r.status !== fStatus) return false;
      if (fJenis  && r.jenis_tindak_lanjut !== fJenis) return false;

      const anak   = r.pemeriksaan?.anak || {};
      const kader  = r.pemeriksaan?.kader || {};
      const psnd   = anak.posyandu || {};

      if (fPos && String(anak.posyandu_id) !== fPos) return false;

      const text = `${anak.nama||""} ${kader.name||""} ${psnd.nama_posyandu||""} ${r.keterangan||""}`.toLowerCase();
      return !q || text.includes(q);
    });

    const tbody = $("tlRows");
    if (!filtered.length) {
      tbody.innerHTML = `<tr><td colspan="8" class="empty-state"><p>Tidak ada data ditemukan pada tab ini.</p></td></tr>`;
      return;
    }

    tbody.innerHTML = filtered.map((r,i) => {
      const anak   = r.pemeriksaan?.anak || {};
      const kader  = r.pemeriksaan?.kader || {};
      const psnd   = anak.posyandu || {};
      const klas   = r.pemeriksaan?.klasifikasi_kondisi || null;
      const tglStr = r.tanggal_rencana;
      const dc     = dateClass(tglStr);

      const tglDisplay = tglStr
        ? `<span class="tgl-cell ${dc}">${window.formatDate(tglStr)}${dc==="late"?" ⚠️":dc==="today"?" 🔔":""}</span>`
        : `<span style="color:var(--text-muted)">Belum dijadwal</span>`;

      const init = (anak.nama||"?").charAt(0).toUpperCase();

      return `<tr style="cursor:pointer" onclick="window.openDetail(${r.id})">
        <td style="color:var(--text-muted); text-align:center;">${i+1}</td>
        <td>
          <div style="font-weight:700; font-size:13px; color:var(--text-primary); line-height:1.3;">${window.esc(anak.nama||"—")}</div>
          <div style="font-size:11px; color:var(--text-muted); margin-top:2px;">${ageMonths(anak.tanggal_lahir)??""} bulan</div>
        </td>
        <td>
          <div style="font-size:13px; font-weight:500; color:var(--text-primary);">${window.esc(psnd.nama_posyandu||"—")}</div>
          <div style="font-size:11px; color:var(--text-muted); margin-top:1px;">Kader: ${window.esc(kader.name||"—")}</div>
        </td>
        <td style="text-align:center;">${kondisiBadge(klas)}</td>
        <td style="font-size:12.5px; color:var(--text-primary); line-height:1.4;">${window.esc(r.keterangan||"—")}</td>
        <td style="font-size:12.5px; font-weight:500; white-space:nowrap;">${window.esc(r.jenis_tindak_lanjut||"—")}</td>
        <td style="white-space:nowrap;">${tglDisplay}</td>
        <td style="text-align:center;">
          <button class="btn btn-sm btn-primary" style="white-space:nowrap; padding:6px 12px; font-size:12px; font-weight:600;" onclick="event.stopPropagation();window.openDetail(${r.id})">
            ${currentTab==="selesai" ? "Detail" : "Tindak Lanjut"}
          </button>
        </td>
      </tr>`;
    }).join("");
  }

  // ── Detail Modal ──────────────────────────────────────
  window.openDetail = async (id) => {
    const r = allTL.find(x=>x.id===Number(id));
    if (!r) return;
    activeId = id;

    const anak  = r.pemeriksaan?.anak || {};
    const kader = r.pemeriksaan?.kader || {};
    const psnd  = anak.posyandu || {};

    // Profile strip
    $("dmInit").textContent    = (anak.nama||"?").charAt(0).toUpperCase();
    $("dmNama").textContent    = anak.nama || "—";
    const am = ageMonths(anak.tanggal_lahir);
    $("dmUsia").textContent    = am !== null ? `${am} bulan` : "—";
    $("dmJk").textContent      = (anak.jenis_kelamin || "").toLowerCase() === "perempuan" ? "Perempuan" : "Laki-laki";
    $("dmPosyandu").textContent= psnd.nama_posyandu || "—";

    // Form
    $("dmMasalah").value       = r.keterangan || "";
    $("dmJenis").value         = r.jenis_tindak_lanjut || "";
    $("dmTanggalRencana").value= r.tanggal_rencana ? String(r.tanggal_rencana).slice(0,10) : "";
    $("dmStatus").value        = r.status || "direncanakan";
    $("dmCatatan").value       = r.catatan_klinis || "";

    // Readonly if selesai
    const done = r.status === "selesai";
    ["dmMasalah","dmJenis","dmTanggalRencana","dmStatus","dmCatatan"].forEach(fid=>{
      $(fid).disabled = done;
    });
    $("dmBtnSimpan").style.display = done ? "none" : "";

    // Riwayat: filter all TL for same anak
    const anakId = anak.id;
    const riwayat = allTL.filter(x=>{
      const xa = x.pemeriksaan?.anak || {};
      return xa.id === anakId;
    }).sort((a,b)=>new Date(b.created_at||0)-new Date(a.created_at||0));

    $("dmRiwayatList").innerHTML = riwayat.length ? riwayat.map((x,i)=>`
      <div class="hist-item ${i===0?"first":""}">
        <div class="hist-date">${window.formatDate(x.created_at||x.tanggal_rencana)} · ${window.esc(x.jenis_tindak_lanjut||"—")}</div>
        <div class="hist-text">${window.esc(x.keterangan||"—")}</div>
        ${x.catatan_klinis?`<div class="hist-text" style="color:var(--text-muted);font-style:italic">${window.esc(x.catatan_klinis)}</div>`:""}
        <div style="margin-top:4px">${statusBadge(x.status)}</div>
      </div>`).join("")
      : `<p class="empty-state" style="padding:16px 0">Belum ada riwayat tindak lanjut.</p>`;

    // Grafik
    const pemAnak = allPem.filter(p=>String(p.anak_id)===String(anakId))
      .sort((a,b)=>new Date(a.tanggal_pemeriksaan)-new Date(b.tanggal_pemeriksaan));
    renderMiniChart("dmChartBB", pemAnak, "berat_badan", "#F59E0B");
    renderMiniChart("dmChartTB", pemAnak, "tinggi_badan","#10B981");

    // Reset to first tab
    document.querySelectorAll(".dm-tab-btn").forEach(b=>b.classList.remove("active"));
    document.querySelectorAll(".dm-tab-panel").forEach(p=>p.classList.remove("active"));
    document.querySelector(".dm-tab-btn[data-dmtab='form']")?.classList.add("active");
    $("dmTabForm").classList.add("active");

    $("detailModal").classList.add("show");
  };

  function renderMiniChart(containerId, data, key, color) {
    const el = $(containerId);
    if (!data.length) { el.innerHTML = `<p style="font-size:12px;color:var(--text-muted);align-self:center">Belum ada data</p>`; return; }
    const maxV = Math.max(...data.map(d=>parseFloat(d[key]||0)||0), 1);
    el.innerHTML = data.map(d=>{
      const v = parseFloat(d[key]||0)||0;
      const h = (v/(maxV*1.2))*100;
      const lbl = new Date(d.tanggal_pemeriksaan).toLocaleDateString("id",{month:"short",year:"2-digit"});
      return `<div style="flex:1;display:flex;flex-direction:column;align-items:center;justify-content:flex-end;gap:2px">
        <div style="font-size:9px;color:var(--text-muted)">${v}</div>
        <div style="height:${h}%;background:${color};width:100%;border-radius:3px 3px 0 0;min-height:3px;max-width:32px"></div>
        <div style="font-size:9px;color:var(--text-muted);text-align:center;width:100%">${lbl}</div>
      </div>`;
    }).join("");
  }

  // Inner DM tabs
  document.querySelectorAll(".dm-tab-btn").forEach(btn =>
    btn.addEventListener("click", ()=>{
      document.querySelectorAll(".dm-tab-btn").forEach(b=>b.classList.remove("active"));
      document.querySelectorAll(".dm-tab-panel").forEach(p=>p.classList.remove("active"));
      btn.classList.add("active");
      $("dmTab"+btn.dataset.dmtab.charAt(0).toUpperCase()+btn.dataset.dmtab.slice(1)).classList.add("active");
    })
  );

  // Save
  $("dmBtnSimpan")?.addEventListener("click", async () => {
    if (!activeId) return;
    const btn = $("dmBtnSimpan");
    btn.disabled = true; btn.textContent = "Menyimpan...";
    try {
      await window.apiFetch(`tindak-lanjut/${activeId}`, {
        method: "PUT",
        body: JSON.stringify({
          jenis_tindak_lanjut : $("dmJenis").value,
          keterangan          : $("dmMasalah").value,
          tanggal_rencana     : $("dmTanggalRencana").value || null,
          status              : $("dmStatus").value,
          catatan_klinis      : $("dmCatatan").value
        })
      });
      window.showToast("Tindak lanjut berhasil disimpan.");
      $("detailModal").classList.remove("show");
      await load();
    } catch (e) {
      window.showToast(e.message, "error");
    } finally {
      btn.disabled = false; btn.textContent = "Simpan Tindak Lanjut";
    }
  });

  // Close modal
  const closeDetail = () => $("detailModal").classList.remove("show");
  $("closeDetailModal")?.addEventListener("click", closeDetail);
  $("dmBtnBatal")?.addEventListener("click", closeDetail);
  $("detailModal")?.addEventListener("click", e=>{ if(e.target===$("detailModal")) closeDetail(); });

  // Outer tabs
  document.querySelectorAll(".tab-btn").forEach(btn =>
    btn.addEventListener("click", ()=>{
      document.querySelectorAll(".tab-btn").forEach(b=>b.classList.remove("active"));
      btn.classList.add("active");
      currentTab = btn.dataset.tab;
      render();
    })
  );

  // Filters / Search
  $("refreshButton")?.addEventListener("click", load);
  $("searchInput")?.addEventListener("input", render);
  $("filterPosyandu")?.addEventListener("change", render);
  $("filterStatus")?.addEventListener("change", render);
  $("filterJenis")?.addEventListener("change", render);

  // ── Init ──────────────────────────────────────────────
  load();
});
