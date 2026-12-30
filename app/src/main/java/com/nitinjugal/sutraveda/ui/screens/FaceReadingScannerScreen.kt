package com.nitinjugal.sutraveda.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.engine.FaceMesh478Builder
import com.nitinjugal.sutraveda.model.FaceReport
import com.nitinjugal.sutraveda.model.NormalizedLandmark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class FaceArchetypePreset(
    val name: String,
    val upper: Float,
    val middle: Float,
    val lower: Float,
    val summary: String
)

private val FACE_PRESETS = listOf(
    FaceArchetypePreset("Balanced", 0.33f, 0.34f, 0.33f, "Classical 1:1:1 Samudrika harmony"),
    FaceArchetypePreset("Scholar", 0.40f, 0.31f, 0.29f, "Expansive upper forehead & reflective intellect"),
    FaceArchetypePreset("Leader", 0.30f, 0.41f, 0.29f, "Commanding middle third & executive focus"),
    FaceArchetypePreset("Builder", 0.29f, 0.31f, 0.40f, "Grounded lower jaw, endurance & willpower")
)

private data class FaceZoneAnchor(
    val region: String,
    val yFrac: Float,
    val meaning: String
)

private val FACE_ZONE_ANCHORS = listOf(
    FaceZoneAnchor("Forehead & Brow", 0.24f, "Ajna plane: reflective planning, ideals, and memory."),
    FaceZoneAnchor("Eyes & Canthi", 0.40f, "Netra axis: focus, perceptiveness, and emotional clarity."),
    FaceZoneAnchor("Nose & Bridge", 0.52f, "Nasa bridge: ambition, initiative, and self-reliance."),
    FaceZoneAnchor("Cheekbones", 0.56f, "Kapola arch: social presence, poise, and resilience."),
    FaceZoneAnchor("Lips & Philtrum", 0.69f, "Oshtha line: expression, warmth, and communication."),
    FaceZoneAnchor("Jaw & Chin", 0.80f, "Hanu contour: tenacity, grounded recovery, and will.")
)

@Composable
fun FaceReadingScannerScreen(
    report: FaceReport?,
    photoUri: Uri?,
    capturedBitmap: Bitmap?,
    upperRatio: Float,
    middleRatio: Float,
    lowerRatio: Float,
    onCapturedBitmap: (Bitmap) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onRatiosChanged: (Float, Float, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showMesh478 by remember { mutableStateOf(true) }
    var showContours by remember { mutableStateOf(true) }
    var showThirds by remember { mutableStateOf(true) }
    var showSymmetry by remember { mutableStateOf(true) }
    var selectedZone by remember { mutableStateOf("Eyes & Canthi") }
    var isScanning by remember { mutableStateOf(false) }
    var scanStageText by remember {
        mutableStateOf(
            if (capturedBitmap != null || photoUri != null) "478-pt offline analysis ready"
            else "Demo Scan Mode • Ready"
        )
    }
    var cameraNotice by remember { mutableStateOf<String?>(null) }

    val hasRealImage = capturedBitmap != null || photoUri != null

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            onCapturedBitmap(bmp)
            scanStageText = "Camera frame mapped to 478 landmarks"
            cameraNotice = null
        } else {
            cameraNotice = "Camera capture cancelled — Demo Scan Mode remains active."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        } else {
            cameraNotice = "Camera permission declined — using guided Demo Scan Mode."
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickPhoto(uri)
            scanStageText = "Gallery photo mapped to 478 landmarks"
            cameraNotice = null
        }
    }

    val liveLandmarks: List<NormalizedLandmark> = remember(report, upperRatio, middleRatio, lowerRatio) {
        if (report != null && report.landmarks478.size == FaceMesh478Builder.TOTAL_LANDMARKS) {
            report.landmarks478
        } else {
            FaceMesh478Builder.build(upperRatio, middleRatio, lowerRatio)
        }
    }

    fun runScanSequence() {
        if (isScanning) return
        scope.launch {
            isScanning = true
            scanStageText = "Locating facial oval & median axis..."
            delay(320)
            scanStageText = "Mapping sacred Mukha proportions & gaze..."
            delay(380)
            scanStageText = "Measuring upper, middle & lower thirds..."
            delay(340)
            scanStageText = "Scoring bilateral symmetry across 6 zones..."
            delay(320)
            if (!hasRealImage) {
                val preset = FACE_PRESETS.random()
                onRatiosChanged(preset.upper, preset.middle, preset.lower)
                scanStageText = "Demo Complete • ${preset.name} (${liveLandmarks.size} pts)"
            } else {
                onRatiosChanged(upperRatio, middleRatio, lowerRatio)
                scanStageText = "Samudrika Complete • ${report?.symmetryScore?.toInt() ?: 0}% harmony"
            }
            isScanning = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "face_scan_hud")
    val sweepFrac by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 850 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "face_laser"
    )

    val normTotal = (upperRatio + middleRatio + lowerRatio).coerceAtLeast(0.01f)
    val uNorm = upperRatio / normTotal
    val mNorm = middleRatio / normTotal
    val lNorm = lowerRatio / normTotal

    val gold = MaterialTheme.colorScheme.primary
    val teal = MaterialTheme.colorScheme.secondary
    val accent = MaterialTheme.colorScheme.tertiary

    BackHandler { onDismiss() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header HUD Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Face Reading • 478-pt Mesh", style = MaterialTheme.typography.headlineSmall)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = if (hasRealImage) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (hasRealImage) "OFFLINE CV ACTIVE" else "DEMO SCAN MODE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasRealImage) teal else accent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = scanStageText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_face_scanner_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close face scanner")
                    }
                }

                cameraNotice?.let { note ->
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Overlay Toggle Chips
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
                        modifier = Modifier.testTag("face_hud_mesh_toggle")
                    )
                    FilterChip(
                        selected = showContours,
                        onClick = { showContours = !showContours },
                        label = { Text("Contours") },
                        modifier = Modifier.testTag("face_hud_contours_toggle")
                    )
                    FilterChip(
                        selected = showThirds,
                        onClick = { showThirds = !showThirds },
                        label = { Text("Thirds") },
                        modifier = Modifier.testTag("face_hud_thirds_toggle")
                    )
                    FilterChip(
                        selected = showSymmetry,
                        onClick = { showSymmetry = !showSymmetry },
                        label = { Text("Symmetry") },
                        modifier = Modifier.testTag("face_hud_symmetry_toggle")
                    )
                }

                // Interactive Camera / Mesh Viewfinder
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 3.55f)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.5.dp, gold.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val yFrac = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val nearest = FACE_ZONE_ANCHORS.minByOrNull { abs(it.yFrac - yFrac) }
                                if (nearest != null) selectedZone = nearest.region
                            }
                        }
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
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Subtle dark vignette for crisp HUD contrast
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.30f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.38f)
                                    )
                                )
                            )
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Corner reticle brackets
                        val brLen = size.minDimension * 0.085f
                        val pad = 16f
                        val sw = 4f
                        drawLine(gold, Offset(pad, pad), Offset(pad + brLen, pad), sw)
                        drawLine(gold, Offset(pad, pad), Offset(pad, pad + brLen), sw)
                        drawLine(gold, Offset(size.width - pad, pad), Offset(size.width - pad - brLen, pad), sw)
                        drawLine(gold, Offset(size.width - pad, pad), Offset(size.width - pad, pad + brLen), sw)
                        drawLine(gold, Offset(pad, size.height - pad), Offset(pad + brLen, size.height - pad), sw)
                        drawLine(gold, Offset(pad, size.height - pad), Offset(pad, size.height - pad - brLen), sw)
                        drawLine(gold, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - brLen, size.height - pad), sw)
                        drawLine(gold, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - brLen), sw)

                        // Animated scanning laser beam
                        val laserY = size.height * sweepFrac
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.Transparent, teal.copy(alpha = if (isScanning) 0.36f else 0.16f), Color.Transparent),
                                startY = laserY - 26f,
                                endY = laserY + 26f
                            ),
                            topLeft = Offset(0f, laserY - 26f),
                            size = Size(size.width, 52f)
                        )
                        drawLine(
                            color = teal.copy(alpha = if (isScanning) 0.95f else 0.65f),
                            start = Offset(pad, laserY),
                            end = Offset(size.width - pad, laserY),
                            strokeWidth = if (isScanning) 3.5f else 2f
                        )

                        val topY = 0.13f * size.height
                        val botY = 0.87f * size.height
                        val faceH = botY - topY

                        // Facial Thirds Caliper Lines
                        if (showThirds) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                            val yGlabella = topY + faceH * uNorm
                            val ySubnasale = yGlabella + faceH * mNorm
                            listOf(topY, yGlabella, ySubnasale, botY).forEach { yPos ->
                                drawLine(
                                    color = gold.copy(alpha = 0.88f),
                                    start = Offset(pad, yPos),
                                    end = Offset(size.width - pad, yPos),
                                    strokeWidth = 2.5f,
                                    pathEffect = dash
                                )
                            }
                        }

                        // Median Symmetry Axis + Mirrored Region Bars
                        if (showSymmetry) {
                            val midX = size.width * 0.5f
                            drawLine(
                                color = teal.copy(alpha = 0.85f),
                                start = Offset(midX, topY - 10f),
                                end = Offset(midX, botY + 10f),
                                strokeWidth = 2.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                            )
                            FACE_ZONE_ANCHORS.forEach { z ->
                                val yPos = z.yFrac * size.height
                                val score = report?.symmetryBreakdown?.firstOrNull { it.region == z.region }?.scorePct ?: 86f
                                val halfLen = (size.width * 0.24f) * (score / 100f)
                                val isSel = z.region == selectedZone
                                val barColor = if (isSel) gold else teal
                                drawLine(
                                    color = barColor.copy(alpha = if (isSel) 0.9f else 0.45f),
                                    start = Offset(midX - halfLen, yPos),
                                    end = Offset(midX + halfLen, yPos),
                                    strokeWidth = if (isSel) 4f else 2f
                                )
                                drawCircle(barColor, radius = if (isSel) 6f else 3.5f, center = Offset(midX, yPos))
                            }
                        }

                        // All 478 MediaPipe Landmarks (surface points + iris rings)
                        if (showMesh478 && liveLandmarks.size >= FaceMesh478Builder.TOTAL_LANDMARKS) {
                            for (i in 0 until FaceMesh478Builder.CANONICAL_FACE_POINTS) {
                                val pt = liveLandmarks[i]
                                drawCircle(
                                    color = teal.copy(alpha = if (i < 156) 0.78f else 0.48f),
                                    radius = if (i < 156) 2.7f else 2.0f,
                                    center = Offset(pt.x * size.width, pt.y * size.height)
                                )
                            }
                            // Highlight 10 iris landmarks in bright gold
                            for (i in FaceMesh478Builder.CANONICAL_FACE_POINTS until liveLandmarks.size) {
                                val pt = liveLandmarks[i]
                                drawCircle(
                                    color = gold,
                                    radius = if (i == 468 || i == 473) 4.5f else 2.8f,
                                    center = Offset(pt.x * size.width, pt.y * size.height)
                                )
                            }
                        }

                        // Semantic Facial Contours (Oval, Brows, Eyes, Nose, Lips, Irises)
                        if (showContours && liveLandmarks.size >= FaceMesh478Builder.TOTAL_LANDMARKS) {
                            drawLandmarkChain(liveLandmarks, FaceMesh478Builder.FACE_OVAL_INDICES, gold.copy(alpha = 0.85f), 2.8f)
                            drawLandmarkChain(liveLandmarks, FaceMesh478Builder.LEFT_BROW_INDICES, gold.copy(alpha = 0.75f), 2.4f)
                            drawLandmarkChain(liveLandmarks, FaceMesh478Builder.RIGHT_BROW_INDICES, gold.copy(alpha = 0.75f), 2.4f)
                            drawLandmarkChain(liveLandmarks, FaceMesh478Builder.LEFT_EYE_INDICES, teal.copy(alpha = 0.9f), 2.2f)
                            drawLandmarkChain(liveLandmarks, FaceMesh478Builder.RIGHT_EYE_INDICES, teal.copy(alpha = 0.9f), 2.2f)
                            drawLandmarkChain(liveLandmarks, FaceMesh478Builder.NOSE_BRIDGE_INDICES, gold.copy(alpha = 0.72f), 2.0f)
                            drawLandmarkChain(liveLandmarks, FaceMesh478Builder.NOSE_BASE_INDICES, gold.copy(alpha = 0.72f), 2.0f)
                            drawLandmarkChain(liveLandmarks, FaceMesh478Builder.OUTER_LIP_INDICES, accent.copy(alpha = 0.82f), 2.2f)
                            drawLandmarkChain(liveLandmarks, FaceMesh478Builder.INNER_LIP_INDICES, accent.copy(alpha = 0.55f), 1.6f)
                            drawLandmarkChain(liveLandmarks, FaceMesh478Builder.LEFT_IRIS_RING, gold, 2.0f)
                            drawLandmarkChain(liveLandmarks, FaceMesh478Builder.RIGHT_IRIS_RING, gold, 2.0f)
                        }
                    }

                    // Bottom-left Live Landmark Badge
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${liveLandmarks.size} / 478 pts • 468 mesh + 10 iris",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = teal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Bottom-right Thirds Overlay Pill
                    if (showThirds) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "U ${(uNorm * 100).toInt()}% • M ${(mNorm * 100).toInt()}% • L ${(lNorm * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = gold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Selected Zone Callout
                val activeAnchor = FACE_ZONE_ANCHORS.firstOrNull { it.region == selectedZone } ?: FACE_ZONE_ANCHORS.first()
                val activeRegionScore = report?.symmetryBreakdown?.firstOrNull { it.region == selectedZone }?.scorePct ?: 86f
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${activeAnchor.region} (tap face to inspect)", style = MaterialTheme.typography.titleSmall, color = gold)
                            Text(activeAnchor.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${String.format(java.util.Locale.US, "%.1f", activeRegionScore)}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = teal
                        )
                    }
                }

                // Capture / Gallery / Scan Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                PackageManager.PERMISSION_GRANTED
                            if (granted) cameraLauncher.launch(null)
                            else permissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("face_scanner_camera_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "Capture face photo", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera")
                    }
                    Button(
                        onClick = { runScanSequence() },
                        enabled = !isScanning,
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("face_scanner_scan_button")
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Run 478-pt scan", modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (isScanning) "Scanning..." else "Scan Face")
                    }
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("face_scanner_gallery_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = "Pick face photo", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery")
                    }
                }

                // Symmetry Score Ring + Golden Ratios Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Bilateral Symmetry Scoring", style = MaterialTheme.typography.titleLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val symScore = report?.symmetryScore ?: 88.5f
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(104.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 14f, cap = StrokeCap.Round)
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.12f),
                                        startAngle = 135f,
                                        sweepAngle = 270f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                    drawArc(
                                        color = if (symScore >= 85f) teal else gold,
                                        startAngle = 135f,
                                        sweepAngle = 270f * (symScore / 100f).coerceIn(0f, 1f),
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${String.format(java.util.Locale.US, "%.1f", symScore)}%",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = gold
                                    )
                                    Text(
                                        text = if (symScore >= 90f) "High" else if (symScore >= 82f) "Balanced" else "Expressive",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RatioRow("Golden Harmony", "${String.format(java.util.Locale.US, "%.1f", report?.goldenRatioHarmony ?: 86.0f)}%")
                                RatioRow("Eye Spacing", String.format(java.util.Locale.US, "%.2f", report?.eyeSpacingRatio ?: 0.46f))
                                RatioRow("Nose Length", String.format(java.util.Locale.US, "%.2f", report?.noseLengthRatio ?: 0.33f))
                                RatioRow("Jaw Width", String.format(java.util.Locale.US, "%.2f", report?.jawWidthRatio ?: 0.77f))
                                RatioRow("Facial Index", String.format(java.util.Locale.US, "%.2f", report?.facialIndexRatio ?: 1.32f))
                            }
                        }

                        // Per-Region Symmetry Breakdown Bars
                        report?.symmetryBreakdown?.forEach { reg ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${reg.region} (${reg.zone})", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "${String.format(java.util.Locale.US, "%.1f", reg.scorePct)}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (reg.region == selectedZone) gold else teal
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (reg.scorePct / 100f).coerceIn(0.05f, 1f) },
                                    color = if (reg.region == selectedZone) gold else teal,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }

                // Thirds Proportion Analysis Card + Presets + Live Sliders
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Facial Thirds Proportion Analysis", style = MaterialTheme.typography.titleLarge)

                        // Stacked proportional bar vs 33/33/33 ideal
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(uNorm.coerceAtLeast(0.1f))
                                    .fillMaxHeight()
                                    .background(gold.copy(alpha = 0.85f))
                            ) {
                                Text("U ${(uNorm * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(mNorm.coerceAtLeast(0.1f))
                                    .fillMaxHeight()
                                    .background(teal.copy(alpha = 0.85f))
                            ) {
                                Text("M ${(mNorm * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(lNorm.coerceAtLeast(0.1f))
                                    .fillMaxHeight()
                                    .background(accent.copy(alpha = 0.85f))
                            ) {
                                Text("L ${(lNorm * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                        Text(
                            text = "Classical ideal: 33% Upper • 33% Middle • 33% Lower  |  Archetype: ${report?.faceArchetype ?: "Balanced Samudrika"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Archetype Preset Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FACE_PRESETS.forEach { preset ->
                                FilterChip(
                                    selected = abs(uNorm - preset.upper) < 0.025f && abs(mNorm - preset.middle) < 0.025f,
                                    onClick = { onRatiosChanged(preset.upper, preset.middle, preset.lower) },
                                    label = { Text(preset.name) },
                                    modifier = Modifier.testTag("face_preset_${preset.name.lowercase()}")
                                )
                            }
                        }

                        Text("Upper Third (Trichion → Glabella): ${(uNorm * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = upperRatio,
                            onValueChange = { onRatiosChanged(it, middleRatio, lowerRatio) },
                            valueRange = 0.24f..0.46f,
                            modifier = Modifier.testTag("face_scanner_upper_slider")
                        )
                        Text("Middle Third (Glabella → Subnasale): ${(mNorm * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = middleRatio,
                            onValueChange = { onRatiosChanged(upperRatio, it, lowerRatio) },
                            valueRange = 0.24f..0.46f,
                            modifier = Modifier.testTag("face_scanner_middle_slider")
                        )
                        Text("Lower Third (Subnasale → Menton): ${(lNorm * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = lowerRatio,
                            onValueChange = { onRatiosChanged(upperRatio, middleRatio, it) },
                            valueRange = 0.24f..0.46f,
                            modifier = Modifier.testTag("face_scanner_lower_slider")
                        )
                    }
                }

                // Samudrika Reading Summary
                if (!report?.samudrikaInsights.isNullOrEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Mukh Samudrika Reading", style = MaterialTheme.typography.titleLarge)
                            report.samudrikaInsights.forEach { line ->
                                Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("face_scanner_confirm_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Use Face Reading")
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun DrawScope.drawLandmarkChain(
    landmarks: List<NormalizedLandmark>,
    indices: List<Int>,
    color: Color,
    strokeWidth: Float
) {
    if (indices.size < 2) return
    val path = Path()
    val first = landmarks[indices.first()]
    path.moveTo(first.x * size.width, first.y * size.height)
    for (k in 1 until indices.size) {
        val pt = landmarks[indices[k]]
        path.lineTo(pt.x * size.width, pt.y * size.height)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
}

@Composable
private fun RatioRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
