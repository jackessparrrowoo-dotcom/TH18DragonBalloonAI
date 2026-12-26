package com.coc.th18ai.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.th18ai.ui.MainViewModel
import com.coc.th18ai.ui.components.*
import com.coc.th18ai.ui.theme.*

@Composable
fun WallManagerScreen(vm: MainViewModel) {
    val wall by vm.wallEntity.collectAsState()
    val report by vm.wallReport.collectAsState()
    val stats by vm.farmingStats.collectAsState()

    var costText by remember(wall.costPerWallUpgrade) { mutableStateOf(wall.costPerWallUpgrade.toString()) }
    var totalText by remember(wall.totalWalls) { mutableStateOf(wall.totalWalls.toString()) }
    var maxedText by remember(wall.maxLevelWalls) { mutableStateOf(wall.maxLevelWalls.toString()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader("Wall Manager", "Connected live to your Farming Resource Tracker.") {
                StatusPill(report.dataSource.uppercase(), BlueGlow)
            }
        }

        // Progress Ring Hero Card
        item {
            GamingCard(borderColors = listOf(GoldAccent, PurpleGlow, BlueGlow)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.size(164.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = CardBorder,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(14.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(PurpleGlow, BlueGlow, GoldAccent, PurpleGlow)),
                                startAngle = -90f,
                                sweepAngle = (report.progressPct / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(14.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${"%.1f".format(report.progressPct)}%", color = GoldAccent, fontSize = 28.sp, fontWeight = FontWeight.Black)
                            Text("${report.maxLevelWalls} / ${report.totalWalls}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Lv ${report.maxWallLevel} MAX", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricBox("REMAINING", "${report.remainingWalls}", CrimsonDanger, Modifier.weight(1f))
                        MetricBox("REQUIRED", formatCompact(report.requiredResources), GoldAccent, Modifier.weight(1f))
                        MetricBox("EST. SESSIONS", "${report.estimatedSessionsRequired}", BlueGlow, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(report.sessionsBasis, color = BlueGlow, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Quick Upgrade Controls
        item {
            GamingCard {
                Text("Quick Upgrade Counter", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Tap after upgrading walls manually in Clash of Clans:", color = TextMuted, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(-5, -1, 1, 5, 10).forEach { delta ->
                        FilledTonalButton(
                            onClick = {
                                val next = (wall.maxLevelWalls + delta).coerceIn(0, wall.totalWalls)
                                vm.updateWallProgress(wall.copy(maxLevelWalls = next, dataSource = "player_verified"))
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(if (delta > 0) "+$delta" else "$delta", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { vm.estimateWallFromCurrentScan() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Estimate From Latest Village Scan (CV)", color = GoldAccent, fontSize = 12.sp)
                }
            }
        }

        // Configurable Values
        item {
            GamingCard {
                Text("Configurable Wall Settings", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalText,
                        onValueChange = { totalText = it.filter(Char::isDigit) },
                        label = { Text("Total Walls") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxedText,
                        onValueChange = { maxedText = it.filter(Char::isDigit) },
                        label = { Text("Maxed Walls") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter(Char::isDigit) },
                    label = { Text("Upgrade Cost per Wall (Gold OR Elixir)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val total = (totalText.toIntOrNull() ?: 325).coerceAtLeast(1)
                        val maxed = (maxedText.toIntOrNull() ?: 0).coerceIn(0, total)
                        val cost = (costText.toLongOrNull() ?: 8_000_000L).coerceAtLeast(0L)
                        vm.updateWallProgress(
                            wall.copy(
                                totalWalls = total,
                                maxLevelWalls = maxed,
                                costPerWallUpgrade = cost,
                                dataSource = "player_verified"
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PurpleGlow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Wall Progress", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Farming Integration Breakdown
        item {
            GamingCard {
                SectionHeader("Farming Integration Summary", "Live link to your History / Resource Tracker")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBox("TOTAL PROFIT", formatCompact(stats.netFarmingProfit), EmeraldSuccess, Modifier.weight(1f))
                    MetricBox("AVG G+E", formatCompact(stats.avgGoldPerAttack + stats.avgElixirPerAttack), GoldAccent, Modifier.weight(1f))
                    MetricBox("WALLS/DAY*", "${if (stats.avgNetProfitPerAttack > 0) (stats.avgNetProfitPerAttack * 5 / wall.costPerWallUpgrade.coerceAtLeast(1)) else 0}", BlueGlow, Modifier.weight(1f))
                }
                Text("*Assumes ~5 farming attacks per day at your current average net loot.", color = TextMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}
