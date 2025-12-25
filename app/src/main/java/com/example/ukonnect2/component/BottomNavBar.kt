package com.example.ukonnect2.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ukonnect2.R

data class BottomNavItem(
    val route: String,
    val title: String,
    val icon: Int
)

@Composable
fun BottomNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onAbsenClick: () -> Unit
) {
    val orange = Color(0xFFFF9800)
    val gray = Color(0xFF374151)

    // Highlight Beranda jika rute saat ini adalah galeri atau absensi
    val effectiveRoute = when (currentRoute) {
        "galeri", "absensi" -> "beranda"
        else -> currentRoute
    }

    val items = listOf(
        BottomNavItem("beranda", "Beranda", R.drawable.ic_home),
        BottomNavItem("aktivitas", "Aktivitas", R.drawable.ic_calendar),
        BottomNavItem("pinjam", "Pinjam", R.drawable.ic_borrow),
        BottomNavItem("profil", "Profil", R.drawable.ic_profile)
    )

    Box {
        NavigationBar(
            containerColor = Color.White,
            tonalElevation = 8.dp
        ) {
            items.forEachIndexed { index, item ->
                if (index == 2) Spacer(Modifier.weight(0.3f)) // Space untuk FAB

                val selected = effectiveRoute == item.route

                NavigationBarItem(
                    selected = selected,
                    onClick = { onNavigate(item.route) },
                    icon = {
                        Icon(
                            painter = painterResource(id = item.icon),
                            contentDescription = item.title,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(text = item.title, fontSize = 10.sp)
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = orange,
                        selectedTextColor = orange,
                        unselectedIconColor = gray,
                        unselectedTextColor = gray,
                        indicatorColor = Color.Transparent // Menghilangkan background bulat/pill
                    )
                )
            }
        }

        FloatingActionButton(
            onClick = onAbsenClick,
            containerColor = orange,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-24).dp)
                .size(60.dp),
            elevation = FloatingActionButtonDefaults.elevation(4.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_qr),
                contentDescription = "Scan QR",
                modifier = Modifier.size(28.dp)
            )
        }
    }
}