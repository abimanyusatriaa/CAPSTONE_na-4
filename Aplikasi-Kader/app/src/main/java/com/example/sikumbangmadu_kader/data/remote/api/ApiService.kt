package com.example.sikumbangmadu_kader.data.remote.api

import com.example.sikumbangmadu_kader.data.remote.model.AddChildRequest
import com.example.sikumbangmadu_kader.data.remote.model.AddExaminationRequest
import com.example.sikumbangmadu_kader.data.remote.model.ApiResponse
import com.example.sikumbangmadu_kader.data.remote.model.CatatImunisasiRequest
import com.example.sikumbangmadu_kader.data.remote.model.ChildItemDto
import com.example.sikumbangmadu_kader.data.remote.model.ExaminationItemDto
import com.example.sikumbangmadu_kader.data.remote.model.LaporanResponse
import com.example.sikumbangmadu_kader.data.remote.model.LoginData
import com.example.sikumbangmadu_kader.data.remote.model.LoginRequest
import com.example.sikumbangmadu_kader.data.remote.model.MonitoringDetailData
import com.example.sikumbangmadu_kader.data.remote.model.MonitoringListResponse
import com.example.sikumbangmadu_kader.data.remote.model.TundaImunisasiRequest
import com.example.sikumbangmadu_kader.data.remote.model.UpdateProfileRequest
import com.example.sikumbangmadu_kader.data.remote.model.UserDto
import com.example.sikumbangmadu_kader.data.remote.model.VisitItemDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

interface ApiService {

    // ==========================================
    // 1. AUTHENTICATION (KADER / BIDAN)
    // ==========================================
    @POST("login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<ApiResponse<LoginData>>

    @POST("logout")
    suspend fun logout(): Response<ApiResponse<Any>>

    @GET("me")
    suspend fun getMe(): Response<ApiResponse<UserDto>>

    @PUT("me")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ): Response<ApiResponse<UserDto>>

    // ==========================================
    // 2. DATA ANAK
    // ==========================================
    @GET("anak")
    suspend fun getChildren(
        @Query("search") search: String? = null
    ): Response<ApiResponse<List<ChildItemDto>>>

    @GET("anak/{id}")
    suspend fun getChildDetail(
        @retrofit2.http.Path("id") id: String
    ): Response<ApiResponse<ChildItemDto>>

    @POST("anak")
    suspend fun addChild(
        @Body request: AddChildRequest
    ): Response<ApiResponse<ChildItemDto>>

    // ==========================================
    // 3. RIWAYAT PEMERIKSAAN (KMS / TUMBUH KEMBANG)
    // ==========================================
    @GET("pemeriksaan")
    suspend fun getExaminations(
        @Query("anak_id") childId: String? = null
    ): Response<ApiResponse<List<ExaminationItemDto>>>

    @POST("pemeriksaan")
    suspend fun addExamination(
        @Body request: AddExaminationRequest
    ): Response<ApiResponse<ExaminationItemDto>>

    // ==========================================
    // 4. KUNJUNGAN RUMAH
    // ==========================================
    @GET("kunjungan")
    suspend fun getVisits(): Response<ApiResponse<List<VisitItemDto>>>

    // ==========================================
    // 5. LAPORAN BULANAN
    // ==========================================
    @GET("laporan")
    suspend fun getLaporan(
        @Query("bulan") bulan: Int? = null,
        @Query("tahun") tahun: Int? = null,
        @Query("posyandu_id") posyanduId: Int? = null
    ): Response<LaporanResponse>

    // ==========================================
    // 6. MONITORING GIZI & VAKSIN (IMUNISASI)
    // ==========================================
    @GET("monitoring")
    suspend fun getMonitoringList(): Response<MonitoringListResponse>

    @GET("monitoring/{id}")
    suspend fun getMonitoringDetail(
        @retrofit2.http.Path("id") childId: String
    ): Response<ApiResponse<MonitoringDetailData>>

    @POST("imunisasi/catat")
    suspend fun catatImunisasi(
        @Body request: CatatImunisasiRequest
    ): Response<ApiResponse<Any>>

    @POST("imunisasi/tunda")
    suspend fun tundaImunisasi(
        @Body request: TundaImunisasiRequest
    ): Response<ApiResponse<Any>>
}
