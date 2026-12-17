package com.example.sikumbangmadu_kader

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.sikumbangmadu_kader.data.repository.AppRepository
import kotlinx.coroutines.launch
import com.example.sikumbangmadu_kader.ui.child.AddChildScreen
import com.example.sikumbangmadu_kader.ui.child.ChildHistoryScreen
import com.example.sikumbangmadu_kader.ui.child.ChildListScreen
import com.example.sikumbangmadu_kader.ui.dashboard.DashboardScreen
import com.example.sikumbangmadu_kader.ui.login.LoginScreen
import com.example.sikumbangmadu_kader.ui.profile.HelpCenterScreen
import com.example.sikumbangmadu_kader.ui.profile.LanguageScreen
import com.example.sikumbangmadu_kader.ui.profile.PersonalDataScreen
import com.example.sikumbangmadu_kader.ui.profile.PrivacyPolicyScreen
import com.example.sikumbangmadu_kader.ui.profile.ProfileScreen
import com.example.sikumbangmadu_kader.ui.profile.SecurityScreen
import com.example.sikumbangmadu_kader.ui.profile.SettingsScreen
import com.example.sikumbangmadu_kader.ui.child.HealthMonitoringScreen
import com.example.sikumbangmadu_kader.ui.maps.MapsScreen
import com.example.sikumbangmadu_kader.ui.visit.VisitListScreen
import com.example.sikumbangmadu_kader.ui.notification.NotificationScreen
import com.example.sikumbangmadu_kader.ui.report.LaporanKaderScreen
import com.example.sikumbangmadu_kader.ui.theme.SiKumbangMadu_KaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.sikumbangmadu_kader.data.AppPreferences.init(this)
        com.example.sikumbangmadu_kader.data.remote.api.ApiClient.init(applicationContext)
        enableEdgeToEdge()
        setContent {
            val isDark = com.example.sikumbangmadu_kader.data.AppPreferences.isDarkTheme()
            SiKumbangMadu_KaderTheme(darkTheme = isDark) {
                SiKumbangMaduApp()
            }
        }
    }
}

@Composable
fun SiKumbangMaduApp() {
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("sikumbang_kader_prefs", android.content.Context.MODE_PRIVATE) }
    val savedToken = remember { sharedPrefs.getString("auth_token", null) }
    val savedEmail = remember { sharedPrefs.getString("saved_email", "") ?: "" }
    val savedName = remember { sharedPrefs.getString("saved_name", "Kader") ?: "Kader" }

    // Restore token secara sinkron sebelum NavHost melakukan panggilan API
    if (!savedToken.isNullOrBlank() && com.example.sikumbangmadu_kader.data.remote.api.ApiClient.authToken.isNullOrBlank()) {
        com.example.sikumbangmadu_kader.data.remote.api.ApiClient.authToken = savedToken
    }

    // Jika token sudah tersimpan, fetch profil user (/api/me) dan data anak agar seluruh layar sinkron
    LaunchedEffect(savedToken) {
        if (!savedToken.isNullOrBlank()) {
            com.example.sikumbangmadu_kader.data.remote.api.ApiClient.authToken = savedToken
            try {
                com.example.sikumbangmadu_kader.data.repository.AppRepository.getMe()
            } catch (_: Exception) {}
            try {
                val result = com.example.sikumbangmadu_kader.data.repository.AppRepository.getChildren()
                result.onSuccess { list ->
                    if (list.isNotEmpty()) {
                        com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList.clear()
                        list.forEach { childDto ->
                            val rawId = childDto.id?.asString ?: "0"
                            val rawAge = try {
                                childDto.age?.asString ?: ""
                            } catch (e: Exception) {
                                childDto.age?.toString() ?: ""
                            }
                            val ageText = if (rawAge.isBlank()) "Balita" else "$rawAge Bulan"
                            val statusText = when (childDto.statusGizi?.lowercase()) {
                                "peringatan", "kurang" -> "Peringatan"
                                "risiko", "stunting", "buruk" -> "Risiko"
                                else -> "Normal"
                            }
                            com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList.add(
                                com.example.sikumbangmadu_kader.data.ChildDummyModel(
                                    id = rawId,
                                    name = childDto.name ?: "Anak",
                                    gender = childDto.gender ?: "Laki-laki",
                                    birthDate = childDto.birthDate ?: "2024-01-01",
                                    age = ageText,
                                    parentName = childDto.parentName ?: "-",
                                    parentPhone = childDto.parentPhone ?: "-",
                                    kelurahan = childDto.kelurahan ?: "Ambarketawang",
                                    dusun = childDto.dusun ?: "Gamping Kidul",
                                    posyanduName = childDto.posyanduName ?: "Posyandu Melati",
                                    rt = childDto.rt ?: "01",
                                    rw = childDto.rw ?: "02",
                                    statusGizi = statusText,
                                    xPercent = 0.5f,
                                    yPercent = 0.5f,
                                    address = childDto.address ?: ""
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {}
        }
    }

    val startDest = if (!savedToken.isNullOrBlank()) "dashboard" else "login"

    fun navigateToTab(tabIndex: Int) {
        val targetRoute = when (tabIndex) {
            0 -> "dashboard"
            1 -> "child_list"
            2 -> "maps"
            3 -> "report"
            4 -> "profile"
            else -> "dashboard"
        }
        if (targetRoute == "dashboard") {
            navController.popBackStack("dashboard", inclusive = false)
        } else {
            navController.navigate(targetRoute) {
                popUpTo("dashboard") {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDest,
            modifier = Modifier.padding(innerPadding)
        ) {
            // 1. Halaman Login
            composable("login") {
                val coroutineScope = rememberCoroutineScope()
                val context = LocalContext.current
                var isLoading by remember { mutableStateOf(false) }
                var errorMessage by remember { mutableStateOf<String?>(null) }

                LoginScreen(
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    onLoginClick = { email, password ->
                        if (email.isBlank() || password.isBlank()) {
                            errorMessage = "Email dan kata sandi wajib diisi"
                        } else {
                            isLoading = true
                            errorMessage = null
                            coroutineScope.launch {
                                val result: Result<com.example.sikumbangmadu_kader.data.remote.model.LoginData?> =
                                    com.example.sikumbangmadu_kader.data.repository.AppRepository.login(email.trim(), password.trim())
                                isLoading = false
                                result.onSuccess { data: com.example.sikumbangmadu_kader.data.remote.model.LoginData? ->
                                    val userName = data?.user?.name ?: "Kader"
                                    val token = data?.token
                                    if (!token.isNullOrBlank()) {
                                        sharedPrefs.edit()
                                            .putString("auth_token", token)
                                            .putString("saved_email", email.trim())
                                            .putString("saved_name", userName)
                                            .apply()
                                    }
                                    Toast.makeText(context, "Selamat datang, $userName!", Toast.LENGTH_SHORT).show()
                                    navController.navigate("dashboard") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                }.onFailure { error: Throwable ->
                                    errorMessage = error.localizedMessage ?: "Login gagal. Periksa koneksi backend atau kredensial akun."
                                }
                            }
                        }
                    },
                    onForgotPasswordClick = {
                        Toast.makeText(context, "Silakan hubungi Bidan Pembina / Admin Puskesmas", Toast.LENGTH_LONG).show()
                    }
                )
            }

            // 2. Halaman Dashboard (Beranda)
            composable("dashboard") {
                DashboardScreen(
                    onInputDataAnakClick = {
                        navController.navigate("add_child")
                    },
                    onInputTumbuhKembangClick = {
                        navController.navigate("child_list")
                    },
                    onLihatSemuaKunjunganClick = {
                        navController.navigate("visit_list")
                    },
                    onNotificationClick = {
                        navController.navigate("notification")
                    },
                    onLaporanClick = {
                        navigateToTab(3)
                    },
                    onNavigateToTab = { tabIndex ->
                        navigateToTab(tabIndex)
                    }
                )
            }

            // 3. Halaman Daftar Data Anak
            composable("child_list") {
                ChildListScreen(
                    onNavigateToTab = { tabIndex ->
                        navigateToTab(tabIndex)
                    },
                    onAddChildClick = {
                        navController.navigate("add_child")
                    },
                    onChildItemClick = { childModel ->
                        navController.navigate("child_history/${childModel.id}")
                    }
                )
            }

            // 4. Halaman Riwayat Pemeriksaan Anak (Dengan Child ID Dinamis)
            composable(
                route = "child_history/{childId}",
                arguments = listOf(navArgument("childId") {
                    type = NavType.StringType
                    defaultValue = "1"
                })
            ) { backStackEntry ->
                val childId = backStackEntry.arguments?.getString("childId") ?: "1"
                ChildHistoryScreen(
                    childId = childId,
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onAddExamClick = { targetChildId ->
                        navController.navigate("health_monitoring/$targetChildId")
                    }
                )
            }

            composable("child_history") {
                ChildHistoryScreen(
                    childId = "1",
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onAddExamClick = { targetChildId ->
                        navController.navigate("health_monitoring/$targetChildId")
                    }
                )
            }

            // 5. Halaman Tambah Data Anak
            composable("add_child") {
                val coroutineScope = rememberCoroutineScope()
                var isSavingChild by remember { mutableStateOf(false) }

                AddChildScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onSaveClick = { childData ->
                        if (isSavingChild) return@AddChildScreen

                        if (childData.namaAnak.isBlank()) {
                            Toast.makeText(context, "Nama anak wajib diisi!", Toast.LENGTH_SHORT).show()
                            return@AddChildScreen
                        }
                        if (childData.namaOrangTua.isBlank()) {
                            Toast.makeText(context, "Nama orang tua wajib diisi!", Toast.LENGTH_SHORT).show()
                            return@AddChildScreen
                        }

                        val safeKelurahan = childData.kelurahan.trim().ifEmpty { "Ambarketawang" }
                        val safeDusun = childData.dusun.trim().ifEmpty { "Gamping Kidul" }
                        val safeRt = childData.rt.trim().filter { it.isDigit() }.take(3)
                        val safeRw = childData.rw.trim().filter { it.isDigit() }.take(3)
                        val safeGender = if (childData.jenisKelamin.equals("Perempuan", ignoreCase = true)) "Perempuan" else "Laki-laki"
                        val fullAddress = "Dusun $safeDusun, RT ${safeRt.ifEmpty { "01" }} / RW ${safeRw.ifEmpty { "01" }}, $safeKelurahan"

                        // Konversi format tanggal dari dd/MM/yyyy ke yyyy-MM-dd untuk MySQL/Laravel
                        val formattedDateForApi = try {
                            val inputSdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                            val outputSdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                            val parsed = inputSdf.parse(childData.tanggalLahir.trim())
                            if (parsed != null) outputSdf.format(parsed) else childData.tanggalLahir.trim()
                        } catch (e: Exception) {
                            childData.tanggalLahir.trim()
                        }

                        // Hitung usia otomatis dari tanggal lahir (format dd/MM/yyyy)
                        val calculatedAge = try {
                            val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                            val birthDate = sdf.parse(childData.tanggalLahir.trim())
                            if (birthDate != null) {
                                val birthCal = java.util.Calendar.getInstance().apply { time = birthDate }
                                val todayCal = java.util.Calendar.getInstance()

                                val diffYears = todayCal.get(java.util.Calendar.YEAR) - birthCal.get(java.util.Calendar.YEAR)
                                val diffMonths = todayCal.get(java.util.Calendar.MONTH) - birthCal.get(java.util.Calendar.MONTH)
                                val diffDays = todayCal.get(java.util.Calendar.DAY_OF_MONTH) - birthCal.get(java.util.Calendar.DAY_OF_MONTH)

                                var totalMonths = diffYears * 12 + diffMonths
                                if (diffDays < 0) totalMonths--
                                if (totalMonths < 0) totalMonths = 0

                                "$totalMonths Bulan"
                            } else {
                                "0 Bulan"
                            }
                        } catch (e: Exception) {
                            "0 Bulan"
                        }

                        isSavingChild = true
                        Toast.makeText(context, "Menyimpan data ${childData.namaAnak} ke server...", Toast.LENGTH_SHORT).show()

                        // Tunggu hingga data benar-benar tersimpan di API Backend Laravel sebelum pindah halaman
                        coroutineScope.launch {
                            val request = com.example.sikumbangmadu_kader.data.remote.model.AddChildRequest(
                                name = childData.namaAnak.trim(),
                                gender = safeGender,
                                birthDate = formattedDateForApi,
                                parentName = childData.namaOrangTua.trim(),
                                parentPhone = childData.noTelpOrangTua.trim().take(20),
                                kelurahan = safeKelurahan,
                                dusun = safeDusun,
                                posyanduName = childData.posyandu.trim().ifEmpty { "Posyandu Melati" },
                                rt = safeRt,
                                rw = safeRw,
                                address = fullAddress
                            )
                            val apiResult = com.example.sikumbangmadu_kader.data.repository.AppRepository.addChild(request)
                            isSavingChild = false

                            if (apiResult.isSuccess) {
                                val savedDto = apiResult.getOrNull()
                                val serverId = savedDto?.id?.asString
                                    ?: (com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList.size + 1).toString()
                                val serverAge = try {
                                    val raw = savedDto?.age?.asString ?: ""
                                    if (raw.isNotBlank()) "$raw Bulan" else calculatedAge
                                } catch (e: Exception) {
                                    calculatedAge
                                }
                                val newChild = com.example.sikumbangmadu_kader.data.ChildDummyModel(
                                    id = serverId,
                                    name = savedDto?.name ?: childData.namaAnak.trim(),
                                    gender = savedDto?.gender ?: safeGender,
                                    birthDate = savedDto?.birthDate ?: formattedDateForApi,
                                    age = serverAge,
                                    parentName = savedDto?.parentName ?: childData.namaOrangTua.trim(),
                                    parentPhone = savedDto?.parentPhone ?: childData.noTelpOrangTua.trim(),
                                    kelurahan = savedDto?.kelurahan ?: safeKelurahan,
                                    dusun = savedDto?.dusun ?: safeDusun,
                                    posyanduName = savedDto?.posyanduName ?: childData.posyandu.ifEmpty { "Posyandu Melati" },
                                    rt = savedDto?.rt ?: safeRt.ifEmpty { "01" },
                                    rw = savedDto?.rw ?: safeRw.ifEmpty { "01" },
                                    statusGizi = "Normal",
                                    xPercent = 0.5f,
                                    yPercent = 0.5f,
                                    address = fullAddress
                                )
                                com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList.removeAll { it.id == serverId }
                                com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList.add(0, newChild)

                                Toast.makeText(
                                    context,
                                    "Data ${childData.namaAnak} berhasil disimpan & masuk ke Bidan!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                navController.navigate("child_list") {
                                    popUpTo("add_child") { inclusive = true }
                                    launchSingleTop = true
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    "Gagal simpan ke server: ${apiResult.exceptionOrNull()?.localizedMessage ?: "Periksa koneksi backend"}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                )
            }

            // 6. Halaman Profil
            composable("profile") {
                ProfileScreen(
                    onNavigateToTab = { tabIndex ->
                        navigateToTab(tabIndex)
                    },
                    onDataPribadiClick = {
                        navController.navigate("personal_data")
                    },
                    onBahasaClick = {
                        navController.navigate("language")
                    },
                    onKeamananAkunClick = {
                        navController.navigate("security")
                    },
                    onPengaturanClick = {
                        navController.navigate("settings")
                    },
                    onPusatBantuanClick = {
                        navController.navigate("help_center")
                    },
                    onKebijakanPrivasiClick = {
                        navController.navigate("privacy_policy")
                    },
                    onLogoutClick = {
                        sharedPrefs.edit().remove("auth_token").apply()
                        com.example.sikumbangmadu_kader.data.remote.api.ApiClient.authToken = null
                        com.example.sikumbangmadu_kader.data.repository.AppRepository.loggedInUser = null
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            // 7. Halaman Data Pribadi Kader
            composable("personal_data") {
                PersonalDataScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onSaveClick = {
                        navController.popBackStack()
                    }
                )
            }

            // 8. Halaman Pengaturan Bahasa
            composable("language") {
                LanguageScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            // 9. Halaman Keamanan Akun
            composable("security") {
                SecurityScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onChangePasswordClick = {
                        // TODO: Dialog / Screen Ubah Kata Sandi
                    },
                    onActiveDevicesClick = {
                        // TODO: Perangkat Aktif
                    },
                    onDeleteAccountClick = {
                        // TODO: Konfirmasi Hapus Akun
                    }
                )
            }

            // 10. Halaman Pengaturan Umum
            composable("settings") {
                SettingsScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onThemeClick = {
                        // TODO: Pilihan Tema Aplikasi
                    },
                    onClearCacheClick = {
                        // TODO: Action Bersihkan Cache
                    },
                    onRateAppClick = {
                        // TODO: Action Penilaian Aplikasi
                    }
                )
            }

            // 11. Halaman Pusat Bantuan
            composable("help_center") {
                HelpCenterScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onContactAdminClick = {
                        // TODO: Intent WhatsApp / Telepon Admin Posyandu
                    }
                )
            }

            // 12. Halaman Kebijakan Privasi
            composable("privacy_policy") {
                PrivacyPolicyScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            // 13. Halaman Notifikasi
            composable("notification") {
                NotificationScreen(
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            // 14. Halaman Monitor Kesehatan Anak (Dengan Child ID Dinamis)
            composable(
                route = "health_monitoring/{childId}",
                arguments = listOf(navArgument("childId") {
                    type = NavType.StringType
                    defaultValue = "1"
                })
            ) { backStackEntry ->
                val childId = backStackEntry.arguments?.getString("childId") ?: "1"
                val child = com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList.find { it.id == childId }
                HealthMonitoringScreen(
                    childId = childId,
                    childName = child?.name ?: "Anak",
                    childBirthDate = child?.birthDate ?: "12 Juli 2025",
                    childAge = child?.age ?: "10 Bulan",
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onSaveClick = {
                        navController.popBackStack()
                    }
                )
            }

            composable("health_monitoring") {
                val child = com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList.firstOrNull()
                HealthMonitoringScreen(
                    childId = child?.id ?: "1",
                    childName = child?.name ?: "Anak",
                    childBirthDate = child?.birthDate ?: "12 Juli 2025",
                    childAge = child?.age ?: "10 Bulan",
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onSaveClick = {
                        navController.popBackStack()
                    }
                )
            }

            // 15. Halaman Maps / Persebaran Wilayah
            composable("maps") {
                MapsScreen(
                    onNavigateToTab = { tabIndex ->
                        navigateToTab(tabIndex)
                    },
                    onChildDetailClick = { childId ->
                        navController.navigate("child_history/$childId")
                    },
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            // 16. Halaman Daftar Kunjungan
            composable("visit_list") {
                VisitListScreen(
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onChildClick = { child ->
                        navController.navigate("health_monitoring/${child.childId}")
                    }
                )
            }

            // 17. Halaman Laporan Bulanan Kader
            composable("report") {
                LaporanKaderScreen(
                    onNavigateToTab = { tabIndex ->
                        navigateToTab(tabIndex)
                    },
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
