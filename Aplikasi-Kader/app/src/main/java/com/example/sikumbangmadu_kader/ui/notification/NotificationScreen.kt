package com.example.sikumbangmadu_kader.ui.notification

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sikumbangmadu_kader.ui.components.SiKumbangTopBar
import com.example.sikumbangmadu_kader.ui.theme.SiKumbangMadu_KaderTheme

// Palet Warna Notifikasi
private val NotificationPrimaryGreen = Color(0xFF0D6840)
private val NotificationTosca = Color(0xFF00A878)
private val NotificationLightBg = Color(0xFFF4FAF6)
private val NotificationDarkText = Color(0xFF1E293B)
private val NotificationSoftGray = Color(0xFF64748B)
private val NotificationUnreadDot = Color(0xFF10B981)

private val NotificationRed = Color(0xFFEF4444)
private val NotificationRedBg = Color(0xFFFEE2E2)

private val NotificationOrange = Color(0xFFD97706)
private val NotificationOrangeBg = Color(0xFFFEF3C7)

private val NotificationCalendarGreen = Color(0xFF16A34A)
private val NotificationCalendarGreenBg = Color(0xFFDCFCE7)

private val NotificationToscaBg = Color(0xFFCCFBF1)

/**
 * Model data Notifikasi
 */
data class NotificationItemModel(
    val id: String,
    val category: String,
    val title: String,
    val description: String,
    val time: String,
    val isUnread: Boolean,
    val icon: ImageVector,
    val categoryColor: Color,
    val iconBgColor: Color
)

/**
 * Data Dummy Notifikasi (sesuai spesifikasi)
 */
val sampleNotifications = listOf(
    NotificationItemModel(
        id = "1",
        category = "Jadwal Posyandu",
        title = "Jadwal Posyandu Melati besok di RW 02 Ambarketawang",
        description = "Penimbangan rutin anak & pemberian vitamin A dimulai pukul 08:00 WIB di Balai Desa.",
        time = "10 menit yang lalu",
        isUnread = true,
        icon = Icons.Default.CalendarToday,
        categoryColor = NotificationCalendarGreen,
        iconBgColor = NotificationCalendarGreenBg
    ),
    NotificationItemModel(
        id = "2",
        category = "Peringatan Stunting",
        title = "Peringatan Risiko Stunting: Bagas Dwi Saputra",
        description = "Tinggi badan di bawah kurva KMS. Perlu verifikasi pengukuran dan intervensi PMT protein hewani.",
        time = "25 menit yang lalu",
        isUnread = true,
        icon = Icons.Default.PriorityHigh,
        categoryColor = NotificationRed,
        iconBgColor = NotificationRedBg
    ),
    NotificationItemModel(
        id = "3",
        category = "Kunjungan Rumah",
        title = "Pengingat Kunjungan: Keenan Arkana Wijaya",
        description = "Jadwal kunjungan rumah evaluasi nafsu makan dan PMT di RT 05 / RW 04 Patukan hari ini.",
        time = "1 jam yang lalu",
        isUnread = true,
        icon = Icons.Default.LocationOn,
        categoryColor = NotificationOrange,
        iconBgColor = NotificationOrangeBg
    ),
    NotificationItemModel(
        id = "4",
        category = "Update Bidan",
        title = "Laporan Bulanan Divalidasi Bidan Puskesmas",
        description = "Laporan capaian penimbangan & pengukuran anak Kapanewon Gamping divalidasi Bidan Rahmawati.",
        time = "2 jam yang lalu",
        isUnread = true,
        icon = Icons.AutoMirrored.Filled.TrendingUp,
        categoryColor = NotificationTosca,
        iconBgColor = NotificationToscaBg
    ),
    NotificationItemModel(
        id = "5",
        category = "Peringatan Pemeriksaan",
        title = "Pemeriksaan Susulan: Rafka Aditya Pratama",
        description = "Bayi usia 4 bulan lompat jadwal penimbangan bulan ini di Posyandu Anggrek Gejawan.",
        time = "3 jam yang lalu",
        isUnread = false,
        icon = Icons.Default.PriorityHigh,
        categoryColor = NotificationRed,
        iconBgColor = NotificationRedBg
    ),
    NotificationItemModel(
        id = "6",
        category = "Jadwal Imunisasi",
        title = "Jadwal Imunisasi MR / Campak Lanjutan",
        description = "Imunisasi lanjutan untuk anak 18 bulan akan dilaksanakan Rabu di Puskesmas Gamping I.",
        time = "5 jam yang lalu",
        isUnread = false,
        icon = Icons.Default.CalendarToday,
        categoryColor = NotificationCalendarGreen,
        iconBgColor = NotificationCalendarGreenBg
    ),
    NotificationItemModel(
        id = "7",
        category = "Edukasi Gizi",
        title = "Penyuluhan MPASI Kaya Protein Hewani",
        description = "Materi edukasi baru untuk pencegahan anemia & stunting pada bayi 6-24 bulan sudah tersedia.",
        time = "Kemarin, 14:30",
        isUnread = false,
        icon = Icons.Default.Info,
        categoryColor = NotificationTosca,
        iconBgColor = NotificationToscaBg
    ),
    NotificationItemModel(
        id = "8",
        category = "Kunjungan Rumah",
        title = "Kunjungan Anak Demam: Naura Callista Dewi",
        description = "Kader Wiwik telah menginput laporan pemantauan kondisi anak demam di RT 04 / RW 05 Kluwih.",
        time = "Kemarin, 11:15",
        isUnread = false,
        icon = Icons.Default.LocationOn,
        categoryColor = NotificationOrange,
        iconBgColor = NotificationOrangeBg
    ),
    NotificationItemModel(
        id = "9",
        category = "Info Distribusi",
        title = "Stok Kapsul Vitamin A & Obat Cacing Tiba",
        description = "Kapsul Vitamin A merah & biru serta tablet cacing dapat diambil kader di Puskesmas Gamping I.",
        time = "Kemarin, 09:00",
        isUnread = false,
        icon = Icons.Default.Info,
        categoryColor = NotificationTosca,
        iconBgColor = NotificationToscaBg
    ),
    NotificationItemModel(
        id = "10",
        category = "Peringatan Pemeriksaan",
        title = "Peringatan Berat Badan Berlebih: Gibran Alvaro",
        description = "BB anak di atas kurva standar (Risiko Gizi Lebih). Diperlukan edukasi porsi makan & aktivitas.",
        time = "2 hari yang lalu",
        isUnread = false,
        icon = Icons.Default.PriorityHigh,
        categoryColor = NotificationRed,
        iconBgColor = NotificationRedBg
    ),
    NotificationItemModel(
        id = "11",
        category = "Jadwal Posyandu",
        title = "Jadwal Posyandu Mawar Mejing Lor",
        description = "Pelaksanaan penimbangan & pencatatan KMS anak RT 01 / RW 05 Ambarketawang.",
        time = "2 hari yang lalu",
        isUnread = false,
        icon = Icons.Default.CalendarToday,
        categoryColor = NotificationCalendarGreen,
        iconBgColor = NotificationCalendarGreenBg
    ),
    NotificationItemModel(
        id = "12",
        category = "Update Sistem",
        title = "Pembaruan Aplikasi SiKumbang Madu v1.2",
        description = "Fitur Peta Sebaran Wilayah dan Integrasi Navigasi Google Maps kini dapat digunakan.",
        time = "3 hari yang lalu",
        isUnread = false,
        icon = Icons.Default.Info,
        categoryColor = NotificationTosca,
        iconBgColor = NotificationToscaBg
    ),
    NotificationItemModel(
        id = "13",
        category = "Update Bidan",
        title = "Data Imunisasi Salsabila Azzahra Terverifikasi",
        description = "Riwayat imunisasi Polio & DPT-HB-Hib telah dicatat dan diverifikasi di sistem e-PPGBM.",
        time = "4 hari yang lalu",
        isUnread = false,
        icon = Icons.AutoMirrored.Filled.TrendingUp,
        categoryColor = NotificationOrange,
        iconBgColor = NotificationOrangeBg
    ),
    NotificationItemModel(
        id = "14",
        category = "Kunjungan Rumah",
        title = "Jadwal Kunjungan: Zidan Pradipta Mahendra",
        description = "Tindak lanjut kunjungan rumah kasus nafsu makan menurun di RT 02 / RW 02 Tlogo.",
        time = "5 hari yang lalu",
        isUnread = false,
        icon = Icons.Default.LocationOn,
        categoryColor = NotificationOrange,
        iconBgColor = NotificationOrangeBg
    ),
    NotificationItemModel(
        id = "15",
        category = "Jadwal Posyandu",
        title = "Rapat Koordinasi Kader Posyandu Gamping",
        description = "Rapat evaluasi bulanan penanganan stunting dilaksanakan Kamis di Aula Puskesmas Gamping 1.",
        time = "1 minggu yang lalu",
        isUnread = false,
        icon = Icons.Default.CalendarToday,
        categoryColor = NotificationCalendarGreen,
        iconBgColor = NotificationCalendarGreenBg
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    onBackClick: () -> Unit = {},
    onItemClick: (NotificationItemModel) -> Unit = {}
) {
    var selectedFilter by remember { mutableStateOf("Semua") }
    var liveNotifications by remember { mutableStateOf<List<NotificationItemModel>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        isLoading = true
        val built = mutableListOf<NotificationItemModel>()

        // 1. Jadwal Kunjungan khusus kader ini dari Bidan (/api/kunjungan)
        com.example.sikumbangmadu_kader.data.repository.AppRepository.getVisits().onSuccess { visits ->
            visits.take(10).forEach { v ->
                val rawDate = v.tanggalKunjungan?.take(10) ?: "-"
                val waktu = if (!v.waktuMulai.isNullOrBlank()) " (${v.waktuMulai.take(5)} - ${v.waktuSelesai?.take(5) ?: ""})" else ""
                val bidanName = v.bidan?.name ?: "Bidan Pembina"
                val lokasi = v.lokasi ?: v.posyandu?.namaPosyandu ?: "Posyandu"
                val isTerjadwal = v.status.equals("terjadwal", ignoreCase = true)
                built.add(
                    NotificationItemModel(
                        id = "visit_${v.id?.asString ?: rawDate}",
                        category = "Jadwal Posyandu",
                        title = "Jadwal Kunjungan: $lokasi",
                        description = "${v.keterangan ?: "Penimbangan & pemantauan rutin"} • Ditugaskan oleh $bidanName ($rawDate$waktu)",
                        time = rawDate,
                        isUnread = isTerjadwal,
                        icon = Icons.Default.CalendarToday,
                        categoryColor = NotificationCalendarGreen,
                        iconBgColor = NotificationCalendarGreenBg
                    )
                )
            }
        }

        // 2. Status Pemeriksaan & Validasi Bidan (/api/pemeriksaan)
        com.example.sikumbangmadu_kader.data.repository.AppRepository.getExaminations().onSuccess { exams ->
            exams.take(8).forEach { e ->
                val anakNama = e.anak?.name ?: e.childName ?: "Anak"
                val rawDate = e.date?.take(10) ?: "-"
                val validasi = e.statusValidasi?.lowercase() ?: "menunggu"
                val statusLabel = when (validasi) {
                    "disetujui" -> "Pemeriksaan $anakNama Divalidasi Bidan"
                    "ditolak" -> "Perlu Perbaikan Data: $anakNama"
                    else -> "Menunggu Validasi Bidan: $anakNama"
                }
                val isAlert = validasi == "ditolak" || e.statusGiziKms.equals("buruk", ignoreCase = true) || e.statusGiziKms.equals("kurang", ignoreCase = true)
                built.add(
                    NotificationItemModel(
                        id = "exam_${e.id?.asString ?: rawDate}",
                        category = if (isAlert) "Peringatan Pemeriksaan" else "Update Bidan",
                        title = statusLabel,
                        description = "BB: ${e.weightKg ?: "-"} kg, TB: ${e.heightCm ?: "-"} cm • Status Gizi: ${e.statusGiziKms ?: "Normal"}",
                        time = rawDate,
                        isUnread = validasi == "menunggu" || validasi == "ditolak",
                        icon = if (isAlert) Icons.Default.PriorityHigh else Icons.AutoMirrored.Filled.TrendingUp,
                        categoryColor = if (isAlert) NotificationRed else NotificationTosca,
                        iconBgColor = if (isAlert) NotificationRedBg else NotificationToscaBg
                    )
                )
            }
        }

        // 3. Anak dengan status gizi kurang/buruk (/api/anak)
        com.example.sikumbangmadu_kader.data.repository.AppRepository.getChildren().onSuccess { children ->
            children.filter {
                val sg = it.statusGizi?.lowercase() ?: ""
                sg == "kurang" || sg == "buruk" || sg == "risiko" || sg == "peringatan"
            }.take(5).forEach { c ->
                built.add(
                    NotificationItemModel(
                        id = "child_${c.id?.asString}",
                        category = "Peringatan Gizi",
                        title = "Pantauan Gizi: ${c.name ?: "Anak"}",
                        description = "Status gizi terakhir: ${c.statusGizi}. Perlu pemantauan berkala dan koordinasi dengan Bidan.",
                        time = "Aktif",
                        isUnread = true,
                        icon = Icons.Default.PriorityHigh,
                        categoryColor = NotificationOrange,
                        iconBgColor = NotificationOrangeBg
                    )
                )
            }
        }

        liveNotifications = built
        isLoading = false
    }

    val filterOptions = listOf("Semua", "Penting", "Jadwal", "Gizi")
    val sourceNotifications = liveNotifications

    // Filter daftar notifikasi sesuai opsi yang dipilih
    val filteredNotifications = remember(selectedFilter, sourceNotifications) {
        when (selectedFilter) {
            "Penting" -> sourceNotifications.filter { it.category.contains("Peringatan") || it.category.contains("Stunting") || it.isUnread }
            "Jadwal" -> sourceNotifications.filter { it.category.contains("Jadwal") || it.category.contains("Posyandu") || it.category.contains("Imunisasi") }
            "Gizi" -> sourceNotifications.filter { it.category.contains("Gizi") || it.category.contains("Bidan") || it.category.contains("Edukasi") || it.category.contains("Distribusi") }
            else -> sourceNotifications
        }
    }

    Scaffold(
        topBar = {
            NotificationTopBar(onBackClick = onBackClick)
        },
        containerColor = com.example.sikumbangmadu_kader.data.AppPreferences.greenScreenBg()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 2. Filter Chips Section
            NotificationFilterSection(
                filterOptions = filterOptions,
                selectedFilter = selectedFilter,
                onFilterSelected = { selectedFilter = it }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 3. Notification List
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator(color = Color.White)
                }
            } else {
                NotificationList(
                    notifications = filteredNotifications,
                    onItemClick = onItemClick
                )
            }
        }
    }
}

/**
 * 1. TopBar (NotificationTopBar)
 * Ikon panah kembali (kiri) dan teks "Notifikasi" (warna hijau tua, tebal).
 */
@Composable
fun NotificationTopBar(
    onBackClick: () -> Unit
) {
    SiKumbangTopBar(
        title = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Notifikasi", "Notifications"),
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

/**
 * 2. Filter Chips (NotificationFilterSection)
 * LazyRow untuk filter: "Semua" (aktif, latar hijau mint, teks hijau pekat), "Penting", "Jadwal", "Gizi".
 */
@Composable
fun NotificationFilterSection(
    filterOptions: List<String>,
    selectedFilter: String,
    onFilterSelected: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(filterOptions) { filter ->
            val isSelected = filter == selectedFilter
            val chipBgColor = if (isSelected) Color(0xFF86EFAC) else Color(0xFF337956)
            val chipTextColor = if (isSelected) Color(0xFF144D36) else Color.White

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(chipBgColor)
                    .clickable { onFilterSelected(filter) }
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = filter,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = chipTextColor
                )
            }
        }
    }
}

/**
 * 3. Daftar Notifikasi (NotificationList menggunakan LazyColumn)
 */
@Composable
fun NotificationList(
    notifications: List<NotificationItemModel>,
    onItemClick: (NotificationItemModel) -> Unit
) {
    if (notifications.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsNone,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = NotificationSoftGray.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Belum ada notifikasi di kategori ini",
                    fontSize = 14.sp,
                    color = NotificationSoftGray,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(notifications, key = { it.id }) { item ->
                NotificationItem(
                    item = item,
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

/**
 * Komponen Reusable NotificationItem
 * Card putih dengan bayangan/border sangat halus.
 * Struktur Item:
 * Kiri: Ikon dalam lingkaran berwarna.
 * Tengah/Kanan (Kolom): Label kategori (teks kecil berwarna), Judul (bold), Deskripsi (abu-abu), Waktu (abu-abu, kecil).
 * Kanan Atas: Titik kecil (indikator unread) berwarna hijau.
 */
@Composable
fun NotificationItem(
    item: NotificationItemModel,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEDF2F7)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Ikon Lingkaran Berwarna
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(item.iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.category,
                    tint = item.categoryColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Kolom Konten Tengah/Kanan
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Label Kategori (Teks kecil berwarna)
                Text(
                    text = item.category,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = item.categoryColor
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Judul Notifikasi (Bold)
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = NotificationDarkText,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Deskripsi (Abu-abu)
                Text(
                    text = item.description,
                    fontSize = 12.sp,
                    color = NotificationSoftGray,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Waktu (Abu-abu, kecil di bawah)
                Text(
                    text = item.time,
                    fontSize = 11.sp,
                    color = NotificationSoftGray
                )
            }

            // Indikator Belum Dibaca / Unread (Titik kecil berwarna hijau di kanan atas)
            if (item.isUnread) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(NotificationUnreadDot)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun NotificationScreenPreview() {
    SiKumbangMadu_KaderTheme {
        NotificationScreen()
    }
}
