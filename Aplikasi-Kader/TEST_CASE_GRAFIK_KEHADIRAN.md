# DOKUMEN PENGUJIAN SISTEM (TEST CASE)
## Fitur: Grafik Kehadiran Posyandu Bulanan Interaktif
**Aplikasi:** SiKumbang Madu (Kader Posyandu)
**Modul/Layar:** Halaman Laporan Kader (`LaporanKaderScreen.kt`)
**Komponen:** `PosyanduAttendanceChartCard` & `BarData`
**Metode Pengujian:** *Black Box Testing* & *UI State Interaction Testing*
**Versi Dokumen:** 1.0
**Tanggal:** 8 November 2026

---

## 1. Deskripsi Lingkup Pengujian
Pengujian ini bertujuan untuk memvalidasi fungsionalitas interaktif pada komponen **Grafik Kehadiran Posyandu Bulanan**, mencakup:
1. **State Management:** Perubahan dan persistensi state `selectedBar` saat batang grafik diketuk.
2. **Efek Visual (Feedback):** Penurunan opasitas (*dimming*) pada batang yang tidak dipilih (`alpha = 0.5f`) serta sorotan (*highlight*) pada batang yang aktif.
3. **Penyajian Data:** Akurasi data statistik balita (persentase, jumlah hadir, jumlah belum hadir, dan pemenuhan target nasional $\ge 80\%$) yang ditampilkan pada Card Detail.
4. **Interaktivitas UI:** Mekanisme penutupan (*dismissal*) melalui klik ulang, tombol silang (X), serta interaksi *Modal Bottom Sheet*.

---

## 2. Pra-Kondisi (Pre-Conditions)
1. Perangkat Android fisik atau Emulator telah menjalankan aplikasi **SiKumbang Madu Kader**.
2. Pengguna berada di layar utama dan telah menavigasi ke tab **Laporan** (Tab indeks ke-3).
3. Layar berada pada sub-tab **"Ringkasan & Grafik"**.
4. Komponen **Grafik Kehadiran Posyandu Bulanan** terlihat jelas pada area tampilan (*viewport*).

---

## 3. Matriks Skenario Test Case

| ID Test Case | Skenario Pengujian | Langkah Pengujian (Test Steps) | Data Uji (Input) | Hasil yang Diharapkan (Expected Result) | Kriteria Sukses |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-GRP-01** | **Kondisi Awal (Default State)** | 1. Buka layar Laporan Kader.<br>2. Gulir layar hingga grafik kehadiran terlihat.<br>3. Amati tampilan awal seluruh komponen. | Belum ada interaksi pengguna (`selectedBar == null`) | 1. Seluruh batang bulan (MEI–OKT) beropasitas normal (`alpha = 1.0f`).<br>2. Card Detail di bawah grafik **tidak ditampilkan**.<br>3. Header kanan menampilkan badge `"75% Hadir"`.<br>4. Subheader menampilkan petunjuk *"Ketuk batang bulan untuk melihat rincian"*. | **PASS / FAIL** |
| **TC-GRP-02** | **Interaksi Klik Batang (Selection)** | 1. Ketuk area visual batang bulan **MEI**. | Klik pada batang `MEI` (70%) | 1. Batang MEI menjadi aktif (`selectedBar != null`).<br>2. Card Detail muncul di bawah grafik dengan animasi halus (*expand + fade in*).<br>3. Teks utama Card Detail berbunyi: <br>• *"Detail Bulan Mei"*<br>• *"Tingkat Kehadiran 70% (14 dari 20 Anak Hadir)"*.<br>4. Badge header berganti menjadi `"70% MEI"`. | **PASS / FAIL** |
| **TC-GRP-03** | **Efek Visual Dimming (Feedback)** | 1. Ketuk batang **MEI**.<br>2. Perhatikan visual batang-batang lainnya. | Batang `MEI` berstatus aktif | 1. Batang MEI memiliki batas hijau tegas (*border stroke 2.dp*) dan titik indikator hijau di bawah label.<br>2. Batang JUN, JUL, AGS, SEP, dan OKT meredup menjadi setengah transparan (`alpha = 0.5f`). | **PASS / FAIL** |
| **TC-GRP-04** | **Validitas Data Detail & Status Target** | 1. Periksa rincian angka pada Card Detail bulan **MEI**.<br>2. Bandingkan dengan data master (Total 20 anak, Rate 70%). | Data Mei (Rate 0.70, Total 20) | 1. Nilai chip hijau: `14 Anak` (Hadir di Posyandu).<br>2. Nilai chip oranye: `6 Anak` (Belum Hadir).<br>3. Status target menunjukkan peringatan: *"⚠ Di bawah target nasional (80%)"* berwarna oranye.<br>4. Panjang progress bar terisi proporsional $70\%$. | **PASS / FAIL** |
| **TC-GRP-05** | **Pergantian Pilihan Batang (Switching Selection)** | 1. Saat batang MEI aktif, ketuk batang **AGUSTUS** (AGS). | Klik batang `AGS` (90%) | 1. Sorotan visual langsung berpindah ke batang AGS (`alpha = 1.0f`).<br>2. Batang MEI otomatis berubah meredup (`alpha = 0.5f`).<br>3. Card Detail langsung memperbarui data:<br>• *"Detail Bulan Agustus"*<br>• *"Tingkat Kehadiran 90% (18 dari 20 Anak Hadir)"*<br>• Status target: *"✓ Memenuhi target nasional (≥80%)"*. | **PASS / FAIL** |
| **TC-GRP-06** | **Deselection via Klik Ulang Batang (Toggle)** | 1. Ketuk batang **AGS** yang sedang aktif. | Klik ulang pada batang yang sama (`selectedBar == bar`) | 1. State `selectedBar` kembali menjadi `null`.<br>2. Card Detail menutup secara animasi (*shrink + fade out*).<br>3. Seluruh 6 batang grafik kembali terang penuh (`alpha = 1.0f`).<br>4. Badge header kembali ke nilai default (`"75% Hadir"`). | **PASS / FAIL** |
| **TC-GRP-07** | **Penutupan Card via Tombol Tutup (X)** | 1. Ketuk salah satu batang grafik.<br>2. Ketuk ikon tombol **(X)** di sudut kanan atas Card Detail. | Klik `IconButton` dengan ikon `Close` | 1. Card Detail langsung tertutup.<br>2. Seluruh batang kembali ke opasitas normal (`alpha = 1.0f`).<br>3. Tidak ada error/crash pada komposisi UI. | **PASS / FAIL** |
| **TC-GRP-08** | **Interaksi Modal Bottom Sheet** | 1. Buka Card Detail salah satu bulan.<br>2. Ketuk teks tombol **"Buka Lembar Rinci"**.<br>3. Periksa tampilan lembar *Bottom Sheet*.<br>4. Ketuk tombol **"Tutup"** atau usap ke bawah (*swipe down*). | Klik tombol `"Buka Lembar Rinci"` lalu klik `"Tutup"` | 1. Modal Bottom Sheet muncul dari bawah layar dengan latar belakang redup (*scrim*).<br>2. Menampilkan ringkasan lengkap data kehadiran dan grafik progress.<br>3. Mengetuk tombol `"Tutup"` menyembunyikan sheet secara mulus tanpa mengubah posisi scroll layar utama. | **PASS / FAIL** |
| **TC-GRP-09** | **Aksesibilitas Area Sentuh (Touch Target Area)** | 1. Coba ketuk label teks nama bulan (misal teks "MEI").<br>2. Coba ketuk teks angka persentase (misal "70%"). | Ketuk area sekitar batang | Komponen merespons klik dengan baik karena modifier `clickable` disematkan pada kontainer kolom utuh ($\ge 48\text{dp}$). | **PASS / FAIL** |
| **TC-GRP-10** | **Stabilitas Scroll Layar & Performa Recomposition** | 1. Ketuk batang bulan hingga Card Detail terbuka.<br>2. Gulir layar ke atas dan ke bawah secara berulang-ulang.<br>3. Ganti pilihan batang dengan cepat. | Gestur scroll & *rapid clicks* | 1. Tidak terjadi lag, *frame drop*, atau kedipan visual (*flickering*).<br>2. Card Detail tetap berada di posisinya di bawah grafik tanpa merusak tata letak kartu lain di halaman Laporan. | **PASS / FAIL** |

---

## 4. Lembar Eksekusi Pengujian (Test Execution Sheet)

*Gunakan tabel ini saat pengujian manual dilakukan untuk mencatat hasil aktual:*

| No | Kode Kasus Uji | Nama Penguji | Tanggal Uji | Versi Android / Perangkat | Hasil Aktual | Kesimpulan (P/F) | Catatan |
| :-: | :--- | :--- | :---: | :---: | :--- | :---: | :--- |
| 1 | TC-GRP-01 | | | | | | |
| 2 | TC-GRP-02 | | | | | | |
| 3 | TC-GRP-03 | | | | | | |
| 4 | TC-GRP-04 | | | | | | |
| 5 | TC-GRP-05 | | | | | | |
| 6 | TC-GRP-06 | | | | | | |
| 7 | TC-GRP-07 | | | | | | |
| 8 | TC-GRP-08 | | | | | | |
| 9 | TC-GRP-09 | | | | | | |
| 10 | TC-GRP-10 | | | | | | |

---

## 5. Script Otomasi Pengujian (Automated UI Test Code)
*Dapat disematkan pada folder `app/src/androidTest/java/...` untuk pengujian otomatis menggunakan Jetpack Compose Testing:*

```kotlin
package com.example.sikumbangmadu_kader.ui.report

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PosyanduAttendanceChartTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testInitialState_detailCardNotDisplayed() {
        composeTestRule.setContent {
            PosyanduAttendanceChartCard()
        }

        // Card Detail tidak boleh ada pada kondisi awal
        composeTestRule
            .onNodeWithText("Detail Bulan", substring = true)
            .assertDoesNotExist()
    }

    @Test
    fun testClickBarMei_showsDetailCardWithAccurateData() {
        composeTestRule.setContent {
            PosyanduAttendanceChartCard()
        }

        // 1. Klik batang MEI
        composeTestRule.onNodeWithText("MEI").performClick()

        // 2. Verifikasi kemunculan judul detail
        composeTestRule
            .onNodeWithText("Detail Bulan Mei")
            .assertIsDisplayed()

        // 3. Verifikasi rincian teks kehadiran
        composeTestRule
            .onNodeWithText("Tingkat Kehadiran 70% (14 dari 20 Anak Hadir)", substring = true)
            .assertIsDisplayed()

        // 4. Verifikasi chip hadir & belum hadir
        composeTestRule.onNodeWithText("14 Anak").assertIsDisplayed()
        composeTestRule.onNodeWithText("6 Anak").assertIsDisplayed()
    }

    @Test
    fun testClickAgain_dismissesDetailCard() {
        composeTestRule.setContent {
            PosyanduAttendanceChartCard()
        }

        // Klik pertama membuka
        composeTestRule.onNodeWithText("MEI").performClick()
        composeTestRule.onNodeWithText("Detail Bulan Mei").assertIsDisplayed()

        // Klik kedua menutup (toggle)
        composeTestRule.onNodeWithText("MEI").performClick()
        composeTestRule.onNodeWithText("Detail Bulan Mei").assertDoesNotExist()
    }
}
```
