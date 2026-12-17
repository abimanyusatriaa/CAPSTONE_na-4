# DOKUMEN PENGUJIAN BLACK BOX & USER ACCEPTANCE TESTING (UAT)
## APLIKASI SIKUMBANG MADU (SISTEM KADER POSYANDU)
**Wilayah Pelaksanaan:** Posyandu Kapanewon Gamping, Kabupaten Sleman, D.I. Yogyakarta
**Target Pengguna:** Kader Posyandu & Bidan Desa
**Metode Pengujian:** *Black Box Testing* (Equivalence Partitioning & Boundary Value Analysis)
**Versi Dokumen:** 2.0 (Dokumen Resmi Pra-Serah Terima Aplikasi)
**Tanggal:** 8 November 2026

---

## 1. PENDAHULUAN & TUJUAN PENGUJIAN

### 1.1 Latar Belakang
Sebelum aplikasi **SiKumbang Madu (Kader)** diserahkan secara resmi untuk operasional harian para Kader Posyandu di lapangan, pengujian *Black Box* dan *User Acceptance Testing* (UAT) wajib dilaksanakan. Pengujian ini bertujuan memastikan seluruh alur kerja digital (pencatatan balita, penimbangan KMS, pemantauan kunjungan rumah, visualisasi laporan, hingga pelaporan resmi ke bidan) berjalan tanpa kesalahan (*zero critical bug*), mudah dipahami oleh kader, dan sesuai dengan standar pelayanan Posyandu nasional (Kemenkes & e-PPGBM).

### 1.2 Tujuan Pengujian
1. Memvalidasi bahwa setiap tombol, form input, navigasi, dan grafik berfungsi sesuai spesifikasi teknis.
2. Memastikan kader posyandu dapat mengoperasikan aplikasi dengan lancar tanpa hambatan teknis saat hari buka posyandu maupun saat kunjungan rumah (*home visit*).
3. Menguji kebenaran formula perhitungan gizi balita, persentase kehadiran posyandu, dan keakuratan data laporan sebelum dikirim ke Bidan Pembina.
4. Menjadi dokumen bukti sah uji kelayakan sistem untuk laporan skripsi/proyek perangkat lunak.

---

## 2. PROFIL PENGGUNA & LINGKUNGAN PENGUJIAN

### 2.1 Profil Penguji (User Persona)
- **Nama Penguji Utama:** Kader Posyandu (contoh: Kader Siti Aminah) & Bidan Desa Ambarketawang.
- **Tingkat Literasi Digital:** Menengah (terbiasa menggunakan WhatsApp dan aplikasi smartphone Android).
- **Karakteristik Penggunaan:** Membutuhkan tombol besar, tulisan kontras, warna visual peringatan yang jelas (merah/kuning/hijau), dan alur penginputan data yang cepat saat posyandu ramai.

### 2.2 Lingkungan Pengujian (Test Environment)
- **Perangkat Keras:** Smartphone Android (RAM 3GB–8GB, Layar 6.0–6.7 inci).
- **Sistem Operasi:** Android 10 (Q) hingga Android 15 (Vanilla Ice Cream).
- **Konektivitas:** Jaringan Data Seluler (4G/5G) & Wi-Fi.
- **Koneksi Eksternal:** Aplikasi Google Maps (untuk rute kunjungan) & WhatsApp (untuk kirim laporan ke bidan).

---

## 3. DAFTAR LENGKAP TEST CASE BLACK BOX TESTING

### MODUL 1: AUTENTIKASI & LOGIN KADER (TC-LOG)

| ID Test Case | Skenario Pengujian | Langkah Pengujian (Steps) | Data Masukan (Test Data) | Hasil yang Diharapkan (Expected Result) | Status |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-LOG-01** | Login dengan kredensial benar | 1. Buka aplikasi.<br>2. Masukkan username kader.<br>3. Masukkan password yang sesuai.<br>4. Klik tombol "Masuk". | Username: `kader_gamping`<br>Password: `kader123` | Sistem memvalidasi akun, menutup halaman login, dan langsung mengarahkan pengguna ke halaman Beranda/Dashboard. | [ ] PASS<br>[ ] FAIL |
| **TC-LOG-02** | Login dengan field kosong | 1. Kosongkan username dan password.<br>2. Klik tombol "Masuk". | Username: `(kosong)`<br>Password: `(kosong)` | Muncul pesan peringatan/validasi bahwa kolom input wajib diisi. Tombol tidak memproses navigasi ke dashboard. | [ ] PASS<br>[ ] FAIL |
| **TC-LOG-03** | Login dengan password salah | 1. Masukkan username terdaftar.<br>2. Masukkan password sembarang.<br>3. Klik tombol "Masuk". | Username: `kader_gamping`<br>Password: `salahpass` | Muncul pesan kesalahan "Username atau kata sandi salah". Sistem tetap berada di layar Login. | [ ] PASS<br>[ ] FAIL |

---

### MODUL 2: BOTTOM NAVIGATION & SINKRONISASI HALAMAN (TC-NAV)

| ID Test Case | Skenario Pengujian | Langkah Pengujian (Steps) | Data Masukan | Hasil yang Diharapkan (Expected Result) | Status |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-NAV-01** | Navigasi ke Tab Beranda | Klik ikon menu "Beranda" (Tab 0) pada Bottom Navigation Bar. | Klik Tab 0 | Halaman Dashboard ditampilkan. Ikon "Beranda" menyala aktif dengan warna hijau tema. | [ ] PASS<br>[ ] FAIL |
| **TC-NAV-02** | Navigasi ke Tab Data Anak | Klik ikon menu "Data Anak" (Tab 1). | Klik Tab 1 | Halaman Daftar Balita dimuat. Ikon "Data Anak" aktif, backstack navigasi tersinkronisasi. | [ ] PASS<br>[ ] FAIL |
| **TC-NAV-03** | Navigasi ke Tab Maps / Wilayah | Klik ikon menu "Maps" (Tab 2). | Klik Tab 2 | Layar Peta Persebaran Wilayah dibuka. Ikon "Maps" aktif (tidak tertukar dengan menu lain). | [ ] PASS<br>[ ] FAIL |
| **TC-NAV-04** | Navigasi ke Tab Laporan | Klik ikon menu "Laporan" (Tab 3). | Klik Tab 3 | Layar Laporan Kader ditampilkan secara tepat (sinkron antara ikon aktif dan layar yang dirender). | [ ] PASS<br>[ ] FAIL |
| **TC-NAV-05** | Navigasi ke Tab Profil | Klik ikon menu "Profil" (Tab 4). | Klik Tab 4 | Layar Profil Kader dan Pengaturan Akun ditampilkan. Ikon "Profil" aktif. | [ ] PASS<br>[ ] FAIL |

---

### MODUL 3: BERANDA / DASHBOARD KADER (TC-DASH)

| ID Test Case | Skenario Pengujian | Langkah Pengujian (Steps) | Data Masukan | Hasil yang Diharapkan (Expected Result) | Status |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-DASH-01** | Verifikasi Metrik Ringkasan Cepat | Amati 4 kartu metrik di bagian atas dashboard. | Data repository posyandu | Menampilkan angka akurat: Total Sasaran (20 Anak), Kunjungan Selesai (15), Belum Dikunjungi (5), Pantauan Khusus (5). Sudut kartu melengkung (*rounded 16.dp*) dan memiliki bayangan lembut. | [ ] PASS<br>[ ] FAIL |
| **TC-DASH-02** | Hierarki Tombol Tindakan Cepat | Amati tampilan tombol "Input Tumbuh Kembang" dan "Input Anak Baru". | Pemeriksaan UI visual | Tombol "Input Tumbuh Kembang" tampil dominan & besar dengan warna hijau utama. Tombol "Input Anak Baru" tampil berukuran sekunder. | [ ] PASS<br>[ ] FAIL |
| **TC-DASH-03** | Aksi Tombol "Input Anak Baru" | Ketuk tombol "Input Anak Baru". | Klik tombol | Navigasi berpindah ke formulir penambahan data anak baru (`AddChildScreen`). | [ ] PASS<br>[ ] FAIL |
| **TC-DASH-04** | Aksi Tombol "Input Tumbuh Kembang" | Ketuk tombol "Input Tumbuh Kembang". | Klik tombol | Navigasi berpindah ke daftar anak untuk memilih anak yang akan ditimbang. | [ ] PASS<br>[ ] FAIL |
| **TC-DASH-05** | Peringatan Visual Kunjungan Rumah | Amati daftar jadwal kunjungan di bagian bawah dashboard. | Item dengan status "Belum Dikunjungi" | Kartu kunjungan berstatus "Belum Dikunjungi" memiliki warna border/background peringatan mencolok (merah muda/oranye muda) agar kader segera menyadarinya. | [ ] PASS<br>[ ] FAIL |
| **TC-DASH-06** | Tombol "Lihat Semua Kunjungan" | Ketuk tautan "Lihat Semua" pada bagian jadwal penugasan. | Klik tautan | Navigasi berpindah ke halaman Penugasan Kunjungan Kader (`VisitListScreen`). | [ ] PASS<br>[ ] FAIL |

---

### MODUL 4: MANAJEMEN DATA BALITA / DATA ANAK (TC-ANAK)

| ID Test Case | Skenario Pengujian | Langkah Pengujian (Steps) | Data Masukan | Hasil yang Diharapkan (Expected Result) | Status |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-ANAK-01** | Pencarian Nama Balita | Ketikkan nama anak pada Search Bar. | Kata kunci: `"Keenan"` | Daftar balita langsung terfilter dan hanya menampilkan nama balita yang cocok secara instan (*real-time filtering*). | [ ] PASS<br>[ ] FAIL |
| **TC-ANAK-02** | Filter Kategori Status Gizi | Ketuk chip filter status: "Normal", "Peringatan", atau "Risiko". | Klik filter `"Risiko"` | Daftar hanya menampilkan balita dengan status gizi berisiko stunting / gizi buruk. | [ ] PASS<br>[ ] FAIL |
| **TC-ANAK-03** | Tambah Balita Baru (Valid) | 1. Klik FAB Tambah (+).<br>2. Isi form NIK, Nama, Tanggal Lahir, Jenis Kelamin, Nama Ibu/Ayah, Alamat.<br>3. Klik "Simpan Data". | Data lengkap anak balita baru | Data berhasil tersimpan ke sistem, muncul pesan sukses, dan nama anak langsung muncul di daftar anak. | [ ] PASS<br>[ ] FAIL |
| **TC-ANAK-04** | Validasi NIK Tidak Boleh Kosong | Buka form tambah anak, kosongkan kolom NIK, klik simpan. | NIK: `(kosong)` | Sistem menolak penyimpanan dan menampilkan peringatan "NIK wajib diisi 16 digit". | [ ] PASS<br>[ ] FAIL |
| **TC-ANAK-05** | Navigasi ke Riwayat Anak | Ketuk salah satu kartu balita pada daftar. | Klik nama `"Bagas Dwi Saputra"` | Navigasi berpindah ke halaman Riwayat Pemeriksaan KMS Balita (`ChildHistoryScreen`). | [ ] PASS<br>[ ] FAIL |

---

### MODUL 5: INPUT PEMERIKSAAN TUMBUH KEMBANG & KMS (TC-KMS)

| ID Test Case | Skenario Pengujian | Langkah Pengujian (Steps) | Data Masukan | Hasil yang Diharapkan (Expected Result) | Status |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-KMS-01** | Input Pengukuran Fisik Posyandu | 1. Buka layar monitoring anak.<br>2. Masukkan Berat Badan (BB), Tinggi Badan (TB), Lingkar Kepala (LK), Lingkar Lengan (LiLA).<br>3. Klik "Simpan Hasil". | BB: `11.5 kg`<br>TB: `86.0 cm`<br>LK: `47 cm`<br>LiLA: `14 cm` | Data tersimpan dengan sukses. Grafik KMS memperbarui kurva pertumbuhan anak. | [ ] PASS<br>[ ] FAIL |
| **TC-KMS-02** | Pencatatan Vitamin A & PMT | Centang opsi "Diberikan Kapsul Vitamin A" dan "Diberikan PMT Pemulihan". | Checkbox dicentang | Status pemberian suplemen nasional tercatat di rekapitulasi data posyandu bulan berjalan. | [ ] PASS<br>[ ] FAIL |
| **TC-KMS-03** | Deteksi Otomatis Risiko Gizi | Masukkan berat badan yang jauh di bawah standar garis merah KMS. | Balita 24 bln, BB: `8.0 kg` (Underweight) | Sistem memberikan badge/peringatan visual "Risiko Gizi / Perlu Rujukan Puskesmas" secara otomatis. | [ ] PASS<br>[ ] FAIL |

---

### MODUL 6: PENUGASAN KUNJUNGAN RUMAH / HOME VISIT (TC-KUNJ)

| ID Test Case | Skenario Pengujian | Langkah Pengujian (Steps) | Data Masukan | Hasil yang Diharapkan (Expected Result) | Status |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-KUNJ-01** | Tampilan Background Soft Green & Card Timbul | Buka halaman Penugasan Kunjungan Kader (`VisitListScreen`). | Membuka layar | Background container berpalet hijau pastel lembut (`#F2FBF5`), seluruh Card (Target & Anak) berwarna Putih Terang (`Color.White`) dengan bayangan elevasi 4.dp tegas. | [ ] PASS<br>[ ] FAIL |
| **TC-KUNJ-02** | Indikator Target 80% Kunjungan | Amati kartu Target Capaian di bagian atas. | Progres penugasan | Menampilkan rasio kunjungan ("X dari Y Kunjungan"), persentase ketercapaian, dan bilah progres hijau. | [ ] PASS<br>[ ] FAIL |
| **TC-KUNJ-03** | Filter Status Kunjungan | Ketuk tab filter: "Semua", "Sudah Dikunjungi", atau "Belum Dikunjungi". | Klik `"Belum Dikunjungi"` | Daftar anak terfilter seketika dan hanya menampilkan anak-anak yang belum didatangi kader ke rumahnya. | [ ] PASS<br>[ ] FAIL |
| **TC-KUNJ-04** | Pengubahan Status Kunjungan | 1. Ketuk kartu balita.<br>2. Pilih "✓ Sudah Dikunjungi".<br>3. Simpan dialog. | Ubah status anak | Status balita berubah menjadi "Sudah Dikunjungi" dengan badge hijau. Angka capaian target di atas bertambah 1 secara otomatis. | [ ] PASS<br>[ ] FAIL |
| **TC-KUNJ-05** | Integrasi Rute Google Maps Balita | Ketuk tombol "Peta / Rute" pada kartu balita. | Klik tombol arah rumah | Aplikasi membuka Google Maps dengan koordinat/alamat rumah balita di Sleman untuk memandu kader ke lokasi. | [ ] PASS<br>[ ] FAIL |
| **TC-KUNJ-06** | Peta Lokasi Puskesmas Gamping 1 | Gulir ke bagian paling bawah, klik kartu "Puskesmas Gamping 1". | Klik kartu Puskesmas | Google Maps terbuka mengarahkan rute rujukan ke Puskesmas Gamping 1 Kabupaten Sleman. | [ ] PASS<br>[ ] FAIL |

---

### MODUL 7: PETA PERSEBARAN WILAYAH & STATUS GIZI (TC-MAP)

| ID Test Case | Skenario Pengujian | Langkah Pengujian (Steps) | Data Masukan | Hasil yang Diharapkan (Expected Result) | Status |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-MAP-01** | Visualisasi Pin Balita pada Peta | Buka tab Maps (Tab 2). | Buka peta wilayah Gamping | Peta menampilkan pin lokasi balita dengan kode warna: Hijau (Gizi Normal), Kuning (Pemantauan), Merah (Risiko Stunting). | [ ] PASS<br>[ ] FAIL |
| **TC-MAP-02** | Klik Pin Balita | Ketuk salah satu pin merah pada peta. | Klik pin balita risiko | Muncul kartu ringkasan berisi nama anak, usia, status gizi, dan alamat dusun balita tersebut. | [ ] PASS<br>[ ] FAIL |
| **TC-MAP-03** | Navigasi dari Peta ke Profil Anak | Pada kartu ringkasan pin balita, ketuk tombol "Detail". | Klik tombol detail | Sistem langsung mengarahkan kader ke riwayat lengkap balita terkait. | [ ] PASS<br>[ ] FAIL |

---

### MODUL 8: LAPORAN BULANAN & GRAFIK INTERAKTIF (TC-LAP)

| ID Test Case | Skenario Pengujian | Langkah Pengujian (Steps) | Data Masukan | Hasil yang Diharapkan (Expected Result) | Status |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-LAP-01** | Pemilihan Periode Bulan Laporan | Ketuk dropdown/selector bulan, pilih bulan tertentu. | Pilih `"Oktober 2026"` | Seluruh data statistik, KPI, dan grafik memperbarui nilainya sesuai periode bulan yang dipilih. | [ ] PASS<br>[ ] FAIL |
| **TC-LAP-02** | Bebas Bug Wrapping Teks Vertikal | Amati judul dan deskripsi pada setiap kartu grafik. | Teks panjang deskripsi grafik | Teks memiliki ruang lebar (`weight(1f)`), membungkus kata secara horizontal normal, tidak ada huruf yang terhimpit secara vertikal. | [ ] PASS<br>[ ] FAIL |
| **TC-LAP-03** | Interaktivitas Grafik Kehadiran (Klik Batang) | Ketuk batang bulan **MEI** pada "Grafik Kehadiran Posyandu Bulanan". | Klik batang `MEI` (70%) | 1. Card Detail muncul di bawah grafik dengan teks *"Detail Bulan Mei: Tingkat Kehadiran 70% (14 dari 20 Anak Hadir)"*.<br>2. Batang MEI tetap terang (`alpha = 1.0f`) dengan border hijau.<br>3. Batang lain otomatis meredup (`alpha = 0.5f`). | [ ] PASS<br>[ ] FAIL |
| **TC-LAP-04** | Toggle Batang Grafik Kehadiran | Ketuk kembali batang bulan MEI yang sedang aktif. | Klik ulang batang `MEI` | Card Detail menutup kembali secara animasi. Seluruh batang kembali ke tingkat terang semula (`alpha = 1.0f`). | [ ] PASS<br>[ ] FAIL |
| **TC-LAP-05** | Modal Bottom Sheet Rincian Grafik | Pada Card Detail aktif, klik teks tombol "Buka Lembar Rinci". | Klik tombol aksi | Modal Bottom Sheet muncul dari tepi bawah layar menampilkan rincian persentase dan tombol tutup. | [ ] PASS<br>[ ] FAIL |
| **TC-LAP-06** | Hapus Duplikasi Grafik Imunisasi | Periksa seluruh konten pada Tab Ringkasan & Grafik. | Inspeksi visual halaman | Grafik Cakupan Imunisasi Bulanan **hanya muncul tepat satu kali** (tidak ada komponen ganda). | [ ] PASS<br>[ ] FAIL |
| **TC-LAP-07** | Sub-Tab Balita Pantauan Khusus | Klik sub-tab "Balita Pantauan" (Tab 1 pada halaman Laporan). | Klik sub-tab 1 | Menampilkan daftar khusus anak-anak yang terindikasi risiko stunting dan gizi kurang lengkap dengan status PMT. | [ ] PASS<br>[ ] FAIL |
| **TC-LAP-08** | Ruang Napas Ekstra Konten Terbawah | Gulir layar laporan hingga ke elemen paling bawah. | Scroll ke paling bawah | Konten terbawah (tombol aksi) terlihat utuh dan tidak terpotong atau tertutup oleh Bottom Navigation Bar (karena ada *bottom padding 64.dp*). | [ ] PASS<br>[ ] FAIL |

---

### MODUL 9: EKSPOR LAPORAN PDF & INTEGRASI WHATSAPP KE BIDAN (TC-EKSP)

| ID Test Case | Skenario Pengujian | Langkah Pengujian (Steps) | Data Masukan | Hasil yang Diharapkan (Expected Result) | Status |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-EKSP-01** | Preview Dokumen PDF Resmi | Ketuk tombol "Cetak Dokumen PDF" pada halaman laporan. | Klik tombol cetak | Dialog modal preview PDF terbuka, menampilkan kop resmi Posyandu Melati RW 02, tanda tangan kader, dan ringkasan angka KMS. | [ ] PASS<br>[ ] FAIL |
| **TC-EKSP-02** | Unduh File PDF Laporan | Pada dialog preview, klik tombol "Unduh PDF". | Klik unduh | Sistem memproses pembuatan file, menutup dialog, dan memunculkan toast "Dokumen Laporan_Kader_Oktober_2026.pdf berhasil diunduh!". | [ ] PASS<br>[ ] FAIL |
| **TC-EKSP-03** | Kirim Laporan ke Bidan via WhatsApp | Ketuk tombol "Kirim Laporan Resmi ke Bidan". | Klik tombol kirim | Aplikasi membuka dialog *Android Share Intent* menuju aplikasi WhatsApp dengan format pesan teks terstruktur rapi (rekap sasaran, hadir, gizi, vitamin, dan nama balita pantauan khusus). | [ ] PASS<br>[ ] FAIL |

---

### MODUL 10: PROFIL KADER & PENGATURAN (TC-PROF)

| ID Test Case | Skenario Pengujian | Langkah Pengujian (Steps) | Data Masukan | Hasil yang Diharapkan (Expected Result) | Status |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-PROF-01** | Tampilan Informasi Identitas Kader | Buka tab Profil (Tab 4). | Membuka profil | Menampilkan nama kader ("Siti Aminah"), nomor registrasi/NIK kader, nama Posyandu binaan ("Posyandu Melati RW 02"), dan wilayah Kapanewon Gamping. | [ ] PASS<br>[ ] FAIL |
| **TC-PROF-02** | Navigasi Menu Bantuan | Ketuk menu "Pusat Bantuan". | Klik menu | Membuka layar Pusat Bantuan yang memuat nomor kontak Bidan Pembina dan panduan teknis kader. | [ ] PASS<br>[ ] FAIL |
| **TC-PROF-03** | Fungsi Logout / Keluar Akun | 1. Ketuk tombol "Keluar".<br>2. Konfirmasi dialog keluar akun. | Klik konfirmasi keluar | Sesi aplikasi dihentikan, seluruh backstack dihapus, dan aplikasi kembali menampilkan layar Login. | [ ] PASS<br>[ ] FAIL |

---

## 4. LEMBAR BERITA ACARA SERAH TERIMA UAT (ACCEPTANCE SIGN-OFF)

Pengujian *User Acceptance Testing* (UAT) terhadap Aplikasi **SiKumbang Madu (Kader)** telah dilaksanakan oleh perwakilan Pengembang bersama pihak Pengguna (Kader Posyandu dan Bidan Desa).

### Rangkuman Hasil Pengujian:
- **Total Test Case:** 40 Skenario Pengujian
- **Jumlah Lolos (PASS):** ........ Test Case
- **Jumlah Gagal (FAIL):** ........ Test Case
- **Persentase Kelayakan:** ........ %

### Pernyataan Persetujuan:
Berdasarkan hasil pengujian di atas, aplikasi dinyatakan:
> [  ] **LAYAK & DISETUJUI** untuk digunakan dalam kegiatan operasional posyandu dan kunjungan rumah.
> [  ] **DITERIMA DENGAN CATATAN PERBAIKAN MINOR** (terlampir pada log evaluasi).
> [  ] **DITOLAK / MEMBUTUHKAN PERBAIKAN MAYOR**.

---

### Tanda Tangan Persetujuan

| Perwakilan Kader Posyandu | Bidan Desa Pembina Wilayah | Pengembang Aplikasi (Developer) |
| :---: | :---: | :---: |
| <br><br><br>___________________________<br>**Kader Siti Aminah**<br>Posyandu Melati RW 02 | <br><br><br>___________________________<br>**Bidan Sri Wahyuni, S.Tr.Keb**<br>NIP. 19850312 201001 2 034 | <br><br><br>___________________________<br>**Tim Pengembang SiKumbang**<br>Mahasiswa / Developer |
