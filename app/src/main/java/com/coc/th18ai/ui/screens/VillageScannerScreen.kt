package com.coc.th18ai.ui.screens

import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.th18ai.data.model.ScannedStructure
import com.coc.th18ai.data.model.VillageStructureType
import com.coc.th18ai.ui.MainViewModel
import com.coc.th18ai.ui.components.*
import com.coc.th18ai.ui.theme.*
import com.coc.th18ai.vision.VillageScreenAnalyzer

@Composable
fun VillageScannerScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val scan by vm.scanState.collectAsState()
    val backendUrl by vm.backendUrl.collectAsState()
    var useBackend by remember { mutableStateOf(false) }
    var editingStructure by remember { mutableStateOf<ScannedStructure?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var villageLabel by remember { mutableStateOf("Scanned Enemy Base") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ -> decoder.isMutableRequired = true }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                vm.analyzeVillageBitmap(bmp, villageLabel.ifBlank { "Screenshot Scan" }, useBackend)
            }
        }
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
                "Village Screen Analyzer",
                "Upload a screenshot, inspect detections & manually correct any errors."
            ) {
                StatusPill(if (scan.isVerified) "VERIFIED" else "ESTIMATED", if (scan.isVerified) EmeraldSuccess else GoldAccent)
            }
        }

        // Upload & Engine Controls
        item {
            GamingCard {
                OutlinedTextField(
                    value = villageLabel,
                    onValueChange = { villageLabel = it },
                    label = { Text("Village Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { picker.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = PurpleGlow),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Upload, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Upload Screenshot", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val sample = VillageScreenAnalyzer.createSampleTh18VillageBitmap()
                            vm.analyzeVillageBitmap(sample, "Sample TH18 Blueprint", useBackend)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.GridOn, null, Modifier.size(16.dp), tint = BlueGlow)
                        Spacer(Modifier.width(6.dp))
                        Text("Test Sample", color = BlueGlow, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Use Python FastAPI Backend", color = TextPrimary, fontSize = 12.sp)
                    Switch(checked = useBackend, onCheckedChange = { useBackend = it })
                }
                if (useBackend) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = backendUrl,
                            onValueChange = { vm.setBackendUrl(it) },
                            label = { Text("API URL", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { vm.checkBackendHealth() }) {
                            Text("Ping", color = GoldAccent)
                        }
                    }
                }
                Text(scan.backendStatus, color = TextMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }

        // Annotated Screenshot Canvas
        item {
            GamingCard(contentPadding = 10.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.6f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0A0918))
                ) {
                    scan.bitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Analyzed Village",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        scan.structures.forEach { s ->
                            val pt = Offset(s.x * size.width, s.y * size.height)
                            val col = Color(s.type.colorHex)
                            drawCircle(col.copy(alpha = 0.25f), radius = 16.dp.toPx(), center = pt)
                            drawCircle(col, radius = 16.dp.toPx(), center = pt, style = Stroke(if (s.verified) 3.dp.toPx() else 1.8.dp.toPx()))
                            drawCircle(if (s.verified) Color.White else col, radius = 4.dp.toPx(), center = pt)
                        }
                        // Highlight best entry points
                        scan.entryPoints.take(2).forEachIndexed { idx, ep ->
                            val pt = Offset(ep.x * size.width, ep.y * size.height)
                            drawCircle(if (idx == 0) GoldAccent else BlueGlow, radius = 10.dp.toPx(), center = pt, style = Stroke(3.dp.toPx()))
                        }
                    }
                    if (scan.isScanning) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ObsidianBg.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = GoldAccent)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBox("EST. GOLD", formatCompact(scan.estimatedGold), GoldAccent, Modifier.weight(1f))
                    MetricBox("EST. ELIXIR", formatCompact(scan.estimatedElixir), PurpleSoft, Modifier.weight(1f))
                    MetricBox("EST. DARK", formatCompact(scan.estimatedDarkElixir), BlueGlow, Modifier.weight(1f))
                }
                Text(
                    "Engine: ${scan.engineUsed} · Avg heuristic confidence: ${(scan.detectionConfidence * 100).toInt()}% (unverified CV estimates — tap any detection below to correct).",
                    color = TextMuted,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        // Entry Points
        item {
            GamingCard {
                SectionHeader("Candidate Entry Points", "Based on defense proximity & loot accessibility")
                scan.entryPoints.forEachIndexed { idx, ep ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("#${idx + 1} · ${ep.label}", color = if (idx == 0) GoldAccent else TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(ep.reason, color = TextMuted, fontSize = 11.sp)
                        }
                        StatusPill("${ep.score.toInt()} pts", if (idx == 0) GoldAccent else BlueGlow)
                    }
                }
            }
        }

        // Detected Structures with Manual Correction
        item {
            SectionHeader(
                "Detected Structures (${scan.structures.size})",
                "Tap any row to reclassify, adjust loot, verify, or remove"
            ) {
                FilledTonalButton(onClick = { showAddDialog = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", fontSize = 11.sp)
                }
            }
        }

        items(scan.structures, key = { it.id }) { s ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MidnightSurface)
                    .border(1.dp, Color(s.type.colorHex).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .clickable { editingStructure = s }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(s.type.colorHex))
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${s.type.displayName} · Pos (${"%.2f".format(s.x)}, ${"%.2f".format(s.y)}) · Conf ${(s.confidence * 100).toInt()}%",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                }
                StatusPill(if (s.verified) "VERIFIED" else "EST", if (s.verified) EmeraldSuccess else GoldAccent)
            }
        }
    }

    editingStructure?.let { target ->
        StructureEditDialog(
            structure = target,
            onDismiss = { editingStructure = null },
            onSave = {
                vm.updateScannedStructure(it)
                editingStructure = null
            },
            onDelete = {
                vm.removeStructure(target.id)
                editingStructure = null
            }
        )
    }

    if (showAddDialog) {
        AddStructureDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { type, x, y, g, e ->
                vm.addManualStructure(type, x, y, g, e)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun StructureEditDialog(
    structure: ScannedStructure,
    onDismiss: () -> Unit,
    onSave: (ScannedStructure) -> Unit,
    onDelete: () -> Unit
) {
    var selectedType by remember { mutableStateOf(structure.type) }
    var goldText by remember { mutableStateOf((structure.customGold ?: structure.type.defaultGold).toString()) }
    var elixirText by remember { mutableStateOf((structure.customElixir ?: structure.type.defaultElixir).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        title = { Text("Correct Detection", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select correct structure type:", color = TextMuted, fontSize = 12.sp)
                VillageStructureType.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { t ->
                            FilterChip(
                                selected = selectedType == t,
                                onClick = {
                                    selectedType = t
                                    goldText = t.defaultGold.toString()
                                    elixirText = t.defaultElixir.toString()
                                },
                                label = { Text(t.displayName, fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                OutlinedTextField(value = goldText, onValueChange = { goldText = it.filter(Char::isDigit) }, label = { Text("Gold Override") }, singleLine = true)
                OutlinedTextField(value = elixirText, onValueChange = { elixirText = it.filter(Char::isDigit) }, label = { Text("Elixir Override") }, singleLine = true)
            }
        },
        dismissButton = {
            TextButton(onClick = onDelete) { Text("Delete", color = CrimsonDanger) }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        structure.copy(
                            type = selectedType,
                            label = "${selectedType.displayName} (Verified)",
                            confidence = 1f,
                            verified = true,
                            customGold = goldText.toLongOrNull(),
                            customElixir = elixirText.toLongOrNull()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PurpleGlow)
            ) {
                Text("Verify & Save")
            }
        }
    )
}

@Composable
private fun AddStructureDialog(
    onDismiss: () -> Unit,
    onAdd: (VillageStructureType, Float, Float, Long?, Long?) -> Unit
) {
    var selectedType by remember { mutableStateOf(VillageStructureType.GOLD_STORAGE) }
    var x by remember { mutableFloatStateOf(0.5f) }
    var y by remember { mutableFloatStateOf(0.5f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        title = { Text("Add Missed Structure", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VillageStructureType.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { t ->
                            FilterChip(
                                selected = selectedType == t,
                                onClick = { selectedType = t },
                                label = { Text(t.displayName, fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Text("X Position: ${"%.2f".format(x)}", color = TextMuted, fontSize = 11.sp)
                Slider(value = x, onValueChange = { x = it }, valueRange = 0.05f..0.95f)
                Text("Y Position: ${"%.2f".format(y)}", color = TextMuted, fontSize = 11.sp)
                Slider(value = y, onValueChange = { y = it }, valueRange = 0.05f..0.95f)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = { onAdd(selectedType, x, y, null, null) },
                colors = ButtonDefaults.buttonColors(containerColor = PurpleGlow)
            ) {
                Text("Add Verified")
            }
        }
    )
}
