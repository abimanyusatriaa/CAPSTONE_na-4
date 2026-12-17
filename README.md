[PANDUAN_DEVELOPER_SiKumbangMadu.md](https://github.com/user-attachments/files/36489998/PANDUAN_DEVELOPER_SiKumbangMadu.md)
# Panduan Developer SiKumbangMadu

SiKumbangMadu adalah sistem informasi pemantauan tumbuh kembang anak untuk posyandu di wilayah Puskesmas Gamping 1.

Sistem ini terdiri atas tiga komponen yang saling terhubung:

| Komponen | Pengguna | Teknologi | Lokasi |
|---|---|---|---|
| Backend API | Semua peran | Laravel 13, PHP 8.3, Sanctum, MySQL/MariaDB | `backend-web/` |
| Web Bidan | Bidan | HTML, CSS, JavaScript | `backend-web/public/bidan/` |
| Aplikasi Kader | Kader | Android, Kotlin, Jetpack Compose, Retrofit | `mobile-kader/` |

Alur utamanya: **Kader** mencatat anak dan pemeriksaan melalui aplikasi mobile, sedangkan **Bidan** memvalidasi serta menindaklanjuti data melalui web. Keduanya menggunakan API yang sama.

## Daftar isi

1. [Struktur repository](#1-struktur-repository)
2. [Menjalankan backend dan web Bidan](#2-menjalankan-backend-dan-web-bidan)
3. [Menjalankan aplikasi mobile Kader](#3-menjalankan-aplikasi-mobile-kader)
4. [Peran dan hak akses](#4-peran-dan-hak-akses)
5. [Fitur dan lokasi kode](#5-fitur-dan-lokasi-kode)
6. [Endpoint API utama](#6-endpoint-api-utama)
7. [Aturan bisnis](#7-aturan-bisnis)
8. [Alur kerja Git](#8-alur-kerja-git)
9. [Pengujian](#9-pengujian)
10. [Masalah umum](#10-masalah-umum)
11. [Keterbatasan yang diketahui](#11-keterbatasan-yang-diketahui)

---

## 1. Struktur repository

```text
na-4/
├── backend-web/
│   ├── app/Http/Controllers/Api/   # Controller API per fitur
│   ├── app/Models/                 # Model Laravel
│   ├── database/migrations/        # Skema database
│   ├── database/seeders/           # Data contoh
│   ├── public/bidan/               # File web Bidan
│   │   ├── login.html
│   │   ├── dashboard.html
│   │   └── ...
│   └── routes/api.php              # Daftar endpoint API
└── mobile-kader/
    └── app/src/main/
        ├── assets/env.properties   # Konfigurasi alamat API
        └── java/com/example/sikumbangmadu_kader/
            ├── data/               # Retrofit, repository, dan model respons
            └── ui/                 # Layar login, dashboard, anak, peta, dan lainnya
```

---

## 2. Menjalankan backend dan web Bidan

### Prasyarat

- PHP 8.3
- Composer
- MySQL atau MariaDB
- Node.js, hanya jika perlu membangun aset bawaan Laravel

> Gunakan MySQL atau MariaDB. Migrasi proyek ditulis untuk MySQL dan tidak didukung untuk dijalankan pada SQLite.

### Langkah menjalankan

```bash
cd backend-web
composer install
cp .env.example .env
php artisan key:generate
php artisan migrate --force
php artisan db:seed
php artisan serve
```

Isi `DB_DATABASE`, `DB_USERNAME`, dan `DB_PASSWORD` pada file `.env` sebelum menjalankan migrasi.

Setelah server berjalan:

- Backend API: `http://127.0.0.1:8000`
- Web Bidan: `http://127.0.0.1:8000/bidan/login.html`

### Akun contoh

Semua akun hasil seeder menggunakan kata sandi `password`.

| Peran | Email |
|---|---|
| Admin | `admin@dummy.test` |
| Bidan | `bidan.ratih@dummy.test`, `bidan.ningsih@dummy.test`, `bidan.maryam@dummy.test` |
| Kader | `kader.<nama>@dummy.test`, contohnya `kader.indah_permatasari@dummy.test` |

Untuk membersihkan data contoh, jalankan:

```bash
php artisan dummy:clean
```

Gunakan `php artisan dummy:clean --help` untuk melihat opsi yang tersedia.

### Catatan web Bidan

- Halaman web merupakan file HTML statis pada `public/bidan/`; tidak ada proses build halaman.
- Peta Leaflet dan grafik Chart.js dimuat dari CDN, sehingga diperlukan koneksi internet.
- Token login disimpan pada `localStorage` dengan kunci `posyandu_token`.
- Semua halaman menggunakan `config.js` untuk sidebar, notifikasi, dan fungsi `apiFetch`.

---

## 3. Menjalankan aplikasi mobile Kader

### Prasyarat

- Android Studio versi terbaru
- JDK bawaan Android Studio
- Emulator atau perangkat Android dengan `minSdk 24`

### Langkah menjalankan

1. Buka folder `mobile-kader/` di Android Studio.
2. Tunggu proses sinkronisasi Gradle selesai.
3. Jalankan backend terlebih dahulu.
4. Atur alamat API pada `app/src/main/assets/env.properties`:

| Perangkat | Nilai `API_BASE_URL` |
|---|---|
| Emulator Android | `http://10.0.2.2:8000/api/` |
| HP fisik pada jaringan Wi-Fi yang sama | `http://<IP-laptop>:8000/api/` |

5. Untuk HP fisik, jalankan backend dengan perintah berikut agar dapat diakses oleh jaringan lokal:

```bash
php artisan serve --host=0.0.0.0
```

6. Pastikan firewall laptop mengizinkan akses ke port `8000`.
7. Jalankan aplikasi dan login menggunakan akun Kader contoh.

Aplikasi mengizinkan koneksi HTTP biasa melalui `usesCleartextTraffic=true`, sehingga HTTPS tidak diperlukan untuk pengujian lokal.

---

## 4. Peran dan hak akses

| Peran | Kemampuan utama |
|---|---|
| Admin | Mengelola data Bidan |
| Bidan | Mengelola anak, Kader, posyandu, dan jadwal kunjungan; memvalidasi pemeriksaan; membuat tindak lanjut; membuka laporan |
| Kader | Menambah anak, mencatat pemeriksaan, melihat penugasan, peta, dan laporan |

Hak akses penting:

- Akun Kader tidak dapat login ke web Bidan.
- Autentikasi menggunakan token Laravel Sanctum.
- Kader tidak dapat mengubah atau menghapus data anak.

---

## 5. Fitur dan lokasi kode

### Web Bidan

Lokasi halaman: `backend-web/public/bidan/`

| Fitur | Halaman | Controller utama |
|---|---|---|
| Login dan pengaturan akun | `login.html`, `settings.html` | `AuthController` |
| Dashboard | `dashboard.html` | `DashboardController` |
| Data dan monitoring anak | `monitoring.html`, `monitoring-detail.html`, `anak-form.html`, `anak-detail.html` | `AnakController`, `MonitoringController` |
| Import anak dan Kader | `anak-import.html`, `kader-import.html` | `AnakImportController`, `KaderImportController` |
| Jadwal kunjungan | `kunjungan.html` | `KunjunganController` |
| Validasi pemeriksaan | `validasi.html` | `ValidasiController` |
| Tindak lanjut | `tindak-lanjut.html` | `TindakLanjutController` |
| Data Kader | `kader.html`, `kader-form.html` | `KaderController` |
| Unit posyandu | `posyandu.html`, `posyandu-form.html` | `PosyanduController` |
| Laporan bulanan | `laporan.html` | `LaporanController` |

### Aplikasi Kader

Lokasi layar: package `ui/` pada `sikumbangmadu_kader`

- Login: `login/`
- Beranda dan penugasan: `dashboard/`, `visit/`
- Data anak: `child/`
- Peta persebaran: `maps/`, `screens/maps/`
- Laporan: `report/`
- Profil: `profile/`
- Notifikasi: `notification/`

---

## 6. Endpoint API utama

Endpoint berikut berada di bawah awalan `/api`. Permintaan autentikasi mengirimkan header:

```text
Authorization: Bearer <token>
```

| Method | Endpoint | Keterangan |
|---|---|---|
| POST | `/login`, `/logout` | Login dan logout |
| GET, PUT | `/me`, `/me/password` | Profil dan kata sandi |
| CRUD | `/anak`, `/kader`, `/posyandu`, `/kunjungan`, `/validasi`, `/tindak-lanjut`, `/pemeriksaan` | Data utama |
| POST | `/kunjungan/{id}/selesaikan`, `/kunjungan/{id}/batalkan` | Mengubah status kunjungan |
| POST | `/kader/{id}/reset-password`, `/kader/{id}/toggle-status` | Mengelola akun Kader |
| GET, POST | `/anak/template`, `/anak/validate-import`, `/anak/import` | Import data anak dari Excel |
| GET, POST | `/kader/template`, `/kader/validate-import`, `/kader/import` | Import data Kader dari Excel |
| GET | `/dashboard`, `/dashboard/peta`, `/monitoring`, `/laporan` | Ringkasan dan laporan |
| POST | `/imunisasi/catat`, `/imunisasi/tunda` | Pencatatan imunisasi |

Daftar endpoint lengkap tersedia pada `backend-web/routes/api.php`.

---

## 7. Aturan bisnis

### Jadwal kunjungan

- Bidan membuat jadwal untuk satu Kader pada satu tanggal.
- Posyandu dan lokasi diisi otomatis dari posyandu Kader.
- Satu Kader tidak boleh memiliki dua jadwal pada tanggal yang sama.
- Tanggal kunjungan tidak boleh berada di masa lalu.

### Penugasan Kader

- Penugasan hanya muncul untuk Kader yang memiliki jadwal kunjungan.
- Penugasan berisi semua anak pada posyandu Kader tersebut.
- Status **Sudah Dikunjungi** dihitung dari pemeriksaan pada periode jadwal aktif.

### Penghapusan data

- Anak tidak dapat dihapus jika sudah memiliki data pemeriksaan.
- Penghapusan anak menggunakan soft delete.
- Kader tidak dapat dihapus jika sudah memiliki data pemeriksaan.
- Posyandu tidak dapat dihapus jika masih memiliki Kader atau anak.

### Identitas dan kata sandi

- NIK Kader wajib terdiri atas 16 digit dan harus unik.
- Kata sandi bawaan dari proses reset adalah `password123`.

### Validasi pemeriksaan

- Validasi wajib memilih klasifikasi: **Normal**, **Dalam Pemantauan**, atau **Berisiko**.
- Klasifikasi selain **Normal** akan membuat tindak lanjut secara otomatis.
- Pemeriksaan yang sudah divalidasi tidak dapat divalidasi ulang.

---

## 8. Alur kerja Git

Repository GitLab:

```text
https://student-git.umy.ac.id/capstone-ti/angkatan-2023/na-4
```

Repository hanya dapat diakses dari jaringan kampus UMY.

### Aturan branch

- `main` digunakan untuk rilis stabil.
- Gunakan satu branch untuk satu fitur: `feature/nama-fitur`.
- Gunakan branch berikut untuk perbaikan: `fix/nama-perbaikan`.

### Sebelum push

1. Jalankan aplikasi dan uji perubahan secara lokal.
2. Periksa status dan perubahan dengan:

```bash
git status
git diff
```

3. Sinkronkan branch sebelum mengirim perubahan:

```bash
git pull --rebase origin <nama-branch>
```

4. Tambahkan hanya file yang relevan:

```bash
git add <file>
git push -u origin <nama-branch>
```

5. Buat Merge Request yang berisi ringkasan, alasan perubahan, dan dampak teknis.

Contoh pesan commit yang jelas: `tambah validasi tanggal lahir`.

### File yang tidak boleh di-commit

Jangan commit:

- `.env`
- `vendor/`
- `node_modules/`
- `local.properties`
- `.gradle/`
- Folder `build/`
- Kredensial dan file sementara

Simpan daftar variabel konfigurasi pada `.env.example` tanpa nilai rahasia.

---

## 9. Pengujian

### Backend

```bash
php artisan test
```

Kode pengujian berada pada folder `tests/`.

### Pengujian lainnya

- **Black Box:** dokumentasi pengujian Bidan dan Kader tersedia pada laporan, bab 3.5, dan folder dokumentasi.
- **Pengujian pengguna:** tugas responden dan lembar pengamatan digunakan untuk UAT dan SUS.

---

## 10. Masalah umum

| Gejala | Penyebab dan solusi |
|---|---|
| `php artisan migrate` gagal pada SQLite | Migrasi ditulis khusus untuk MySQL. Gunakan MySQL atau MariaDB. |
| Peta atau grafik web kosong | Periksa koneksi internet karena Leaflet dan Chart.js dimuat dari CDN. |
| Aplikasi Kader tidak dapat login atau memuat data | Periksa `API_BASE_URL`, pastikan backend berjalan, pastikan perangkat dan laptop berada pada jaringan yang sama, serta gunakan `php artisan serve --host=0.0.0.0` untuk HP fisik. |
| Rute atau peta tidak tampil pada laptop lain | File `.env`, `local.properties`, dan `env.properties` bersifat lokal. Salin dan sesuaikan nilainya. |
| Kader melihat daftar penugasan kosong | Sesuai rancangan: Bidan harus membuat jadwal untuk Kader tersebut terlebih dahulu. |
| Push ke GitLab ditolak | Pastikan perangkat terhubung ke jaringan UMY dan akun memiliki akses sebagai anggota repository `na-4`. |

---

## 11. Keterbatasan yang diketahui

- Tombol hapus anak belum dapat diakses dari antarmuka web. Halaman `anak.html` dialihkan ke Data & Monitoring, meskipun endpoint API penghapusan sudah tersedia.
- Form anak belum menolak tanggal lahir yang berada di masa depan.
- Sebagian pesan validasi dari server masih ditampilkan dalam bahasa Inggris.
- Form jadwal kunjungan belum memiliki kolom waktu. Aplikasi Kader menggunakan waktu selesai bawaan pukul 16:00.
- Kolom NIK anak sudah dihapus, tetapi NIK Kader masih wajib.

---

Dokumen ini disusun dari kode proyek terbaru. Perbarui bagian yang berubah setiap kali fitur ditambah atau diubah.
