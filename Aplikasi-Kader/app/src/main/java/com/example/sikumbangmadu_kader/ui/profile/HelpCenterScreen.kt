package com.example.sikumbangmadu_kader.ui.profile

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
private val ToscaGreen = Color(0xFF00A878)
private val LightBg = Color(0xFFF4FAF6)
private val DarkText = Color(0xFF1E293B)
private val SoftGrayText = Color(0xFF64748B)

data class FaqModel(
    val question: String,
    val answer: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpCenterScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onContactAdminClick: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }

    val dummyFaqs = remember {
        listOf(
            FaqModel(
                question = "Bagaimana cara mengubah data anak yang salah input?",
                answer = "Anda dapat membuka menu 'Daftar Data Anak', pilih nama anak yang ingin diubah, lalu tekan ikon pensil/edit di pojok kanan atas untuk memperbarui data."
            ),
            FaqModel(
                question = "Apa yang harus dilakukan jika lupa kata sandi?",
                answer = "Di halaman Login, tekan tombol 'Lupa Kata Sandi?' atau hubungi Admin Puskesmas setempat untuk mengatur ulang kata sandi akun Kader Anda."
            ),
            FaqModel(
                question = "Bagaimana cara melihat grafik pertumbuhan bulan lalu?",
                answer = "Buka menu 'Daftar Data Anak', pilih profil anak, lalu buka halaman 'Riwayat Pemeriksaan'. Grafik pertumbuhan akan otomatis menampilkan tren perkembangan anak."
            )
        )
    }

    val filteredFaqs = dummyFaqs.filter {
        it.question.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            HelpCenterTopBar(onBackClick = onBackClick)
        },
        bottomBar = {
            ContactAdminSection(onContactAdminClick = onContactAdminClick)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LightBg)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 2. Header & Search Bar
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Ada yang bisa kami bantu?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari topik bantuan...", color = Color.Gray, fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Pencarian Bantuan",
                            tint = PrimaryGreen
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. Daftar FAQ (Pertanyaan Sering Diajukan)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Pertanyaan Sering Diajukan (FAQ)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SoftGrayText,
                    modifier = Modifier.padding(start = 4.dp)
                )

                filteredFaqs.forEach { faq ->
                    FaqItem(faq = faq)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ----------------------------------------------------
// 1. TopBar (HelpCenterTopBar)
// ----------------------------------------------------
@Composable
fun HelpCenterTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SiKumbangTopBar(
        title = "Pusat Bantuan",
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
// 3. Reusable FaqItem Component (Expandable)
// ----------------------------------------------------
@Composable
fun FaqItem(
    faq: FaqModel,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = faq.question,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkText,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Buka Jawaban",
                    tint = PrimaryGreen
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Text(
                    text = faq.answer,
                    fontSize = 13.sp,
                    color = SoftGrayText,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
    }
}

// ----------------------------------------------------
// 4. Tombol Hubungi Admin Section
// ----------------------------------------------------
@Composable
fun ContactAdminSection(
    onContactAdminClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    fun openWhatsAppBidan() {
        val message = "Halo Bidan Rahmawati, saya Kader Sumiati dari Posyandu Gamping. Saya ingin berkonsultasi mengenai data anak."
        val url = "https://api.whatsapp.com/send?phone=6281234567890&text=${Uri.encode(message)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Membuka WhatsApp Bidan Rahmawati (Puskesmas Gamping 1)", Toast.LENGTH_SHORT).show()
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 8.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = { openWhatsAppBidan() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ToscaGreen)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = "Hubungi Bidan",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hubungi Bidan Pembina (WhatsApp)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HelpCenterScreenPreview() {
    SiKumbangMadu_KaderTheme {
        HelpCenterScreen()
    }
}
