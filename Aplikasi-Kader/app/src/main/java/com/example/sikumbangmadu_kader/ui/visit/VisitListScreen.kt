package com.example.sikumbangmadu_kader.ui.visit

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.sikumbangmadu_kader.data.DummyDataRepository
import com.example.sikumbangmadu_kader.ui.components.SiKumbangTopBar
import com.example.sikumbangmadu_kader.ui.theme.SiKumbangMadu_KaderTheme

private val PrimaryGreen = Color(0xFF0D6840)
private val LightBg = Color(0xFFF2FBF5)
private val DarkText = Color(0xFF1E293B)
private val SoftGrayText = Color(0xFF64748B)

private val BadgeGreenBg = Color(0xFFDCFCE7)
private val BadgeGreenText = Color(0xFF16A34A)

private val BadgeWarningBg = Color(0xFFFEF3C7)
private val BadgeWarningText = Color(0xFFD97706)

private val BadgeRiskBg = Color(0xFFFEE2E2)
private val BadgeRiskText = Color(0xFFEF4444)

private val BadgeGrayBg = Color(0xFFF1F5F9)
private val BadgeGrayText = Color(0xFF475569)

data class VisitChildModel(
    val id: String,
    val childId: String,
    val name: String,
    val age: String,
    val address: String,
    val dusun: String,
    val visitDate: String,
    val purpose: String,
    val kaderName: String,
    val hasAlert: Boolean = false,
    val imageUrl: String,
    val validationStatus: String = "Lengkap", // "Lengkap" / "Tidak Lengkap"
    val growthStatus: String = "Normal", // "Normal", "Dalam Pemantauan", "Berisiko"
    var attendanceStatus: String = "Belum Dikunjungi", // "Sudah Dikunjungi", "Belum Dikunjungi"
    val isVisited: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitListScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onChildClick: (VisitChildModel) -> Unit = {}
) {
    val context = LocalContext.current

    // Tab Filter: 0 = Semua Penugasan, 1 = Sudah Dikunjungi, 2 = Belum Dikunjungi
    var selectedFilterTab by remember { mutableIntStateOf(0) }

    // Status apakah batas jam kerja / jam selesai jadwal kunjungan aktif sudah terlewat
    var isPastWorkingHours by remember { mutableStateOf(false) }

    // Jadwal kunjungan resmi yang dibuat Bidan (GET /api/kunjungan)
    var bidanSchedules by remember { mutableStateOf<List<com.example.sikumbangmadu_kader.data.remote.model.VisitItemDto>>(emptyList()) }

    // State List Kunjungan Anak (diisi real-time dari API Laravel)
    val visitsState = remember { mutableStateListOf<VisitChildModel>() }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        // 1. Ambil jadwal penugasan khusus kader ini dari Bidan (/api/kunjungan)
        val visitsRes = com.example.sikumbangmadu_kader.data.repository.AppRepository.getVisits()
        val fetchedSchedules = visitsRes.getOrNull().orEmpty()
        bidanSchedules = fetchedSchedules

        // Jika kader belum pernah ditugaskan jadwal kunjungan oleh Bidan (0 jadwal),
        // daftar penugasan dibiarkan kosong agar sinkron 100% dengan Web Bidan (0 kunjungan)
        if (fetchedSchedules.isEmpty()) {
            visitsState.clear()
            return@LaunchedEffect
        }

        // 2. Jika sudah ada jadwal dari Bidan, muat daftar anak di Posyandu & status pemeriksaannya di periode/jadwal aktif
        val currentUserId = com.example.sikumbangmadu_kader.data.repository.AppRepository.loggedInUser?.id?.toString()
        val activeSchedules = fetchedSchedules.filter { it.status.equals("terjadwal", ignoreCase = true) }
        val activeScheduleIds = activeSchedules.mapNotNull { it.id?.takeIf { e -> e.isJsonPrimitive }?.asString }.toSet()
        val currentMonthYm = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.getDefault()).format(java.util.Date())
        val activePeriodYm = activeSchedules.firstOrNull()?.tanggalKunjungan?.take(7)
            ?: fetchedSchedules.firstOrNull()?.tanggalKunjungan?.take(7)
            ?: currentMonthYm

        val childrenRes = com.example.sikumbangmadu_kader.data.repository.AppRepository.getChildren()
        val examsRes = com.example.sikumbangmadu_kader.data.repository.AppRepository.getExaminations()
        val allExamsByChild = examsRes.getOrNull()?.groupBy { it.childId?.takeIf { e -> e.isJsonPrimitive }?.asString ?: "" } ?: emptyMap()
        val activeCycleExamsByChild = examsRes.getOrNull().orEmpty().filter { exam ->
            val examKunjunganId = exam.kunjunganId?.takeIf { it.isJsonPrimitive }?.asString
            val examYm = exam.date?.take(7)
            val examKaderId = exam.kaderId?.takeIf { it.isJsonPrimitive }?.asString
            (examKunjunganId != null && examKunjunganId in activeScheduleIds) ||
                (examYm == activePeriodYm) ||
                (currentUserId != null && examKaderId == currentUserId && examYm == currentMonthYm)
        }.groupBy { it.childId?.takeIf { e -> e.isJsonPrimitive }?.asString ?: "" }

        val latestSchedule = activeSchedules.firstOrNull() ?: fetchedSchedules.firstOrNull()
        val scheduleDate = latestSchedule?.tanggalKunjungan?.take(10) ?: "Bulan Ini"
        val scheduleEndTime = latestSchedule?.waktuSelesai?.take(5) ?: "16:00"
        isPastWorkingHours = try {
            val endSdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
            val endDateTime = endSdf.parse("$scheduleDate $scheduleEndTime")
            endDateTime != null && java.util.Date().after(endDateTime)
        } catch (_: Exception) {
            false
        }
        val schedulePurpose = latestSchedule?.keterangan ?: "Penimbangan & pemantauan tumbuh kembang"
        val bidanPenugas = latestSchedule?.bidan?.name ?: com.example.sikumbangmadu_kader.data.repository.AppRepository.loggedInUser?.name ?: "Kader Posyandu"

        val apiChildren = childrenRes.getOrNull()
        if (!apiChildren.isNullOrEmpty()) {
            visitsState.clear()
            apiChildren.forEachIndexed { idx, dto ->
                val cId = dto.id?.takeIf { it.isJsonPrimitive }?.asString ?: "${idx + 1}"
                val activeExams = activeCycleExamsByChild[cId].orEmpty()
                val latestExam = activeExams.firstOrNull() ?: allExamsByChild[cId]?.firstOrNull()
                val isVisited = activeExams.isNotEmpty()
                val sg = (latestExam?.statusGiziKms ?: dto.statusGizi ?: "normal").lowercase()
                val growth = when (sg) {
                    "buruk", "risiko", "stunting" -> "Berisiko"
                    "kurang", "peringatan" -> "Dalam Pemantauan"
                    else -> "Normal"
                }
                val validStatus = if (!isVisited) {
                    "Belum Diukur"
                } else {
                    when (activeExams.firstOrNull()?.statusValidasi?.lowercase()) {
                        "disetujui" -> "Tervalidasi"
                        "ditolak" -> "Perlu Revisi"
                        "menunggu" -> "Menunggu Bidan"
                        else -> "Lengkap"
                    }
                }
                val ageText = com.example.sikumbangmadu_kader.ui.child.formatChildAgeMonths(dto.age, dto.birthDate)
                val addr = listOfNotNull(
                    dto.dusun?.takeIf { it.isNotBlank() }?.let { "Dusun $it" },
                    dto.rt?.takeIf { it.isNotBlank() }?.let { "RT $it" },
                    dto.kelurahan?.takeIf { it.isNotBlank() }
                ).joinToString(", ").ifBlank { dto.address ?: "Ambarketawang, Gamping" }

                visitsState.add(
                    VisitChildModel(
                        id = cId,
                        childId = cId,
                        name = dto.name ?: "Anak",
                        age = ageText,
                        address = addr,
                        dusun = dto.dusun ?: "Gamping",
                        visitDate = activeExams.firstOrNull()?.date?.take(10) ?: scheduleDate,
                        purpose = schedulePurpose,
                        kaderName = bidanPenugas,
                        hasAlert = growth != "Normal",
                        imageUrl = "https://images.unsplash.com/photo-1544126592-807ade215a0b?w=200&auto=format&fit=crop&q=80",
                        validationStatus = validStatus,
                        growthStatus = growth,
                        attendanceStatus = when {
                            isVisited -> "Sudah Dikunjungi"
                            isPastWorkingHours -> "Belum (Lewat Jam)"
                            else -> "Belum Dikunjungi"
                        },
                        isVisited = isVisited
                    )
                )
            }
        }
    }

    // Perhitungan Target 80% berdasarkan Penugasan Kader di Database (otomatis dari input pemeriksaan)
    val totalPenugasanY = visitsState.size
    val totalSelesaiX = visitsState.count { it.isVisited }
    val targetPercent = if (totalPenugasanY > 0) (totalSelesaiX * 100) / totalPenugasanY else 0

    val filteredList = remember(selectedFilterTab, visitsState.toList()) {
        when (selectedFilterTab) {
            1 -> visitsState.filter { it.isVisited }
            2 -> visitsState.filter { !it.isVisited }
            else -> visitsState
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = com.example.sikumbangmadu_kader.data.AppPreferences.lightScreenBg(),
        topBar = {
            SiKumbangTopBar(
                title = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Penugasan Kunjungan Kader", "Cadre Visit Assignments"),
                subtitle = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Wilayah Kapanewon Gamping", "Gamping District Area"),
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Kembali",
                                    tint = Color(0xFF144D36),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))

                // 1. Card Indikator Target 80% (X dari Y Kunjungan Berdasarkan Penugasan Database)
                KaderTargetProgressCard(
                    completedX = totalSelesaiX,
                    totalY = totalPenugasanY,
                    targetPercent = targetPercent
                )
            }

            // 1b. Daftar Jadwal Penugasan Resmi dari Bidan (/api/kunjungan)
            item {
                val prefs = com.example.sikumbangmadu_kader.data.AppPreferences
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = prefs.cardBg()),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = prefs.tr("Jadwal Kunjungan dari Bidan", "Visit Schedules from Midwife"),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = prefs.textPrimary()
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (bidanSchedules.isNotEmpty()) BadgeGreenBg else Color(0xFFF1F5F9)
                            ) {
                                Text(
                                    text = "${bidanSchedules.size} ${prefs.tr("Jadwal", "Schedules")}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bidanSchedules.isNotEmpty()) BadgeGreenText else SoftGrayText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (bidanSchedules.isEmpty()) {
                            Text(
                                text = prefs.tr(
                                    "Belum ada jadwal kunjungan yang ditugaskan Bidan untuk Anda. Jadwal akan muncul otomatis setelah Bidan menambahkannya di menu Data Kunjungan.",
                                    "No visit schedules have been assigned to you by the Midwife yet. Schedules will appear automatically once assigned."
                                ),
                                fontSize = 12.sp,
                                color = prefs.textSecondary(),
                                lineHeight = 17.sp
                            )
                        } else {
                            val isDark = prefs.isDarkTheme()
                            bidanSchedules.take(5).forEach { sched ->
                                val tgl = sched.tanggalKunjungan?.take(10) ?: "-"
                                val jam = if (!sched.waktuMulai.isNullOrBlank())
                                    "${sched.waktuMulai.take(5)} - ${sched.waktuSelesai?.take(5) ?: ""}"
                                else "Fleksibel"
                                val isAktif = sched.status.equals("terjadwal", ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = sched.lokasi ?: sched.posyandu?.namaPosyandu ?: "Posyandu",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = prefs.textPrimary()
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isAktif) Color(0xFFFEF3C7) else BadgeGreenBg
                                            ) {
                                                Text(
                                                    text = (sched.status ?: "terjadwal").replaceFirstChar { it.uppercase() },
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isAktif) BadgeWarningText else BadgeGreenText,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Tanggal: $tgl • Jam: $jam",
                                            fontSize = 11.sp,
                                            color = prefs.textSecondary(),
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                        Text(
                                            text = "Bidan: ${sched.bidan?.name ?: "Bidan Pembina"} • ${sched.keterangan ?: "Kegiatan Posyandu"}",
                                            fontSize = 11.sp,
                                            color = if (isDark) Color(0xFF6EE7B7) else PrimaryGreen,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1c. Kartu Lokasi Puskesmas Gamping 1 (langsung terlihat & mendukung fallback browser Maps)
            item {
                PuskesmasGampingMapCard(
                    onOpenMap = {
                        val gmmIntentUri = Uri.parse("geo:-7.799200,110.323500?q=Puskesmas+Gamping+1,+Kabupaten+Sleman")
                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                        mapIntent.setPackage("com.google.android.apps.maps")
                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(mapIntent)
                        } else {
                            val webIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.google.com/maps/search/?api=1&query=-7.799200,110.323500")
                            )
                            try {
                                context.startActivity(webIntent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Koordinat Puskesmas Gamping 1: -7.799200, 110.323500", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                )
            }

            // 1d. Info Otomatisasi Status Kunjungan
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFE0F2FE),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF7DD3FC)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Info Otomatis",
                            tint = Color(0xFF0369A1),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Status kunjungan otomatis menjadi \"Sudah Dikunjungi\" setelah Anda menginput pemeriksaan anak. Jika belum diinput melewati jam jadwal, status tetap \"Belum Dikunjungi\".",
                            fontSize = 11.sp,
                            color = Color(0xFF0C4A6E),
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            item {
                // 2. Filter Tabs (Sudah Dikunjungi Hijau, Belum Dikunjungi Merah)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill(
                        label = "Semua ($totalPenugasanY)",
                        isSelected = selectedFilterTab == 0,
                        activeColor = DarkText,
                        activeTextColor = Color.White,
                        inactiveColor = Color(0xFFE2E8F0),
                        inactiveTextColor = SoftGrayText,
                        onClick = { selectedFilterTab = 0 }
                    )
                    FilterPill(
                        label = "Sudah Dikunjungi ($totalSelesaiX)",
                        isSelected = selectedFilterTab == 1,
                        activeColor = BadgeGreenText,
                        activeTextColor = Color.White,
                        inactiveColor = BadgeGreenBg,
                        inactiveTextColor = BadgeGreenText,
                        borderColor = Color(0xFF86EFAC),
                        onClick = { selectedFilterTab = 1 }
                    )
                    FilterPill(
                        label = "Belum Dikunjungi (${totalPenugasanY - totalSelesaiX})",
                        isSelected = selectedFilterTab == 2,
                        activeColor = Color(0xFFDC2626),
                        activeTextColor = Color.White,
                        inactiveColor = BadgeRiskBg,
                        inactiveTextColor = BadgeRiskText,
                        borderColor = Color(0xFFFCA5A5),
                        onClick = { selectedFilterTab = 2 }
                    )
                }
            }

            // 3. Subheader Daftar Anak Penugasan Kader Hari Ini
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Daftar Penugasan Kader Hari Ini", "Today's Cadre Assignments"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = com.example.sikumbangmadu_kader.data.AppPreferences.textPrimary()
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFDCFCE7)
                    ) {
                        Text(
                            text = "${filteredList.size} Anak",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 4. List Items Card Anak
            items(filteredList) { child ->
                VisitChildCardItem(
                    child = child,
                    onCardClick = { onChildClick(child) },
                    onStatusClick = {
                        if (child.isVisited) {
                            Toast.makeText(
                                context,
                                "${child.name} sudah memiliki data pemeriksaan (status otomatis Sudah Dikunjungi).",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                "Input pemeriksaan ${child.name} terlebih dahulu agar status otomatis menjadi Sudah Dikunjungi.",
                                Toast.LENGTH_SHORT
                            ).show()
                            onChildClick(child)
                        }
                    },
                    onOpenMap = {
                        val destinationQuery = if (child.address.contains("Sleman", ignoreCase = true)) {
                            child.address
                        } else {
                            "${child.address}, Sleman, D.I. Yogyakarta"
                        }
                        val gmmIntentUri = Uri.parse("geo:0,0?q=${Uri.encode(destinationQuery)}")
                        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                        mapIntent.setPackage("com.google.android.apps.maps")
                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                            context.startActivity(mapIntent)
                        } else {
                            val webIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(destinationQuery)}")
                            )
                            try {
                                context.startActivity(webIntent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Membuka rute ke ${child.address}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

// ----------------------------------------------------
// 1. Card Target 80% Penugasan Kader ("X dari Y Kunjungan")
// ----------------------------------------------------
@Composable
fun KaderTargetProgressCard(
    completedX: Int,
    totalY: Int,
    targetPercent: Int
) {
    val progressRatio = if (totalY > 0) completedX.toFloat() / totalY.toFloat() else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2F2E9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MedicalServices,
                            contentDescription = "Penugasan Kader",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Target Capaian Penugasan",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                        Text(
                            text = "Standar Minimal Kader: 80%",
                            fontSize = 11.sp,
                            color = SoftGrayText
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (targetPercent >= 80) BadgeGreenBg else BadgeWarningBg
                ) {
                    Text(
                        text = "$targetPercent% Target",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (targetPercent >= 80) BadgeGreenText else BadgeWarningText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Teks "X dari Y kunjungan" Sesuai Instruksi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$completedX",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PrimaryGreen
                    )
                    Text(
                        text = " dari $totalY kunjungan selesai",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                Text(
                    text = "Batas 80%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SoftGrayText,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Visual Progress Bar dengan Batas Garis Target 80%
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE2E8F0))
            ) {
                // Isian Progress
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressRatio)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (targetPercent >= 80) PrimaryGreen else BadgeWarningText)
                )
            }
        }
    }
}

@Composable
fun FilterPill(
    label: String,
    isSelected: Boolean,
    activeColor: Color = PrimaryGreen,
    activeTextColor: Color = Color.White,
    inactiveColor: Color = Color(0xFFE2E8F0),
    inactiveTextColor: Color = SoftGrayText,
    borderColor: Color? = null,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) activeColor else inactiveColor,
        border = if (borderColor != null && !isSelected) androidx.compose.foundation.BorderStroke(1.dp, borderColor) else null,
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) activeTextColor else inactiveTextColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

// ----------------------------------------------------
// Kartu Item Penugasan Kunjungan Anak
// ----------------------------------------------------
@Composable
private fun VisitChildCardItem(
    child: VisitChildModel,
    onCardClick: () -> Unit = {},
    onStatusClick: () -> Unit,
    onOpenMap: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Row Atas: Foto Profil, Nama, Usia, & Status Validasi kader
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(48.dp)) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0))
                    ) {
                        AsyncImage(
                            model = child.imageUrl,
                            contentDescription = child.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (child.hasAlert) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(BadgeRiskText)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PriorityHigh,
                                contentDescription = "Perhatian",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(10.dp)
                                    .align(Alignment.Center)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = child.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = "${child.age} • ${child.dusun}",
                        fontSize = 11.sp,
                        color = SoftGrayText,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }

                // Status Validasi Kader (Lengkap / Tidak Lengkap)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (child.validationStatus == "Lengkap") Color(0xFFEFF6FF) else BadgeRiskBg
                ) {
                    Text(
                        text = child.validationStatus,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (child.validationStatus == "Lengkap") Color(0xFF2563EB) else BadgeRiskText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Detail Penugasan Kader & Alamat
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF8FAFC),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Kader",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Penugas: ${child.kaderName}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DarkText
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Assignment,
                            contentDescription = "Keperluan",
                            tint = SoftGrayText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Keperluan: ${child.purpose}",
                            fontSize = 11.sp,
                            color = SoftGrayText
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Alamat Rumah",
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = child.address,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = DarkText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Row Bawah: Status Gizi Kder, Keterangan Kehadiran, & Tombol Rute Maps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Gizi Kader (Normal, Dalam Pemantauan, Berisiko)
                val (growthBg, growthColor) = when (child.growthStatus) {
                    "Berisiko" -> Pair(BadgeRiskBg, BadgeRiskText)
                    "Dalam Pemantauan" -> Pair(BadgeWarningBg, BadgeWarningText)
                    else -> Pair(BadgeGreenBg, BadgeGreenText)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = growthBg
                ) {
                    Text(
                        text = child.growthStatus,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = growthColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Badge Status Kunjungan Otomatis: Hijau jika Sudah Dikunjungi, Merah jika Belum Dikunjungi
                    val (attBg, attColor) = if (child.isVisited) {
                        Pair(BadgeGreenBg, BadgeGreenText)
                    } else {
                        Pair(BadgeRiskBg, BadgeRiskText)
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = attBg,
                        modifier = Modifier.clickable { onStatusClick() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (child.isVisited) Icons.Default.CheckCircle else Icons.Default.Schedule,
                                contentDescription = "Status Otomatis",
                                tint = attColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = child.attendanceStatus,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = attColor
                            )
                        }
                    }

                    // Tombol Rute Maps
                    IconButton(
                        onClick = onOpenMap,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Directions,
                            contentDescription = "Rute Maps",
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// Dialog Pilihan Status Kunjungan Anak
// ----------------------------------------------------
@Composable
fun AttendanceStatusDialog(
    child: VisitChildModel,
    onDismiss: () -> Unit,
    onSelectStatus: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Status Kunjungan",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pilih status kunjungan untuk ${child.name}:",
                    fontSize = 12.sp,
                    color = SoftGrayText,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                StatusOptionTile(
                    title = "✓ Sudah Dikunjungi",
                    subtitle = "Kunjungan rumah telah selesai dilaksanakan",
                    isSelected = child.attendanceStatus == "Sudah Dikunjungi",
                    color = BadgeGreenText,
                    onClick = { onSelectStatus("Sudah Dikunjungi") }
                )

                StatusOptionTile(
                    title = "✗ Belum Dikunjungi",
                    subtitle = "Kunjungan rumah belum dilaksanakan",
                    isSelected = child.attendanceStatus == "Belum Dikunjungi",
                    color = BadgeRiskText,
                    onClick = { onSelectStatus("Belum Dikunjungi") }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = PrimaryGreen, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun StatusOptionTile(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) color.copy(alpha = 0.1f) else Color(0xFFF8FAFC),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelected) color else Color(0xFFE2E8F0)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) color else DarkText
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = SoftGrayText,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

// Canvas Peta Sleman & Gamping
private fun DrawScope.drawSlemanGampingMap() {
    drawRect(color = Color(0xFFB7D3CD))

    val riverColor = Color(0xFF7FAAA0)
    val riverPath = Path().apply {
        moveTo(0f, size.height * 0.45f)
        cubicTo(
            size.width * 0.3f, size.height * 0.35f,
            size.width * 0.6f, size.height * 0.55f,
            size.width, size.height * 0.4f
        )
    }
    drawPath(path = riverPath, color = riverColor, style = Stroke(width = 6.dp.toPx()))

    val mainRoadColor = Color.White.copy(alpha = 0.8f)
    drawLine(
        color = mainRoadColor,
        start = Offset(0f, size.height * 0.65f),
        end = Offset(size.width, size.height * 0.65f),
        strokeWidth = 5.dp.toPx()
    )

    drawLine(
        color = mainRoadColor,
        start = Offset(size.width * 0.55f, 0f),
        end = Offset(size.width * 0.55f, size.height),
        strokeWidth = 4.5.dp.toPx()
    )

    drawLine(
        color = Color.White.copy(alpha = 0.6f),
        start = Offset(0f, size.height * 0.25f),
        end = Offset(size.width, size.height * 0.25f),
        strokeWidth = 3.dp.toPx()
    )

    val localRoadColor = Color.White.copy(alpha = 0.4f)
    drawLine(
        color = localRoadColor,
        start = Offset(size.width * 0.25f, 0f),
        end = Offset(size.width * 0.25f, size.height),
        strokeWidth = 2.dp.toPx()
    )
    drawLine(
        color = localRoadColor,
        start = Offset(size.width * 0.8f, 0f),
        end = Offset(size.width * 0.8f, size.height),
        strokeWidth = 2.dp.toPx()
    )

    val pinCenter = Offset(size.width * 0.45f, size.height * 0.52f)
    drawCircle(
        color = PrimaryGreen,
        radius = 7.dp.toPx(),
        center = pinCenter
    )
    drawCircle(
        color = Color.White,
        radius = 3.dp.toPx(),
        center = pinCenter
    )
}

@Composable
private fun PuskesmasGampingMapCard(
    onOpenMap: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clickable { onOpenMap() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawSlemanGampingMap()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(65.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF0F3A2E).copy(alpha = 0.85f),
                                Color(0xFF0A2B22).copy(alpha = 0.95f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lokasi Terdekat",
                        fontSize = 11.sp,
                        color = Color(0xFF99F6E4),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Puskesmas Gamping 1 Kabupaten Sleman",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                        .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NearMe,
                        contentDescription = "Petunjuk Arah",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun VisitListScreenPreview() {
    SiKumbangMadu_KaderTheme {
        VisitListScreen()
    }
}
