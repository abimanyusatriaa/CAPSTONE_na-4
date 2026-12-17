package com.example.sikumbangmadu_kader.data.remote.model

import com.google.gson.annotations.SerializedName

data class ExaminationItemDto(
    @SerializedName("id")
    val id: com.google.gson.JsonElement? = null,

    @SerializedName("anak_id", alternate = ["child_id"])
    val childId: com.google.gson.JsonElement? = null,

    @SerializedName("kader_id")
    val kaderId: com.google.gson.JsonElement? = null,

    @SerializedName("kunjungan_id")
    val kunjunganId: com.google.gson.JsonElement? = null,

    @SerializedName("child_name")
    val childName: String? = null,

    @SerializedName("age")
    val age: String? = null,

    @SerializedName("tanggal_pemeriksaan", alternate = ["date"])
    val date: String? = null,

    @SerializedName("faskes")
    val faskes: String? = null,

    @SerializedName("examiner")
    val examiner: String? = null,

    @SerializedName("berat_badan", alternate = ["weight_kg"])
    val weightKg: String? = null,

    @SerializedName("tinggi_badan", alternate = ["height_cm"])
    val heightCm: String? = null,

    @SerializedName("lingkar_kepala", alternate = ["head_circumference_cm"])
    val headCircumferenceCm: String? = null,

    @SerializedName("lila", alternate = ["arm_circumference_cm"])
    val armCircumferenceCm: String? = null,

    @SerializedName("status_gizi", alternate = ["status_gizi_kms"])
    val statusGiziKms: String? = null,

    @SerializedName("status_validasi")
    val statusValidasi: String? = null,

    @SerializedName("klasifikasi_kondisi")
    val klasifikasiKondisi: String? = null,

    @SerializedName("notes", alternate = ["catatan"])
    val notes: String? = null,

    @SerializedName("recommendation")
    val recommendation: String? = null,

    @SerializedName("immunization")
    val immunization: String? = null,

    @SerializedName("vitamins")
    val vitamins: String? = null,

    @SerializedName("motorik_duduk")
    val motorikDuduk: Boolean = false,

    @SerializedName("motorik_merangkak")
    val motorikMerangkak: Boolean = false,

    @SerializedName("motorik_berdiri")
    val motorikBerdiri: Boolean = false,

    @SerializedName("bahasa_kata1")
    val bahasaKata1: Boolean = false,

    @SerializedName("bahasa_respons")
    val bahasaRespons: Boolean = false,

    @SerializedName("sosial_senyum")
    val sosialSenyum: Boolean = false,

    @SerializedName("sosial_cilukba")
    val sosialCilukba: Boolean = false,

    @SerializedName("monitoring_result")
    val monitoringResult: String? = null,

    @SerializedName("badge_status")
    val badgeStatus: String? = null,

    @SerializedName("anak")
    val anak: ChildItemDto? = null
)

data class ChecklistItemRequest(
    @SerializedName("kategori")
    val kategori: String,

    @SerializedName("pertanyaan")
    val pertanyaan: String,

    @SerializedName("hasil")
    val hasil: String, // "ya" atau "tidak"

    @SerializedName("catatan")
    val catatan: String? = null
)

data class AddExaminationRequest(
    @SerializedName("anak_id")
    val childId: Int,

    @SerializedName("tanggal_pemeriksaan")
    val date: String,

    @SerializedName("berat_badan")
    val weightKg: Double,

    @SerializedName("tinggi_badan")
    val heightCm: Double,

    @SerializedName("lingkar_kepala")
    val headCircumferenceCm: Double? = null,

    @SerializedName("lila")
    val armCircumferenceCm: Double? = null,

    @SerializedName("status_gizi")
    val statusGizi: String? = null,

    @SerializedName("klasifikasi_kondisi")
    val klasifikasiKondisi: String? = null,

    @SerializedName("kunjungan_id")
    val kunjunganId: Int? = null,

    @SerializedName("checklist")
    val checklist: List<ChecklistItemRequest>? = null
)
