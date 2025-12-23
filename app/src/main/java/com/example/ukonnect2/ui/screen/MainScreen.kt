package com.example.ukonnect2.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ukonnect2.R
import com.example.ukonnect2.ui.viewmodel.GaleriViewModel
import coil.compose.AsyncImage
import com.example.ukonnect2.network.RetrofitClient
import com.example.ukonnect2.network.ApiService
import com.example.ukonnect2.network.SessionManager

// ✅ Data class untuk item navbar
data class NavbarItem(val label: String, val icon: Int)

// ✅ Fungsi kartu statistik
@Composable
fun StatCard(value: String, label: String, icon: Int) {
    Card(
        modifier = Modifier
            .width(160.dp)
            .height(120.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = label,
                tint = Color(0xFFFF9800),
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(text = label, fontSize = 14.sp, color = Color.Gray)
        }
    }
}

@Composable
fun DashboardCarousel(fotoList: List<com.example.ukonnect2.ui.viewmodel.FotoItem>) {
    if (fotoList.isEmpty()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "Belum ada foto kegiatan", color = Color.Gray)
            }
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { fotoList.size })

    LaunchedEffect(fotoList.size) {
        if (fotoList.size <= 1) return@LaunchedEffect
        while (true) {
            delay(3500)
            val next = (pagerState.currentPage + 1) % fotoList.size
            pagerState.animateScrollToPage(next)
        }
    }

    Column {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = fotoList[page]
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.keterangan,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(fotoList.size.coerceAtMost(10)) { i ->
                val isSelected = pagerState.currentPage == i
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (isSelected) 7.dp else 5.dp),
                    shape = CircleShape,
                    color = if (isSelected) Color(0xFFFF9800) else Color(0xFFE0E0E0)
                ) {}
            }
        }
    }
}

// ✅ Fungsi tombol aksi cepat
@Composable
fun QuickActionButton(
    label: String,
    icon: Int,
    background: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = background,
            contentColor = textColor
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .width(160.dp)
            .height(60.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = label,
                tint = textColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ✅ MainScreen
@Composable
fun MainScreen(
    peminjamanVM: PeminjamanViewModel = viewModel(),
    galeriVM: GaleriViewModel = viewModel(),
    onGoGaleri: () -> Unit,      // ✅ Ganti parameter dari onGoPinjam ke onGoGaleri
    onGoAbsensi: () -> Unit,
    onGoProfil: () -> Unit,
    onGoAktivitas: () -> Unit,
    onGoBeranda: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    
    var aktivitasDiikuti by remember { mutableStateOf(0) }
    val fotoDiGaleri = galeriVM.galeriList.size
    LaunchedEffect(Unit) {
        galeriVM.refresh()
    }
    
    // Ambil data absensi dari API
    var totalAbsensi by remember { mutableStateOf(0) }
    var suksesAbsensi by remember { mutableStateOf(0) }

    fun refreshAbsensi() {
        coroutineScope.launch {
            try {
                val api = RetrofitClient.instance
                val token = SessionManager.getToken()
                if (token != null) {
                    val absensiList = api.getAbsensi()
                    totalAbsensi = absensiList.size
                    suksesAbsensi = absensiList.count { absensi ->
                        absensi.status == "hadir" || absensi.status == "Hadir"
                    }
                } else {
                    totalAbsensi = 0
                    suksesAbsensi = 0
                }
            } catch (e: Exception) {
                // Keep current values if API fails
            }
        }
    }

    fun refreshAktivitas() {
        coroutineScope.launch {
            try {
                val api = RetrofitClient.instance
                val token = SessionManager.getToken()
                if (token != null) {
                    val aktivitasList = api.getAktivitas()
                    aktivitasDiikuti = aktivitasList.count { aktivitas ->
                        val s = aktivitas.status
                        s.equals("COMPLETED", ignoreCase = true) ||
                            s.equals("SELESAI", ignoreCase = true) ||
                            s.equals("Selesai", ignoreCase = true)
                    }
                } else {
                    aktivitasDiikuti = 0
                }
            } catch (_: Exception) {
                // Keep current values if API fails
            }
        }
    }
    
    LaunchedEffect(Unit) {
        refreshAbsensi()
        refreshAktivitas()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshAbsensi()
                refreshAktivitas()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val persentaseKehadiran = remember(totalAbsensi, suksesAbsensi) {
        if (totalAbsensi <= 0) 0 else ((suksesAbsensi * 100f) / totalAbsensi).toInt().coerceIn(0, 100)
    }

    val jumlahDipinjam = peminjamanVM.loansAktif().sumOf { it.jumlah }

    Scaffold(
        containerColor = Color(0xFFF8FAFB)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize()
        ) {
            // 🔹 HEADER
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier.size(50.dp),
                        shape = CircleShape,
                        color = Color(0xFFFFE0B2)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_profile),
                            contentDescription = "Profile",
                            tint = Color(0xFFFF9800),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Selamat Datang, Saringan!",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B1B1B)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            DashboardCarousel(fotoList = galeriVM.galeriList)

            Spacer(Modifier.height(16.dp))

            // 🔹 STATISTIK
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatCard(aktivitasDiikuti.toString(), "Aktivitas Diikuti", R.drawable.ic_calendar)
                    StatCard(totalAbsensi.toString(), "Total Kehadiran", R.drawable.ic_check)
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatCard(jumlahDipinjam.toString(), "Alat Dipinjam", R.drawable.ic_ball)
                    StatCard(fotoDiGaleri.toString(), "Foto di Galeri", R.drawable.ic_gallery)
                }
            }

            Spacer(Modifier.height(24.dp))

            // 🔹 AKSI CEPAT
            Text(
                text = "Aksi Cepat",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B1B1B)
            )
            Spacer(Modifier.height(12.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                QuickActionButton(
                    label = "Riwayat Absensi",
                    icon = R.drawable.ic_qr,
                    background = Color(0xFFFF9800),
                    textColor = Color.White,
                    onClick = onGoAbsensi
                )
                QuickActionButton(
                    label = "Galeri",                     // ✅ Ubah dari "Pinjam Alat"
                    icon = R.drawable.ic_gallery,         // ✅ Ubah ikon ke galeri
                    background = Color(0xFFFFE0B2),
                    textColor = Color(0xFFFF9800),
                    onClick = onGoGaleri                  // ✅ Arahkan ke fungsi Galeri
                )
            }
        }
    }
}
