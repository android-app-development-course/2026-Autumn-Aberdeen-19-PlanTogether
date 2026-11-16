package com.plantogether.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.plantogether.app.data.MapTiles
import com.plantogether.app.data.PlaceResponse
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.tan

/**
 * 行程地图：真实地图瓦片 + 所有地点的编号图钉。
 *
 * 瓦片走 `data/MapTiles.kt`（和「在地图上选点」共用同一份缓存），
 * 所以这里同样不需要地图 SDK、不需要定位权限、不需要额外申请 Key。
 *
 * 交互：拖动平移、+/− 缩放、「全」回到包住所有地点的视野、点图钉选中。
 */
@Composable
fun TripMap(
    places: List<PlaceResponse>,
    selectedId: Long?,
    onSelect: (PlaceResponse?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val plotted = remember(places) {
        places.filter { it.latitude != null && it.longitude != null }.sortedBy { it.sortOrder }
    }

    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var tileVersion by remember { mutableIntStateOf(0) }
    var failedTiles by remember { mutableIntStateOf(0) }

    val initialFit = remember(plotted, viewport) { fitViewport(plotted, viewport) }
    var zoom by remember(plotted.size) { mutableIntStateOf(initialFit.zoom) }
    var centerLat by remember(plotted.size) { mutableStateOf(initialFit.lat) }
    var centerLng by remember(plotted.size) { mutableStateOf(initialFit.lng) }
    var lastFit by remember { mutableStateOf(initialFit) }

    // 地点增减后重算一次视野（用户手动拖过之后不打扰）
    val fitKey = plotted.joinToString(",") { "${it.id}:${it.latitude},${it.longitude}" }
    LaunchedEffect(fitKey, viewport) {
        if (viewport.width <= 0 || plotted.isEmpty()) return@LaunchedEffect
        val fit = fitViewport(plotted, viewport)
        if (fit != lastFit) {
            zoom = fit.zoom
            centerLat = fit.lat
            centerLng = fit.lng
            lastFit = fit
            failedTiles = 0
            tileVersion = 0
        }
    }

    val worldSize = MapTiles.TILE_SIZE.toDouble() * 2.0.pow(zoom)

    fun worldX(lng: Double) = (lng + 180.0) / 360.0 * worldSize
    fun worldY(lat: Double) = yOf(lat, worldSize)
    fun lngOf(x: Double) = x / worldSize * 360.0 - 180.0
    fun latOf(y: Double): Double {
        val n = PI - 2.0 * PI * y / worldSize
        return 180.0 / PI * atan(sinh(n))
    }

    val centerX = worldX(centerLng)
    val centerY = worldY(centerLat)

    val tileRange = remember(zoom, centerX, centerY, viewport) {
        if (viewport.width <= 0 || viewport.height <= 0) {
            emptyList<Pair<Int, Int>>()
        } else {
            val tile = MapTiles.TILE_SIZE
            val left = centerX - viewport.width / 2.0
            val top = centerY - viewport.height / 2.0
            val count = 1 shl zoom
            val minX = floor(left / tile).toInt()
            val maxX = floor((left + viewport.width) / tile).toInt()
            val minY = floor(top / tile).toInt()
            val maxY = floor((top + viewport.height) / tile).toInt()
            buildList {
                for (ty in minY..maxY) {
                    if (ty < 0 || ty >= count) continue
                    for (tx in minX..maxX) add(Math.floorMod(tx, count) to ty)
                }
            }
        }
    }

    val missing = remember(tileRange, tileVersion) {
        tileRange.filter { (tx, ty) -> MapTiles.peek(zoom, tx, ty) == null }
    }

    LaunchedEffect(zoom, missing) {
        if (missing.isEmpty()) return@LaunchedEffect
        missing.forEach { (tx, ty) ->
            launch {
                val bmp = MapTiles.load(context, zoom, tx, ty)
                if (bmp != null) tileVersion++ else failedTiles++
            }
        }
    }

    // 图钉位置只算一次，画和点选都用它 —— 否则摊开之后点到的还是原来重叠的位置。
    // 顺带一提：这里必须把 zoom 和视野都放进 key，否则地图动了图钉不跟着动。
    val markers = remember(zoom, centerX, centerY, viewport, plotted) {
        spreadMarkers(
            places = plotted,
            viewport = viewport,
            left = centerX - viewport.width / 2.0,
            top = centerY - viewport.height / 2.0,
            worldSize = worldSize,
        )
    }

    val latestMarkers by rememberUpdatedState(markers)
    val latestOnSelect by rememberUpdatedState(onSelect)

    val markerStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
    val markerColor = MaterialTheme.colorScheme.primary
    val markerTextColor = MaterialTheme.colorScheme.onPrimary
    val selectedColor = MaterialTheme.colorScheme.secondary
    val selectedTextColor = MaterialTheme.colorScheme.onSecondary
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { viewport = it }
                .pointerInput(zoom) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        // 必须从 state 现读中心点，不能用闭包里捕获的 centerX/centerY：
                        // pointerInput 的 key 只有 zoom，闭包里的值不会随重组更新，
                        // 每帧都拿同一份旧基准减一小段位移 → 表现为「拖不动」。
                        // （选点器当初就踩过这个坑，第十二轮才修好。）
                        val liveX = worldX(centerLng)
                        val liveY = worldY(centerLat)
                        centerLng = lngOf(liveX - dragAmount.x).coerceIn(-180.0, 180.0)
                        centerLat = latOf(liveY - dragAmount.y).coerceIn(-85.0, 85.0)
                    }
                }
                .pointerInput(Unit) {
                    // 点图钉选中。按「离哪个图钉最近、且在 30px 内」判定 ——
                    // 手指比图钉大得多，要求精确命中图形根本点不中。
                    detectTapGestures { offset ->
                        var best: PlaceResponse? = null
                        var bestDistance = 30f
                        latestMarkers.forEach { marker ->
                            val d = hypot(offset.x - marker.position.x, offset.y - marker.position.y)
                            if (d < bestDistance) {
                                bestDistance = d
                                best = marker.place
                            }
                        }
                        latestOnSelect(best)
                    }
                },
        ) {
            if (viewport.width <= 0) return@Canvas
            val tile = MapTiles.TILE_SIZE
            val left = centerX - viewport.width / 2.0
            val top = centerY - viewport.height / 2.0

            tileRange.forEach { (tx, ty) ->
                val bmp = MapTiles.peek(zoom, tx, ty) ?: return@forEach
                var dx = tx * tile - left
                // 跨 180 度经线时补一整圈，别让边上空一条
                if (dx < -tile) dx += worldSize
                else if (dx > worldSize - tile) dx -= worldSize
                drawImage(
                    image = bmp.asImageBitmap(),
                    dstOffset = IntOffset(dx.roundToInt(), (ty * tile - top).roundToInt()),
                    dstSize = IntSize(tile, tile),
                )
            }

            // 挤在一起的图钉会被推开，从推开的位置画一条细线连回真实位置，
            // 免得摊开之后看不出本来在哪儿
            markers.forEach { marker ->
                if (marker.spread) {
                    drawLine(
                        color = markerColor.copy(alpha = 0.35f),
                        start = marker.position,
                        end = marker.origin,
                        strokeWidth = 1.5f,
                    )
                }
            }

            markers.forEach { marker ->
                val sx = marker.position.x
                val sy = marker.position.y
                val isSelected = marker.place.id == selectedId
                val fill = if (isSelected) selectedColor else markerColor

                drawCircle(Color.Black.copy(alpha = 0.20f), 15f, Offset(sx, sy + 2f))
                drawCircle(Color.White, 14f, Offset(sx, sy))
                drawCircle(fill, 11.5f, Offset(sx, sy))
                if (isSelected) {
                    drawCircle(
                        color = fill.copy(alpha = 0.45f),
                        radius = 24f,
                        center = Offset(sx, sy),
                        style = Stroke(width = 2.5f),
                    )
                }

                // 图钉编号要跟下面列表的 1、2、3 对上，所以 +1
                val measured = textMeasurer.measure("${marker.index + 1}", markerStyle)
                drawText(
                    textLayoutResult = measured,
                    color = if (isSelected) selectedTextColor else markerTextColor,
                    topLeft = Offset(
                        sx - measured.size.width / 2f,
                        sy - measured.size.height / 2f,
                    ),
                )
            }
        }

        if (failedTiles == 0 && missing.isNotEmpty()) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(18.dp),
                strokeWidth = 2.dp,
            )
        }

        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MapIconButton("＋", enabled = zoom < 18) {
                zoom += 1
                failedTiles = 0
                tileVersion = 0
            }
            MapIconButton("－", enabled = zoom > 3) {
                zoom -= 1
                failedTiles = 0
                tileVersion = 0
            }
            MapIconButton("全") {
                val fit = fitViewport(plotted, viewport)
                zoom = fit.zoom
                centerLat = fit.lat
                centerLng = fit.lng
                lastFit = fit
                failedTiles = 0
                tileVersion = 0
            }
        }

        if (failedTiles > 0 && missing.isNotEmpty()) {
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "$failedTiles 张底图没加载出来，检查一下网络",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(Modifier.width(4.dp))
                    TextButton(
                        onClick = { failedTiles = 0; tileVersion = 0 },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                    ) { Text("重试", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }

        if (plotted.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                ) {
                    Text(
                        "还没有带坐标的地点。\n" +
                            "点行程页卡片上的「编辑」，搜店名或在地图上选点，就会出现在这里。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}

/** 一个已经算好屏幕位置的图钉。 */
private data class MapMarker(
    val index: Int,
    val place: PlaceResponse,
    /** 实际画出来的位置（可能因为避让被推开过）。 */
    val position: Offset,
    /** 真实地理位置的屏幕坐标。 */
    val origin: Offset,
    /** 有没有被推开。 */
    val spread: Boolean,
)

/**
 * 算所有图钉的屏幕坐标，并把挤在一起的点摊开。
 *
 * 西湖断桥和楼外楼实际只隔 600 米，在「装下所有地点」的视野里必然重叠成一坨，
 * 编号根本看不清。所以按 30px 团聚一次类，人多的团沿质心均匀推开一圈。
 */
private fun spreadMarkers(
    places: List<PlaceResponse>,
    viewport: IntSize,
    left: Double,
    top: Double,
    worldSize: Double,
): List<MapMarker> {
    if (viewport.width <= 0 || viewport.height <= 0) return emptyList()

    val raw = places.mapIndexedNotNull { index, place ->
        val lat = place.latitude ?: return@mapIndexedNotNull null
        val lng = place.longitude ?: return@mapIndexedNotNull null
        val sx = ((lng + 180.0) / 360.0 * worldSize - left).toFloat()
        val sy = (yOf(lat, worldSize) - top).toFloat()
        // 视野外的不画（留 40px 余量，边上的图钉不至于突然消失）
        if (sx < -40f || sy < -40f || sx > viewport.width + 40f || sy > viewport.height + 40f) {
            null
        } else {
            Triple(index, place, Offset(sx, sy))
        }
    }

    val clusters = mutableListOf<MutableList<Triple<Int, PlaceResponse, Offset>>>()
    raw.forEach { marker ->
        val home = clusters.firstOrNull { cluster ->
            cluster.any { (_, _, o) -> (o - marker.third).getDistance() < 30f }
        }
        if (home != null) home.add(marker) else clusters.add(mutableListOf(marker))
    }

    val result = mutableListOf<MapMarker>()
    clusters.forEach { cluster ->
        if (cluster.size == 1) {
            val (index, place, origin) = cluster[0]
            result.add(MapMarker(index, place, origin, origin, spread = false))
        } else {
            val centroid = Offset(
                cluster.map { it.third.x }.average().toFloat(),
                cluster.map { it.third.y }.average().toFloat(),
            )
            // 半径随人数涨一点，但别撑太大
            val radius = 20f + (cluster.size - 2) * 6f
            cluster.forEachIndexed { i, entry ->
                val (index, place, origin) = entry
                val angle = (2 * PI * i / cluster.size - PI / 2).toFloat()
                val spread = Offset(
                    centroid.x + radius * cos(angle),
                    centroid.y + radius * sin(angle),
                )
                result.add(MapMarker(index, place, spread, origin, spread = true))
            }
        }
    }
    return result.sortedBy { it.index }
}

/** 屏幕坐标 -> 世界坐标的纬度部分（Web Mercator）。 */
private fun yOf(lat: Double, worldSize: Double): Double {
    val clamped = lat.coerceIn(-85.05112878, 85.05112878)
    val rad = clamped * PI / 180.0
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * worldSize
}

/**
 * 算一个刚好包住所有地点的视野（中心点 + 缩放级别）。
 *
 * 只有一个点时不退化成「整屏一个图钉」，直接给街道级 zoom，
 * 否则用户看到的就是一片空白里一个小圆点。
 */
private data class MapViewport(val lat: Double, val lng: Double, val zoom: Int)

private fun fitViewport(places: List<PlaceResponse>, viewport: IntSize): MapViewport {
    val valid = places.filter { it.latitude != null && it.longitude != null }
    if (valid.isEmpty()) return MapViewport(34.0, 108.0, 4)
    if (valid.size == 1 || viewport.width <= 0 || viewport.height <= 0) {
        val only = valid.first()
        return MapViewport(only.latitude ?: 34.0, only.longitude ?: 108.0, 14)
    }

    val lats = valid.mapNotNull { it.latitude }
    val lngs = valid.mapNotNull { it.longitude }
    val centerLat = (lats.min() + lats.max()) / 2.0
    val centerLng = (lngs.min() + lngs.max()) / 2.0

    // 反推：哪个 zoom 能让这段跨度刚好落进视口（留 25% 边距给图钉）
    var zoom = 18
    while (zoom > 3) {
        val world = MapTiles.TILE_SIZE.toDouble() * 2.0.pow(zoom)
        val xSpan = (lngs.max() - lngs.min()) / 360.0 * world
        val ySpan = yOf(lats.min(), world) - yOf(lats.max(), world) + 1e-9
        if (xSpan <= viewport.width * 0.75 && ySpan <= viewport.height * 0.75) break
        zoom -= 1
    }
    return MapViewport(centerLat, centerLng, zoom)
}

@Composable
private fun MapIconButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.size(38.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
            )
        }
    }
}
