document.addEventListener("DOMContentLoaded", () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const $ = id => document.getElementById(id);

  // ── State ────────────────────────────────────────────────
  let selectedFile = null;
  let validRows    = [];
  let invalidRows  = [];

  // ── Steps UI helper ──────────────────────────────────────
  function setStep(n) {
    [1, 2, 3].forEach(i => {
      const el = $(`step${i}`);
      if (el) {
        el.classList.remove("active", "done");
        if (i < n)  el.classList.add("done");
        if (i === n) el.classList.add("active");
      }
    });
    $("sectionUpload").classList.toggle("section-hidden",  n !== 1);
    $("sectionPreview").classList.toggle("section-hidden", n !== 2);
    $("sectionResult").classList.toggle("section-hidden",  n !== 3);
  }

  // ── Template Download ─────────────────────────────────────
  $("btnDownloadTemplate")?.addEventListener("click", async () => {
    const btn = $("btnDownloadTemplate");
    btn.disabled = true;
    btn.innerHTML = "Mengunduh...";
    try {
      const token = window.getToken();
      const res   = await fetch(window.API_URL("kader/template"), {
        headers: { "Authorization": `Bearer ${token}`, "Accept": "application/json" }
      });
      if (!res.ok) throw new Error("Gagal mengunduh template");
      const blob = await res.blob();
      const url  = URL.createObjectURL(blob);
      const a    = document.createElement("a");
      a.href     = url;
      a.download = "Template_Import_Data_Kader_Posyandu.xlsx";
      a.click();
      URL.revokeObjectURL(url);
    } catch (e) {
      window.showToast(e.message, "error");
    } finally {
      btn.disabled = false;
      btn.innerHTML = `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg> Download Template Excel Kader`;
    }
  });

  // ── File Upload Zone ──────────────────────────────────────
  const zone  = $("uploadZone");
  const input = $("fileInput");

  zone?.addEventListener("click", () => input?.click());

  zone?.addEventListener("dragover", e => {
    e.preventDefault();
    zone.classList.add("drag-over");
  });
  zone?.addEventListener("dragleave", () => zone.classList.remove("drag-over"));
  zone?.addEventListener("drop", e => {
    e.preventDefault();
    zone.classList.remove("drag-over");
    const file = e.dataTransfer.files[0];
    if (file) setFile(file);
  });

  input?.addEventListener("change", () => {
    if (input.files[0]) setFile(input.files[0]);
  });

  function setFile(file) {
    if (!file.name.match(/\.(xlsx|xls)$/i)) {
      window.showToast("Format file tidak didukung. Gunakan .xlsx", "error");
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      window.showToast("Ukuran file maksimal 5 MB", "error");
      return;
    }
    selectedFile = file;
    zone.classList.add("has-file");
    const fc = $("fileChosen");
    if (fc) {
      fc.textContent = `✓ ${file.name} (${(file.size / 1024).toFixed(1)} KB)`;
      fc.style.display = "block";
    }
    const btnVal = $("btnValidate");
    if (btnVal) btnVal.disabled = false;
  }

  // ── Validate (Periksa Data) ───────────────────────────────
  $("btnValidate")?.addEventListener("click", async () => {
    if (!selectedFile) return;
    const btn = $("btnValidate");
    btn.disabled = true;
    btn.innerHTML = "Memeriksa...";

    try {
      const token = window.getToken();

      const form = new FormData();
      form.append("file", selectedFile);

      const res  = await fetch(window.API_URL("kader/validate-import"), {
        method: "POST",
        headers: { "Authorization": `Bearer ${token}` },
        body: form,
      });
      const json = await res.json();

      if (!res.ok) {
        window.showToast(json.message || "Validasi gagal", "error");
        return;
      }

      validRows   = json.valid   || [];
      invalidRows = json.invalid || [];
      renderPreview(json.summary);
      setStep(2);

    } catch (e) {
      window.showToast(e.message, "error");
    } finally {
      btn.disabled = false;
      btn.innerHTML = `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 11l3 3L22 4"/></svg> Periksa Data`;
    }
  });

  // ── Render Preview Table ──────────────────────────────────
  function renderPreview(summary) {
    $("previewTotal").textContent   = summary.total;
    $("previewValid").textContent   = summary.valid;
    $("previewInvalid").textContent = summary.invalid;

    const hasInvalid = summary.invalid > 0;
    $("warnInvalid").classList.toggle("section-hidden", !hasInvalid);

    const btnImport = $("btnDoImport");
    btnImport.disabled = summary.valid === 0;
    $("btnImportLabel").textContent = summary.valid > 0
      ? `Import ${summary.valid} Data Valid`
      : "Tidak Ada Data Valid";

    const tbody = $("previewRows");
    const allRows = [
      ...validRows.map(r => ({ ...r, _ok: true })),
      ...invalidRows.map(r => ({ ...r, _ok: false })),
    ].sort((a, b) => a.row - b.row);

    tbody.innerHTML = allRows.map(r => {
      const statusBadge = r._ok
        ? `<span class="badge badge-success"><span class="badge-dot"></span> Valid</span>`
        : `<span class="badge badge-danger"><span class="badge-dot"></span> Error</span>`;

      const errHtml = !r._ok && r.errors
        ? r.errors.map(e => `<span class="err-badge">• ${window.esc(e)}</span>`).join("")
        : "";

      const statusAktifBadge = r.status_aktif === "aktif"
        ? `<span class="badge badge-success" style="font-size:11px">Aktif</span>`
        : `<span class="badge badge-gray" style="font-size:11px">Tidak Aktif</span>`;

      return `<tr class="${r._ok ? "row-valid" : "row-invalid"}">
        <td style="font-size:12px;color:var(--text-muted)">${r.row}</td>
        <td>${statusBadge}</td>
        <td><b>${window.esc(r.name || "—")}</b></td>
        <td><span style="font-family:monospace;font-size:12px">${window.esc(r.nik || "—")}</span></td>
        <td>${window.esc(r.email || "—")}</td>
        <td>${window.esc(r.no_telepon || "—")}</td>
        <td>${window.esc(r.nama_posyandu || "—")}</td>
        <td>${window.esc(r.wilayah_kerja || "—")}</td>
        <td>${statusAktifBadge}</td>
        <td>${errHtml || '<span style="color:var(--text-muted);font-size:12px">—</span>'}</td>
      </tr>`;
    }).join("");
  }

  // ── Upload Ulang & Batal ───────────────────────────────────
  $("btnReupload")?.addEventListener("click", resetToUpload);
  $("btnCancelImport")?.addEventListener("click", () => { window.location.href = "kader.html"; });

  function resetToUpload() {
    selectedFile = null;
    validRows    = [];
    invalidRows  = [];
    if ($("fileInput")) $("fileInput").value = "";
    if ($("fileChosen")) $("fileChosen").style.display = "none";
    zone?.classList.remove("has-file", "drag-over");
    if ($("btnValidate")) $("btnValidate").disabled = true;
    setStep(1);
  }

  // ── Do Import ─────────────────────────────────────────────
  $("btnDoImport")?.addEventListener("click", async () => {
    if (!validRows.length) return;

    const btn = $("btnDoImport");
    btn.disabled = true;
    btn.innerHTML = "Menyimpan...";

    try {
      const token = window.getToken();

      const payload = validRows.map(r => ({
        row:               r.row,
        name:              r.name,
        nik:               r.nik,
        email:             r.email,
        no_telepon:        r.no_telepon,
        posyandu_id:       r.posyandu_id,
        wilayah_kerja:     r.wilayah_kerja,
        tanggal_bergabung: r.tanggal_bergabung,
        status_aktif:      r.status_aktif,
        alamat:            r.alamat || null,
        password:          r.password || "password123",
      }));

      const res = await fetch(window.API_URL("kader/import"), {
        method: "POST",
        headers: {
          "Authorization": `Bearer ${token}`,
          "Content-Type": "application/json",
          "Accept": "application/json",
        },
        body: JSON.stringify({ rows: payload }),
      });
      const json = await res.json();

      if (!res.ok) {
        window.showToast(json.message || "Import gagal", "error");
        return;
      }

      renderResult(json);
      setStep(3);

    } catch (e) {
      window.showToast(e.message, "error");
    } finally {
      btn.disabled = false;
      btn.innerHTML = `<svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2"><polyline points="16 16 12 12 8 16"/><line x1="12" y1="12" x2="12" y2="21"/><path d="M20.39 18.39A5 5 0 0 0 18 9h-1.26A8 8 0 1 0 3 16.3"/></svg> Import Data Valid`;
    }
  });

  // ── Render Result ─────────────────────────────────────────
  function renderResult(json) {
    const hasFailed = json.failed && json.failed.length > 0;

    $("resultTitle").textContent  = json.saved > 0 ? "Import Selesai!" : "Import Gagal";
    $("resultMessage").textContent = json.message;

    const icon = $("resultIcon");
    if (json.saved > 0) {
      icon.style.background = "#ECFDF5";
      icon.style.color      = "#059669";
      icon.innerHTML = `<svg viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>`;
    } else {
      icon.style.background = "#FEF2F2";
      icon.style.color      = "#DC2626";
      icon.innerHTML = `<svg viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>`;
    }

    if (hasFailed) {
      $("resultFailed").classList.remove("section-hidden");
      $("failedRows").innerHTML = json.failed.map(f =>
        `<tr><td>${f.row}</td><td>${window.esc(f.name || f.nama)}</td><td style="color:var(--danger)">${window.esc(f.error)}</td></tr>`
      ).join("");
    } else {
      $("resultFailed").classList.add("section-hidden");
    }
  }

  // ── Import Lagi ───────────────────────────────────────────
  $("btnImportAgain")?.addEventListener("click", () => {
    resetToUpload();
    setStep(1);
  });

  // Init
  setStep(1);
});
