package com.example.sikumbangmadu_kader.data.remote.model

import com.google.gson.annotations.SerializedName

data class LaporanResponse(
    @SerializedName("success")
    val success: Boolean? = null,

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("ringkasan")
    val ringkasan: LaporanRingkasanDto? = null,

    @SerializedName("analisis_gizi_buruk")
    val analisisGiziBuruk: LaporanAnalisisGiziBurukDto? = null,

    @SerializedName("data")
    val data: List<LaporanItemDto>? = null,

    @SerializedName("meta")
    val meta: LaporanMetaDto? = null
)

data class LaporanRingkasanDto(
    @SerializedName("jumlah_sasaran_anak")
    val jumlahSasaranAnak: Int? = null,

    @SerializedName("jumlah_kunjungan")
    val jumlahKunjungan: Int? = 0,

    @SerializedName("jumlah_anak_diperiksa")
    val jumlahAnakDiperiksa: Int? = 0,

    @SerializedName("total_pemeriksaan")
    val totalPemeriksaan: Int? = 0,

    @SerializedName("gizi_normal")
    val giziNormal: Int? = 0,

    @SerializedName("gizi_kurang")
    val giziKurang: Int? = 0,

    @SerializedName("gizi_buruk")
    val giziBuruk: Int? = 0,

    @SerializedName("belum_terklasifikasi")
    val belumTerklasifikasi: Int? = 0,

    @SerializedName("menunggu_validasi")
    val menungguValidasi: Int? = 0,

    @SerializedName("jumlah_perlu_tindakan")
    val jumlahPerluTindakan: Int? = 0
)

data class LaporanAnalisisGiziBurukDto(
    @SerializedName("total_kasus")
    val totalKasus: Int? = 0,

    @SerializedName("total_bayi")
    val totalBayi: Int? = 0,

    @SerializedName("total_balita")
    val totalBalita: Int? = 0
)

data class LaporanItemDto(
    @SerializedName("id")
    val id: Any? = null,

    @SerializedName("anak_id")
    val anakId: Any? = null,

    @SerializedName("nama_anak")
    val namaAnak: String? = null,

    @SerializedName("usia_bulan")
    val usiaBulan: Int? = 0,

    @SerializedName("kategori_usia")
    val kategoriUsia: String? = null,

    @SerializedName("usia_teks")
    val usiaTeks: String? = null,

    @SerializedName("nama_posyandu")
    val namaPosyandu: String? = null,

    @SerializedName("posyandu_id")
    val posyanduId: Int? = null,

    @SerializedName("nama_kader")
    val namaKader: String? = null,

    @SerializedName("kader_id")
    val kaderId: Int? = null,

    @SerializedName("jumlah_pemeriksaan")
    val jumlahPemeriksaan: Int? = 0,

    @SerializedName("tanggal_pemeriksaan")
    val tanggalPemeriksaan: String? = null,

    @SerializedName("berat_badan")
    val beratBadan: String? = null,

    @SerializedName("tinggi_badan")
    val tinggiBadan: String? = null,

    @SerializedName("lingkar_kepala")
    val lingkarKepala: String? = null,

    @SerializedName("status_gizi")
    val statusGizi: String? = null,

    @SerializedName("status_validasi")
    val statusValidasi: String? = null,

    @SerializedName("perlu_tindakan")
    val perluTindakan: Boolean? = false,

    @SerializedName("tindakan_status")
    val tindakanStatus: String? = null,

    @SerializedName("tindakan_detail")
    val tindakanDetail: String? = null,

    @SerializedName("faktor_penyebab")
    val faktorPenyebab: String? = null
)

data class LaporanMetaDto(
    @SerializedName("bulan")
    val bulan: Int? = null,

    @SerializedName("tahun")
    val tahun: Int? = null,

    @SerializedName("posyandu_id")
    val posyanduId: Int? = null,

    @SerializedName("kader_id")
    val kaderId: Int? = null
)
