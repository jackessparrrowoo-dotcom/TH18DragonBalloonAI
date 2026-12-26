package com.coc.th18ai.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.th18ai.data.catalog.Th18Catalog
import com.coc.th18ai.data.local.ArmyConfigEntity
import com.coc.th18ai.data.model.BaseAnalysisResult
import com.coc.th18ai.data.model.PracticeAttackScore
import com.coc.th18ai.ui.MainViewModel
import com.coc.th18ai.ui.components.*
import com.coc.th18ai.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.min

@Composable
fun AttackStrategyScreen(vm: MainViewModel) {
    val plan by vm.attackPlan.collectAsState()
    val activeArmy by vm.activeArmy.collectAsState()
    var tab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TabRow(selectedTabIndex = tab, containerColor = MidnightSurface, contentColor = GoldAccent) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Plan", fontSize = 11.sp) })
            Tab(tab == 1, { tab = 1 }, text = { Text("Army", fontSize = 11.sp) })
            Tab(tab == 2, { tab = 2 }, text = { Text("Abilities", fontSize = 11.sp) })
            Tab(tab == 3, { tab = 3 }, text = { Text("Practice", fontSize = 11.sp) })
        }

        when (tab) {
            0 -> TacticalPlanTab(plan, onSave = { vm.saveCurrentStrategy() }, onRefresh = { vm.refreshAttackPlan() })
            1 -> ArmyConfiguratorTab(activeArmy, vm)
            2 -> HeroAbilityTimerTab(plan)
            3 -> PracticeModeTab(plan)
        }
    }
}

@Composable
private fun TacticalPlanTab(
    plan: BaseAnalysisResult?,
    onSave: () -> Unit,
    onRefresh: () -> Unit
) {
    if (plan == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = GoldAccent)
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("Balloon + Dragon Rider Plan", plan.bestDirection.label) {
                Row {
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, null, tint = BlueGlow) }
                    FilledTonalButton(onClick = onSave, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("Save", fontSize = 11.sp)
                    }
                }
            }
        }

        // Interactive Tactical Map Canvas
        item {
            GamingCard(contentPadding = 10.dp, borderColors = listOf(BlueGlow, PurpleGlow)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.45f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0E1322))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle grid
                        for (i in 1..7) {
                            val gx = size.width * i / 8f
                            drawLine(Color(0x18FFFFFF), Offset(gx, 0f), Offset(gx, size.height))
                        }
                        for (i in 1..5) {
                            val gy = size.height * i / 6f
                            drawLine(Color(0x18FFFFFF), Offset(0f, gy), Offset(size.width, gy))
                        }
                        // Detected defenses
                        plan.detectedStructures.forEach { d ->
                            val pt = Offset(d.position.x * size.width, d.position.y * size.height)
                            val c = if (d.type.isSignature) CrimsonDanger else Color(0xFFF97316)
                            drawCircle(c.copy(alpha = 0.28f), radius = 13.dp.toPx(), center = pt)
                            drawCircle(c, radius = 4.dp.toPx(), center = pt)
                        }
                        // Attack vector arrow from entry to core
                        val entry = plan.entryPoints.firstOrNull()?.let { Offset(it.x * size.width, it.y * size.height) }
                        if (entry != null) {
                            val center = Offset(size.width * 0.5f, size.height * 0.48f)
                            drawLine(GoldAccent, entry, center, strokeWidth = 4.dp.toPx())
                        }
                        // Funnel zones
                        plan.funnelZones.forEach { f ->
                            val pt = Offset(f.point.x * size.width, f.point.y * size.height)
                            drawCircle(EmeraldSuccess.copy(alpha = 0.25f), radius = 18.dp.toPx(), center = pt)
                            drawCircle(EmeraldSuccess, radius = 18.dp.toPx(), center = pt, style = Stroke(2.dp.toPx()))
                        }
                        // Spell drop circles
                        plan.spellDrops.forEach { sp ->
                            val pt = Offset(sp.position.x * size.width, sp.position.y * size.height)
                            drawCircle(Color(sp.colorHex).copy(alpha = 0.22f), radius = 24.dp.toPx(), center = pt)
                            drawCircle(Color(sp.colorHex), radius = 24.dp.toPx(), center = pt, style = Stroke(1.5.dp.toPx()))
                        }
                        // Balloon wave drops
                        plan.balloonDrops.forEach { b ->
                            val pt = Offset(b.position.x * size.width, b.position.y * size.height)
                            drawCircle(BlueGlow, radius = 8.dp.toPx(), center = pt)
                        }
                        // Dragon Rider drops
                        plan.dragonRiderDrops.forEach { r ->
                            val pt = Offset(r.position.x * size.width, r.position.y * size.height)
                            drawCircle(PurpleGlow, radius = 10.dp.toPx(), center = pt)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill("● Loons", BlueGlow)
                    StatusPill("● Riders", PurpleSoft)
                    StatusPill("○ Funnel", EmeraldSuccess)
                    StatusPill("→ Vector", GoldAccent)
                }
                Spacer(Modifier.height(6.dp))
                Text(plan.summary, color = TextPrimary, fontSize = 12.sp)
            }
        }

        // Phase Timeline
        item {
            GamingCard {
                Text("Step-by-Step Deployment Timeline", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                plan.timeline.forEach { step ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        StatusPill(step.badge, BlueGlow)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(step.actionTitle, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(step.detail, color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Weaknesses & Risks
        item {
            GamingCard(borderColors = listOf(CrimsonDanger.copy(alpha = 0.7f), PurpleGlow.copy(alpha = 0.3f))) {
                Text("Predicted Attack Weaknesses", color = CrimsonDanger, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                plan.weaknesses.forEach { w ->
                    Text("⚠ $w", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }

        // 8-Sector Direction Scores
        item {
            GamingCard {
                Text("Compass Direction Rankings", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                plan.sectorScores.take(4).forEach { s ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.direction.label, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(s.reason, color = TextMuted, fontSize = 10.sp)
                        }
                        StatusPill("${s.score.toInt()}%", if (s.direction == plan.bestDirection) GoldAccent else BlueGlow)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArmyConfiguratorTab(activeArmy: ArmyConfigEntity?, vm: MainViewModel) {
    var name by remember(activeArmy?.id) { mutableStateOf(activeArmy?.name ?: "Custom TH18 Air") }
    var troops by remember(activeArmy?.id) { mutableStateOf(activeArmy?.troopsJson ?: mapOf("balloon" to 14, "dragon_rider" to 8)) }
    var spells by remember(activeArmy?.id) { mutableStateOf(activeArmy?.spellsJson ?: mapOf("rage" to 2, "totem" to 3, "freeze" to 2, "haste" to 1, "revive" to 1)) }
    var siegeId by remember(activeArmy?.id) { mutableStateOf(activeArmy?.siegeId ?: "stone_slammer") }
    var ccTroops by remember(activeArmy?.id) { mutableStateOf(activeArmy?.ccTroopsJson ?: mapOf("dragon_rider" to 2, "balloon" to 1)) }

    val campSpace = Th18Catalog.calculateTroopSpace(troops)
    val spellSpace = Th18Catalog.calculateSpellSpace(spells)
    val ccSpace = Th18Catalog.calculateTroopSpace(ccTroops)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("TH18 Presets", "One-tap meta compositions")
            Spacer(Modifier.height(6.dp))
            Th18Catalog.recommendedPresets.forEach { preset ->
                GamingCard(modifier = Modifier.padding(bottom = 8.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(preset.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(preset.summary, color = TextMuted, fontSize = 10.sp)
                        }
                        FilledTonalButton(onClick = { vm.applyPreset(preset) }) {
                            Text("Load", fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        // Capacity Header
        item {
            GamingCard {
                OutlinedTextField(name, { name = it }, label = { Text("Army Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBox(
                        "CAMPS",
                        "$campSpace / ${Th18Catalog.ARMY_CAMP_CAPACITY}",
                        if (campSpace <= Th18Catalog.ARMY_CAMP_CAPACITY) BlueGlow else CrimsonDanger,
                        Modifier.weight(1f)
                    )
                    MetricBox(
                        "SPELLS",
                        "$spellSpace / ${Th18Catalog.SPELL_CAPACITY}",
                        if (spellSpace <= Th18Catalog.SPELL_CAPACITY) PurpleSoft else CrimsonDanger,
                        Modifier.weight(1f)
                    )
                    MetricBox(
                        "CC TROOPS",
                        "$ccSpace / ${Th18Catalog.CC_TROOP_CAPACITY}",
                        if (ccSpace <= Th18Catalog.CC_TROOP_CAPACITY) GoldAccent else CrimsonDanger,
                        Modifier.weight(1f)
                    )
                }
            }
        }

        // Troops
        item { Text("Troops (Balloons & Dragon Riders core)", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
        items(Th18Catalog.troops.take(10), key = { it.id }) { troop ->
            val qty = troops[troop.id] ?: 0
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MidnightSurface).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${troop.name} (${troop.housingSpace} space)", color = if (troop.isPrimary) GoldAccent else TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(troop.roleSummary, color = TextMuted, fontSize = 10.sp)
                }
                IconButton(onClick = { troops = troops + (troop.id to (qty - 1).coerceAtLeast(0)) }) {
                    Icon(Icons.Default.RemoveCircleOutline, null, tint = TextMuted)
                }
                Text("$qty", color = TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                IconButton(onClick = { troops = troops + (troop.id to qty + 1) }) {
                    Icon(Icons.Default.AddCircleOutline, null, tint = BlueGlow)
                }
            }
        }

        // Spells
        item { Text("Spells (Totem, Rage, Freeze, Revive…)", color = PurpleSoft, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
        items(Th18Catalog.spells.take(10), key = { it.id }) { sp ->
            val qty = spells[sp.id] ?: 0
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MidnightSurface).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${sp.name} (${sp.housingSpace})", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(sp.roleSummary, color = TextMuted, fontSize = 10.sp)
                }
                IconButton(onClick = { spells = spells + (sp.id to (qty - 1).coerceAtLeast(0)) }) {
                    Icon(Icons.Default.RemoveCircleOutline, null, tint = TextMuted)
                }
                Text("$qty", color = PurpleSoft, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                IconButton(onClick = { spells = spells + (sp.id to qty + 1) }) {
                    Icon(Icons.Default.AddCircleOutline, null, tint = PurpleGlow)
                }
            }
        }

        // Siege Machine selection
        item {
            GamingCard {
                Text("Siege Machine (All 9 TH18 Options)", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                Th18Catalog.sieges.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { siege ->
                            FilterChip(
                                selected = siegeId == siege.id,
                                onClick = { siegeId = siege.id },
                                label = { Text(siege.name.split(" ").first(), fontSize = 9.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        vm.saveArmy(
                            (activeArmy ?: ArmyConfigEntity(name = name)).copy(
                                name = name.ifBlank { "Custom TH18 Air" },
                                troopsJson = troops.filterValues { it > 0 },
                                spellsJson = spells.filterValues { it > 0 },
                                ccTroopsJson = ccTroops.filterValues { it > 0 },
                                siegeId = siegeId
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PurpleGlow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save & Activate Army", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HeroAbilityTimerTab(plan: BaseAnalysisResult?) {
    var running by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    val triggered = remember { mutableStateListOf<String>() }

    LaunchedEffect(running) {
        while (running) {
            delay(1_000L)
            elapsedSec++
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GamingCard(borderColors = listOf(GoldAccent, BlueGlow)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("LIVE HERO ABILITY ASSISTANT", color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "%d:%02d".format(elapsedSec / 60, elapsedSec % 60),
                        color = TextPrimary,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text("Manual companion cue timer synced to your equipped hero gear.", color = TextMuted, fontSize = 11.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { running = !running },
                            colors = ButtonDefaults.buttonColors(containerColor = if (running) BlueGlow else PurpleGlow)
                        ) {
                            Text(if (running) "Pause" else "Start Attack Timer", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { running = false; elapsedSec = 0; triggered.clear() }) {
                            Text("Reset", color = CrimsonDanger)
                        }
                    }
                }
            }
        }

        items(plan?.heroAbilityCues ?: emptyList(), key = { it.heroId }) { cue ->
            val isDue = elapsedSec >= cue.triggerAtSec && !triggered.contains(cue.heroId)
            val isDone = triggered.contains(cue.heroId)
            GamingCard(
                borderColors = when {
                    isDue -> listOf(GoldAccent, CrimsonDanger)
                    isDone -> listOf(EmeraldSuccess.copy(alpha = 0.5f), CardBorder)
                    else -> listOf(PurpleGlow.copy(alpha = 0.5f), CardBorder)
                }
            ) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${cue.heroName} · ${cue.equipmentName}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Trigger @ 0:${"%02d".format(cue.triggerAtSec)} — ${cue.condition}", color = TextMuted, fontSize = 11.sp)
                    }
                    if (isDone) {
                        StatusPill("USED", EmeraldSuccess)
                    } else {
                        FilledTonalButton(onClick = { triggered.add(cue.heroId) }) {
                            Text(if (isDue) "POP NOW!" else "Mark Used", fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeModeTab(plan: BaseAnalysisResult?) {
    var tool by remember { mutableStateOf("BALLOON") }
    val placements = remember { mutableStateListOf<Pair<String, Offset>>() }
    var scoreResult by remember { mutableStateOf<PracticeAttackScore?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("Practice Mode Simulator", "Tap the map to place Funnel, Balloons, Dragon Riders & Spells.")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("FUNNEL" to EmeraldSuccess, "BALLOON" to BlueGlow, "RIDER" to PurpleSoft, "SPELL" to GoldAccent).forEach { (k, col) ->
                    FilterChip(selected = tool == k, onClick = { tool = k }, label = { Text(k, fontSize = 10.sp, color = if (tool == k) TextPrimary else col) })
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.45f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0E1526))
                    .pointerInput(tool) {
                        detectTapGestures { offset ->
                            placements.add(tool to Offset(offset.x / size.width, offset.y / size.height))
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    plan?.detectedStructures?.forEach { d ->
                        drawCircle(CrimsonDanger.copy(alpha = 0.35f), 14.dp.toPx(), Offset(d.position.x * size.width, d.position.y * size.height))
                    }
                    placements.forEach { (kind, norm) ->
                        val col = when (kind) {
                            "FUNNEL" -> EmeraldSuccess
                            "BALLOON" -> BlueGlow
                            "RIDER" -> PurpleGlow
                            else -> GoldAccent
                        }
                        val pt = Offset(norm.x * size.width, norm.y * size.height)
                        if (kind == "SPELL") {
                            drawCircle(col.copy(alpha = 0.25f), 26.dp.toPx(), pt)
                            drawCircle(col, 26.dp.toPx(), pt, style = Stroke(2.dp.toPx()))
                        } else {
                            drawCircle(col, 8.dp.toPx(), pt)
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val f = placements.count { it.first == "FUNNEL" }
                        val b = placements.count { it.first == "BALLOON" }
                        val r = placements.count { it.first == "RIDER" }
                        val s = placements.count { it.first == "SPELL" }
                        val funnelScore = min(100, f * 45)
                        val tankScore = min(100, if (b >= r) 90 else b * 22)
                        val spellScore = min(100, placements.filter { it.first == "SPELL" }.count { hypot(it.second.x - 0.5f, it.second.y - 0.48f) < 0.35f } * 35 + s * 10)
                        val avg = (funnelScore + tankScore + spellScore) / 3
                        val stars = when {
                            avg >= 80 -> 3
                            avg >= 55 -> 2
                            avg >= 30 -> 1
                            else -> 0
                        }
                        val tips = buildList {
                            if (f < 2) add("Place at least 2 Funnel drops on outer corners.")
                            if (b < 2) add("Spread Balloons ahead of Dragon Riders to clear traps.")
                            if (s < 2) add("Drop Rage/Totem/Freeze closer to the TH18 core.")
                            if (isEmpty()) add("Great deployment balance across funnel, tanking & spells!")
                        }
                        scoreResult = PracticeAttackScore(stars, min(100, avg + 12), funnelScore, tankScore, spellScore, 80, tips)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Score Practice Run", color = ObsidianBg, fontWeight = FontWeight.Black)
                }
                OutlinedButton(onClick = { placements.clear(); scoreResult = null }) {
                    Text("Clear", color = CrimsonDanger)
                }
            }
        }

        scoreResult?.let { sc ->
            item {
                GamingCard(borderColors = listOf(GoldAccent, EmeraldSuccess)) {
                    Text("Result: ${sc.stars}★ · ${sc.destructionPercent}% (Simulation)", color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MetricBox("FUNNEL", "${sc.funnelScore}%", EmeraldSuccess, Modifier.weight(1f))
                        MetricBox("TANKING", "${sc.balloonTankScore}%", BlueGlow, Modifier.weight(1f))
                        MetricBox("SPELLS", "${sc.spellTimingScore}%", PurpleSoft, Modifier.weight(1f))
                    }
                    sc.feedback.forEach { Text("• $it", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
                }
            }
        }
    }
}
