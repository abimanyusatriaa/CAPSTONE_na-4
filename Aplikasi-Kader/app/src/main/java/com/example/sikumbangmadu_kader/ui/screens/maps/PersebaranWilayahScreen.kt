package com.example.sikumbangmadu_kader.ui.screens.maps

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sikumbangmadu_kader.data.DummyDataRepository
import com.example.sikumbangmadu_kader.ui.components.SiKumbangBottomBar
import com.example.sikumbangmadu_kader.ui.components.SiKumbangTopBar

enum class GrowthStatus(val title: String, val color: Color, val bgColor: Color) {
    RISIKO("Resiko", Color(0xFFEF4444), Color(0xFFFEE2E2)),
    PANTAU("Pantau", Color(0xFFF59E0B), Color(0xFFFEF3C7)),
    NORMAL("Normal", Color(0xFF10B981), Color(0xFFDCFCE7))
}

data class MapChild(
    val id: String,
    val name: String,
    val age: String,
    val address: String,
    val status: GrowthStatus,
    val statusText: String,
    val xPercent: Float,
    val yPercent: Float,
    val routeOrder: Int? = null // Urutan rute rekomendasi terdekat (1, 2, 3, 4)
)

data class PosyanduMapMarkerModel(
    val name: String,
    val dusun: String,
    val xPercent: Float,
    val yPercent: Float
)

val defaultMapChildren = DummyDataRepository.childrenList.map { child ->
    val statusEnum = when (child.statusGizi) {
        "Peringatan" -> GrowthStatus.PANTAU
        "Risiko" -> GrowthStatus.RISIKO
        else -> GrowthStatus.NORMAL
    }
    val statusTextDesc = when (child.statusGizi) {
        "Peringatan" -> "Dalam Pantauan / Peringatan"
        "Risiko" -> "Risiko / Perlu Intervensi"
        else -> "Pertumbuhan Normal"
    }

    // Urutan rute terdekat sesuai rekomendasi Beranda
    val order = when (child.id) {
        "1" -> 1 // Arka Mahendra (0.3 km)
        "7" -> 2 // Bagas Dwi Saputra (0.8 km)
        "5" -> 3 // Keenan Arkana (1.2 km)
        "9" -> 4 // Gibran Alvaro (1.8 km)
        else -> null
    }

    MapChild(
        id = child.id,
        name = child.name,
        age = child.age,
        address = child.address.ifEmpty { "Jl. Gamping Indah No. ${child.id}, ${child.dusun}" },
        status = statusEnum,
        statusText = statusTextDesc,
        xPercent = child.xPercent,
        yPercent = child.yPercent,
        routeOrder = order
    )
}

val defaultPosyanduList = listOf(
    PosyanduMapMarkerModel("Posyandu Melati", "Gamping Kidul", 0.52f, 0.54f),
    PosyanduMapMarkerModel("Posyandu Mawar", "Mejing Lor", 0.36f, 0.32f),
    PosyanduMapMarkerModel("Posyandu Dahlia", "Patukan", 0.46f, 0.40f),
    PosyanduMapMarkerModel("Posyandu Anggrek", "Gejawan Kulon", 0.70f, 0.46f),
    PosyanduMapMarkerModel("Posyandu Kenanga", "Nyamplung Kidul", 0.66f, 0.60f),
    PosyanduMapMarkerModel("Posyandu Seruni", "Kalimanjung", 0.30f, 0.56f)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersebaranWilayahScreen(
    onNavigateToChildDetail: (String) -> Unit,
    onBackClick: () -> Unit = {},
    onNavigateToTab: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf<GrowthStatus?>(null) }
    var selectedChild by remember { mutableStateOf<MapChild?>(null) }
    var selectedPosyandu by remember { mutableStateOf<PosyanduMapMarkerModel?>(null) }
    var isPuskesmasSelected by remember { mutableStateOf(false) }
    var isSatelliteMode by remember { mutableStateOf(false) }
    var showRecommendedRoute by remember { mutableStateOf(true) }
    var zoomLevel by remember { mutableFloatStateOf(1.0f) }

    // Ambil data anak dari API real-time
    var apiChildrenList by remember { mutableStateOf<List<MapChild>>(emptyList()) }

    LaunchedEffect(Unit) {
        val result = com.example.sikumbangmadu_kader.data.repository.AppRepository.getChildren()
        result.onSuccess { dtoList ->
            if (dtoList.isNotEmpty()) {
                val coordinates = listOf(
                    Pair(0.22f, 0.28f), Pair(0.29f, 0.35f), Pair(0.18f, 0.48f),
                    Pair(0.45f, 0.39f), Pair(0.38f, 0.50f), Pair(0.43f, 0.51f),
                    Pair(0.59f, 0.55f), Pair(0.68f, 0.42f), Pair(0.72f, 0.30f),
                    Pair(0.32f, 0.65f), Pair(0.48f, 0.68f), Pair(0.62f, 0.70f),
                    Pair(0.25f, 0.75f), Pair(0.55f, 0.22f), Pair(0.75f, 0.60f),
                    Pair(0.40f, 0.20f), Pair(0.65f, 0.18f)
                )

                apiChildrenList = dtoList.mapIndexed { index, childDto ->
                    val statusEnum = when (childDto.statusGizi?.lowercase()) {
                        "peringatan", "kurang" -> GrowthStatus.PANTAU
                        "risiko", "buruk", "stunting" -> GrowthStatus.RISIKO
                        else -> GrowthStatus.NORMAL
                    }
                    val statusTextDesc = when (statusEnum) {
                        GrowthStatus.PANTAU -> "Dalam Pantauan / Peringatan"
                        GrowthStatus.RISIKO -> "Risiko / Perlu Intervensi"
                        GrowthStatus.NORMAL -> "Pertumbuhan Normal"
                    }
                    val coord = coordinates.getOrElse(index) { Pair(0.3f + (index % 5) * 0.1f, 0.3f + (index / 5) * 0.1f) }
                    val rawAge = try { childDto.age?.asString ?: "" } catch (e: Exception) { childDto.age?.toString() ?: "" }
                    val ageText = if (rawAge.isBlank()) "Balita" else "$rawAge Bulan"

                    MapChild(
                        id = childDto.id?.asString ?: "$index",
                        name = childDto.name ?: "Anak",
                        age = ageText,
                        address = childDto.address ?: "Dusun ${childDto.dusun ?: "Gamping"}, RT ${childDto.rt ?: "01"}",
                        status = statusEnum,
                        statusText = statusTextDesc,
                        xPercent = coord.first,
                        yPercent = coord.second,
                        routeOrder = if (index < 5) index + 1 else null
                    )
                }
            }
        }
    }

    val sourceChildren = if (apiChildrenList.isNotEmpty()) apiChildrenList else defaultMapChildren

    val displayedChildren = remember(selectedFilter, sourceChildren) {
        if (selectedFilter == null) sourceChildren
        else sourceChildren.filter { it.status == selectedFilter }
    }

    fun openInGoogleMaps(query: String = "Puskesmas Gamping 1 Kabupaten Sleman") {
        val fullQuery = if (query.contains("Sleman", ignoreCase = true)) query else "$query, Sleman, Yogyakarta"
        val gmmIntentUri = Uri.parse("geo:0,0?q=${Uri.encode(fullQuery)}")
        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
        mapIntent.setPackage("com.google.android.apps.maps")
        if (mapIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(mapIntent)
        } else {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(fullQuery)}")
            )
            context.startActivity(webIntent)
        }
    }

    Scaffold(
        topBar = {
            SiKumbangTopBar(
                title = com.example.sikumbangmadu_kader.data.AppPreferences.tr("Peta Sebaran Anak & Rute", "Child Distribution Map & Routes"),
                subtitle = "Kapanewon Gamping, Kabupaten Sleman"
            )
        },
        bottomBar = {
            if (onNavigateToTab != null) {
                SiKumbangBottomBar(
                    selectedTab = 2,
                    onTabSelected = onNavigateToTab
                )
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Layer Peta Canvas (Visual Peta + Garis Rute Terdekat)
            MapVisualCanvasSleman(
                isSatellite = isSatelliteMode,
                zoomLevel = zoomLevel,
                showRoute = showRecommendedRoute,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        selectedChild = null
                        selectedPosyandu = null
                        isPuskesmasSelected = false
                    }
            )

            // 2. Control Pill Rute Terdekat di Kanan Atas
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 16.dp, end = 16.dp)
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp))
                    .clickable { showRecommendedRoute = !showRecommendedRoute },
                color = if (showRecommendedRoute) Color(0xFF2563EB) else Color.White,
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                        contentDescription = "Rute Terdekat",
                        tint = if (showRecommendedRoute) Color.White else Color(0xFF2563EB),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (showRecommendedRoute) "Sembunyikan Rute" else "Tampilkan Rute Terdekat",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (showRecommendedRoute) Color.White else Color(0xFF2563EB)
                    )
                }
            }

            // 3. Layer Floating Legend Pills di Kiri Atas
            FloatingLegendCard(
                selectedFilter = selectedFilter,
                onFilterSelected = { status ->
                    selectedFilter = if (selectedFilter == status) null else status
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 16.dp)
            )

            // 4. Floating Action Controls (Zoom, Mode, Re-center) di Kanan Tengah
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    shadowElevation = 4.dp
                ) {
                    Column {
                        IconButton(
                            onClick = { zoomLevel = (zoomLevel + 0.15f).coerceAtMost(1.5f) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Perbesar",
                                tint = Color(0xFF1E293B)
                            )
                        }
                        HorizontalDivider(modifier = Modifier.width(38.dp), color = Color(0xFFE2E8F0))
                        IconButton(
                            onClick = { zoomLevel = (zoomLevel - 0.15f).coerceAtLeast(0.85f) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Perkecil",
                                tint = Color(0xFF1E293B)
                            )
                        }
                    }
                }

                FloatingActionButton(
                    onClick = { isSatelliteMode = !isSatelliteMode },
                    containerColor = if (isSatelliteMode) Color(0xFF0F172A) else Color.White,
                    contentColor = if (isSatelliteMode) Color(0xFF38BDF8) else Color(0xFF144D36),
                    shape = CircleShape,
                    modifier = Modifier.size(42.dp),
                    elevation = FloatingActionButtonDefaults.elevation(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Mode Satelit",
                        modifier = Modifier.size(20.dp)
                    )
                }

                FloatingActionButton(
                    onClick = {
                        zoomLevel = 1.0f
                    },
                    containerColor = Color.White,
                    contentColor = Color(0xFF2563EB),
                    shape = CircleShape,
                    modifier = Modifier.size(42.dp),
                    elevation = FloatingActionButtonDefaults.elevation(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Lokasi Saya",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 5. Layer Pin Marker Puskesmas, Titik Posyandu, & Pin Anak di Peta
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val mapWidth = maxWidth
                val mapHeight = maxHeight

                // Pin Puskesmas Gamping 1 (Nama hanya tampil saat diklik)
                val puskesmasX = mapWidth * 0.50f - 20.dp
                val puskesmasY = mapHeight * 0.48f - 20.dp
                Box(
                    modifier = Modifier
                        .offset(x = puskesmasX, y = puskesmasY)
                        .clickable {
                            isPuskesmasSelected = true
                            selectedChild = null
                            selectedPosyandu = null
                        }
                ) {
                    PuskesmasMapMarker(isSelected = isPuskesmasSelected)
                }

                // Titik-titik Marker Posyandu (Nama hanya tampil saat diklik)
                defaultPosyanduList.forEach { posyandu ->
                    val isPosyanduSelected = selectedPosyandu?.name == posyandu.name
                    val px = mapWidth * posyandu.xPercent - 15.dp
                    val py = mapHeight * posyandu.yPercent - 15.dp
                    Box(
                        modifier = Modifier
                            .offset(x = px, y = py)
                            .clickable {
                                selectedPosyandu = posyandu
                                selectedChild = null
                                isPuskesmasSelected = false
                            }
                    ) {
                        PosyanduMapMarkerItem(
                            posyandu = posyandu,
                            isSelected = isPosyanduSelected
                        )
                    }
                }

                // Pin Marker Anak-Anak dengan Nomor Urut Rute Terdekat
                displayedChildren.forEach { child ->
                    val isSelected = selectedChild?.id == child.id
                    val xOffset = mapWidth * child.xPercent - 18.dp
                    val yOffset = mapHeight * child.yPercent - 36.dp

                    Box(
                        modifier = Modifier
                            .offset(x = xOffset, y = yOffset)
                            .clickable {
                                selectedChild = child
                                selectedPosyandu = null
                                isPuskesmasSelected = false
                            }
                    ) {
                        MapMarkerPin(
                            child = child,
                            isSelected = isSelected,
                            showRouteNumber = showRecommendedRoute
                        )
                    }
                }
            }

            // 6. Layer Floating Card Pop-Up (Hanya muncul jika marker diklik)
            val isAnyMarkerSelected = selectedChild != null || selectedPosyandu != null || isPuskesmasSelected

            AnimatedVisibility(
                visible = isAnyMarkerSelected,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                when {
                    selectedChild != null -> {
                        FloatingChildDetailCard(
                            child = selectedChild!!,
                            onDetailClick = { onNavigateToChildDetail(selectedChild!!.id) },
                            onNavigateToMap = { openInGoogleMaps(selectedChild!!.address) },
                            onClose = { selectedChild = null }
                        )
                    }
                    selectedPosyandu != null -> {
                        FloatingFacilityDetailCard(
                            title = selectedPosyandu!!.name,
                            category = "Posyandu Anak",
                            categoryColor = Color(0xFF0284C7),
                            categoryBg = Color(0xFFE0F2FE),
                            address = "Dusun ${selectedPosyandu!!.dusun}, Kapanewon Gamping, Sleman",
                            icon = Icons.Default.MedicalServices,
                            onNavigateToMap = { openInGoogleMaps(selectedPosyandu!!.name) },
                            onClose = { selectedPosyandu = null }
                        )
                    }
                    isPuskesmasSelected -> {
                        FloatingFacilityDetailCard(
                            title = "Puskesmas Gamping 1",
                            category = "Puskesmas Pembina & Rujukan",
                            categoryColor = Color(0xFF16A34A),
                            categoryBg = Color(0xFFDCFCE7),
                            address = "Jl. Wates Km. 5, Ambarketawang, Gamping, Sleman",
                            icon = Icons.Default.LocalHospital,
                            onNavigateToMap = { openInGoogleMaps("Puskesmas Gamping 1 Kabupaten Sleman") },
                            onClose = { isPuskesmasSelected = false }
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// Visual Peta Sleman + Garis Rute Terdekat
// ----------------------------------------------------
@Composable
fun MapVisualCanvasSleman(
    isSatellite: Boolean,
    zoomLevel: Float,
    showRoute: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isSatellite) Color(0xFF1E293B) else Color(0xFFB7D3CD)
    val parkColor = if (isSatellite) Color(0xFF14532D) else Color(0xFFCEEAD6)
    val blockColor = if (isSatellite) Color(0xFF334155) else Color(0xFFEFEBE9)
    val mainRoadBorder = if (isSatellite) Color(0xFF0F172A) else Color.White
    val mainRoadFill = if (isSatellite) Color(0xFFF59E0B) else Color(0xFFFFE0B2)
    val localRoadColor = if (isSatellite) Color(0xFF64748B) else Color.White.copy(alpha = 0.85f)
    val riverColor = if (isSatellite) Color(0xFF0284C7) else Color(0xFF7FAAA0)
    val textColor = if (isSatellite) Color(0xFF94A3B8) else Color(0xFF334155)

    val paintText = remember(textColor) {
        android.graphics.Paint().apply {
            color = textColor.hashCode()
            textSize = 26f
            isFakeBoldText = true
            isAntiAlias = true
        }
    }

    val paintRoadText = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#1E293B")
            textSize = 22f
            isFakeBoldText = true
            isAntiAlias = true
        }
    }

    Canvas(modifier = modifier.background(bgColor)) {
        val w = size.width * zoomLevel
        val h = size.height * zoomLevel

        // Blok Pemukiman & Persawahan
        drawRoundRect(
            color = parkColor,
            topLeft = Offset(w * 0.05f, h * 0.08f),
            size = Size(w * 0.38f, h * 0.30f),
            cornerRadius = CornerRadius(16f, 16f)
        )
        drawRoundRect(
            color = blockColor,
            topLeft = Offset(w * 0.52f, h * 0.06f),
            size = Size(w * 0.42f, h * 0.35f),
            cornerRadius = CornerRadius(16f, 16f)
        )
        drawRoundRect(
            color = blockColor,
            topLeft = Offset(w * 0.10f, h * 0.52f),
            size = Size(w * 0.36f, h * 0.38f),
            cornerRadius = CornerRadius(16f, 16f)
        )
        drawRoundRect(
            color = parkColor,
            topLeft = Offset(w * 0.58f, h * 0.54f),
            size = Size(w * 0.38f, h * 0.36f),
            cornerRadius = CornerRadius(16f, 16f)
        )

        // Sungai Bedog Gamping
        val riverPath = Path().apply {
            moveTo(0f, h * 0.42f)
            cubicTo(
                w * 0.3f, h * 0.32f,
                w * 0.6f, h * 0.58f,
                w, h * 0.38f
            )
        }
        drawPath(
            path = riverPath,
            color = riverColor,
            style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Jalan Wates
        val jlnWatesPath = Path().apply {
            moveTo(0f, h * 0.65f)
            lineTo(w, h * 0.65f)
        }
        drawPath(path = jlnWatesPath, color = mainRoadBorder, style = Stroke(width = 24f, cap = StrokeCap.Round))
        drawPath(path = jlnWatesPath, color = mainRoadFill, style = Stroke(width = 16f, cap = StrokeCap.Round))

        // Ring Road Barat
        val ringRoadPath = Path().apply {
            moveTo(w * 0.55f, 0f)
            lineTo(w * 0.55f, h)
        }
        drawPath(path = ringRoadPath, color = mainRoadBorder, style = Stroke(width = 22f, cap = StrokeCap.Round))
        drawPath(path = ringRoadPath, color = mainRoadFill, style = Stroke(width = 14f, cap = StrokeCap.Round))

        // Jalan Godean & Jalan Lingkungan
        drawLine(color = localRoadColor, start = Offset(0f, h * 0.25f), end = Offset(w, h * 0.25f), strokeWidth = 14f)
        drawLine(color = localRoadColor, start = Offset(w * 0.25f, 0f), end = Offset(w * 0.25f, h), strokeWidth = 10f)
        drawLine(color = localRoadColor, start = Offset(w * 0.80f, 0f), end = Offset(w * 0.80f, h), strokeWidth = 10f)

        // Garis Rute Rekomendasi Terdekat (Kader -> #1 -> #2 -> #3 -> #4)
        if (showRoute) {
            val routePath = Path().apply {
                moveTo(w * 0.50f, h * 0.50f) // Posisi Kader / Puskesmas
                lineTo(w * 0.45f, h * 0.52f) // #1 Arka (0.3 km)
                lineTo(w * 0.32f, h * 0.58f) // #2 Bagas (0.8 km)
                lineTo(w * 0.48f, h * 0.42f) // #3 Keenan (1.2 km)
                lineTo(w * 0.42f, h * 0.68f) // #4 Gibran (1.8 km)
            }

            // Outline Casing Biru Muda Glow
            drawPath(
                path = routePath,
                color = Color(0xFF93C5FD),
                style = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Garis Utama Biru Navigasi
            drawPath(
                path = routePath,
                color = Color(0xFF2563EB),
                style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Label Nama Jalan & Wilayah
        drawContext.canvas.nativeCanvas.apply {
            drawText("JLN. WATES", w * 0.08f, h * 0.63f, paintRoadText)
            drawText("RING ROAD BARAT", w * 0.58f, h * 0.18f, paintRoadText)
            drawText("JLN. GODEAN", w * 0.08f, h * 0.23f, paintRoadText)

            drawText("AMBARKETAWANG", w * 0.10f, h * 0.82f, paintText)
            drawText("BALECATUR", w * 0.68f, h * 0.82f, paintText)
            drawText("GAMPING", w * 0.62f, h * 0.10f, paintText)
            drawText("SUNGAI BEDOG", w * 0.20f, h * 0.40f, paintText)
        }
    }
}

// ----------------------------------------------------
// Komponen Marker Titik Posyandu
// ----------------------------------------------------
@Composable
fun PosyanduMapMarkerItem(
    posyandu: PosyanduMapMarkerModel,
    isSelected: Boolean = false
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Nama Posyandu HANYA tampil saat marker diklik
        if (isSelected) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFF0284C7),
                shadowElevation = 4.dp,
                modifier = Modifier.padding(bottom = 2.dp)
            ) {
                Text(
                    text = posyandu.name,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(if (isSelected) 30.dp else 22.dp)
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0284C7).copy(alpha = 0.25f))
                )
            }

            Surface(
                shape = CircleShape,
                color = Color(0xFF0369A1),
                shadowElevation = if (isSelected) 6.dp else 3.dp,
                modifier = Modifier.size(if (isSelected) 22.dp else 18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.MedicalServices,
                        contentDescription = posyandu.name,
                        tint = Color.White,
                        modifier = Modifier.size(if (isSelected) 13.dp else 11.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PuskesmasMapMarker(
    isSelected: Boolean = false
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Selalu tampilkan label Puskesmas Gamping 1 agar langsung terlihat di Peta
        if (true) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF0F3A2E),
                shadowElevation = 4.dp,
                modifier = Modifier.padding(bottom = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFF22C55E),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Puskesmas Gamping 1",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(if (isSelected) 40.dp else 30.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isSelected) 40.dp else 30.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF22C55E).copy(alpha = if (isSelected) 0.35f else 0.20f))
            )
            Surface(
                shape = CircleShape,
                color = Color(0xFF144D36),
                shadowElevation = if (isSelected) 8.dp else 4.dp,
                modifier = Modifier.size(if (isSelected) 28.dp else 22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = "Puskesmas",
                        tint = Color.White,
                        modifier = Modifier.size(if (isSelected) 17.dp else 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingLegendCard(
    selectedFilter: GrowthStatus?,
    onFilterSelected: (GrowthStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.shadow(elevation = 4.dp, shape = RoundedCornerShape(20.dp)),
        color = Color.White,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LegendItem(
                label = "Resiko",
                color = Color(0xFFEF4444),
                isSelected = selectedFilter == GrowthStatus.RISIKO,
                onClick = { onFilterSelected(GrowthStatus.RISIKO) }
            )
            LegendItem(
                label = "Pantau",
                color = Color(0xFFF59E0B),
                isSelected = selectedFilter == GrowthStatus.PANTAU,
                onClick = { onFilterSelected(GrowthStatus.PANTAU) }
            )
            LegendItem(
                label = "Normal",
                color = Color(0xFF10B981),
                isSelected = selectedFilter == GrowthStatus.NORMAL,
                onClick = { onFilterSelected(GrowthStatus.NORMAL) }
            )
        }
    }
}

@Composable
fun LegendItem(
    label: String,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color(0xFF0F172A) else Color(0xFF475569)
        )
    }
}

@Composable
fun MapMarkerPin(
    child: MapChild,
    isSelected: Boolean,
    showRouteNumber: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        // Badge Nomor Urutan Rute Terdekat (jika anak ini masuk dalam rute 1, 2, 3, 4)
        if (showRouteNumber && child.routeOrder != null) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF2563EB),
                shadowElevation = 4.dp,
                modifier = Modifier.padding(bottom = 2.dp)
            ) {
                Text(
                    text = "#${child.routeOrder}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        } else if (isSelected) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFF0F172A),
                shadowElevation = 4.dp,
                modifier = Modifier.padding(bottom = 2.dp)
            ) {
                Text(
                    text = child.name.split(" ").firstOrNull() ?: child.name,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Box(contentAlignment = Alignment.Center) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(child.status.color.copy(alpha = 0.25f))
                )
            }

            Surface(
                shape = CircleShape,
                color = child.status.color,
                shadowElevation = if (isSelected) 8.dp else 4.dp,
                modifier = Modifier.size(if (isSelected) 34.dp else 28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 12.dp else 9.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingChildDetailCard(
    child: MapChild,
    onDetailClick: () -> Unit,
    onNavigateToMap: () -> Unit,
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(52.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = child.name,
                                tint = Color(0xFF1E293B),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(child.status.color)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = child.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = "${child.age} • ${child.address}",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B),
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Row(
                        modifier = Modifier.padding(top = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Status: ",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                        Text(
                            text = child.statusText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = child.status.color
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onNavigateToMap,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFF2563EB)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NearMe,
                        contentDescription = "Petunjuk Arah",
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Petunjuk Arah",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2563EB)
                    )
                }

                Button(
                    onClick = onDetailClick,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF249D57)),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = "Detail Dokumen",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// Komponen Floating Card Detail Posyandu / Puskesmas
// ----------------------------------------------------
@Composable
fun FloatingFacilityDetailCard(
    title: String,
    category: String,
    categoryColor: Color,
    categoryBg: Color,
    address: String,
    icon: ImageVector,
    onNavigateToMap: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = categoryBg,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = categoryColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = categoryBg,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = category,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = categoryColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = address,
                        fontSize = 11.sp,
                        color = Color(0xFF64748B),
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onNavigateToMap,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.NearMe,
                    contentDescription = "Petunjuk Arah",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Petunjuk Arah ke $title",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PersebaranWilayahScreenPreview() {
    PersebaranWilayahScreen(
        onNavigateToChildDetail = {}
    )
}
