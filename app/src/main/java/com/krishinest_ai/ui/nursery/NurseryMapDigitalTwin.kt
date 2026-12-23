package com.krishinest_ai.ui.nursery

import android.graphics.BitmapFactory
import android.graphics.Paint
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krishinest_ai.R
import com.krishinest_ai.backend.NurseryBackendService.MapPointData
import com.krishinest_ai.backend.NurseryBackendService.MapStructureData
import com.krishinest_ai.backend.NurseryBackendService.NurseryLayoutData
import com.krishinest_ai.backend.NurseryBackendService.PlaceSearchResult
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.nursery.batches.PolyhouseInteractive3DCard
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import com.krishinest_ai.ui.theme.MintLight
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TILE_SIZE = 256.0
private const val MIN_MAP_ZOOM = 2
private const val MAX_MAP_ZOOM = 20

private enum class MapInteractionMode(val label: String) {
    VIEW("Pan & View"),
    BOUNDARY("Boundary"),
    DRAW_POLYHOUSE("Draw Space"),
    PLACE_STRUCTURE("Place Facility"),
    MOVE_STRUCTURE("Move"),
}

enum class MapBaseLayer(val label: String) {
    SATELLITE("Satellite"),
    STREET("Street"),
}

private data class StructureKindSpec(
    val id: String,
    val label: String,
    val color: Color,
    val defaultW: Double,
    val defaultH: Double,
)

private val STRUCTURE_KIND_SPECS = listOf(
    StructureKindSpec("polyhouse", "Polyhouse", Color(0xFF10B981), 24.0, 12.0),
    StructureKindSpec("shed", "Shed", Color(0xFF0D9488), 18.0, 10.0),
    StructureKindSpec("shade_net", "Shade net", Color(0xFF65A30D), 22.0, 12.0),
    StructureKindSpec("water_tank", "Water tank", Color(0xFF0EA5E9), 8.0, 8.0),
    StructureKindSpec("packing", "Packing", Color(0xFFF59E0B), 12.0, 8.0),
    StructureKindSpec("storage", "Storage", Color(0xFF6366F1), 10.0, 8.0),
    StructureKindSpec("gate", "Gate", Color(0xFFEA580C), 6.0, 4.0),
    StructureKindSpec("path", "Path", Color(0xFF78716C), 20.0, 4.0),
)

private fun structureColor(kind: String): Color =
    STRUCTURE_KIND_SPECS.firstOrNull { it.id == kind }?.color ?: Color(0xFF10B981)

// ─── Web Mercator projection + zoomAround (matches frontend/src/features/nursery/map-zoom.js) ───

private fun clampLat(lat: Double): Double = lat.coerceIn(-85.0511, 85.0511)

private fun projectWorld(lat: Double, lng: Double, zoom: Double): Pair<Double, Double> {
    val scale = TILE_SIZE * 2.0.pow(zoom)
    val x = ((lng + 180.0) / 360.0) * scale
    val s = sin(clampLat(lat) * PI / 180.0)
    val y = (0.5 - ln((1.0 + s) / (1.0 - s)) / (4.0 * PI)) * scale
    return x to y
}

private fun unprojectWorld(x: Double, y: Double, zoom: Double): MapPointData {
    val scale = TILE_SIZE * 2.0.pow(zoom)
    val lng = ((x / scale) * 360.0 - 180.0).let { ((it + 180.0) % 360.0 + 360.0) % 360.0 - 180.0 }
    val n = PI - (2.0 * PI * y) / scale
    val lat = (180.0 / PI) * atan(0.5 * (exp(n) - exp(-n)))
    return MapPointData(clampLat(lat), lng)
}

private fun zoomAroundPoint(
    center: MapPointData,
    zoom: Int,
    nextZoom: Int,
    dxFromCenter: Float = 0f,
    dyFromCenter: Float = 0f,
): MapPointData {
    val (cx, cy) = projectWorld(center.lat, center.lng, zoom.toDouble())
    val scale = 2.0.pow((nextZoom - zoom).toDouble())
    return unprojectWorld((cx + dxFromCenter) * scale - dxFromCenter, (cy + dyFromCenter) * scale - dyFromCenter, nextZoom.toDouble())
}

private fun latLngToScreen(
    point: MapPointData,
    center: MapPointData,
    zoom: Int,
    widthPx: Float,
    heightPx: Float,
): Offset {
    val (cx, cy) = projectWorld(center.lat, center.lng, zoom.toDouble())
    val (px, py) = projectWorld(point.lat, point.lng, zoom.toDouble())
    return Offset(
        x = (widthPx / 2f + (px - cx)).toFloat(),
        y = (heightPx / 2f + (py - cy)).toFloat(),
    )
}

private fun screenToLatLng(
    x: Float,
    y: Float,
    center: MapPointData,
    zoom: Int,
    widthPx: Float,
    heightPx: Float,
): MapPointData {
    val (cx, cy) = projectWorld(center.lat, center.lng, zoom.toDouble())
    val wx = cx + (x - widthPx / 2.0)
    val wy = cy + (y - heightPx / 2.0)
    return unprojectWorld(wx, wy, zoom.toDouble())
}

private fun metersToPixels(meters: Double, lat: Double, zoom: Int): Float {
    val metersPerPx = (40075016.686 * cos(clampLat(lat) * PI / 180.0)) / (TILE_SIZE * 2.0.pow(zoom.toDouble()))
    return (meters / metersPerPx.coerceAtLeast(1e-6)).toFloat()
}

fun computeBoundaryAreaSqMeters(points: List<MapPointData>): Double {
    if (points.size < 3) return 0.0
    val rad = PI / 180.0
    val r = 6371008.8
    var sum = 0.0
    for (i in points.indices) {
        val a = points[i]
        val b = points[(i + 1) % points.size]
        sum += ((b.lng - a.lng) * rad) * (2.0 + sin(a.lat * rad) + sin(b.lat * rad))
    }
    return abs((sum * r * r) / 2.0)
}

private object SlippyTileCache {
    private val cache = object : LruCache<String, ImageBitmap>(140) {}
    private val failed = mutableSetOf<String>()

    fun get(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }
    fun put(key: String, bmp: ImageBitmap) = synchronized(cache) {
        failed.remove(key)
        cache.put(key, bmp)
    }

    fun markFailed(key: String) = synchronized(cache) { failed.add(key) }
    fun isFailed(key: String): Boolean = synchronized(cache) { key in failed }
}

private suspend fun fetchTileBitmap(urlStr: String, cacheKey: String, diskCacheDir: File? = null): ImageBitmap? {
    SlippyTileCache.get(cacheKey)?.let { return it }
    if (SlippyTileCache.isFailed(cacheKey)) return null
    return withContext(Dispatchers.IO) {
        // Check 7-day persistent disk tile cache first (polite to OSM/Esri & works offline — Section 1.7)
        val diskFile = diskCacheDir?.let { File(it, cacheKey.replace('/', '_') + ".tile") }
        if (diskFile != null && diskFile.isFile && diskFile.length() > 100L) {
            val ageMs = System.currentTimeMillis() - diskFile.lastModified()
            if (ageMs < 7L * 24 * 3600 * 1000L) {
                val cachedBmp = runCatching { BitmapFactory.decodeFile(diskFile.absolutePath) }.getOrNull()
                if (cachedBmp != null) {
                    val img = cachedBmp.asImageBitmap()
                    SlippyTileCache.put(cacheKey, img)
                    return@withContext img
                }
            }
        }
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5_000
                readTimeout = 7_000
                setRequestProperty("User-Agent", "KrishiNestAI-Android/1.1 (+https://krishinest.ai)")
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val contentType = conn.contentType.orEmpty().lowercase()
                if (!contentType.contains("image") && contentType.isNotBlank()) {
                    SlippyTileCache.markFailed(cacheKey)
                    return@withContext null
                }
                val bytes = conn.inputStream.use { it.readBytes() }
                if (bytes.size < 100) {
                    SlippyTileCache.markFailed(cacheKey)
                    return@withContext null
                }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp != null) {
                    runCatching {
                        diskFile?.parentFile?.mkdirs()
                        diskFile?.writeBytes(bytes)
                    }
                    val img = bmp.asImageBitmap()
                    SlippyTileCache.put(cacheKey, img)
                    img
                } else {
                    SlippyTileCache.markFailed(cacheKey)
                    null
                }
            } else {
                if (code == 404 || code == 400) SlippyTileCache.markFailed(cacheKey)
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}

private fun tileUrlFor(layerTag: String, z: Int, x: Int, y: Int): String = when (layerTag) {
    "SAT" -> "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
    "LBL" -> "https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/$z/$y/$x"
    else -> "https://tile.openstreetmap.org/$z/$x/$y.png"
}

/**
 * Interactive Web-Mercator satellite / street map canvas with:
 * - Pinch-to-zoom & single-finger pan using rememberUpdatedState (zero gesture cancellation!)
 * - Parent-tile upscaling fallback so zooming never shows a blank/error screen
 * - Native zoom cap (z18 Esri, z19 OSM, supports display zoom 2..20)
 * - Satellite reference labels + Boundary + Polygon/Rect structures + Pin
 */
@Composable
fun NurserySlippyMapCanvas(
    center: MapPointData,
    zoom: Int,
    layer: MapBaseLayer,
    lowDataMode: Boolean,
    boundary: List<MapPointData>,
    draftCorners: List<MapPointData> = emptyList(),
    structures: List<MapStructureData>,
    selectedStructureId: String?,
    markerPoint: MapPointData?,
    onCenterChanged: (MapPointData) -> Unit,
    onZoomChanged: (Int, MapPointData) -> Unit,
    onLayerChanged: (MapBaseLayer) -> Unit,
    onMapTap: (MapPointData, MapStructureData?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val appCtx = LocalContext.current.applicationContext
    val diskTileDir = remember(appCtx) { File(appCtx.cacheDir, "map_tiles") }
    var tileTick by remember { mutableIntStateOf(0) }
    var activeDownloads by remember { mutableIntStateOf(0) }
    val inFlightKeys = remember { mutableSetOf<String>() }
    val tileScope = rememberCoroutineScope()

    val tileZ = zoom.coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM)
    val baseTag = if (layer == MapBaseLayer.SATELLITE) "SAT" else "OSM"
    val maxNativeZ = if (layer == MapBaseLayer.SATELLITE) 18 else 19
    val nativeZ = minOf(tileZ, maxNativeZ)

    val viewW = canvasSize.width.toFloat().coerceAtLeast(1f)
    val viewH = canvasSize.height.toFloat().coerceAtLeast(1f)

    val (cx, cy) = remember(center, tileZ) { projectWorld(center.lat, center.lng, tileZ.toDouble()) }
    val maxTileIdx = (1 shl tileZ)
    val minTx = floor((cx - viewW / 2.0) / TILE_SIZE).toInt()
    val maxTx = floor((cx + viewW / 2.0) / TILE_SIZE).toInt()
    val minTy = floor((cy - viewH / 2.0) / TILE_SIZE).toInt()
    val maxTy = floor((cy + viewH / 2.0) / TILE_SIZE).toInt()

    // Non-cancelling background tile prefetch for visible native tiles + fallback lower zoom if needed
    val shiftToNative = tileZ - nativeZ
    val nativeLimit = (1 shl nativeZ)
    LaunchedEffect(minTx, maxTx, minTy, maxTy, nativeZ, baseTag, lowDataMode, canvasSize) {
        if (lowDataMode || canvasSize.width <= 0 || canvasSize.height <= 0) return@LaunchedEffect
        val seenNative = HashSet<String>()
        for (tx in minTx..maxTx) {
            val wrappedX = ((tx % maxTileIdx) + maxTileIdx) % maxTileIdx
            val nTx = ((wrappedX shr shiftToNative) % nativeLimit + nativeLimit) % nativeLimit
            for (ty in minTy..maxTy) {
                if (ty < 0 || ty >= maxTileIdx) continue
                val nTy = (ty shr shiftToNative).coerceIn(0, nativeLimit - 1)
                val key = "$baseTag/$nativeZ/$nTx/$nTy"
                if (!seenNative.add(key)) continue
                if (SlippyTileCache.get(key) == null && !SlippyTileCache.isFailed(key) && inFlightKeys.add(key)) {
                    tileScope.launch {
                        activeDownloads++
                        try {
                            val bmp = fetchTileBitmap(tileUrlFor(baseTag, nativeZ, nTx, nTy), key, diskTileDir)
                            if (bmp != null) {
                                tileTick++
                            } else if (nativeZ > 15) {
                                // Also fetch z16 fallback so rural India areas without z18 tiles still show crisp imagery
                                val fbZ = (nativeZ - 2).coerceAtLeast(MIN_MAP_ZOOM)
                                val fbShift = nativeZ - fbZ
                                val fbX = nTx shr fbShift
                                val fbY = nTy shr fbShift
                                val fbKey = "$baseTag/$fbZ/$fbX/$fbY"
                                if (SlippyTileCache.get(fbKey) == null && inFlightKeys.add(fbKey)) {
                                    try {
                                        if (fetchTileBitmap(tileUrlFor(baseTag, fbZ, fbX, fbY), fbKey, diskTileDir) != null) tileTick++
                                    } finally {
                                        inFlightKeys.remove(fbKey)
                                    }
                                }
                            }
                        } finally {
                            inFlightKeys.remove(key)
                            activeDownloads = (activeDownloads - 1).coerceAtLeast(0)
                        }
                    }
                }
                // Reference labels for satellite mode
                if (baseTag == "SAT" && nativeZ >= 10) {
                    val lblKey = "LBL/$nativeZ/$nTx/$nTy"
                    if (SlippyTileCache.get(lblKey) == null && !SlippyTileCache.isFailed(lblKey) && inFlightKeys.add(lblKey)) {
                        tileScope.launch {
                            try {
                                if (fetchTileBitmap(tileUrlFor("LBL", nativeZ, nTx, nTy), lblKey, diskTileDir) != null) tileTick++
                            } finally {
                                inFlightKeys.remove(lblKey)
                            }
                        }
                    }
                }
            }
        }
    }

    val curCenter by rememberUpdatedState(center)
    val curZoom by rememberUpdatedState(tileZ)
    val curStructures by rememberUpdatedState(structures)
    val curOnCenterChanged by rememberUpdatedState(onCenterChanged)
    val curOnZoomChanged by rememberUpdatedState(onZoomChanged)
    val curOnMapTap by rememberUpdatedState(onMapTap)

    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            textSize = 30f
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0F2419)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val startPos = firstDown.position
                        var moved = false
                        var pinchAccum = 1f
                        var wasMultiTouch = false
                        val touchSlop = viewConfiguration.touchSlop

                        while (true) {
                            val event = awaitPointerEvent()
                            val activeChanges = event.changes.filter { it.pressed }
                            if (activeChanges.isEmpty()) break

                            if (activeChanges.size >= 2) {
                                wasMultiTouch = true
                                moved = true
                                val zoomFactor = event.calculateZoom()
                                pinchAccum *= zoomFactor
                                val centroid = event.calculateCentroid(useCurrent = true)
                                event.changes.forEach { it.consume() }
                                if (pinchAccum >= 1.32f || pinchAccum <= 1f / 1.32f) {
                                    val delta = if (pinchAccum > 1f) 1 else -1
                                    val targetZ = (curZoom + delta).coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM)
                                    if (targetZ != curZoom) {
                                        val dx = centroid.x - size.width / 2f
                                        val dy = centroid.y - size.height / 2f
                                        val nextC = zoomAroundPoint(curCenter, curZoom, targetZ, dx, dy)
                                        curOnZoomChanged(targetZ, nextC)
                                    }
                                    pinchAccum = 1f
                                }
                            } else if (!wasMultiTouch) {
                                val change = activeChanges.first()
                                if (change.positionChanged()) {
                                    val delta = change.position - change.previousPosition
                                    if (!moved && hypot(
                                            (change.position.x - startPos.x).toDouble(),
                                            (change.position.y - startPos.y).toDouble(),
                                        ) > touchSlop
                                    ) {
                                        moved = true
                                    }
                                    if (moved) {
                                        change.consume()
                                        val (wcx, wcy) = projectWorld(curCenter.lat, curCenter.lng, curZoom.toDouble())
                                        val nextCenter = unprojectWorld(wcx - delta.x, wcy - delta.y, curZoom.toDouble())
                                        curOnCenterChanged(nextCenter)
                                    }
                                }
                            }
                        }

                        if (!moved && !wasMultiTouch) {
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val tappedPoint = screenToLatLng(startPos.x, startPos.y, curCenter, curZoom, w, h)
                            val hit = curStructures.lastOrNull { st ->
                                val stScreen = latLngToScreen(MapPointData(st.lat, st.lng), curCenter, curZoom, w, h)
                                val wPx = metersToPixels(st.width, st.lat, curZoom).coerceAtLeast(36f)
                                val hPx = metersToPixels(st.height, st.lat, curZoom).coerceAtLeast(36f)
                                abs(startPos.x - stScreen.x) <= wPx / 2f + 10f &&
                                    abs(startPos.y - stScreen.y) <= hPx / 2f + 10f
                            }
                            curOnMapTap(tappedPoint, hit)
                        }
                    }
                },
        ) {
            val unusedTick = tileTick
            val w = size.width
            val h = size.height

            if (!lowDataMode) {
                val topLeftWorldX = cx - w / 2.0
                val topLeftWorldY = cy - h / 2.0

                // Subtle grid backdrop behind tiles while streaming
                val bgStep = 64f
                var gx = 0f
                while (gx < w) {
                    drawLine(Color.White.copy(alpha = 0.05f), Offset(gx, 0f), Offset(gx, h), 1f)
                    gx += bgStep
                }
                var gy = 0f
                while (gy < h) {
                    drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, gy), Offset(w, gy), 1f)
                    gy += bgStep
                }

                for (tx in minTx..maxTx) {
                    val wrappedX = ((tx % maxTileIdx) + maxTileIdx) % maxTileIdx
                    for (ty in minTy..maxTy) {
                        if (ty < 0 || ty >= maxTileIdx) continue
                        val dstX = (tx * TILE_SIZE - topLeftWorldX).roundToInt()
                        val dstY = (ty * TILE_SIZE - topLeftWorldY).roundToInt()
                        val dstSize = IntSize(TILE_SIZE.roundToInt() + 1, TILE_SIZE.roundToInt() + 1)

                        // Look up native tile first, else upscale from parent zoom (dz = 1..5) so zoom NEVER blanks out
                        var drawn = false
                        val startZ = nativeZ
                        for (dz in 0..5) {
                            val candZ = startZ - dz
                            if (candZ < MIN_MAP_ZOOM) break
                            val scaleShift = tileZ - candZ
                            val candLimit = 1 shl candZ
                            val candX = ((wrappedX shr scaleShift) % candLimit + candLimit) % candLimit
                            val candY = (ty shr scaleShift).coerceIn(0, candLimit - 1)
                            val key = "$baseTag/$candZ/$candX/$candY"
                            val bmp = SlippyTileCache.get(key)
                            if (bmp != null) {
                                if (scaleShift == 0) {
                                    drawImage(image = bmp, dstOffset = IntOffset(dstX, dstY), dstSize = dstSize)
                                } else {
                                    val subGrid = 1 shl scaleShift
                                    val subX = wrappedX and (subGrid - 1)
                                    val subY = ty and (subGrid - 1)
                                    val srcW = (bmp.width / subGrid).coerceAtLeast(1)
                                    val srcH = (bmp.height / subGrid).coerceAtLeast(1)
                                    drawImage(
                                        image = bmp,
                                        srcOffset = IntOffset(subX * srcW, subY * srcH),
                                        srcSize = IntSize(srcW, srcH),
                                        dstOffset = IntOffset(dstX, dstY),
                                        dstSize = dstSize,
                                    )
                                }
                                drawn = true
                                break
                            }
                        }

                        // Overlay satellite reference labels if cached
                        if (drawn && baseTag == "SAT") {
                            val nLimit = 1 shl nativeZ
                            val nX = ((wrappedX shr shiftToNative) % nLimit + nLimit) % nLimit
                            val nY = (ty shr shiftToNative).coerceIn(0, nLimit - 1)
                            val lblBmp = SlippyTileCache.get("LBL/$nativeZ/$nX/$nY")
                            if (lblBmp != null) {
                                if (shiftToNative == 0) {
                                    drawImage(image = lblBmp, dstOffset = IntOffset(dstX, dstY), dstSize = dstSize)
                                } else {
                                    val subGrid = 1 shl shiftToNative
                                    val subX = wrappedX and (subGrid - 1)
                                    val subY = ty and (subGrid - 1)
                                    val srcW = (lblBmp.width / subGrid).coerceAtLeast(1)
                                    val srcH = (lblBmp.height / subGrid).coerceAtLeast(1)
                                    drawImage(
                                        image = lblBmp,
                                        srcOffset = IntOffset(subX * srcW, subY * srcH),
                                        srcSize = IntSize(srcW, srcH),
                                        dstOffset = IntOffset(dstX, dstY),
                                        dstSize = dstSize,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val step = 48f
                var gx = 0f
                while (gx < w) {
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(gx, 0f), Offset(gx, h), 1f)
                    gx += step
                }
                var gy = 0f
                while (gy < h) {
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, gy), Offset(w, gy), 1f)
                    gy += step
                }
            }

            // Boundary polygon
            if (boundary.isNotEmpty()) {
                val pts = boundary.map { latLngToScreen(it, center, tileZ, w, h) }
                if (pts.size >= 3) {
                    val path = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                        close()
                    }
                    drawPath(path, Color(0xFF4ADE80).copy(alpha = 0.22f))
                    drawPath(path, Color(0xFFA3FF9D), style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                } else if (pts.size == 2) {
                    drawLine(Color(0xFFA3FF9D), pts[0], pts[1], strokeWidth = 4f)
                }
                pts.forEachIndexed { idx, pt ->
                    drawCircle(Color.White, radius = 9f, center = pt)
                    drawCircle(if (idx == 0) Sun else Color(0xFF16A34A), radius = 6f, center = pt)
                }
            }

            // Draft corners for "Draw Space" polygon tool
            if (draftCorners.isNotEmpty()) {
                val dPts = draftCorners.map { latLngToScreen(it, center, tileZ, w, h) }
                if (dPts.size >= 2) {
                    val dPath = Path().apply {
                        moveTo(dPts.first().x, dPts.first().y)
                        dPts.drop(1).forEach { lineTo(it.x, it.y) }
                        if (dPts.size >= 3) close()
                    }
                    if (dPts.size >= 3) drawPath(dPath, Color(0xFFFACC15).copy(alpha = 0.22f))
                    drawPath(dPath, Color(0xFFFACC15), style = Stroke(width = 4f, cap = StrokeCap.Round))
                }
                dPts.forEachIndexed { idx, pt ->
                    drawCircle(Color(0xFFFACC15), radius = 10f, center = pt)
                    drawCircle(Color(0xFF14532D), radius = 4f, center = pt)
                    drawContext.canvas.nativeCanvas.drawText("${idx + 1}", pt.x + 12f, pt.y - 10f, labelPaint)
                }
            }

            // Placed nursery structures
            structures.forEach { st ->
                val isSelected = st.id == selectedStructureId
                val baseColor = structureColor(st.kind)
                if (st.corners.size >= 3) {
                    val cPts = st.corners.map { latLngToScreen(it, center, tileZ, w, h) }
                    val cPath = Path().apply {
                        moveTo(cPts.first().x, cPts.first().y)
                        cPts.drop(1).forEach { lineTo(it.x, it.y) }
                        close()
                    }
                    drawPath(cPath, baseColor.copy(alpha = if (isSelected) 0.58f else 0.40f))
                    drawPath(
                        cPath,
                        if (isSelected) Color(0xFFFDE047) else Color.White,
                        style = Stroke(width = if (isSelected) 5f else 3f),
                    )
                    val cxLabel = cPts.map { it.x }.average().toFloat()
                    val cyLabel = cPts.map { it.y }.average().toFloat()
                    drawContext.canvas.nativeCanvas.drawText(st.name, cxLabel, cyLabel + 8f, labelPaint)
                } else {
                    val sc = latLngToScreen(MapPointData(st.lat, st.lng), center, tileZ, w, h)
                    val wPx = metersToPixels(st.width, st.lat, tileZ).coerceAtLeast(32f)
                    val hPx = metersToPixels(st.height, st.lat, tileZ).coerceAtLeast(24f)
                    rotate(degrees = st.rotation.toFloat(), pivot = sc) {
                        drawRect(
                            color = baseColor.copy(alpha = if (isSelected) 0.62f else 0.42f),
                            topLeft = Offset(sc.x - wPx / 2f, sc.y - hPx / 2f),
                            size = Size(wPx, hPx),
                        )
                        drawRect(
                            color = if (isSelected) Color(0xFFFDE047) else Color.White,
                            topLeft = Offset(sc.x - wPx / 2f, sc.y - hPx / 2f),
                            size = Size(wPx, hPx),
                            style = Stroke(width = if (isSelected) 5f else 3f),
                        )
                    }
                    drawContext.canvas.nativeCanvas.drawText(st.name, sc.x, sc.y + 8f, labelPaint)
                }
            }

            // Nursery center / search location pin
            markerPoint?.let { pin ->
                val sc = latLngToScreen(pin, center, tileZ, w, h)
                drawCircle(Color.White, radius = 15f, center = sc)
                drawCircle(EmeraldPrimary, radius = 10f, center = sc)
                drawCircle(Color.White, radius = 4f, center = sc)
            }
        }

        // Layer switch pill (top-left)
        Surface(
            color = Color.Black.copy(alpha = 0.72f),
            shape = RoundedCornerShape(99.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
            ) {
                MapBaseLayer.entries.forEach { bLayer ->
                    val active = layer == bLayer
                    Surface(
                        color = if (active) EmeraldPrimary else Color.Transparent,
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable { onLayerChanged(bLayer) },
                    ) {
                        Text(
                            text = bLayer.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // Tile loading / zoom status badge (top-right)
        Surface(
            color = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(99.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (activeDownloads > 0 && !lowDataMode) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 1.8.dp, modifier = Modifier.size(12.dp))
                }
                Text(
                    text = if (lowDataMode) "Low-data z$tileZ" else "Zoom $tileZ",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
            }
        }

        // Zoom +/- buttons (bottom-right)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(color = Color.Black.copy(alpha = 0.78f), shape = CircleShape) {
                IconButton(
                    enabled = tileZ < MAX_MAP_ZOOM,
                    onClick = { onZoomChanged((tileZ + 1).coerceAtMost(MAX_MAP_ZOOM), center) },
                    modifier = Modifier.size(42.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = if (tileZ < MAX_MAP_ZOOM) Color.White else Color.Gray)
                }
            }
            Surface(color = Color.Black.copy(alpha = 0.78f), shape = CircleShape) {
                IconButton(
                    enabled = tileZ > MIN_MAP_ZOOM,
                    onClick = { onZoomChanged((tileZ - 1).coerceAtLeast(MIN_MAP_ZOOM), center) },
                    modifier = Modifier.size(42.dp),
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = if (tileZ > MIN_MAP_ZOOM) Color.White else Color.Gray)
                }
            }
        }

        // Coordinates & Attribution badge (bottom-left)
        Surface(
            color = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
        ) {
            Text(
                text = "${"%.4f".format(center.lat)}, ${"%.4f".format(center.lng)} · ${if (layer == MapBaseLayer.SATELLITE) "Tiles © Esri · Labels © Esri/OSM" else "© OpenStreetMap contributors"} · Search © Photon",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Reusable Place Search (Photon) bar used by both Profile > Set on Map and Digital Twin Map.
 */
@Composable
fun PhotonPlaceSearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: suspend (String) -> ApiResult<List<PlaceSearchResult>>,
    onSelectPlace: (PlaceSearchResult) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var searchError by remember { mutableStateOf<String?>(null) }

    fun runSearch() {
        val clean = query.trim()
        if (clean.length < 2) {
            searchError = "Type at least 2 characters (village, town or district)."
            return
        }
        scope.launch {
            searching = true
            searchError = null
            when (val res = onSearch(clean)) {
                is ApiResult.Success -> {
                    results = res.data
                    if (res.data.isEmpty()) searchError = "No matching places found for \"$clean\"."
                }
                is ApiResult.Error -> searchError = res.message
            }
            searching = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppTextField(
                value = query,
                onValueChange = { onQueryChange(it); searchError = null },
                label = "Search village, town or landmark…",
                imeAction = ImeAction.Search,
                onDone = { runSearch() },
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { runSearch() },
                enabled = !searching && query.trim().length >= 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(52.dp),
            ) {
                if (searching) {
                    CircularProgressIndicator(color = colors.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Icon(Icons.Filled.Search, contentDescription = "Search places")
                }
            }
        }
        searchError?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error)
        }
        if (results.isNotEmpty()) {
            Surface(
                color = colors.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(4.dp)) {
                    results.take(6).forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    results = emptyList()
                                    onSelectPlace(item)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                                Text(item.label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2)
                            }
                        }
                        if (idx < results.take(6).lastIndex) {
                            HorizontalDivider(color = colors.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen Place Search & Satellite Pin Picker dialog for Profile > Edit Nursery Details.
 */
@Composable
fun PlaceSearchAndMapDialog(
    initialLat: Double?,
    initialLng: Double?,
    initialQuery: String,
    lowDataMode: Boolean,
    onSearchPlaces: suspend (String) -> ApiResult<List<PlaceSearchResult>>,
    onConfirm: (lat: Double, lng: Double, matchedPlace: PlaceSearchResult?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf(initialQuery) }
    var center by remember {
        mutableStateOf(
            if (initialLat != null && initialLng != null) MapPointData(initialLat, initialLng)
            else MapPointData(17.385, 78.4867),
        )
    }
    var pickedPin by remember {
        mutableStateOf(
            if (initialLat != null && initialLng != null) MapPointData(initialLat, initialLng)
            else MapPointData(17.385, 78.4867),
        )
    }
    var matchedPlace by remember { mutableStateOf<PlaceSearchResult?>(null) }
    var zoom by remember { mutableIntStateOf(if (initialLat != null) 16 else 12) }
    var layer by remember { mutableStateOf(MapBaseLayer.SATELLITE) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            Surface(color = EmeraldPrimary, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Pick Nursery Location", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        Text("Search town/village or pinch & tap Satellite map", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PhotonPlaceSearchBox(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onSearch = onSearchPlaces,
                    onSelectPlace = { place ->
                        matchedPlace = place
                        val pt = MapPointData(place.latitude, place.longitude)
                        center = pt
                        pickedPin = pt
                        zoom = 16
                    },
                )

                NurserySlippyMapCanvas(
                    center = center,
                    zoom = zoom,
                    layer = layer,
                    lowDataMode = lowDataMode,
                    boundary = emptyList(),
                    structures = emptyList(),
                    selectedStructureId = null,
                    markerPoint = pickedPin,
                    onCenterChanged = { center = it },
                    onZoomChanged = { nextZ, nextCenter -> zoom = nextZ; center = nextCenter },
                    onLayerChanged = { layer = it },
                    onMapTap = { pt, _ ->
                        pickedPin = pt
                        matchedPlace = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )

                Surface(
                    color = colors.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = matchedPlace?.label ?: "Pinned coordinate (tap anywhere on map to adjust)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.onPrimaryContainer,
                                maxLines = 2,
                            )
                            Text(
                                text = "Lat: ${"%.6f".format(pickedPin.lat)} · Lng: ${"%.6f".format(pickedPin.lng)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                        TextButton(onClick = { center = pickedPin }) {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Center")
                        }
                    }
                }
            }

            Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Button(
                        onClick = { onConfirm(pickedPin.lat, pickedPin.lng, matchedPlace) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Use This Nursery Location", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Isometric greenhouse schematic Canvas matching Frontend `polyhouse-map.jsx` (`Greenhouse`).
 */
@Composable
private fun GreenhouseVectorSchematic(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val strokeColor = if (selected) Color(0xFF16623B) else Color(0xFF779785)
    Canvas(modifier = modifier) {
        val sx = size.width / 280f
        val sy = size.height / 170f
        fun pt(x: Float, y: Float) = Offset(x * sx, y * sy)
        fun poly(vararg coords: Pair<Float, Float>, fill: Color? = null, outline: Color? = strokeColor, width: Float = 2f) {
            val path = Path().apply {
                moveTo(pt(coords[0].first, coords[0].second).x, pt(coords[0].first, coords[0].second).y)
                coords.drop(1).forEach { (x, y) -> val p = pt(x, y); lineTo(p.x, p.y) }
                close()
            }
            if (fill != null) drawPath(path, fill)
            if (outline != null) drawPath(path, outline, style = Stroke(width = width, join = StrokeJoin.Round))
        }
        // Floor pad & walls
        poly(24f to 112f, 143f to 143f, 255f to 100f, 136f to 69f, fill = Color(0xFFE3F0E5))
        poly(24f to 112f, 24f to 75f, 80f to 38f, 136f to 50f, 136f to 69f, fill = Color(0xFFD7EBDC).copy(alpha = 0.72f))
        poly(136f to 69f, 136f to 50f, 192f to 14f, 255f to 63f, 255f to 100f, fill = Color(0xFFC8E1CE).copy(alpha = 0.50f))
        poly(24f to 75f, 80f to 38f, 192f to 14f, 136f to 50f, fill = Color(0xFFEAF6EB).copy(alpha = 0.85f))
        // Interior beds & ribs
        listOf(39f to 109f to (143f to 136f), 53f to 103f to (157f to 130f), 67f to 97f to (171f to 124f), 81f to 91f to (185f to 118f)).forEach { (a, b) ->
            drawLine(Color(0xFF82AE8C), pt(a.first, a.second), pt(b.first, b.second), strokeWidth = 3f)
        }
        for (t in listOf(0.2f, 0.4f, 0.6f, 0.8f)) {
            drawLine(strokeColor.copy(alpha = 0.65f), pt(24 + 112 * t, 75 - 25 * t), pt(80 + 112 * t, 38 - 24 * t), strokeWidth = 1.5f)
            drawLine(strokeColor.copy(alpha = 0.65f), pt(80 + 112 * t, 38 - 24 * t), pt(136 + 119 * t, 50 + 13 * t), strokeWidth = 1.5f)
            drawLine(strokeColor.copy(alpha = 0.65f), pt(24 + 112 * t, 75 + 28 * t), pt(24 + 112 * t, 112 + 31 * t), strokeWidth = 1.5f)
        }
    }
}

/**
 * Full-screen Digital Twin & Interactive Map Planner matching Frontend
 * `digital-twin/page.jsx`, `nursery-map.jsx`, `polyhouse-map.jsx`, and `polyhouse-3d.jsx`.
 */
@Composable
fun DigitalTwinFullScreenDialog(
    state: NurseryHomeState,
    lowDataMode: Boolean,
    onLoadLayout: suspend () -> ApiResult<NurseryLayoutData>,
    onSaveLayout: suspend (NurseryLayoutData) -> ApiResult<NurseryLayoutData>,
    onSearchPlaces: suspend (String) -> ApiResult<List<PlaceSearchResult>>,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val sheds = remember(state.sheds) { state.sheds.filter { !it.isSample } }
    val activeBatches = remember(state.batches) { state.batches.filter { !it.isSample && it.status == "active" } }
    val allBatches = remember(state.batches) { state.batches.filter { !it.isSample } }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Map & Twin, 1 = Space Cards, 2 = 3D & Inside
    var showSearchBar by remember { mutableStateOf(false) }
    var loadingLayout by remember { mutableStateOf(true) }
    var savingLayout by remember { mutableStateOf(false) }
    var dirty by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var errorBanner by remember { mutableStateOf<String?>(null) }

    val fallbackCenter = remember(state.latitude, state.longitude) {
        if (state.latitude != null && state.longitude != null) MapPointData(state.latitude, state.longitude)
        else MapPointData(17.385, 78.4867)
    }
    var center by remember { mutableStateOf(fallbackCenter) }
    var zoom by remember { mutableIntStateOf(17) }
    var layer by remember { mutableStateOf(MapBaseLayer.SATELLITE) }
    var mode by remember { mutableStateOf(MapInteractionMode.VIEW) }
    val boundary = remember { mutableStateListOf<MapPointData>() }
    val draftCorners = remember { mutableStateListOf<MapPointData>() }
    val structures = remember { mutableStateListOf<MapStructureData>() }
    var selectedStructureId by remember { mutableStateOf<String?>(null) }
    var drawShedId by remember(sheds) { mutableStateOf(sheds.firstOrNull()?.id.orEmpty()) }
    var placeKind by remember { mutableStateOf("water_tank") }
    var searchQuery by remember { mutableStateOf("") }
    var latInput by remember { mutableStateOf("") }
    var lngInput by remember { mutableStateOf("") }

    var selectedShedId by remember(sheds) { mutableStateOf(sheds.firstOrNull()?.id.orEmpty()) }
    var inspectedBatchId by remember { mutableStateOf("") }
    var trayPage by remember { mutableIntStateOf(0) }
    var selectedTrayNumber by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        loadingLayout = true
        when (val res = onLoadLayout()) {
            is ApiResult.Success -> {
                val layout = res.data
                val chosenCenter = if (state.latitude != null && state.longitude != null &&
                    abs(layout.center.lat - 17.385) < 0.0005 && abs(layout.center.lng - 78.4867) < 0.0005 &&
                    layout.boundary.isEmpty() && layout.structures.isEmpty()
                ) {
                    MapPointData(state.latitude, state.longitude)
                } else {
                    layout.center
                }
                center = chosenCenter
                latInput = "%.5f".format(chosenCenter.lat)
                lngInput = "%.5f".format(chosenCenter.lng)
                zoom = layout.zoom.coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM)
                boundary.clear()
                boundary.addAll(layout.boundary)
                structures.clear()
                structures.addAll(layout.structures)
                selectedStructureId = structures.firstOrNull()?.id
                dirty = false
                errorBanner = null
            }
            is ApiResult.Error -> {
                latInput = "%.5f".format(center.lat)
                lngInput = "%.5f".format(center.lng)
                errorBanner = res.message
            }
        }
        loadingLayout = false
    }

    val selectedStructure = structures.firstOrNull { it.id == selectedStructureId }
    val boundaryAreaSqM = computeBoundaryAreaSqMeters(boundary)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            // ── Emerald Top Header + Clean Segmented Switcher ──
            Surface(color = EmeraldPrimary, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(bottom = 10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Digital Twin",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${sheds.size} spaces · ${structures.size} placed · ${if (dirty) "Unsaved" else "Synced"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                            )
                        }
                        if (selectedTab == 0) {
                            IconButton(onClick = { showSearchBar = !showSearchBar }) {
                                Icon(
                                    imageVector = if (showSearchBar) Icons.Filled.Close else Icons.Filled.Search,
                                    contentDescription = "Search place",
                                    tint = Color.White,
                                )
                            }
                        }
                        Surface(
                            color = if (dirty) Sun else EmeraldDeep,
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .clickable(enabled = !savingLayout && !loadingLayout && state.isOnline) {
                                    if (mode == MapInteractionMode.DRAW_POLYHOUSE) {
                                        errorBanner = "Finish or cancel your polyhouse corners before saving."
                                        return@clickable
                                    }
                                    scope.launch {
                                        savingLayout = true
                                        statusBanner = null
                                        errorBanner = null
                                        val payload = NurseryLayoutData(
                                            center = center,
                                            zoom = zoom,
                                            boundary = boundary.toList(),
                                            structures = structures.toList(),
                                        )
                                        when (val res = onSaveLayout(payload)) {
                                            is ApiResult.Success -> {
                                                dirty = false
                                                statusBanner = "Digital twin map saved!"
                                            }
                                            is ApiResult.Error -> errorBanner = res.message
                                        }
                                        savingLayout = false
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (savingLayout) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                } else {
                                    Icon(
                                        imageVector = if (dirty) Icons.Filled.Save else Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if (dirty) Color(0xFF0A2A1A) else Color.White,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = if (savingLayout) "Saving" else if (dirty) "Save" else "Saved",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (dirty) Color(0xFF0A2A1A) else Color.White,
                                )
                            }
                        }
                    }

                    // Pill segmented tabs inside emerald header
                    Surface(
                        color = EmeraldDeep.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                    ) {
                        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Map & Twin", "Space Cards", "3D & Inside").forEachIndexed { idx, title ->
                                val active = selectedTab == idx
                                Surface(
                                    color = if (active) Color.White else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedTab = idx },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (active) EmeraldPrimary else Color.White.copy(alpha = 0.9f),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            statusBanner?.let {
                Surface(color = colors.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer, modifier = Modifier.weight(1f))
                        TextButton(onClick = { statusBanner = null }) { Text("OK") }
                    }
                }
            }
            errorBanner?.let {
                Surface(color = colors.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.weight(1f))
                        TextButton(onClick = { errorBanner = null }) { Text("Dismiss") }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    // ── TAB 0: Interactive Satellite/Street Map & Twin (Map NEVER wrapped in verticalScroll!) ──
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        if (showSearchBar) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.surface)
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PhotonPlaceSearchBox(
                                    query = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    onSearch = onSearchPlaces,
                                    onSelectPlace = { place ->
                                        val nextPt = MapPointData(place.latitude, place.longitude)
                                        center = nextPt
                                        latInput = "%.5f".format(nextPt.lat)
                                        lngInput = "%.5f".format(nextPt.lng)
                                        zoom = 18
                                        dirty = true
                                        showSearchBar = false
                                        statusBanner = "Centered on ${place.name}"
                                    },
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppTextField(
                                        value = latInput,
                                        onValueChange = { latInput = it },
                                        label = "Lat",
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1f),
                                    )
                                    AppTextField(
                                        value = lngInput,
                                        onValueChange = { lngInput = it },
                                        label = "Lng",
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Button(
                                        onClick = {
                                            val a = latInput.trim().toDoubleOrNull()
                                            val b = lngInput.trim().toDoubleOrNull()
                                            if (a == null || b == null || abs(a) > 85 || abs(b) > 180) {
                                                errorBanner = "Enter valid latitude (-85..85) and longitude (-180..180)."
                                            } else {
                                                center = MapPointData(a, b)
                                                dirty = true
                                                showSearchBar = false
                                            }
                                        },
                                        modifier = Modifier.height(50.dp),
                                    ) { Text("Go") }
                                }
                            }
                        }

                        // Fixed interactive Map viewport (zero gesture steal!)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .height(330.dp),
                        ) {
                            if (loadingLayout) {
                                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(Color(0xFF0F2419)), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = Color.White)
                                }
                            } else {
                                NurserySlippyMapCanvas(
                                    center = center,
                                    zoom = zoom,
                                    layer = layer,
                                    lowDataMode = lowDataMode,
                                    boundary = boundary,
                                    draftCorners = draftCorners,
                                    structures = structures,
                                    selectedStructureId = selectedStructureId,
                                    markerPoint = state.latitude?.let { lat -> state.longitude?.let { lng -> MapPointData(lat, lng) } },
                                    onCenterChanged = {
                                        center = it
                                        latInput = "%.5f".format(it.lat)
                                        lngInput = "%.5f".format(it.lng)
                                        dirty = true
                                    },
                                    onZoomChanged = { nextZ, nextCenter ->
                                        zoom = nextZ
                                        center = nextCenter
                                        latInput = "%.5f".format(nextCenter.lat)
                                        lngInput = "%.5f".format(nextCenter.lng)
                                        dirty = true
                                    },
                                    onLayerChanged = { layer = it },
                                    onMapTap = { pt, hitStructure ->
                                        when (mode) {
                                            MapInteractionMode.VIEW -> {
                                                selectedStructureId = hitStructure?.id
                                                if (hitStructure?.shedId != null) {
                                                    selectedShedId = hitStructure.shedId
                                                }
                                            }
                                            MapInteractionMode.BOUNDARY -> {
                                                boundary.add(pt)
                                                dirty = true
                                            }
                                            MapInteractionMode.DRAW_POLYHOUSE -> {
                                                draftCorners.add(pt)
                                            }
                                            MapInteractionMode.PLACE_STRUCTURE -> {
                                                val spec = STRUCTURE_KIND_SPECS.firstOrNull { it.id == placeKind } ?: STRUCTURE_KIND_SPECS.first()
                                                val nextNum = structures.count { it.kind == spec.id } + 1
                                                val newItem = MapStructureData(
                                                    id = "st_${UUID.randomUUID().toString().take(8)}",
                                                    name = "${spec.label} $nextNum",
                                                    kind = spec.id,
                                                    shedId = null,
                                                    lat = pt.lat,
                                                    lng = pt.lng,
                                                    width = spec.defaultW,
                                                    height = spec.defaultH,
                                                    rotation = 0.0,
                                                )
                                                structures.add(newItem)
                                                selectedStructureId = newItem.id
                                                mode = MapInteractionMode.VIEW
                                                dirty = true
                                            }
                                            MapInteractionMode.MOVE_STRUCTURE -> {
                                                val selId = selectedStructureId
                                                val idx = structures.indexOfFirst { it.id == selId }
                                                if (idx >= 0) {
                                                    val old = structures[idx]
                                                    val shiftedCorners = old.corners.map { c ->
                                                        MapPointData(c.lat + pt.lat - old.lat, c.lng + pt.lng - old.lng)
                                                    }
                                                    structures[idx] = old.copy(lat = pt.lat, lng = pt.lng, corners = shiftedCorners)
                                                    mode = MapInteractionMode.VIEW
                                                    dirty = true
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        // Scrollable Map Tools Drawer below the map
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Mode bar
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MapInteractionMode.entries.forEach { m ->
                                    val enabled = m != MapInteractionMode.MOVE_STRUCTURE || selectedStructure != null
                                    FilterChip(
                                        selected = mode == m,
                                        enabled = enabled,
                                        onClick = {
                                            mode = m
                                            if (m != MapInteractionMode.DRAW_POLYHOUSE) draftCorners.clear()
                                        },
                                        label = { Text(m.label) },
                                    )
                                }
                            }

                            // Active tool instructions / controls
                            when (mode) {
                                MapInteractionMode.VIEW -> {
                                    Text(
                                        text = "Pinch to zoom, drag to pan, or tap any placed structure on the map to edit or view inside.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                                MapInteractionMode.BOUNDARY -> {
                                    Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text("Tap corners on the map (${boundary.size} pts)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                                                Text(
                                                    text = if (boundaryAreaSqM > 1) "Area: ${boundaryAreaSqM.roundToInt()} m² (${"%.2f".format(boundaryAreaSqM / 4046.86)} acres)" else "Add 3+ corners for area",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                            TextButton(onClick = { if (boundary.isNotEmpty()) { boundary.removeAt(boundary.lastIndex); dirty = true } }) {
                                                Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(16.dp))
                                                Text(" Undo")
                                            }
                                            TextButton(onClick = { boundary.clear(); dirty = true }) {
                                                Text("Clear", color = ErrorLight)
                                            }
                                        }
                                    }
                                }
                                MapInteractionMode.DRAW_POLYHOUSE -> {
                                    Surface(
                                        color = colors.primaryContainer,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Mark a growing space outline (${draftCorners.size} corners)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                            if (sheds.isNotEmpty()) {
                                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    sheds.forEach { s ->
                                                        FilterChip(
                                                            selected = drawShedId == s.id,
                                                            onClick = { drawShedId = s.id },
                                                            label = { Text(s.name) },
                                                        )
                                                    }
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    enabled = draftCorners.isNotEmpty(),
                                                    onClick = { if (draftCorners.isNotEmpty()) draftCorners.removeAt(draftCorners.lastIndex) },
                                                ) { Text("Undo") }
                                                Button(
                                                    enabled = draftCorners.size >= 3 && computeBoundaryAreaSqMeters(draftCorners) >= 0.01,
                                                    onClick = {
                                                        val pts = draftCorners.toList()
                                                        val avgLat = pts.map { it.lat }.average()
                                                        val avgLng = pts.map { it.lng }.average()
                                                        val linked = sheds.firstOrNull { it.id == drawShedId }
                                                        val existingIdx = if (linked != null) structures.indexOfFirst { it.shedId == linked.id } else -1
                                                        val newId = if (existingIdx >= 0) structures[existingIdx].id else "st_${UUID.randomUUID().toString().take(8)}"
                                                        val stObj = MapStructureData(
                                                            id = newId,
                                                            name = linked?.name ?: "Polyhouse ${structures.size + 1}",
                                                            kind = linked?.structureType ?: "polyhouse",
                                                            shedId = linked?.id,
                                                            lat = avgLat,
                                                            lng = avgLng,
                                                            width = 20.0,
                                                            height = 10.0,
                                                            rotation = 0.0,
                                                            corners = pts,
                                                        )
                                                        if (existingIdx >= 0) structures[existingIdx] = stObj else structures.add(stObj)
                                                        selectedStructureId = stObj.id
                                                        draftCorners.clear()
                                                        mode = MapInteractionMode.VIEW
                                                        dirty = true
                                                        statusBanner = "${stObj.name} outline placed on map!"
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                ) { Text("Finish Space") }
                                            }
                                        }
                                    }
                                }
                                MapInteractionMode.PLACE_STRUCTURE -> {
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        STRUCTURE_KIND_SPECS.forEach { spec ->
                                            FilterChip(
                                                selected = placeKind == spec.id,
                                                onClick = { placeKind = spec.id },
                                                label = { Text(spec.label) },
                                            )
                                        }
                                    }
                                }
                                MapInteractionMode.MOVE_STRUCTURE -> {
                                    Text(
                                        text = "Tap the new spot on the map to relocate \"${selectedStructure?.name.orEmpty()}\".",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.primary,
                                    )
                                }
                            }

                            // Selected structure inspector
                            selectedStructure?.let { st ->
                                val idx = structures.indexOfFirst { it.id == st.id }
                                Surface(
                                    color = colors.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text("Selected: ${st.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Row {
                                                if (st.shedId != null) {
                                                    TextButton(onClick = { selectedShedId = st.shedId; selectedTab = 2 }) {
                                                        Text("Open 3D")
                                                    }
                                                }
                                                TextButton(onClick = { mode = MapInteractionMode.MOVE_STRUCTURE }) { Text("Move") }
                                                IconButton(onClick = {
                                                    if (idx >= 0) structures.removeAt(idx)
                                                    selectedStructureId = structures.firstOrNull()?.id
                                                    dirty = true
                                                }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorLight)
                                                }
                                            }
                                        }
                                        AppTextField(
                                            value = st.name,
                                            onValueChange = { nextName -> if (idx >= 0) { structures[idx] = st.copy(name = nextName); dirty = true } },
                                            label = "Structure label",
                                        )
                                        if (st.corners.size < 3) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                AppTextField(
                                                    value = st.width.toInt().toString(),
                                                    onValueChange = { txt ->
                                                        val v = txt.filter(Char::isDigit).toDoubleOrNull()?.coerceIn(1.0, 500.0) ?: st.width
                                                        if (idx >= 0) { structures[idx] = st.copy(width = v); dirty = true }
                                                    },
                                                    label = "Width (m)",
                                                    modifier = Modifier.weight(1f),
                                                )
                                                AppTextField(
                                                    value = st.height.toInt().toString(),
                                                    onValueChange = { txt ->
                                                        val v = txt.filter(Char::isDigit).toDoubleOrNull()?.coerceIn(1.0, 500.0) ?: st.height
                                                        if (idx >= 0) { structures[idx] = st.copy(height = v); dirty = true }
                                                    },
                                                    label = "Length (m)",
                                                    modifier = Modifier.weight(1f),
                                                )
                                                AppTextField(
                                                    value = st.rotation.toInt().toString(),
                                                    onValueChange = { txt ->
                                                        val v = txt.filter { it.isDigit() || it == '-' }.toDoubleOrNull()?.coerceIn(-360.0, 360.0) ?: 0.0
                                                        if (idx >= 0) { structures[idx] = st.copy(rotation = v); dirty = true }
                                                    },
                                                    label = "Angle (°)",
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                        if (sheds.isNotEmpty()) {
                                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                FilterChip(
                                                    selected = st.shedId == null,
                                                    onClick = { if (idx >= 0) { structures[idx] = st.copy(shedId = null); dirty = true } },
                                                    label = { Text("Unlinked") },
                                                )
                                                sheds.forEach { shed ->
                                                    FilterChip(
                                                        selected = st.shedId == shed.id,
                                                        onClick = {
                                                            if (idx >= 0) { structures[idx] = st.copy(shedId = shed.id, name = shed.name); dirty = true }
                                                        },
                                                        label = { Text(shed.name) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }

                1 -> {
                    // ── TAB 1: Space Cards (PolyhouseMap parity with vector schematics + section beds + trays) ──
                    val totalPlants = activeBatches.sumOf { it.plantCount }
                    val selectedShed = sheds.find { it.id == selectedShedId }
                    val inspectedBatch = allBatches.find { it.id == inspectedBatchId && it.shedId == selectedShedId }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Top 3 KPI summary strip matching digital-twin/page.jsx
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            TwinKpiBox("Spaces", sheds.size.toString(), Modifier.weight(1f))
                            TwinKpiBox("Active batches", activeBatches.size.toString(), Modifier.weight(1f))
                            TwinKpiBox("Plants", totalPlants.toString(), Modifier.weight(1f))
                        }

                        if (sheds.isEmpty()) {
                            Text("No growing spaces created yet. Add one in the Batches tab.", color = colors.onSurfaceVariant)
                        } else {
                            sheds.forEach { shed ->
                                val isSel = shed.id == selectedShedId
                                val shedBatches = activeBatches.filter { it.shedId == shed.id }
                                val occupied = shedBatches.sumOf { it.plantCount }.coerceAtLeast(shed.occupied)
                                val cap = shed.capacity.coerceAtLeast(1)
                                val pct = (occupied.toFloat() / cap.toFloat()).coerceIn(0f, 1f)
                                val crops = shedBatches.map { it.crop }.distinct()
                                val mappedOnTwin = structures.any { it.shedId == shed.id }

                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = if (isSel) colors.surface else colors.surfaceVariant.copy(alpha = 0.7f)),
                                    border = BorderStroke(
                                        width = if (isSel) 2.dp else 1.dp,
                                        color = if (isSel) EmeraldPrimary else colors.outlineVariant,
                                    ),
                                    elevation = CardDefaults.cardElevation(defaultElevation = if (isSel) 3.dp else 1.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedShedId = shed.id
                                            inspectedBatchId = ""
                                            selectedTrayNumber = null
                                        },
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    color = structureColor(shed.structureType).copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(99.dp),
                                                ) {
                                                    Text(
                                                        text = shed.structureType.replace("_", " ").replaceFirstChar(Char::uppercase),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = structureColor(shed.structureType),
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    )
                                                }
                                                if (mappedOnTwin) {
                                                    Surface(color = MintLight, shape = RoundedCornerShape(99.dp)) {
                                                        Text(
                                                            text = "On map",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = EmeraldPrimary,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Surface(
                                                color = if (isSel) EmeraldPrimary else colors.primaryContainer,
                                                shape = RoundedCornerShape(99.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .clickable {
                                                        selectedShedId = shed.id
                                                        selectedTab = 2
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(Icons.Filled.ViewInAr, null, tint = if (isSel) Color.White else EmeraldPrimary, modifier = Modifier.size(14.dp))
                                                    Text(
                                                        text = "View 3D",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (isSel) Color.White else EmeraldPrimary,
                                                    )
                                                }
                                            }
                                        }

                                        // Visual greenhouse/polyhouse schematic matching polyhouse-map.jsx
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(106.dp)
                                                    .height(74.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFFF6FAF6)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (shed.structureType.equals("polyhouse", ignoreCase = true)) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.img_polyhouse_3d),
                                                        contentDescription = shed.name,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.fillMaxSize().padding(4.dp),
                                                    )
                                                } else {
                                                    GreenhouseVectorSchematic(selected = isSel, modifier = Modifier.fillMaxSize().padding(4.dp))
                                                }
                                            }

                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(shed.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                                Text(
                                                    text = "${shedBatches.size} active batches · ${shed.sections.size} sections",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                                LinearProgressIndicator(
                                                    progress = { pct },
                                                    color = when {
                                                        pct > 0.9f -> ErrorLight
                                                        pct > 0.7f -> Sun
                                                        else -> AccentGreen
                                                    },
                                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)),
                                                )
                                                Text(
                                                    text = "$occupied / ${shed.capacity} plants (${(pct * 100).roundToInt()}%)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = colors.outlineVariant)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.Eco, null, tint = AccentGreen, modifier = Modifier.size(15.dp))
                                            Text(
                                                text = if (crops.isNotEmpty()) "Growing: ${crops.joinToString(", ")}" else "No active batches yet",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant,
                                                maxLines = 2,
                                            )
                                        }
                                    }
                                }
                            }

                            // Modeled Interior section breakdown for the selected space
                            if (selectedShed != null) {
                                val spaceBatches = allBatches.filter { it.shedId == selectedShed.id }
                                Surface(
                                    color = Color(0xFFEDF6EE),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, Color(0xFFC5DCCC)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Filled.Warehouse, null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "${selectedShed.name} — Section Beds",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = EmeraldPrimary,
                                            )
                                        }
                                        selectedShed.sections.ifEmpty { listOf("Main") }.forEach { sec ->
                                            val secBatches = spaceBatches.filter { it.section == sec || (sec == "Main" && it.section.isBlank()) }
                                            Surface(
                                                color = Color.White,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, Color(0xFFC5DCCC)),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(sec, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFF0F1A14))
                                                    if (secBatches.isEmpty()) {
                                                        Text("No batches recorded", style = MaterialTheme.typography.bodySmall, color = Color(0xFF607568))
                                                    } else {
                                                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            secBatches.forEach { b ->
                                                                val isBatchSel = inspectedBatchId == b.id
                                                                val chipBg = when {
                                                                    isBatchSel -> Color(0xFFDCFCE7)
                                                                    b.status == "closed" -> Color(0xFFF1F5F9)
                                                                    b.growthStage == "ready" -> Color(0xFFFEF3C7)
                                                                    else -> Color(0xFFF0FDF4)
                                                                }
                                                                Surface(
                                                                    color = chipBg,
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    border = BorderStroke(1.dp, if (isBatchSel) EmeraldPrimary else Color(0xFFCBD5E1)),
                                                                    modifier = Modifier
                                                                        .clip(RoundedCornerShape(10.dp))
                                                                        .clickable {
                                                                            inspectedBatchId = b.id
                                                                            trayPage = 0
                                                                            selectedTrayNumber = null
                                                                        },
                                                                ) {
                                                                    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                                        Text("${b.crop} · ${b.variety.ifBlank { b.batchName }}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF0F1A14))
                                                                        Text("${b.trayCount ?: "?"} trays · ${b.growthStage} · ${b.plantCount} plants", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4B5C52))
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        inspectedBatch?.let { b ->
                                            BatchAndTrayInspectorCard(
                                                batch = b,
                                                trayPage = trayPage,
                                                selectedTray = selectedTrayNumber,
                                                onPageChange = { trayPage = it },
                                                onSelectTray = { selectedTrayNumber = it },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // ── TAB 2: 3D & Inside View (Digital Twin 3D + Recorded Batches + Trays Grid) ──
                    val chosen = sheds.find { it.id == selectedShedId }
                    val shedBatches = remember(allBatches, selectedShedId) {
                        allBatches.filter { it.shedId == selectedShedId }
                    }
                    val inspectedBatch = shedBatches.find { it.id == inspectedBatchId } ?: shedBatches.firstOrNull()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (sheds.isEmpty()) {
                            Text("Add a growing space first to view its 3D polyhouse interior.", color = colors.onSurfaceVariant)
                        } else {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                sheds.forEach { s ->
                                    FilterChip(
                                        selected = s.id == selectedShedId,
                                        onClick = {
                                            selectedShedId = s.id
                                            inspectedBatchId = ""
                                            trayPage = 0
                                            selectedTrayNumber = null
                                        },
                                        label = { Text(s.name) },
                                    )
                                }
                            }

                            if (chosen != null) {
                                if (lowDataMode) {
                                    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("2D Layout (Low-data mode — 3D disabled)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                            chosen.sections.forEach { sec ->
                                                val count = shedBatches.filter { it.section == sec }.sumOf { it.plantCount }
                                                Text("• $sec: $count plants", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                } else {
                                    PolyhouseInteractive3DCard(
                                        shed = chosen,
                                        batches = shedBatches,
                                        onSelectBatch = { picked ->
                                            inspectedBatchId = picked.id
                                            trayPage = 0
                                            selectedTrayNumber = null
                                        },
                                    )
                                }

                                // Recorded batches list & interactive Trays explorer matching digital-twin/page.jsx
                                Text(
                                    text = "Recorded batches in ${chosen.name} (${shedBatches.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                if (shedBatches.isEmpty()) {
                                    Text("No batches recorded in this growing space.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                } else {
                                    shedBatches.forEachIndexed { idx, b ->
                                        val isCurrent = inspectedBatch?.id == b.id
                                        Surface(
                                            color = if (isCurrent) colors.primaryContainer.copy(alpha = 0.65f) else colors.surfaceVariant,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(if (isCurrent) 1.5.dp else 1.dp, if (isCurrent) EmeraldPrimary else colors.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    inspectedBatchId = b.id
                                                    trayPage = 0
                                                    selectedTrayNumber = null
                                                },
                                        ) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("${idx + 1}. ${b.crop}${if (b.variety.isNotBlank()) " — ${b.variety}" else ""}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text(
                                                    text = "${b.section.ifBlank { "Main" }} · ${b.plantCount} plants · ${b.trayCount?.let { "$it trays" } ?: "Tray count not set"} · ${b.growthStage}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = "Sown ${b.sowingDate ?: "—"} · Germinated ${b.germinatedCount}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }

                                    inspectedBatch?.let { b ->
                                        BatchAndTrayInspectorCard(
                                            batch = b,
                                            trayPage = trayPage,
                                            selectedTray = selectedTrayNumber,
                                            onPageChange = { trayPage = it },
                                            onSelectTray = { selectedTrayNumber = it },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TwinKpiBox(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
        }
    }
}

@Composable
private fun BatchAndTrayInspectorCard(
    batch: NurseryBatch,
    trayPage: Int,
    selectedTray: Int?,
    onPageChange: (Int) -> Unit,
    onSelectTray: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val traysTotal = batch.trayCount ?: 0
    val startIdx = trayPage * 24
    val pageCount = (traysTotal - startIdx).coerceIn(0, 24)

    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (selectedTray != null) "Tray $selectedTray · ${batch.crop}" else "Batch Inside Details · ${batch.batchName.ifBlank { batch.crop }}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "Crop: ${batch.crop}  |  Stage: ${batch.growthStage}  |  Plants: ${batch.plantCount}  |  Germinated: ${batch.germinatedCount}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (traysTotal > 0) {
                Text("Trays in batch ($traysTotal total):", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                val rows = (0 until pageCount).chunked(6)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { rowIndices ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            rowIndices.forEach { offset ->
                                val trayNum = startIdx + offset + 1
                                val isTraySel = selectedTray == trayNum
                                Surface(
                                    color = if (isTraySel) EmeraldPrimary else colors.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (isTraySel) EmeraldPrimary else colors.outlineVariant),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectTray(trayNum) },
                                ) {
                                    Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$trayNum",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isTraySel) Color.White else colors.onSurface,
                                        )
                                    }
                                }
                            }
                            repeat(6 - rowIndices.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                if (traysTotal > 24) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(enabled = trayPage > 0, onClick = { onPageChange(trayPage - 1) }) { Text("Previous") }
                        Text("${startIdx + 1}–${startIdx + pageCount} of $traysTotal", style = MaterialTheme.typography.labelSmall)
                        TextButton(enabled = startIdx + 24 < traysTotal, onClick = { onPageChange(trayPage + 1) }) { Text("Next") }
                    }
                }
            }
        }
    }
}
