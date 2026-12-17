/* ============================================
   Settings Page (Profil & Ubah Kata Sandi Bidan)
   ============================================ */
document.addEventListener("DOMContentLoaded", async () => {
  if (!window.requireAuth()) return;
  window.initShell();

  const bannerInitial = document.getElementById("bannerInitial");
  const bannerName = document.getElementById("bannerName");
  const bannerEmail = document.getElementById("bannerEmail");
  const bannerRole = document.getElementById("bannerRole");
  const bannerStatus = document.getElementById("bannerStatus");

  const inputName = document.getElementById("inputName");
  const inputEmail = document.getElementById("inputEmail");
  const inputPhone = document.getElementById("inputPhone");
  const inputAddress = document.getElementById("inputAddress");

  const profileForm = document.getElementById("profileForm");
  const profileAlert = document.getElementById("profileAlert");
  const btnSaveProfile = document.getElementById("btnSaveProfile");

  const passwordForm = document.getElementById("passwordForm");
  const passwordAlert = document.getElementById("passwordAlert");
  const btnSavePassword = document.getElementById("btnSavePassword");

  const setAlert = (el, msg, type) => {
    if (!el) return;
    if (!msg) {
      el.className = "alert-inline";
      el.textContent = "";
      return;
    }
    el.className = `alert-inline ${type}`;
    el.textContent = msg;
  };

  const applyUserToUI = (user) => {
    if (!user) return;
    const name = user.name || "Bidan";
    const initial = name.trim().charAt(0).toUpperCase() || "B";
    bannerInitial.textContent = initial;
    bannerName.textContent = name;
    bannerEmail.textContent = user.email || "—";
    bannerRole.textContent = user.role === "bidan" ? "Bidan Pembina" : (user.role || "Pengguna");
    bannerStatus.textContent = user.is_active === false ? "Status: Nonaktif" : "Status: Aktif";

    inputName.value = user.name || "";
    inputEmail.value = user.email || "";
    inputPhone.value = user.no_telepon || "";
    inputAddress.value = user.alamat || "";

    document.querySelectorAll(".js-user-name").forEach(el => el.textContent = name);
    document.querySelectorAll(".js-user-initial").forEach(el => el.textContent = initial);
    localStorage.setItem("posyandu_user", JSON.stringify(user));
  };

  // Muat profil live dari GET /api/me
  try {
    const res = await window.apiFetch("me");
    applyUserToUI(window.unwrap(res));
  } catch (err) {
    applyUserToUI(window.getUser());
    setAlert(profileAlert, err.message || "Gagal memuat data profil terbaru.", "error");
  }

  // Simpan perubahan profil via PUT /api/me
  profileForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    setAlert(profileAlert, "", "");
    btnSaveProfile.disabled = true;
    btnSaveProfile.textContent = "Menyimpan...";

    try {
      const res = await window.apiFetch("me", {
        method: "PUT",
        body: JSON.stringify({
          name: inputName.value.trim(),
          no_telepon: inputPhone.value.trim() || null,
          alamat: inputAddress.value.trim() || null
        })
      });
      const updated = window.unwrap(res);
      applyUserToUI(updated);
      setAlert(profileAlert, res.message || "Profil berhasil diperbarui.", "success");
      window.showToast("Profil Bidan berhasil diperbarui", "success");
    } catch (err) {
      setAlert(profileAlert, err.message || "Gagal menyimpan profil.", "error");
    } finally {
      btnSaveProfile.disabled = false;
      btnSaveProfile.textContent = "Simpan Perubahan Profil";
    }
  });

  // Ubah kata sandi via PUT /api/me/password
  passwordForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    setAlert(passwordAlert, "", "");

    const currentPassword = document.getElementById("currentPassword").value;
    const newPassword = document.getElementById("newPassword").value;
    const confirmPassword = document.getElementById("confirmPassword").value;

    if (newPassword !== confirmPassword) {
      setAlert(passwordAlert, "Konfirmasi kata sandi baru tidak cocok.", "error");
      return;
    }

    btnSavePassword.disabled = true;
    btnSavePassword.textContent = "Memperbarui...";

    try {
      const res = await window.apiFetch("me/password", {
        method: "PUT",
        body: JSON.stringify({
          current_password: currentPassword,
          password: newPassword,
          password_confirmation: confirmPassword
        })
      });
      passwordForm.reset();
      setAlert(passwordAlert, res.message || "Kata sandi berhasil diperbarui.", "success");
      window.showToast("Kata sandi berhasil diperbarui", "success");
    } catch (err) {
      setAlert(passwordAlert, err.message || "Gagal memperbarui kata sandi.", "error");
    } finally {
      btnSavePassword.disabled = false;
      btnSavePassword.textContent = "Perbarui Kata Sandi";
    }
  });
});
