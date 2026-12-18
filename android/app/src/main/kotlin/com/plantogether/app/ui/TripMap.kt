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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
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
import com.plantogether.app.data.TripResponse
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

/** 地图上「同一天」的配色：图钉、连线、列表编号和图例共用，深色底上都能配白字。 */
private val MapDayPalette = listOf(
    Color(0xFF0F6E6E),
    Color(0xFF2753A3),
    Color(0xFF7A3E9D),
    Color(0xFFA8442E),
    Color(0xFF7A5A12),
    Color(0xFF17694C),
    Color(0xFF8A3050),
)

internal fun mapDayColor(index: Int): Color = MapDayPalette[index.mod(MapDayPalette.size)]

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
    trip: TripResponse? = null,
) {
    val context = LocalContext.current

    val plotted = remember(places) {
        places.filter { it.latitude != null && it.longitude != null }.sortedBy { it.sortOrder }
    }
    val dayGroups = remember(plotted, trip?.startDate) { groupPlaces(plotted, trip) }
    val dayIndexByPlaceId = remember(dayGroups) {
        buildMap {
            dayGroups.forEachIndexed { index, group ->
                group.places.forEach { put(it.id, index) }
            }
        }
    }

    val density = LocalDensity.current
    val touchRadiusPx = with(density) { 26.dp.toPx() }
    val markerRadiusPx = with(density) { 10.dp.toPx() }
    val whiteRingPx = with(density) { 11.5.dp.toPx() }
    val shadowRadiusPx = with(density) { 12.5.dp.toPx() }
    val shadowOffsetPx = with(density) { 1.5.dp.toPx() }
    val selectedRingRadiusPx = with(density) { 17.dp.toPx() }
    val selectedRingWidthPx = with(density) { 2.5.dp.toPx() }
    val spreadRadiusPx = with(density) { 22.dp.toPx() }
    val spreadStepPx = with(density) { 6.dp.toPx() }
    val clusterDistancePx = with(density) { 28.dp.toPx() }
    val spreadLineWidthPx = with(density) { 1.5.dp.toPx() }
    val edgeMarginPx = with(density) { 34.dp.toPx() }
    val routeWidthPx = with(density) { 4.dp.toPx() }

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
    val markers = remember(
        zoom, centerX, centerY, viewport, plotted,
        clusterDistancePx, spreadRadiusPx, spreadStepPx, edgeMarginPx,
    ) {
        spreadMarkers(
            places = plotted,
            viewport = viewport,
            left = centerX - viewport.width / 2.0,
            top = centerY - viewport.height / 2.0,
            worldSize = worldSize,
            clusterDistance = clusterDistancePx,
            baseRadius = spreadRadiusPx,
            radiusStep = spreadStepPx,
            edgeMargin = edgeMarginPx,
        )
    }

    val latestMarkers by rememberUpdatedState(markers)
    val latestOnSelect by rememberUpdatedState(onSelect)

    val markerStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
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
                .pointerInput(touchRadiusPx) {
                    // 点图钉选中。按「离哪个图钉最近、且在 26dp 内」判定 ——
                    // 手指比图钉大得多，要求精确命中图形根本点不中。
                    detectTapGestures { offset ->
                        var best: PlaceResponse? = null
                        var bestDistance = touchRadiusPx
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

            // 同一天的地点按行程顺序连成路线；先用白线垫底，浅色底图上也看得清
            dayGroups.forEachIndexed { dayIndex, group ->
                val ids = group.places.map { it.id }.toSet()
                val points = markers
                    .filter { it.place.id in ids }
                    .sortedBy { it.index }
                    .map { it.position }
                if (points.size >= 2) {
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
                    }
                    drawPath(
                        path = path,
                        color = Color.White.copy(alpha = 0.88f),
                        style = Stroke(
                            width = routeWidthPx + 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                    drawPath(
                        path = path,
                        color = mapDayColor(dayIndex),
                        style = Stroke(width = routeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }

            // 挤在一起的图钉会被推开，从推开的位置画一条细线连回真实位置，
            // 免得摊开之后看不出本来在哪儿
            markers.forEach { marker ->
                if (marker.spread) {
                    val dayColor = mapDayColor(dayIndexByPlaceId[marker.place.id] ?: 0)
                    drawLine(
                        color = dayColor.copy(alpha = 0.55f),
                        start = marker.position,
                        end = marker.origin,
                        strokeWidth = spreadLineWidthPx,
                    )
                }
            }

            markers.forEach { marker ->
                val sx = marker.position.x
                val sy = marker.position.y
                val isSelected = marker.place.id == selectedId
                val fill = if (isSelected) selectedColor
                else mapDayColor(dayIndexByPlaceId[marker.place.id] ?: 0)

                drawCircle(
                    Color.Black.copy(alpha = 0.22f),
                    shadowRadiusPx,
                    Offset(sx, sy + shadowOffsetPx),
                )
                drawCircle(Color.White, whiteRingPx, Offset(sx, sy))
                drawCircle(fill, markerRadiusPx, Offset(sx, sy))
                if (isSelected) {
                    drawCircle(
                        color = fill.copy(alpha = 0.55f),
                        radius = selectedRingRadiusPx,
                        center = Offset(sx, sy),
                        style = Stroke(width = selectedRingWidthPx),
                    )
                }

                // 图钉编号要跟下面列表的 1、2、3 对上，所以 +1
                val measured = textMeasurer.measure("${marker.index + 1}", markerStyle)
                drawText(
                    textLayoutResult = measured,
                    color = if (isSelected) selectedTextColor else Color.White,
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
            MapIconButton("＋", description = "放大地图", enabled = zoom < 18) {
                zoom += 1
                failedTiles = 0
                tileVersion = 0
            }
            MapIconButton("－", description = "缩小地图", enabled = zoom > 3) {
                zoom -= 1
                failedTiles = 0
                tileVersion = 0
            }
            MapIconButton("全", description = "显示全部地点") {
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
    clusterDistance: Float,
    baseRadius: Float,
    radiusStep: Float,
    edgeMargin: Float,
): List<MapMarker> {
    if (viewport.width <= 0 || viewport.height <= 0) return emptyList()

    val raw = places.mapIndexedNotNull { index, place ->
        val lat = place.latitude ?: return@mapIndexedNotNull null
        val lng = place.longitude ?: return@mapIndexedNotNull null
        val sx = ((lng + 180.0) / 360.0 * worldSize - left).toFloat()
        val sy = (yOf(lat, worldSize) - top).toFloat()
        // 视野外的不画（留一点余量，边上的大图钉不至于突然消失）
        if (sx < -edgeMargin || sy < -edgeMargin ||
            sx > viewport.width + edgeMargin || sy > viewport.height + edgeMargin
        ) {
            null
        } else {
            Triple(index, place, Offset(sx, sy))
        }
    }

    val clusters = mutableListOf<MutableList<Triple<Int, PlaceResponse, Offset>>>()
    raw.forEach { marker ->
        val home = clusters.firstOrNull { cluster ->
            cluster.any { (_, _, o) -> (o - marker.third).getDistance() < clusterDistance }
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
            val radius = baseRadius + (cluster.size - 2) * radiusStep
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
private fun MapIconButton(
    label: String,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier
            .size(48.dp)
            .semantics {
                contentDescription = description
                role = Role.Button
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
            )
        }
    }
}
