/* ============================================
   Auth / Login Handler
   ============================================ */
document.addEventListener("DOMContentLoaded", () => {
  const form = document.getElementById("loginForm");
  const message = document.getElementById("loginMessage");
  const button = document.getElementById("loginButton");
  const toggleBtn = document.getElementById("togglePassword");
  const passwordInput = document.getElementById("password");

  // Toggle password visibility
  toggleBtn?.addEventListener("click", () => {
    const isPassword = passwordInput.type === "password";
    passwordInput.type = isPassword ? "text" : "password";
    toggleBtn.innerHTML = isPassword
      ? '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/><line x1="1" y1="1" x2="23" y2="23"/></svg> Sembunyikan'
      : '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg> Tampilkan';
  });

  // Login submit
  form?.addEventListener("submit", async (e) => {
    e.preventDefault();
    message.className = "message hidden";
    button.disabled = true;
    button.innerHTML = '<div class="spinner" style="border-top-color:#fff;border-color:rgba(255,255,255,0.3);width:18px;height:18px"></div> Memproses...';

    try {
      const result = await window.apiFetch("login", {
        method: "POST",
        body: JSON.stringify({
          email: document.getElementById("email").value.trim(),
          password: passwordInput.value
        })
      });

      const payload = result.data ?? result;
      const token = payload.token ?? payload.access_token ?? payload.plainTextToken;
      const user = payload.user ?? payload;

      if (!token) throw new Error("Token tidak ditemukan pada respons.");
      if (user.role && user.role !== "bidan") throw new Error("Akun ini bukan akun Bidan. Gunakan aplikasi mobile untuk login sebagai Kader.");

      localStorage.setItem("posyandu_token", token);
      localStorage.setItem("posyandu_user", JSON.stringify(user));
      location.href = "dashboard.html";
    } catch (error) {
      message.textContent = error.message || "Email atau kata sandi tidak sesuai.";
      message.className = "message error";
    } finally {
      button.disabled = false;
      button.innerHTML = 'Masuk <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M5 12h14M12 5l7 7-7 7"/></svg>';
    }
  });
});