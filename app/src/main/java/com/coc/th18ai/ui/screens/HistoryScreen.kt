package com.coc.th18ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.th18ai.data.local.ReplayLogEntity
import com.coc.th18ai.ui.MainViewModel
import com.coc.th18ai.ui.components.*
import com.coc.th18ai.ui.theme.*
import kotlin.math.max

@Composable
fun HistoryScreen(vm: MainViewModel) {
    val sessions by vm.farmingSessions.collectAsState()
    val stats by vm.farmingStats.collectAsState()
    val replays by vm.replayLogs.collectAsState()
    val savedPlans by vm.savedStrategies.collectAsState()
    val activeArmy by vm.activeArmy.collectAsState()

    var tab by remember { mutableIntStateOf(0) }
    var showLogSession by remember { mutableStateOf(false) }
    var showLogReplay by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TabRow(selectedTabIndex = tab, containerColor = MidnightSurface, contentColor = GoldAccent) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Farming Log", fontSize = 12.sp) })
            Tab(tab == 1, { tab = 1 }, text = { Text("Replays", fontSize = 12.sp) })
            Tab(tab == 2, { tab = 2 }, text = { Text("Saved Plans", fontSize = 12.sp) })
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                0 -> {
                    item {
                        SectionHeader("Farming Resource Tracker", "Before/after totals, army cost & net profit.") {
                            FilledTonalButton(onClick = { showLogSession = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Log", fontSize = 11.sp)
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBox("GOLD GAINED", formatCompact(stats.totalGoldGained), GoldAccent, Modifier.weight(1f))
                            MetricBox("ELIXIR GAINED", formatCompact(stats.totalElixirGained), PurpleSoft, Modifier.weight(1f))
                            MetricBox("DARK GAINED", formatCompact(stats.totalDarkGained), BlueGlow, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBox("COSTS", formatCompact(stats.totalArmyCost + stats.totalSpellCost), CrimsonDanger, Modifier.weight(1f))
                            MetricBox("NET PROFIT", formatCompact(stats.netFarmingProfit), EmeraldSuccess, Modifier.weight(1f))
                            MetricBox("AVG LOOT", formatCompact(stats.avgGoldPerAttack + stats.avgElixirPerAttack), GoldAccent, Modifier.weight(1f))
                        }
                    }
                    // Simple trend bar chart
                    if (sessions.isNotEmpty()) {
                        item {
                            GamingCard {
                                Text("Recent Net Profit Trend", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Spacer(Modifier.height(10.dp))
                                val recent = sessions.take(8).reversed()
                                val maxVal = max(1L, recent.maxOf { kotlin.math.abs(it.netProfit) })
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(90.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    recent.forEach { s ->
                                        val frac = (kotlin.math.abs(s.netProfit).toFloat() / maxVal).coerceIn(0.1f, 1f)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fillMaxHeight(frac)
                                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                    .background(if (s.netProfit >= 0) EmeraldSuccess else CrimsonDanger)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(sessions, key = { it.id }) { s ->
                        GamingCard {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(s.villageLabel.ifBlank { "Farming Session" }, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${s.stars}★ · ${s.destructionPercent}% · ${s.armyUsed}", color = TextMuted, fontSize = 10.sp)
                                }
                                StatusPill("Net ${formatCompact(s.netProfit)}", if (s.netProfit >= 0) EmeraldSuccess else CrimsonDanger)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "G: +${formatCompact(s.goldGained)} · E: +${formatCompact(s.elixirGained)} · DE: +${formatCompact(s.darkGained)} · Cost: -${formatCompact(s.armyCost + s.spellCost)}",
                                color = GoldBright,
                                fontSize = 11.sp
                            )
                            Row(Modifier.fillMaxWidth(), Arrangement.End) {
                                IconButton(onClick = { vm.deleteFarmingSession(s.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        val avgPct = if (replays.isNotEmpty()) replays.map { it.destructionPercent }.average() else 0.0
                        val threeStar = if (replays.isNotEmpty()) replays.count { it.stars == 3 } * 100f / replays.size else 0f
                        SectionHeader("Attack Replay Analysis", "Track failure modes & refine your Dragon Rider push.") {
                            FilledTonalButton(onClick = { showLogReplay = true }) { Text("+ Replay", fontSize = 11.sp) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBox("REPLAYS", "${replays.size}", BlueGlow, Modifier.weight(1f))
                            MetricBox("3★ RATE", "${"%.0f".format(threeStar)}%", EmeraldSuccess, Modifier.weight(1f))
                            MetricBox("AVG %", "${"%.0f".format(avgPct)}%", GoldAccent, Modifier.weight(1f))
                        }
                    }
                    items(replays, key = { it.id }) { r ->
                        GamingCard {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.baseName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("${r.armyUsed} · ${r.directionUsed}", color = TextMuted, fontSize = 11.sp)
                                }
                                StatusPill("${r.stars}★ · ${r.destructionPercent}%", if (r.stars == 3) EmeraldSuccess else GoldAccent)
                            }
                            if (r.failureReason.isNotBlank() && r.failureReason != "None") {
                                Text("Weakness: ${r.failureReason}", color = CrimsonDanger, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                            }
                            if (r.notes.isNotBlank()) {
                                Text(r.notes, color = TextMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.End) {
                                IconButton(onClick = { vm.deleteReplay(r.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        SectionHeader("Saved Attack Strategies", "Persisted in Room database.")
                    }
                    if (savedPlans.isEmpty()) {
                        item {
                            GamingCard { Text("Save any generated plan from Attack Strategy to review it here.", color = TextMuted, fontSize = 12.sp) }
                        }
                    }
                    items(savedPlans, key = { it.id }) { sp ->
                        GamingCard {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(sp.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Best: ${sp.bestDirection} · ${sp.armyName}", color = BlueGlow, fontSize = 11.sp)
                                }
                                IconButton(onClick = { vm.deleteStrategy(sp.id) }) {
                                    Icon(Icons.Default.Delete, null, tint = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogSession) {
        RecordFarmingSessionDialog(
            defaultArmy = activeArmy?.name ?: "Balloon + Dragon Rider",
            onDismiss = { showLogSession = false },
            onSave = {
                vm.recordFarmingSession(it)
                showLogSession = false
            }
        )
    }

    if (showLogReplay) {
        LogReplayDialog(
            defaultArmy = activeArmy?.name ?: "Balloon + Dragon Rider",
            onDismiss = { showLogReplay = false },
            onSave = {
                vm.logReplay(it)
                showLogReplay = false
            }
        )
    }
}

@Composable
private fun LogReplayDialog(
    defaultArmy: String,
    onDismiss: () -> Unit,
    onSave: (ReplayLogEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var dir by remember { mutableStateOf("South-West") }
    var reason by remember { mutableStateOf("None") }
    var notes by remember { mutableStateOf("") }
    var pct by remember { mutableStateOf("100") }
    var stars by remember { mutableIntStateOf(3) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        title = { Text("Log Replay Analysis", color = GoldAccent, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Base Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..3).forEach { s ->
                        FilterChip(selected = stars == s, onClick = { stars = s }, label = { Text("$s★") })
                    }
                }
                OutlinedTextField(pct, { pct = it.filter(Char::isDigit) }, label = { Text("Destruction %") }, singleLine = true)
                OutlinedTextField(dir, { dir = it }, label = { Text("Entry Direction") }, singleLine = true)
                OutlinedTextField(reason, { reason = it }, label = { Text("Failure Reason (if <3★)") }, singleLine = true)
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes / Lessons") })
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ReplayLogEntity(
                            baseName = name.ifBlank { "War Attack" },
                            stars = stars,
                            destructionPercent = (pct.toIntOrNull() ?: 0).coerceIn(0, 100),
                            armyUsed = defaultArmy,
                            directionUsed = dir,
                            failureReason = reason,
                            notes = notes
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PurpleGlow)
            ) {
                Text("Save Replay")
            }
        }
    )
}
