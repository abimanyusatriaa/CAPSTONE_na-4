package com.example.sikumbangmadu_kader.data.remote.model

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    @SerializedName("email", alternate = ["username"])
    val email: String,

    @SerializedName("password")
    val password: String
)

data class PosyanduDto(
    @SerializedName("id")
    val id: Int? = null,

    @SerializedName("nama_posyandu")
    val namaPosyandu: String? = null,

    @SerializedName("alamat")
    val alamat: String? = null,

    @SerializedName("dusun")
    val dusun: String? = null,

    @SerializedName("kelurahan")
    val kelurahan: String? = null,

    @SerializedName("kecamatan")
    val kecamatan: String? = null
)

data class UserDto(
    @SerializedName("id")
    val id: Int? = null,

    @SerializedName("name")
    val name: String? = null,

    @SerializedName("email")
    val email: String? = null,

    @SerializedName("role")
    val role: String? = null, // "kader" atau "bidan"

    @SerializedName("posyandu_id")
    val posyanduId: Int? = null,

    @SerializedName("nik")
    val nik: String? = null,

    @SerializedName("no_telepon")
    val noTelepon: String? = null,

    @SerializedName("alamat")
    val alamat: String? = null,

    @SerializedName("status_aktif")
    val statusAktif: String? = null,

    @SerializedName("posyandu")
    val posyandu: PosyanduDto? = null
)

data class UpdateProfileRequest(
    @SerializedName("name")
    val name: String,

    @SerializedName("no_telepon")
    val noTelepon: String? = null,

    @SerializedName("alamat")
    val alamat: String? = null
)

data class LoginData(
    @SerializedName("user")
    val user: UserDto? = null,

    @SerializedName("token")
    val token: String? = null,

    // Backward compatibility jika backend mengembalikan field langsung
    @SerializedName("id")
    val id: String? = null,

    @SerializedName("name")
    val name: String? = null,

    @SerializedName("role")
    val role: String? = null,

    @SerializedName("phone")
    val phone: String? = null,

    @SerializedName("posyandu_name")
    val posyanduName: String? = null
)
