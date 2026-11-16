package com.plantogether.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.plantogether.app.data.ApiClient
import com.plantogether.app.data.GeoLocation
import com.plantogether.app.data.MapTiles
import com.plantogether.app.data.ReverseGeocodeResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

/**
 * 「在地图上选点」。
 *
 * 交互：地图跟着手指拖，十字准星钉在屏幕正中 —— 拖到哪儿，取的就是哪儿。
 * 比「点一下地图、图钉再跟过去」更好按，手指也不会挡住图钉。
 *
 * 没有定位权限、没有地图 SDK：瓦片自己拉、自己画（见 data/MapTiles.kt）。
 */
@Composable
fun MapPickerDialog(
    initialLat: Double?,
    initialLng: Double?,
    title: String,
    // 行程目的地。搜地名时带上它，否则「KFC」会跳到北京的店——
    // 高德的全库排序跟这趟行程没关系，用户要的是附近那家。
    city: String? = null,
    onDismiss: () -> Unit,
    // 第三个参数是刚查出来的地址，让调用方可以顺手把「地址」栏填上；
    // 没查到（没配 Key / 海面 / 报错）时是 null，调用方保持原样。
    onPick: (latitude: Double, longitude: Double, addressLabel: String?) -> Unit,
) {
    val context = LocalContext.current

    // 有坐标就从填过的地方开始；没有就给全国视野，让他自己拖过去
    var centerLat by remember(initialLat) { mutableStateOf(initialLat ?: 34.0) }
    var centerLng by remember(initialLng) { mutableStateOf(initialLng ?: 108.0) }
    var zoom by remember {
        mutableIntStateOf(if (initialLat != null && initialLng != null) 15 else 4)
    }

    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var tileVersion by remember { mutableIntStateOf(0) }
    var failedTiles by remember { mutableIntStateOf(0) }

    // 逆地理编码：拖停之后才查，拖的过程中一直查会白白烧配额
    var address by remember { mutableStateOf<ReverseGeocodeResult?>(null) }
    var addressLoading by remember { mutableStateOf(false) }

    // 顶部搜索框：输「佛山祖庙」直接跳过去，不用在地图上拖半天
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<GeoLocation>>(emptyList()) }
    var searchMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun runSearch() {
        val keyword = query.trim()
        if (keyword.isEmpty() || searching) return
        searching = true
        searchMessage = null
        scope.launch {
            // 行程没写目的地时（「还没定去哪」），退一步用地图当前视野所在的城市：
            // 用户此刻看着哪儿，多半就在那儿找店。
            val scopeCity = city?.takeIf { it.isNotBlank() } ?: address?.city?.takeIf { it.isNotBlank() }
            val response = runCatching {
                ApiClient.api.lookupSpot(keyword, city = scopeCity)
            }.getOrNull()
            results = response?.items.orEmpty()
            searchMessage = when {
                response == null -> "搜不了，检查一下网络或服务器"
                !response.configured -> "这台服务器还没配高德 Key，先手动拖吧"
                else -> response.message
            }
            searching = false
        }
    }

    val worldSize = MapTiles.TILE_SIZE.toDouble() * 2.0.pow(zoom)

    fun worldX(lng: Double) = (lng + 180.0) / 360.0 * worldSize

    fun worldY(lat: Double): Double {
        val clamped = lat.coerceIn(-85.05112878, 85.05112878)
        val rad = clamped * PI / 180.0
        return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * worldSize
    }

    fun lngOf(x: Double) = x / worldSize * 360.0 - 180.0

    fun latOf(y: Double): Double {
        val n = PI - 2.0 * PI * y / worldSize
        return 180.0 / PI * atan(sinh(n))
    }

    val centerX = worldX(centerLng)
    val centerY = worldY(centerLat)

    // 当前视野需要用到的瓦片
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

    // tileVersion 变了说明有瓦片到货，要重新算一遍「还缺哪些」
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

    // 停手 700ms 才发请求：拖动时限流，只查最后停下的那一点
    LaunchedEffect(centerLat, centerLng) {
        addressLoading = true
        delay(700)
        address = runCatching { ApiClient.api.reverseGeocode(centerLat, centerLng) }.getOrNull()
        addressLoading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            // Dialog 不经过 Scaffold，默认内容会伸到状态栏下面被切掉，这里手动让开系统栏
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(12.dp),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("输个地名搜过去，比如「佛山祖庙」", style = MaterialTheme.typography.bodyMedium) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Search,
                            ),
                            keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { runSearch() },
                            enabled = query.isNotBlank() && !searching,
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            if (searching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Text("搜")
                            }
                        }
                    }
                    val hint = searchMessage
                    if (hint != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "或者拖动地图，把红色准星对准地点，再点「用这个位置」。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        // Canvas 不像 View 那样默认裁剪：瓦片 dstOffset 可能是负数，
                        // 不裁的话会画到上面的标题上（看起来像标题被覆盖/切掉）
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
                                    // 手指往右拖 = 地图往右滚 = 中心点往左移。
                                    // 注意：这里必须从 state 现读中心点，不能用在 composition 里算好的
                                    // centerX / centerY —— pointerInput 的 key 只有 zoom，闭包捕获的
                                    // centerX 会一直是拖动开始那一帧的旧值，于是每帧都拿同一个旧基准
                                    // 减掉一小段位移，地图只会在原地抖一下（表现为「拖不动」）。
                                    val liveX = worldX(centerLng)
                                    val liveY = worldY(centerLat)
                                    centerLng = lngOf(liveX - dragAmount.x).coerceIn(-180.0, 180.0)
                                    centerLat = latOf(liveY - dragAmount.y).coerceIn(-85.0, 85.0)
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
                                dstOffset = IntOffset(dx.toInt(), (ty * tile - top).toInt()),
                                dstSize = IntSize(tile, tile),
                            )
                        }

                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        drawCircle(Color.Black.copy(alpha = 0.18f), 15f, Offset(cx, cy + 2f))
                        drawCircle(Color.White, 12f, Offset(cx, cy))
                        drawCircle(Color(0xFFE5533D), 9f, Offset(cx, cy))
                        drawCircle(
                            color = Color(0xFFE5533D).copy(alpha = 0.45f),
                            radius = 28f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2f),
                        )
                    }

                    if (failedTiles == 0 && missing.isNotEmpty()) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    }

                    if (results.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(8.dp)
                                .fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            tonalElevation = 6.dp,
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "${results.size} 个结果，点一条跳过去",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = { results = emptyList() },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                                    ) { Text("收起", style = MaterialTheme.typography.labelMedium) }
                                }
                                results.forEachIndexed { index, item ->
                                    if (index > 0) {
                                        HorizontalDivider(Modifier.padding(horizontal = 14.dp))
                                    }
                                    SearchResultRow(item) {
                                        item.latitude?.let { lat ->
                                            item.longitude?.let { lng ->
                                                centerLat = lat
                                                centerLng = lng
                                                zoom = item.zoomFor.toInt().coerceIn(3, 18)
                                                failedTiles = 0
                                                tileVersion = 0
                                                results = emptyList()
                                                searchMessage = null
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.align(Alignment.CenterEnd).padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ZoomButton("＋", enabled = zoom < 18) {
                            zoom += 1
                            failedTiles = 0
                            tileVersion = 0
                        }
                        ZoomButton("－", enabled = zoom > 3) {
                            zoom -= 1
                            failedTiles = 0
                            tileVersion = 0
                        }
                    }
                }

                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            "纬度 ${fmt(centerLat)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            "经度 ${fmt(centerLng)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.weight(1f))
                        if (failedTiles > 0) {
                            Text(
                                "底图没加载出来，检查一下网络",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    // 地址行：有地名就显示，正在查就显示「正在认这个位置…」，
                    // 没配 Key / 查不到就整行不占地方（不显示占位框）
                    val label = address?.takeIf { it.hasContent }?.shortLabel
                    when {
                        label != null -> {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "📍 $label",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        addressLoading -> {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "正在认这个位置…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        else -> Unit
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = onDismiss) { Text("取消") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onPick(
                                    round5(centerLat),
                                    round5(centerLng),
                                    address?.takeIf { it.hasContent }?.shortLabel,
                                )
                            },
                            shape = MaterialTheme.shapes.medium,
                        ) { Text("用这个位置") }
                    }
                }
            }
        }
    }
}

/** 搜索结果的每一行：左标题右评分，第二行是地址或精度。 */
@Composable
private fun SearchResultRow(item: GeoLocation, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = item.isUsable, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.title ?: "（没有名字）",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (item.isUsable) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                val score = item.scoreLabel
                if (score != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        score,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            val sub = item.subtitle
            if (sub != null) {
                Text(
                    sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (item.source == "geo") {
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    "地址",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun ZoomButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = Modifier.size(38.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                },
            )
        }
    }
}

private fun fmt(value: Double): String = String.format(Locale.US, "%.5f", value)

private fun round5(value: Double): Double = Math.round(value * 100_000.0) / 100_000.0
