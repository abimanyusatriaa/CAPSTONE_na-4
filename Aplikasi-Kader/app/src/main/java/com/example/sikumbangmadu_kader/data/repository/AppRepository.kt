package com.example.sikumbangmadu_kader.data.repository

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.sikumbangmadu_kader.data.remote.api.ApiClient
import com.example.sikumbangmadu_kader.data.remote.api.ApiService
import com.example.sikumbangmadu_kader.data.remote.model.AddChildRequest
import com.example.sikumbangmadu_kader.data.remote.model.AddExaminationRequest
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository ini menjadi jembatan antara ApiService (Backend Laravel)
 * dan ViewModel atau UI.
 */
object AppRepository {
    private val apiService: ApiService get() = ApiClient.apiService

    var loggedInUser by mutableStateOf<UserDto?>(null)

    suspend fun getMe(): Result<UserDto?> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getMe()
            if (response.isSuccessful) {
                val user = response.body()?.data
                if (user != null) {
                    withContext(Dispatchers.Main) {
                        loggedInUser = user
                    }
                }
                Result.success(user)
            } else {
                Result.failure(Exception("Gagal memuat profil: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProfile(name: String, phone: String?, address: String?): Result<UserDto?> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.updateProfile(
                UpdateProfileRequest(
                    name = name,
                    noTelepon = phone?.ifBlank { null },
                    alamat = address?.ifBlank { null }
                )
            )
            if (response.isSuccessful) {
                val updated = response.body()?.data
                if (updated != null) {
                    withContext(Dispatchers.Main) {
                        loggedInUser = updated
                    }
                }
                Result.success(updated)
            } else {
                Result.failure(Exception(parseErrorMessage(response, "Gagal memperbarui profil")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun login(email: String, password: String): Result<LoginData?> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.login(LoginRequest(email = email, password = password))
            if (response.isSuccessful && response.body() != null) {
                val apiResp = response.body()!!
                val loginData = apiResp.data
                if (loginData != null) {
                    ApiClient.authToken = loginData.token
                    withContext(Dispatchers.Main) {
                        loggedInUser = loginData.user
                    }
                    Result.success(loginData)
                } else {
                    Result.failure(Exception(apiResp.message ?: "Data login tidak ditemukan"))
                }
            } else {
                val errorMsg = response.errorBody()?.string() ?: response.message()
                Result.failure(Exception("Login gagal: $errorMsg (Kode: ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getChildren(search: String? = null): Result<List<ChildItemDto>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getChildren(search)
            if (response.isSuccessful) {
                Result.success(response.body()?.data ?: emptyList())
            } else {
                Result.failure(Exception("Gagal mengambil data anak: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getChildDetail(childId: String): Result<ChildItemDto?> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getChildDetail(childId)
            if (response.isSuccessful) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception("Gagal mengambil detail anak: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseErrorMessage(response: retrofit2.Response<*>, fallback: String): String {
        return try {
            val rawError = response.errorBody()?.string()
            if (!rawError.isNullOrBlank()) {
                val jsonObj = com.google.gson.JsonParser.parseString(rawError).asJsonObject
                val msg = jsonObj.get("message")?.asString
                if (!msg.isNullOrBlank()) "$msg (HTTP ${response.code()})"
                else "$fallback: $rawError"
            } else {
                "$fallback: ${response.message()} (HTTP ${response.code()})"
            }
        } catch (e: Exception) {
            "$fallback: ${response.message()} (HTTP ${response.code()})"
        }
    }

    suspend fun addChild(request: AddChildRequest): Result<ChildItemDto?> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.addChild(request)
            if (response.isSuccessful) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception(parseErrorMessage(response, "Gagal menambah data anak")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getExaminations(childId: String? = null): Result<List<ExaminationItemDto>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getExaminations(childId)
            if (response.isSuccessful) {
                Result.success(response.body()?.data ?: emptyList())
            } else {
                Result.failure(Exception(parseErrorMessage(response, "Gagal mengambil riwayat pemeriksaan")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addExamination(request: AddExaminationRequest): Result<ExaminationItemDto?> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.addExamination(request)
            if (response.isSuccessful) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception(parseErrorMessage(response, "Gagal menyimpan pemeriksaan")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getVisits(): Result<List<VisitItemDto>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getVisits()
            if (response.isSuccessful) {
                Result.success(response.body()?.data ?: emptyList())
            } else {
                Result.failure(Exception("Gagal mengambil data kunjungan: ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getLaporan(bulan: Int? = null, tahun: Int? = null, posyanduId: Int? = null): Result<LaporanResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getLaporan(bulan, tahun, posyanduId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(parseErrorMessage(response, "Gagal mengambil laporan")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMonitoringList(): Result<MonitoringListResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getMonitoringList()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(parseErrorMessage(response, "Gagal mengambil data monitoring vaksin")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMonitoringDetail(childId: String): Result<MonitoringDetailData?> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getMonitoringDetail(childId)
            if (response.isSuccessful) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception(parseErrorMessage(response, "Gagal mengambil detail vaksin anak")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun catatImunisasi(anakId: Int, vaksinId: Int, tanggalPemberian: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.catatImunisasi(
                CatatImunisasiRequest(
                    anakId = anakId,
                    vaksinId = vaksinId,
                    tanggalPemberian = tanggalPemberian
                )
            )
            if (response.isSuccessful) {
                Result.success(response.body()?.message ?: "Pemberian vaksin berhasil dicatat.")
            } else {
                Result.failure(Exception(parseErrorMessage(response, "Gagal mencatat vaksin")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun tundaImunisasi(anakId: Int, vaksinId: Int, alasan: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.tundaImunisasi(
                TundaImunisasiRequest(
                    anakId = anakId,
                    vaksinId = vaksinId,
                    alasan = alasan
                )
            )
            if (response.isSuccessful) {
                Result.success(response.body()?.message ?: "Penundaan vaksin berhasil dicatat.")
            } else {
                Result.failure(Exception(parseErrorMessage(response, "Gagal menunda vaksin")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
