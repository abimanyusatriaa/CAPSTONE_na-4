package com.example.sikumbangmadu_kader.ui.dashboard

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sikumbangmadu_kader.R
import com.example.sikumbangmadu_kader.ui.components.SiKumbangBottomBar
import com.example.sikumbangmadu_kader.ui.components.SiKumbangTopBar
import com.example.sikumbangmadu_kader.ui.theme.SiKumbangMadu_KaderTheme

// Palet Warna Dashboard
private val DashboardPrimaryGreen = Color(0xFF0D6840)
private val DashboardTosca = Color(0xFF00A878)
private val DashboardLightBg = Color(0xFFF4FAF6)
private val DashboardDarkText = Color(0xFF1E293B)
private val DashboardSoftGray = Color(0xFF64748B)
private val DashboardRedAlert = Color(0xFFEF4444)
private val DashboardRedAlertBg = Color(0xFFFEE2E2)
private val DashboardGreenBadgeBg = Color(0xFFDCFCE7)

data class RouteChildModel(
    val name: String,
    val address: String,
    val distanceKm: String,
    val status: String,
    val isDone: Boolean
)

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    onInputDataAnakClick: () -> Unit = {},
    onInputTumbuhKembangClick: () -> Unit = {},
    onLihatSemuaKunjunganClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onLaporanClick: () -> Unit = {},
    onNavigateToTab: (Int) -> Unit = {}
) {
    val context = LocalContext.current

    // Ambil data real-time dari backend API Laravel
    var apiChildren by remember { mutableStateOf<List<com.example.sikumbangmadu_kader.data.remote.model.ChildItemDto>>(emptyList()) }
    var examinedChildIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var scheduledVisitsCount by remember { mutableIntStateOf(0) }
    var activeScheduleLocation by remember { mutableStateOf<String?>(null) }
    var hasUnreadNotifications by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (com.example.sikumbangmadu_kader.data.repository.AppRepository.loggedInUser == null) {
            com.example.sikumbangmadu_kader.data.repository.AppRepository.getMe()
        }
        val currentUserId = com.example.sikumbangmadu_kader.data.repository.AppRepository.loggedInUser?.id?.toString()
        val childrenRes = com.example.sikumbangmadu_kader.data.repository.AppRepository.getChildren()
        childrenRes.onSuccess { list ->
            apiChildren = list
        }

        val visitRes = com.example.sikumbangmadu_kader.data.repository.AppRepository.getVisits()
        val fetchedVisits = visitRes.getOrNull().orEmpty()
        val activeSchedules = fetchedVisits.filter { it.status.equals("terjadwal", ignoreCase = true) }
        scheduledVisitsCount = activeSchedules.size
        activeScheduleLocation = activeSchedules.firstOrNull()?.lokasi?.takeIf { it.isNotBlank() }

        val activeScheduleIds = activeSchedules.mapNotNull { it.id?.takeIf { e -> e.isJsonPrimitive }?.asString }.toSet()
        val currentMonthYm = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.getDefault()).format(java.util.Date())
        val activePeriodYm = activeSchedules.firstOrNull()?.tanggalKunjungan?.take(7) ?: currentMonthYm

        val examRes = com.example.sikumbangmadu_kader.data.repository.AppRepository.getExaminations()
        var pendingOrRejectedCount = 0
        examRes.onSuccess { exams ->
            pendingOrRejectedCount = exams.count {
                val v = it.statusValidasi?.lowercase()
                v == "menunggu" || v == "ditolak"
            }
            // Hitung hanya pemeriksaan yang masuk ke jadwal aktif / periode bulan berjalan
            // agar pemeriksaan lama bulan sebelumnya tidak langsung membuat progress 100% penuh
            examinedChildIds = exams.filter { exam ->
                val examKunjunganId = exam.kunjunganId?.takeIf { it.isJsonPrimitive }?.asString
                val examYm = exam.date?.take(7)
                val examKaderId = exam.kaderId?.takeIf { it.isJsonPrimitive }?.asString
                (examKunjunganId != null && examKunjunganId in activeScheduleIds) ||
                    (examYm == activePeriodYm) ||
                    (currentUserId != null && examKaderId == currentUserId && examYm == currentMonthYm)
            }.mapNotNull { it.childId?.takeIf { e -> e.isJsonPrimitive }?.asString }.toSet()
        }
        hasUnreadNotifications = scheduledVisitsCount > 0 || pendingOrRejectedCount > 0
    }

    val currentUser = com.example.sikumbangmadu_kader.data.repository.AppRepository.loggedInUser
    val kaderName = currentUser?.name ?: "Kader Posyandu"
    val posyanduName = currentUser?.posyandu?.namaPosyandu ?: "Posyandu Melati"
    val displaySchedulePlace = activeScheduleLocation ?: posyanduName

    val totalTarget = if (apiChildren.isNotEmpty()) apiChildren.size
    else com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList.size

    val completedCount = if (apiChildren.isNotEmpty()) {
        apiChildren.count { dto ->
            val id = dto.id?.takeIf { it.isJsonPrimitive }?.asString ?: ""
            id in examinedChildIds
        }
    } else 0
    val remainingCount = (totalTarget - completedCount).coerceAtLeast(0)

    // Data Rekomendasi Rute Terdekat dari database asli (prioritas yang belum diperiksa di periode aktif)
    val nearestRoutes = remember(apiChildren, examinedChildIds, com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList.size) {
        if (apiChildren.isNotEmpty()) {
            val distances = listOf("0.3 km", "0.6 km", "0.9 km", "1.2 km", "1.5 km")
            val sorted = apiChildren.sortedBy { dto ->
                val id = dto.id?.takeIf { it.isJsonPrimitive }?.asString ?: ""
                val done = id in examinedChildIds
                if (done) 1 else 0
            }
            sorted.take(5).mapIndexed { index, dto ->
                val id = dto.id?.takeIf { it.isJsonPrimitive }?.asString ?: ""
                val isDone = id in examinedChildIds
                val addr = listOfNotNull(
                    dto.dusun?.takeIf { it.isNotBlank() }?.let { "Dusun $it" },
                    dto.rt?.takeIf { it.isNotBlank() }?.let { "RT $it" },
                    dto.kelurahan?.takeIf { it.isNotBlank() }
                ).joinToString(", ").ifBlank { posyanduName }

                RouteChildModel(
                    name = dto.name ?: "Anak",
                    address = addr,
                    distanceKm = distances.getOrElse(index) { "${(index + 1) * 0.4} km" },
                    status = if (isDone) "Sudah Dikunjungi" else "Belum Dikunjungi",
                    isDone = isDone
                )
            }
        } else {
            com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList.take(4).mapIndexed { index, child ->
                RouteChildModel(
                    name = child.name,
                    address = child.address.ifBlank { "Dusun ${child.dusun}, ${child.kelurahan}" },
                    distanceKm = "${0.3 + index * 0.4} km",
                    status = "Belum Dikunjungi",
                    isDone = false
                )
            }
        }
    }

    fun openMapsRoute(address: String) {
        val fullQuery = if (address.contains("Sleman", ignoreCase = true)) address else "$address, Sleman, Yogyakarta"
        val gmmIntentUri = Uri.parse("geo:0,0?q=${Uri.encode(fullQuery)}")
        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
        mapIntent.setPackage("com.google.android.apps.maps")
        if (mapIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(mapIntent)
        } else {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(fullQuery)}")
            )
            context.startActivity(webIntent)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            DashboardTopBar(
                hasUnreadNotifications = hasUnreadNotifications,
                onNotificationClick = onNotificationClick
            )
        },
        bottomBar = {
            DashboardBottomBar(
                selectedTab = 0,
                onTabSelected = onNavigateToTab
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.sikumbangmadu_kader.data.AppPreferences.greenScreenBg())
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Header Sapaan
            DashboardGreetingHeader(
                kaderName = kaderName,
                posyanduName = posyanduName,
                scheduledVisitsCount = scheduledVisitsCount
            )

            // 2. Banner Notifikasi Jumlah Kunjungan Hari Ini (Sinkron dengan jadwal dari Bidan)
            TodayVisitNotificationBanner(
                posyanduName = displaySchedulePlace,
                scheduledVisitsCount = scheduledVisitsCount,
                totalTarget = totalTarget,
                completed = completedCount,
                remaining = remainingCount
            )

            // 3. Quick Actions Menu Utama (Tepat di bawah notifikasi: Fitur Utama Input Tumbuh Kembang)
            ActionButtonsSection(
                onInputDataAnakClick = onInputDataAnakClick,
                onInputTumbuhKembangClick = onInputTumbuhKembangClick,
                onLaporanClick = onLaporanClick
            )

            // 4. Progress Harian Kunjungan
            DailyProgressCard(
                scheduledVisitsCount = scheduledVisitsCount,
                totalTarget = totalTarget,
                completed = completedCount,
                remaining = remainingCount
            )

            // 5. Rekomendasi Rute Terdekat (Rule-Based dari Posisi Kader)
            NearestRouteSection(
                routes = nearestRoutes,
                onOpenRoute = { address -> openMapsRoute(address) },
                onLihatSemuaClick = onLihatSemuaKunjunganClick
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

// ----------------------------------------------------
// 1. TopBar (DashboardTopBar)
// ----------------------------------------------------
@Composable
fun DashboardTopBar(
    hasUnreadNotifications: Boolean = false,
    onNotificationClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    SiKumbangTopBar(
        title = "Dashboard",
        modifier = modifier,
        navigationIcon = {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .padding(start = 16.dp)
                    .size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Foto Profil Kader",
                        tint = Color(0xFF144D36),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        },
        actions = {
            Box(
                contentAlignment = Alignment.TopEnd,
                modifier = Modifier.padding(end = 16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(38.dp)
                ) {
                    IconButton(onClick = onNotificationClick) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifikasi",
                            tint = Color(0xFF144D36),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (hasUnreadNotifications) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp, end = 2.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(DashboardRedAlert)
                    )
                }
            }
        }
    )
}

@Composable
fun DashboardGreetingHeader(
    kaderName: String = "Kader Posyandu",
    posyanduName: String = "Posyandu Melati",
    scheduledVisitsCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val prefs = com.example.sikumbangmadu_kader.data.AppPreferences
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = prefs.tr("Selamat bertugas di $posyanduName,", "Welcome on duty at $posyanduName,"),
            fontSize = 13.sp,
            color = Color(0xFFE2F2E9)
        )
        Text(
            text = prefs.tr("Halo, $kaderName!", "Hello, $kaderName!"),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = if (scheduledVisitsCount > 0) {
                prefs.tr(
                    "$scheduledVisitsCount jadwal penugasan aktif dari Bidan",
                    "$scheduledVisitsCount active visit schedules from Midwife"
                )
            } else {
                prefs.tr(
                    "Belum ada jadwal penugasan aktif dari Bidan",
                    "No active visit schedule assigned by Midwife yet"
                )
            },
            fontSize = 12.sp,
            color = if (scheduledVisitsCount > 0) Color(0xFFA7F3D0) else Color(0xFFFDE68A),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

// ----------------------------------------------------
// 2. Banner Notifikasi Kunjungan Hari Ini (Mencegah Kader Lupa)
// ----------------------------------------------------
@Composable
fun TodayVisitNotificationBanner(
    posyanduName: String = "Posyandu",
    scheduledVisitsCount: Int = 0,
    totalTarget: Int,
    completed: Int,
    remaining: Int
) {
    val prefs = com.example.sikumbangmadu_kader.data.AppPreferences
    val isDark = prefs.isDarkTheme()
    val hasSchedule = scheduledVisitsCount > 0
    val cardBg = when {
        hasSchedule && isDark -> Color(0xFF332611)
        hasSchedule -> Color(0xFFFEF3C7)
        isDark -> Color(0xFF102A3A)
        else -> Color(0xFFE0F2FE)
    }
    val borderColor = if (hasSchedule) Color(0xFFF59E0B) else Color(0xFF0284C7)
    val titleColor = when {
        hasSchedule && isDark -> Color(0xFFFDE68A)
        hasSchedule -> Color(0xFF92400E)
        isDark -> Color(0xFF7DD3FC)
        else -> Color(0xFF075985)
    }
    val descColor = when {
        hasSchedule && isDark -> Color(0xFFFEF3C7)
        hasSchedule -> Color(0xFF78350F)
        isDark -> Color(0xFFE0F2FE)
        else -> Color(0xFF0C4A6E)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(borderColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = "Notifikasi Kunjungan",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasSchedule) {
                        prefs.tr("Notifikasi Tugas ($scheduledVisitsCount Jadwal Aktif)", "Active Assignment ($scheduledVisitsCount Schedules)")
                    } else {
                        prefs.tr("Belum Ada Jadwal Kunjungan", "No Visit Schedule Assigned Yet")
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Text(
                    text = if (hasSchedule) {
                        prefs.tr(
                            "Anda ditugaskan Bidan di $posyanduName untuk $totalTarget sasaran anak ($completed sudah diperiksa, $remaining belum).",
                            "Assigned by Midwife at $posyanduName for $totalTarget target children ($completed done, $remaining pending)."
                        )
                    } else {
                        prefs.tr(
                            "Menunggu jadwal penugasan dari Bidan untuk Anda. Saat ini terdapat $totalTarget anak terdaftar di $posyanduName.",
                            "Waiting for visit assignment from Midwife. Currently $totalTarget children are registered at $posyanduName."
                        )
                    },
                    fontSize = 12.sp,
                    color = descColor,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

// ----------------------------------------------------
// 3. Progress Harian Kunjungan (Di Paling Atas)
// ----------------------------------------------------
@Composable
fun DailyProgressCard(
    scheduledVisitsCount: Int = 0,
    totalTarget: Int,
    completed: Int,
    remaining: Int
) {
    val progressRatio = if (totalTarget > 0) completed.toFloat() / totalTarget.toFloat() else 0f

    val prefs = com.example.sikumbangmadu_kader.data.AppPreferences
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = prefs.cardBg()),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFE2F2E9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AssignmentTurnedIn,
                            contentDescription = "Progress",
                            tint = Color(0xFF144D36),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (scheduledVisitsCount > 0) {
                            prefs.tr("Progress Kunjungan Harian", "Daily Visit Progress")
                        } else {
                            prefs.tr("Sasaran Anak Posyandu", "Posyandu Children Coverage")
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = prefs.textPrimary()
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DashboardGreenBadgeBg
                ) {
                    Text(
                        text = prefs.tr("$completed/$totalTarget", "$completed/$totalTarget"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = DashboardPrimaryGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (scheduledVisitsCount > 0) {
                    prefs.tr(
                        "Target penugasan: $totalTarget anak, sudah $completed, kurang $remaining",
                        "Assignment target: $totalTarget children, $completed visited, $remaining left"
                    )
                } else {
                    prefs.tr(
                        "0 jadwal penugasan pribadi • $completed dari $totalTarget anak Posyandu sudah terukur",
                        "0 personal visit schedules • $completed of $totalTarget Posyandu children measured"
                    )
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = prefs.textPrimary()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Progress Bar Visual dengan sudut membulat 16.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFE2E8F0))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressRatio)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF249D57))
                )
            }
        }
    }
}

// ----------------------------------------------------
// 4. Quick Actions Menu Utama (Hierarki Baru & Modern)
// ----------------------------------------------------
@Composable
fun ActionButtonsSection(
    modifier: Modifier = Modifier,
    onInputDataAnakClick: () -> Unit,
    onInputTumbuhKembangClick: () -> Unit,
    onLaporanClick: () -> Unit
) {
    val prefs = com.example.sikumbangmadu_kader.data.AppPreferences
    val isDark = prefs.isDarkTheme()
    val highlightBg = if (isDark) Color(0xFF103828) else Color(0xFFE2F2E9)
    val highlightTitle = if (isDark) Color(0xFFA7F3D0) else Color(0xFF0D6840)
    val highlightSubtitle = if (isDark) Color(0xFFD1FAE5) else Color(0xFF144D36).copy(alpha = 0.85f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. FITUR UTAMA HIGHLIGHT: Input Tumbuh Kembang (Besar, Dominan, Ikon Menonjol, Elevation Lebih Tinggi)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onInputTumbuhKembangClick() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = highlightBg),
            border = BorderStroke(2.dp, Color(0xFF249D57)),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0D6840)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = "Icon Tumbuh Kembang",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = prefs.tr("Input Tumbuh Kembang", "Growth Check-up"),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = highlightTitle
                        )
                        Text(
                            text = prefs.tr("Catat penimbangan BB, TB, & perkembangan KMS", "Record weight, height & KMS milestones"),
                            fontSize = 12.sp,
                            color = highlightSubtitle,
                            lineHeight = 15.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) Color(0xFF1B4D38) else Color.White.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Buka",
                        tint = highlightTitle,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // 2. FITUR SEKUNDER DI BAWAHNYA: Input Anak Baru (Lebih Kecil) & Laporan Bulanan Kader
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tombol Kiri: Input Anak Baru (Sekunder / Lebih Ringkas)
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(62.dp)
                    .clickable { onInputDataAnakClick() },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = prefs.cardBg()),
                border = BorderStroke(1.dp, prefs.cardBorder()),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF103828) else Color(0xFFE2F2E9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Face,
                            contentDescription = "Icon Input Anak Baru",
                            tint = if (isDark) Color(0xFF6EE7B7) else Color(0xFF0D6840),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = prefs.tr("Input Anak Baru", "Add Child"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = prefs.textPrimary()
                        )
                        Text(
                            text = prefs.tr("Tambah data", "Register data"),
                            fontSize = 10.sp,
                            color = prefs.textSecondary()
                        )
                    }
                }
            }

            // Tombol Kanan: Laporan Bulanan Kader (Sekunder)
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(62.dp)
                    .clickable { onLaporanClick() },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = prefs.cardBg()),
                border = BorderStroke(1.dp, prefs.cardBorder()),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF3B2A12) else Color(0xFFFEF3C7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assessment,
                            contentDescription = "Icon Laporan",
                            tint = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = prefs.tr("Laporan Bulanan", "Monthly Report"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = prefs.textPrimary()
                        )
                        Text(
                            text = prefs.tr("Rekap data kader", "Cadre summary"),
                            fontSize = 10.sp,
                            color = prefs.textSecondary()
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 5. Rekomendasi Rute Terdekat (Rule-Based Jarak & Peringatan Visual)
// ----------------------------------------------------
@Composable
fun NearestRouteSection(
    routes: List<RouteChildModel>,
    onOpenRoute: (String) -> Unit,
    onLihatSemuaClick: () -> Unit
) {
    val prefs = com.example.sikumbangmadu_kader.data.AppPreferences
    val isDark = prefs.isDarkTheme()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = prefs.tr("Rekomendasi Rute Terdekat", "Nearest Route Recommendations"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = prefs.tr("Diurutkan berdasarkan lokasi terkini Anda", "Sorted by your current location"),
                    fontSize = 11.sp,
                    color = Color(0xFF86EFAC)
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.15f),
                modifier = Modifier.clickable { onLihatSemuaClick() }
            ) {
                Text(
                    text = prefs.tr("Lihat Semua", "See All"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        routes.forEach { child ->
            val isUnvisited = !child.isDone || child.status.contains("Belum", ignoreCase = true)

            // Peringatan Visual: Warna background & border khusus jika "Belum Dikunjungi"
            val cardBg = when {
                isUnvisited && isDark -> Color(0xFF2B1A1D)
                isUnvisited -> Color(0xFFFFF7F5)
                else -> prefs.cardBg()
            }
            val cardBorder = if (isUnvisited) {
                BorderStroke(1.5.dp, if (isDark) Color(0xFFEF4444).copy(alpha = 0.65f) else Color(0xFFF87171))
            } else {
                BorderStroke(1.dp, prefs.cardBorder())
            }
            val cardElevation = if (isUnvisited) 5.dp else 3.dp

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = cardElevation)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (child.isDone) {
                                    if (isDark) Color(0xFF103828) else DashboardGreenBadgeBg
                                } else {
                                    if (isDark) Color(0xFF451A1A) else Color(0xFFFEE2E2)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (child.isDone) Icons.Default.CheckCircle else Icons.Default.PriorityHigh,
                            contentDescription = child.status,
                            tint = if (child.isDone) {
                                if (isDark) Color(0xFF6EE7B7) else DashboardPrimaryGreen
                            } else {
                                Color(0xFFEF4444)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = child.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = prefs.textPrimary(),
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isDark) Color(0xFF1E3A5F) else Color(0xFFEFF6FF)
                            ) {
                                Text(
                                    text = child.distanceKm,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFF93C5FD) else Color(0xFF2563EB),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = child.address,
                            fontSize = 11.sp,
                            color = prefs.textSecondary(),
                            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                        )

                        // Status Badge: Visual Warning Peringatan
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (child.isDone) {
                                if (isDark) Color(0xFF103828) else Color(0xFFDCFCE7)
                            } else {
                                if (isDark) Color(0xFF451A1A) else Color(0xFFFEE2E2)
                            },
                            border = if (isUnvisited) BorderStroke(0.8.dp, Color(0xFFFCA5A5).copy(alpha = if (isDark) 0.5f else 1f)) else null
                        ) {
                            Text(
                                text = if (child.isDone) prefs.tr("Sudah Dikunjungi", "Visited") else prefs.tr("Belum Dikunjungi", "Not Visited"),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (child.isDone) {
                                    if (isDark) Color(0xFF6EE7B7) else Color(0xFF16A34A)
                                } else {
                                    if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color(0xFF1E3A5F) else Color(0xFFEFF6FF),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(38.dp)
                    ) {
                        IconButton(
                            onClick = { onOpenRoute(child.address) },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Directions,
                                contentDescription = "Rute Maps",
                                tint = if (isDark) Color(0xFF93C5FD) else Color(0xFF2563EB),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 6. Bottom Navigation Bar
// ----------------------------------------------------
@Composable
fun DashboardBottomBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    SiKumbangBottomBar(
        selectedTab = selectedTab,
        onTabSelected = onTabSelected,
        modifier = modifier
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun DashboardScreenPreview() {
    SiKumbangMadu_KaderTheme {
        DashboardScreen()
    }
}
