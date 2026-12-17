package com.example.sikumbangmadu_kader.ui.child

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.sikumbangmadu_kader.ui.components.SiKumbangTopBar
import com.example.sikumbangmadu_kader.ui.theme.SiKumbangMadu_KaderTheme
import java.io.File

// Palette Warna sesuai Desain Mockup
private val BgGreen = Color(0xFF206745)
private val TopBarBg = Color(0xFFE2F2E9)
private val TopBarTitle = Color(0xFF144D36)
private val DarkText = Color(0xFF1E293B)
private val SoftGrayText = Color(0xFF64748B)
private val CardInputBg = Color(0xFFF8FAFC)
private val CardInputBorder = Color(0xFFE2E8F0)
private val PrimaryEmerald = Color(0xFF249D57)
private val PastelMint = Color(0xFFBFE7D5)
private val PastelYellow = Color(0xFFFFF3CD)
private val ChecklistBg = Color(0xFF337956)

// Helper Evaluasi Status Gizi Berdasarkan Standar WHO (BB/U & TB/U per Usia Bulan)
private data class WhoGrowthResult(
    val title: String,
    val detail: String,
    val apiStatusGizi: String,
    val apiKlasifikasi: String,
    val color: Color,
    val bgColor: Color
)

private fun parseAgeMonths(ageText: String): Int {
    val digits = Regex("\\d+").find(ageText)?.value?.toIntOrNull()
    return (digits ?: 12).coerceIn(0, 60)
}

private fun interpolateThreshold(ageMonths: Int, points: List<Pair<Int, Float>>): Float {
    if (ageMonths <= points.first().first) return points.first().second
    if (ageMonths >= points.last().first) return points.last().second
    for (i in 0 until points.size - 1) {
        val (m1, v1) = points[i]
        val (m2, v2) = points[i + 1]
        if (ageMonths in m1..m2) {
            val ratio = (ageMonths - m1).toFloat() / (m2 - m1).toFloat()
            return v1 + ratio * (v2 - v1)
        }
    }
    return points.last().second
}

private fun evaluateWhoGrowthStatus(ageMonths: Int, bbKg: Float, tbCm: Float): WhoGrowthResult {
    if (bbKg <= 0f || tbCm <= 0f) {
        return WhoGrowthResult(
            title = "Masukkan BB & TB untuk Analisa KMS",
            detail = "Isi berat dan tinggi badan sesuai hasil timbangan Posyandu.",
            apiStatusGizi = "normal",
            apiKlasifikasi = "normal",
            color = Color(0xFF64748B),
            bgColor = Color(0xFFF1F5F9)
        )
    }

    // Ambang batas referensi WHO Anak 0-60 bulan (-3 SD = Risiko/Gizi Buruk, -2 SD = Pemantauan/Gizi Kurang)
    val bbMinus3Sd = interpolateThreshold(
        ageMonths,
        listOf(0 to 2.1f, 3 to 4.4f, 6 to 5.7f, 9 to 6.6f, 12 to 7.1f, 18 to 8.1f, 24 to 9.0f, 36 to 10.8f, 48 to 12.4f, 60 to 14.1f)
    )
    val bbMinus2Sd = interpolateThreshold(
        ageMonths,
        listOf(0 to 2.5f, 3 to 5.0f, 6 to 6.4f, 9 to 7.3f, 12 to 7.9f, 18 to 9.0f, 24 to 10.1f, 36 to 12.1f, 48 to 14.0f, 60 to 15.9f)
    )
    val tbMinus3Sd = interpolateThreshold(
        ageMonths,
        listOf(0 to 44.2f, 3 to 55.3f, 6 to 61.2f, 9 to 65.2f, 12 to 68.9f, 18 to 74.9f, 24 to 80.0f, 36 to 87.4f, 48 to 94.1f, 60 to 99.9f)
    )
    val tbMinus2Sd = interpolateThreshold(
        ageMonths,
        listOf(0 to 46.1f, 3 to 57.3f, 6 to 63.3f, 9 to 67.5f, 12 to 71.0f, 18 to 77.2f, 24 to 82.5f, 36 to 90.2f, 48 to 97.4f, 60 to 103.5f)
    )

    val bb3Str = String.format(java.util.Locale.US, "%.1f", bbMinus3Sd)
    val bb2Str = String.format(java.util.Locale.US, "%.1f", bbMinus2Sd)
    val tb3Str = String.format(java.util.Locale.US, "%.1f", tbMinus3Sd)
    val tb2Str = String.format(java.util.Locale.US, "%.1f", tbMinus2Sd)

    return when {
        bbKg < bbMinus3Sd || tbCm < tbMinus3Sd -> {
            val alasan = buildList {
                if (bbKg < bbMinus3Sd) add("BB di bawah standar -3 SD (< $bb3Str kg)")
                if (tbCm < tbMinus3Sd) add("TB di bawah standar -3 SD (< $tb3Str cm)")
            }.joinToString(" & ")
            WhoGrowthResult(
                title = "Risiko (Gizi Buruk / Sangat Pendek)",
                detail = "Usia $ageMonths bln: $alasan. Perlu tindak lanjut & validasi Bidan.",
                apiStatusGizi = "buruk",
                apiKlasifikasi = "berisiko",
                color = Color(0xFFDC2626),
                bgColor = Color(0xFFFEE2E2)
            )
        }
        bbKg < bbMinus2Sd || tbCm < tbMinus2Sd -> {
            val alasan = buildList {
                if (bbKg < bbMinus2Sd) add("BB di bawah standar -2 SD (< $bb2Str kg)")
                if (tbCm < tbMinus2Sd) add("TB di bawah standar -2 SD (< $tb2Str cm)")
            }.joinToString(" & ")
            WhoGrowthResult(
                title = "Dalam Pemantauan (Gizi Kurang)",
                detail = "Usia $ageMonths bln: $alasan. Disarankan pemantauan berkala & PMT.",
                apiStatusGizi = "kurang",
                apiKlasifikasi = "dalam_pemantauan",
                color = Color(0xFFD97706),
                bgColor = Color(0xFFFEF3C7)
            )
        }
        else -> WhoGrowthResult(
            title = "Normal",
            detail = "Usia $ageMonths bln: BB (≥ $bb2Str kg) & TB (≥ $tb2Str cm) sesuai standar WHO.",
            apiStatusGizi = "normal",
            apiKlasifikasi = "normal",
            color = Color(0xFF16A34A),
            bgColor = Color(0xFFDCFCE7)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthMonitoringScreen(
    childId: String = "1",
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit = onBackClick,
    childName: String = "Anak",
    childBirthDate: String = "12 Juli 2025",
    childAge: String = "10 Bulan",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }

    // State Pengukuran Fisik
    var beratBadan by remember { mutableStateOf("0.0") }
    var tinggiBadan by remember { mutableStateOf("0") }
    var lingkarKepala by remember { mutableStateOf("0") }
    var lingkarLengan by remember { mutableStateOf("0") }

    // Deteksi Kelompok Usia dan Pertanyaan KIA Kemenkes secara Dinamis
    val kiaGroup = remember(childAge) {
        com.example.sikumbangmadu_kader.data.KiaChecklistRepository.getQuestionsForAge(childAge)
    }

    // State Jawaban Checklist Dinamis (Map questionId -> Boolean)
    val checklistAnswers = remember(kiaGroup) {
        val initialMap = mutableStateMapOf<Int, Boolean>()
        kiaGroup.questions.forEach { q ->
            initialMap[q.id] = false
        }
        initialMap
    }

    // Otomatisasi Status Hasil Monitoring ("Lengkap" jika semua pengukuran diisi, "Tidak Lengkap" jika ada yang kosong/0)
    val hasilMonitoring = remember(beratBadan, tinggiBadan, lingkarKepala, lingkarLengan) {
        val bb = beratBadan.toFloatOrNull() ?: 0f
        val tb = tinggiBadan.toFloatOrNull() ?: 0f
        val lk = lingkarKepala.toFloatOrNull() ?: 0f
        val lla = lingkarLengan.toFloatOrNull() ?: 0f

        if (bb > 0f && tb > 0f && lk > 0f && lla > 0f) "Lengkap" else "Tidak Lengkap"
    }

    // State Catatan Pemeriksaan & Suplemen Vitamin
    var catatanPemeriksaan by remember { mutableStateOf("") }
    var beriVitaminA by remember { mutableStateOf(false) }
    var beriObatCacing by remember { mutableStateOf(false) }
    var beriPmt by remember { mutableStateOf(false) }
    val parsedAgeMonths = remember(childAge) { parseAgeMonths(childAge) }

    // State Lokasi & Foto
    var lokasiTerpilih by remember { mutableStateOf("Puskesmas Gamping I") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Launcher Kamera untuk Foto Pemeriksaan
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            photoUri = tempCameraUri
            Toast.makeText(context, "Foto pemeriksaan berhasil diambil!", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                val uri = createTempPictureUri(context)
                tempCameraUri = uri
                cameraLauncher.launch(uri)
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal membuka kamera: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Izin kamera diperlukan untuk mengambil foto", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            SiKumbangTopBar(
                title = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Monitor Kesehatan Anak", "Child Growth Monitor"),
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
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
                                    tint = TopBarTitle,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Profil Ringkas Anak
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Avatar Anak",
                            tint = SoftGrayText,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = childName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = "Tanggal Lahir",
                                    tint = SoftGrayText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = childBirthDate,
                                    fontSize = 12.sp,
                                    color = SoftGrayText
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Scale,
                                    contentDescription = "Usia",
                                    tint = SoftGrayText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = childAge,
                                    fontSize = 12.sp,
                                    color = SoftGrayText
                                )
                            }
                        }
                    }
                }
            }

            // 2. Teks Pengantar Header
            Column {
                Text(
                    text = "Monitor Kesehatan Anak",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Lengkapi data pemeriksaan berkala untuk memantau pertumbuhan sang buah hati.",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    lineHeight = 16.sp
                )
            }

            // 3. Card Input Berat Badan (Full Width)
            MeasurementCard(
                icon = Icons.Default.Scale,
                label = "Berat",
                value = beratBadan,
                onValueChange = { beratBadan = it },
                unit = "kg"
            )

            // 4. Row 2 Kolom: TB & Lingkar Kepala
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    MeasurementCard(
                        icon = Icons.Default.Straighten,
                        label = "TB",
                        value = tinggiBadan,
                        onValueChange = { tinggiBadan = it },
                        unit = "cm"
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    MeasurementCard(
                        icon = Icons.Default.Face,
                        label = "Lingkar",
                        value = lingkarKepala,
                        onValueChange = { lingkarKepala = it },
                        unit = "cm"
                    )
                }
            }

            // 5. Card Input Lingkar Lengan (LiLA)
            MeasurementCard(
                icon = Icons.Default.Accessibility,
                label = "Lingkar",
                value = lingkarLengan,
                onValueChange = { lingkarLengan = it },
                unit = "cm"
            )

            // 5b. Kalkulator Status Gizi Real-time KMS (Standar WHO per Usia Bulan)
            val bbVal = beratBadan.replace(",", ".").toFloatOrNull() ?: 0f
            val tbVal = tinggiBadan.replace(",", ".").toFloatOrNull() ?: 0f
            val whoResult = remember(parsedAgeMonths, bbVal, tbVal) {
                evaluateWhoGrowthStatus(parsedAgeMonths, bbVal, tbVal)
            }
            val kmsTitle = whoResult.title
            val kmsColor = whoResult.color
            val kmsBg = whoResult.bgColor

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = kmsBg),
                border = BorderStroke(1.dp, kmsColor.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(kmsColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "KMS Live",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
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
                                    text = "Analisa Otomatis KMS",
                                    fontSize = 11.sp,
                                    color = kmsColor,
                                    fontWeight = FontWeight.Bold
                                )

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = "Perlu Crosscheck Bidan",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0369A1),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = kmsTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = kmsColor,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                text = whoResult.detail,
                                fontSize = 11.sp,
                                color = kmsColor.copy(alpha = 0.9f),
                                lineHeight = 14.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .padding(vertical = 4.dp)
                            .background(kmsColor.copy(alpha = 0.2f))
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Crosscheck Bidan",
                            tint = kmsColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Hasil kalkulasi awal membantu Kader di lapangan. Data akhir tetap di-crosscheck & divalidasi Bidan Pembina.",
                            fontSize = 10.sp,
                            color = kmsColor,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            // 5c. Checkbox Pemberian Vitamin A, Obat Cacing & PMT
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Pemberian Vitamin & Suplemen",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = "Centang suplemen yang diberikan kepada anak pada kunjungan ini.",
                        fontSize = 11.sp,
                        color = SoftGrayText
                    )

                    val vitLabel = if (parsedAgeMonths in 6..11) {
                        "Kapsul Vitamin A Biru (100.000 IU • 6–11 bln)"
                    } else {
                        "Kapsul Vitamin A Merah (200.000 IU • 12–59 bln)"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { beriVitaminA = !beriVitaminA },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = beriVitaminA,
                            onCheckedChange = { beriVitaminA = it },
                            colors = CheckboxDefaults.colors(checkedColor = PrimaryEmerald)
                        )
                        Text(
                            text = vitLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = DarkText
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { beriObatCacing = !beriObatCacing },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = beriObatCacing,
                            onCheckedChange = { beriObatCacing = it },
                            colors = CheckboxDefaults.colors(checkedColor = PrimaryEmerald)
                        )
                        Text(
                            text = "Obat Cacing (Albendazole)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = DarkText
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { beriPmt = !beriPmt },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = beriPmt,
                            onCheckedChange = { beriPmt = it },
                            colors = CheckboxDefaults.colors(checkedColor = PrimaryEmerald)
                        )
                        Text(
                            text = "Pemberian Makanan Tambahan (PMT)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = DarkText
                        )
                    }
                }
            }

            // 6. Checklist Perkembangan KIA / KPSP (Dinamis Berdasarkan Usia Anak)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ChecklistBg),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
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
                        Text(
                            text = "Checklist KIA Kemenkes",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "Kelompok: ${kiaGroup.label}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Centang 'Ya' jika anak sudah mampu melakukan tugas perkembangan di bawah ini:",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        lineHeight = 15.sp
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp)) {
                            kiaGroup.questions.forEachIndexed { index, item ->
                                ChecklistRow(
                                    title = "${index + 1}. ${item.question}",
                                    checked = checklistAnswers[item.id] ?: false,
                                    onCheckedChange = { isChecked ->
                                        checklistAnswers[item.id] = isChecked
                                    }
                                )
                                if (index < kiaGroup.questions.size - 1) {
                                    androidx.compose.material3.HorizontalDivider(
                                        color = Color(0xFFF1F5F9),
                                        thickness = 0.8.dp,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Hasil Monitoring (Otomatis Terisi Berdasarkan Kelengkapan Input)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hasil Kelengkapan Input Form",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "Otomatis System",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val isLengkap = hasilMonitoring == "Lengkap"
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLengkap) Color(0xFFE8F7EE) else Color.White
                        ),
                        border = BorderStroke(
                            1.5.dp,
                            if (isLengkap) PrimaryEmerald else Color(0xFFCBD5E1)
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Lengkap",
                                tint = if (isLengkap) PrimaryEmerald else Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Lengkap",
                                fontSize = 13.sp,
                                fontWeight = if (isLengkap) FontWeight.Bold else FontWeight.Medium,
                                color = if (isLengkap) PrimaryEmerald else SoftGrayText
                            )
                        }
                    }

                    val isTidakLengkap = hasilMonitoring == "Tidak Lengkap"
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isTidakLengkap) Color(0xFFFEE2E2) else Color.White
                        ),
                        border = BorderStroke(
                            1.5.dp,
                            if (isTidakLengkap) Color(0xFFEF4444) else Color(0xFFCBD5E1)
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cancel,
                                contentDescription = "Tidak Lengkap",
                                tint = if (isTidakLengkap) Color(0xFFEF4444) else Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Tidak Lengkap",
                                fontSize = 13.sp,
                                fontWeight = if (isTidakLengkap) FontWeight.Bold else FontWeight.Medium,
                                color = if (isTidakLengkap) Color(0xFFDC2626) else SoftGrayText
                            )
                        }
                    }
                }
            }

            // 8. Catatan Pemeriksaan
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Catatan Pemeriksaan",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    OutlinedTextField(
                        value = catatanPemeriksaan,
                        onValueChange = { catatanPemeriksaan = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .padding(4.dp),
                        placeholder = {
                            Text(
                                text = "Tuliskan observasi atau catatan tambahan disini...",
                                fontSize = 12.sp,
                                color = SoftGrayText
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = DarkText,
                            unfocusedTextColor = DarkText
                        ),
                        textStyle = TextStyle(fontSize = 13.sp)
                    )
                }
            }

            // 9. Tombol Aksi: Foto Pemeriksaan & Ambil Lokasi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tombol Foto Pemeriksaan
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(86.dp)
                        .clickable {
                            val isGranted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED

                            if (isGranted) {
                                try {
                                    val uri = createTempPictureUri(context)
                                    tempCameraUri = uri
                                    cameraLauncher.launch(uri)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Gagal membuka kamera: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PastelMint)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Foto Pemeriksaan",
                            tint = TopBarTitle,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (photoUri != null) "Foto Tersimpan ✓" else "Foto\nPemeriksaan",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TopBarTitle,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 13.sp
                        )
                    }
                }

                // Tombol Ambil Lokasi
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(86.dp)
                        .clickable {
                            lokasiTerpilih = "Puskesmas Gamping I (Terekam)"
                            Toast.makeText(context, "Lokasi pemeriksaan berhasil terekam!", Toast.LENGTH_SHORT).show()
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PastelYellow)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Ambil Lokasi",
                            tint = Color(0xFF78350F),
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ambil Lokasi",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF78350F)
                        )
                    }
                }
            }

            // 10. Kotak Preview Lokasi / Peta
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.NearMe,
                            contentDescription = "Navigasi",
                            tint = PrimaryEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = lokasiTerpilih,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DarkText
                        )
                    }
                }
            }

            // 11. Tombol SIMPAN PEMERIKSAAN
            Button(
                enabled = !isSaving,
                onClick = {
                    val bbDouble = beratBadan.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val tbDouble = tinggiBadan.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val lkDouble = lingkarKepala.replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }
                    val lilaDouble = lingkarLengan.replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }

                    if (bbDouble <= 0.0 || tbDouble <= 0.0) {
                        Toast.makeText(context, "Harap isi Berat Badan dan Tinggi Badan dengan benar!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val parsedChildId = childId.toIntOrNull()
                    if (parsedChildId == null) {
                        Toast.makeText(context, "ID Anak tidak valid ($childId). Silakan muat ulang daftar anak.", Toast.LENGTH_LONG).show()
                        return@Button
                    }

                    val nowDate = java.util.Date()
                    val apiDateFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                    val displayDateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    val apiTimestamp = apiDateFormat.format(nowDate)
                    val displayDate = displayDateFormat.format(nowDate)

                    val finalWho = evaluateWhoGrowthStatus(parsedAgeMonths, bbDouble.toFloat(), tbDouble.toFloat())
                    val badgeGizi = when (finalWho.apiStatusGizi) {
                        "buruk" -> "Risiko"
                        "kurang" -> "Peringatan"
                        else -> "Normal"
                    }
                    val apiStatusGizi = finalWho.apiStatusGizi
                    val apiKlasifikasi = finalWho.apiKlasifikasi

                    val totalQuestions = kiaGroup.questions.size
                    val totalYes = checklistAnswers.count { it.value }
                    val suplemenSummary = buildList {
                        if (beriVitaminA) add("Vitamin A")
                        if (beriObatCacing) add("Obat Cacing")
                        if (beriPmt) add("PMT")
                    }.joinToString(", ").ifBlank { "Tidak ada" }
                    val summaryPerkembangan = "Perkembangan: $totalYes dari $totalQuestions tercapai (${kiaGroup.label}) • Suplemen: $suplemenSummary"
                    val finalNotes = if (catatanPemeriksaan.isNotBlank()) "$summaryPerkembangan. $catatanPemeriksaan" else summaryPerkembangan

                    val suplemenChecklist = listOf(
                        com.example.sikumbangmadu_kader.data.remote.model.ChecklistItemRequest(
                            kategori = "Vitamin & Suplemen",
                            pertanyaan = "Pemberian Kapsul Vitamin A",
                            hasil = if (beriVitaminA) "ya" else "tidak",
                            catatan = if (beriVitaminA) "Diberikan saat pemeriksaan Posyandu" else null
                        ),
                        com.example.sikumbangmadu_kader.data.remote.model.ChecklistItemRequest(
                            kategori = "Vitamin & Suplemen",
                            pertanyaan = "Pemberian Obat Cacing",
                            hasil = if (beriObatCacing) "ya" else "tidak",
                            catatan = null
                        ),
                        com.example.sikumbangmadu_kader.data.remote.model.ChecklistItemRequest(
                            kategori = "Vitamin & Suplemen",
                            pertanyaan = "Pemberian Makanan Tambahan (PMT)",
                            hasil = if (beriPmt) "ya" else "tidak",
                            catatan = null
                        )
                    )

                    val checklistPayload = suplemenChecklist + kiaGroup.questions.mapIndexed { idx, q ->
                        com.example.sikumbangmadu_kader.data.remote.model.ChecklistItemRequest(
                            kategori = kiaGroup.label,
                            pertanyaan = q.question,
                            hasil = if (checklistAnswers[q.id] == true) "ya" else "tidak",
                            catatan = if (idx == 0 && catatanPemeriksaan.isNotBlank()) catatanPemeriksaan else null
                        )
                    }

                    val request = com.example.sikumbangmadu_kader.data.remote.model.AddExaminationRequest(
                        childId = parsedChildId,
                        date = apiTimestamp,
                        weightKg = bbDouble,
                        heightCm = tbDouble,
                        headCircumferenceCm = lkDouble,
                        armCircumferenceCm = lilaDouble,
                        statusGizi = apiStatusGizi,
                        klasifikasiKondisi = apiKlasifikasi,
                        checklist = checklistPayload
                    )

                    isSaving = true
                    coroutineScope.launch {
                        val apiResult = com.example.sikumbangmadu_kader.data.repository.AppRepository.addExamination(request)
                        isSaving = false

                        if (apiResult.isSuccess) {
                            val savedExam = apiResult.getOrNull()
                            val examId = savedExam?.id?.asString
                                ?: (com.example.sikumbangmadu_kader.data.DummyDataRepository.examinationList.size + 1).toString()

                            val half = (totalQuestions / 2.0)
                            val seventyPercent = (totalQuestions * 0.7)

                            val newExam = com.example.sikumbangmadu_kader.data.ExaminationDummyModel(
                                no = examId,
                                childId = childId,
                                childName = childName,
                                age = childAge,
                                date = displayDate,
                                faskes = lokasiTerpilih,
                                examiner = com.example.sikumbangmadu_kader.data.repository.AppRepository.loggedInUser?.name ?: "Kader Posyandu",
                                weightKg = bbDouble.toString(),
                                heightCm = tbDouble.toString(),
                                headCircumferenceCm = lkDouble?.toString() ?: "-",
                                armCircumferenceCm = lilaDouble?.toString() ?: "-",
                                motorikDuduk = totalYes.toDouble() >= half,
                                motorikMerangkak = totalYes.toDouble() >= seventyPercent,
                                motorikBerdiri = totalYes == totalQuestions,
                                bahasaKata1 = totalYes >= 1,
                                bahasaRespons = totalYes >= 2,
                                sosialSenyum = totalYes >= 3,
                                sosialCilukba = totalYes >= 4,
                                monitoringResult = hasilMonitoring,
                                notes = finalNotes,
                                statusGiziKms = if (badgeGizi == "Normal") "Normal" else badgeGizi,
                                recommendation = if (totalYes == totalQuestions) "Perkembangan sesuai usia, lanjutkan stimulasi" else "Perlu stimulasi tambahan dan pantauan berkala",
                                immunization = "Lengkap",
                                vitamins = "Vitamin A Kapsul",
                                badgeStatus = badgeGizi
                            )
                            com.example.sikumbangmadu_kader.data.DummyDataRepository.examinationList.removeAll { it.no == examId }
                            com.example.sikumbangmadu_kader.data.DummyDataRepository.examinationList.add(0, newExam)

                            // Perbarui juga status gizi anak di daftar lokal
                            val childIdx = com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList.indexOfFirst { it.id == childId }
                            if (childIdx >= 0) {
                                val existing = com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList[childIdx]
                                com.example.sikumbangmadu_kader.data.DummyDataRepository.childrenList[childIdx] = existing.copy(statusGizi = badgeGizi)
                            }

                            Toast.makeText(
                                context,
                                "Pemeriksaan $childName tersimpan & masuk ke sistem Bidan!",
                                Toast.LENGTH_SHORT
                            ).show()
                            onSaveClick()
                        } else {
                            Toast.makeText(
                                context,
                                "Gagal mengirim ke Bidan: ${apiResult.exceptionOrNull()?.localizedMessage ?: "Periksa koneksi backend"}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryEmerald),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                Text(
                    text = if (isSaving) "MENYIMPAN KE SERVER..." else "SIMPAN PEMERIKSAAN",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MeasurementCard(
    icon: ImageVector,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    unit: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = SoftGrayText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = SoftGrayText
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardInputBg)
                    .border(1.dp, CardInputBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkText
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        cursorBrush = SolidColor(PrimaryEmerald)
                    )
                    Text(
                        text = unit,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0284C7)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChecklistRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = PrimaryEmerald,
                uncheckedColor = Color(0xFF94A3B8)
            ),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 12.sp,
            color = DarkText,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = Color(0xFF94A3B8),
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun createTempPictureUri(context: Context): Uri {
    val tempFile = File.createTempFile("exam_photo_", ".jpg", context.cacheDir).apply {
        createNewFile()
    }
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        tempFile
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HealthMonitoringScreenPreview() {
    SiKumbangMadu_KaderTheme {
        HealthMonitoringScreen(onBackClick = {})
    }
}
