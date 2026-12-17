package com.example.sikumbangmadu_kader.data.remote.model

import com.google.gson.annotations.SerializedName

data class MonitoringListResponse(
    @SerializedName("success")
    val success: Boolean? = null,

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("ringkasan")
    val ringkasan: MonitoringListRingkasanDto? = null,

    @SerializedName("data")
    val data: List<MonitoringChildSummaryDto>? = null
)

data class MonitoringListRingkasanDto(
    @SerializedName("total_anak")
    val totalAnak: Int = 0,

    @SerializedName("gizi_normal")
    val giziNormal: Int = 0,

    @SerializedName("gizi_kurang")
    val giziKurang: Int = 0,

    @SerializedName("gizi_buruk")
    val giziBuruk: Int = 0,

    @SerializedName("anak_vaksin_terlewat")
    val anakVaksinTerlewat: Int = 0
)

data class MonitoringChildSummaryDto(
    @SerializedName("id")
    val id: Int = 0,

    @SerializedName("nama")
    val nama: String? = null,

    @SerializedName("nama_orang_tua")
    val namaOrangTua: String? = null,

    @SerializedName("jenis_kelamin")
    val jenisKelamin: String? = null,

    @SerializedName("usia_bulan")
    val usiaBulan: Int = 0,

    @SerializedName("usia_teks")
    val usiaTeks: String? = null,

    @SerializedName("status_gizi")
    val statusGizi: String? = null,

    @SerializedName("vaksin_wajib_sudah")
    val vaksinWajibSudah: Int = 0,

    @SerializedName("vaksin_wajib_harus")
    val vaksinWajibHarus: Int = 0,

    @SerializedName("vaksin_wajib_total")
    val vaksinWajibTotal: Int = 0,

    @SerializedName("vaksin_persen")
    val vaksinPersen: Int = 0,

    @SerializedName("vaksin_wajib_terlewat")
    val vaksinWajibTerlewat: Int = 0,

    @SerializedName("vaksin_wajib_ditunda")
    val vaksinWajibDitunda: Int = 0,

    @SerializedName("vaksin_status_teks")
    val vaksinStatusTeks: String? = null
)

data class MonitoringDetailData(
    @SerializedName("anak")
    val anak: MonitoringAnakDto? = null,

    @SerializedName("gizi")
    val gizi: MonitoringGiziDto? = null,

    @SerializedName("vaksin")
    val vaksin: MonitoringVaksinSectionDto? = null
)

data class MonitoringAnakDto(
    @SerializedName("id")
    val id: Int = 0,

    @SerializedName("nama")
    val nama: String? = null,

    @SerializedName("jenis_kelamin")
    val jenisKelamin: String? = null,

    @SerializedName("tanggal_lahir")
    val tanggalLahir: String? = null,

    @SerializedName("usia_bulan")
    val usiaBulan: Int = 0,

    @SerializedName("usia_teks")
    val usiaTeks: String? = null,

    @SerializedName("nama_posyandu")
    val namaPosyandu: String? = null,

    @SerializedName("nama_orang_tua")
    val namaOrangTua: String? = null,

    @SerializedName("telepon_orang_tua")
    val teleponOrangTua: String? = null
)

data class MonitoringGiziDto(
    @SerializedName("status_terkini")
    val statusTerkini: String? = null,

    @SerializedName("bb_terakhir")
    val bbTerakhir: Double? = null,

    @SerializedName("tb_terakhir")
    val tbTerakhir: Double? = null,

    @SerializedName("keterangan")
    val keterangan: String? = null
)

data class MonitoringVaksinSectionDto(
    @SerializedName("ringkasan")
    val ringkasan: MonitoringVaksinRingkasanDto? = null,

    @SerializedName("jadwal_wajib")
    val jadwalWajib: List<VaksinItemDto>? = null,

    @SerializedName("jadwal_anjuran")
    val jadwalAnjuran: List<VaksinItemDto>? = null
)

data class MonitoringVaksinRingkasanDto(
    @SerializedName("total_wajib")
    val totalWajib: Int = 0,

    @SerializedName("wajib_sudah")
    val wajibSudah: Int = 0,

    @SerializedName("wajib_harus")
    val wajibHarus: Int = 0,

    @SerializedName("persen_usia")
    val persenUsia: Int = 0,

    @SerializedName("persen_total")
    val persenTotal: Int = 0,

    @SerializedName("wajib_terlewat")
    val wajibTerlewat: Int = 0,

    @SerializedName("wajib_ditunda")
    val wajibDitunda: Int = 0,

    @SerializedName("wajib_segera")
    val wajibSegera: Int = 0,

    @SerializedName("total_anjuran")
    val totalAnjuran: Int = 0
)

data class VaksinItemDto(
    @SerializedName("vaksin_id")
    val vaksinId: Int = 0,

    @SerializedName("nama")
    val nama: String? = null,

    @SerializedName("jenis")
    val jenis: String? = null,

    @SerializedName("usia_ideal_bulan")
    val usiaIdealBulan: Int = 0,

    @SerializedName("keterangan")
    val keterangan: String? = null,

    @SerializedName("status")
    val status: String? = null, // "sudah", "ditunda", "terlewat", "segera", "belum_waktunya"

    @SerializedName("badge_color")
    val badgeColor: String? = null,

    @SerializedName("status_label")
    val statusLabel: String? = null,

    @SerializedName("tanggal_pemberian")
    val tanggalPemberian: String? = null,

    @SerializedName("petugas")
    val petugas: String? = null,

    @SerializedName("alasan")
    val alasan: String? = null
)

data class CatatImunisasiRequest(
    @SerializedName("anak_id")
    val anakId: Int,

    @SerializedName("vaksin_id")
    val vaksinId: Int,

    @SerializedName("tanggal_pemberian")
    val tanggalPemberian: String
)

data class TundaImunisasiRequest(
    @SerializedName("anak_id")
    val anakId: Int,

    @SerializedName("vaksin_id")
    val vaksinId: Int,

    @SerializedName("alasan")
    val alasan: String
)
