package com.example.ukonnect2

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// --- IMPORTS UI & VIEWMODEL ---
import com.example.ukonnect2.ui.screen.PeminjamanViewModel
import com.example.ukonnect2.ui.viewmodel.GaleriViewModel
import com.example.ukonnect2.ui.component.BottomNavBar
import com.example.ukonnect2.ui.screen.*
import com.example.ukonnect2.ui.theme.UKOnnect2Theme

// --- IMPORTS NETWORK & SERVICE ---
import com.example.ukonnect2.network.SessionManager
import com.example.ukonnect2.network.AbsensiUpsertRequest
import com.example.ukonnect2.network.RetrofitClient
import com.example.ukonnect2.services.FCMTokenManager

// --- IMPORTS SCHEDULERS ---
import com.example.ukonnect2.notifications.AbsensiScheduler
import com.example.ukonnect2.notifications.AktivitasReminderScheduler
import com.example.ukonnect2.notifications.GaleriReminderScheduler
import com.example.ukonnect2.notifications.LoanReminderScheduler

class MainActivity : ComponentActivity() {

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Inisialisasi Session & FCM
        SessionManager.init(applicationContext)
        FCMTokenManager(applicationContext).initializeFCMToken()

        // 2. Izin Notifikasi (Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                requestNotificationPermissionLauncher.launch(permission)
            }
        }

        // 3. Inisialisasi 4 Scheduler Khusus
        val absensiScheduler = AbsensiScheduler(applicationContext)
        val galeriScheduler = GaleriReminderScheduler(applicationContext)
        val aktivitasScheduler = AktivitasReminderScheduler(applicationContext)
        val loanScheduler = LoanReminderScheduler(applicationContext)

        // Konfigurasi Jam Sesuai Request
        absensiScheduler.scheduleDailyReminders(20, 25, 20, 30) // Masuk 20:25, Pulang 20:30
        galeriScheduler.scheduleDailyCheck(18, 10)             // Galeri 18:10
        aktivitasScheduler.scheduleDailyAktivitasCheck(23, 0)  // Aktivitas 23:00

        setContent {
            UKOnnect2Theme {
                val navController = rememberNavController()

                NavHost(navController = navController, startDestination = "login") {

                    composable("login") {
                        LoginScreen(onLoginSuccess = {
                            navController.navigate("main") {
                                popUpTo("login") { inclusive = true }
                            }
                        })
                    }

                    composable("main") {
                        val innerNav = rememberNavController()
                        val peminjamanVM: PeminjamanViewModel = viewModel()
                        val galeriVM: GaleriViewModel = viewModel()

                        // Mendapatkan rute aktif untuk highlight BottomNav
                        val navBackStackEntry by innerNav.currentBackStackEntryAsState()
                        val currentInnerRoute = navBackStackEntry?.destination?.route

                        Scaffold(
                            bottomBar = {
                                BottomNavBar(
                                    currentRoute = currentInnerRoute,
                                    onNavigate = { route ->
                                        // Logic khusus agar saat di galeri klik beranda tidak numpuk stack
                                        if (currentInnerRoute == "galeri" && route == "beranda") {
                                            innerNav.popBackStack("beranda", false)
                                        } else {
                                            innerNav.navigate(route) {
                                                popUpTo(innerNav.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    onAbsenClick = { navController.navigate("qr_scanner") }
                                )
                            }
                        ) { innerPadding ->
                            NavHost(
                                navController = innerNav,
                                startDestination = "beranda",
                                modifier = Modifier.padding(innerPadding)
                            ) {
                                composable("beranda") {
                                    MainScreen(
                                        peminjamanVM = peminjamanVM,
                                        galeriVM = galeriVM,
                                        onGoGaleri = { innerNav.navigate("galeri") },
                                        onGoAbsensi = { innerNav.navigate("absensi") },
                                        onGoProfil = { innerNav.navigate("profil") },
                                        onGoAktivitas = { innerNav.navigate("aktivitas") },
                                        onGoBeranda = { /* Already here */ }
                                    )
                                }
                                composable("aktivitas") { AktivitasScreen() }
                                composable("galeri") { GaleriScreen(onBack = { innerNav.popBackStack() }) }
                                composable("pinjam") { PinjamScreen(viewModel = peminjamanVM) }
                                composable("profil") {
                                    ProfilScreen(onLogout = {
                                        navController.navigate("login") { popUpTo("main") { inclusive = true } }
                                    })
                                }
                                composable("absensi") { AbsensiScreen(onBack = { innerNav.popBackStack() }) }
                            }
                        }
                    }

                    composable("qr_scanner") {
                        QrScannerScreen(
                            onBack = { navController.popBackStack() },
                            onQrCodeScanned = { qrValue ->
                                val now = System.currentTimeMillis()
                                val tanggal = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(now))
                                val jam = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
                                val tipe = if (qrValue.contains("PULANG", true)) "Pulang" else "Masuk"

                                lifecycleScope.launch {
                                    try {
                                        RetrofitClient.instance.upsertAbsensi(
                                            AbsensiUpsertRequest(
                                                id = UUID.randomUUID().toString(),
                                                tanggal = tanggal, jam = jam,
                                                tipe = tipe, qrValue = qrValue, status = "Berhasil"
                                            )
                                        )
                                        Toast.makeText(applicationContext, "Absen $tipe Berhasil", Toast.LENGTH_SHORT).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(applicationContext, "Gagal kirim data", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}