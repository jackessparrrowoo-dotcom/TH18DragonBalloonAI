package com.coc.th18ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.th18ai.data.catalog.Th18Catalog
import com.coc.th18ai.data.local.HeroLoadoutEntity
import com.coc.th18ai.data.model.EquipmentRarity
import com.coc.th18ai.data.model.HeroUpgradeStatus
import com.coc.th18ai.ui.MainViewModel
import com.coc.th18ai.ui.components.*
import com.coc.th18ai.ui.theme.*

@Composable
fun HeroesScreen(vm: MainViewModel) {
    val loadouts by vm.heroLoadouts.collectAsState()
    var editingHero by remember { mutableStateOf<HeroLoadoutEntity?>(null) }
    val selectedCount = loadouts.count { it.isSelectedForBattle }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                "TH18 Hero Hall (All 6 Heroes)",
                "Track levels, equipment, abilities, availability & upgrade status."
            ) {
                StatusPill(
                    "SQUAD $selectedCount / ${Th18Catalog.MAX_ACTIVE_HEROES}",
                    if (selectedCount <= Th18Catalog.MAX_ACTIVE_HEROES) EmeraldSuccess else CrimsonDanger
                )
            }
        }

        items(loadouts, key = { it.heroId }) { loadout ->
            val hero = Th18Catalog.heroById(loadout.heroId) ?: return@items
            val eq1 = Th18Catalog.equipmentById(loadout.equipmentSlot1Id)
            val eq2 = Th18Catalog.equipmentById(loadout.equipmentSlot2Id)
            val pet = Th18Catalog.petById(loadout.petId)
            val statusColor = when (loadout.upgradeStatus) {
                "READY" -> EmeraldSuccess
                "BOOSTED" -> GoldAccent
                "UPGRADING" -> CrimsonDanger
                else -> BlueGlow
            }

            GamingCard(
                borderColors = if (loadout.isSelectedForBattle) {
                    listOf(GoldAccent.copy(alpha = 0.75f), PurpleGlow.copy(alpha = 0.6f))
                } else listOf(CardBorder, CardBorder)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(hero.name, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            if (hero.isAir) StatusPill("AIR", BlueGlow)
                            StatusPill(loadout.upgradeStatus, statusColor)
                        }
                        Text("Level ${loadout.level} / ${hero.maxLevelTh18} · Pet: ${pet?.name ?: "None"}", color = TextMuted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = loadout.isSelectedForBattle,
                        onCheckedChange = { vm.saveHero(loadout.copy(isSelectedForBattle = it)) }
                    )
                }

                hero.passiveHint?.let { hint ->
                    Text("★ $hint", color = GoldBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                }
                if (loadout.upgradeNote.isNotBlank()) {
                    Text("Upgrade note: ${loadout.upgradeNote}", color = CrimsonDanger, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBox(
                        eq1?.rarity?.label ?: "EQUIP 1",
                        "${eq1?.name ?: "-"} (Lv${loadout.equipmentSlot1Level})",
                        if (eq1?.rarity == EquipmentRarity.EPIC) PurpleSoft else BlueGlow,
                        Modifier.weight(1f)
                    )
                    MetricBox(
                        eq2?.rarity?.label ?: "EQUIP 2",
                        "${eq2?.name ?: "-"} (Lv${loadout.equipmentSlot2Level})",
                        if (eq2?.rarity == EquipmentRarity.EPIC) PurpleSoft else BlueGlow,
                        Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Ability cue: ${eq1?.triggerTimingHint ?: hero.roleSummary}",
                        color = TextMuted,
                        fontSize = 10.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { editingHero = loadout }) {
                        Text("Configure", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    editingHero?.let { target ->
        HeroEditDialog(
            loadout = target,
            onDismiss = { editingHero = null },
            onSave = {
                vm.saveHero(it)
                editingHero = null
            }
        )
    }
}

@Composable
private fun HeroEditDialog(
    loadout: HeroLoadoutEntity,
    onDismiss: () -> Unit,
    onSave: (HeroLoadoutEntity) -> Unit
) {
    val hero = Th18Catalog.heroById(loadout.heroId) ?: return
    val gearList = Th18Catalog.equipmentForHero(loadout.heroId)

    var level by remember { mutableFloatStateOf(loadout.level.toFloat()) }
    var eq1 by remember { mutableStateOf(loadout.equipmentSlot1Id) }
    var eq2 by remember { mutableStateOf(loadout.equipmentSlot2Id) }
    var petId by remember { mutableStateOf(loadout.petId) }
    var status by remember { mutableStateOf(loadout.upgradeStatus) }
    var isAvailable by remember { mutableStateOf(loadout.isAvailable) }
    var note by remember { mutableStateOf(loadout.upgradeNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        title = { Text("Configure ${hero.name}", color = GoldAccent, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 390.dp)) {
                item {
                    Text("Level: ${level.toInt()} / ${hero.maxLevelTh18}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(value = level, onValueChange = { level = it }, valueRange = 1f..hero.maxLevelTh18.toFloat())
                }
                item {
                    Text("Availability & Upgrade Status", color = TextMuted, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HeroUpgradeStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st.name,
                                onClick = {
                                    status = st.name
                                    isAvailable = st != HeroUpgradeStatus.UPGRADING && st != HeroUpgradeStatus.RECOVERING
                                },
                                label = { Text(st.label, fontSize = 9.sp) }
                            )
                        }
                    }
                    OutlinedTextField(note, { note = it }, label = { Text("Upgrade Note (optional)") }, singleLine = true)
                }
                item {
                    Text("Equipment Slot 1", color = TextMuted, fontSize = 11.sp)
                    gearList.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { g ->
                                FilterChip(selected = eq1 == g.id, onClick = { eq1 = g.id }, label = { Text(g.name, fontSize = 9.sp) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                item {
                    Text("Equipment Slot 2", color = TextMuted, fontSize = 11.sp)
                    gearList.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { g ->
                                FilterChip(selected = eq2 == g.id, onClick = { eq2 = g.id }, label = { Text(g.name, fontSize = 9.sp) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                item {
                    Text("Hero Pet", color = TextMuted, fontSize = 11.sp)
                    Th18Catalog.pets.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { p ->
                                FilterChip(selected = petId == p.id, onClick = { petId = p.id }, label = { Text(p.name, fontSize = 9.sp) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = {
                    val g1Max = Th18Catalog.equipmentById(eq1)?.rarity?.maxLevel ?: 18
                    val g2Max = Th18Catalog.equipmentById(eq2)?.rarity?.maxLevel ?: 18
                    onSave(
                        loadout.copy(
                            level = level.toInt(),
                            equipmentSlot1Id = eq1,
                            equipmentSlot1Level = loadout.equipmentSlot1Level.coerceAtMost(g1Max),
                            equipmentSlot2Id = eq2,
                            equipmentSlot2Level = loadout.equipmentSlot2Level.coerceAtMost(g2Max),
                            petId = petId,
                            upgradeStatus = status,
                            isAvailable = isAvailable,
                            upgradeNote = note
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PurpleGlow)
            ) {
                Text("Save Hero")
            }
        }
    )
}
