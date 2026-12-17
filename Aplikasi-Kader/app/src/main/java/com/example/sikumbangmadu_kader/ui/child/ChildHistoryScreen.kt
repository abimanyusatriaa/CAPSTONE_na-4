package com.example.sikumbangmadu_kader.ui.child

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Warning
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sikumbangmadu_kader.data.DummyDataRepository
import com.example.sikumbangmadu_kader.ui.components.SiKumbangTopBar
import com.example.sikumbangmadu_kader.ui.theme.SiKumbangMadu_KaderTheme

// Palet Warna
private val PrimaryGreen = Color(0xFF249D57)
private val LightBg = Color(0xFFF4FAF6)
private val DarkText = Color(0xFF1E293B)
private val SoftGrayText = Color(0xFF64748B)

private val BadgeGreenBg = Color(0xFFDCFCE7)
private val BadgeGreenText = Color(0xFF15803D)

private val BadgeBlueBg = Color(0xFFE0F2FE)
private val BadgeBlueText = Color(0xFF0284C7)

private val BadgeRiskBg = Color(0xFFFEE2E2)
private val BadgeRiskText = Color(0xFFEF4444)

private val BadgeWarningText = Color(0xFFD97706)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildHistoryScreen(
    childId: String = "1",
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onAddExamClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedExam by remember { mutableStateOf<TimelineExamData?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var monitoringDetail by remember { mutableStateOf<com.example.sikumbangmadu_kader.data.remote.model.MonitoringDetailData?>(null) }
    var vaksinRefreshKey by remember { mutableIntStateOf(0) }
    var vaksinToPostpone by remember { mutableStateOf<com.example.sikumbangmadu_kader.data.remote.model.VaksinItemDto?>(null) }
    var postponeReason by remember { mutableStateOf("") }
    var isUpdatingVaksin by remember { mutableStateOf(false) }

    // Ambil data monitoring & jadwal vaksin real-time dari /api/monitoring/{childId}
    LaunchedEffect(childId, vaksinRefreshKey) {
        val monRes = com.example.sikumbangmadu_kader.data.repository.AppRepository.getMonitoringDetail(childId)
        monRes.onSuccess { data ->
            monitoringDetail = data
        }
    }

    val child = remember(childId) {
        DummyDataRepository.childrenList.find { it.id == childId }
            ?: DummyDataRepository.childrenList.firstOrNull()
    }

    var remoteExams by remember { mutableStateOf<List<com.example.sikumbangmadu_kader.data.remote.model.ExaminationItemDto>?>(null) }

    // Ambil data riwayat pemeriksaan real-time dari backend API Laravel
    LaunchedEffect(childId) {
        val result = com.example.sikumbangmadu_kader.data.repository.AppRepository.getExaminations(childId)
        if (result.isSuccess) {
            val list = result.getOrNull() ?: emptyList()
            if (list.isNotEmpty()) {
                remoteExams = list
                list.forEach { examDto ->
                    val examNo = examDto.id?.asString ?: "1"
                    val exists = DummyDataRepository.examinationList.any { it.no == examNo }
                    if (!exists) {
                        val examChildId = examDto.childId?.asString ?: childId
                        val rawDate = examDto.date ?: "01/10/2026"
                        val displayDate = if (rawDate.length >= 10) rawDate.substring(0, 10) else rawDate
                        val localExam = com.example.sikumbangmadu_kader.data.ExaminationDummyModel(
                            no = examNo,
                            childId = examChildId,
                            childName = examDto.childName ?: child?.name ?: "Anak",
                            age = examDto.age ?: child?.age ?: "10 Bulan",
                            date = displayDate,
                            faskes = examDto.faskes ?: "Posyandu Melati",
                            examiner = examDto.examiner ?: "Kader Indah",
                            weightKg = examDto.weightKg ?: "10.0",
                            heightCm = examDto.heightCm ?: "80.0",
                            headCircumferenceCm = examDto.headCircumferenceCm ?: "45.0",
                            armCircumferenceCm = examDto.armCircumferenceCm ?: "14.0",
                            motorikDuduk = examDto.motorikDuduk,
                            motorikMerangkak = examDto.motorikMerangkak,
                            motorikBerdiri = examDto.motorikBerdiri,
                            bahasaKata1 = examDto.bahasaKata1,
                            bahasaRespons = examDto.bahasaRespons,
                            sosialSenyum = examDto.sosialSenyum,
                            sosialCilukba = examDto.sosialCilukba,
                            monitoringResult = examDto.monitoringResult ?: "Lengkap",
                            notes = examDto.notes ?: "Pemeriksaan rutin posyandu",
                            statusGiziKms = examDto.statusGiziKms ?: "Normal",
                            recommendation = examDto.recommendation ?: "Lanjutkan stimulasi dan gizi seimbang",
                            immunization = examDto.immunization ?: "Lengkap",
                            vitamins = examDto.vitamins ?: "Vitamin A",
                            badgeStatus = examDto.badgeStatus ?: examDto.statusGiziKms ?: "Normal"
                        )
                        DummyDataRepository.examinationList.add(localExam)
                    }
                }
            }
        }
    }

    val childExams = remember(childId, DummyDataRepository.examinationList.size, remoteExams) {
        val exams = DummyDataRepository.examinationList
            .filter {
                it.childId == childId || (child != null && it.childName.equals(child.name, ignoreCase = true))
            }
            .sortedWith(
                compareByDescending<com.example.sikumbangmadu_kader.data.ExaminationDummyModel> { it.date }
                    .thenByDescending { it.no.toIntOrNull() ?: 0 }
            )
        exams.map { exam ->
            val isWarning = exam.badgeStatus == "Risiko" || exam.badgeStatus == "Peringatan"
            val (badgeText, badgeColor, badgeBgColor) = when (exam.badgeStatus) {
                "Risiko" -> Triple("Risiko", BadgeRiskText, BadgeRiskBg)
                "Peringatan" -> Triple("Peringatan", BadgeWarningText, BadgeRiskBg)
                else -> Triple("Normal", BadgeGreenText, BadgeGreenBg)
            }
            TimelineExamData(
                id = exam.no,
                title = "Pemeriksaan Usia ${exam.age}",
                dateLocation = "${exam.date} • ${exam.faskes}",
                tanggal = exam.date,
                faskes = exam.faskes,
                pemeriksa = exam.examiner,
                description = "${exam.childName}: ${exam.notes}",
                weight = if (exam.weightKg.endsWith("kg")) exam.weightKg else "${exam.weightKg} kg",
                height = if (exam.heightCm.endsWith("cm")) exam.heightCm else "${exam.heightCm} cm",
                headCircumference = if (exam.headCircumferenceCm.endsWith("cm")) exam.headCircumferenceCm else "${exam.headCircumferenceCm} cm",
                armCircumference = if (exam.armCircumferenceCm.endsWith("cm")) exam.armCircumferenceCm else "${exam.armCircumferenceCm} cm",
                statusGizi = exam.statusGiziKms,
                rekomendasi = exam.recommendation,
                imunisasi = exam.immunization,
                vitaminDanObat = exam.vitamins,
                badgeText = badgeText,
                badgeColor = badgeColor,
                badgeBgColor = badgeBgColor,
                indicatorType = if (isWarning) TimelineIndicatorType.WARNING else TimelineIndicatorType.NORMAL,
                isWeightWarning = isWarning
            )
        }
    }

    val latestExam = childExams.firstOrNull()
    val latestWeight = latestExam?.weight
        ?: monitoringDetail?.gizi?.bbTerakhir?.let { "$it kg" }
        ?: "-"
    val latestHeight = latestExam?.height
        ?: monitoringDetail?.gizi?.tbTerakhir?.let { "$it cm" }
        ?: "-"

    Scaffold(
        modifier = modifier,
        topBar = {
            HistoryTopBar(onBackClick = onBackClick)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAddExamClick(childId) },
                containerColor = PrimaryGreen,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Tambah Pemeriksaan Baru",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.sikumbangmadu_kader.data.AppPreferences.greenScreenBg())
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 2. Profil Ringkas Anak
            ChildProfileCard(
                child = child,
                latestWeight = latestWeight,
                latestHeight = latestHeight
            )

            // 3. Grafik Pertumbuhan (Custom Canvas Chart)
            GrowthChartCard()

            // 3b. Status & Input Vaksinasi / Imunisasi Anak (Sinkron langsung ke Web Bidan)
            ChildVaccinationCard(
                vaksinSection = monitoringDetail?.vaksin,
                isSubmitting = isUpdatingVaksin,
                onMarkGiven = { vaksinItem ->
                    val parsedId = childId.toIntOrNull()
                    if (parsedId == null) {
                        Toast.makeText(context, "ID Anak tidak valid", Toast.LENGTH_SHORT).show()
                    } else if (!isUpdatingVaksin) {
                        isUpdatingVaksin = true
                        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                            .format(java.util.Date())
                        coroutineScope.launch {
                            val res = com.example.sikumbangmadu_kader.data.repository.AppRepository.catatImunisasi(
                                anakId = parsedId,
                                vaksinId = vaksinItem.vaksinId,
                                tanggalPemberian = today
                            )
                            isUpdatingVaksin = false
                            res.onSuccess { msg ->
                                Toast.makeText(context, "${vaksinItem.nama}: $msg", Toast.LENGTH_SHORT).show()
                                vaksinRefreshKey++
                            }.onFailure { err ->
                                Toast.makeText(context, err.localizedMessage ?: "Gagal mencatat vaksin", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                },
                onRequestPostpone = { vaksinItem ->
                    postponeReason = ""
                    vaksinToPostpone = vaksinItem
                }
            )

            // 4. Timeline Pemeriksaan
            TimelineSection(
                exams = childExams,
                onExamClick = { exam ->
                    selectedExam = exam
                }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }

        // Dialog Alasan Penundaan Vaksin
        vaksinToPostpone?.let { vItem ->
            AlertDialog(
                onDismissRequest = { vaksinToPostpone = null },
                title = {
                    Text(
                        text = "Tunda Vaksin ${vItem.nama ?: ""}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = DarkText
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Masukkan alasan penundaan vaksin (minimal 3 karakter, misal: Anak sedang demam).",
                            fontSize = 12.sp,
                            color = SoftGrayText
                        )
                        OutlinedTextField(
                            value = postponeReason,
                            onValueChange = { postponeReason = it },
                            placeholder = { Text("Contoh: Anak sedang demam / flu", fontSize = 13.sp) },
                            singleLine = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !isUpdatingVaksin,
                        onClick = {
                            val reason = postponeReason.trim()
                            val parsedId = childId.toIntOrNull()
                            if (reason.length < 3) {
                                Toast.makeText(context, "Alasan penundaan minimal 3 karakter", Toast.LENGTH_SHORT).show()
                                return@TextButton
                            }
                            if (parsedId != null) {
                                isUpdatingVaksin = true
                                coroutineScope.launch {
                                    val res = com.example.sikumbangmadu_kader.data.repository.AppRepository.tundaImunisasi(
                                        anakId = parsedId,
                                        vaksinId = vItem.vaksinId,
                                        alasan = reason
                                    )
                                    isUpdatingVaksin = false
                                    vaksinToPostpone = null
                                    res.onSuccess { msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        vaksinRefreshKey++
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.localizedMessage ?: "Gagal menunda vaksin", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        }
                    ) {
                        Text("Simpan Penundaan", fontWeight = FontWeight.Bold, color = BadgeWarningText)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { vaksinToPostpone = null }) {
                        Text("Batal", color = SoftGrayText)
                    }
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(20.dp)
            )
        }

        // Modal Bottom Sheet untuk Detail Pemeriksaan
        if (selectedExam != null) {
            ModalBottomSheet(
                onDismissRequest = { selectedExam = null },
                sheetState = sheetState,
                containerColor = Color.White,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                ExamDetailBottomSheet(
                    exam = selectedExam!!,
                    onClose = { selectedExam = null }
                )
            }
        }
    }
}

// ----------------------------------------------------
// 1. TopBar (HistoryTopBar)
// ----------------------------------------------------
@Composable
fun HistoryTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SiKumbangTopBar(
        title = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Riwayat Pemeriksaan", "Examination History"),
        modifier = modifier,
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

// ----------------------------------------------------
// 2. Profil Ringkas Anak (ChildProfileCard)
// ----------------------------------------------------
@Composable
fun ChildProfileCard(
    child: com.example.sikumbangmadu_kader.data.ChildDummyModel?,
    latestWeight: String = "12.5 kg",
    latestHeight: String = "88 cm",
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Foto Profil Lingkaran
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(PrimaryGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Face,
                    contentDescription = "Foto Anak",
                    tint = PrimaryGreen,
                    modifier = Modifier.size(42.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Nama Anak
            Text(
                text = child?.name ?: "Data Anak",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Pill Umur, Jenis Kelamin & Status Gizi
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BadgeGreenBg
                ) {
                    Text(
                        text = child?.age ?: "2 Tahun",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadgeGreenText
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BadgeBlueBg
                ) {
                    Text(
                        text = child?.gender ?: "Laki-laki",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadgeBlueText
                    )
                }

                val status = child?.statusGizi ?: "Normal"
                val (stColor, stBg) = when (status) {
                    "Risiko" -> Pair(BadgeRiskText, BadgeRiskBg)
                    "Peringatan" -> Pair(BadgeWarningText, Color(0xFFFEF3C7))
                    else -> Pair(BadgeGreenText, BadgeGreenBg)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = stBg
                ) {
                    Text(
                        text = status,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = stColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Info Orang Tua & Posyandu
            Text(
                text = "Ortu: ${child?.parentName ?: "-"} (${child?.parentPhone ?: "-"})",
                fontSize = 12.sp,
                color = SoftGrayText
            )
            Text(
                text = "${child?.posyanduName ?: "Posyandu Melati"} • RT ${child?.rt ?: "01"} / RW ${child?.rw ?: "01"}",
                fontSize = 11.sp,
                color = SoftGrayText
            )

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalDivider(
                color = Color(0xFFF1F5F9),
                thickness = 1.dp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Berat Terakhir & Tinggi Terakhir
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = "Berat Terakhir",
                        fontSize = 12.sp,
                        color = SoftGrayText
                    )
                    Text(
                        text = latestWeight,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Tinggi Terakhir",
                        fontSize = 12.sp,
                        color = SoftGrayText
                    )
                    Text(
                        text = latestHeight,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// 3. Grafik Pertumbuhan (GrowthChartCard with Canvas)
// ----------------------------------------------------
@Composable
fun GrowthChartCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header & Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Grafik Pertumbuhan",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )

                // Legend Status
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(PrimaryGreen)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Berat", fontSize = 11.sp, color = SoftGrayText)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(BadgeBlueBg)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rentang Normal", fontSize = 11.sp, color = SoftGrayText)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Custom Canvas Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Data Points (X: 12bln -> 24bln, Y: Nilai)
                    val points = listOf(
                        Offset(0.05f * w, 0.75f * h),
                        Offset(0.27f * w, 0.65f * h),
                        Offset(0.50f * w, 0.55f * h),
                        Offset(0.73f * w, 0.40f * h),
                        Offset(0.95f * w, 0.25f * h)
                    )

                    // 1. Shaded Normal Range Polygon Path (Latar Belakang Biru Muda)
                    val normalAreaPath = Path().apply {
                        moveTo(0.05f * w, 0.90f * h)
                        lineTo(0.27f * w, 0.82f * h)
                        lineTo(0.50f * w, 0.70f * h)
                        lineTo(0.73f * w, 0.55f * h)
                        lineTo(0.95f * w, 0.40f * h)
                        lineTo(0.95f * w, 0.15f * h)
                        lineTo(0.73f * w, 0.25f * h)
                        lineTo(0.50f * w, 0.35f * h)
                        lineTo(0.27f * w, 0.48f * h)
                        lineTo(0.05f * w, 0.60f * h)
                        close()
                    }
                    drawPath(path = normalAreaPath, color = Color(0xFFE0F2FE))

                    // 2. Garis Tren Hijau
                    val linePath = Path().apply {
                        moveTo(points[0].x, points[0].y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                    drawPath(
                        path = linePath,
                        color = PrimaryGreen,
                        style = Stroke(width = 3.dp.toPx())
                    )

                    // 3. Titik-titik Lingkaran di setiap bulan
                    points.forEach { point ->
                        drawCircle(
                            color = Color.White,
                            radius = 6.dp.toPx(),
                            center = point
                        )
                        drawCircle(
                            color = PrimaryGreen,
                            radius = 4.dp.toPx(),
                            center = point
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // X-Axis Labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val months = listOf("12bln", "15bln", "18bln", "21bln", "24bln")
                months.forEach { m ->
                    Text(
                        text = m,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = SoftGrayText
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// 4. Data Class & Timeline Pemeriksaan (TimelineSection)
// ----------------------------------------------------
enum class TimelineIndicatorType { NORMAL, WARNING }

data class TimelineExamData(
    val id: String,
    val title: String,
    val dateLocation: String,
    val tanggal: String,
    val faskes: String,
    val pemeriksa: String,
    val description: String,
    val weight: String,
    val height: String,
    val headCircumference: String,
    val armCircumference: String,
    val statusGizi: String,
    val rekomendasi: String,
    val imunisasi: String,
    val vitaminDanObat: String,
    val badgeText: String,
    val badgeColor: Color,
    val badgeBgColor: Color,
    val indicatorType: TimelineIndicatorType,
    val isWeightWarning: Boolean
)

val dummyExamList = DummyDataRepository.examinationList.map { exam ->
    val isWarning = exam.badgeStatus == "Risiko" || exam.badgeStatus == "Peringatan"
    val (badgeText, badgeColor, badgeBgColor) = when (exam.badgeStatus) {
        "Risiko" -> Triple("Risiko", BadgeRiskText, BadgeRiskBg)
        "Peringatan" -> Triple("Peringatan", BadgeWarningText, BadgeRiskBg)
        else -> Triple("Normal", BadgeGreenText, BadgeGreenBg)
    }
    TimelineExamData(
        id = exam.no,
        title = "Pemeriksaan Usia ${exam.age}",
        dateLocation = "${exam.date} • ${exam.faskes}",
        tanggal = exam.date,
        faskes = exam.faskes,
        pemeriksa = exam.examiner,
        description = "${exam.childName}: ${exam.notes}",
        weight = "${exam.weightKg} kg",
        height = "${exam.heightCm} cm",
        headCircumference = "${exam.headCircumferenceCm} cm",
        armCircumference = "${exam.armCircumferenceCm} cm",
        statusGizi = exam.statusGiziKms,
        rekomendasi = exam.recommendation,
        imunisasi = exam.immunization,
        vitaminDanObat = exam.vitamins,
        badgeText = badgeText,
        badgeColor = badgeColor,
        badgeBgColor = badgeBgColor,
        indicatorType = if (isWarning) TimelineIndicatorType.WARNING else TimelineIndicatorType.NORMAL,
        isWeightWarning = isWarning
    )
}

@Composable
fun TimelineSection(
    exams: List<TimelineExamData> = dummyExamList,
    onExamClick: (TimelineExamData) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Header Timeline
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = "Riwayat",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "Timeline Pemeriksaan (${exams.size})",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        if (exams.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Text(
                    text = "Belum ada riwayat pemeriksaan untuk anak ini.",
                    fontSize = 13.sp,
                    color = SoftGrayText,
                    modifier = Modifier.padding(20.dp),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            exams.forEachIndexed { index, exam ->
                TimelineItem(
                    exam = exam,
                    isFirst = index == 0,
                    isLast = index == exams.lastIndex,
                    onClick = { onExamClick(exam) }
                )
            }
        }
    }
}

@Composable
fun TimelineItem(
    exam: TimelineExamData,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Kolom Garis Vertikal & Indikator
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(32.dp)
        ) {
            // Indikator Lingkaran
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (exam.indicatorType == TimelineIndicatorType.NORMAL) PrimaryGreen else BadgeWarningText
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (exam.indicatorType == TimelineIndicatorType.WARNING) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Peringatan",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }

            // Garis Penghubung Vertikal
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(PrimaryGreen.copy(alpha = 0.25f))
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Card Detail Pemeriksaan
        Card(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 16.dp)
                .clickable { onClick() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Title & Badge Status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = exam.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = exam.badgeBgColor
                    ) {
                        Text(
                            text = exam.badgeText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = exam.badgeColor
                        )
                    }
                }

                // Tanggal & Lokasi
                Text(
                    text = exam.dateLocation,
                    fontSize = 11.sp,
                    color = SoftGrayText,
                    modifier = Modifier.padding(top = 4.dp)
                )

                // Deskripsi Observasi
                Text(
                    text = exam.description,
                    fontSize = 12.sp,
                    color = DarkText.copy(alpha = 0.85f),
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Info Berat & Tinggi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Berat: ", fontSize = 12.sp, color = SoftGrayText)
                        Text(
                            text = exam.weight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (exam.isWeightWarning) BadgeRiskText else DarkText
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tinggi: ", fontSize = 12.sp, color = SoftGrayText)
                        Text(
                            text = exam.height,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                    }
                }

                // Divider dan Tombol Lihat Detail
                HorizontalDivider(
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                    color = Color(0xFFF1F5F9)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lihat rincian lengkap",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryGreen
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Rincian",
                        tint = PrimaryGreen,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// 5. Modal Bottom Sheet Detail Pemeriksaan
// ----------------------------------------------------
@Composable
fun ExamDetailBottomSheet(
    exam: TimelineExamData,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Modal
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDCFCE7)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MedicalServices,
                        contentDescription = "Pemeriksaan",
                        tint = Color(0xFF0D6840),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column {
                    Text(
                        text = exam.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = exam.dateLocation,
                        fontSize = 12.sp,
                        color = SoftGrayText
                    )
                }
            }

            IconButton(onClick = onClose) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = DarkText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Info Pemeriksa & Status
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFF8FAFC)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Tenaga Kesehatan:",
                        fontSize = 11.sp,
                        color = SoftGrayText
                    )
                    Text(
                        text = exam.pemeriksa,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DarkText
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = exam.badgeBgColor
                ) {
                    Text(
                        text = exam.badgeText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = exam.badgeColor
                    )
                }
            }
        }

        // Grid Pengukuran Fisik (Berat, Tinggi, Lingkar Kepala, LiLA)
        Text(
            text = "Hasil Pengukuran Fisik",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MeasurementCard(
                title = "Berat Badan",
                value = exam.weight,
                note = if (exam.isWeightWarning) "Perlu Perhatian" else "Normal",
                noteColor = if (exam.isWeightWarning) BadgeRiskText else PrimaryGreen,
                modifier = Modifier.weight(1f)
            )
            MeasurementCard(
                title = "Tinggi / Panjang",
                value = exam.height,
                note = "Sesuai Usia",
                noteColor = PrimaryGreen,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MeasurementCard(
                title = "Lingkar Kepala",
                value = exam.headCircumference,
                note = "Normal",
                noteColor = PrimaryGreen,
                modifier = Modifier.weight(1f)
            )
            MeasurementCard(
                title = "Lingkar Lengan (LiLA)",
                value = exam.armCircumference,
                note = if (exam.isWeightWarning) "Waspada Gizi" else "Gizi Baik",
                noteColor = if (exam.isWeightWarning) BadgeWarningText else PrimaryGreen,
                modifier = Modifier.weight(1f)
            )
        }

        // Status Pertumbuhan KMS
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Status Pertumbuhan KMS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SoftGrayText
                )
                Text(
                    text = exam.statusGizi,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (exam.isWeightWarning) BadgeRiskText else Color(0xFF144D36)
                )
                Text(
                    text = exam.description,
                    fontSize = 12.sp,
                    color = DarkText,
                    lineHeight = 16.sp
                )
            }
        }

        // Imunisasi & Suplemen
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Imunisasi",
                        tint = PrimaryGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Imunisasi & Suplemen",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "• Vaksin: ${exam.imunisasi}",
                        fontSize = 12.sp,
                        color = DarkText
                    )
                    Text(
                        text = "• Suplemen/Obat: ${exam.vitaminDanObat}",
                        fontSize = 12.sp,
                        color = DarkText
                    )
                }
            }
        }

        // Rekomendasi Kader / Dokter
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE6F4EA)),
            border = BorderStroke(1.dp, Color(0xFF86EFAC))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Arahan & Tindak Lanjut",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF144D36)
                )
                Text(
                    text = exam.rekomendasi,
                    fontSize = 12.sp,
                    color = Color(0xFF166534),
                    lineHeight = 17.sp
                )
            }
        }

        // Tombol Tutup
        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
        ) {
            Text(
                text = "Tutup Rincian",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun MeasurementCard(
    title: String,
    value: String,
    note: String,
    noteColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                color = SoftGrayText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = note,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = noteColor
            )
        }
    }
}

// ----------------------------------------------------
// 3b. Kartu Status & Input Vaksinasi (Imunisasi) Anak
// ----------------------------------------------------
@Composable
fun ChildVaccinationCard(
    vaksinSection: com.example.sikumbangmadu_kader.data.remote.model.MonitoringVaksinSectionDto?,
    isSubmitting: Boolean = false,
    onMarkGiven: (com.example.sikumbangmadu_kader.data.remote.model.VaksinItemDto) -> Unit,
    onRequestPostpone: (com.example.sikumbangmadu_kader.data.remote.model.VaksinItemDto) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Wajib, 1 = Anjuran
    var expandedList by remember { mutableStateOf(false) }

    val ringkasan = vaksinSection?.ringkasan
    val wajibList = vaksinSection?.jadwalWajib.orEmpty()
    val anjuranList = vaksinSection?.jadwalAnjuran.orEmpty()
    val currentList = if (selectedTab == 0) wajibList else anjuranList
    val displayedList = if (expandedList) currentList else currentList.take(5)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(BadgeGreenBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MedicalServices,
                            contentDescription = "Vaksinasi",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Imunisasi & Vaksinasi",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                        Text(
                            text = if (ringkasan != null) {
                                "${ringkasan.wajibSudah}/${ringkasan.totalWajib} Wajib • ${ringkasan.persenUsia}% Sesuai Usia"
                            } else {
                                "Memuat jadwal vaksin dari server..."
                            },
                            fontSize = 11.sp,
                            color = SoftGrayText
                        )
                    }
                }

                if (ringkasan != null) {
                    val hasAlert = ringkasan.wajibTerlewat > 0 || ringkasan.wajibDitunda > 0
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (hasAlert) BadgeRiskBg else BadgeGreenBg
                    ) {
                        Text(
                            text = when {
                                ringkasan.wajibTerlewat > 0 -> "${ringkasan.wajibTerlewat} Terlewat"
                                ringkasan.wajibDitunda > 0 -> "${ringkasan.wajibDitunda} Ditunda"
                                else -> "Lengkap"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasAlert) BadgeRiskText else BadgeGreenText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Tab Wajib vs Anjuran
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedTab == 0) PrimaryGreen else Color(0xFFF1F5F9),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedTab = 0 }
                ) {
                    Text(
                        text = "Vaksin Wajib (${wajibList.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedTab == 0) Color.White else SoftGrayText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedTab == 1) PrimaryGreen else Color(0xFFF1F5F9),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedTab = 1 }
                ) {
                    Text(
                        text = "Anjuran (${anjuranList.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedTab == 1) Color.White else SoftGrayText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }

            if (currentList.isEmpty()) {
                Text(
                    text = "Data jadwal vaksin belum tersedia. Pastikan server Laravel aktif.",
                    fontSize = 12.sp,
                    color = SoftGrayText
                )
            } else {
                displayedList.forEach { item ->
                    val status = item.status?.lowercase() ?: "belum_waktunya"
                    val isSudah = status == "sudah"
                    val (badgeBg, badgeTxt) = when (status) {
                        "sudah" -> Pair(BadgeGreenBg, BadgeGreenText)
                        "terlewat" -> Pair(BadgeRiskBg, BadgeRiskText)
                        "segera", "ditunda" -> Pair(Color(0xFFFEF3C7), BadgeWarningText)
                        else -> Pair(Color(0xFFF1F5F9), SoftGrayText)
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.nama ?: "Vaksin",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkText
                                    )
                                    Text(
                                        text = "Usia ideal: ${item.usiaIdealBulan} bulan",
                                        fontSize = 11.sp,
                                        color = SoftGrayText
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeBg
                                ) {
                                    Text(
                                        text = item.statusLabel ?: status,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeTxt,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (isSudah && !item.tanggalPemberian.isNullOrBlank()) {
                                Text(
                                    text = "Diberikan: ${item.tanggalPemberian} • Oleh: ${item.petugas ?: "Petugas"}",
                                    fontSize = 11.sp,
                                    color = BadgeGreenText
                                )
                            } else if (status == "ditunda" && !item.alasan.isNullOrBlank()) {
                                Text(
                                    text = "Alasan ditunda: ${item.alasan}",
                                    fontSize = 11.sp,
                                    color = BadgeWarningText
                                )
                            }

                            if (!isSudah) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        enabled = !isSubmitting,
                                        onClick = { onMarkGiven(item) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = "Catat Sudah",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    OutlinedButton(
                                        enabled = !isSubmitting,
                                        onClick = { onRequestPostpone(item) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, BadgeWarningText),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = "Tunda",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BadgeWarningText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (currentList.size > 5) {
                    TextButton(
                        onClick = { expandedList = !expandedList },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (expandedList) "Tampilkan Lebih Sedikit" else "Lihat Semua (${currentList.size} Vaksin)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryGreen
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ChildHistoryScreenPreview() {
    SiKumbangMadu_KaderTheme {
        ChildHistoryScreen()
    }
}
