package com.nitinjugal.sutraveda.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.model.PalmReport
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot

data class MountAnchor(
    val name: String,
    val planet: String,
    val x: Float,
    val y: Float,
    val meaning: String
)

val PALM_MOUNT_ANCHORS = listOf(
    MountAnchor("Jupiter", "Guru", 0.31f, 0.49f, "Leadership, ambition, ethical drive, and higher wisdom."),
    MountAnchor("Saturn", "Shani", 0.48f, 0.46f, "Discipline, perseverance, solitude, and structural focus."),
    MountAnchor("Sun", "Surya", 0.64f, 0.48f, "Creativity, warmth, recognition, and expressive vitality."),
    MountAnchor("Mercury", "Budha", 0.77f, 0.54f, "Communication, commerce, quick wit, and dexterity."),
    MountAnchor("Venus", "Shukra", 0.34f, 0.72f, "Affection, hospitality, stamina, and aesthetic appreciation."),
    MountAnchor("Moon", "Chandra", 0.72f, 0.74f, "Imagination, intuition, travel longing, and emotional nuance.")
)

private data class ElementPreset(
    val name: String,
    val widthRatio: Float,
    val fingerRatio: Float,
    val trait: String
)

private val ELEMENT_PRESETS = listOf(
    ElementPreset("Earth", 0.90f, 0.68f, "Square palm, short fingers • Practical, grounded, tactile builder"),
    ElementPreset("Air", 0.88f, 0.86f, "Square palm, long fingers • Analytical, articulate, curious thinker"),
    ElementPreset("Fire", 0.70f, 0.68f, "Oblong palm, short fingers • Energetic, intuitive, bold initiator"),
    ElementPreset("Water", 0.70f, 0.88f, "Oblong palm, long fingers • Empathetic, imaginative, perceptive artist")
)

/**
 * Palmistry Element Ratio & Mount Prominence Camera Capture Screen with live HUD overlays
 * and clearly labeled mock/demo visual feedback (supports real CAMERA capture when permitted,
 * zero-permission Photo Picker, and interactive element presets).
 */
@Composable
fun PalmCameraCaptureScreen(
    report: PalmReport?,
    photoUri: Uri?,
    capturedBitmap: Bitmap?,
    edgeOverlay: Bitmap?,
    widthRatio: Float,
    fingerRatio: Float,
    onCapturedBitmap: (Bitmap) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onRatiosChanged: (Float, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSkeleton by remember { mutableStateOf(true) }
    var showMounts by remember { mutableStateOf(true) }
    var showRatioGuide by remember { mutableStateOf(true) }
    var selectedMountName by remember { mutableStateOf(report?.dominantMount ?: "Jupiter") }
    var isScanning by remember { mutableStateOf(false) }
    var scanStageText by remember { mutableStateOf(if (capturedBitmap != null || photoUri != null) "Offline photo mapped" else "Demo Scan Mode • Ready") }
    var cameraNotice by remember { mutableStateOf<String?>(null) }

    val hasRealImage = capturedBitmap != null || photoUri != null

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            onCapturedBitmap(bmp)
            scanStageText = "Camera frame analyzed offline"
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
            cameraNotice = "Camera permission declined — using simulated visual feedback."
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickPhoto(uri)
            scanStageText = "Gallery palm photo analyzed"
            cameraNotice = null
        }
    }

    fun runMockScanSequence() {
        if (isScanning) return
        scope.launch {
            isScanning = true
            scanStageText = "Aligning palm frame..."
            delay(320)
            scanStageText = "Locking 21 hand landmarks..."
            delay(360)
            scanStageText = "Measuring element ratios..."
            delay(360)
            scanStageText = "Scoring 6 mount prominences..."
            delay(320)
            // Gently perturb ratios within realistic range on demo scan to demonstrate visual feedback
            if (!hasRealImage) {
                val preset = ELEMENT_PRESETS.random()
                onRatiosChanged(preset.widthRatio, preset.fingerRatio)
                scanStageText = "Demo Scan Complete • ${preset.name} Hand detected"
            } else {
                onRatiosChanged(widthRatio, fingerRatio)
                scanStageText = "Offline CV Scan Complete • ${report?.handElement ?: "Balanced"} Hand"
            }
            isScanning = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "palm_scan_hud")
    val sweepFrac by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 900 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_sweep"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mount_pulse"
    )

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
                // Top HUD Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Palm Capture Scanner", style = MaterialTheme.typography.headlineSmall)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = if (hasRealImage) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (hasRealImage) "OFFLINE CV ACTIVE" else "DEMO SCAN MODE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasRealImage) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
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
                        modifier = Modifier.testTag("close_palm_scanner_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close palm scanner")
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

                // HUD Overlay Toggles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = showRatioGuide,
                        onClick = { showRatioGuide = !showRatioGuide },
                        label = { Text("Ratio Box") },
                        modifier = Modifier.testTag("hud_toggle_ratio")
                    )
                    FilterChip(
                        selected = showMounts,
                        onClick = { showMounts = !showMounts },
                        label = { Text("Mount Heat") },
                        modifier = Modifier.testTag("hud_toggle_mounts")
                    )
                    FilterChip(
                        selected = showSkeleton,
                        onClick = { showSkeleton = !showSkeleton },
                        label = { Text("21-pt Mesh") },
                        modifier = Modifier.testTag("hud_toggle_skeleton")
                    )
                }

                // Live Viewfinder with Mock / Real Overlay Feedback
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                val tertiaryColor = MaterialTheme.colorScheme.tertiary
                val mountMap = remember(report) {
                    report?.mounts?.associateBy { it.name }.orEmpty()
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 3.55f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0E1422))
                        .border(1.5.dp, primaryColor.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { tap ->
                                val nx = tap.x / size.width
                                val ny = tap.y / size.height
                                val nearest = PALM_MOUNT_ANCHORS.minByOrNull { hypot(it.x - nx, it.y - ny) }
                                if (nearest != null && hypot(nearest.x - nx, nearest.y - ny) < 0.16f) {
                                    selectedMountName = nearest.name
                                }
                            }
                        }
                ) {
                    // Backdrop photo / captured frame / default guide hand
                    when {
                        capturedBitmap != null -> Image(
                            bitmap = capturedBitmap.asImageBitmap(),
                            contentDescription = "Captured palm camera frame",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        photoUri != null -> AsyncImage(
                            model = photoUri,
                            contentDescription = "Selected palm photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> Image(
                            painter = painterResource(R.drawable.img_palm_guide),
                            contentDescription = "Simulated palm camera guide",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.76f)
                        )
                    }

                    // Skeletonized crease overlay if present
                    if (edgeOverlay != null && showSkeleton) {
                        Image(
                            bitmap = edgeOverlay.asImageBitmap(),
                            contentDescription = "Extracted palm crease skeleton",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.55f)
                        )
                    }

                    // Subtle vignette for crisp HUD contrast
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.35f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.48f)
                                    )
                                )
                            )
                    )

                    // Interactive HUD Canvas (brackets, scan beam, ratio box, 21-pt mesh, mount heat rings)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Viewfinder corner brackets
                        val br = w * 0.08f
                        val pad = w * 0.06f
                        val brStroke = Stroke(width = 4.5f)
                        val bracketColor = if (isScanning) secondaryColor else primaryColor.copy(alpha = 0.85f)
                        // TL
                        drawLine(bracketColor, Offset(pad, pad), Offset(pad + br, pad), strokeWidth = 5f)
                        drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + br), strokeWidth = 5f)
                        // TR
                        drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad - br, pad), strokeWidth = 5f)
                        drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad, pad + br), strokeWidth = 5f)
                        // BL
                        drawLine(bracketColor, Offset(pad, h - pad), Offset(pad + br, h - pad), strokeWidth = 5f)
                        drawLine(bracketColor, Offset(pad, h - pad), Offset(pad, h - pad - br), strokeWidth = 5f)
                        // BR
                        drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad - br, h - pad), strokeWidth = 5f)
                        drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - br), strokeWidth = 5f)

                        // Animated Laser Scan Sweep
                        val sweepY = h * sweepFrac
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, secondaryColor.copy(alpha = if (isScanning) 0.95f else 0.42f), Color.Transparent)
                            ),
                            start = Offset(pad, sweepY),
                            end = Offset(w - pad, sweepY),
                            strokeWidth = if (isScanning) 5f else 2.5f
                        )

                        // Element Ratio Measurement Box (Palm Width vs Finger Length calipers)
                        if (showRatioGuide) {
                            val palmW = (w * 0.56f * widthRatio).coerceIn(w * 0.30f, w * 0.68f)
                            val palmTop = h * 0.46f
                            val palmBottom = h * 0.84f
                            val fingerTop = (palmTop - h * 0.34f * fingerRatio).coerceAtLeast(h * 0.08f)
                            val leftX = (w - palmW) / 2f
                            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))

                            drawRoundRect(
                                color = primaryColor.copy(alpha = 0.72f),
                                topLeft = Offset(leftX, palmTop),
                                size = Size(palmW, palmBottom - palmTop),
                                cornerRadius = CornerRadius(14f, 14f),
                                style = Stroke(width = 2.5f, pathEffect = dash)
                            )
                            drawLine(
                                color = secondaryColor.copy(alpha = 0.85f),
                                start = Offset(w * 0.5f, fingerTop),
                                end = Offset(w * 0.5f, palmTop),
                                strokeWidth = 3f,
                                pathEffect = dash
                            )
                            // Crosshair ticks
                            drawLine(secondaryColor, Offset(w * 0.46f, fingerTop), Offset(w * 0.54f, fingerTop), strokeWidth = 3f)
                            drawLine(secondaryColor, Offset(leftX, (palmTop + palmBottom) / 2f), Offset(leftX + palmW, (palmTop + palmBottom) / 2f), strokeWidth = 2f)
                        }

                        // 21-point Hand Landmark Skeleton
                        if (showSkeleton && report != null && report.handLandmarks21.size >= 21) {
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
                                        color = primaryColor.copy(alpha = 0.65f),
                                        start = Offset(a.x * w, a.y * h),
                                        end = Offset(b.x * w, b.y * h),
                                        strokeWidth = 2.5f
                                    )
                                }
                            }
                            pts.forEach { pt ->
                                drawCircle(
                                    color = secondaryColor,
                                    radius = 5f,
                                    center = Offset(pt.x * w, pt.y * h)
                                )
                            }
                        }

                        // Mount Prominence Heatmap Rings (tap any ring!)
                        if (showMounts) {
                            PALM_MOUNT_ANCHORS.forEach { anchor ->
                                val score = mountMap[anchor.name]?.score ?: 0.55f
                                val isPicked = selectedMountName == anchor.name
                                val center = Offset(anchor.x * w, anchor.y * h)
                                val baseRadius = (24f + score * 44f) * (w / 680f).coerceIn(0.65f, 1.4f)
                                val ringCol = when {
                                    isPicked -> primaryColor
                                    score >= 0.72f -> secondaryColor
                                    else -> tertiaryColor
                                }
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            ringCol.copy(alpha = if (isPicked) 0.52f * pulseAlpha else 0.34f),
                                            Color.Transparent
                                        ),
                                        center = center,
                                        radius = baseRadius * 1.45f
                                    ),
                                    radius = baseRadius * 1.45f,
                                    center = center
                                )
                                drawCircle(
                                    color = ringCol.copy(alpha = if (isPicked) 0.95f else 0.65f),
                                    radius = baseRadius * 0.78f,
                                    center = center,
                                    style = Stroke(width = if (isPicked) 4f else 2f)
                                )
                                drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 4f, center = center)
                            }
                        }
                    }

                    // Top live ratio badge inside viewfinder
                    Surface(
                        color = Color.Black.copy(alpha = 0.66f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "${report?.handElement ?: "Air"} Hand • W ${String.format(java.util.Locale.US, "%.2f", widthRatio)} : F ${String.format(java.util.Locale.US, "%.2f", fingerRatio)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Selected mount live readout pill at bottom of viewfinder
                    val activeAnchor = PALM_MOUNT_ANCHORS.firstOrNull { it.name == selectedMountName } ?: PALM_MOUNT_ANCHORS.first()
                    val activeScore = mountMap[activeAnchor.name]
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mount of ${activeAnchor.name} (${activeAnchor.planet}) • ${((activeScore?.score ?: 0.55f) * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = activeAnchor.meaning,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isScanning) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Shutter, Real Camera & Gallery Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("scanner_gallery_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gallery")
                    }

                    // Animated Primary Shutter (Mock / Re-scan)
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(64.dp)
                            .border(3.dp, MaterialTheme.colorScheme.primaryContainer, CircleShape)
                            .clickable(enabled = !isScanning) { runMockScanSequence() }
                            .testTag("scanner_shutter_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CenterFocusStrong,
                                    contentDescription = "Run palm scan",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                cameraLauncher.launch(null)
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.testTag("scanner_camera_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Camera")
                    }
                }

                // Simulated Hand Element Presets (Earth / Air / Fire / Water)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Simulated Element Presets (Demo Feedback)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ELEMENT_PRESETS.forEach { preset ->
                            val isSelected = report?.handElement == preset.name
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onRatiosChanged(preset.widthRatio, preset.fingerRatio)
                                    scanStageText = "Preset applied: ${preset.name} Hand"
                                },
                                label = { Text(preset.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("preset_${preset.name.lowercase()}")
                            )
                        }
                    }
                    val activePreset = ELEMENT_PRESETS.firstOrNull { it.name == report?.handElement }
                    AnimatedVisibility(visible = activePreset != null) {
                        Text(
                            text = activePreset?.trait.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Live Element Ratio Sliders
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Element Ratio Gauges", style = MaterialTheme.typography.titleSmall)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Palm Width (${String.format(java.util.Locale.US, "%.2f", widthRatio)})", style = MaterialTheme.typography.labelMedium)
                            Text(if (widthRatio >= 0.80f) "Square Palm" else "Oblong Palm", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        Slider(
                            value = widthRatio,
                            onValueChange = { onRatiosChanged(it, fingerRatio) },
                            valueRange = 0.62f..0.98f,
                            modifier = Modifier.testTag("scanner_width_slider")
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Finger Length (${String.format(java.util.Locale.US, "%.2f", fingerRatio)})", style = MaterialTheme.typography.labelMedium)
                            Text(if (fingerRatio >= 0.78f) "Long Fingers" else "Short Fingers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        Slider(
                            value = fingerRatio,
                            onValueChange = { onRatiosChanged(widthRatio, it) },
                            valueRange = 0.62f..0.96f,
                            modifier = Modifier.testTag("scanner_finger_slider")
                        )
                    }
                }

                // Interactive Mount Prominence Breakdown
                if (report != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Mount Prominence Scores (tap to highlight)", style = MaterialTheme.typography.titleSmall)
                            report.mounts.forEach { m ->
                                val isSel = m.name == selectedMountName
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color.Transparent)
                                        .clickable { selectedMountName = m.name }
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${m.name} (${m.planet})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1.25f)
                                    )
                                    LinearProgressIndicator(
                                        progress = { m.score.coerceIn(0.05f, 1f) },
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${(m.score * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apply_palm_scan_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Use Palmistry Reading")
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
