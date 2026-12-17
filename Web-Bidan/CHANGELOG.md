# Changelog — Posyandu Backend

Semua perubahan penting pada proyek ini didokumentasikan di file ini.
Format mengikuti pola: **tanggal — apa yang diubah — alasan**.

---

## [2026-12-15] Pembatalan & Pengembalian Fitur Hapus Data Anak pada Halaman Detail Monitoring

### Perubahan & Penyesuaian

| File / Komponen | Perubahan | Alasan |
|---|---|---|
| `public/bidan/monitoring-detail.html` | Menghapus tombol **Hapus Data Anak** (`#btnHapusAnak`) dan modal konfirmasi `#modalHapusAnak` sehingga hanya tersisa tombol **Edit Data Anak**. | Mengembalikan tampilan halaman detail Data & Monitoring Anak seperti semula sesuai keputusan pengguna. |
| `public/bidan/assets/js/monitoring-detail.js` | Menghapus logika modal konfirmasi dan handler `DELETE /api/anak/{id}`. | Mengembalikan perilaku skrip detail monitoring seperti semula. |

### Hasil Verifikasi

- ✅ `node --check public/bidan/assets/js/monitoring-detail.js` lolos tanpa syntax error.
- ✅ Tidak ada referensi `btnHapusAnak` maupun `modalHapusAnak` yang tersisa di `monitoring-detail.html` dan `monitoring-detail.js`.

---

## [2026-12-15] Penambahan Tombol & Fungsi Hapus Data Anak pada Halaman Detail Monitoring

### Perubahan & Penyesuaian

| File / Komponen | Perubahan | Alasan |
|---|---|---|
| `public/bidan/monitoring-detail.html` | Menambahkan tombol **Hapus Data Anak** (`#btnHapusAnak`) berwarna merah di sebelah tombol **Edit Data Anak** dalam `.profile-actions`, serta modal konfirmasi `#modalHapusAnak` dengan judul rata tengah dan tombol konfirmasi merah. | Memberikan akses penghapusan data anak langsung dari halaman detail Data & Monitoring Anak dengan konfirmasi aman sesuai permintaan pengguna. |
| `public/bidan/assets/js/monitoring-detail.js` | Menampilkan tombol hapus khusus role `bidan`, membuka modal konfirmasi berisi nama anak & posyandu, memanggil `DELETE /api/anak/{id}`, mengarahkan ke `monitoring.html` saat berhasil, dan menampilkan pesan error (mis. jika anak sudah memiliki pemeriksaan) saat gagal. | Menyelaraskan hak akses dan alur penghapusan UI dengan `AnakController::destroy`. |

### Hasil Verifikasi

- ✅ `node --check public/bidan/assets/js/monitoring-detail.js` lolos tanpa syntax error.
- ✅ Elemen `#btnHapusAnak`, `#modalHapusAnak`, dan handler `DELETE /api/anak/{id}` terverifikasi pada `monitoring-detail.html` & `monitoring-detail.js`.

---

## [2026-12-12] Penambahan Koordinat Dummy Sementara untuk Peta Dashboard

### Perubahan & Penyesuaian

| File / Komponen | Perubahan | Alasan |
|---|---|---|
| `database/seeders/DummyDataSeeder.php` & Database (`posyandus`) | Mengisi koordinat `latitude`/`longitude` dummy sementara di sekitar Kecamatan Gamping (Ambarketawang & Balecatur) untuk **10 posyandu aktif**. 39 posyandu lain tetap kosong. | Memastikan peta sebaran kondisi gizi di Dashboard selalu tampil selama tahap pengujian, sesuai permintaan pengguna (sebelumnya overlay kosong muncul karena seluruh 49 posyandu belum memiliki koordinat). |
| `public/bidan/assets/js/dashboard.js` | Menampilkan `p.nama_lengkap || p.nama_posyandu` pada judul popup marker dan menambahkan `invalidateSize()` ulang pada `700ms`. | Membedakan label posyandu bernama sama (`Melati`/`Mawar`) pada popup peta dan mencegah tile Leaflet terpotong saat layout belum stabil. |

### Hasil Verifikasi

- ✅ Total posyandu dengan koordinat di database: **10 dari 49**.
- ✅ `php -l database/seeders/DummyDataSeeder.php` dan `node --check public/bidan/assets/js/dashboard.js` lolos tanpa error.
- ℹ️ Koordinat bersifat sementara (dummy) dan perlu diganti koordinat asli pada tahap pengerjaan peta.

---

## [2026-12-12] Dropdown Berjenjang Wilayah Puskesmas Gamping 1 di Frontend Bidan

### Perubahan & Penyesuaian

| File / Komponen | Perubahan | Alasan |
|---|---|---|
| `public/bidan/assets/js/wilayah.js` | Membuat helper bersama `window.Wilayah` yang memuat `GET /api/wilayah` sekali (cached di memori) serta menyediakan fungsi pengisian dropdown berjenjang (`populateKalurahanSelect`, `populateDusunSelect`, `populatePosyanduSelect`) dan label posyandu tidak ambigu (`getPosyanduLabel`, `getPosyanduBebasLabel`, `showFieldError`). | Menjadikan seluruh halaman memakai satu sumber logika wilayah yang seragam tanpa duplikasi. |
| `public/bidan/assets/js/config.js` | Menyertakan `err.status`, `err.errors`, dan `err.data` pada error lemparan `apiFetch`. | Memungkinkan seluruh formulir menampilkan pesan error validasi 422 tepat di bawah kolom terkait. |
| `public/bidan/anak-form.html` & `anak-form.js` | Mengubah input teks Kelurahan/Dusun/Posyandu menjadi 3 dropdown berjenjang (`Kalurahan*` → `Dusun*` → `Posyandu*`). Untuk Balecatur (`terikat_dusun`), posyandu terisi otomatis dari dusun dan dikunci dengan keterangan *"Posyandu mengikuti dusun (Balecatur)"*; untuk Ambarketawang (`bebas`), tampil 24 posyandu beserta `keterangan_wilayah` (mis. *"Matahari 1 — RW 01"*). Mengirim `dusun_id` & `posyandu_id` ke API dan merender error 422 per kolom. RT dan RW tetap opsional. | Mencegah salah ketik wilayah, menegakkan aturan mode posyandu per kalurahan, dan memudahkan pengisian Bidan. |
| `public/bidan/kader-form.html` & `kader-form.js` | Dropdown Posyandu memakai `<optgroup>` per kalurahan, sedangkan field Kalurahan menjadi teks hanya-baca (`readonly`) yang otomatis mengikuti posyandu terpilih (tanpa label "wilayah kerja"). | Membedakan posyandu bernama sama (`Melati` dan `Mawar`) dan menjaga konsistensi kalurahan kader. |
| `public/bidan/kunjungan.html` & `kunjungan.js` | Menambah filter berjenjang `Kalurahan → Posyandu`, mengubah dropdown `Lokasi` di modal menjadi daftar posyandu bergrup per kalurahan (`optgroup`) dengan nilai label tidak ambigu (`"{nama} ({kalurahan})"`), dan menampilkan label posyandu berkalurahan di tabel. | Menghilangkan ambiguitas lokasi kunjungan antar kalurahan dan menyaring jadwal per kalurahan. |
| `public/bidan/posyandu-form.html`, `posyandu-form.js`, `posyandu.html`, `posyandu.js` | Form Posyandu memakai dropdown `Kalurahan*`, `Nama*`, `Keterangan Wilayah (opsional)`, dan pilihan ganda checkbox *"Dusun yang Dilayani"* (wajib untuk Balecatur). Tabel Posyandu menampilkan kolom `Kalurahan & Dusun Dilayani`, filter Kalurahan, serta label berkalurahan pada banner/modal kasus. | Mendukung pengelolaan master posyandu resmi per kalurahan dan dusun binaan. |
| `public/bidan/monitoring.html`, `monitoring-list.js`, `kader.html`, `kader.js`, `laporan.html`, `laporan.js` | Menambah filter berjenjang `Kalurahan → Posyandu` (pada Laporan berurutan `Kalurahan → Posyandu → Kader → Bulan → Tahun`), menghapus opsi kalurahan rekaan lama di `kader.html`, serta menampilkan label `Melati (Ambarketawang)` / `Melati (Balecatur)` pada tabel dan ekspor CSV Laporan. | Memastikan seluruh halaman daftar dan laporan konsisten terhadap 2 kalurahan resmi dan tidak tertukar posyandu bernama sama. |
| `public/bidan/anak-import.html`, `anak-import.js`, `anak-detail.html` | Menyeragamkan istilah **"Kalurahan"** pada tabel/petunjuk import dan detail anak, serta meneruskan `dusun_id` pada proses `POST /api/anak/import`. | Konsistensi istilah Kalurahan dan integritas import data anak ke master wilayah. |

### Hasil Verifikasi

- ✅ `node --check`: seluruh 11 file JavaScript (`wilayah.js`, `config.js`, `anak-form.js`, `kader-form.js`, `posyandu-form.js`, `kunjungan.js`, `kader.js`, `posyandu.js`, `monitoring-list.js`, `laporan.js`, `anak-import.js`) lolos tanpa syntax error; perbaikan bug nama variabel `item` → `a` pada `monitoring-list.js` saat merender tabel.
- ✅ Seluruh 8 halaman HTML terkait memuat `assets/js/wilayah.js` dengan urutan yang benar setelah `config.js`.
- ✅ Backend `GET /api/wilayah`, validasi `POST /api/anak`, `POST /api/kunjungan`, dan filter `kalurahan_id` sudah terverifikasi sebelumnya.
- ℹ️ Pengujian interaksi UI langsung di browser belum dijalankan pada langkah ini (hanya pemeriksaan statis HTML/JS dan verifikasi endpoint backend).
- ℹ️ Folder proyek belum merupakan repository git sehingga `git commit` tidak dijalankan.

---

## [2026-12-12] Penggantian Data Wilayah Asli Puskesmas Gamping 1 (Database, Seeder, Validasi & API)

### Perubahan & Penyesuaian

| File / Komponen | Perubahan | Alasan |
|---|---|---|
| `database/data/wilayah.php` | Menyimpan data master asli wilayah Puskesmas Gamping 1 (2 kalurahan: Ambarketawang & Balecatur, 39 dusun, 49 posyandu) dalam array terstruktur. | Memisahkan sumber data wilayah resmi dari kode seeder dan menjaga ejaan persis sesuai formulir Puskesmas (termasuk membedakan `Mekar Sari` Ambarketawang dan `Mekarsari` Balecatur). |
| `database/migrations/2026_12_12_100000_create_wilayah_tables_and_columns.php` | Migration baru menambah tabel `kalurahans` (`mode_posyandu` enum `'bebas'`/`'terikat_dusun'`), `dusuns` (unique `kalurahan_id, nama`), pivot `dusun_posyandu`, kolom `kalurahan_id` & `keterangan_wilayah` (unique `kalurahan_id, nama_posyandu`) pada `posyandus`, serta kolom `dusun_id` nullable pada `anaks`. Kolom teks lama (`kelurahan`, `dusun`) tetap dipertahankan. | Menerapkan relasi wilayah resmi tanpa mengubah migration lama atau merusak kompatibilitas controller laporan/monitoring/dashboard. |
| `app/Models/Kalurahan.php`, `Dusun.php`, `Posyandu.php`, `Anak.php` | Menambah model `Kalurahan` dan `Dusun`, relasi `kalurahan`/`dusuns`/`dusunRef`, serta accessor `Posyandu::nama_lengkap` (`"{nama} ({kalurahan})"`). | Membedakan posyandu bernama sama di dua kalurahan (`Melati` dan `Mawar`) di luar dropdown bergrup. |
| `database/seeders/WilayahSeeder.php` & `DatabaseSeeder.php` | Seeder idempoten (`updateOrCreate`) yang mengisi 2 kalurahan, 39 dusun, 49 posyandu (tanpa koordinat karangan), 26 relasi pivot Balecatur, dan 6 relasi informasional Ambarketawang (hanya posyandu yang keterangannya berupa nama dusun). Didaftarkan di `DatabaseSeeder`. | Menjadikan data wilayah Puskesmas Gamping 1 sebagai data master resmi. **Asumsi:** pada Kalurahan Ambarketawang (`mode_posyandu = 'bebas'`), pilihan dusun dan posyandu tidak saling mengunci. |
| Pembersihan Data Lama & `DummyDataSeeder.php` | Cadangan database dibuat di `storage/backup/posyandu_fix_before_wilayah_20261212.sql` (465.559 byte). Atas konfirmasi pengguna, akun `Najwa` (ID 27) dipertahankan dan dipindahkan ke `Mawar (Balecatur)` (`wilayah_kerja=Balecatur`), sementara 8 posyandu rekaan lama, 122 anak (termasuk `sherly` & `viviana`), kunjungan lama (termasuk ID 59 & 62), dan user `@dummy.test` dibersihkan. `DummyDataSeeder` diperbarui untuk memakai 10 posyandu asli aktif (5 per kalurahan, termasuk `Melati` & `Mawar` ganda), 20 kader, 120 anak dengan kombinasi wilayah valid, 75 kunjungan (`lokasi` memakai label posyandu valid), dan 225 pemeriksaan. | Menghapus wilayah rekaan (Banyuraden, Nogotirto, Trihanggo, dll.) sekaligus menguji label ganda dan aturan mode wilayah dengan data realistis. |
| `app/Services/WilayahValidator.php` & `app/Http/Controllers/Api/WilayahController.php` | Menambah layanan validasi wilayah bersama (`validateAnakWilayah`, `resolveDusunFromText`) serta endpoint terautentikasi `GET /api/wilayah` (semua role). | Satu sumber kebenaran untuk validasi wilayah dan dropdown frontend. |
| `AnakController`, `AnakImportController`, `PosyanduController`, `KunjunganController`, `KaderController`, `MonitoringController`, `LaporanController`, `DashboardController`, `routes/api.php` | • Validasi `dusun_id`/`posyandu_id` (dan fallback teks lama cocok persis master) pada `AnakController` & `AnakImportController` (tanpa menyimpan baris invalid diam-diam).<br>• Validasi `kalurahan_id`, keunikan nama dalam kalurahan, dan `dusun_ids` pada `PosyanduController`.<br>• Validasi `lokasi` kunjungan harus salah satu label posyandu valid (`nama_lengkap`).<br>• Menambah filter `kalurahan_id` pada daftar `anak`, `monitoring`, `kader`, `posyandu`, `kunjungan`, dan `laporan`.<br>• Memperkaya output peta dashboard dengan `kalurahan_id` dan `nama_lengkap`. | Menjamin konsistensi wilayah di seluruh API dengan pesan error 422 berbahasa Indonesia. |

### Hasil Verifikasi

- ✅ `kalurahans`: **2**, `dusuns`: **39** (Ambarketawang 13, Balecatur 26), `posyandus`: **49** (Ambarketawang 24, Balecatur 25; 0 tanpa `kalurahan_id`).
- ✅ Pivot `dusun_posyandu`: Balecatur **26** baris, Ambarketawang **6** baris (info saja).
- ✅ Posyandu aktif (punya data): **10** (5 per kalurahan); posyandu tanpa data: **39**; posyandu dengan koordinat: **0**.
- ✅ Akun `Najwa` (`Najwa.Kader@posyandu.com`) dipertahankan dan dipindahkan ke `Mawar (Balecatur)`.
- ✅ Integritas anak: beda kalurahan = **0**, Balecatur tidak cocok pivot = **0**, tanpa `dusun_id` = **0**.
- ✅ Uji API: `GET /api/wilayah` (200), `POST /api/anak` Jatisawit + Melati Balecatur (**422**), Depok + Mawar Balecatur (**422**), Jatisawit + Mawar Balecatur (**201**), Depok + Matahari 1 (**201**), `POST /api/kunjungan` lokasi bebas (**422**).
- ✅ Endpoint `dashboard`, `dashboard/peta` (49 posyandu, 0 terpetakan), `monitoring`, `kader`, `posyandu`, `anak`, `kunjungan`, dan `laporan` (termasuk filter `kalurahan_id`) seluruhnya **HTTP 200**.
- ℹ️ Folder proyek belum merupakan repository git sehingga `git commit` tidak dapat dijalankan.

---

## [2026-12-12] Penggantian Logo Lebah Form Login dengan Gambar SiKumbangMadu

### Perubahan & Penyesuaian

| File | Perubahan | Alasan |
|---|---|---|
| `public/bidan/assets/img/logo-sikumbangmadu.png` | Menambahkan file gambar logo SiKumbangMadu Puskesmas Gamping 1 (380×380 px, PNG transparan). | Menyediakan aset gambar resmi untuk menggantikan emoji lebah pada halaman login. |
| `public/bidan/login.html` | Mengganti elemen emoji `<div class="login-mascot-inner">🐝</div>` dengan `<img src="assets/img/logo-sikumbangmadu.png" alt="Logo SiKumbangMadu Puskesmas Gamping 1" class="login-mascot-img">`. | Menampilkan logo gambar lebah SiKumbangMadu yang diminta pengguna pada panel kiri form login. |
| `public/bidan/assets/css/style.css` | Menyesuaikan `.login-mascot` (`240×240px`, tanpa background/border lingkaran yang memotong teks logo) dan menambahkan `.login-mascot-img` (`width: 100%`, `height: 100%`, `object-fit: contain`, dan `drop-shadow` lembut). | Memastikan logo PNG transparan tampil proporsional, tidak terpotong, dan jelas di atas latar belakang hijau. |

### Hasil Verifikasi

- ✅ File gambar `public/bidan/assets/img/logo-sikumbangmadu.png` tersalin dengan utuh (252.546 byte, 380×380 px, latar belakang transparan).
- ✅ Path referensi di `public/bidan/login.html` (`assets/img/logo-sikumbangmadu.png`) cocok dengan lokasi file.
- ✅ CSS `.login-mascot-img` menampilkan gambar proporsional (`object-fit: contain`) tanpa memotong bagian teks logo.
- ✅ Tidak ada perubahan pada form login, JavaScript autentikasi, maupun halaman lainnya.

---

## [2026-11-02] Penyeragaman Tampilan Border Search Bar pada Kunjungan, Monitoring, dan Tindak Lanjut

### Perubahan & Penyesuaian

| File | Perubahan | Alasan |
|---|---|---|
| `public/bidan/kunjungan.html` | Menambahkan aturan CSS `.data-toolbar-grid .search-input` dan `:focus` (border abu-abu tipis `var(--border)`, `border-radius: var(--radius)`, background `#fff`, ikon pencarian, `outline: none`, dan focus ring teal lembut `var(--primary)`). | Menghilangkan border dan outline hitam bawaan browser sehingga tampilan kotak pencarian seragam dan selaras dengan dropdown filter di sebelahnya. |
| `public/bidan/monitoring.html` | Memperbarui aturan CSS `.mon-toolbar .search-input` dan menambahkan state `:focus` dengan border abu-abu tipis `var(--border)`, `border-radius: var(--radius)`, background `#fff`, ikon pencarian, `outline: none`, dan focus ring teal lembut `var(--primary)`. | Menyeragamkan border search bar dengan dropdown filter status gizi dan filter posyandu, serta menghilangkan outline hitam bawaan browser. |
| `public/bidan/tindak-lanjut.html` | Memperbarui aturan CSS `.tl-toolbar .search-input` dan menambahkan state `:focus` dengan border abu-abu tipis `var(--border)`, `border-radius: var(--radius)`, background `#fff`, ikon pencarian, `outline: none`, dan focus ring teal lembut `var(--primary)`. | Menyeragamkan border search bar dengan filter dropdown posyandu, status, dan jenis tindak lanjut. |

### Hasil Verifikasi

- ✅ Border hitam default browser dihilangkan (`outline: none`, `border: 1px solid var(--border)`).
- ✅ Warna border abu-abu muda (`#E5E7EB`) dan `border-radius` 8px (`var(--radius)`) seragam dengan dropdown filter.
- ✅ Background putih (`#fff`) dengan ikon SVG loop pencarian di sisi kiri tetap dipertahankan.
- ✅ Saat search bar aktif/fokus, border berubah menjadi hijau teal (`#0E8B70`) dengan efek ring lembut tanpa outline hitam bawaan.
- ✅ Tidak ada perubahan pada JavaScript, ID elemen, filter dropdown, layout, maupun bagian halaman lainnya.

---

## [2026-11-02] Perbaikan Konsistensi Nama dan Jenis Kelamin Data Dummy Anak

### Masalah yang Ditemukan

Pada halaman Data Anak, ditemukan **61 dari 124** data anak mengalami ketidaksesuaian antara nama dan jenis kelamin. Contoh: "Ahmad Fauzan" tercatat Perempuan, "Aisyah Putri" tercatat Laki-laki. Penyebabnya adalah baris `$this->faker->randomElement(['Laki-laki', 'Perempuan'])` di `DummyDataSeeder.php` yang menentukan jenis kelamin secara acak (50/50) tanpa memperhatikan nama anak.

### File yang Diperbaiki

| File | Detail Perubahan |
|---|---|
| `database/seeders/DummyDataSeeder.php` | Menambahkan properti `$namaGenderMap` berisi pemetaan eksplisit 112 nama anak ke jenis kelamin yang benar (56 Laki-laki, 56 Perempuan). Mengganti `$this->faker->randomElement(...)` menjadi `$this->namaGenderMap[$namaAnak]` sehingga seeder tidak pernah lagi salah menentukan jenis kelamin. |
| Database (tabel `anaks`) | Memperbarui kolom `jenis_kelamin` pada 61 baris data anak yang salah menggunakan skrip UPDATE di dalam transaksi database. Tidak ada baris yang dihapus, tidak ada ID yang berubah, tidak ada relasi yang terputus. |

### Hasil Pengujian

| Pemeriksaan | Hasil |
|---|---|
| Total anak di database | **124** (tidak berubah) |
| Konsistensi nama ↔ jenis kelamin | **100% cocok** (0 mismatch) |
| Nilai jenis kelamin valid | 61 Laki-laki + 63 Perempuan, **0 invalid** |
| Relasi Posyandu | Semua anak tetap terhubung ke Posyandu masing-masing (distribusi: 3, 1, 15×8) |
| Data orang tua | **0** anak tanpa nama orang tua |
| Total pemeriksaan | **922** pemeriksaan utuh |
| Status gizi | Normal: 782, Kurang: 99, Buruk: 41 — tidak berubah |
| Total imunisasi | **2040** record utuh (Sudah: 1527, Belum: 510, Ditunda: 3) |
| API `GET /api/anak` | Jenis kelamin tampil benar |
| API `GET /api/anak/{id}` | Sample boy ("Ahmad Fauzan" → Laki-laki ✅), sample girl ("Aisyah Putri" → Perempuan ✅) |
| Spot check 10 anak acak | Semua 10/10 sesuai |
| Halaman Laporan (Oktober 2026) | 118 anak diperiksa — tetap konsisten |

---

## [2026-11-02] Perbaikan Konsistensi Halaman Laporan: Agregasi Per Anak & Penambahan Kolom Jumlah Pemeriksaan

Penyelarasan data laporan bulanan pelayanan Posyandu untuk pelaporan Dinas Kesehatan (`laporan.html`, `laporan.js`, dan `LaporanController.php`):

### Perubahan & Penambahan

| Komponen | Detail Perubahan | Alasan |
|---|---|---|
| `LaporanController.php` | Mengubah query tabel dan agregat ringkasan dari basis **per pemeriksaan** menjadi basis **satu baris per anak unik** menggunakan window function `ROW_NUMBER() OVER (PARTITION BY anak_id ORDER BY tanggal_pemeriksaan DESC, id DESC)`. Setiap anak menampilkan data pemeriksaan terbarunya pada periode terpilih. | Menghilangkan duplikasi baris anak yang diperiksa lebih dari satu kali dalam satu bulan sehingga angka kartu ringkasan dan baris tabel selaras 100%. |
| Kolom Jumlah Pemeriksaan | Menambahkan kolom `jumlah_pemeriksaan` (`COUNT(*) OVER (PARTITION BY anak_id)`) pada query, tabel antarmuka pengguna (`#reportRows`), dan berkas ekspor CSV. | Memastikan riwayat pemeriksaan ganda dalam satu bulan tetap terpantau dan informatif bagi Bidan/Dinas Kesehatan. |
| Konsistensi Ringkasan | Kartu ringkasan (*Anak Diperiksa*, *Gizi Normal*, *Gizi Kurang*, *Gizi Buruk*, *Menunggu Validasi*, dan *Perlu Tindakan*) dihitung berbasis anak unik menurut kondisi pemeriksaan terakhirnya. Jumlah `Normal + Kurang + Buruk` terbukti sama persis dengan `Anak Diperiksa`. Jumlah baris berlabel *Perlu Tindakan* terbukti sama persis dengan kartu *Perlu Tindakan*. | Mengatasi ketidakcocokan sebelumnya di mana kartu menampilkan 44 anak tetapi tabel memuat 53 baris karena pemeriksaan ganda. |
| `public/bidan/laporan.html` | Menambahkan catatan kaki di bawah kartu ringkasan: *"Dihitung per anak berdasarkan pemeriksaan terbaru pada periode."* serta menambahkan header kolom `JML PERIKSA`. | Memberikan kejelasan metodologi perhitungan angka kepada pengguna dan Dinas Kesehatan. |
| `public/bidan/assets/js/laporan.js` | Menyesuaikan rendering tabel dengan kolom `JML PERIKSA` (badge netral `${r.jumlah_pemeriksaan}x`) dan menyertakan kolom `Jumlah Pemeriksaan` pada fitur ekspor CSV. | Menjaga kelengkapan data dan keselarasan format antara tampilan tabel dan unduhan CSV. |

### Verifikasi yang Dijalankan

- ✅ **Laporan Periode Oktober 2026 (Semua Posyandu)**:
  * Anak Diperiksa: **118** anak unik (Total pemeriksaan: 464).
  * Jumlah Baris Tabel: **118** baris (Sama persis dengan kartu Anak Diperiksa).
  * Status Gizi: Normal (**88**) + Kurang (**20**) + Buruk (**10**) = **118** anak (Sama persis dengan kartu Anak Diperiksa).
  * Status Validasi: Menunggu Validasi: **8** anak.
  * Kartu Perlu Tindakan: **28** anak.
  * Baris Tabel Berlabel Perlu Tindakan: **28** baris (Sama persis dengan kartu Perlu Tindakan).
- ✅ **Laporan Periode September 2026 (Posyandu Kenanga Nogotirto & Kader Dwi Setyaningsih)**:
  * Kunjungan: 7, Anak Diperiksa: 13, Total Pemeriksaan: 29.
  * Status Gizi: Normal (10) + Kurang (3) + Buruk (0) = 13 anak. Baris Tabel: 13.
  * Perlu Tindakan: 0 kartu = 0 baris tabel.
  * Pencocokan Tinker Manual: 13 anak unik dipantau, Normal: 10, Kurang: 3, Buruk: 0 (**Cocok 100%**).
- ✅ **Laporan Periode Agustus 2026 (Posyandu Kenanga Nogotirto & Kader Dwi Setyaningsih)**:
  * Kunjungan: 4, Anak Diperiksa: 12, Total Pemeriksaan: 26.
  * Status Gizi: Normal (11) + Kurang (0) + Buruk (1) = 12 anak. Baris Tabel: 12.
  * Perlu Tindakan: 0 kartu = 0 baris tabel.
  * Pencocokan Konsistensi: Baris = Anak (YA), Gizi = Anak (YA), Tindakan = Kartu (YA).

---

## [2026-11-02] Perbaikan Logika Medis Data Dummy Imunisasi di DummyDataSeeder

Penyempurnaan seeding data imunisasi (`database/seeders/DummyDataSeeder.php`) agar mematuhi aturan medis yang logis dan konsisten:

### Perubahan & Penambahan

| Komponen | Detail Perubahan | Alasan |
|---|---|---|
| Pembersihan Data Imunisasi Dummy | Menghapus seluruh baris di tabel `imunisasis` milik anak-anak di posyandu dummy sebelum seeding ulang (termasuk catatan manual dari pengujian terdahulu). | Menghilangkan data lama yang tidak sinkron dan catatan uji manual agar database bersih sebelum diisi ulang. |
| Aturan Usia Ideal & Status Belum | Memastikan vaksin dengan `usia_ideal_bulan > usia_anak` secara ketat berstatus `'belum'` (belum waktunya). Status `'sudah'` atau `'ditunda'` hanya diizinkan jika `usia_anak >= usia_ideal_bulan`. | Mencegah anak usia muda (seperti bayi 6 bulan) memiliki catatan vaksin booster lanjutan (seperti MR Lanjutan 18 bulan) yang tidak masuk akal secara medis. |
| Validasi Rentang Tanggal Pemberian | Menghitung `tanggal_pemberian` vaksin `'sudah'` secara dinamis antara `tanggal_lahir + usia_ideal_bulan` dan `tanggal_lahir + usia_ideal_bulan + 2 bulan`, dengan pembatasan mutlak tidak boleh mendahului tanggal lahir atau melewati tanggal saat ini. | Menjaga agar tanggal pemberian vaksin realistis dan tidak ada tanggal masa depan atau sebelum kelahiran. |
| Alasan Penundaan Realistis | Menetapkan status `'ditunda'` hanya untuk vaksin yang sudah jatuh tempo (`usia_anak >= usia_ideal_bulan`) dengan pilihan alasan bervariasi: *"Anak sedang demam"*, *"Anak sedang batuk pilek"*, *"Anak baru sembuh dari sakit"*, *"Orang tua belum membawa anak"*, dan *"Stok vaksin habis saat kunjungan"*. | Memberikan variasi data yang realistis untuk evaluasi monitoring bidan sesuai kondisi posyandu nyata. |
| Persentase Vaksin Terlewat (~15%) | Membatasi kondisi vaksin wajib terlewat (status `'belum'` dan `usia > usia_ideal_bulan + 1`) pada anak usia 0–24 bulan ke proporsi terkontrol sekitar 15% dari total anak usia muda, dengan jumlah vaksin terlewat per anak paling banyak 2. | Menghindari kondisi di mana terlalu banyak anak usia muda memiliki vaksin terlewat sekaligus memastikan beban kasus sesuai standar realistis. |
| Urutan Dosis Logis | Menerapkan peta ketergantungan dosis (*dose dependency map*): dosis 2/3/lanjutan tidak boleh `'sudah'` apabila dosis sebelumnya masih `'belum'`. | Menjaga konsistensi medis di mana pemberian vaksin berseri (seperti Polio, DPT-HB-Hib, dan Campak-Rubella) harus berurutan. |
| Cakupan Usia Di Atas 24 Bulan | Menetapkan seluruh vaksin wajib berstatus `'sudah'` untuk anak usia > 24 bulan (dengan pengecualian 1–2 anak memiliki 1 vaksin booster terlewat sebagai kasus uji), serta vaksin anjuran diberikan sebagian. | Mencerminkan tingkat kelengkapan imunisasi dasar lengkap pada anak usia balita tua di posyandu. |

### Verifikasi yang Dijalankan

- ✅ **Jumlah Imunisasi 'sudah'/'ditunda' pada Anak Belum Cukup Umur (`usia < usia_ideal_bulan`)**: Tepat **0** baris (Sempurna).
- ✅ **Jumlah Imunisasi 'sudah' dengan Tanggal Tidak Valid (`< tanggal_lahir` atau `> hari ini`)**: Tepat **0** baris (Sempurna).
- ✅ **Proporsi Vaksin Wajib Terlewat pada Anak 0–24 Bulan**: Sebanyak **6 dari 44 anak (13.6%)**, dengan jumlah vaksin terlewat per anak paling banyak 2 (Sesuai target ~15%).
- ✅ **Riwayat Vaksin Anak Usia 6 Bulan (ID 39: Erlangga Putra)**:
  * Vaksin usia 0–6 bulan: Hepatitis B (HB-0), BCG, Polio 1–4, DPT-HB-Hib 1–3, IPV, dan Influenza berstatus `'sudah'`.
  * Vaksin usia > 6 bulan (MR 1 usia 9 bln, Hepatitis A 12 bln, Varisela 12 bln, DPT Lanjutan 18 bln, MR Lanjutan 18 bln, Tifoid 24 bln) seluruhnya berstatus `'belum'` (belum waktunya). Tidak ada lagi catatan MR Lanjutan pada anak 6 bulan.
- ✅ **Riwayat Vaksin Anak Usia 20 Bulan (ID 10: Aisyah Putri)**:
  * Seluruh 13 vaksin wajib (usia 0–18 bulan) berstatus `'sudah'`.
  * Vaksin Tifoid (usia ideal 24 bulan) berstatus `'belum'` karena anak baru berusia 20 bulan.
- ✅ **Pemeriksaan Data Status 'ditunda'**:
  * Terdapat 3 anak dengan vaksin berstatus `'ditunda'` pada vaksin yang sudah jatuh tempo dengan alasan realistis (*"Anak sedang demam"*, *"Anak baru sembuh dari sakit"*, *"Anak sedang batuk pilek"*).

---

## [2026-11-01] Penyesuaian Form Tambah & Edit Jadwal Kunjungan: Penghapusan Waktu Mulai & Waktu Selesai

Penyederhanaan formulir penjadwalan kunjungan kader pada modul Data Kunjungan (`kunjungan.html`, `kunjungan.js`, dan `KunjunganController.php`):

### Perubahan & Penambahan

| Komponen | Detail Perubahan | Alasan |
|---|---|---|
| `public/bidan/kunjungan.html` | Menghapus input *Waktu Mulai* dan *Waktu Selesai* (`#field_waktu_mulai`, `#field_waktu_selesai`) dari modal formulir Tambah/Ubah Jadwal Kunjungan. | Sesuai permintaan pengguna agar proses pembuatan jadwal kunjungan lebih sederhana dan fleksibel tanpa pembatasan jam spesifik. |
| `public/bidan/assets/js/kunjungan.js` | Menghapus referensi DOM element, penyiapan nilai awal (default time), validasi client-side, dan pengiriman payload untuk `waktu_mulai` dan `waktu_selesai`. Menyesuaikan tampilan kolom waktu tabel agar menampilkan tanda `—` apabila waktu kunjungan tidak ditentukan. | Menyesuaikan alur pengiriman formulir dan memastikan tidak ada error javascript saat input waktu ditiadakan. |
| `app/Http/Controllers/Api/KunjunganController.php` | Mengubah aturan validasi `waktu_mulai` dan `waktu_selesai` pada method `store()` dan `update()` dari `required` menjadi `nullable`. Menyesuaikan logika pengecekan bentrok jadwal agar tetap mendeteksi bentrok tanggal kunjungan pada kader yang sama. | Mendukung penyimpanan data jadwal tanpa waktu mulai dan waktu selesai dengan tetap menjaga integritas penugasan kader. |

### Verifikasi yang Dijalankan

- ✅ **Penyimpanan Jadwal Baru (`POST /api/kunjungan`)**:
  * Pengiriman jadwal tanpa `waktu_mulai` dan `waktu_selesai` berhasil dengan kode status HTTP `201 Created`.
  * Nilai kolom `waktu_mulai` dan `waktu_selesai` di tabel `kunjungans` tersimpan sebagai `NULL`.
- ✅ **Pengecekan Bentrok Jadwal**:
  * Upaya penugasan kader yang sama pada tanggal kunjungan yang sama berhasil ditolak dengan status HTTP `422 Unprocessable Entity` dan pesan error ramah: *"Kader sudah memiliki jadwal kunjungan lain pada tanggal yang sama."*
- ✅ **Pembaruan Jadwal (`PUT /api/kunjungan/{id}`)**:
  * Data jadwal berhasil diperbarui tanpa waktu mulai dan waktu selesai dengan status HTTP `200 OK`.
- ✅ **Tampilan UI Tabel**:
  * Tabel jadwal kunjungan menampilkan tanda `—` secara rapi dan bersih pada kolom WAKTU saat waktu tidak ditentukan.

---

## [2026-11-01] Fitur Import Data Kader dari Excel & Template Resmi

Pembaruan modul Data Kader (`kader.html`, `kader-import.html`, `kader-import.js`, `KaderImportController.php`, dan `routes/api.php`) untuk mendukung penambahan massal data kader posyandu dari file Excel:

### Perubahan & Penambahan

| Komponen | Detail Perubahan | Alasan |
|---|---|---|
| `KaderImportController` & Routes | Membuat controller baru dengan tiga endpoint: `GET /api/kader/template` (unduh template Excel resmi data kader), `POST /api/kader/validate-import` (validasi format dan integritas data tanpa simpan), dan `POST /api/kader/import` (eksekusi simpan ke tabel `users` berstatus role `'kader'`). | Memfasilitasi pendaftaran kader secara massal dengan validasi ketat sebelum penyimpanan data. |
| Template Excel Resmi (`.xlsx`) | Template terdiri dari dua sheet: **Data Kader** (header hijau resmi, baris contoh kuning, dropdown data validation untuk Status Keaktifan *"Aktif,Tidak Aktif"*, pemformatan teks untuk NIK, Telepon, dan Tanggal) dan **Petunjuk** (panduan kolom wajib dan opsional). Kolom meliputi: Nama Lengkap Kader, NIK (16 Digit), Alamat Email, Nomor Telepon / WhatsApp, Nama Posyandu, Wilayah Kerja, Tanggal Bergabung, Status Keaktifan, Alamat Domisili, dan Kata Sandi. | Mencegah kesalahan input dari pengguna dan menjaga konsistensi format data kader. |
| Aturan Validasi Server | Memeriksa kelengkapan nama, NIK tepat 16 digit angka (unik dalam file dan database), email valid dan unik, nomor telepon valid, posyandu terdaftar, tanggal bergabung valid (tidak di masa depan), status keaktifan valid, serta sandi opsional (default `'password123'`). Mengembalikan daftar error spesifik per baris. | Menjamin integritas akun autentikasi dan relasi data kader di database. |
| `kader.html` | Menambahkan tombol **Import Excel** di samping tombol *Tambah Kader Baru* pada header halaman Data Kader. | Mempermudah akses Bidan ke fitur import massal data kader. |
| `kader-import.html` & `kader-import.js` | Halaman interaktif 3 langkah: (1) Download template dan drag-and-drop file upload, (2) Pratinjau hasil pemeriksaan data (ringkasan total/valid/bermasalah, tabel detail data beserta badge status dan pesan error per baris), (3) Halaman hasil import dengan informasi jumlah data berhasil/gagal disimpan. | Memberikan pengalaman pengguna yang konsisten dan informatif, selaras dengan halaman import data anak. |

### Verifikasi yang Dijalankan

- ✅ **Unduh Template Excel (`GET /api/kader/template`)**:
  * Menghasilkan file Excel resmi berukuran 25.8 KB dengan 2 sheet (*Data Kader* dan *Petunjuk*).
  * Header kolom sesuai struktur data kader dan dropdown Status Keaktifan aktif.
- ✅ **Validasi File Excel (`POST /api/kader/validate-import`)**:
  * Baris valid berhasil diidentifikasi lengkap beserta mapping id posyandu dan formatting tanggal.
  * Baris bermasalah berhasil ditangkap dengan pesan error spesifik berbahasa Indonesia:
    - NIK tidak 16 digit angka
    - Format email tidak valid
    - Posyandu tidak ditemukan di database
    - Tanggal bergabung tidak valid / masa depan
    - Status keaktifan di luar pilihan
    - Kata sandi kurang dari 8 karakter
- ✅ **Penyimpanan Data Valid (`POST /api/kader/import`)**:
  * Data kader berhasil disimpan ke tabel `users` dengan `role = 'kader'`.
  * Kata sandi terenkripsi (Hash) dengan benar dan kata sandi default `'password123'` diterapkan bila dikosongkan.
  * Data relasi `posyandu_id` dan `status_aktif` terisi sesuai input file.

---

## [2026-11-01] Peta Sebaran Kondisi Gizi Posyandu di Dashboard Bidan & Formulir Koordinat

Pembaruan modul Dashboard (`dashboard.html`, `dashboard.js`, `DashboardController.php`), Formulir Posyandu (`posyandu-form.html`, `posyandu-form.js`, `PosyanduController.php`), Database Migration, dan Seeder:

### Perubahan & Penambahan

| Komponen | Detail Perubahan | Alasan |
|---|---|---|
| Database Migration | Migration baru `2026_11_01_134529_add_coordinates_to_posyandus_table.php` menambahkan kolom `latitude decimal(10, 7)` dan `longitude decimal(10, 7)` bertipe nullable pada tabel `posyandus`. | Menyimpan titik koordinat geografis lokasi fisik unit posyandu. |
| `DummyDataSeeder` & Model | Mengisi 8 koordinat posyandu realistis di wilayah Kecamatan Gamping, Sleman (lat -7.78 s/d -7.80, lng 110.31 s/d 110.34). Menyesuaikan profil data anak agar menghasilkan sebaran penanda lengkap (Hijau, Kuning, Merah). Mendaftarkan kolom pada `$fillable` model `Posyandu`. | Memfasilitasi visualisasi geospasial yang akurat dan pengujian skenario kondisi gizi lengkap. |
| `PosyanduController` | Validasi input koordinat `latitude` (`between:-90,90`) dan `longitude` (`between:-180,180`) pada metode `store` dan `update`. | Menjamin validitas angka koordinat bumi saat disimpan. |
| `posyandu-form.html` & JS | Menambahkan input `latitude` dan `longitude` (opsional) dengan placeholder contoh `"-7.7956"` dan `"110.3200"`, serta petunjuk cara menyalin koordinat dari peta online. Script JS memuat dan mengirimkan koordinat ke API. | Memudahkan Bidan/Admin memasukkan atau memperbarui lokasi geografis posyandu. |
| `DashboardController` & Route | Endpoint API baru `GET /api/dashboard/peta` (dan diintegrasikan pada `GET /api/dashboard`). Menghitung per posyandu: nama, alamat/dusun/kelurahan, koordinat, jumlah anak status gizi normal/kurang/buruk berdasarkan pemeriksaan TERBARU anak yang masih dipantau (`<= 200 bulan`), rata-rata BB dan TB terakhir, serta status warna. Posyandu tanpa koordinat tetap dihitung dalam ringkasan agregat tanpa dibuat penanda peta. | Menyediakan data spasial dan agregat performa tinggi untuk visualisasi Leaflet. |
| `dashboard.html` & `dashboard.js` | Memindahkan kartu peta ke bagian **ATAS** dashboard (tepat di bawah sapaan header, sebelum kartu ringkasan). Mengintegrasikan Leaflet (CSS & JS CDN Cloudflare) dengan tile OpenStreetMap terpusat di Kecamatan Gamping (`fitBounds` otomatis). Penanda custom div-pin dengan 3 warna: **Hijau** (mayoritas normal), **Kuning** (gizi kurang+buruk ≥ 20%), dan **Merah** (gizi buruk ≥ 2 anak atau ≥ 10%). Konstanta warna `MAP_THRESHOLDS` modular. Popup interaktif menampilkan nama, dusun/kelurahan, ringkasan normal/kurang/buruk, rata-rata BB/TB, dan tautan *"Lihat anak di posyandu ini →"* yang memfilter halaman `anak.html`. Dilengkapi kartu ringkasan anak, legenda warna, dan fallback bila koordinat belum ada. Desain sepenuhnya responsif untuk layar HP/ponsel. | Meningkatkan visibilitas monitoring kewaspadaan gizi balita bagi Bidan secara interaktif dan profesional. |
| `anak.js` | Membaca parameter URL `?posyandu_id=X` atau `?posyandu=X` untuk otomatis memilih filter Posyandu dan merender daftar anak terkait saat diarahkan dari popup peta dashboard. | Navigasi cepat dari titik peta langsung ke data detail anak di posyandu terkait. |

### Verifikasi yang Dijalankan

- ✅ **Pengecekan Database & Koordinat**:
  * Total unit posyandu di database: 10 unit.
  * Unit posyandu terpetakan (memiliki koordinat valid): 8 unit (Kecamatan Gamping, Sleman).
  * Unit posyandu tanpa koordinat: 2 unit (tetap tercatat di ringkasan angka, tidak dibuat penanda peta).
- ✅ **Kesesuaian Angka Ringkasan Agregat (Tinker vs API)**:
  * Total Anak Dipantau (`<= 200 bulan`): 121 anak (Cocok 100%).
  * Total Gizi Normal: 85 anak (Cocok 100%).
  * Total Gizi Kurang: 25 anak (Cocok 100%).
  * Total Gizi Buruk: 8 anak (Cocok 100%).
  * Belum Diukur: 3 anak (Cocok 100%).
- ✅ **Distribusi Penanda Berwarna (Minimal 1 Tiap Warna)**:
  * **HIJAU** (4 Posyandu): Melati Ambarketawang (15 normal), Dahlia Ambarketawang (14 normal, 1 buruk), Bougenville Nogotirto (12 normal, 2 kurang), Teratai Trihanggo (12 normal, 2 kurang).
  * **KUNING** (3 Posyandu): Mawar Balecatur (9 normal, 4 kurang, 1 buruk), Cempaka Balecatur (8 normal, 6 kurang, 1 buruk), Anggrek Banyuraden (10 normal, 4 kurang, 1 buruk).
  * **MERAH** (1 Posyandu): Kenanga Nogotirto (4 normal, 7 kurang, 4 buruk — gizi buruk ≥ 2 anak / ≥ 10%).
- ✅ **Interaktivitas & Responsivitas**:
  * Popup marker menampilkan nama, status, metrik rata-rata BB dan TB, serta tautan terfilter ke `anak.html`.
  * Layout peta beradaptasi pada viewport ponsel (`height: 300px` dan flex column wrapping) tanpa merusak grid kartu statistik di bawahnya.

---

## [2026-11-01] Halaman Monitoring: Monitoring Gizi & Vaksin per Anak, Grafik Pertumbuhan, Jadwal Vaksin Wajib & Anjuran

Pembaruan modul Monitoring (`monitoring.html`, `monitoring-list.js`, `monitoring-detail.html`, `monitoring-detail.js`, `MonitoringController.php`, dan `routes/api.php`) untuk memantau status gizi serta kepatuhan imunisasi/vaksin anak:

### Perubahan & Penambahan

| Komponen | Detail Perubahan | Alasan |
|---|---|---|
| `MonitoringController` (`index`) | Menampilkan seluruh anak yang masih dipantau (`<= 200 bulan`) beserta status gizi terkini dan ringkasan indikator vaksin wajib (`sudah`, `terlewat`, `ditunda`, `segera`). Memberikan bobot prioritas (3 = gizi buruk / vaksin terlewat, 2 = gizi kurang / vaksin ditunda, 1 = normal/lengkap) sehingga anak yang membutuhkan perhatian klinis otomatis berada di urutan teratas daftar. | Memudahkan Bidan mendeteksi anak yang memerlukan intervensi gizi atau kejar vaksin tanpa harus membuka profil satu per satu. |
| `MonitoringController` (`show`) | Endpoint detail terpadu `GET /api/monitoring/{id}` yang mengembalikan data anak, metrik & kurva gizi (berat badan dan tinggi badan terhadap waktu, riwayat pengukuran lengkap), serta jadwal vaksin lengkap (dibagi `jadwal_wajib` dan `jadwal_anjuran`). Menghitung status tiap vaksin (`sudah`, `terlewat`, `ditunda`, `segera`, `belum_waktunya`) berdasarkan `usia_ideal_bulan` dan usia anak saat ini. | Memberikan gambaran holistik status tumbuh kembang dan kekebalan anak di satu tempat. |
| `MonitoringController` (`catatImunisasi` & `tundaImunisasi`) | Endpoint `POST /api/imunisasi/catat` untuk mencatat tanggal pemberian vaksin (status `'sudah'`) dan `POST /api/imunisasi/tunda` untuk mencatat penundaan dengan alasan wajib (`min:3`, status `'ditunda'`). Menggunakan `updateOrCreate` pada tabel `imunisasis`. | Memfasilitasi alur pencatatan imunisasi oleh Bidan dan kader secara tervalidasi dan akuntabel. |
| Aturan Warna & Status Terlewat | Status **Terlewat** didefinisikan jika status `'belum'` dan usia anak melebihi `usia_ideal_bulan + 1`. Warna **MERAH** secara tegas hanya digunakan untuk kondisi urgen: **Gizi Buruk** dan **Vaksin Wajib Terlewat**. Vaksin anjuran yang terlewat menggunakan warna **AMBER**, vaksin ditunda menggunakan warna **KUNING/AMBER**, vaksin sudah menggunakan **HIJAU**, dan belum waktunya menggunakan **ABU-ABU**. | Mencegah kepanikan visual dan memusatkan perhatian Bidan pada risiko medis esensial. |
| `monitoring.html` & `monitoring-list.js` | Menambahkan kolom ringkas **Status Gizi** dan **Indikator Vaksin** pada tabel monitoring anak. Menambahkan filter dropdown Status Vaksin (Semua, Terlewat, Ditunda, Lengkap). Menghubungkan langsung ke endpoint terpadu `GET /api/monitoring`. | Tampilan daftar informatif dengan visualisasi status yang jelas dan responsif. |
| `monitoring-detail.html` & `monitoring-detail.js` | Tab terpisah: **Monitoring Gizi & Tumbuh Kembang** dan **Monitoring Vaksin & Imunisasi**.<br>• **Tab Gizi**: Kartu status gizi perkembangan terkini dengan narasi klinis jelas, 2 grafik interaktif kurva berat badan & tinggi badan berbasis Chart.js (dengan titik data riwayat riil), dan tabel riwayat pengukuran.<br>• **Tab Vaksin**: 4 kartu ringkasan (Vaksin Wajib Sudah, Terlewat, Ditunda, Jatuh Tempo), tombol alih fokus usia (0-24 bulan vs Semua Usia), tabel terpisah untuk **Vaksin Wajib** dan **Vaksin Anjuran**, serta tombol modal interaktif Bidan untuk **Catat Pemberian** dan **Tunda**. | Memenuhi kebutuhan evaluasi klinis Buku KIA/KMS dan program imunisasi nasional secara interaktif dan profesional. |

### Verifikasi yang Dijalankan

- ✅ **Detail Bayi Uji Coba (Arya Wicaksana, ID 35, Usia 6 Bulan)**:
  * Riwayat pengukuran KMS: 6 titik data berat badan dan 6 titik data tinggi badan (tampil utuh pada kurva grafik Chart.js).
  * Status gizi saat ini: Normal (8.18 kg / 67.16 cm) dengan narasi perkembangan optimal.
  * Status Vaksin:
    - Vaksin Wajib Sudah: 10 vaksin (HB-0, BCG, OPV 1-4, DPT-HB-Hib 1-3, MR Lanjutan).
    - Vaksin Wajib Terlewat: 1 vaksin (IPV / Polio Suntik, usia ideal 4 bulan; usia saat ini 6 bulan > 4+1 -> status **Terlewat**, ditandai badge **MERAH**).
    - Vaksin Wajib Ditunda: 2 vaksin (Campak-Rubella / MR 1 alasan *"Stok vaksin habis saat kunjungan"*, DPT Lanjutan alasan *"Anak baru sembuh dari sakit"* -> ditandai badge **KUNING/AMBER**).
- ✅ **Aksi Tunda Vaksin (Validasi Alasan Wajib)**:
  * Permintaan tunda tanpa alasan / alasan kosong ditolak dengan validasi 422: `{"alasan":["Alasan penundaan vaksin wajib diisi."]}`.
  * Permintaan tunda dengan alasan valid (`"Anak sedang demam tinggi 38.5C sejak kemarin pagi"`) berhasil disimpan ke database (`status = 'ditunda'`, `alasan = '...'`).
- ✅ **Aksi Catat Pemberian Vaksin**:
  * Permintaan catat pemberian dengan tanggal `2026-10-31` berhasil disimpan (`status = 'sudah'`, `tanggal_pemberian = '2026-10-31'`).
- ✅ **Pengurutan Daftar Monitoring**:
  * Anak dengan masalah gizi buruk atau vaksin wajib terlewat otomatis memiliki `prioritas = 3` dan menempati urutan teratas pada daftar monitoring `monitoring.html`.

---

## [2026-11-01] Halaman Laporan Dinas Kesehatan: Filter Berurutan, Ringkasan Agregat, dan Ekspor CSV

Pembaruan halaman Laporan (`laporan.html`, `laporan.js`, `LaporanController`, dan `routes/api.php`) yang difokuskan untuk pelaporan resmi ke Dinas Kesehatan Kabupaten Sleman (bukan penggajian/honor):

### Perubahan & Penambahan

| Komponen | Detail Perubahan | Alasan |
|---|---|---|
| `LaporanController` & Route | Endpoint API baru `GET /api/laporan` dengan parameter `posyandu_id`, `kader_id`, `bulan`, dan `tahun`. Agregasi performa tinggi di server (query `COUNT`, `GROUP BY`, dan subquery exists) untuk kunjungan, anak unik diperiksa, rincian status gizi (normal, kurang, buruk), pemeriksaan menunggu validasi, dan anak Perlu Tindakan. Hanya menyertakan anak dipantau (`<= 200 bulan`). | Menyajikan data agregat dan rincian anak secara cepat untuk laporan berkala Dinas Kesehatan tanpa query lambat N+1. |
| Logika "Perlu Tindakan" | Menghitung anak dengan status gizi kurang atau buruk yang belum memiliki tindak lanjut atau memiliki tindak lanjut berstatus `direncanakan`/`berjalan`. | Memberikan sinyal prioritas intervensi klinis kepada Bidan dan Dinas Kesehatan. |
| `laporan.html` | Penataan ulang filter dengan urutan wajib: `Posyandu` → `Kader` → `Bulan` → `Tahun`. 7 kartu ringkasan (Kunjungan, Anak Diperiksa, Normal, Kurang, Buruk, Menunggu Validasi, Perlu Tindakan). Tabel per anak memuat Nama, Usia (format terbaca), Posyandu, Kader, BB, TB, Status Gizi, Status Validasi, dan Tindakan. Tombol Ekspor CSV dan Cetak PDF resmi dengan kop Dinas Kesehatan Kabupaten Sleman & Puskesmas Gamping I. Tidak ada elemen honor/gaji. | Menjamin kejelasan data kesehatan masyarakat dan kepatuhan standar format laporan resmi. |
| `laporan.js` | Logika dropdown Kader dinamis mengikuti Posyandu terpilih. Otomatis memuat data bulan dan tahun berjalan pada tampilan awal. Perubahan filter langsung memicu pembaruan laporan. Render status "Perlu Tindakan" dengan warna **MERAH**, gizi kurang warna kuning, gizi normal hijau. Pesan khusus *"Belum ada data pada periode ini"* saat data kosong. Fitur ekspor CSV murni client-side dengan nama file `Laporan_Posyandu_{Posyandu}_{Bulan}_{Tahun}.csv`. | Kemudahan penggunaan tanpa perlu tombol generate manual dan ekspor data tanpa dependensi package tambahan. |

### Verifikasi yang Dijalankan

- ✅ **Laporan Default (Oktober 2026 - Semua Posyandu & Kader)**:
  * Jumlah Kunjungan: 40
  * Anak Diperiksa (distinct): 118 anak
  * Total Pemeriksaan: 236
  * Gizi Normal: 175
  * Gizi Kurang: 46
  * Gizi Buruk: 15
  * Menunggu Validasi: 28
  * Anak Perlu Tindakan: 44
  * Baris tabel berstatus 'Perlu Tindakan': 53 baris (ditampilkan dengan badge **MERAH**)
- ✅ **Laporan Posyandu Spesifik (Posyandu Melati Ambarketawang & Kader Indah Permatasari)**:
  * **Oktober 2026**: Kunjungan 4, Anak Diperiksa 14, Pemeriksaan 20, Normal 19, Kurang 1, Buruk 0, Menunggu Validasi 5, Perlu Tindakan 0.
  * **September 2026**: Kunjungan 2, Anak Diperiksa 4, Pemeriksaan 4, Normal 4, Kurang 0, Buruk 0, Menunggu Validasi 0, Perlu Tindakan 0 (cocok 100% dengan hitungan tinker manual).
  * **Agustus 2026**: Kunjungan 2, Anak Diperiksa 6, Pemeriksaan 6, Normal 6, Kurang 0, Buruk 0, Menunggu Validasi 0, Perlu Tindakan 0 (cocok 100% dengan hitungan tinker manual).
- ✅ **Batas Usia**: Seluruh data yang masuk dipastikan berusia `<= 200 bulan`, anak di atas batas usia tidak muncul di laporan.
- ✅ **Format Ekspor**: Ekspor CSV berjalan dengan nama file dinamis sesuai periode dan posyandu yang dipilih.

---

## [2026-11-01] Alur Penugasan Kunjungan (Admin → Bidan → Kader), Form Jadwal, dan Validasi

Pembaruan alur penugasan jadwal kunjungan Posyandu (`kunjungan.html`, `kunjungan.js`, `KunjunganController`, `CheckRole`, `BidanController`, dan `routes/api.php`) sesuai revisi pembimbing:

### Perubahan & Penambahan

| Komponen | Detail Perubahan | Alasan |
|---|---|---|
| `CheckRole` (Middleware) & `bootstrap/app.php` | Menambahkan middleware pengecekan role `'role:admin,bidan'` untuk membatasi hak akses berdasarkan role pengguna login. | Menjamin kepatuhan otorisasi peran Admin, Bidan, dan Kader pada level route. |
| `BidanController` & Route | Endpoint API khusus Admin (`/api/bidan`) untuk mengelola akun Bidan (CRUD sederhana). | Menerapkan alur penugasan Admin → Bidan (Admin mengelola akun Bidan). Asumsi: Bidan dikelola oleh Admin, sedangkan operasional jadwal dilakukan oleh Bidan. |
| `KunjunganController` (`index`) | Membatasi Kader hanya dapat melihat jadwal penugasan miliknya sendiri (`kader_id == user.id`), sedangkan Bidan dan Admin dapat melihat seluruh jadwal posyandu. Eager loading relasi `posyandu`, `kader`, dan `bidan`. Menambahkan filter status, posyandu, rentang tanggal (`tanggal_dari` & `tanggal_sampai`), dan pencarian teks. | Menghindari kebocoran data penugasan antar kader dan mempermudah pemantauan jadwal. |
| `KunjunganController` (`store`) | Hanya Bidan yang dapat membuat jadwal. Mengisi `bidan_id` otomatis dari user login, `status` awal `'terjadwal'`. Memvalidasi: kader wajib aktif, posyandu terisi otomatis dari posyandu kader, tanggal jadwal baru tidak boleh di masa lalu (`after_or_equal:today`), waktu selesai setelah waktu mulai (`after:waktu_mulai`), serta deteksi bentrok jadwal kader pada tanggal dan jam yang sama. | Mencegah tumpang tindih penugasan kader dan menjamin integritas data jadwal. |
| `KunjunganController` (`update`, `batalkan`, `selesaikan`, `destroy`) | Bidan dapat memperbarui jadwal atau membatalkannya (`status = 'dibatalkan'`, tanpa hapus fisik). Endpoint khusus `batalkan` dan `selesaikan`. Status `destroy` dialihkan menjadi soft cancel. | Sesuai aturan: riwayat kunjungan tidak dihapus fisik melainkan ditandai 'dibatalkan'. |
| `kunjungan.html` & `kunjungan.js` | Dibuat ulang khusus untuk modul kunjungan (sebelumnya mengandalkan `resource.js` generik). Menampilkan 4 kartu ringkasan (Total, Terjadwal, Selesai, Dibatalkan). Tabel memuat Tanggal, Waktu, Posyandu/Lokasi, Kader Bertugas, Dibuat oleh (Bidan), Status, dan Aksi. Status 'dibatalkan' menggunakan warna abu-abu netral (bukan merah). Dropdown lokasi mengambil dari daftar posyandu, dan data lama lokasi teks bebas diberi penanda "perlu diperbarui". Formulir modal menyertakan indikator error berbahasa Indonesia di bawah masing-masing kolom. | Menyediakan UI interaktif, validasi form responsif, dan konsistensi desain tema hijau. |

### Verifikasi yang Dijalankan

- ✅ **Akses Kader**: Akun Kader hanya dapat melihat jadwal miliknya sendiri (terverifikasi 2 jadwal milik kader dan 0 jadwal orang lain).
- ✅ **Akses Bidan & Admin**: Bidan melihat seluruh jadwal (119 jadwal); Admin dapat melihat dan mengelola akun Bidan; Kader dan Bidan ditolak jika mencoba mengakses fitur di luar peranannya (403 Forbidden).
- ✅ **Pembuatan Jadwal**: Bidan berhasil membuat jadwal kunjungan baru (posyandu dan `bidan_id` terisi otomatis, status awal `'terjadwal'`).
- ✅ **Validasi Masa Lalu**: Jadwal baru bertanggal masa lalu ditolak validasi (422: "Tanggal jadwal kunjungan baru tidak boleh di masa lalu.").
- ✅ **Validasi Waktu Selesai**: Waktu selesai lebih awal dari waktu mulai ditolak validasi (422: "Waktu selesai harus setelah waktu mulai.").
- ✅ **Validasi Bentrok Jadwal**: Jadwal baru untuk kader yang sama pada tanggal dan rentang jam yang tumpang tindih ditolak validasi (422: "Kader sudah memiliki jadwal kunjungan lain pada tanggal dan jam yang sama (bentrok).").
- ✅ **Aksi Pembatalan**: Jadwal berhasil dibatalkan menjadi status `'dibatalkan'` dan data tetap tersimpan di database tanpa dihapus fisik.
- ✅ **Warna Status**: Status 'dibatalkan' ditampilkan dengan badge abu-abu netral, tidak menggunakan warna merah.

---

## [2026-11-01] Revisi Halaman Data Kader & Unit Posyandu — Frontend, Controller, dan Formulir

Pembaruan halaman Data Kader (`kader.html`, `kader-form.html`) dan Unit Posyandu (`posyandu.html`, `posyandu-form.html`) beserta JS dan controller/API, sesuai revisi pembimbing.

### A. Data Kader (Tabel & Formulir)

| Komponen | Detail Perubahan | Alasan |
|---|---|---|
| `KaderController` (`index`) | Menggunakan `selectSub` untuk menghitung `kunjungan_bulan_ini` (kunjungan bulan berjalan, status ≠ dibatalkan) dan `balita_ditangani` (anak unik 0–59 bulan yang pernah diperiksa kader) langsung di query aggregate. Menambahkan filter posyandu, status, pencarian nama/NIK/email, serta pengurutan. Menghitung `ringkasan` (total kader aktif, rata-rata kunjungan, kader belum berkunjung). | Menghindari N+1 query, menyediakan data beban kerja kader per baris. |
| `KaderController` (`store/update`) | Validasi NIK wajib 16 digit angka (`digits:16`) dan unik. Validasi `no_telepon`, `alamat`, `wilayah_kerja`, `tanggal_bergabung`, `status_aktif`. Password wajib saat tambah, opsional saat edit. | Memastikan data identitas kader valid dan konsisten. |
| `KaderController` (`resetPassword`) | Endpoint `POST /api/kader/{id}/reset-password` mereset kata sandi ke nilai default. | Bidan dapat mereset password kader yang lupa. |
| `KaderController` (`toggleStatus`) | Endpoint `POST /api/kader/{id}/toggle-status` mengubah status aktif/tidak_aktif. | Bidan dapat menonaktifkan kader tanpa menghapus data. |
| `kader.html` & `kader.js` | 3 kartu ringkasan (total aktif, rata-rata kunjungan, belum berkunjung). Tabel: Nama+NIK, Posyandu, Wilayah Kerja, Kunjungan Bulan Ini, Balita Ditangani, Status, Aksi. Badge amber untuk kader aktif 0 kunjungan. Filter posyandu, status, pencarian, pengurutan. | Memudahkan bidan memonitor beban kerja dan keaktifan kader. |
| `kader-form.html` & `kader-form.js` | Formulir lengkap: `nama*`, `NIK*` (16 digit), `email*`, `no_telepon*`, `posyandu*` (dropdown), `wilayah_kerja*` (auto-fill dari dusun posyandu), `tanggal_bergabung*`, `status_aktif*`, `password*` (wajib saat tambah, opsional saat edit), `alamat` (opsional). Tanda bintang merah pada kolom wajib, placeholder contoh, label "(opsional)". Mode edit menampilkan profil header, sidebar status, dan tombol Reset Kata Sandi & Nonaktifkan/Aktifkan Kader. | Standar UX formulir dan fitur manajemen akun kader sesuai revisi. |

### B. Unit Posyandu (Tabel & Formulir)

| Komponen | Detail Perubahan | Alasan |
|---|---|---|
| `PosyanduController` (`index/show`) | `withCount` untuk `kader_count` (user role kader) dan `anak_dipantau_count` (anak scope dipantau). | Angka kader dan anak per posyandu otomatis terhitung di server. |
| `PosyanduController` (`store/update`) | Validasi: `nama_posyandu*`, `alamat*`, `dusun*`, `kelurahan*`, `kecamatan` (default Gamping), `no_telepon*`, `nama_pic*`. | Memenuhi kebutuhan data posyandu sesuai revisi tanpa kapasitas bayi. |
| `posyandu.html` & `posyandu.js` | 3 kartu ringkasan (total unit, total kader, total anak dipantau). Tabel: Nama+Kecamatan, Alamat+Dusun/Kelurahan, PIC+Kontak, Jumlah Kader, Anak Dipantau, Aksi. Pencarian multi-field. Data real dari API (bukan mock). | Informasi posyandu lengkap dan akurat dari database. |
| `posyandu-form.html` & `posyandu-form.js` | Formulir: `nama_posyandu*`, `alamat*`, `dusun*`, `kelurahan*`, `kecamatan` (opsional, default Gamping), `no_telepon*`, `nama_pic*`. Mode edit menampilkan pill jumlah kader dan anak (otomatis, read-only). Langsung GET detail via `posyandu/{id}`. | Form lengkap sesuai kolom database, tanpa fitur peta/koordinat. |

---

## [2026-10-31] Revisi Halaman Data Anak: Kategori Usia Berwarna, Batas Usia Arsip, Status Gizi, dan Form

Pembaruan halaman Data Anak (`anak.html`, `anak-detail.html`, `anak-form.html`, JS, controller, dan model) sesuai revisi pembimbing.

### Perubahan & Penambahan

| Komponen | Detail Perubahan | Alasan |
|---|---|---|
| `Anak` (Model) | Menambahkan accessor `status_gizi_terakhir`, `bb_terakhir`, `tb_terakhir`, `tanggal_ukur_terakhir` dan mendaftarkannya pada `$appends` bersama `usia_bulan` dan `kategori_usia`. | Memastikan API daftar dan detail anak selalu menyediakan data pertumbuhan terbaru tanpa query N+1. |
| `AnakController` | Memperbarui `index()` agar default hanya menampilkan anak rentang pemantauan (`scopeDipantau()`, usia ≤200 bulan), mendukung parameter `arsip=1` atau `arsip=only`, eager loading `pemeriksaan` terurut desc, serta dukungan filter `kategori_usia` dan `status_gizi`. Memperbarui `show()` untuk menyertakan pemeriksaan terurut. | Menerapkan aturan batas usia pemantauan dan menyediakan data lengkap bagi frontend secara efisien. |
| `DashboardController` & `MonitoringController` | Menggunakan `Anak::dipantau()->count()` pada kartu total anak dan relasi `whereHas('anak', fn($q) => $q->dipantau())` pada monitoring. | Menghindari anak di atas batas usia (>200 bulan) masuk ke penghitungan aktif dashboard dan peta monitoring. |
| `style.css` | Menambahkan kelas `.badge-teal` (hijau toska) dan `.badge-purple` (ungu) beserta titik indikator `.badge-dot`. | Memenuhi aturan warna kategori usia tanpa menggunakan warna merah/kuning. |
| `anak.html` & `anak.js` | Menampilkan kategori usia berwarna (Bayi: biru, Balita: hijau toska, Remaja: ungu, Melewati batas: abu-abu). Menampilkan format usia mudah dibaca ("2 th 4 bln"). Menampilkan kolom status gizi terbaru: Normal (hijau), Kurang (kuning), Buruk (merah - hanya untuk kondisi ini), Belum diukur (abu-abu) beserta rincian BB, TB, dan tanggal ukur. Menambahkan filter kategori usia, status gizi, posyandu, pencarian nama anak/ortu, toggle arsip, dan legenda warna singkat. | Memudahkan bidan memantau tumbuh kembang dan gizi anak secara visual dan cepat. |
| `anak-detail.html` & `anak-detail.js` | Menampilkan badge kategori usia dan kartu status gizi/pertumbuhan yang seragam dengan daftar utama. Mengambil detail langsung via `apiFetch('anak/{id}')`. | Konsistensi visual dan kemudahan navigasi antara daftar dan detail. |
| `anak-form.html` & `anak-form.js` | Memberi tanda bintang merah `*` pada kolom wajib, label `(opsional)` pada kolom opsional, dan placeholder contoh pengisian pada seluruh input form. Memperbarui `loadAnakData` agar langsung membaca `anak/{id}`. | Standar UX formulir sesuai aturan proyek dan kejelasan bagi pengguna non-IT. |

---

## [2026-10-31] Data Dummy Realistis — Pengujian Dashboard & Laporan

Penambahan seeder data dummy untuk menguji seluruh fitur dashboard: peta gizi, data kader, data anak, validasi, tindak lanjut, monitoring vaksin, kunjungan, dan laporan bulanan.

---

## [2026-10-31] Revisi Struktur Database — Monitoring Tumbuh Kembang Anak

Revisi dari pembimbing terkait sistem monitoring tumbuh kembang anak Puskesmas Gamping 1.
Fokus: penugasan Admin-Bidan-Kader, data kader & posyandu, kategori usia, dan monitoring vaksin/imunisasi.
