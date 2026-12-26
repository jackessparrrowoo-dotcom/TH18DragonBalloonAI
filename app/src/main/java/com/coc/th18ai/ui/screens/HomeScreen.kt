package com.coc.th18ai.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.th18ai.data.catalog.Th18Catalog
import com.coc.th18ai.service.*
import com.coc.th18ai.ui.MainViewModel
import com.coc.th18ai.ui.components.*
import com.coc.th18ai.ui.theme.*

@Composable
fun HomeScreen(
    vm: MainViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val activeArmy by vm.activeArmy.collectAsState()
    val heroes by vm.heroLoadouts.collectAsState()
    val stats by vm.farmingStats.collectAsState()
    val wall by vm.wallReport.collectAsState()
    val scan by vm.scanState.collectAsState()
    val hud by OverlayStateController.state.collectAsState()

    val readyHeroes = heroes.filter { it.isSelectedForBattle && it.isAvailable && it.upgradeStatus != "UPGRADING" }
    val upgradingCount = heroes.count { it.upgradeStatus == "UPGRADING" || !it.isAvailable }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2D1B69), Color(0xFF132A4F), Color(0xFF121024))
                        ),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill("TH18 COMPANION", GoldAccent)
                        Spacer(Modifier.width(8.dp))
                        StatusPill("MANUAL PLAY ONLY", EmeraldSuccess)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "TH18 Dragon Balloon AI",
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "Intelligent Balloon + Dragon Rider planner, farming profit optimizer & TH18 wall tracker.",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onNavigate("scanner") },
                            colors = ButtonDefaults.buttonColors(containerColor = PurpleGlow),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.DocumentScanner, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan Village", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onNavigate("strategy") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AirplanemodeActive, null, Modifier.size(16.dp), tint = BlueGlow)
                            Spacer(Modifier.width(6.dp))
                            Text("Attack Plan", color = BlueGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // KPI Row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("AVG NET PROFIT", formatCompact(stats.avgNetProfitPerAttack), GoldAccent, Modifier.weight(1f))
                MetricBox("SESSIONS", "${stats.totalSessions}", BlueGlow, Modifier.weight(1f))
                MetricBox("3★ RATE", "${"%.0f".format(stats.threeStarRate)}%", EmeraldSuccess, Modifier.weight(1f))
            }
        }

        // Wall Progress Connection Card
        item {
            GamingCard(borderColors = listOf(GoldAccent.copy(alpha = 0.7f), PurpleGlow.copy(alpha = 0.4f))) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = CardBorder,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(PurpleGlow, BlueGlow, GoldAccent, PurpleGlow)),
                                startAngle = -90f,
                                sweepAngle = (wall.progressPct / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text("${"%.0f".format(wall.progressPct)}%", color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("TH18 Wall Manager", color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        Text("${wall.maxLevelWalls} / ${wall.totalWalls} Maxed · ${wall.remainingWalls} left", color = TextMuted, fontSize = 12.sp)
                        Text("Est. ~${wall.estimatedSessionsRequired} farming sessions", color = BlueGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onNavigate("walls") }) {
                        Icon(Icons.Default.ChevronRight, null, tint = GoldAccent)
                    }
                }
            }
        }

        // Active Army + Ready Heroes
        item {
            GamingCard {
                SectionHeader("Active Loadout", activeArmy?.name ?: "No army selected") {
                    TextButton(onClick = { onNavigate("strategy") }) {
                        Text("Edit", color = BlueGlow, fontSize = 12.sp)
                    }
                }
                val loons = activeArmy?.troopsJson?.get("balloon") ?: 0
                val riders = activeArmy?.troopsJson?.get("dragon_rider") ?: 0
                val siege = Th18Catalog.siegeById(activeArmy?.siegeId ?: "")?.name ?: "Stone Slammer"
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill("$loons× Balloons", BlueGlow)
                    StatusPill("$riders× Dragon Riders", PurpleSoft)
                    StatusPill(siege, GoldAccent)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Ready Squad: ${readyHeroes.joinToString(" · ") { Th18Catalog.heroById(it.heroId)?.shortName ?: it.heroId }}",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (upgradingCount > 0) {
                        StatusPill("$upgradingCount Upgrading", CrimsonDanger)
                    }
                }
            }
        }

        // Floating HUD Companion Dashboard Control Card
        item {
            GamingCard(borderColors = listOf(BlueGlow.copy(alpha = 0.7f), PurpleGlow.copy(alpha = 0.5f))) {
                SectionHeader("Floating Bot HUD", if (hud.isOverlayRunning) "Overlay Active · ${hud.runState.name}" else "Companion Overlay Ready") {
                    StatusPill(if (hud.isOverlayRunning) "LIVE" else "OFF", if (hud.isOverlayRunning) EmeraldSuccess else TextMuted)
                }
                Text(
                    "Draggable tactical HUD for manual Clash of Clans gameplay: Strategy, Army, Heroes, and Spells.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (Settings.canDrawOverlays(context)) {
                                FloatingHudService.start(context)
                                OverlayStateController.setRunState(HudRunState.ANALYZING)
                            } else {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PurpleGlow),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text("Start HUD", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            OverlayStateController.setRunState(
                                if (hud.runState == HudRunState.PAUSED) HudRunState.ANALYZING else HudRunState.PAUSED
                            )
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(if (hud.runState == HudRunState.PAUSED) "Resume" else "Pause", color = BlueGlow, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            OverlayStateController.setRunState(HudRunState.IDLE)
                            FloatingHudService.stop(context)
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text("Stop", color = CrimsonDanger, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HudTab.entries.forEach { tab ->
                        FilterChip(
                            selected = hud.activeTab == tab,
                            onClick = { OverlayStateController.setTab(tab) },
                            label = { Text(tab.label, fontSize = 10.sp) }
                        )
                    }
                }
                val previewText = when (hud.activeTab) {
                    HudTab.STRATEGY -> hud.strategySummary
                    HudTab.ARMY -> hud.armySummary
                    HudTab.HEROES -> hud.heroSummary
                    HudTab.SPELLS -> hud.spellSummary
                }
                Text(
                    "Preview: $previewText",
                    color = GoldBright,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // Latest Scan & Quick Navigation
        item {
            GamingCard {
                SectionHeader("Latest Village Scan", "${scan.label} · ${if (scan.isVerified) "VERIFIED" else "ESTIMATED"}")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBox("EST. GOLD", formatCompact(scan.estimatedGold), GoldAccent, Modifier.weight(1f))
                    MetricBox("EST. ELIXIR", formatCompact(scan.estimatedElixir), PurpleSoft, Modifier.weight(1f))
                    MetricBox("CONF.", "${(scan.detectionConfidence * 100).toInt()}%", BlueGlow, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Compliance: Zero memory reading, code injection, or automated taps. All attacks & upgrades stay 100% player-controlled.",
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }
        }
    }
}
