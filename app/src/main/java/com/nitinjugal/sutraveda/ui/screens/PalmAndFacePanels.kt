package com.nitinjugal.sutraveda.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.engine.FaceMesh478Builder
import com.nitinjugal.sutraveda.engine.PalmAndFaceVisionEngine
import com.nitinjugal.sutraveda.engine.PhotoQualityAnalyzer
import com.nitinjugal.sutraveda.model.FaceReport
import com.nitinjugal.sutraveda.model.PalmReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PalmReadingPanel(
    report: PalmReport?,
    photoUri: Uri?,
    edgeOverlay: Bitmap?,
    widthRatio: Float,
    fingerRatio: Float,
    onPickPhoto: (Uri) -> Unit,
    onRatiosChanged: (Float, Float) -> Unit,
    capturedBitmap: Bitmap? = null,
    onCapturedBitmap: (Bitmap) -> Unit = {}
) {
    var showRidgeOverlay by remember { mutableStateOf(true) }
    var showHandMesh by remember { mutableStateOf(true) }
    var showMountHeat by remember { mutableStateOf(true) }
    var showScanner by remember { mutableStateOf(false) }
    var showJson by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var palmQuality by remember {
        mutableStateOf(PhotoQualityAnalyzer.assess(capturedBitmap, isPalm = true))
    }
    LaunchedEffect(capturedBitmap, photoUri) {
        palmQuality = withContext(Dispatchers.Default) {
            val bmp = capturedBitmap ?: photoUri?.let { PalmAndFaceVisionEngine.loadScaledBitmap(context, it, maxDim = 256) }
            PhotoQualityAnalyzer.assess(bmp, isPalm = true)
        }
    }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickPhoto(uri) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_palm_guide)
    } else null

    val goldLine = MaterialTheme.colorScheme.primary
    val tealNode = MaterialTheme.colorScheme.secondary
    val tertiaryAccent = MaterialTheme.colorScheme.tertiary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Hasta Samudrika", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Zhang-Suen skeleton • 21-pt landmarks • 6-mount heatmap",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = showHandMesh,
                                onClick = { showHandMesh = !showHandMesh },
                                label = { Text("21-pt") },
                                modifier = Modifier.testTag("palm_mesh_toggle")
                            )
                            FilterChip(
                                selected = showMountHeat,
                                onClick = { showMountHeat = !showMountHeat },
                                label = { Text("Mounts") },
                                modifier = Modifier.testTag("palm_mounts_toggle")
                            )
                            if (edgeOverlay != null) {
                                FilterChip(
                                    selected = showRidgeOverlay,
                                    onClick = { showRidgeOverlay = !showRidgeOverlay },
                                    label = { Text("Skel") },
                                    modifier = Modifier.testTag("palm_ridge_toggle")
                                )
                            }
                        }
                    }

                    PhotoQualityBadgeAndGuide(isPalm = true, quality = palmQuality)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 3.4f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    ) {
                        if (capturedBitmap != null) {
                            Image(
                                bitmap = capturedBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_palm_guide),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = photoUri ?: R.drawable.img_palm_guide,
                                contentDescription = stringResource(R.string.cd_palm_guide),
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (showRidgeOverlay && edgeOverlay != null) {
                            Image(
                                bitmap = edgeOverlay.asImageBitmap(),
                                contentDescription = "Zhang-Suen skeletonized palm creases",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(0.82f)
                            )
                        }
                        if ((showHandMesh || showMountHeat) && report != null) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                if (showMountHeat && report.mounts.isNotEmpty()) {
                                    PALM_MOUNT_ANCHORS.forEach { anchor ->
                                        val score = report.mounts.firstOrNull {
                                            it.name.equals(anchor.name, ignoreCase = true)
                                        }?.score ?: 0.5f
                                        val isDominant = anchor.name.equals(report.dominantMount, ignoreCase = true)
                                        val center = Offset(anchor.x * size.width, anchor.y * size.height)
                                        val radius = size.minDimension * (0.06f + score * 0.055f)
                                        val tint = when {
                                            isDominant -> goldLine
                                            score >= 0.65f -> tealNode
                                            else -> tertiaryAccent
                                        }
                                        drawCircle(
                                            color = tint.copy(alpha = 0.22f + score * 0.2f),
                                            radius = radius,
                                            center = center
                                        )
                                        drawCircle(
                                            color = tint.copy(alpha = if (isDominant) 0.9f else 0.55f),
                                            radius = 5f,
                                            center = center
                                        )
                                    }
                                }
                                if (showHandMesh && report.handLandmarks21.size >= 21) {
                                    val pts = report.handLandmarks21
                                    val chains = listOf(
                                        listOf(0, 1, 2, 3, 4),
                                        listOf(0, 5, 6, 7, 8),
                                        listOf(0, 9, 10, 11, 12),
                                        listOf(0, 13, 14, 15, 16),
                                        listOf(0, 17, 18, 19, 20),
                                        listOf(5, 9, 13, 17)
                                    )
                                    chains.forEach { c ->
                                        for (i in 0 until c.lastIndex) {
                                            val a = pts[c[i]]
                                            val b = pts[c[i + 1]]
                                            drawLine(
                                                color = goldLine.copy(alpha = 0.72f),
                                                start = Offset(a.x * size.width, a.y * size.height),
                                                end = Offset(b.x * size.width, b.y * size.height),
                                                strokeWidth = 2.5f
                                            )
                                        }
                                    }
                                    pts.forEach { pt ->
                                        drawCircle(
                                            color = tealNode,
                                            radius = 5f,
                                            center = Offset(pt.x * size.width, pt.y * size.height)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { showScanner = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_palm_scanner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Open palm camera scanner",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Open Palm Camera Scanner")
                    }

                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_palm_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = stringResource(R.string.cd_pick_photo),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (photoUri == null && capturedBitmap == null) "Select Palm Photo (Offline)" else "Change Palm Photo")
                    }
                }
            }
        }

        // Calibration Sliders
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Adjust Hand Shape (if no photo)", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Palm Width: Narrow ↔ Wide (${String.format(java.util.Locale.US, "%.2f", widthRatio)})",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = widthRatio,
                        onValueChange = { onRatiosChanged(it, fingerRatio) },
                        valueRange = 0.62f..0.98f,
                        modifier = Modifier.testTag("palm_width_slider")
                    )
                    Text(
                        text = "Finger Length: Short ↔ Long (${String.format(java.util.Locale.US, "%.2f", fingerRatio)})",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = fingerRatio,
                        onValueChange = { onRatiosChanged(widthRatio, it) },
                        valueRange = 0.62f..0.96f,
                        modifier = Modifier.testTag("palm_finger_slider")
                    )
                }
            }
        }

        if (report != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatPillCard("Element", report.handElement, "Hand Type", Modifier.weight(1f))
                    StatPillCard("Dominant", report.dominantMount, "Mount", Modifier.weight(1f))
                    StatPillCard("Creases", "${(report.ridgeDensity * 100).toInt()}%", "Density", Modifier.weight(1f))
                }
            }

            item {
                PalmPlainEnglishGuideCard(report = report)
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Mount Prominence", style = MaterialTheme.typography.titleLarge)
                        report.mounts.forEach { m ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${m.name} (${m.planet})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1.3f)
                                )
                                LinearProgressIndicator(
                                    progress = { m.score.coerceIn(0.05f, 1f) },
                                    color = if (m.name == report.dominantMount) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${(m.score * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Major Lines (Rekhas)", style = MaterialTheme.typography.titleLarge)
                        report.lines.forEach { line ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(line.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = if (line.hasBreak) "Break Noted" else "Continuous",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (line.hasBreak) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Text(line.curvature, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(2.dp))
                                    Text(line.interpretation, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            item {
                CollapsibleJsonCard("Hasta Samudrika Record (Advanced)", report.jsonPayload, showJson) {
                    showJson = !showJson
                }
            }
        }
    }

    if (showScanner) {
        PalmCameraCaptureScreen(
            report = report,
            photoUri = photoUri,
            capturedBitmap = capturedBitmap,
            edgeOverlay = edgeOverlay,
            widthRatio = widthRatio,
            fingerRatio = fingerRatio,
            onCapturedBitmap = onCapturedBitmap,
            onPickPhoto = onPickPhoto,
            onRatiosChanged = onRatiosChanged,
            onDismiss = { showScanner = false }
        )
    }
}

@Composable
fun FaceReadingPanel(
    report: FaceReport?,
    photoUri: Uri?,
    upperRatio: Float,
    middleRatio: Float,
    lowerRatio: Float,
    onPickPhoto: (Uri) -> Unit,
    onRatiosChanged: (Float, Float, Float) -> Unit,
    capturedBitmap: Bitmap? = null,
    onCapturedBitmap: (Bitmap) -> Unit = {}
) {
    var showGridOverlay by remember { mutableStateOf(true) }
    var showMesh478 by remember { mutableStateOf(true) }
    var showScanner by remember { mutableStateOf(false) }
    var showJson by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var faceQuality by remember {
        mutableStateOf(PhotoQualityAnalyzer.assess(capturedBitmap, isPalm = false))
    }
    LaunchedEffect(capturedBitmap, photoUri) {
        faceQuality = withContext(Dispatchers.Default) {
            val bmp = capturedBitmap ?: photoUri?.let { PalmAndFaceVisionEngine.loadScaledBitmap(context, it, maxDim = 256) }
            PhotoQualityAnalyzer.assess(bmp, isPalm = false)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickPhoto(uri) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_face_guide)
    } else null

    val goldOverlay = MaterialTheme.colorScheme.primary
    val tealOverlay = MaterialTheme.colorScheme.secondary
    val normTotal = (upperRatio + middleRatio + lowerRatio).coerceAtLeast(0.01f)
    val uNorm = upperRatio / normTotal
    val mNorm = middleRatio / normTotal
    val lNorm = lowerRatio / normTotal

    val landmarks478 = remember(report, upperRatio, middleRatio, lowerRatio) {
        if (report != null && report.landmarks478.size == FaceMesh478Builder.TOTAL_LANDMARKS) {
            report.landmarks478
        } else {
            FaceMesh478Builder.build(upperRatio, middleRatio, lowerRatio)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Mukh Samudrika", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Samudrika points • facial thirds • natural harmony",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = showMesh478,
                                onClick = { showMesh478 = !showMesh478 },
                                label = { Text("478 Mesh") },
                                modifier = Modifier.testTag("face_mesh_toggle")
                            )
                            FilterChip(
                                selected = showGridOverlay,
                                onClick = { showGridOverlay = !showGridOverlay },
                                label = { Text("Thirds Grid") },
                                modifier = Modifier.testTag("face_grid_toggle")
                            )
                        }
                    }

                    PhotoQualityBadgeAndGuide(isPalm = false, quality = faceQuality)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 3.4f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    ) {
                        if (capturedBitmap != null) {
                            Image(
                                bitmap = capturedBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_face_guide),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = photoUri ?: R.drawable.img_face_guide,
                                contentDescription = stringResource(R.string.cd_face_guide),
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (showGridOverlay || showMesh478) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                if (showGridOverlay) {
                                    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                                    val topY = 0.13f * size.height
                                    val botY = 0.87f * size.height
                                    val y1 = topY + (botY - topY) * uNorm
                                    val y2 = y1 + (botY - topY) * mNorm
                                    drawLine(goldOverlay.copy(alpha = 0.82f), Offset(0f, y1), Offset(size.width, y1), 2.5f, pathEffect = dash)
                                    drawLine(goldOverlay.copy(alpha = 0.82f), Offset(0f, y2), Offset(size.width, y2), 2.5f, pathEffect = dash)
                                    drawLine(tealOverlay.copy(alpha = 0.82f), Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 2f, pathEffect = dash)
                                }
                                if (showMesh478 && landmarks478.size >= FaceMesh478Builder.TOTAL_LANDMARKS) {
                                    for (i in 0 until FaceMesh478Builder.CANONICAL_FACE_POINTS) {
                                        val pt = landmarks478[i]
                                        drawCircle(
                                            color = tealOverlay.copy(alpha = if (i < 156) 0.80f else 0.45f),
                                            radius = if (i < 156) 2.6f else 1.8f,
                                            center = Offset(pt.x * size.width, pt.y * size.height)
                                        )
                                    }
                                    for (i in FaceMesh478Builder.CANONICAL_FACE_POINTS until landmarks478.size) {
                                        val pt = landmarks478[i]
                                        drawCircle(
                                            color = goldOverlay,
                                            radius = if (i == 468 || i == 473) 4f else 2.5f,
                                            center = Offset(pt.x * size.width, pt.y * size.height)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { showScanner = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_face_scanner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Open face 478-pt scanner",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Open Face 478-pt Scanner")
                    }

                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_face_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = stringResource(R.string.cd_pick_photo),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (photoUri == null && capturedBitmap == null) "Select Face Photo (Offline)" else "Change Face Photo")
                    }
                }
            }
        }

        // Calibration Sliders & Thirds Ratio Bar
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Adjust Face Proportions (if no photo)", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Upper ${(uNorm * 100).toInt()}% • Middle ${(mNorm * 100).toInt()}% • Lower ${(lNorm * 100).toInt()}% (Ideal: 33/33/33%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text("Forehead / Upper Zone (Thinking): ${(uNorm * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = upperRatio,
                        onValueChange = { onRatiosChanged(it, middleRatio, lowerRatio) },
                        valueRange = 0.24f..0.46f,
                        modifier = Modifier.testTag("face_upper_slider")
                    )
                    Text("Eyes & Nose / Middle Zone (Action): ${(mNorm * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = middleRatio,
                        onValueChange = { onRatiosChanged(upperRatio, it, lowerRatio) },
                        valueRange = 0.24f..0.46f,
                        modifier = Modifier.testTag("face_middle_slider")
                    )
                    Text("Lips & Jaw / Lower Zone (Willpower): ${(lNorm * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = lowerRatio,
                        onValueChange = { onRatiosChanged(upperRatio, middleRatio, it) },
                        valueRange = 0.24f..0.46f,
                        modifier = Modifier.testTag("face_lower_slider")
                    )
                }
            }
        }

        if (report != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatPillCard("Symmetry", "${String.format(java.util.Locale.US, "%.1f", report.symmetryScore)}%", "6-Zone Avg", Modifier.weight(1f))
                    StatPillCard("Harmony", "${String.format(java.util.Locale.US, "%.1f", report.goldenRatioHarmony)}%", "Golden 1:1:1", Modifier.weight(1f))
                    StatPillCard("Landmarks", "${report.landmarks478.size}", "468 + 10 iris", Modifier.weight(1f))
                }
            }

            item {
                FacePlainEnglishGuideCard(report = report)
            }

            if (report.symmetryBreakdown.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Bilateral Symmetry Breakdown", style = MaterialTheme.typography.titleLarge)
                            report.symmetryBreakdown.forEach { reg ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = reg.region,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1.3f)
                                        )
                                        LinearProgressIndicator(
                                            progress = { (reg.scorePct / 100f).coerceIn(0.05f, 1f) },
                                            color = MaterialTheme.colorScheme.secondary,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${String.format(java.util.Locale.US, "%.1f", reg.scorePct)}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (reg.note.isNotBlank()) {
                                        Text(
                                            text = reg.note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Facial Mark Coordinates", style = MaterialTheme.typography.titleLarge)
                        report.marks.forEach { mk ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${mk.label} • ${mk.region}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                                    Text(mk.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            item {
                CollapsibleJsonCard("Mukha Samudrika Record (Advanced)", report.jsonPayload, showJson) {
                    showJson = !showJson
                }
            }
        }
    }

    if (showScanner) {
        FaceReadingScannerScreen(
            report = report,
            photoUri = photoUri,
            capturedBitmap = capturedBitmap,
            upperRatio = upperRatio,
            middleRatio = middleRatio,
            lowerRatio = lowerRatio,
            onCapturedBitmap = onCapturedBitmap,
            onPickPhoto = onPickPhoto,
            onRatiosChanged = onRatiosChanged,
            onDismiss = { showScanner = false }
        )
    }
}
