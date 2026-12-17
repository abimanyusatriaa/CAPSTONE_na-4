package com.example.sikumbangmadu_kader.ui.profile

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.sikumbangmadu_kader.ui.components.SiKumbangBottomBar
import com.example.sikumbangmadu_kader.ui.components.SiKumbangTopBar
import com.example.sikumbangmadu_kader.ui.theme.SiKumbangMadu_KaderTheme

// Palet Warna Profil
private val ProfilePrimaryGreen = Color(0xFF0D6840)
private val ProfileTosca = Color(0xFF00A878)
private val ProfileBadgeBg = Color(0xFFE6F4EA)
private val ProfileLightBg = Color(0xFFF4FAF6)
private val ProfileDarkText = Color(0xFF1E293B)
private val ProfileSoftGray = Color(0xFF64748B)
private val ProfileRedAlert = Color(0xFFEF4444)
private val ProfileRedAlertBg = Color(0xFFFEE2E2)

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    onNavigateToTab: (Int) -> Unit = {},
    onDataPribadiClick: () -> Unit = {},
    onBahasaClick: () -> Unit = {},
    onKeamananAkunClick: () -> Unit = {},
    onPengaturanClick: () -> Unit = {},
    onPusatBantuanClick: () -> Unit = {},
    onKebijakanPrivasiClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {}
) {
    var showLogoutDialog by remember { mutableStateOf(false) }

    // Ambil profil terbaru dari backend API /api/me
    LaunchedEffect(Unit) {
        if (com.example.sikumbangmadu_kader.data.repository.AppRepository.loggedInUser == null) {
            com.example.sikumbangmadu_kader.data.repository.AppRepository.getMe()
        }
    }

    val currentUser = com.example.sikumbangmadu_kader.data.repository.AppRepository.loggedInUser
    val userName = currentUser?.name ?: "Kader Posyandu"
    val posyanduName = currentUser?.posyandu?.namaPosyandu ?: "Posyandu Melati"
    val roleLabel = if (currentUser?.role.equals("bidan", ignoreCase = true)) "Bidan Pembina" else "Kader Posyandu"
    val userIdentifier = currentUser?.nik?.takeIf { it.isNotBlank() }
        ?: currentUser?.email
        ?: "ID-${currentUser?.id ?: "-"}"

    // Dialog Konfirmasi Keluar (Logout)
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Logout",
                    tint = ProfileRedAlert,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Konfirmasi Keluar", "Confirm Logout"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = com.example.sikumbangmadu_kader.data.AppPreferences.textPrimary()
                )
            },
            text = {
                Text(
                    text = com.example.sikumbangmadu_kader.data.AppPreferences.tr(
                        "Apakah Anda yakin ingin keluar dari akun ini? Anda perlu memasukkan email dan kata sandi kembali untuk masuk.",
                        "Are you sure you want to log out? You will need to re-enter your email and password to sign in."
                    ),
                    fontSize = 14.sp,
                    color = com.example.sikumbangmadu_kader.data.AppPreferences.textSecondary()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogoutClick()
                    }
                ) {
                    Text(
                        text = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Keluar", "Logout"),
                        color = ProfileRedAlert,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false }
                ) {
                    Text(
                        text = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Batal", "Cancel"),
                        color = com.example.sikumbangmadu_kader.data.AppPreferences.accentGreen(),
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            containerColor = com.example.sikumbangmadu_kader.data.AppPreferences.cardBg(),
            shape = RoundedCornerShape(20.dp)
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            ProfileTopBar()
        },
        bottomBar = {
            ProfileBottomBar(
                selectedTab = 4,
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 2. Info Pengguna
            UserInfoSection(
                name = userName,
                subtitle = "$roleLabel • $posyanduName",
                onEditClick = onDataPribadiClick
            )

            // 3. Card Verifikasi
            VerificationBadge(
                statusText = if (currentUser?.statusAktif.equals("aktif", ignoreCase = true) || currentUser != null)
                    com.example.sikumbangmadu_kader.data.AppPreferences.tr("Kader Aktif Terverifikasi", "Verified Active Cadre")
                else
                    com.example.sikumbangmadu_kader.data.AppPreferences.tr("Tenaga Kesehatan Terverifikasi", "Verified Health Worker"),
                identifierText = userIdentifier,
                onClick = onDataPribadiClick
            )

            // 4. Menu Pengaturan
            MenuSection(
                onDataPribadiClick = onDataPribadiClick,
                onBahasaClick = onBahasaClick,
                onKeamananAkunClick = onKeamananAkunClick,
                onPengaturanClick = onPengaturanClick,
                onPusatBantuanClick = onPusatBantuanClick,
                onKebijakanPrivasiClick = onKebijakanPrivasiClick
            )

            // 5. Tombol Keluar & Versi (Memicu AlertDialog)
            LogoutSection(onLogoutClick = { showLogoutDialog = true })

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

// ----------------------------------------------------
// 1. TopBar (ProfileTopBar)
// ----------------------------------------------------
@Composable
fun ProfileTopBar(modifier: Modifier = Modifier) {
    SiKumbangTopBar(
        title = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Profil Saya", "My Profile"),
        modifier = modifier
    )
}

// ----------------------------------------------------
// 2. Info Pengguna (UserInfoSection)
// ----------------------------------------------------
@Composable
fun UserInfoSection(
    name: String = "Kader Posyandu",
    subtitle: String = "Kader Posyandu • Posyandu Melati",
    onEditClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Foto Profil Bulat dengan Ikon Pensil Edit
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, Color(0xFF86EFAC), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Foto Profil",
                    tint = Color(0xFF144D36),
                    modifier = Modifier.size(54.dp)
                )
            }

            // Tombol Edit Pensil Bulat
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF249D57))
                    .clickable { onEditClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit Foto Profil",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Nama & Subtitle
        Text(
            text = name,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = Color(0xFFE2F2E9),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

// ----------------------------------------------------
// 3. Card Verifikasi (VerificationBadge)
// ----------------------------------------------------
@Composable
fun VerificationBadge(
    statusText: String = "Tenaga Kesehatan Terverifikasi",
    identifierText: String = "-",
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = com.example.sikumbangmadu_kader.data.AppPreferences.cardBg()),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Centang Terverifikasi
            Icon(
                imageVector = Icons.Default.Verified,
                contentDescription = "Terverifikasi",
                tint = Color(0xFF249D57),
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statusText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.example.sikumbangmadu_kader.data.AppPreferences.textPrimary()
                )
                Text(
                    text = identifierText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = com.example.sikumbangmadu_kader.data.AppPreferences.textSecondary()
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Detail",
                tint = Color(0xFF64748B)
            )
        }
    }
}

// ----------------------------------------------------
// 4. Menu Pengaturan (MenuSection)
// ----------------------------------------------------
@Composable
fun MenuSection(
    onDataPribadiClick: () -> Unit = {},
    onBahasaClick: () -> Unit = {},
    onKeamananAkunClick: () -> Unit = {},
    onPengaturanClick: () -> Unit = {},
    onPusatBantuanClick: () -> Unit = {},
    onKebijakanPrivasiClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val prefs = com.example.sikumbangmadu_kader.data.AppPreferences
        // Grup PENGATURAN AKUN
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = prefs.tr("PENGATURAN AKUN", "ACCOUNT SETTINGS"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE2F2E9),
                modifier = Modifier.padding(start = 4.dp)
            )

            ProfileMenuItem(
                icon = Icons.Default.Person,
                title = prefs.tr("Data Pribadi", "Personal Data"),
                onClick = onDataPribadiClick
            )
            ProfileMenuItem(
                icon = Icons.Default.Language,
                title = prefs.tr("Bahasa", "Language"),
                subtitle = if (prefs.isEnglish) "English" else "Indonesia",
                onClick = onBahasaClick
            )
            ProfileMenuItem(
                icon = Icons.Default.Lock,
                title = prefs.tr("Keamanan Akun", "Account Security"),
                onClick = onKeamananAkunClick
            )
            ProfileMenuItem(
                icon = Icons.Default.Settings,
                title = prefs.tr("Pengaturan", "Settings"),
                subtitle = prefs.themeLabel(),
                onClick = onPengaturanClick
            )
        }

        // Grup DUKUNGAN & HUKUM
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = prefs.tr("DUKUNGAN & HUKUM", "SUPPORT & LEGAL"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE2F2E9),
                modifier = Modifier.padding(start = 4.dp)
            )

            ProfileMenuItem(
                icon = Icons.AutoMirrored.Filled.HelpOutline,
                title = prefs.tr("Pusat Bantuan", "Help Center"),
                onClick = onPusatBantuanClick
            )
            ProfileMenuItem(
                icon = Icons.Default.Description,
                title = prefs.tr("Kebijakan Privasi", "Privacy Policy"),
                onClick = onKebijakanPrivasiClick
            )
        }
    }
}

// Reusable ProfileMenuItem Component
@Composable
fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = com.example.sikumbangmadu_kader.data.AppPreferences
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = prefs.cardBg()),
        border = androidx.compose.foundation.BorderStroke(1.dp, prefs.cardBorder()),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(prefs.accentGreen().copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = prefs.accentGreen(),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = prefs.textPrimary(),
                modifier = Modifier.weight(1f)
            )

            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = prefs.textSecondary(),
                    modifier = Modifier.padding(end = 8.dp)
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Buka $title",
                tint = ProfileSoftGray
            )
        }
    }
}

// ----------------------------------------------------
// 5. Tombol Keluar & Versi (LogoutSection)
// ----------------------------------------------------
@Composable
fun LogoutSection(
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Tombol Keluar Akun
        Button(
            onClick = onLogoutClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ProfileRedAlertBg,
                contentColor = ProfileRedAlert
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Keluar Akun",
                    tint = ProfileRedAlert,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Keluar Akun",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProfileRedAlert
                )
            }
        }

        // Teks Versi Aplikasi
        Text(
            text = "Versi 2.4.1 (Stable Build)",
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
    }
}

// ----------------------------------------------------
// 6. Bottom Navigation Bar (Profil Aktif)
// ----------------------------------------------------
@Composable
fun ProfileBottomBar(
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
fun ProfileScreenPreview() {
    SiKumbangMadu_KaderTheme {
        ProfileScreen()
    }
}
