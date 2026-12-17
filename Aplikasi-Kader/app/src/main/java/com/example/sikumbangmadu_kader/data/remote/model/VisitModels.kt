package com.example.sikumbangmadu_kader.data.remote.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class VisitItemDto(
    @SerializedName("id")
    val id: JsonElement? = null,

    @SerializedName("posyandu_id")
    val posyanduId: Int? = null,

    @SerializedName("kader_id")
    val kaderId: Int? = null,

    @SerializedName("bidan_id")
    val bidanId: Int? = null,

    @SerializedName("tanggal_kunjungan", alternate = ["visit_date"])
    val tanggalKunjungan: String? = null,

    @SerializedName("waktu_mulai")
    val waktuMulai: String? = null,

    @SerializedName("waktu_selesai")
    val waktuSelesai: String? = null,

    @SerializedName("lokasi", alternate = ["address"])
    val lokasi: String? = null,

    @SerializedName("keterangan", alternate = ["purpose"])
    val keterangan: String? = null,

    @SerializedName("status", alternate = ["status_kunjungan"])
    val status: String? = null, // "terjadwal", "selesai", "dibatalkan"

    @SerializedName("posyandu")
    val posyandu: PosyanduDto? = null,

    @SerializedName("kader")
    val kader: UserDto? = null,

    @SerializedName("bidan")
    val bidan: UserDto? = null
)
