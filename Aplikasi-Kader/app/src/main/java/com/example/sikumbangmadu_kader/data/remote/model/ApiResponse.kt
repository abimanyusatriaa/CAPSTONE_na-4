package com.example.sikumbangmadu_kader.data.remote.model

import com.google.gson.annotations.SerializedName

/**
 * Format standar response JSON dari backend Laravel / MySQL
 */
data class ApiResponse<T>(
    @SerializedName("success")
    val success: Boolean? = null,

    @SerializedName("status")
    val status: String? = null,

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("data")
    val data: T? = null
)
