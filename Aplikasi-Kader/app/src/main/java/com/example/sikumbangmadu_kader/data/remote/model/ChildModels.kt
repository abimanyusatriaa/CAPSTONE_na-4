package com.example.sikumbangmadu_kader.data.remote.model

import com.google.gson.annotations.SerializedName

data class ChildItemDto(
    @SerializedName("id")
    val id: com.google.gson.JsonElement? = null,

    @SerializedName("nama", alternate = ["name"])
    val name: String? = null,

    @SerializedName("nik")
    val nik: String? = null,

    @SerializedName("jenis_kelamin", alternate = ["gender"])
    val gender: String? = null,

    @SerializedName("tanggal_lahir", alternate = ["birth_date"])
    val birthDate: String? = null,

    @SerializedName("usia_bulan", alternate = ["age", "usia"])
    val age: com.google.gson.JsonElement? = null,

    @SerializedName("kategori_usia")
    val kategoriUsia: String? = null,

    @SerializedName("nama_orang_tua", alternate = ["parent_name"])
    val parentName: String? = null,

    @SerializedName("no_telepon_orang_tua", alternate = ["parent_phone"])
    val parentPhone: String? = null,

    @SerializedName("kelurahan")
    val kelurahan: String? = null,

    @SerializedName("dusun")
    val dusun: String? = null,

    @SerializedName("posyandu_name")
    val posyanduName: String? = null,

    @SerializedName("rt")
    val rt: String? = null,

    @SerializedName("rw")
    val rw: String? = null,

    @SerializedName("status_gizi_terakhir", alternate = ["status_gizi"])
    val statusGizi: String? = null,

    @SerializedName("address", alternate = ["alamat"])
    val address: String? = null,

    @SerializedName("foto")
    val photo: String? = null,

    @SerializedName("x_percent")
    val xPercent: Float? = null,

    @SerializedName("y_percent")
    val yPercent: Float? = null
)

data class AddChildRequest(
    @SerializedName("nik")
    val nik: String? = null,

    @SerializedName("nama", alternate = ["name"])
    val name: String,

    @SerializedName("jenis_kelamin", alternate = ["gender"])
    val gender: String,

    @SerializedName("tanggal_lahir", alternate = ["birth_date"])
    val birthDate: String,

    @SerializedName("nama_orang_tua", alternate = ["parent_name"])
    val parentName: String,

    @SerializedName("no_telepon_orang_tua", alternate = ["parent_phone"])
    val parentPhone: String,

    @SerializedName("kelurahan")
    val kelurahan: String,

    @SerializedName("dusun")
    val dusun: String,

    @SerializedName("posyandu_id")
    val posyanduId: Int? = null,

    @SerializedName("posyandu_name")
    val posyanduName: String? = null,

    @SerializedName("rt")
    val rt: String,

    @SerializedName("rw")
    val rw: String,

    @SerializedName("alamat", alternate = ["address"])
    val address: String? = null
)
