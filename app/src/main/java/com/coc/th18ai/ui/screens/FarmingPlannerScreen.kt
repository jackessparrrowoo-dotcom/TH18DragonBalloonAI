package com.coc.th18ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.th18ai.data.local.FarmingSessionEntity
import com.coc.th18ai.data.model.FarmingScoringConfig
import com.coc.th18ai.domain.FarmingPlannerEngine
import com.coc.th18ai.ui.MainViewModel
import com.coc.th18ai.ui.components.*
import com.coc.th18ai.ui.theme.*

@Composable
fun FarmingPlannerScreen(
    vm: MainViewModel,
    onOpenStrategy: () -> Unit
) {
    val villages by vm.analyzedVillages.collectAsState()
    val config by vm.scoringConfig.collectAsState()
    val stats by vm.farmingStats.collectAsState()
    val activeArmy by vm.activeArmy.collectAsState()

    var armyCostText by remember { mutableStateOf(config.estimatedArmyReplacementCost.toString()) }
    var spellCostText by remember { mutableStateOf(config.estimatedSpellReplacementCost.toString()) }
    var riskText by remember { mutableStateOf(config.riskPenaltyPerThreatPoint.toString()) }
    var minScoreText by remember { mutableStateOf(config.minConsiderScore.toString()) }
    var showRecordDialog by remember { mutableStateOf(false) }

    // Re-score every stored village live with the user's current formula config
    val ranked = remember(villages, config) {
        villages.map { v ->
            val structs = listOfNotNull<com.coc.th18ai.data.model.ScannedStructure>()
            val parsed = runCatching {
                com.google.gson.Gson().fromJson<List<com.coc.th18ai.data.model.ScannedStructure>>(
                    v.structuresJson,
                    object : com.google.gson.reflect.TypeToken<List<com.coc.th18ai.data.model.ScannedStructure>>() {}.type
                )
            }.getOrDefault(structs)
            v to FarmingPlannerEngine.scoreVillage(v.estimatedGold, v.estimatedElixir, parsed, config)
        }.sortedByDescending { it.second.villageScore }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                "AI Farming Planner",
                "Rank scanned villages & decide CONSIDER vs SKIP using your profit formula."
            ) {
                Button(
                    onClick = { showRecordDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.AddCircle, null, Modifier.size(16.dp), tint = ObsidianBg)
                    Spacer(Modifier.width(4.dp))
                    Text("Log Attack", color = ObsidianBg, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        // Stats snapshot
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricBox("NET PROFIT", formatCompact(stats.netFarmingProfit), GoldAccent, Modifier.weight(1f))
                MetricBox("AVG/ATTACK", formatCompact(stats.avgNetProfitPerAttack), BlueGlow, Modifier.weight(1f))
                MetricBox("AVG DARK", formatCompact(stats.avgDarkPerAttack), PurpleSoft, Modifier.weight(1f))
            }
        }

        // Configurable Scoring Formula Card
        item {
            GamingCard(borderColors = listOf(PurpleGlow, GoldAccent.copy(alpha = 0.55f))) {
                Text("Configurable Village Score Formula", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    "Score = (Est. Gold + Est. Elixir) − Army Cost − Spell Cost − Risk Penalty",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = armyCostText,
                        onValueChange = { armyCostText = it.filter(Char::isDigit) },
                        label = { Text("Army Cost", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = spellCostText,
                        onValueChange = { spellCostText = it.filter(Char::isDigit) },
                        label = { Text("Spell Cost", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = riskText,
                        onValueChange = { riskText = it.filter(Char::isDigit) },
                        label = { Text("Risk / Threat", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minScoreText,
                        onValueChange = { minScoreText = it.filter(Char::isDigit) },
                        label = { Text("Min Score", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        vm.updateScoringConfig(
                            FarmingScoringConfig(
                                estimatedArmyReplacementCost = armyCostText.toLongOrNull() ?: 0L,
                                estimatedSpellReplacementCost = spellCostText.toLongOrNull() ?: 0L,
                                riskPenaltyPerThreatPoint = riskText.toLongOrNull() ?: 4_500L,
                                minConsiderScore = minScoreText.toLongOrNull() ?: 450_000L
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PurpleGlow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Apply Formula & Re-Rank", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Text(
                    "Note: Army training costs default to 0 (Clash Anytime). Customize above for strict budget planning.",
                    color = TextMuted,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        item {
            SectionHeader("Ranked Villages (${ranked.size})", "Sorted by live Village Score")
        }

        if (ranked.isEmpty()) {
            item {
                GamingCard {
                    Text("No analyzed villages stored yet. Scan a screenshot in Village Scanner!", color = TextMuted, fontSize = 12.sp)
                }
            }
        }

        items(ranked, key = { it.first.id }) { (village, breakdown) ->
            val recColor = if (breakdown.recommendation == "CONSIDER") EmeraldSuccess else CrimsonDanger
            GamingCard(borderColors = listOf(recColor.copy(alpha = 0.7f), PurpleGlow.copy(alpha = 0.35f))) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(village.label, color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 3.dp)) {
                            StatusPill(if (village.isVerified) "VERIFIED" else "ESTIMATED", if (village.isVerified) EmeraldSuccess else GoldAccent)
                            StatusPill(breakdown.difficultyLabel, BlueGlow)
                        }
                    }
                    StatusPill(breakdown.recommendation, recColor)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricBox("SCORE", formatCompact(breakdown.villageScore), recColor, Modifier.weight(1f))
                    MetricBox("G + E", formatCompact(breakdown.grossLoot), GoldAccent, Modifier.weight(1f))
                    MetricBox("RISK -", formatCompact(breakdown.riskPenalty), CrimsonDanger, Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                breakdown.reasons.take(2).forEach { r ->
                    Text("• $r", color = TextMuted, fontSize = 11.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        vm.loadVillageForPlanning(village)
                        onOpenStrategy()
                    }) {
                        Text("Open Attack Plan →", color = BlueGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { vm.deleteVillage(village.id) }) {
                        Icon(Icons.Default.Delete, null, tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showRecordDialog) {
        RecordFarmingSessionDialog(
            defaultArmy = activeArmy?.name ?: "Balloon + Dragon Rider",
            onDismiss = { showRecordDialog = false },
            onSave = {
                vm.recordFarmingSession(it)
                showRecordDialog = false
            }
        )
    }
}

@Composable
fun RecordFarmingSessionDialog(
    defaultArmy: String,
    onDismiss: () -> Unit,
    onSave: (FarmingSessionEntity) -> Unit
) {
    var label by remember { mutableStateOf("Farming Raid") }
    var gBefore by remember { mutableStateOf("4000000") }
    var gAfter by remember { mutableStateOf("4850000") }
    var eBefore by remember { mutableStateOf("3500000") }
    var eAfter by remember { mutableStateOf("4300000") }
    var dBefore by remember { mutableStateOf("150000") }
    var dAfter by remember { mutableStateOf("159500") }
    var armyCost by remember { mutableStateOf("0") }
    var spellCost by remember { mutableStateOf("0") }
    var stars by remember { mutableIntStateOf(3) }
    var pct by remember { mutableStateOf("100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        title = { Text("Record Farming Session", color = GoldAccent, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                item { OutlinedTextField(label, { label = it }, label = { Text("Target Label") }, singleLine = true) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(gBefore, { gBefore = it.filter(Char::isDigit) }, label = { Text("Gold Before", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(gAfter, { gAfter = it.filter(Char::isDigit) }, label = { Text("Gold After", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(eBefore, { eBefore = it.filter(Char::isDigit) }, label = { Text("Elixir Before", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(eAfter, { eAfter = it.filter(Char::isDigit) }, label = { Text("Elixir After", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(dBefore, { dBefore = it.filter(Char::isDigit) }, label = { Text("Dark Before", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(dAfter, { dAfter = it.filter(Char::isDigit) }, label = { Text("Dark After", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(armyCost, { armyCost = it.filter(Char::isDigit) }, label = { Text("Army Cost", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(spellCost, { spellCost = it.filter(Char::isDigit) }, label = { Text("Spell Cost", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Stars:", color = TextMuted, fontSize = 12.sp)
                        (0..3).forEach { s ->
                            FilterChip(selected = stars == s, onClick = { stars = s }, label = { Text("$s★", fontSize = 10.sp) })
                        }
                    }
                    OutlinedTextField(pct, { pct = it.filter(Char::isDigit) }, label = { Text("Destruction %") }, singleLine = true)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        FarmingSessionEntity(
                            villageLabel = label.ifBlank { "Farming Raid" },
                            goldBefore = gBefore.toLongOrNull() ?: 0L,
                            goldAfter = gAfter.toLongOrNull() ?: 0L,
                            elixirBefore = eBefore.toLongOrNull() ?: 0L,
                            elixirAfter = eAfter.toLongOrNull() ?: 0L,
                            darkBefore = dBefore.toLongOrNull() ?: 0L,
                            darkAfter = dAfter.toLongOrNull() ?: 0L,
                            armyCost = armyCost.toLongOrNull() ?: 0L,
                            spellCost = spellCost.toLongOrNull() ?: 0L,
                            stars = stars,
                            destructionPercent = (pct.toIntOrNull() ?: 0).coerceIn(0, 100),
                            armyUsed = defaultArmy
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
            ) {
                Text("Save Session", color = ObsidianBg, fontWeight = FontWeight.Bold)
            }
        }
    )
}
