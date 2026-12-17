package com.example.sikumbangmadu_kader.ui.theme

import androidx.compose.ui.graphics.Color

// === Palet Warna Resmi SiKumbangMadu Sesuai Prototype Figma ===
val AppBgGreen = Color(0xFF206745)         // Hijau background utama aplikasi (rich posyandu deep green)
val AppBgGreenDark = Color(0xFF164E34)     // Hijau gelap aksen / status bar
val AppTopBarBg = Color(0xFFE2F2E9)        // Hijau mint / sage pastel untuk TopBar & BottomBar
val AppTopBarTitle = Color(0xFF144D36)     // Hijau pekat kontras tinggi untuk judul TopBar
val AppPrimaryEmerald = Color(0xFF249D57)  // Hijau cerah untuk tombol simpan / aksi utama
val AppActivePill = Color(0xFF86EFAC)      // Hijau mint cerah untuk tab aktif BottomBar
val AppActivePillBg = Color(0xFFD1FAE5)    // Background kapsul tab aktif

// === Warna Kontras Teks & Konten (Readability Standar Tinggi) ===
// 1. Teks di atas kartu putih / container terang:
val CardDarkText = Color(0xFF1E293B)       // Hitam / Slate pekat (sangat mudah dibaca)
val CardSecondaryText = Color(0xFF475569)  // Abu-abu slate sedang
val CardMutedText = Color(0xFF94A3B8)      // Abu-abu muda untuk placeholder

// 2. Teks langsung di atas background hijau (AppBgGreen):
val TextOnGreenTitle = Color.White         // Putih bersih untuk judul utama di atas hijau
val TextOnGreenSub = Color(0xFFE2F2E9)     // Mint lembut cerah untuk subteks di atas hijau
val LinkOnGreen = Color(0xFF86EFAC)        // Hijau terang untuk tautan (misal: "Lihat Semua")

// 3. Card Input & Borders:
val CardContainerBg = Color.White
val CardFieldBg = Color(0xFFF8FAFC)
val CardBorderStroke = Color(0xFFE2E8F0)

// 4. Status Badges:
val StatusGreenText = Color(0xFF15803D)
val StatusGreenBg = Color(0xFFDCFCE7)
val StatusWarningText = Color(0xFFB45309)
val StatusWarningBg = Color(0xFFFEF3C7)
val StatusRiskText = Color(0xFFB91C1C)
val StatusRiskBg = Color(0xFFFEE2E2)

// Palet Bawaan (Kompatibilitas):
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)
val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)
val TealPrimary = Color(0xFF0D9488)
val TealDark = Color(0xFF115E59)
val TealAccent = Color(0xFF2DD4BF)
val StatusNormal = StatusGreenText
val StatusPantau = StatusWarningText
val StatusRisiko = StatusRiskText
val ButtonChatBg = Color(0xFFCCFBF1)
val TextPrimary = CardDarkText
val TextSecondary = CardSecondaryText
val TextMuted = CardMutedText
