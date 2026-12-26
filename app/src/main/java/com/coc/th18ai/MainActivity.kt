package com.coc.th18ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.coc.th18ai.ui.MainViewModel
import com.coc.th18ai.ui.screens.*
import com.coc.th18ai.ui.theme.*

private data class NavDestination(val route: String, val label: String, val icon: ImageVector)

private val mainDestinations = listOf(
    NavDestination("home", "Home", Icons.Default.Home),
    NavDestination("scanner", "Scan", Icons.Default.DocumentScanner),
    NavDestination("farming", "Farm", Icons.Default.TrendingUp),
    NavDestination("strategy", "Attack", Icons.Default.AirplanemodeActive),
    NavDestination("walls", "Walls", Icons.Default.GridView),
    NavDestination("heroes", "Heroes", Icons.Default.Shield),
    NavDestination("history", "History", Icons.Default.History)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as Th18Application
        setContent {
            Th18Theme {
                val vm: MainViewModel = viewModel(
                    factory = MainViewModel.Factory(
                        repository = app.repository,
                        tfliteAvailable = app.tfliteDetector.isModelLoaded
                    )
                )
                Th18AppRoot(vm)
            }
        }
    }
}

@Composable
private fun Th18AppRoot(vm: MainViewModel) {
    var currentRoute by remember { mutableStateOf("home") }
    val snackbarHostState = remember { SnackbarHostState() }
    val toast by vm.toastMessage.collectAsState()

    LaunchedEffect(toast) {
        if (!toast.isNullOrBlank()) {
            snackbarHostState.showSnackbar(toast!!)
            vm.clearToast()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().background(ObsidianBg),
        containerColor = ObsidianBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MidnightSurface)
                    .navigationBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                mainDestinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) PurpleGlow.copy(alpha = 0.22f) else MidnightSurface)
                            .clickable { currentRoute = dest.route }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            dest.icon,
                            contentDescription = dest.label,
                            tint = if (selected) GoldAccent else TextMuted,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            dest.label,
                            color = if (selected) TextPrimary else TextMuted,
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(ObsidianBg)
        ) {
            when (currentRoute) {
                "home" -> HomeScreen(vm, onNavigate = { currentRoute = it })
                "scanner" -> VillageScannerScreen(vm)
                "farming" -> FarmingPlannerScreen(vm, onOpenStrategy = { currentRoute = "strategy" })
                "strategy" -> AttackStrategyScreen(vm)
                "walls" -> WallManagerScreen(vm)
                "heroes" -> HeroesScreen(vm)
                "history" -> HistoryScreen(vm)
            }
        }
    }
}
