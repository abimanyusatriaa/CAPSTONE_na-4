package com.example.sikumbangmadu_kader.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sikumbangmadu_kader.R

/**
 * TopBar seragam SiKumbangMadu dengan latar belakang gradien halus,
 * ornamen ambient glow, dan watermark logo maskot kumbang madu di background.
 * Judul ditampilkan jelas, tegas, dan berukuran lebih besar tanpa ikon samping.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiKumbangTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    val isDark = com.example.sikumbangmadu_kader.data.AppPreferences.isDarkTheme()
    val gradientColors = if (isDark) {
        listOf(Color(0xFF0F2920), Color(0xFF14352A))
    } else {
        listOf(Color(0xFFE8F6EE), Color(0xFFD2EEDC))
    }
    val titleColor = if (isDark) Color(0xFFECFDF5) else Color(0xFF144D36)
    val subtitleColor = if (isDark) Color(0xFF86EFAC) else Color(0xFF2E7D32)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 4.dp)
            .background(
                brush = Brush.verticalGradient(colors = gradientColors)
            )
    ) {
        // 1. Ornamen Lingkaran Halus (Efek Ambient & Depth)
        Box(
            modifier = Modifier
                .size(110.dp)
                .offset(x = (-25).dp, y = (-25).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (isDark) 0.08f else 0.35f))
        )
        Box(
            modifier = Modifier
                .size(90.dp)
                .align(Alignment.TopEnd)
                .offset(x = 25.dp, y = (-20).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (isDark) 0.06f else 0.25f))
        )

        // 2. Icon Maskot SiKumbang sebagai Background / Watermark Foto Header (Biar tidak polos)
        Image(
            painter = painterResource(id = R.drawable.logo_sikumbang_madu),
            contentDescription = "Background Maskot SiKumbang",
            contentScale = ContentScale.Fit,
            alpha = if (isDark) 0.12f else 0.20f,
            modifier = Modifier
                .align(Alignment.Center)
                .size(110.dp)
        )

        // 3. TopAppBar Transparan dengan Judul Bersih & Gede (Tanpa icon di sampingnya)
        CenterAlignedTopAppBar(
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        fontSize = if (subtitle != null) 20.sp else 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = subtitleColor
                        )
                    }
                }
            },
            navigationIcon = {
                if (navigationIcon != null) {
                    navigationIcon()
                }
            },
            actions = {
                if (actions != null) {
                    actions()
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = Color.Transparent
            )
        )
    }
}
