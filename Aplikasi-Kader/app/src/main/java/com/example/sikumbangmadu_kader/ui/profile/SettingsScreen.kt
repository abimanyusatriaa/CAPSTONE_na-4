package com.example.sikumbangmadu_kader.ui.profile

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.ui.unit.sp
import com.example.sikumbangmadu_kader.ui.components.SiKumbangTopBar
import com.example.sikumbangmadu_kader.ui.theme.SiKumbangMadu_KaderTheme

// Palet Warna
private val PrimaryGreen = Color(0xFF0D6840)
private val LightBg = Color(0xFFF4FAF6)
private val DarkText = Color(0xFF1E293B)
private val SoftGrayText = Color(0xFF64748B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onThemeClick: () -> Unit = {},
    onClearCacheClick: () -> Unit = {},
    onRateAppClick: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = com.example.sikumbangmadu_kader.data.AppPreferences
    val bgColor = prefs.lightScreenBg()
    val cardColor = prefs.cardBg()
    val borderColor = prefs.cardBorder()
    val dividerColor = prefs.dividerColor()
    val primaryText = prefs.textPrimary()
    val secondaryText = prefs.textSecondary()
    val accent = prefs.accentGreen()

    // State Switch Notifikasi & Dialog Tema
    var isScheduleNotificationEnabled by remember { mutableStateOf(true) }
    var isDataUpdateNotificationEnabled by remember { mutableStateOf(true) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var cacheCleared by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        val currentMode = prefs.themeMode
        val options = listOf(
            Triple("system", prefs.tr("Ikuti Sistem", "Follow System"), prefs.tr("Menyesuaikan tema perangkat", "Match device theme")),
            Triple("light", prefs.tr("Mode Terang", "Light Mode"), prefs.tr("Tampilan cerah standar", "Bright standard appearance")),
            Triple("dark", prefs.tr("Mode Gelap", "Dark Mode"), prefs.tr("Nyaman di mata saat malam", "Comfortable in low light"))
        )

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = cardColor,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = prefs.tr("Pilih Tema Aplikasi", "Select App Theme"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { (modeKey, label, desc) ->
                        val selected = currentMode == modeKey
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) accent.copy(alpha = 0.14f) else Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) accent else borderColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    prefs.setThemeMode(context, modeKey)
                                    showThemeDialog = false
                                    android.widget.Toast.makeText(
                                        context,
                                        prefs.tr("Tema diubah ke $label", "Theme changed to $label"),
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) accent else primaryText
                                    )
                                    Text(
                                        text = desc,
                                        fontSize = 11.sp,
                                        color = secondaryText
                                    )
                                }
                                androidx.compose.material3.RadioButton(
                                    selected = selected,
                                    onClick = {
                                        prefs.setThemeMode(context, modeKey)
                                        showThemeDialog = false
                                    },
                                    colors = androidx.compose.material3.RadioButtonDefaults.colors(
                                        selectedColor = accent,
                                        unselectedColor = secondaryText
                                    )
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showThemeDialog = false }) {
                    Text(prefs.tr("Tutup", "Close"), color = accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            SettingsTopBar(onBackClick = onBackClick)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 2. Bagian Tampilan (DisplaySection)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsCategoryLabel(prefs.tr("TAMPILAN", "APPEARANCE"))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    SettingsArrowItem(
                        icon = Icons.Default.DarkMode,
                        title = prefs.tr("Tema Aplikasi", "App Theme"),
                        subtitle = prefs.themeLabel(),
                        onClick = {
                            showThemeDialog = true
                            onThemeClick()
                        }
                    )
                }
            }

            // 3. Bagian Notifikasi (NotificationSection)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsCategoryLabel(prefs.tr("NOTIFIKASI", "NOTIFICATIONS"))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSwitchItem(
                            icon = Icons.Default.Notifications,
                            title = prefs.tr("Pengingat Jadwal Posyandu", "Posyandu Schedule Reminder"),
                            isChecked = isScheduleNotificationEnabled,
                            onCheckedChange = { isScheduleNotificationEnabled = it }
                        )

                        HorizontalDivider(
                            color = dividerColor,
                            thickness = 1.dp,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        SettingsSwitchItem(
                            icon = Icons.Default.Sync,
                            title = prefs.tr("Notifikasi Pembaruan Data", "Data Update Notifications"),
                            isChecked = isDataUpdateNotificationEnabled,
                            onCheckedChange = { isDataUpdateNotificationEnabled = it }
                        )
                    }
                }
            }

            // 4. Bagian Penyimpanan (StorageSection)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsCategoryLabel(prefs.tr("PENYIMPANAN & DATA", "STORAGE & DATA"))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    SettingsActionItem(
                        icon = Icons.Default.CleaningServices,
                        title = prefs.tr("Bersihkan Cache", "Clear Cache"),
                        subtitle = if (cacheCleared) prefs.tr("0 MB (Cache bersih)", "0 MB (Cache cleared)") else prefs.tr("Bersihkan file sementara", "Clear temporary files"),
                        onClick = {
                            try {
                                context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                            } catch (_: Exception) {}
                            cacheCleared = true
                            android.widget.Toast.makeText(
                                context,
                                prefs.tr("Cache aplikasi berhasil dibersihkan!", "App cache cleared!"),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                            onClearCacheClick()
                        }
                    )
                }
            }

            // 5. Bagian Lainnya (OtherSection)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsCategoryLabel(prefs.tr("LAINNYA", "OTHERS"))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    SettingsArrowItem(
                        icon = Icons.Default.Star,
                        title = prefs.tr("Beri Penilaian Aplikasi", "Rate Application"),
                        subtitle = null,
                        onClick = {
                            android.widget.Toast.makeText(
                                context,
                                prefs.tr("Terima kasih telah menggunakan SiKumbang Madu!", "Thank you for using SiKumbang Madu!"),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                            onRateAppClick()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ----------------------------------------------------
// 1. TopBar (SettingsTopBar)
// ----------------------------------------------------
@Composable
fun SettingsTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SiKumbangTopBar(
        title = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Pengaturan", "Settings"),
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
// Reusable Component: SettingsArrowItem (Dengan Subtitle & Panah Kanan)
// ----------------------------------------------------
@Composable
fun SettingsArrowItem(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryText = com.example.sikumbangmadu_kader.data.AppPreferences.textPrimary()
    val secondaryText = com.example.sikumbangmadu_kader.data.AppPreferences.textSecondary()
    val accent = com.example.sikumbangmadu_kader.data.AppPreferences.accentGreen()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = primaryText,
            modifier = Modifier.weight(1f)
        )

        if (subtitle != null) {
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = secondaryText,
                modifier = Modifier.padding(end = 8.dp)
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Buka $title",
            tint = secondaryText
        )
    }
}

// ----------------------------------------------------
// Reusable Component: SettingsSwitchItem (Dengan Toggle Switch)
// ----------------------------------------------------
@Composable
fun SettingsSwitchItem(
    icon: ImageVector,
    title: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryText = com.example.sikumbangmadu_kader.data.AppPreferences.textPrimary()
    val accent = com.example.sikumbangmadu_kader.data.AppPreferences.accentGreen()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = primaryText,
            modifier = Modifier.weight(1f)
        )

        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PrimaryGreen,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFCBD5E1)
            )
        )
    }
}

// ----------------------------------------------------
// Reusable Component: SettingsActionItem (Satu Baris Clickable)
// ----------------------------------------------------
@Composable
fun SettingsActionItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryText = com.example.sikumbangmadu_kader.data.AppPreferences.textPrimary()
    val secondaryText = com.example.sikumbangmadu_kader.data.AppPreferences.textSecondary()
    val accent = com.example.sikumbangmadu_kader.data.AppPreferences.accentGreen()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = secondaryText,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun SettingsCategoryLabel(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = SoftGrayText,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SettingsScreenPreview() {
    SiKumbangMadu_KaderTheme {
        SettingsScreen()
    }
}
