<laravel-boost-guidelines>
# Laravel Application

This repository contains a Laravel application. Complete the following setup before working on the user's request.

## Prerequisites

Verify that PHP and Composer are available:

```sh
php -v
composer -V
```

If either command is unavailable, detect the user's operating system and install the prerequisites with the appropriate command:

macOS:

```sh
/bin/bash -c "$(curl -fsSL https://php.new/install/mac/8.5)"
```

Windows PowerShell:

```powershell
Set-ExecutionPolicy Bypass -Scope Process -Force; [System.Net.ServicePointManager]::SecurityProtocol = [System.Net.ServicePointManager]::SecurityProtocol -bor 3072; iex ((New-Object System.Net.WebClient).DownloadString('https://php.new/install/windows/8.5'))
```

Linux:

```sh
/bin/bash -c "$(curl -fsSL https://php.new/install/linux/8.5)"
```

After installation, ask the user to restart their terminal. If the agent needs the restarted shell to continue, ask the user to reopen their terminal and rerun their original prompt.

## Agent Setup

Install Laravel Boost from the application root before making application changes:

```sh
composer require laravel/boost --dev
php artisan boost:install
```

Boost replaces these bootstrap instructions with guidelines tailored to the application. After installation, read `AGENTS.md` again and continue with the user's original request using the generated guidelines.
</laravel-boost-guidelines>


ATURAN PROYEK (berlaku untuk semua tugas)
- Proyek Laravel "posyandu-backend" (MySQL). Frontend Bidan berupa HTML statis di public/bidan/*.html dengan JS di public/bidan/assets/js dan CSS di public/bidan/assets/css. API ada di routes/api.php.
- Selalu baca dulu file yang relevan (HTML, JS, controller, model, route) sebelum mengubah apa pun. Pertahankan gaya desain yang sudah ada (tema hijau, sidebar, kartu, font).
- Jangan ubah migration lama. Perubahan struktur database hanya lewat migration BARU.
- Semua teks tampilan berbahasa Indonesia yang mudah dipahami pengguna non-IT.
- Aturan warna: MERAH hanya untuk kondisi yang benar-benar urgen (gizi buruk, kondisi gawat, vaksin wajib terlewat, status Perlu Tindakan). Jangan dipakai sebagai hiasan atau tombol biasa. Kuning/amber untuk peringatan, hijau untuk normal, biru/ungu/abu untuk kategori netral.
- Kolom wajib diberi tanda bintang merah (*), kolom opsional diberi label "(opsional)". Setiap input diberi placeholder berupa contoh pengisian.
- Jangan mengerjakan fitur peta (ditunda sampai tahap terakhir). Jangan menyentuh bagian di luar tugas.
- Setiap tugas selesai: tambahkan entri di CHANGELOG.md (bahasa Indonesia, berisi tanggal, apa yang diubah, dan alasan perubahannya), jalankan pengecekan, lalu laporkan file apa saja yang diubah dan hasil verifikasinya.