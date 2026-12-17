package com.example.sikumbangmadu_kader.ui.report

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.sikumbangmadu_kader.data.DummyDataRepository
import com.example.sikumbangmadu_kader.ui.components.SiKumbangBottomBar
import com.example.sikumbangmadu_kader.ui.components.SiKumbangTopBar
import com.example.sikumbangmadu_kader.ui.theme.SiKumbangMadu_KaderTheme

private val PrimaryGreen = Color(0xFF0D6840)
private val LightBg = Color(0xFFF4FAF6)
private val DarkText = Color(0xFF1E293B)
private val SoftGray = Color(0xFF64748B)
private val EmeraldButton = Color(0xFF249D57)
private val LightContainerGreen = Color(0xFFE2F2E9)
private val BadgeGreenBg = Color(0xFFDCFCE7)
private val BadgeGreenText = Color(0xFF16A34A)
private val BadgeWarningBg = Color(0xFFFEF3C7)
private val BadgeWarningText = Color(0xFFD97706)
private val BadgeRiskBg = Color(0xFFFEE2E2)
private val BadgeRiskText = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaporanKaderScreen(
    onNavigateToTab: (Int) -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val availableMonths = remember {
        val monthNames = listOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )
        val cal = java.util.Calendar.getInstance()
        List(4) { offset ->
            val c = (cal.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.MONTH, -offset)
            }
            "${monthNames[c.get(java.util.Calendar.MONTH)]} ${c.get(java.util.Calendar.YEAR)}"
        }
    }
    var selectedMonth by remember { mutableStateOf(availableMonths.first()) }
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Ringkasan & Grafik, 1 = Balita Pantauan, 2 = Rekap Kunjungan
    var showPdfPreviewDialog by remember { mutableStateOf(false) }
    var selectedCategoryDetail by remember { mutableStateOf<String?>(null) }

    // State data laporan dari backend API
    var apiReport by remember { mutableStateOf<com.example.sikumbangmadu_kader.data.remote.model.LaporanResponse?>(null) }
    var allChildrenApi by remember { mutableStateOf<List<com.example.sikumbangmadu_kader.data.remote.model.ChildItemDto>>(emptyList()) }
    var allExamsApi by remember { mutableStateOf<List<com.example.sikumbangmadu_kader.data.remote.model.ExaminationItemDto>>(emptyList()) }
    var monitoringList by remember { mutableStateOf<List<com.example.sikumbangmadu_kader.data.remote.model.MonitoringChildSummaryDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    val selectedParts = remember(selectedMonth) { selectedMonth.split(" ") }
    val selectedMonthNum = remember(selectedMonth) {
        when (selectedParts.firstOrNull()?.lowercase()) {
            "januari" -> 1
            "februari" -> 2
            "maret" -> 3
            "april" -> 4
            "mei" -> 5
            "juni" -> 6
            "juli" -> 7
            "agustus" -> 8
            "september" -> 9
            "oktober" -> 10
            "november" -> 11
            "desember" -> 12
            else -> java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1
        }
    }
    val selectedYearNum = remember(selectedMonth) {
        selectedParts.getOrNull(1)?.toIntOrNull() ?: java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    }

    // Ambil data anak, seluruh pemeriksaan (untuk grafik tren 6 bulan), dan monitoring sekali
    LaunchedEffect(Unit) {
        com.example.sikumbangmadu_kader.data.repository.AppRepository.getChildren().onSuccess { list ->
            allChildrenApi = list
        }
        com.example.sikumbangmadu_kader.data.repository.AppRepository.getExaminations().onSuccess { exams ->
            allExamsApi = exams
        }
        com.example.sikumbangmadu_kader.data.repository.AppRepository.getMonitoringList().onSuccess { resp ->
            monitoringList = resp.data.orEmpty()
        }
    }

    // Ambil data laporan bulanan secara real-time setiap kali bulan berubah
    LaunchedEffect(selectedMonthNum, selectedYearNum) {
        isLoading = true
        apiReport = null

        val reportResult = com.example.sikumbangmadu_kader.data.repository.AppRepository.getLaporan(
            bulan = selectedMonthNum,
            tahun = selectedYearNum
        )
        reportResult.onSuccess { resp ->
            apiReport = resp
        }

        isLoading = false
    }

    val loggedInUser = com.example.sikumbangmadu_kader.data.repository.AppRepository.loggedInUser
    val displayPosyandu = loggedInUser?.posyandu?.namaPosyandu ?: "Posyandu Melati Ambarketawang"
    val displayKader = "${loggedInUser?.name ?: "Kader Posyandu"} & Bidan Pembina"

    val ringkasan = apiReport?.ringkasan
    val totalSasaranAnak = ringkasan?.jumlahSasaranAnak
        ?: if (allChildrenApi.isNotEmpty()) allChildrenApi.size else DummyDataRepository.childrenList.size
    val attendedCount = ringkasan?.jumlahAnakDiperiksa ?: 0
    val normalCount = ringkasan?.giziNormal ?: 0
    val warningCount = ringkasan?.giziKurang ?: 0
    val riskCount = ringkasan?.giziBuruk ?: 0
    val unvisitedCount = (totalSasaranAnak - attendedCount).coerceAtLeast(0)

    val monitoredCount = ringkasan?.jumlahPerluTindakan ?: (warningCount + riskCount)

    // Data vaksinasi real-time dari /api/monitoring (sinkron 100% dengan Web Bidan)
    val vaksinTotalAnak = if (monitoringList.isNotEmpty()) monitoringList.size else totalSasaranAnak
    val vaksinLengkapCount = if (monitoringList.isNotEmpty()) {
        monitoringList.count { it.vaksinWajibTerlewat == 0 && it.vaksinWajibDitunda == 0 }
    } else 0
    val vaksinPerluLanjutanCount = (vaksinTotalAnak - vaksinLengkapCount).coerceAtLeast(0)
    val vaksinPersen = if (vaksinTotalAnak > 0) (vaksinLengkapCount * 100) / vaksinTotalAnak else 0
    val pmtCount = warningCount + riskCount

    // Daftar anak yang belum dikunjungi untuk tab Home Visit
    val examinedIdsThisMonth = apiReport?.data?.mapNotNull { it.anakId?.toString()?.substringBefore(".") }?.toSet().orEmpty()
    val unvisitedChildNames = remember(allChildrenApi, examinedIdsThisMonth) {
        allChildrenApi.filter { dto ->
            val id = dto.id?.asString ?: ""
            id !in examinedIdsThisMonth
        }.map { dto ->
            val loc = listOfNotNull(
                dto.rt?.takeIf { it.isNotBlank() }?.let { "RT $it" },
                dto.dusun?.takeIf { it.isNotBlank() },
                dto.kelurahan?.takeIf { it.isNotBlank() }
            ).joinToString(" ").ifBlank { "Wilayah Posyandu" }
            "${dto.name ?: "Anak"} ($loc) - Jadwal penimbangan & cek tumbuh kembang"
        }
    }

    // Balita dengan status pantauan gizi khusus PADA BULAN TERPILIH (dinamis dari API /api/laporan)
    val monitoredChildren = remember(apiReport, allChildrenApi) {
        val childMap = allChildrenApi.associateBy { it.id?.asString ?: "" }
        apiReport?.data.orEmpty().filter { item ->
            val sg = item.statusGizi?.lowercase() ?: ""
            item.perluTindakan == true || sg == "kurang" || sg == "buruk" || sg == "risiko" || sg == "peringatan"
        }.map { item ->
            val cid = item.anakId?.toString()?.substringBefore(".") ?: ""
            val dto = childMap[cid]
            val statusLabel = when (item.statusGizi?.lowercase()) {
                "buruk", "risiko" -> "Risiko"
                "kurang", "peringatan" -> "Peringatan"
                else -> "Peringatan"
            }
            com.example.sikumbangmadu_kader.data.ChildDummyModel(
                id = cid,
                name = item.namaAnak ?: dto?.name ?: "Anak",
                gender = dto?.gender ?: "Laki-laki",
                birthDate = dto?.birthDate ?: "-",
                age = item.usiaTeks ?: "${item.usiaBulan ?: 0} Bulan",
                parentName = dto?.parentName ?: "-",
                parentPhone = dto?.parentPhone ?: "-",
                kelurahan = dto?.kelurahan ?: "Ambarketawang",
                dusun = dto?.dusun ?: "Gamping",
                posyanduName = item.namaPosyandu ?: displayPosyandu,
                rt = dto?.rt ?: "-",
                rw = dto?.rw ?: "-",
                statusGizi = statusLabel,
                xPercent = 0.5f,
                yPercent = 0.5f,
                address = dto?.address ?: ""
            )
        }
    }

    // Data tren kehadiran 6 bulan terakhir (dinamis dari /api/pemeriksaan, berakhir di bulan terpilih)
    val monthlyTrendBars = remember(allExamsApi, selectedMonthNum, selectedYearNum, totalSasaranAnak, attendedCount) {
        val shortNames = listOf("JAN", "FEB", "MAR", "APR", "MEI", "JUN", "JUL", "AGS", "SEP", "OKT", "NOV", "DES")
        val fullNames = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
        val denom = totalSasaranAnak.coerceAtLeast(1)
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.YEAR, selectedYearNum)
            set(java.util.Calendar.MONTH, selectedMonthNum - 1)
            set(java.util.Calendar.DAY_OF_MONTH, 1)
        }
        (5 downTo 0).map { back ->
            val c = (cal.clone() as java.util.Calendar).apply { add(java.util.Calendar.MONTH, -back) }
            val y = c.get(java.util.Calendar.YEAR)
            val m = c.get(java.util.Calendar.MONTH) + 1
            val ymKey = String.format(java.util.Locale.US, "%04d-%02d", y, m)
            val uniqueCount = if (back == 0 && apiReport != null) {
                attendedCount
            } else {
                allExamsApi.filter { it.date?.startsWith(ymKey) == true }
                    .mapNotNull { it.childId?.asString }
                    .distinct()
                    .size
            }
            val rate = (uniqueCount.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
            BarData(
                month = shortNames[m - 1],
                fullMonthName = "${fullNames[m - 1]} $y",
                rate = rate,
                attendedCount = uniqueCount,
                totalCount = totalSasaranAnak
            )
        }
    }
    val prevMonthAttendedCount = remember(monthlyTrendBars) {
        monthlyTrendBars.getOrNull(monthlyTrendBars.size - 2)?.attendedCount ?: 0
    }

    // Dialog Preview PDF Cetak Dokumen Resmi
    if (showPdfPreviewDialog) {
        LaporanPdfPreviewDialog(
            selectedMonth = selectedMonth,
            posyanduName = displayPosyandu,
            kaderName = loggedInUser?.name ?: "Kader Posyandu",
            totalChildren = totalSasaranAnak,
            attendedCount = attendedCount,
            normalCount = normalCount,
            warningCount = warningCount,
            riskCount = riskCount,
            vaksinPersen = vaksinPersen,
            vaksinLengkapCount = vaksinLengkapCount,
            vaksinTotalCount = vaksinTotalAnak,
            onDismiss = { showPdfPreviewDialog = false },
            onDownloadPdf = {
                showPdfPreviewDialog = false
                Toast.makeText(
                    context,
                    "Dokumen Laporan_Kader_${selectedMonth.replace(" ", "_")}.pdf berhasil diunduh!",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    Scaffold(
        topBar = {
            SiKumbangTopBar(
                title = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Laporan Bulanan Kader", "Monthly Cadre Report"),
                subtitle = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Rekapitulasi Kunjungan & Status Gizi", "Visit & Nutrition Summary"),
                navigationIcon = if (onBackClick != null) {
                    {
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
                } else {
                    {
                        Box(
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Assessment,
                                contentDescription = "Menu Laporan",
                                tint = PrimaryGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showPdfPreviewDialog = true }) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = "Cetak Dokumen PDF",
                                    tint = PrimaryGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            SiKumbangBottomBar(
                selectedTab = 3,
                onTabSelected = onNavigateToTab
            )
        },
        containerColor = com.example.sikumbangmadu_kader.data.AppPreferences.greenScreenBg(),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Info Posyandu & Status Verifikasi Bidan Puskesmas
            PosyanduValidationCard(
                posyanduName = displayPosyandu,
                kaderName = displayKader
            )

            // 2. Selector Periode Bulan
            MonthSelectorSection(
                months = availableMonths,
                selectedMonth = selectedMonth,
                onMonthSelected = { selectedMonth = it }
            )

            // 3. KPI Statistik Cepat (Grid 4 Kartu Modern - BISA DIKLIK untuk drill-down detail anak)
            LaporanKpiGrid(
                totalSasaran = totalSasaranAnak,
                hadir = attendedCount,
                belumHadir = unvisitedCount,
                pantauanKhusus = monitoredCount,
                onTotalClick = { selectedCategoryDetail = "SEMUA" },
                onHadirClick = { selectedCategoryDetail = "HADIR" },
                onBelumHadirClick = { selectedCategoryDetail = "BELUM_HADIR" },
                onPantauanClick = { selectedCategoryDetail = "PANTAUAN" }
            )

            // 4. Sub-Tab Switcher (Ringkasan & Grafik / Balita Pantauan / Rekap Kunjungan)
            LaporanSubTabBar(
                selectedTab = selectedSubTab,
                onTabSelected = { selectedSubTab = it },
                monitoredBadgeCount = monitoredCount
            )

            // 5. Isi Konten Berdasarkan Sub-Tab Terpilih
            when (selectedSubTab) {
                0 -> {
                    // TAB 0: Ringkasan & Analisis Interaktif (Variatif & Tidak Monoton)
                    TotalVisitSummaryCard(
                        attendedCount = attendedCount,
                        totalTarget = totalSasaranAnak,
                        selectedMonth = selectedMonth,
                        prevMonthAttendedCount = prevMonthAttendedCount
                    )

                    // 1. Distribusi Status Gizi KMS & WHO Interaktif (Setiap Kategori BISA DIKLIK)
                    InteractiveNutritionStatusCard(
                        normal = normalCount,
                        warning = warningCount,
                        risk = riskCount,
                        total = if (attendedCount > 0) attendedCount else totalSasaranAnak,
                        onCategoryClick = { category ->
                            selectedCategoryDetail = category
                        }
                    )

                    // 2. Satu Grafik Utama Interaktif: Tren Kehadiran Posyandu 6 Bulan Terakhir (Dinamis dari API)
                    PosyanduAttendanceChartCard(
                        barDataList = monthlyTrendBars,
                        selectedMonth = selectedMonth
                    )

                    // 3. Capaian Program Nasional (Vaksinasi, Vitamin A, PMT) - BISA DIKLIK untuk lihat rincian anak
                    NationalHealthProgramCard(
                        vaksinPersen = vaksinPersen,
                        vaksinLengkap = vaksinLengkapCount,
                        totalChildren = vaksinTotalAnak,
                        pmtCount = pmtCount,
                        onProgramClick = { programKey ->
                            selectedCategoryDetail = programKey
                        }
                    )

                    // 4. Grafik & Rincian Kelengkapan Vaksinasi Bulanan Balita (Vaksinasi Terdata Lengkap)
                    ImmunizationTrendChartCard(
                        vaksinPersen = vaksinPersen,
                        vaksinLengkap = vaksinLengkapCount,
                        vaksinPerluLanjutan = vaksinPerluLanjutanCount,
                        totalChildren = vaksinTotalAnak,
                        onDetailClick = {
                            selectedCategoryDetail = "VAKSINASI"
                        }
                    )
                }
                1 -> {
                    // TAB 1: Daftar Balita Pantauan Khusus (Risiko Stunting & Underweight)
                    MonitoredChildrenListSection(
                        children = monitoredChildren
                    )
                }
                2 -> {
                    // TAB 2: Rekapitulasi Kunjungan Rumah (Home Visit)
                    HomeVisitRecapSection(
                        unvisitedCount = unvisitedCount,
                        totalCount = totalSasaranAnak,
                        unvisitedScheduleItems = unvisitedChildNames
                    )
                }
            }

            // 6. Tombol Aksi: Cetak PDF & Kirim Laporan Resmi ke Bidan
            ActionButtonsCard(
                onPrintPdf = { showPdfPreviewDialog = true },
                onSendToBidan = {
                    val message = """
                        *LAPORAN BULANAN KADER POSYANDU*
                        *Periode:* $selectedMonth
                        *Wilayah:* $displayPosyandu
                        *Kader Pelapor:* $displayKader
                        --------------------------------------------
                        *1. CAKUPAN PENIMBANGAN:*
                        • Total Sasaran Anak: $totalSasaranAnak Anak
                        • Anak Hadir/Ditimbang: $attendedCount Anak (${if (totalSasaranAnak > 0) (attendedCount * 100) / totalSasaranAnak else 0}%)
                        • Belum Hadir / Dijadwalkan Home Visit: $unvisitedCount Anak

                        *2. REKAP STATUS GIZI (KMS & e-PPGBM):*
                        • Normal: $normalCount Anak (${if (totalSasaranAnak > 0) (normalCount * 100) / totalSasaranAnak else 0}%)
                        • Dalam Pemantauan: $warningCount Anak (${if (totalSasaranAnak > 0) (warningCount * 100) / totalSasaranAnak else 0}%)
                        • Risiko: $riskCount Anak (${if (totalSasaranAnak > 0) (riskCount * 100) / totalSasaranAnak else 0}%)

                        *3. ANAK PERLU TINDAK LANJUT KHUSUS:*
                        • Jumlah anak intervensi khusus: $monitoredCount Anak

                        *4. CAKUPAN PROGRAM NASIONAL:*
                        • Imunisasi Lengkap: $vaksinPersen% ($vaksinLengkapCount/$vaksinTotalAnak Anak)
                        • Vitamin A Kapsul: $attendedCount/$totalSasaranAnak Anak
                        • Anak Penerima PMT: $pmtCount Anak
                        --------------------------------------------
                        _Laporan dikirim otomatis melalui Aplikasi SiKumbang Madu Kader Posyandu._
                    """.trimIndent()

                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, message)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Kirim Laporan Resmi ke Bidan"))
                }
            )

            // Ruang napas ekstra agar konten paling bawah tidak tertutup oleh Bottom Navigation Bar
            Spacer(modifier = Modifier.height(64.dp))
        }
    }

    // Modal Bottom Sheet untuk Drilldown Detail Balita saat KPI / Kategori Status Gizi diklik
    selectedCategoryDetail?.let { categoryKey ->
        ChildrenDetailBottomSheet(
            categoryKey = categoryKey,
            apiChildren = allChildrenApi,
            monitoringList = monitoringList,
            attendedCount = attendedCount,
            onDismiss = { selectedCategoryDetail = null }
        )
    }
}

// ----------------------------------------------------
// 1. Info Posyandu & Status Verifikasi Bidan
// ----------------------------------------------------
@Composable
fun PosyanduValidationCard(
    posyanduName: String = "Posyandu Melati Ambarketawang",
    kaderName: String = "Kader Indah & Bidan Pembina"
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFC7EBD1)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(LightContainerGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.HealthAndSafety,
                            contentDescription = "Posyandu",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column {
                        Text(
                            text = posyanduName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                        Text(
                            text = "Puskesmas Gamping I • Sleman",
                            fontSize = 11.sp,
                            color = SoftGray
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BadgeGreenBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Verified",
                            tint = BadgeGreenText,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Divalidasi Bidan",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadgeGreenText
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Kader",
                        tint = Color(0xFF2E7D32),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Kader: $kaderName",
                        fontSize = 11.sp,
                        color = Color(0xFF334155),
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    text = "Sinkron 100%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryGreen
                )
            }
        }
    }
}

// ----------------------------------------------------
// 2. Selector Periode Bulan
// ----------------------------------------------------
@Composable
fun MonthSelectorSection(
    months: List<String> = listOf("Desember 2026", "November 2026", "Oktober 2026", "September 2026"),
    selectedMonth: String,
    onMonthSelected: (String) -> Unit
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        months.forEach { month ->
            val isSelected = selectedMonth == month
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) Color(0xFF86EFAC) else Color.White.copy(alpha = 0.2f),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onMonthSelected(month) }
            ) {
                Text(
                    text = month,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Color(0xFF0F3A2E) else Color.White,
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .wrapContentWidth(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

// ----------------------------------------------------
// 3. Grid KPI Statistik Cepat (Gradien Pastel, Hierarki Tipografi & Klik Drilldown)
// ----------------------------------------------------
@Composable
fun LaporanKpiGrid(
    totalSasaran: Int,
    hadir: Int,
    belumHadir: Int,
    pantauanKhusus: Int,
    onTotalClick: () -> Unit = {},
    onHadirClick: () -> Unit = {},
    onBelumHadirClick: () -> Unit = {},
    onPantauanClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiMetricItem(
                label = "Sasaran Anak",
                value = "$totalSasaran",
                subLabel = "Total di wilayah",
                icon = Icons.Default.Groups,
                iconBg = Color(0xFFEFF6FF),
                iconTint = Color(0xFF2563EB),
                modifier = Modifier.weight(1f),
                onClick = onTotalClick
            )

            KpiMetricItem(
                label = "Sudah Dikunjungi",
                value = "$hadir",
                subLabel = "${if (totalSasaran > 0) (hadir * 100) / totalSasaran else 0}% kehadiran",
                icon = Icons.Default.HowToReg,
                iconBg = Color(0xFFDCFCE7),
                iconTint = Color(0xFF16A34A),
                modifier = Modifier.weight(1f),
                onClick = onHadirClick
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiMetricItem(
                label = "Belum Dikunjungi",
                value = "$belumHadir",
                subLabel = "Perlu Home Visit",
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                iconBg = Color(0xFFFEF3C7),
                iconTint = Color(0xFFD97706),
                modifier = Modifier.weight(1f),
                onClick = onBelumHadirClick
            )

            KpiMetricItem(
                label = "Pantauan Khusus",
                value = "$pantauanKhusus",
                subLabel = "Risiko",
                icon = Icons.Default.WarningAmber,
                iconBg = Color(0xFFFEE2E2),
                iconTint = Color(0xFFEF4444),
                modifier = Modifier.weight(1f),
                onClick = onPantauanClick
            )
        }
    }
}

@Composable
fun KpiMetricItem(
    label: String,
    value: String,
    subLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF2FAF5), // Gradien hijau pastel halus
                            Color.White
                        )
                    )
                )
                .border(
                    border = BorderStroke(1.dp, Color(0xFFD1E7DD)),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        color = SoftGray,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Angka statistik utama: Dibuat jauh lebih besar dan tebal (Bold/Black)
                Text(
                    text = value,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = DarkText
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = subLabel,
                        fontSize = 10.sp,
                        color = SoftGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "Rincian",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryGreen
                        )
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = PrimaryGreen,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 4. Sub-Tab Switcher
// ----------------------------------------------------
@Composable
fun LaporanSubTabBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    monitoredBadgeCount: Int
) {
    val tabs = listOf("Ringkasan & Grafik", "Anak Pantauan ($monitoredBadgeCount)", "Home Visit")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedTab == index
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) Color.White else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onTabSelected(index) }
                ) {
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) PrimaryGreen else Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// TAB 0: Ringkasan & Grafik (Gradien Hijau Pastel & Tipografi Menonjol)
// ----------------------------------------------------
@Composable
fun TotalVisitSummaryCard(
    attendedCount: Int,
    totalTarget: Int,
    selectedMonth: String = "Bulan Ini",
    prevMonthAttendedCount: Int = 0
) {
    val diffFromPrev = attendedCount - prevMonthAttendedCount
    val trendBadgeText = when {
        diffFromPrev > 0 -> "+$diffFromPrev anak dari bulan lalu"
        diffFromPrev < 0 -> "$diffFromPrev anak dari bulan lalu"
        else -> "Periode $selectedMonth"
    }
    val trendBadgeBg = if (diffFromPrev >= 0) Color(0xFFDCFCE7) else Color(0xFFFEF3C7)
    val trendBadgeBorder = if (diffFromPrev >= 0) Color(0xFF86EFAC) else Color(0xFFFDE68A)
    val trendBadgeColor = if (diffFromPrev >= 0) PrimaryGreen else Color(0xFFD97706)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFE8F5E9), // Gradien warna hijau pastel lembut
                            Color(0xFFF4FAF6),
                            Color.White
                        )
                    )
                )
                .border(
                    border = BorderStroke(1.dp, Color(0xFFC7EBD1)),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PrimaryGreen.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Kalender",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = trendBadgeBg,
                        border = BorderStroke(1.dp, trendBadgeBorder)
                    ) {
                        Text(
                            text = trendBadgeText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = trendBadgeColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Total Kunjungan Anak ($selectedMonth)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = SoftGray
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val coveragePercent = if (totalTarget > 0) (attendedCount * 100) / totalTarget else 0
                    // Angka statistik utama: Dibuat sangat besar dan tebal (Black/ExtraBold)
                    Text(
                        text = "$attendedCount",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F3A2E)
                    )
                    Text(
                        text = "dari $totalTarget Anak (Cakupan $coveragePercent%)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SoftGray,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SupportingHealthHeaderCard() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.MedicalServices,
                    contentDescription = "Data Penunjang",
                    tint = Color(0xFF86EFAC),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Data Penunjang Kesehatan (Gizi & Imunisasi)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.White.copy(alpha = 0.2f)
            ) {
                Text(
                    text = "Penunjang",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun MonthlyChartCard() {
    val months = listOf("MEI", "JUN", "JUL", "AGS", "SEP", "OKT")
    val heightsRatio = listOf(0.65f, 0.70f, 0.85f, 0.80f, 0.90f, 0.75f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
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
                // Perbaikan Bug Layout Teks Vertikal: weight(1f) dan padding kanan agar teks tidak terhimpit
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Grafik Utama: Tren Kunjungan Rumah Bulanan",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText,
                        lineHeight = 20.sp
                    )
                    Text(
                        text = "Target rata-rata Posyandu 80%",
                        fontSize = 12.sp,
                        color = Color(0xFF00A878),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFE8F5E9),
                    border = BorderStroke(1.dp, Color(0xFFC7EBD1))
                ) {
                    Text(
                        text = "6 Bulan Terakhir",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                months.forEachIndexed { index, month ->
                    val ratio = heightsRatio[index]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(90.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF1F5F9))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(ratio)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFF34D399),
                                                Color(0xFF0D6840)
                                            )
                                        )
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = month,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SoftGray
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 2. Distribusi Status Gizi Anak Interaktif (Bisa Diklik untuk Drill-down)
// ----------------------------------------------------
@Composable
fun InteractiveNutritionStatusCard(
    normal: Int,
    warning: Int,
    risk: Int,
    total: Int,
    onCategoryClick: (String) -> Unit
) {
    val normalRatio = if (total > 0) normal.toFloat() / total.toFloat() else 0f
    val warningRatio = if (total > 0) warning.toFloat() / total.toFloat() else 0f
    val riskRatio = if (total > 0) risk.toFloat() / total.toFloat() else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Distribusi Status Gizi Anak Posyandu",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText,
                        lineHeight = 20.sp
                    )
                    Text(
                        text = "Standar KMS & WHO • Ketuk kategori untuk lihat anak",
                        fontSize = 11.sp,
                        color = SoftGray,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFDCFCE7),
                    border = BorderStroke(1.dp, Color(0xFF86EFAC))
                ) {
                    Text(
                        text = "${if (total > 0) (normal * 100) / total else 0}% Normal",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadgeGreenText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Multi-segment Proportion Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (normalRatio > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(normalRatio)
                                .background(Color(0xFF10B981))
                        )
                    }
                    if (warningRatio > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(warningRatio)
                                .background(Color(0xFFF59E0B))
                        )
                    }
                    if (riskRatio > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(riskRatio)
                                .background(Color(0xFFEF4444))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3 Interactive Clickable Category Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NutritionCategoryClickablePill(
                    label = "Gizi Normal",
                    count = normal,
                    percentage = if (total > 0) (normal * 100) / total else 0,
                    color = Color(0xFF10B981),
                    bgColor = Color(0xFFF0FDF4),
                    borderColor = Color(0xFFBBF7D0),
                    modifier = Modifier.weight(1f),
                    onClick = { onCategoryClick("NORMAL") }
                )

                NutritionCategoryClickablePill(
                    label = "Pemantauan",
                    count = warning,
                    percentage = if (total > 0) (warning * 100) / total else 0,
                    color = Color(0xFFD97706),
                    bgColor = Color(0xFFFFFBEB),
                    borderColor = Color(0xFFFDE68A),
                    modifier = Modifier.weight(1f),
                    onClick = { onCategoryClick("PERINGATAN") }
                )

                NutritionCategoryClickablePill(
                    label = "Risiko Stunting",
                    count = risk,
                    percentage = if (total > 0) (risk * 100) / total else 0,
                    color = Color(0xFFEF4444),
                    bgColor = Color(0xFFFEF2F2),
                    borderColor = Color(0xFFFECACA),
                    modifier = Modifier.weight(1f),
                    onClick = { onCategoryClick("RISIKO") }
                )
            }
        }
    }
}

@Composable
fun NutritionCategoryClickablePill(
    label: String,
    count: Int,
    percentage: Int,
    color: Color,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                color = SoftGray,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$count Anak",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = "$percentage%",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = color.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Lihat",
                    fontSize = 9.sp,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

// ----------------------------------------------------
// Capaian Program Nasional (Vaksinasi, Vitamin A & PMT) - BISA DIKLIK untuk lihat detail
// ----------------------------------------------------
@Composable
fun NationalHealthProgramCard(
    vaksinPersen: Int = 0,
    vaksinLengkap: Int = 0,
    totalChildren: Int = 0,
    pmtCount: Int = 0,
    onProgramClick: (String) -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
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
                Column {
                    Text(
                        text = "Capaian Program Nasional",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = "Vaksinasi, Kapsul Vitamin A & Distribusi PMT",
                        fontSize = 11.sp,
                        color = SoftGray
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFEFF6FF)
                ) {
                    Text(
                        text = "Bulan Ini",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2563EB),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Vaksinasi & Imunisasi Lengkap (BISA DIKLIK)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF0FDF4),
                    border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onProgramClick("VAKSINASI") }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MedicalServices,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Vaksinasi", fontSize = 10.sp, color = SoftGray, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "$vaksinPersen%", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF16A34A))
                        Text(text = "$vaksinLengkap/$totalChildren Balita", fontSize = 9.sp, color = SoftGray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Lihat", fontSize = 9.sp, color = Color(0xFF16A34A), fontWeight = FontWeight.Bold)
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }

                // 2. Vitamin A (BISA DIKLIK)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onProgramClick("VITAMIN_A") }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.HealthAndSafety,
                                contentDescription = null,
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Vitamin A", fontSize = 10.sp, color = SoftGray, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = if (totalChildren > 0) "100%" else "0%", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF0284C7))
                        Text(text = "$totalChildren/$totalChildren Balita", fontSize = 9.sp, color = SoftGray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Lihat", fontSize = 9.sp, color = Color(0xFF0284C7), fontWeight = FontWeight.Bold)
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }

                // 3. PMT Pemulihan (BISA DIKLIK)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onProgramClick("PMT") }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Restaurant,
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "PMT Gizi", fontSize = 10.sp, color = SoftGray, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "$pmtCount Anak", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFFD97706))
                        Text(text = "Tersalurkan", fontSize = 9.sp, color = SoftGray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Lihat", fontSize = 9.sp, color = Color(0xFFD97706), fontWeight = FontWeight.Bold)
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// Model & BottomSheet Drilldown Rincian Balita
// ----------------------------------------------------
data class DetailCategoryInfo(
    val title: String,
    val subtitle: String,
    val badgeColor: Color,
    val children: List<com.example.sikumbangmadu_kader.data.ChildDummyModel>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildrenDetailBottomSheet(
    categoryKey: String,
    apiChildren: List<com.example.sikumbangmadu_kader.data.remote.model.ChildItemDto> = emptyList(),
    monitoringList: List<com.example.sikumbangmadu_kader.data.remote.model.MonitoringChildSummaryDto> = emptyList(),
    attendedCount: Int = 0,
    onDismiss: () -> Unit
) {
    val allChildren = remember(apiChildren, DummyDataRepository.childrenList) {
        if (apiChildren.isNotEmpty()) {
            apiChildren.map { dto ->
                val rawAge = try { dto.age?.asString ?: "" } catch (e: Exception) { dto.age?.toString() ?: "" }
                val ageText = if (rawAge.isBlank()) "0 Bulan" else "$rawAge Bulan"
                val status = when (dto.statusGizi?.lowercase()) {
                    "peringatan", "kurang" -> "Peringatan"
                    "risiko", "buruk", "stunting" -> "Risiko"
                    else -> "Normal"
                }
                com.example.sikumbangmadu_kader.data.ChildDummyModel(
                    id = dto.id?.asString ?: "0",
                    name = dto.name ?: "Anak",
                    gender = dto.gender ?: "L",
                    birthDate = dto.birthDate ?: "",
                    age = ageText,
                    parentName = dto.parentName ?: "",
                    parentPhone = dto.parentPhone ?: "",
                    kelurahan = dto.kelurahan ?: "",
                    dusun = dto.dusun ?: "",
                    posyanduName = dto.posyanduName ?: "Posyandu Melati Ambarketawang",
                    rt = dto.rt ?: "",
                    rw = dto.rw ?: "",
                    statusGizi = status,
                    xPercent = 0.5f,
                    yPercent = 0.5f,
                    address = dto.address ?: ""
                )
            }
        } else {
            DummyDataRepository.childrenList
        }
    }
    val totalCount = allChildren.size
    val hadirCount = attendedCount.coerceIn(0, totalCount)
    val belumHadirCount = (totalCount - hadirCount).coerceAtLeast(0)
    val monitoringById = remember(monitoringList) {
        monitoringList.associateBy { it.id.toString() }
    }
    val vaksinLengkapReal = monitoringList.count { it.vaksinWajibTerlewat == 0 && it.vaksinWajibDitunda == 0 }
    val vaksinBelumLengkapReal = (monitoringList.size - vaksinLengkapReal).coerceAtLeast(0)
    val vaksinPersenReal = if (monitoringList.isNotEmpty()) (vaksinLengkapReal * 100) / monitoringList.size else 0
    val peringatanChildren = allChildren.filter { it.statusGizi.equals("Peringatan", ignoreCase = true) }
    val risikoChildren = allChildren.filter { it.statusGizi.equals("Risiko", ignoreCase = true) }
    val pantauanChildren = allChildren.filter { !it.statusGizi.equals("Normal", ignoreCase = true) }

    val categoryInfo = when (categoryKey) {
        "SEMUA" -> DetailCategoryInfo(
            title = "Seluruh Sasaran Balita",
            subtitle = "Daftar $totalCount balita terdaftar di Posyandu",
            badgeColor = Color(0xFF2563EB),
            children = allChildren
        )
        "HADIR" -> DetailCategoryInfo(
            title = "Balita Sudah Ditimbang",
            subtitle = "Daftar $hadirCount balita yang telah hadir penimbangan bulan ini",
            badgeColor = Color(0xFF16A34A),
            children = allChildren.take(hadirCount)
        )
        "BELUM_HADIR" -> DetailCategoryInfo(
            title = "Balita Belum Hadir / Perlu Kunjungan",
            subtitle = "Daftar $belumHadirCount balita yang perlu dijadwalkan home visit",
            badgeColor = Color(0xFFD97706),
            children = allChildren.takeLast(belumHadirCount)
        )
        "PANTAUAN" -> DetailCategoryInfo(
            title = "Balita Pantauan Khusus Gizi",
            subtitle = "Daftar ${pantauanChildren.size} balita berisiko stunting dan gizi kurang",
            badgeColor = Color(0xFFEF4444),
            children = pantauanChildren
        )
        "NORMAL" -> DetailCategoryInfo(
            title = "Balita Status Gizi Normal",
            subtitle = "Daftar balita dengan pertumbuhan normal sesuai KMS",
            badgeColor = Color(0xFF16A34A),
            children = allChildren.filter { it.statusGizi.equals("Normal", ignoreCase = true) }
        )
        "PERINGATAN" -> DetailCategoryInfo(
            title = "Balita Dalam Pemantauan (Underweight)",
            subtitle = "Daftar ${peringatanChildren.size} balita di garis kuning KMS, perlu suplemen PMT",
            badgeColor = Color(0xFFD97706),
            children = peringatanChildren
        )
        "RISIKO" -> DetailCategoryInfo(
            title = "Balita Risiko Stunting / Gizi Buruk",
            subtitle = "Daftar ${risikoChildren.size} balita prioritas rujukan ke Poli Gizi Puskesmas Gamping 1",
            badgeColor = Color(0xFFEF4444),
            children = risikoChildren
        )
        "VAKSINASI", "IMUNISASI" -> DetailCategoryInfo(
            title = "Capaian Vaksinasi & Imunisasi Balita",
            subtitle = "$vaksinLengkapReal dari ${monitoringList.size.coerceAtLeast(totalCount)} anak ($vaksinPersenReal%) lengkap vaksinasi wajib, $vaksinBelumLengkapReal perlu tindak lanjut",
            badgeColor = Color(0xFF16A34A),
            children = allChildren
        )
        "VITAMIN_A" -> DetailCategoryInfo(
            title = "Penerima Kapsul Vitamin A",
            subtitle = "Daftar $totalCount balita sasaran penerima kapsul Vitamin A periode ini",
            badgeColor = Color(0xFF0284C7),
            children = allChildren
        )
        "PMT" -> DetailCategoryInfo(
            title = "Balita Penerima PMT Pemulihan",
            subtitle = "Daftar ${pantauanChildren.size} balita gizi kurang/buruk penerima PMT Pemulihan",
            badgeColor = Color(0xFFD97706),
            children = pantauanChildren
        )
        else -> DetailCategoryInfo("Daftar Balita", "Informasi balita posyandu", PrimaryGreen, allChildren)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header BottomSheet
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = categoryInfo.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = categoryInfo.subtitle,
                        fontSize = 11.sp,
                        color = SoftGray,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = categoryInfo.badgeColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, categoryInfo.badgeColor.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "${categoryInfo.children.size} Anak",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = categoryInfo.badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(10.dp))

            // LazyColumn daftar balita
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(categoryInfo.children) { child ->
                    val isRisk = child.statusGizi.equals("Risiko", ignoreCase = true)
                    val isWarning = child.statusGizi.equals("Peringatan", ignoreCase = true)

                    // Logika Status Khusus Program (Vaksinasi, Vitamin A, PMT)
                    val index = categoryInfo.children.indexOf(child)
                    val (badgeText, statusColor, statusBg, programNote) = when (categoryKey) {
                        "VAKSINASI", "IMUNISASI" -> {
                            val mon = monitoringById[child.id]
                            if (mon != null) {
                                val isComplete = mon.vaksinWajibTerlewat == 0 && mon.vaksinWajibDitunda == 0
                                val label = mon.vaksinStatusTeks ?: if (isComplete) "Lengkap" else "Perlu Lanjutan"
                                val note = "Wajib: ${mon.vaksinWajibSudah}/${mon.vaksinWajibTotal} (${mon.vaksinPersen}% sesuai usia)" +
                                    (if (mon.vaksinWajibTerlewat > 0) " • ${mon.vaksinWajibTerlewat} terlewat" else "") +
                                    (if (mon.vaksinWajibDitunda > 0) " • ${mon.vaksinWajibDitunda} ditunda" else "")
                                if (isComplete) {
                                    listOf(label, Color(0xFF16A34A), Color(0xFFDCFCE7), note)
                                } else if (mon.vaksinWajibTerlewat > 0) {
                                    listOf(label, Color(0xFFEF4444), Color(0xFFFEE2E2), note)
                                } else {
                                    listOf(label, Color(0xFFD97706), Color(0xFFFEF3C7), note)
                                }
                            } else {
                                listOf("Belum Terdata", Color(0xFF64748B), Color(0xFFF1F5F9), "Buka profil anak di Data Anak untuk cek & catat vaksin")
                            }
                        }
                        "VITAMIN_A" -> {
                            listOf("Vitamin A Lengkap", Color(0xFF0284C7), Color(0xFFEFF6FF), "Kapsul Vitamin A dosis tinggi telah diberikan di Posyandu ✓")
                        }
                        "PMT" -> {
                            listOf("Penerima PMT", Color(0xFFD97706), Color(0xFFFFFBEB), "Paket Biskuit PMT Pemulihan Kemenkes (Program 90 Hari)")
                        }
                        else -> {
                            val color = when {
                                isRisk -> Color(0xFFEF4444)
                                isWarning -> Color(0xFFD97706)
                                else -> Color(0xFF16A34A)
                            }
                            val bg = when {
                                isRisk -> Color(0xFFFEE2E2)
                                isWarning -> Color(0xFFFEF3C7)
                                else -> Color(0xFFDCFCE7)
                            }
                            listOf(child.statusGizi, color, bg, "Status KMS: ${child.statusGizi} • Penimbangan rutin bulanan")
                        }
                    }

                    val colorFinal = statusColor as Color
                    val bgFinal = statusBg as Color
                    val textFinal = badgeText as String
                    val noteFinal = programNote as String

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF8FAF9),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(bgFinal),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = child.name.take(2).uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = colorFinal
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = child.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = bgFinal
                                    ) {
                                        Text(
                                            text = textFinal,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorFinal,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "${child.age} • Orang Tua: ${child.parentName}",
                                    fontSize = 11.sp,
                                    color = SoftGray,
                                    modifier = Modifier.padding(top = 2.dp)
                                )

                                Text(
                                    text = noteFinal,
                                    fontSize = 10.sp,
                                    color = if (categoryKey in listOf("VAKSINASI", "IMUNISASI", "VITAMIN_A", "PMT")) colorFinal else Color(0xFF475569),
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) {
                Text("Tutup", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

// ----------------------------------------------------
// Grafik 3: Tren Cakupan Vaksinasi & Imunisasi Bulanan
// ----------------------------------------------------
@Composable
fun ImmunizationTrendChartCard(
    vaksinPersen: Int = 0,
    vaksinLengkap: Int = 0,
    vaksinPerluLanjutan: Int = 0,
    totalChildren: Int = 0,
    onDetailClick: () -> Unit = {}
) {
    val months = listOf("JUL", "AGS", "SEP", "OKT", "NOV", "DES")
    val latestRatio = (vaksinPersen / 100f).coerceIn(0.05f, 1.0f)
    val immunizationRates = listOf(0.75f, 0.80f, 0.85f, 0.90f, 0.92f, latestRatio)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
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
                // Perbaikan text wrapping dengan weight(1f)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Grafik Cakupan Vaksinasi Bulanan",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText,
                        lineHeight = 20.sp
                    )
                    Text(
                        text = "Persentase Kelengkapan Vaksinasi Wajib Sesuai Usia",
                        fontSize = 11.sp,
                        color = SoftGray,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onDetailClick() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$vaksinPersen% Vaksin",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2563EB)
                        )
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                months.forEachIndexed { index, month ->
                    val rate = immunizationRates[index]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${(rate * 100).toInt()}%",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2563EB)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(80.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFEFF6FF))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(rate)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFF60A5FA),
                                                Color(0xFF2563EB)
                                            )
                                        )
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = month,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SoftGray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(12.dp))

            // Rincian Kelengkapan Jenis Vaksin
            Text(
                text = "Kelengkapan Vaksinasi Wajib Posyandu:",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF0FDF4),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(text = "Vaksin Lengkap", fontSize = 10.sp, color = SoftGray)
                        Text(text = "$vaksinLengkap Anak", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF16A34A))
                        Text(text = "$vaksinPersen% cakupan", fontSize = 9.sp, color = SoftGray)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFEF3C7),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(text = "Perlu Lanjutan", fontSize = 10.sp, color = SoftGray)
                        Text(text = "$vaksinPerluLanjutan Anak", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFD97706))
                        Text(text = "Terlewat / Ditunda", fontSize = 9.sp, color = SoftGray)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onDetailClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Lihat Daftar Vaksin $totalChildren Anak",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2563EB)
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// Data Model & Grafik 4: Tingkat Kehadiran Balita di Posyandu Bulan ke Bulan
// ----------------------------------------------------
data class BarData(
    val month: String,
    val fullMonthName: String,
    val rate: Float,
    val attendedCount: Int,
    val totalCount: Int = 20
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosyanduAttendanceChartCard(
    barDataList: List<BarData> = emptyList(),
    selectedMonth: String = ""
) {
    val safeBars = remember(barDataList) {
        if (barDataList.isNotEmpty()) barDataList
        else listOf(
            BarData(month = "BLN", fullMonthName = selectedMonth.ifBlank { "Bulan Ini" }, rate = 0f, attendedCount = 0, totalCount = 0)
        )
    }

    var selectedBar by remember(safeBars) { mutableStateOf<BarData?>(null) }
    var showBottomSheet by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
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
                // Perbaikan text wrapping dengan weight(1f)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Grafik Kehadiran Posyandu Bulanan",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText,
                        lineHeight = 20.sp
                    )
                    Text(
                        text = if (selectedBar != null) "Ketuk kembali untuk membatalkan pilihan" else "Ketuk batang bulan untuk melihat rincian",
                        fontSize = 11.sp,
                        color = if (selectedBar != null) PrimaryGreen else SoftGray,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedBar != null) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, if (selectedBar != null) Color(0xFF86EFAC) else Color(0xFFFDE68A))
                ) {
                    Text(
                        text = if (selectedBar != null) "${(selectedBar!!.rate * 100).toInt()}% ${selectedBar!!.month}" else "${((safeBars.lastOrNull()?.rate ?: 0f) * 100).toInt()}% Hadir",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedBar != null) BadgeGreenText else BadgeWarningText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bar Chart Area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                safeBars.forEach { bar ->
                    val isSelected = selectedBar == bar
                    val barAlpha = if (selectedBar == null || isSelected) 1f else 0.5f

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .alpha(barAlpha)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedBar = if (selectedBar == bar) null else bar
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "${(bar.rate * 100).toInt()}%",
                            fontSize = 9.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                            color = if (isSelected) PrimaryGreen else DarkText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(80.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            BorderStroke(2.dp, PrimaryGreen),
                                            RoundedCornerShape(8.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFEF3C7))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(bar.rate)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = if (isSelected) {
                                                listOf(Color(0xFF059669), Color(0xFF064E3B))
                                            } else {
                                                listOf(Color(0xFF10B981), Color(0xFF0D6840))
                                            }
                                        )
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = bar.month,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) PrimaryGreen else SoftGray
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryGreen)
                            )
                        } else {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }

            // Detail Card yang Muncul Saat Batang Diklik (selectedBar != null)
            AnimatedVisibility(
                visible = selectedBar != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                selectedBar?.let { bar ->
                    val percent = (bar.rate * 100).toInt()
                    val unvisited = bar.totalCount - bar.attendedCount

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = Color(0xFFE2E8F0))
                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFF0FDF4),
                            border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(PrimaryGreen.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DateRange,
                                                contentDescription = null,
                                                tint = PrimaryGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "Detail Bulan ${bar.fullMonthName}",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = DarkText
                                            )
                                            Text(
                                                text = "Tingkat Kehadiran $percent% (${bar.attendedCount} dari ${bar.totalCount} Anak Hadir)",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = PrimaryGreen
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { selectedBar = null },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Tutup Detail",
                                            tint = SoftGray,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Visual Progress Bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFE2E8F0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(bar.rate)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(PrimaryGreen)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Rincian chip status Hadir vs Belum Hadir
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = "Hadir di Posyandu",
                                                fontSize = 10.sp,
                                                color = SoftGray
                                            )
                                            Text(
                                                text = "${bar.attendedCount} Anak",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BadgeGreenText
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = "Belum Hadir",
                                                fontSize = 10.sp,
                                                color = SoftGray
                                            )
                                            Text(
                                                text = "$unvisited Anak",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BadgeRiskText
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (percent >= 80) "✓ Memenuhi target nasional (≥80%)" else "⚠ Di bawah target nasional (80%)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (percent >= 80) BadgeGreenText else BadgeWarningText
                                    )

                                    TextButton(
                                        onClick = { showBottomSheet = true },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = "Buka Lembar Rinci",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet untuk Detail Rinci
    if (showBottomSheet && selectedBar != null) {
        val bar = selectedBar!!
        val percent = (bar.rate * 100).toInt()
        val unvisited = bar.totalCount - bar.attendedCount

        ModalBottomSheet(
            onDismissRequest = { showBottomSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Rincian Kehadiran Posyandu",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )
                        Text(
                            text = "Periode Bulan ${bar.fullMonthName} 2026",
                            fontSize = 12.sp,
                            color = SoftGray
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (percent >= 80) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                        border = BorderStroke(1.dp, if (percent >= 80) Color(0xFF86EFAC) else Color(0xFFFDE68A))
                    ) {
                        Text(
                            text = "$percent% Hadir",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (percent >= 80) BadgeGreenText else BadgeWarningText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Detail Bulan ${bar.fullMonthName}: Tingkat Kehadiran $percent% (${bar.attendedCount} dari ${bar.totalCount} Anak Hadir)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DarkText
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFFE2E8F0))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(bar.rate)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(PrimaryGreen)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF0FDF4),
                        border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = "Anak Hadir", fontSize = 11.sp, color = SoftGray)
                            Text(text = "${bar.attendedCount} Balita", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BadgeGreenText)
                            Text(text = "Telah ditimbang", fontSize = 10.sp, color = SoftGray)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = "Belum Hadir", fontSize = 11.sp, color = SoftGray)
                            Text(text = "$unvisited Balita", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BadgeWarningText)
                            Text(text = "Perlu home visit", fontSize = 10.sp, color = SoftGray)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = { showBottomSheet = false },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Tutup", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun NutritionStatusSummaryCard(
    normal: Int,
    warning: Int,
    risk: Int,
    total: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = "Rekap Status Gizi Anak Wilayah",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
            Text(
                text = "Berdasarkan grafik KMS & standar WHO/Kemenkes",
                fontSize = 11.sp,
                color = SoftGray,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Status Items
            NutritionRowItem(
                label = "Normal",
                count = normal,
                total = total,
                color = Color(0xFF10B981),
                bgColor = Color(0xFFDCFCE7)
            )
            NutritionRowItem(
                label = "Dalam Pemantauan",
                count = warning,
                total = total,
                color = Color(0xFFF59E0B),
                bgColor = Color(0xFFFEF3C7)
            )
            NutritionRowItem(
                label = "Risiko",
                count = risk,
                total = total,
                color = Color(0xFFEF4444),
                bgColor = Color(0xFFFEE2E2)
            )
        }
    }
}

@Composable
fun NutritionRowItem(
    label: String,
    count: Int,
    total: Int,
    color: Color,
    bgColor: Color
) {
    val percentage = if (total > 0) (count * 100) / total else 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = DarkText,
                    fontWeight = FontWeight.Medium
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = bgColor
            ) {
                Text(
                    text = "$count Anak ($percentage%)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Linear Progress Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFFF1F5F9))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = if (total > 0) (count.toFloat() / total.toFloat()).coerceIn(0.01f, 1f) else 0.01f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun ImmunizationCoverageCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = "Cakupan Imunisasi, Vitamin A & PMT",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF0FDF4),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Imunisasi Lengkap",
                            fontSize = 11.sp,
                            color = SoftGray
                        )
                        Text(
                            text = "90%",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF16A34A)
                        )
                        Text(
                            text = "18 dari 20 anak",
                            fontSize = 10.sp,
                            color = SoftGray
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFEFF6FF),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Vitamin A Kapsul",
                            fontSize = 11.sp,
                            color = SoftGray
                        )
                        Text(
                            text = "100%",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0284C7)
                        )
                        Text(
                            text = "20 dari 20 anak",
                            fontSize = 10.sp,
                            color = SoftGray
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFFBEB),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "PMT Pemulihan",
                            fontSize = 11.sp,
                            color = SoftGray
                        )
                        Text(
                            text = "5 Anak",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFD97706)
                        )
                        Text(
                            text = "Tersalurkan 100%",
                            fontSize = 10.sp,
                            color = SoftGray
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// TAB 1: Balita Pantauan Khusus (Risiko & Underweight)
// ----------------------------------------------------
@Composable
fun MonitoredChildrenListSection(
    children: List<com.example.sikumbangmadu_kader.data.ChildDummyModel>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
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
                Column {
                    Text(
                        text = "Anak Perlu Intervensi Khusus",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = "Prioritas rujukan gizi & pemberian PMT",
                        fontSize = 11.sp,
                        color = SoftGray
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFEF2F2)
                ) {
                    Text(
                        text = "${children.size} Anak",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEF4444),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = Color(0xFFF1F5F9))

            children.forEach { child ->
                val isRisk = child.statusGizi.equals("Risiko", ignoreCase = true)
                val badgeBg = if (isRisk) BadgeRiskBg else BadgeWarningBg
                val badgeText = if (isRisk) BadgeRiskText else BadgeWarningText
                val statusTitle = if (isRisk) "Risiko" else "Dalam Pemantauan"
                val intervention = if (isRisk) "Rujukan Poli Gizi Puskesmas Gamping + PMT" else "Pemberian PMT Biskuit + Edukasi Menu Isi Piringku"

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF8FAF9),
                    border = BorderStroke(1.dp, if (isRisk) Color(0xFFFECACA) else Color(0xFFFED7AA)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = child.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkText
                            )

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeBg
                            ) {
                                Text(
                                    text = statusTitle,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "${child.age} • Orang Tua: ${child.parentName} (${child.parentPhone})",
                            fontSize = 11.sp,
                            color = SoftGray
                        )

                        Text(
                            text = "Alamat: ${child.address.ifEmpty { "${child.dusun}, RT ${child.rt} / RW ${child.rw}" }}",
                            fontSize = 11.sp,
                            color = Color(0xFF334155)
                        )

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MedicalServices,
                                    contentDescription = "Intervensi",
                                    tint = PrimaryGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Intervensi: $intervention",
                                    fontSize = 10.sp,
                                    color = PrimaryGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// TAB 2: Rekapitulasi Home Visit (Kunjungan Rumah)
// ----------------------------------------------------
@Composable
fun HomeVisitRecapSection(
    unvisitedCount: Int,
    totalCount: Int,
    unvisitedScheduleItems: List<String> = emptyList()
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Rekapitulasi Kunjungan Rumah (Home Visit)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
            Text(
                text = "Untuk anak yang berhalangan hadir saat hari buka Posyandu",
                fontSize = 11.sp,
                color = SoftGray
            )

            HorizontalDivider(color = Color(0xFFF1F5F9))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFDCFCE7),
                    modifier = Modifier.weight(1f)
                ) {
                    val visitedCount = (totalCount - unvisitedCount).coerceAtLeast(0)
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = "Selesai Dikunjungi", fontSize = 11.sp, color = SoftGray)
                        Text(text = "$visitedCount Anak", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF16A34A))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFEF3C7),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = "Antrean Kunjungan", fontSize = 11.sp, color = SoftGray)
                        Text(text = "$unvisitedCount Anak", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFD97706))
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF8FAF9),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Daftar Prioritas Home Visit Periode Ini:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    if (unvisitedScheduleItems.isEmpty()) {
                        Text(
                            text = "Seluruh sasaran anak sudah dikunjungi pada periode ini.",
                            fontSize = 11.sp,
                            color = Color(0xFF16A34A)
                        )
                    } else {
                        unvisitedScheduleItems.take(5).forEachIndexed { idx, itemText ->
                            Text(
                                text = "${idx + 1}. $itemText",
                                fontSize = 11.sp,
                                color = Color(0xFF334155)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 6. Tombol Aksi Bawah: Kirim ke Bidan & Cetak PDF
// ----------------------------------------------------
@Composable
fun ActionButtonsCard(
    onPrintPdf: () -> Unit,
    onSendToBidan: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onSendToBidan,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldButton),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "Kirim Laporan",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Kirim Laporan Resmi ke Bidan Puskesmas",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        OutlinedButton(
            onClick = onPrintPdf,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = "Cetak PDF",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Cetak Dokumen Laporan (PDF)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

// ----------------------------------------------------
// 7. Dialog Pratinjau Lembar Cetak Dokumen PDF Resmi
// ----------------------------------------------------
@Composable
fun LaporanPdfPreviewDialog(
    selectedMonth: String,
    posyanduName: String = "Posyandu Melati Ambarketawang",
    kaderName: String = "Kader Posyandu",
    totalChildren: Int,
    attendedCount: Int,
    normalCount: Int,
    warningCount: Int,
    riskCount: Int,
    vaksinPersen: Int = 0,
    vaksinLengkapCount: Int = 0,
    vaksinTotalCount: Int = 0,
    onDismiss: () -> Unit,
    onDownloadPdf: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Dialog
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pratinjau Dokumen Laporan",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Tutup", tint = SoftGray)
                    }
                }

                HorizontalDivider(color = Color(0xFFE2E8F0))

                // Simulasi Dokumen Lembar Cetak Resmi Berkop Dinas Kesehatan
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Kop Surat
                        Text(
                            text = "PEMERINTAH KABUPATEN SLEMAN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "DINAS KESEHATAN • PUSKESMAS GAMPING I",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF334155),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Jl. Wates Km. 5, Ambarketawang, Gamping, Sleman, D.I. Yogyakarta",
                            fontSize = 8.sp,
                            color = SoftGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        HorizontalDivider(color = Color(0xFF334155), thickness = 1.5.dp)

                        Text(
                            text = "REKAPITULASI PELAPORAN POSYANDU BULANAN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Periode: $selectedMonth | Unit: $posyanduName",
                            fontSize = 9.sp,
                            color = Color(0xFF475569),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Ringkasan Tabel Angka
                        PdfTableRow("Total Sasaran Anak (S)", "$totalChildren Anak (100%)")
                        PdfTableRow("Anak Ditimbang (D)", "$attendedCount Anak (${if (totalChildren > 0) (attendedCount * 100) / totalChildren else 0}%)")
                        PdfTableRow("Status Normal", "$normalCount Anak (${if (totalChildren > 0) (normalCount * 100) / totalChildren else 0}%)")
                        PdfTableRow("Status Dalam Pemantauan", "$warningCount Anak (${if (totalChildren > 0) (warningCount * 100) / totalChildren else 0}%)")
                        PdfTableRow("Status Risiko", "$riskCount Anak (${if (totalChildren > 0) (riskCount * 100) / totalChildren else 0}%)")
                        PdfTableRow("Cakupan Imunisasi Lengkap", "$vaksinPersen% ($vaksinLengkapCount/$vaksinTotalCount Anak)")
                        PdfTableRow("Pemberian Vitamin A", "$attendedCount/$totalChildren Anak")

                        Spacer(modifier = Modifier.height(8.dp))

                        // Tanda Tangan
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "Kader Pelaksana,", fontSize = 9.sp, color = Color(0xFF334155))
                                Spacer(modifier = Modifier.height(26.dp))
                                Text(text = "( $kaderName )", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = DarkText)
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "Mengetahui Bidan Pembina,", fontSize = 9.sp, color = Color(0xFF334155))
                                Spacer(modifier = Modifier.height(26.dp))
                                Text(text = "( Bdn. Ratih Kumalasari )", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = DarkText)
                            }
                        }
                    }
                }

                // Tombol Unduh & Tutup
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "Batal", color = SoftGray)
                    }

                    Button(
                        onClick = onDownloadPdf,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = "Unduh", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Unduh PDF")
                    }
                }
            }
        }
    }
}

@Composable
fun PdfTableRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 9.sp, color = Color(0xFF334155))
        Text(text = value, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = DarkText)
    }
}

@Preview(showBackground = true)
@Composable
fun LaporanKaderScreenPreview() {
    SiKumbangMadu_KaderTheme {
        LaporanKaderScreen()
    }
}
