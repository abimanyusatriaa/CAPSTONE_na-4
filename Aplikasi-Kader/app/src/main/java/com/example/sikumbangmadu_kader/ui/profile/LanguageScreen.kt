package com.example.sikumbangmadu_kader.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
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
fun LanguageScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val selectedCode = com.example.sikumbangmadu_kader.data.AppPreferences.languageCode
    val bgColor = com.example.sikumbangmadu_kader.data.AppPreferences.lightScreenBg()
    val cardColor = com.example.sikumbangmadu_kader.data.AppPreferences.cardBg()
    val borderColor = com.example.sikumbangmadu_kader.data.AppPreferences.cardBorder()
    val dividerColor = com.example.sikumbangmadu_kader.data.AppPreferences.dividerColor()
    val secondaryText = com.example.sikumbangmadu_kader.data.AppPreferences.textSecondary()

    Scaffold(
        modifier = modifier,
        topBar = {
            LanguageTopBar(onBackClick = onBackClick)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = com.example.sikumbangmadu_kader.data.AppPreferences.tr(
                    "Pilih Bahasa Aplikasi",
                    "Select Application Language"
                ),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = secondaryText,
                modifier = Modifier.padding(start = 4.dp)
            )

            // Card Container Pilihan Bahasa
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Opsi 1: Bahasa Indonesia
                    LanguageOptionItem(
                        title = "Bahasa Indonesia",
                        isSelected = selectedCode == "id",
                        onClick = {
                            com.example.sikumbangmadu_kader.data.AppPreferences.setLanguage(context, "id")
                            android.widget.Toast.makeText(
                                context,
                                "Bahasa aplikasi diubah ke Bahasa Indonesia",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    )

                    HorizontalDivider(
                        color = dividerColor,
                        thickness = 1.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    // Opsi 2: English (Inggris)
                    LanguageOptionItem(
                        title = "English (Inggris)",
                        isSelected = selectedCode == "en",
                        onClick = {
                            com.example.sikumbangmadu_kader.data.AppPreferences.setLanguage(context, "en")
                            android.widget.Toast.makeText(
                                context,
                                "App language changed to English",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

// ----------------------------------------------------
// 1. TopBar (LanguageTopBar)
// ----------------------------------------------------
@Composable
fun LanguageTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SiKumbangTopBar(
        title = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Bahasa", "Language"),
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
// 2. Reusable Item Bahasa (LanguageOptionItem)
// ----------------------------------------------------
@Composable
fun LanguageOptionItem(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryText = com.example.sikumbangmadu_kader.data.AppPreferences.textPrimary()
    val accent = com.example.sikumbangmadu_kader.data.AppPreferences.accentGreen()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) accent else primaryText
        )

        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Terpilih",
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun LanguageScreenPreview() {
    SiKumbangMadu_KaderTheme {
        LanguageScreen()
    }
}
