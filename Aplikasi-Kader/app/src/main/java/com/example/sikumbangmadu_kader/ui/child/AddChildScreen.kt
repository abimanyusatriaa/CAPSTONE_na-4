package com.example.sikumbangmadu_kader.ui.child

import android.Manifest
import android.app.DatePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sikumbangmadu_kader.data.DummyDataRepository
import com.example.sikumbangmadu_kader.ui.components.SiKumbangTopBar
import com.example.sikumbangmadu_kader.ui.theme.SiKumbangMadu_KaderTheme

// Palet Warna
private val PrimaryGreen = Color(0xFF249D57)
private val LightGreenBg = Color(0xFFEBF7F1)
private val InfoBannerBg = Color(0xFFE6F4EA)
private val SoftGrayText = Color(0xFF64748B)
private val DarkText = Color(0xFF1E293B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddChildScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onSaveClick: (ChildData) -> Unit = {}
) {
    // Default tanggal hari ini saat halaman dibuka
    val todayFormatted = remember {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        sdf.format(Date())
    }

    // State Form Data Pribadi
    var namaAnak by remember { mutableStateOf("") }
    var jenisKelamin by remember { mutableStateOf("Laki-laki") } // "Laki-laki" atau "Perempuan"
    var tanggalLahir by remember { mutableStateOf(todayFormatted) }
    var namaOrangTua by remember { mutableStateOf("") }
    var noTelpOrangTua by remember { mutableStateOf("") }

    // State Form Lokasi & Posyandu
    var kelurahan by remember { mutableStateOf("Ambarketawang") } // "Ambarketawang" / "Balecatur"
    var dusun by remember { mutableStateOf("") }
    var posyandu by remember { mutableStateOf("") }
    var rt by remember { mutableStateOf("") }
    var rw by remember { mutableStateOf("") }

    val context = LocalContext.current
    var isScanning by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    // DatePickerDialog untuk memilih tanggal lahir (maksimal hari ini, tidak boleh masa depan)
    val datePickerDialog = remember {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val cal = Calendar.getInstance()
                cal.set(year, month, dayOfMonth)
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                tanggalLahir = sdf.format(cal.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.maxDate = System.currentTimeMillis()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            isScanning = true
            processOcrImage(
                context = context,
                imageInput = tempCameraUri!!,
                onSuccess = { nama, jk, tgl, ortu, telp, posyanduResult, dusunResult ->
                    isScanning = false
                    if (!nama.isNullOrBlank()) namaAnak = nama
                    if (!jk.isNullOrBlank()) jenisKelamin = jk
                    if (!tgl.isNullOrBlank()) tanggalLahir = tgl
                    if (!ortu.isNullOrBlank()) namaOrangTua = ortu
                    if (!telp.isNullOrBlank()) noTelpOrangTua = telp
                    if (!posyanduResult.isNullOrBlank()) posyandu = posyanduResult
                    if (!dusunResult.isNullOrBlank()) dusun = dusunResult
                    Toast.makeText(context, "Data berhasil diisi dari foto kamera!", Toast.LENGTH_SHORT).show()
                },
                onError = { err ->
                    isScanning = false
                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    val launchCameraSafely = {
        try {
            val uri = createTempPictureUri(context)
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Tidak dapat membuka kamera: ${e.localizedMessage ?: "Terjadi kesalahan"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCameraSafely()
        } else {
            Toast.makeText(
                context,
                "Izin kamera dibutuhkan untuk memindai dokumen",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isScanning = true
            processOcrImage(
                context = context,
                imageInput = uri,
                onSuccess = { nama, jk, tgl, ortu, telp, posyanduResult, dusunResult ->
                    isScanning = false
                    if (!nama.isNullOrBlank()) namaAnak = nama
                    if (!jk.isNullOrBlank()) jenisKelamin = jk
                    if (!tgl.isNullOrBlank()) tanggalLahir = tgl
                    if (!ortu.isNullOrBlank()) namaOrangTua = ortu
                    if (!telp.isNullOrBlank()) noTelpOrangTua = telp
                    if (!posyanduResult.isNullOrBlank()) posyandu = posyanduResult
                    if (!dusunResult.isNullOrBlank()) dusun = dusunResult
                    Toast.makeText(context, "Data berhasil diisi dari galeri!", Toast.LENGTH_SHORT).show()
                },
                onError = { err ->
                    isScanning = false
                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            AddChildTopBar(onBackClick = onBackClick)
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
            // 2. Info Banner
            InfoBanner()

            // 2.5. Card Scan OCR (Kamera & Galeri)
            OcrScanCard(
                isScanning = isScanning,
                onCameraClick = {
                    val isCameraGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED

                    if (isCameraGranted) {
                        launchCameraSafely()
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                onGalleryClick = {
                    try {
                        galleryLauncher.launch("image/*")
                    } catch (e: Exception) {
                        Toast.makeText(
                            context,
                            "Tidak dapat membuka galeri: ${e.localizedMessage ?: "Terjadi kesalahan"}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )

            // 3. Form Data Pribadi
            PersonalInfoForm(
                namaAnak = namaAnak,
                onNamaAnakChange = { namaAnak = it },
                jenisKelamin = jenisKelamin,
                onJenisKelaminChange = { jenisKelamin = it },
                tanggalLahir = tanggalLahir,
                onTanggalLahirChange = { tanggalLahir = it },
                onDatePickerClick = { datePickerDialog.show() },
                namaOrangTua = namaOrangTua,
                onNamaOrangTuaChange = { namaOrangTua = it },
                noTelpOrangTua = noTelpOrangTua,
                onNoTelpOrangTuaChange = { noTelpOrangTua = it }
            )

            // 4. Form Lokasi & Posyandu (Dengan Stepper Vertikal)
            LocationForm(
                kelurahan = kelurahan,
                onKelurahanChange = { kelurahan = it },
                dusun = dusun,
                onDusunChange = { dusun = it },
                posyandu = posyandu,
                onPosyanduChange = { posyandu = it },
                rt = rt,
                onRtChange = { rt = it },
                rw = rw,
                onRwChange = { rw = it }
            )

            // 5. Footer & Tombol Simpan
            SaveSection(
                onSaveClick = {
                    onSaveClick(
                        ChildData(
                            namaAnak = namaAnak,
                            jenisKelamin = jenisKelamin,
                            tanggalLahir = tanggalLahir,
                            namaOrangTua = namaOrangTua,
                            noTelpOrangTua = noTelpOrangTua,
                            kelurahan = kelurahan,
                            dusun = dusun,
                            posyandu = posyandu,
                            rt = rt,
                            rw = rw
                        )
                    )
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// Data Class penampung data anak
data class ChildData(
    val namaAnak: String,
    val jenisKelamin: String,
    val tanggalLahir: String,
    val namaOrangTua: String,
    val noTelpOrangTua: String,
    val kelurahan: String,
    val dusun: String,
    val posyandu: String,
    val rt: String,
    val rw: String
)

// ----------------------------------------------------
// 1. TopBar (AddChildTopBar)
// ----------------------------------------------------
@Composable
fun AddChildTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SiKumbangTopBar(
        title = "Tambah Data Anak",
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
// 2. Info Banner
// ----------------------------------------------------
@Composable
fun InfoBanner(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = InfoBannerBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Informasi",
                tint = PrimaryGreen,
                modifier = Modifier
                    .size(22.dp)
                    .padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "Pastikan data yang dimasukkan sesuai dengan Kartu Keluarga atau KIA untuk akurasi pemantauan kesehatan anak.",
                fontSize = 12.sp,
                color = PrimaryGreen,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ----------------------------------------------------
// 3. Form Data Pribadi
// ----------------------------------------------------
@Composable
fun PersonalInfoForm(
    namaAnak: String,
    onNamaAnakChange: (String) -> Unit,
    jenisKelamin: String,
    onJenisKelaminChange: (String) -> Unit,
    tanggalLahir: String,
    onTanggalLahirChange: (String) -> Unit,
    onDatePickerClick: () -> Unit = {},
    namaOrangTua: String,
    onNamaOrangTuaChange: (String) -> Unit,
    noTelpOrangTua: String,
    onNoTelpOrangTuaChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Data Pribadi Anak",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )

            // Nama Lengkap Anak
            Column {
                FormLabel(label = "Nama Lengkap Anak")
                OutlinedTextField(
                    value = namaAnak,
                    onValueChange = { onNamaAnakChange(it.replace(Regex("[<>\"';]"), "").take(100)) },
                    placeholder = { Text("Contoh: Andi Wijaya", color = Color.Gray, fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = customTextFieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Jenis Kelamin (Pill Choice)
            Column {
                FormLabel(label = "Jenis Kelamin")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val options = listOf("Laki-laki", "Perempuan")
                    options.forEach { option ->
                        val isSelected = option == jenisKelamin
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clickable { onJenisKelaminChange(option) },
                            shape = RoundedCornerShape(22.dp),
                            color = if (isSelected) PrimaryGreen else LightGreenBg,
                            border = if (isSelected) null else borderStrokeDefault()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = option,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else DarkText
                                )
                            }
                        }
                    }
                }
            }

            // Tanggal Lahir
            Column {
                FormLabel(label = "Tanggal Lahir")
                OutlinedTextField(
                    value = tanggalLahir,
                    onValueChange = onTanggalLahirChange,
                    placeholder = { Text("dd/MM/yyyy", color = Color.Gray, fontSize = 14.sp) },
                    trailingIcon = {
                        IconButton(onClick = onDatePickerClick) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "Pilih Tanggal",
                                tint = PrimaryGreen
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = customTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Nama Orang Tua / Wali
            Column {
                FormLabel(label = "Nama Orang Tua / Wali")
                OutlinedTextField(
                    value = namaOrangTua,
                    onValueChange = { onNamaOrangTuaChange(it.replace(Regex("[<>\"';]"), "").take(100)) },
                    placeholder = { Text("Nama lengkap orang tua", color = Color.Gray, fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = customTextFieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // No Telepon Orang Tua
            Column {
                FormLabel(label = "No Telepon Orang Tua")
                OutlinedTextField(
                    value = noTelpOrangTua,
                    onValueChange = { onNoTelpOrangTuaChange(it.filter { ch -> ch.isDigit() || ch == '+' }.take(15)) },
                    placeholder = { Text("08xx xxxx xxxx", color = Color.Gray, fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Telepon",
                            tint = PrimaryGreen
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = customTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ----------------------------------------------------
// 4. Form Lokasi & Posyandu (Dengan Vertikal Stepper)
// ----------------------------------------------------
@Composable
fun LocationForm(
    kelurahan: String,
    onKelurahanChange: (String) -> Unit,
    dusun: String,
    onDusunChange: (String) -> Unit,
    posyandu: String,
    onPosyanduChange: (String) -> Unit,
    rt: String,
    onRtChange: (String) -> Unit,
    rw: String,
    onRwChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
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
                text = "Data Lokasi & Posyandu",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Stepper 1: Pilih Kelurahan
            val dusunMap = remember {
                mapOf(
                    "Ambarketawang" to listOf(
                        "Bodeh", "Depok", "Gamping Kidul", "Gamping Lor", "Gamping Tengah",
                        "Kalimanjung", "Mancasan", "Mejing Kidul", "Mejing Lor", "Mejing Wetan",
                        "Patukan", "Tlogo", "Watugedhe"
                    ),
                    "Balecatur" to listOf(
                        "Gamol", "Gamplong", "Gejawan Kulon", "Gejawan Wetan", "Jatisawit",
                        "Jitengan", "Kluwih", "Nyamplung Kidul", "Nyamplung Lor", "Pasekan Kidul",
                        "Pasekan Lor", "Pereng Dawe", "Sembung", "Sukoharjo", "Sumber Gamol",
                        "Tegalsari", "Temuwuh Kidul", "Temuwuh Lor"
                    )
                )
            }
            val availableDusunList = remember(kelurahan) {
                dusunMap[kelurahan] ?: emptyList()
            }
            var isDusunDropdownExpanded by remember { mutableStateOf(false) }

            StepperItem(
                number = "1",
                title = "Pilih Kelurahan",
                isLast = false
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val kelurahanOptions = listOf("Ambarketawang", "Balecatur")
                    kelurahanOptions.forEach { option ->
                        val isSelected = option == kelurahan
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clickable {
                                    onKelurahanChange(option)
                                    // Reset dusun jika dusun yang sebelumnya dipilih tidak ada dalam daftar kelurahan baru
                                    val listBaru = dusunMap[option] ?: emptyList()
                                    if (dusun.isNotEmpty() && !listBaru.contains(dusun)) {
                                        onDusunChange("")
                                    }
                                },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) PrimaryGreen else LightGreenBg,
                            border = if (isSelected) null else borderStrokeDefault()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = option,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else DarkText
                                )
                            }
                        }
                    }
                }
            }

            // Stepper 2: Pilih Dusun (Dropdown Mengerucut sesuai Kelurahan)
            StepperItem(
                number = "2",
                title = "Pilih Dusun",
                isLast = false
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 12.dp)
                ) {
                    OutlinedTextField(
                        value = dusun,
                        onValueChange = {},
                        readOnly = true,
                        placeholder = {
                            Text(
                                text = if (kelurahan.isNotEmpty()) "Pilih Dusun di $kelurahan..." else "Pilih Kelurahan terlebih dahulu",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Dusun",
                                tint = PrimaryGreen
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { isDusunDropdownExpanded = !isDusunDropdownExpanded }) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Pilih Dusun",
                                    tint = PrimaryGreen,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = customTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isDusunDropdownExpanded = true }
                    )

                    // Overlay transparan agar seluruh TextField bisa diklik untuk membuka dropdown
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { isDusunDropdownExpanded = true }
                    )

                    DropdownMenu(
                        expanded = isDusunDropdownExpanded,
                        onDismissRequest = { isDusunDropdownExpanded = false },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .heightIn(max = 280.dp)
                            .background(Color.White)
                    ) {
                        if (availableDusunList.isEmpty()) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Silakan pilih kelurahan terlebih dahulu",
                                        fontSize = 13.sp,
                                        color = Color.Gray
                                    )
                                },
                                onClick = { isDusunDropdownExpanded = false }
                            )
                        } else {
                            availableDusunList.forEach { dusunName ->
                                val isSelected = dusunName.equals(dusun, ignoreCase = true)
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = dusunName,
                                                fontSize = 14.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) PrimaryGreen else DarkText
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Terpilih",
                                                    tint = PrimaryGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        onDusunChange(dusunName)
                                        isDusunDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Stepper 3: Nama Posyandu + RT & RW
            var isPosyanduDropdownExpanded by remember { mutableStateOf(false) }
            val filteredPosyanduList = remember(posyandu) {
                if (posyandu.isBlank()) DummyDataRepository.posyanduList
                else DummyDataRepository.posyanduList.filter { it.contains(posyandu, ignoreCase = true) }
            }

            StepperItem(
                number = "3",
                title = "Nama Posyandu",
                isLast = true
            ) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = posyandu,
                            onValueChange = {
                                onPosyanduChange(it)
                                isPosyanduDropdownExpanded = true
                            },
                            placeholder = { Text("Pilih atau cari Nama Posyandu...", color = Color.Gray, fontSize = 14.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Cari Posyandu",
                                    tint = PrimaryGreen
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { isPosyanduDropdownExpanded = !isPosyanduDropdownExpanded }) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Pilih Posyandu",
                                        tint = PrimaryGreen,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = customTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        DropdownMenu(
                            expanded = isPosyanduDropdownExpanded,
                            onDismissRequest = { isPosyanduDropdownExpanded = false },
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .heightIn(max = 280.dp)
                                .background(Color.White)
                        ) {
                            val listToDisplay = if (filteredPosyanduList.isEmpty()) DummyDataRepository.posyanduList else filteredPosyanduList
                            listToDisplay.forEach { posyanduName ->
                                val isSelected = posyanduName.equals(posyandu, ignoreCase = true)
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = posyanduName,
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) PrimaryGreen else DarkText
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Terpilih",
                                                    tint = PrimaryGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        onPosyanduChange(posyanduName)
                                        isPosyanduDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Input RT & RW Berdampingan
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            FormLabel("RT")
                            OutlinedTextField(
                                value = rt,
                                onValueChange = { onRtChange(it.filter { ch -> ch.isDigit() }.take(3)) },
                                placeholder = { Text("00", color = Color.Gray, fontSize = 14.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = customTextFieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            FormLabel("RW")
                            OutlinedTextField(
                                value = rw,
                                onValueChange = { onRwChange(it.filter { ch -> ch.isDigit() }.take(3)) },
                                placeholder = { Text("00", color = Color.Gray, fontSize = 14.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = customTextFieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

// Component item Stepper Vertikal
@Composable
fun StepperItem(
    number: String,
    title: String,
    isLast: Boolean,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Kolom Lingkaran & Garis Vertikal
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(PrimaryGreen),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(PrimaryGreen.copy(alpha = 0.3f))
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Konten Langkah Stepper
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 16.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = DarkText
            )
            content()
        }
    }
}

// ----------------------------------------------------
// 5. Footer & Tombol Simpan
// ----------------------------------------------------
@Composable
fun SaveSection(
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Dengan menekan tombol simpan, Anda menyetujui penyimpanan data kesehatan sesuai kebijakan privasi kami.",
            fontSize = 11.sp,
            color = SoftGrayText,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Button(
            onClick = onSaveClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = "Simpan Data",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "SIMPAN DATA",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

// ----------------------------------------------------
// Utility Helpers
// ----------------------------------------------------
@Composable
fun FormLabel(label: String) {
    Text(
        text = label,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = DarkText,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
fun customTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PrimaryGreen,
    unfocusedBorderColor = Color(0xFFE2E8F0),
    focusedContainerColor = Color(0xFFFAFAFA),
    unfocusedContainerColor = Color(0xFFFAFAFA)
)

fun borderStrokeDefault() = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))

@Composable
fun OcrScanCard(
    isScanning: Boolean,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEBF7F1)),
        border = BorderStroke(1.dp, PrimaryGreen.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(PrimaryGreen.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "OCR Scan",
                        tint = PrimaryGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Isi Otomatis dengan OCR",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText
                    )
                    Text(
                        text = "Foto atau pilih gambar KMS/KIA/KK untuk mengisi formulir otomatis",
                        fontSize = 11.sp,
                        color = SoftGrayText,
                        lineHeight = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isScanning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = PrimaryGreen,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Membaca teks dari foto...",
                        fontSize = 12.sp,
                        color = PrimaryGreen,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCameraClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Kamera",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Kamera", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = onGalleryClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = PrimaryGreen
                        ),
                        border = BorderStroke(1.dp, PrimaryGreen)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = "Galeri",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Galeri", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private fun createTempPictureUri(context: Context): Uri {
    val tempFile = File.createTempFile("ocr_camera_", ".jpg", context.cacheDir).apply {
        createNewFile()
    }
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        tempFile
    )
}

private fun processOcrImage(
    context: android.content.Context,
    imageInput: Any,
    onSuccess: (
        namaAnak: String?,
        jenisKelamin: String?,
        tanggalLahir: String?,
        namaOrtu: String?,
        noTelp: String?,
        posyandu: String?,
        dusun: String?
    ) -> Unit,
    onError: (String) -> Unit
) {
    try {
        val inputImage = when (imageInput) {
            is android.graphics.Bitmap -> InputImage.fromBitmap(imageInput, 0)
            is Uri -> InputImage.fromFilePath(context, imageInput)
            else -> return onError("Format gambar tidak didukung")
        }

        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(inputImage)
            .addOnSuccessListener { visionText ->
                val rawText = visionText.text
                if (rawText.isBlank()) {
                    onError("Tidak ada teks yang terdeteksi pada foto")
                    return@addOnSuccessListener
                }

                var detectedNama: String? = null
                var detectedJk: String? = null
                var detectedTglLahir: String? = null
                var detectedOrtu: String? = null
                var detectedTelp: String? = null
                var detectedPosyandu: String? = null
                var detectedDusun: String? = null

                val lines = rawText.split("\n", "\r").map { it.trim() }.filter { it.isNotEmpty() }

                for (line in lines) {
                    val lower = line.lowercase()

                    if (lower.contains("laki") || lower == "l") {
                        detectedJk = "Laki-laki"
                    } else if (lower.contains("perempuan") || lower == "p") {
                        detectedJk = "Perempuan"
                    }

                    val dateRegex = Regex("""\b(\d{1,2}[-/\s](?:\d{1,2}|[A-Za-z]+)[-/\s]\d{2,4})\b""")
                    val dateMatch = dateRegex.find(line)
                    if (dateMatch != null && detectedTglLahir == null) {
                        detectedTglLahir = dateMatch.value
                    }

                    val phoneRegex = Regex("""\b(08\d{8,11})\b""")
                    val phoneMatch = phoneRegex.find(line.replace(" ", "").replace("-", ""))
                    if (phoneMatch != null && detectedTelp == null) {
                        detectedTelp = phoneMatch.value
                    }

                    if ((lower.contains("nama anak") || lower.contains("nama :") || lower.startsWith("nama ")) && detectedNama == null) {
                        detectedNama = line.substringAfter(":").trim().ifEmpty { line }
                    } else if ((lower.contains("ibu") || lower.contains("orang tua") || lower.contains("ortu") || lower.contains("ayah")) && detectedOrtu == null) {
                        detectedOrtu = line.substringAfter(":").trim().ifEmpty { line }
                    } else if (lower.contains("posyandu") && detectedPosyandu == null) {
                        detectedPosyandu = line.substringAfter(":").trim().ifEmpty { line }
                    } else if (lower.contains("dusun") && detectedDusun == null) {
                        detectedDusun = line.substringAfter(":").trim().ifEmpty { line }
                    }
                }

                if (detectedNama == null && lines.isNotEmpty()) {
                    detectedNama = lines.firstOrNull { l -> !l.lowercase().contains("kms") && !l.lowercase().contains("posyandu") && l.length > 2 }
                }

                onSuccess(detectedNama, detectedJk, detectedTglLahir, detectedOrtu, detectedTelp, detectedPosyandu, detectedDusun)
            }
            .addOnFailureListener { e ->
                onError(e.localizedMessage ?: "Gagal memproses OCR")
            }
    } catch (e: Exception) {
        onError(e.localizedMessage ?: "Terjadi kesalahan membaca foto")
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AddChildScreenPreview() {
    SiKumbangMadu_KaderTheme {
        AddChildScreen()
    }
}
