package com.example.sikumbangmadu_kader.ui.child

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sikumbangmadu_kader.data.DummyDataRepository
import com.example.sikumbangmadu_kader.ui.components.SiKumbangBottomBar
import com.example.sikumbangmadu_kader.ui.components.SiKumbangTopBar
import com.example.sikumbangmadu_kader.ui.theme.SiKumbangMadu_KaderTheme

// Palet Warna
private val PrimaryGreen = Color(0xFF249D57)
private val LightBg = Color(0xFFF4FAF6)
private val DarkText = Color(0xFF1E293B)
private val SoftGrayText = Color(0xFF64748B)

private val StatusGreenText = Color(0xFF15803D)
private val StatusGreenBg = Color(0xFFDCFCE7)

private val StatusWarningText = Color(0xFFD97706)
private val StatusWarningBg = Color(0xFFFEF3C7)

private val StatusRiskText = Color(0xFFEF4444)
private val StatusRiskBg = Color(0xFFFEE2E2)

// Helper hitung usia anak dalam bulan dari angka usia_bulan atau tanggal_lahir (YYYY-MM-DD)
internal fun formatChildAgeMonths(ageElement: com.google.gson.JsonElement?, birthDate: String?): String {
    val numericAge = try {
        val s = ageElement?.asString?.trim() ?: ""
        s.toDoubleOrNull()?.toInt()
    } catch (_: Exception) {
        null
    }
    if (numericAge != null && numericAge >= 0) {
        return "$numericAge Bulan"
    }
    if (!birthDate.isNullOrBlank()) {
        try {
            val clean = birthDate.take(10)
            val parts = clean.split("-")
            if (parts.size == 3) {
                val y = parts[0].toInt()
                val m = parts[1].toInt()
                val d = parts[2].toInt()
                val now = java.util.Calendar.getInstance()
                var months = (now.get(java.util.Calendar.YEAR) - y) * 12 + (now.get(java.util.Calendar.MONTH) + 1 - m)
                if (now.get(java.util.Calendar.DAY_OF_MONTH) < d) months -= 1
                if (months < 0) months = 0
                return "$months Bulan"
            }
        } catch (_: Exception) {}
    }
    return "Balita"
}

// Model Data Anak Dummy
data class ChildItemModel(
    val id: String,
    val name: String,
    val age: String,
    val status: String,
    val statusColor: Color,
    val statusBgColor: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildListScreen(
    modifier: Modifier = Modifier,
    onNavigateToTab: (Int) -> Unit = {},
    onAddChildClick: () -> Unit = {},
    onChildItemClick: (ChildItemModel) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf<String?>(null) } // Filter: "Normal", "Peringatan", "Risiko", atau null (Semua)
    val context = LocalContext.current

    var remoteChildren by remember { mutableStateOf<List<ChildItemModel>?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Ambil data real-time dari API Laravel saat halaman dibuka
    LaunchedEffect(Unit) {
        isLoading = true
        val result = com.example.sikumbangmadu_kader.data.repository.AppRepository.getChildren()
        result.onSuccess { list ->
            if (list.isNotEmpty()) {
                // Perbarui juga data di DummyDataRepository agar sinkron di seluruh aplikasi (Detail, Maps, History)
                DummyDataRepository.childrenList.clear()
                list.forEach { childDto ->
                    val rawId = childDto.id?.asString ?: "0"
                    val ageText = formatChildAgeMonths(childDto.age, childDto.birthDate)
                    val statusText = when (childDto.statusGizi?.lowercase()) {
                        "peringatan", "kurang" -> "Peringatan"
                        "risiko", "stunting", "buruk" -> "Risiko"
                        else -> "Normal"
                    }
                    DummyDataRepository.childrenList.add(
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

                remoteChildren = list.map { childDto ->
                    val statusText = when (childDto.statusGizi?.lowercase()) {
                        "normal" -> "Normal"
                        "peringatan", "kurang" -> "Peringatan"
                        "risiko", "stunting", "buruk" -> "Risiko"
                        else -> "Normal"
                    }
                    val (textColor, bgColor) = when (statusText) {
                        "Normal" -> Pair(StatusGreenText, StatusGreenBg)
                        "Peringatan" -> Pair(StatusWarningText, StatusWarningBg)
                        else -> Pair(StatusRiskText, StatusRiskBg)
                    }
                    val ageText = formatChildAgeMonths(childDto.age, childDto.birthDate)

                    val rawId = childDto.id?.asString ?: "0"
                    ChildItemModel(
                        id = rawId,
                        name = childDto.name ?: "Anak",
                        age = ageText,
                        status = statusText,
                        statusColor = textColor,
                        statusBgColor = bgColor
                    )
                }
            } else {
                Toast.makeText(context, "Data anak di posyandu kader kosong", Toast.LENGTH_SHORT).show()
            }
        }.onFailure { err ->
            android.util.Log.e("API_DEBUG", "Gagal load anak", err)
            Toast.makeText(context, "${err.message}", Toast.LENGTH_LONG).show()
        }
        isLoading = false
    }

    // Selalu sinkron dengan DummyDataRepository.childrenList (SnapshotStateList) yang terisi dari API Laravel
    val dummyChildrenList = DummyDataRepository.childrenList.map { child ->
        val (statusText, textColor, bgColor) = when (child.statusGizi) {
            "Normal" -> Triple("Normal", StatusGreenText, StatusGreenBg)
            "Peringatan" -> Triple("Peringatan", StatusWarningText, StatusWarningBg)
            else -> Triple("Risiko", StatusRiskText, StatusRiskBg)
        }
        ChildItemModel(
            id = child.id,
            name = child.name,
            age = child.age,
            status = statusText,
            statusColor = textColor,
            statusBgColor = bgColor
        )
    }

    // Hitung jumlah otomatis per status
    val normalCount = remember(dummyChildrenList) { dummyChildrenList.count { it.status == "Normal" }.toString() }
    val warningCount = remember(dummyChildrenList) { dummyChildrenList.count { it.status == "Peringatan" }.toString() }
    val riskCount = remember(dummyChildrenList) { dummyChildrenList.count { it.status == "Risiko" }.toString() }

    // Filter List berdasarkan query pencarian dan status yang diklik
    val filteredList = dummyChildrenList.filter { child ->
        val matchesSearch = child.name.contains(searchQuery, ignoreCase = true)
        val matchesStatus = selectedStatusFilter == null || child.status.equals(selectedStatusFilter, ignoreCase = true)
        matchesSearch && matchesStatus
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            ChildListTopBar()
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddChildClick,
                containerColor = PrimaryGreen,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Tambah Data Anak",
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        bottomBar = {
            ChildListBottomBar(
                selectedTab = 1,
                onTabSelected = onNavigateToTab
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.sikumbangmadu_kader.data.AppPreferences.greenScreenBg())
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 2. Header & Search Bar
            item {
                SearchSection(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it }
                )
            }

            // 3. Ringkasan Status Card (Bisa diklik untuk filter cepat)
            item {
                SummarySection(
                    normalCount = normalCount,
                    warningCount = warningCount,
                    riskCount = riskCount,
                    selectedFilter = selectedStatusFilter,
                    onFilterClick = { status ->
                        // Jika diklik status yang sama, batalkan filter (tampilkan semua)
                        selectedStatusFilter = if (selectedStatusFilter == status) null else status
                    }
                )
            }

            // Header Daftar Anak & Tombol Reset Filter
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (selectedStatusFilter != null) {
                                com.example.sikumbangmadu_kader.data.AppPreferences.tr(
                                    "Daftar Anak • Filter: $selectedStatusFilter",
                                    "Children List • Filter: $selectedStatusFilter"
                                )
                            } else {
                                com.example.sikumbangmadu_kader.data.AppPreferences.tr("Daftar Semua Anak", "All Registered Children")
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = com.example.sikumbangmadu_kader.data.AppPreferences.tr(
                                "${filteredList.size} anak ditemukan",
                                "${filteredList.size} children found"
                            ),
                            fontSize = 12.sp,
                            color = Color(0xFFE2F2E9)
                        )
                    }

                    if (selectedStatusFilter != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.clickable { selectedStatusFilter = null }
                        ) {
                            Text(
                                text = "Semua Status ✕",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF86EFAC),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // 4. List Anak Menggunakan LazyColumn Items
            if (filteredList.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Tidak Ada Data Anak",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tidak ada anak dengan kriteria status atau pencarian ini.",
                                fontSize = 12.sp,
                                color = SoftGrayText
                            )
                        }
                    }
                }
            } else {
                items(filteredList, key = { it.id }) { child ->
                    ChildListItem(
                        child = child,
                        onClick = { onChildItemClick(child) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// ----------------------------------------------------
// 1. TopBar (ChildListTopBar)
// ----------------------------------------------------
@Composable
fun ChildListTopBar(modifier: Modifier = Modifier) {
    SiKumbangTopBar(
        title = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Daftar Data Anak", "Children Directory"),
        modifier = modifier,
        navigationIcon = {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .padding(start = 16.dp)
                    .size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Profil Kader",
                        tint = Color(0xFF144D36),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    )
}

// ----------------------------------------------------
// 2. Header & Search Bar (SearchSection)
// ----------------------------------------------------
@Composable
fun SearchSection(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Daftar Data Anak",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Cari nama anak...", color = Color(0xFF94A3B8), fontSize = 14.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Pencarian",
                    tint = Color(0xFF144D36)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF249D57),
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedTextColor = Color(0xFF1E293B),
                unfocusedTextColor = Color(0xFF1E293B)
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ----------------------------------------------------
// 3. Ringkasan Status (SummarySection)
// ----------------------------------------------------
@Composable
fun SummarySection(
    normalCount: String,
    warningCount: String,
    riskCount: String,
    selectedFilter: String?,
    onFilterClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Kotak 1: Normal
        SummaryCard(
            count = normalCount,
            label = "Normal",
            countColor = StatusGreenText,
            isSelected = selectedFilter == "Normal",
            selectedBgColor = Color(0xFFDCFCE7),
            onClick = { onFilterClick("Normal") },
            modifier = Modifier.weight(1f)
        )

        // Kotak 2: Peringatan
        SummaryCard(
            count = warningCount,
            label = "Peringatan",
            countColor = StatusWarningText,
            isSelected = selectedFilter == "Peringatan",
            selectedBgColor = Color(0xFFFEF3C7),
            onClick = { onFilterClick("Peringatan") },
            modifier = Modifier.weight(1f)
        )

        // Kotak 3: Risiko
        SummaryCard(
            count = riskCount,
            label = "Risiko",
            countColor = StatusRiskText,
            isSelected = selectedFilter == "Risiko",
            selectedBgColor = Color(0xFFFEE2E2),
            onClick = { onFilterClick("Risiko") },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun SummaryCard(
    count: String,
    label: String,
    countColor: Color,
    isSelected: Boolean = false,
    selectedBgColor: Color = Color.White,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) selectedBgColor else Color.White
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) countColor else Color(0xFFE2E8F0)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = countColor
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) countColor else SoftGrayText,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (isSelected) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = countColor.copy(alpha = 0.15f),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "Aktif ✓",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = countColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// 4. Item Daftar Anak (ChildListItem Reusable)
// ----------------------------------------------------
@Composable
fun ChildListItem(
    child: ChildItemModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Foto Profil Anak (Kotak Membulat)
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PrimaryGreen.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Face,
                    contentDescription = child.name,
                    tint = PrimaryGreen,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Nama & Umur
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = child.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )
                Text(
                    text = child.age,
                    fontSize = 12.sp,
                    color = SoftGrayText,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            // Badge Status Pill
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = child.statusBgColor
            ) {
                Text(
                    text = child.status,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = child.statusColor
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Chevron Arrow Right
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Detail",
                tint = SoftGrayText
            )
        }
    }
}

// ----------------------------------------------------
// 6. Bottom Navigation Bar (Data Anak Aktif)
// ----------------------------------------------------
@Composable
fun ChildListBottomBar(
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
fun ChildListScreenPreview() {
    SiKumbangMadu_KaderTheme {
        ChildListScreen()
    }
}
