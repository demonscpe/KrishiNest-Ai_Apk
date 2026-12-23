package com.krishinest_ai.ui.nursery.batches

import android.app.ActivityManager
import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryShed
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Matches frontend/src/features/nursery/polyhouse-map.jsx:
 * Shows the crisp 3D polyhouse image for polyhouses and a clean isometric greenhouse
 * wireframe for shed / shade-net spaces.
 */
@Composable
fun SpaceStructurePreview(
    structureType: String,
    modifier: Modifier = Modifier,
) {
    if (structureType.equals("polyhouse", ignoreCase = true)) {
        Image(
            painter = painterResource(id = R.drawable.img_polyhouse_3d),
            contentDescription = "3D Polyhouse",
            contentScale = ContentScale.Fit,
            modifier = modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFF6FAF6)),
        )
    } else {
        IsometricShedPreview(
            isShadeNet = structureType.equals("shade_net", ignoreCase = true),
            modifier = modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFF6FAF6)),
        )
    }
}

@Composable
private fun IsometricShedPreview(isShadeNet: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        fun pt(x: Float, y: Float) = Offset(x / 280f * w, y / 170f * h)

        val floor = Path().apply {
            moveTo(pt(24f, 112f).x, pt(24f, 112f).y)
            lineTo(pt(143f, 143f).x, pt(143f, 143f).y)
            lineTo(pt(255f, 100f).x, pt(255f, 100f).y)
            lineTo(pt(136f, 69f).x, pt(136f, 69f).y)
            close()
        }
        drawPath(floor, color = Color(0xFFE3F0E5), style = Fill)

        val frontWall = Path().apply {
            moveTo(pt(24f, 112f).x, pt(24f, 112f).y)
            lineTo(pt(24f, 75f).x, pt(24f, 75f).y)
            lineTo(pt(80f, 38f).x, pt(80f, 38f).y)
            lineTo(pt(136f, 50f).x, pt(136f, 50f).y)
            lineTo(pt(136f, 69f).x, pt(136f, 69f).y)
            close()
        }
        drawPath(frontWall, color = Color(0xFFD7EBDC).copy(alpha = 0.72f), style = Fill)

        val sideNet = Path().apply {
            moveTo(pt(136f, 103f).x, pt(136f, 103f).y)
            lineTo(pt(255f, 63f).x, pt(255f, 63f).y)
            lineTo(pt(255f, 100f).x, pt(255f, 100f).y)
            lineTo(pt(143f, 143f).x, pt(143f, 143f).y)
            close()
        }
        drawPath(
            sideNet,
            color = if (isShadeNet) Color(0xFF39876B).copy(alpha = 0.45f) else Color(0xFFC8E1CE).copy(alpha = 0.55f),
            style = Fill,
        )

        val strokeColor = Color(0xFF16623B)
        listOf(
            pt(24f, 112f) to pt(143f, 143f),
            pt(143f, 143f) to pt(255f, 100f),
            pt(255f, 100f) to pt(255f, 63f),
            pt(255f, 63f) to pt(192f, 14f),
            pt(192f, 14f) to pt(80f, 38f),
            pt(80f, 38f) to pt(24f, 75f),
            pt(24f, 75f) to pt(24f, 112f),
            pt(24f, 75f) to pt(136f, 103f),
            pt(136f, 103f) to pt(255f, 63f),
            pt(136f, 103f) to pt(143f, 143f),
            pt(80f, 38f) to pt(136f, 50f),
            pt(136f, 50f) to pt(192f, 14f),
        ).forEach { (a, b) ->
            drawLine(strokeColor, a, b, strokeWidth = 2.2f)
        }
    }
}

/**
 * Interactive 3D Space & Batch Model matching frontend/src/features/nursery/polyhouse-3d.jsx:
 * - Touch-drag to orbit/rotate in 3D, +/- zoom buttons
 * - Door open/close animation
 * - Cover translucent/open toggle ("See inside model" / "Show model cover")
 * - Renders live batches inside (max 24) colored by stage & tappable to open Batch Detail!
 */
@Composable
fun PolyhouseInteractive3DCard(
    shed: NurseryShed,
    batches: List<NurseryBatch>,
    onSelectBatch: (NurseryBatch) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val isLowEndDevice = remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val totalGb = info.totalMem / (1024.0 * 1024.0 * 1024.0)
        (am?.isLowRamDevice == true) || (totalGb in 0.1..3.6)
    }
    var allow3dOnLowEnd by remember { mutableStateOf(!isLowEndDevice) }

    if (!allow3dOnLowEnd) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("2D Space Schematic (Battery & Memory Saver)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                SpaceStructurePreview(structureType = shed.structureType)
                OutlinedButton(onClick = { allow3dOnLowEnd = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.ViewInAr, null, Modifier.size(18.dp))
                    Text("  Load Interactive 3D Space View")
                }
            }
        }
        return
    }

    var yawDeg by remember { mutableFloatStateOf(36f) }
    var pitchTilt by remember { mutableFloatStateOf(0.56f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var doorOpen by remember { mutableStateOf(false) }
    var coverOpen by remember { mutableStateOf(false) }
    var showPhotoMode by remember { mutableStateOf(false) }

    val doorAngle by animateFloatAsState(
        targetValue = if (doorOpen) 1f else 0f,
        animationSpec = tween(350),
        label = "doorAnim",
    )
    val coverAlpha by animateFloatAsState(
        targetValue = if (coverOpen) 0.08f else 0.52f,
        animationSpec = tween(350),
        label = "coverAnim",
    )

    val visibleBatches = remember(batches) { batches.filter { !it.isSample }.take(24) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.ViewInAr, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    Text("3D Space View", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (shed.structureType.equals("polyhouse", ignoreCase = true)) {
                        Surface(
                            color = colors.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showPhotoMode = !showPhotoMode },
                        ) {
                            Text(
                                text = if (showPhotoMode) "3D Model" else "3D Render",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    IconButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.75f) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.ZoomOut, "Zoom out", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { zoom = (zoom + 0.15f).coerceAtMost(1.45f) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.ZoomIn, "Zoom in", modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (showPhotoMode && shed.structureType.equals("polyhouse", ignoreCase = true)) {
                Image(
                    painter = painterResource(id = R.drawable.img_polyhouse_3d),
                    contentDescription = "3D Polyhouse View",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFEDF6EE)),
                )
            } else {
                // Interactive rotating + tilting + pinch-zooming 3D canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFEDF6EE))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                yawDeg = (yawDeg + pan.x * 0.45f) % 360f
                                pitchTilt = (pitchTilt - pan.y * 0.0025f).coerceIn(0.28f, 0.92f)
                                if (gestureZoom != 1f) {
                                    zoom = (zoom * gestureZoom).coerceIn(0.75f, 1.85f)
                                }
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height * 0.62f
                        val scale = (minOf(size.width, size.height) / 14f) * zoom

                        val rad = Math.toRadians(yawDeg.toDouble()).toFloat()
                        val pitch = pitchTilt // interactive vertical isometric tilt
                        val cosY = cos(rad)
                        val sinY = sin(rad)

                        fun project(x: Float, y: Float, z: Float): Offset {
                            val rx = x * cosY - z * sinY
                            val rz = x * sinY + z * cosY
                            val sx = cx + rx * scale
                            val sy = cy - y * scale + rz * pitch * scale * 0.62f
                            return Offset(sx, sy)
                        }

                        val halfL = 5.4f
                        val halfW = 3.2f
                        val wallH = 2.0f
                        val ridgeH = 3.3f

                        // 1. Soil / concrete pad footprint
                        val padPts = listOf(
                            project(-halfL - 0.3f, 0f, -halfW - 0.3f),
                            project(halfL + 0.3f, 0f, -halfW - 0.3f),
                            project(halfL + 0.3f, 0f, halfW + 0.3f),
                            project(-halfL - 0.3f, 0f, halfW + 0.3f),
                        )
                        val padPath = Path().apply {
                            moveTo(padPts[0].x, padPts[0].y)
                            padPts.drop(1).forEach { lineTo(it.x, it.y) }
                            close()
                        }
                        drawPath(padPath, color = Color(0xFFD5DFCA))
                        drawPath(padPath, color = Color(0xFF779785), style = Stroke(width = 2f))

                        // 2. Plot live batch tray beds inside footprint (up to 6x4 = 24 slots)
                        val cols = 6
                        val rows = 4
                        visibleBatches.forEachIndexed { idx, batch ->
                            val r = idx / cols
                            val c = idx % cols
                            if (r < rows) {
                                val bx = -halfL + 0.9f + c * ((halfL * 2f - 1.8f) / (cols - 1).coerceAtLeast(1))
                                val bz = -halfW + 0.7f + r * ((halfW * 2f - 1.4f) / (rows - 1).coerceAtLeast(1))
                                val trayColor = when {
                                    batch.status == "closed" -> Color(0xFF94A3B8)
                                    batch.growthStage == "ready" -> Color(0xFFD99B32)
                                    else -> Color(0xFF328751)
                                }
                                val b1 = project(bx - 0.34f, 0.22f, bz - 0.24f)
                                val b2 = project(bx + 0.34f, 0.22f, bz - 0.24f)
                                val b3 = project(bx + 0.34f, 0.22f, bz + 0.24f)
                                val b4 = project(bx - 0.34f, 0.22f, bz + 0.24f)
                                val bedPath = Path().apply {
                                    moveTo(b1.x, b1.y)
                                    lineTo(b2.x, b2.y)
                                    lineTo(b3.x, b3.y)
                                    lineTo(b4.x, b4.y)
                                    close()
                                }
                                drawPath(bedPath, color = trayColor)
                                drawPath(bedPath, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.5f))
                            }
                        }

                        // 3. Green side shade-net ventilation panels
                        val sideNetColor = Color(0xFF39876B).copy(alpha = 0.44f)
                        for (zSign in listOf(-1f, 1f)) {
                            val zSide = zSign * halfW
                            val n1 = project(-halfL, 0.35f, zSide)
                            val n2 = project(halfL, 0.35f, zSide)
                            val n3 = project(halfL, 1.75f, zSide)
                            val n4 = project(-halfL, 1.75f, zSide)
                            val netPath = Path().apply {
                                moveTo(n1.x, n1.y); lineTo(n2.x, n2.y); lineTo(n3.x, n3.y); lineTo(n4.x, n4.y); close()
                            }
                            drawPath(netPath, color = sideNetColor)
                        }

                        // 4. Translucent arched roof cover & ribs
                        val ribCount = 7
                        val frameColor = Color(0xFF426C59)
                        val isArch = shed.structureType.equals("polyhouse", ignoreCase = true)

                        fun roofY(z: Float): Float {
                            if (!isArch) return wallH + 0.9f * (1f - kotlin.math.abs(z) / halfW)
                            val t = (z / halfW).coerceIn(-1f, 1f)
                            return wallH + (ridgeH - wallH) * sqrt((1f - t * t).coerceAtLeast(0f))
                        }

                        // Roof translucent fill strips
                        for (ri in 0 until ribCount) {
                            val x0 = -halfL + (halfL * 2f) * ri / ribCount
                            val x1 = -halfL + (halfL * 2f) * (ri + 1) / ribCount
                            val steps = 8
                            for (si in 0 until steps) {
                                val z0 = -halfW + (halfW * 2f) * si / steps
                                val z1 = -halfW + (halfW * 2f) * (si + 1) / steps
                                val p1 = project(x0, roofY(z0), z0)
                                val p2 = project(x1, roofY(z0), z0)
                                val p3 = project(x1, roofY(z1), z1)
                                val p4 = project(x0, roofY(z1), z1)
                                val roofPatch = Path().apply {
                                    moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); close()
                                }
                                drawPath(roofPatch, color = Color(0xFFF4F7F3).copy(alpha = coverAlpha))
                            }
                        }

                        // Vertical posts & arched ribs
                        for (ri in 0..ribCount) {
                            val rx = -halfL + (halfL * 2f) * ri / ribCount
                            drawLine(frameColor, project(rx, 0f, -halfW), project(rx, wallH, -halfW), strokeWidth = 2f)
                            drawLine(frameColor, project(rx, 0f, halfW), project(rx, wallH, halfW), strokeWidth = 2f)
                            val archSteps = 10
                            for (s in 0 until archSteps) {
                                val za = -halfW + (halfW * 2f) * s / archSteps
                                val zb = -halfW + (halfW * 2f) * (s + 1) / archSteps
                                drawLine(frameColor, project(rx, roofY(za), za), project(rx, roofY(zb), zb), strokeWidth = 2f)
                            }
                        }

                        // Longitudinal ridge & eave rails
                        for ((ry, rz) in listOf(
                            wallH to -halfW,
                            wallH to halfW,
                            roofY(0f) to 0f,
                        )) {
                            drawLine(frameColor, project(-halfL, ry, rz), project(halfL, ry, rz), strokeWidth = 2.2f)
                        }

                        // 5. Modeled entrance twin doors on front gable (animated swing when doorOpen)
                        val doorHalfW = 0.85f
                        val swingOut = doorAngle * 1.15f
                        val leftDoorOuter = project(-halfL - swingOut * 0.7f, 0f, -doorHalfW + swingOut * 0.45f)
                        val leftDoorInner = project(-halfL, 0f, -doorHalfW)
                        val leftDoorTopInner = project(-halfL, 1.85f, -doorHalfW)
                        val leftDoorTopOuter = project(-halfL - swingOut * 0.7f, 1.85f, -doorHalfW + swingOut * 0.45f)
                        val doorFill = Color(0xFFBDBDBD).copy(alpha = 0.7f)
                        val leftLeaf = Path().apply {
                            moveTo(leftDoorInner.x, leftDoorInner.y)
                            lineTo(leftDoorOuter.x, leftDoorOuter.y)
                            lineTo(leftDoorTopOuter.x, leftDoorTopOuter.y)
                            lineTo(leftDoorTopInner.x, leftDoorTopInner.y)
                            close()
                        }
                        if (!doorOpen) {
                            val dB1 = project(-halfL, 0f, -doorHalfW)
                            val dB2 = project(-halfL, 0f, doorHalfW)
                            val dT2 = project(-halfL, 1.85f, doorHalfW)
                            val dT1 = project(-halfL, 1.85f, -doorHalfW)
                            val closedDoor = Path().apply {
                                moveTo(dB1.x, dB1.y); lineTo(dB2.x, dB2.y); lineTo(dT2.x, dT2.y); lineTo(dT1.x, dT1.y); close()
                            }
                            drawPath(closedDoor, color = doorFill)
                            drawPath(closedDoor, color = frameColor, style = Stroke(width = 2.4f))
                            drawLine(frameColor, project(-halfL, 0f, 0f), project(-halfL, 1.85f, 0f), strokeWidth = 2f)
                        } else {
                            drawPath(leftLeaf, color = doorFill)
                            drawPath(leftLeaf, color = frameColor, style = Stroke(width = 2.2f))
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { yawDeg = 36f; pitchTilt = 0.56f; zoom = 1.0f },
                        ) {
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF0A5030),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = "Drag 3D · Pinch zoom",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF397052),
                        )
                    }
                }
            }

            // Door + Cover interactive toggles (exact Web controls!)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { doorOpen = !doorOpen },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                ) {
                    Icon(Icons.Filled.DoorFront, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (doorOpen) "Close door" else "Open door", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { coverOpen = !coverOpen },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                ) {
                    Icon(if (coverOpen) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (coverOpen) "Show cover" else "See inside", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            // Live batch slots legend & quick tap to inspect/update
            if (visibleBatches.isNotEmpty()) {
                Text(
                    text = "Batches inside (${visibleBatches.size}): tap any bed to open/update",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    visibleBatches.forEachIndexed { idx, batch ->
                        val dotColor = when {
                            batch.status == "closed" -> Color(0xFF94A3B8)
                            batch.growthStage == "ready" -> Color(0xFFD99B32)
                            else -> Color(0xFF328751)
                        }
                        Surface(
                            onClick = { onSelectBatch(batch) },
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceVariant,
                            border = BorderStroke(1.dp, colors.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(Modifier.size(8.dp).background(dotColor, CircleShape))
                                Text(
                                    text = "${idx + 1}. ${batch.batchName.ifBlank { batch.crop }}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
