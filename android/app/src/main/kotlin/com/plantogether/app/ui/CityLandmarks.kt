package com.plantogether.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * 行程封面上的「城市地标」小插画。
 *
 * 地标不是每个目的地都有：只有明确知道这座城市有辨识度很高的标志时，才在封面上
 * 画一幅手绘小景；其余目的地（小地方、自然景点、只写了区县名或没有把握的输入）
 * 返回 null，封面保持原来的柔光圆 + 虚线路线。这样不会给每个地点都硬塞图案，
 * 也不会张冠李戴地猜一座建筑。
 *
 * 新增城市时：在枚举里加一项，在 [cityLandmarkAliases] 里补充中文名 / 拼音别名，
 * 在 [CityLandmarkArt] 的 when 里画对应的小景即可。
 */
enum class CityLandmark(val cityName: String) {
    /** 杭州：雷峰塔、断桥、荷叶与荷花。 */
    WestLake("杭州"),

    /** 北京：天坛祈年殿的三重檐。 */
    TempleOfHeaven("北京"),

    /** 上海：东方明珠。 */
    OrientalPearl("上海"),

    /** 广州：广州塔「小蛮腰」。 */
    CantonTower("广州"),

    /** 西安：大雁塔。 */
    WildGoosePagoda("西安"),

    /** 武汉：黄鹤楼与长江。 */
    YellowCraneTower("武汉"),

    /** 成都：熊猫与竹子。 */
    PandaBamboo("成都"),
}

private val cityLandmarkAliases: List<Pair<CityLandmark, List<String>>> = listOf(
    CityLandmark.WestLake to listOf("杭州", "hangzhou", "西湖", "westlake"),
    CityLandmark.TempleOfHeaven to listOf("北京", "beijing", "天坛"),
    CityLandmark.OrientalPearl to listOf("上海", "shanghai", "东方明珠"),
    CityLandmark.CantonTower to listOf("广州", "guangzhou", "羊城", "广州塔", "小蛮腰"),
    CityLandmark.WildGoosePagoda to listOf("西安", "xian", "大雁塔", "长安"),
    CityLandmark.YellowCraneTower to listOf("武汉", "wuhan", "黄鹤楼"),
    CityLandmark.PandaBamboo to listOf("成都", "chengdu", "蓉城", "熊猫基地"),
)

/**
 * 按行程的「目的地」字段匹配地标；匹配不到（绝大多数小目的地）就返回 null。
 * 中文别名按包含匹配；英文别名按单词匹配，避免 `xian` 误伤 `xianggang` 这类拼写。
 */
fun landmarkForDestination(destination: String?): CityLandmark? {
    val raw = destination?.trim()?.lowercase().orEmpty()
    if (raw.isEmpty()) return null
    val words = raw.split(Regex("[^a-z]+")).filter { it.isNotBlank() }
    val compact = raw.replace(Regex("[\\s'’·._-]"), "")
    return cityLandmarkAliases.firstOrNull { (_, aliases) ->
        aliases.any { alias ->
            if (alias.any { it.code > 127 }) {
                raw.contains(alias)
            } else {
                words.contains(alias) || compact == alias
            }
        }
    }?.first
}

/** 给行程封面用的一幅 100 x 100 单位的手绘小景，颜色都带透明度以融进青绿渐变底。 */
@Composable
fun CityLandmarkArt(landmark: CityLandmark, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val unit = size.minDimension / 100f
        val left = (size.width - 100f * unit) / 2f
        val top = (size.height - 100f * unit) / 2f
        withTransform({
            translate(left = left, top = top)
            scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero)
        }) {
            when (landmark) {
                CityLandmark.WestLake -> drawWestLake()
                CityLandmark.TempleOfHeaven -> drawTempleOfHeaven()
                CityLandmark.OrientalPearl -> drawOrientalPearl()
                CityLandmark.CantonTower -> drawCantonTower()
                CityLandmark.WildGoosePagoda -> drawWildGoosePagoda()
                CityLandmark.YellowCraneTower -> drawYellowCraneTower()
                CityLandmark.PandaBamboo -> drawPandaBamboo()
            }
        }
    }
}

// ---------------- 配色（全部是封面青绿底上的暖色 / 浅色，半透明叠出层次） ----------------

private val ArtCream = Color(0xFFFFFAF0)
private val ArtGold = Color(0xFFFFD28C)
private val ArtWarmRoof = Color(0xFFF4CE7C)
private val ArtMint = Color(0xFFA9E8D3)
private val ArtPink = Color(0xFFFFC7D2)
private val ArtDeepTeal = Color(0xFF0B585C)
private val ArtInk = Color(0xFF103F42)

private fun DrawScope.artLine(
    color: Color,
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    width: Float = 1.8f,
    alpha: Float = 1f,
) {
    drawLine(
        color = color.copy(alpha = alpha),
        start = Offset(x1, y1),
        end = Offset(x2, y2),
        strokeWidth = width,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.artStroke(path: Path, color: Color, width: Float = 1.8f, alpha: Float = 1f) {
    drawPath(
        path = path,
        color = color.copy(alpha = alpha),
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.artFill(path: Path, color: Color, alpha: Float = 1f) {
    drawPath(path = path, color = color.copy(alpha = alpha))
}

private fun DrawScope.artCircle(color: Color, x: Float, y: Float, radius: Float, alpha: Float = 1f) {
    drawCircle(color = color.copy(alpha = alpha), radius = radius, center = Offset(x, y))
}

private fun DrawScope.artOval(
    color: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    alpha: Float = 1f,
) {
    drawOval(
        color = color.copy(alpha = alpha),
        topLeft = Offset(left, top),
        size = Size(width, height),
    )
}

private fun DrawScope.artRect(
    color: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    alpha: Float = 1f,
    radius: Float = 0f,
) {
    if (radius > 0f) {
        drawRoundRect(
            color = color.copy(alpha = alpha),
            topLeft = Offset(left, top),
            size = Size(width, height),
            cornerRadius = CornerRadius(radius, radius),
        )
    } else {
        drawRect(
            color = color.copy(alpha = alpha),
            topLeft = Offset(left, top),
            size = Size(width, height),
        )
    }
}

/**
 * 带飞檐的屋顶剪影。
 * @param halfBottom 檐口半宽
 * @param halfTop 屋脊半宽
 * @param tipLift 檐角上翘量（黄鹤楼更明显）
 */
private fun DrawScope.flaredRoof(
    cx: Float,
    baseY: Float,
    halfBottom: Float,
    halfTop: Float,
    height: Float,
    color: Color,
    alpha: Float,
    tipLift: Float = 0f,
) {
    val path = Path().apply {
        moveTo(cx - halfBottom, baseY - tipLift)
        quadraticTo(cx - halfBottom * 0.62f, baseY - 1.4f, cx - halfTop, baseY - height)
        lineTo(cx + halfTop, baseY - height)
        quadraticTo(cx + halfBottom * 0.62f, baseY - 1.4f, cx + halfBottom, baseY - tipLift)
        quadraticTo(cx, baseY - 2.2f, cx - halfBottom, baseY - tipLift)
        close()
    }
    artFill(path, color, alpha)
}

// ---------------- 杭州 · 西湖 ----------------

private fun DrawScope.drawWestLake() {
    // 暖色夕阳与一层柔光
    artCircle(ArtGold, 25f, 22f, 13f, 0.14f)
    artCircle(ArtGold, 25f, 22f, 8.2f, 0.95f)

    // 两重远山，用低透明暖白叠出湖上的薄雾
    val backHill = Path().apply {
        moveTo(0f, 69f)
        cubicTo(12f, 58f, 24f, 58f, 36f, 62f)
        cubicTo(46f, 50f, 62f, 47f, 73f, 55f)
        cubicTo(83f, 51f, 94f, 54f, 100f, 61f)
        quadraticTo(52f, 87f, 0f, 69f)
        close()
    }
    artFill(backHill, ArtCream, 0.10f)
    val frontHill = Path().apply {
        moveTo(0f, 73f)
        cubicTo(14f, 62f, 28f, 69f, 42f, 67f)
        cubicTo(56f, 59f, 74f, 60f, 100f, 69f)
        quadraticTo(52f, 92f, 0f, 73f)
        close()
    }
    artFill(frontHill, ArtCream, 0.12f)

    // 左上角的垂柳
    artStroke(Path().apply { moveTo(0f, 3f); quadraticTo(8f, 11f, 6f, 26f) }, ArtMint, 1.1f, 0.50f)
    artStroke(Path().apply { moveTo(5f, 0f); quadraticTo(12f, 10f, 11f, 22f) }, ArtMint, 1.0f, 0.40f)
    artStroke(Path().apply { moveTo(12f, 0f); quadraticTo(17f, 7f, 16f, 15f) }, ArtMint, 0.9f, 0.30f)
    artLine(ArtMint, 6f, 11f, 3.8f, 14.5f, 0.9f, 0.45f)
    artLine(ArtMint, 6.6f, 17f, 4.4f, 20.5f, 0.9f, 0.38f)
    artLine(ArtMint, 10.6f, 9f, 13.4f, 11.6f, 0.8f, 0.35f)

    // 两只飞鸟
    artStroke(Path().apply { moveTo(42f, 17.5f); quadraticTo(45f, 14.4f, 48f, 17f); quadraticTo(51f, 13.6f, 54.6f, 15.8f) }, ArtCream, 1.0f, 0.55f)

    // 雷峰塔：五层剪影，立在山脊上
    val cx = 78f
    artLine(ArtCream, cx, 27f, cx, 17.5f, 1.2f, 0.85f)
    artCircle(ArtGold, cx, 16.3f, 1.5f, 0.95f)
    for (i in 0..4) {
        val baseY = 62f - i * 7.3f
        val half = 11.2f - i * 1.45f
        artRect(ArtCream, cx - half * 0.48f, baseY - 4.9f, half * 0.96f, 5.1f, 0.55f)
        val roof = Path().apply {
            moveTo(cx - half - 1.3f, baseY - 0.4f)
            quadraticTo(cx - half * 0.72f, baseY - 1.2f, cx - half * 0.38f, baseY - 4.7f)
            lineTo(cx + half * 0.38f, baseY - 4.7f)
            quadraticTo(cx + half * 0.72f, baseY - 1.2f, cx + half + 1.3f, baseY - 0.4f)
            quadraticTo(cx, baseY - 1.9f, cx - half - 1.3f, baseY - 0.4f)
            close()
        }
        artFill(roof, ArtCream, 0.92f)
    }

    // 断桥：一弯石拱，水里还有它的浅影
    artStroke(Path().apply { moveTo(6f, 83f); quadraticTo(30f, 99f, 54f, 83f) }, ArtCream, 1.8f, 0.18f)
    val bridge = Path().apply { moveTo(4f, 80f); quadraticTo(30f, 59f, 56f, 80f) }
    artStroke(bridge, ArtCream, 2.6f, 0.92f)
    val rail = Path().apply { moveTo(8f, 77f); quadraticTo(30f, 58.5f, 52f, 77f) }
    artStroke(rail, ArtCream, 1.0f, 0.55f)

    // 湖面的几道水纹
    artLine(ArtCream, 4f, 86f, 22f, 86f, 1.1f, 0.32f)
    artLine(ArtCream, 28f, 86f, 38f, 86f, 1.1f, 0.22f)
    artLine(ArtCream, 62f, 88f, 78f, 88f, 1.1f, 0.30f)
    artLine(ArtCream, 84f, 91f, 96f, 91f, 1.0f, 0.22f)
    artLine(ArtCream, 46f, 92f, 58f, 92f, 1.0f, 0.22f)
    artLine(ArtCream, 6f, 94f, 18f, 94f, 1.0f, 0.20f)
    artLine(ArtCream, 66f, 96f, 84f, 96f, 1.0f, 0.18f)

    // 荷叶与一朵荷花
    artOval(ArtMint, 36f, 88f, 20f, 5.2f, 0.50f)
    artOval(ArtMint, 53f, 93f, 15f, 4.2f, 0.38f)
    artOval(ArtMint, 74f, 93f, 15f, 4.4f, 0.40f)
    artLine(ArtMint, 34f, 88f, 34f, 82.5f, 1.1f, 0.80f)
    val petalCenter = Path().apply {
        moveTo(34f, 83f)
        cubicTo(30.4f, 80.4f, 31.2f, 76.3f, 34f, 74.4f)
        cubicTo(36.8f, 76.3f, 37.6f, 80.4f, 34f, 83f)
        close()
    }
    artFill(petalCenter, ArtPink, 0.95f)
    val petalLeft = Path().apply {
        moveTo(33.2f, 83f)
        cubicTo(29f, 82.6f, 26.6f, 80f, 27.3f, 77.3f)
        cubicTo(30.2f, 78.1f, 32.4f, 80.4f, 33.2f, 83f)
        close()
    }
    artFill(petalLeft, ArtPink, 0.78f)
    val petalRight = Path().apply {
        moveTo(34.8f, 83f)
        cubicTo(39f, 82.6f, 41.4f, 80f, 40.7f, 77.3f)
        cubicTo(37.8f, 78.1f, 35.6f, 80.4f, 34.8f, 83f)
        close()
    }
    artFill(petalRight, ArtPink, 0.78f)
}

// ---------------- 北京 · 天坛祈年殿 ----------------

private fun DrawScope.drawTempleOfHeaven() {
    // 朝阳与淡云
    artCircle(ArtGold, 22f, 21f, 12f, 0.14f)
    artCircle(ArtGold, 22f, 21f, 8f, 0.95f)
    artLine(ArtCream, 4f, 35f, 24f, 35f, 1.4f, 0.22f)
    artLine(ArtCream, 10f, 40f, 32f, 40f, 1.2f, 0.16f)
    artStroke(Path().apply { moveTo(79f, 20f); quadraticTo(82f, 17f, 85f, 19.6f); quadraticTo(88f, 16.6f, 92f, 19f) }, ArtCream, 1.0f, 0.55f)

    // 三层汉白玉台基
    artOval(ArtCream, 1f, 80f, 98f, 15f, 0.12f)
    artRect(ArtCream, 28f, 85f, 58f, 5f, 0.28f, radius = 1.5f)
    artRect(ArtCream, 32f, 81f, 50f, 4.5f, 0.34f, radius = 1.4f)
    artLine(ArtCream, 48f, 84f, 62f, 84f, 1f, 0.55f)
    artLine(ArtCream, 50f, 87f, 60f, 87f, 1f, 0.50f)
    artLine(ArtCream, 44f, 82f, 66f, 82f, 0.9f, 0.38f)

    // 三层殿身与三重檐
    val cx = 55f
    artRect(ArtCream, cx - 18f, 63f, 36f, 19f, 0.52f, radius = 1.2f)
    artRect(ArtCream, cx - 13f, 48f, 26f, 11f, 0.52f, radius = 1.2f)
    artRect(ArtCream, cx - 9f, 35f, 18f, 11f, 0.52f, radius = 1.2f)
    flaredRoof(cx, 66f, 27f, 10.5f, 10.5f, ArtCream, 0.94f, tipLift = 0.8f)
    flaredRoof(cx, 52f, 20.5f, 8.5f, 9f, ArtCream, 0.94f, tipLift = 0.8f)
    flaredRoof(cx, 41f, 15f, 5.5f, 8f, ArtCream, 0.95f, tipLift = 0.8f)

    // 鎏金宝顶
    artLine(ArtCream, cx, 33.5f, cx, 22f, 1.7f, 0.92f)
    artCircle(ArtGold, cx, 20.6f, 2.1f, 0.96f)
    artCircle(ArtGold, cx, 25f, 1.3f, 0.80f)
}

// ---------------- 上海 · 东方明珠 ----------------

private fun DrawScope.drawOrientalPearl() {
    artCircle(ArtGold, 24f, 21f, 12.5f, 0.14f)
    artCircle(ArtGold, 24f, 21f, 8f, 0.95f)

    // 远处陆家嘴的楼群剪影
    val blocks = listOf(
        floatArrayOf(2f, 82f, 6f, 9f),
        floatArrayOf(9f, 78f, 5f, 13f),
        floatArrayOf(15f, 84f, 5f, 7f),
        floatArrayOf(82f, 80f, 7f, 11f),
        floatArrayOf(90f, 77f, 4f, 14f),
        floatArrayOf(95f, 82f, 4f, 9f),
    )
    for (b in blocks) artRect(ArtCream, b[0], b[1], b[2], b[3], 0.13f, radius = 0.6f)

    // 黄浦江的水纹
    artLine(ArtCream, 4f, 92f, 22f, 92f, 1.1f, 0.28f)
    artLine(ArtCream, 28f, 92f, 38f, 92f, 1.1f, 0.18f)
    artLine(ArtCream, 70f, 94f, 88f, 94f, 1.1f, 0.26f)
    artLine(ArtCream, 10f, 96f, 26f, 96f, 1.0f, 0.20f)
    artLine(ArtCream, 80f, 97f, 96f, 97f, 1.0f, 0.20f)

    val cx = 56f
    // 三脚支撑与底部中心柱
    artLine(ArtCream, cx - 4.5f, 74f, cx - 18f, 89f, 2.4f, 0.72f)
    artLine(ArtCream, cx + 4.5f, 74f, cx + 18f, 89f, 2.4f, 0.72f)
    artLine(ArtCream, cx, 75f, cx, 89f, 2f, 0.52f)
    // 塔身
    artLine(ArtCream, cx, 30f, cx, 76f, 3.2f, 0.85f)
    // 三颗球体（暖白，比纯白多一点日落色）
    val warm = Color(0xFFFFE8C4)
    artCircle(warm, cx, 68f, 10.5f, 0.95f)
    artCircle(warm, cx, 47f, 7.2f, 0.95f)
    artCircle(warm, cx, 32f, 4.2f, 0.95f)
    // 球体上的观景环带，用透出来的青绿勾一小段弧
    drawArc(
        color = ArtDeepTeal.copy(alpha = 0.24f),
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(cx - 10.5f, 68f - 10.5f),
        size = Size(21f, 21f),
        style = Stroke(width = 1.1f, cap = StrokeCap.Round),
    )
    drawArc(
        color = ArtDeepTeal.copy(alpha = 0.22f),
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(cx - 7.2f, 47f - 7.2f),
        size = Size(14.4f, 14.4f),
        style = Stroke(width = 1.0f, cap = StrokeCap.Round),
    )
    // 天线与塔尖
    artLine(ArtCream, cx, 28f, cx, 9f, 1.5f, 0.90f)
    artCircle(ArtGold, cx, 8.5f, 1.6f, 0.95f)
}

// ---------------- 广州 · 广州塔 ----------------

private fun DrawScope.drawCantonTower() {
    artCircle(ArtGold, 24f, 21f, 12.5f, 0.14f)
    artCircle(ArtGold, 24f, 21f, 8f, 0.95f)

    // 珠江
    artLine(ArtCream, 4f, 92f, 24f, 92f, 1.1f, 0.30f)
    artLine(ArtCream, 30f, 92f, 42f, 92f, 1.1f, 0.20f)
    artLine(ArtCream, 70f, 94f, 90f, 94f, 1.1f, 0.28f)
    artLine(ArtCream, 8f, 96f, 24f, 96f, 1.0f, 0.20f)
    artLine(ArtCream, 76f, 97f, 94f, 97f, 1.0f, 0.20f)

    val cx = 56f
    // 「小蛮腰」：两端宽、中间收腰的塔身
    val tower = Path().apply {
        moveTo(cx - 13f, 88f)
        cubicTo(cx - 8.8f, 79f, cx - 4.4f, 69f, cx - 4.2f, 58f)
        cubicTo(cx - 4f, 48f, cx - 6.4f, 38f, cx - 8f, 26f)
        lineTo(cx + 8f, 26f)
        cubicTo(cx + 6.4f, 38f, cx + 4f, 48f, cx + 4.2f, 58f)
        cubicTo(cx + 4.4f, 69f, cx + 8.8f, 79f, cx + 13f, 88f)
        close()
    }
    drawPath(tower, ArtCream.copy(alpha = 0.93f))
    // 镂空网格只画在塔身内部
    clipPath(tower) {
        for (i in -2..2) {
            val line = Path().apply {
                moveTo(cx + i * 2.6f, 24f)
                quadraticTo(cx + i * 1.25f, 58f, cx + i * 3.7f, 89f)
            }
            drawPath(
                path = line,
                color = ArtDeepTeal.copy(alpha = 0.22f),
                style = Stroke(width = 0.85f, cap = StrokeCap.Round),
            )
        }
        for (y in listOf(34f, 43f, 52f, 63f, 71f, 79f, 85f)) {
            drawLine(
                color = ArtDeepTeal.copy(alpha = 0.16f),
                start = Offset(cx - 17f, y),
                end = Offset(cx + 17f, y),
                strokeWidth = 0.8f,
            )
        }
    }
    // 塔顶天线
    artLine(ArtCream, cx, 27f, cx, 9f, 1.5f, 0.92f)
    artCircle(ArtGold, cx, 8.5f, 1.6f, 0.95f)
    artLine(ArtCream, cx - 8f, 26f, cx + 8f, 26f, 1.8f, 0.95f)
}

// ---------------- 西安 · 大雁塔 ----------------

private fun DrawScope.drawWildGoosePagoda() {
    artCircle(ArtGold, 24f, 20f, 12f, 0.14f)
    artCircle(ArtGold, 24f, 20f, 7.6f, 0.95f)
    artStroke(Path().apply { moveTo(44f, 13.5f); quadraticTo(47f, 10.6f, 50f, 13f); quadraticTo(53f, 10f, 56.4f, 12.2f) }, ArtCream, 1.0f, 0.50f)

    // 远处低矮的唐长安城墙与垛口
    artRect(ArtCream, 0f, 83f, 100f, 6f, 0.12f)
    var x = 2f
    while (x < 98f) {
        artRect(ArtCream, x, 80.6f, 5.4f, 3f, 0.12f, radius = 0.4f)
        x += 10f
    }

    val cx = 54f
    // 台基
    artRect(ArtCream, cx - 22f, 84f, 44f, 5.5f, 0.30f, radius = 1.6f)

    // 七层方塔：一层层叠起的墙身与出檐
    val tiers = 7
    val tierH = 7.15f
    val baseY = 84f
    for (i in 0 until tiers) {
        val bottom = baseY - i * tierH
        val half = 15.5f - i * 0.85f
        artRect(ArtCream, cx - half * 0.80f, bottom - tierH + 1.6f, half * 1.6f, tierH - 1.6f, 0.58f)
        artRect(ArtCream, cx - half - 1.5f, bottom - tierH, (half + 1.5f) * 2f, 1.9f, 0.94f, radius = 0.7f)
    }
    // 底层拱门
    artRect(ArtDeepTeal, cx - 2.6f, 78f, 5.2f, 8.2f, 0.30f, radius = 2.2f)

    // 塔刹
    artLine(ArtCream, cx, baseY - tiers * tierH, cx, 19f, 1.6f, 0.90f)
    artCircle(ArtGold, cx, 18f, 1.8f, 0.95f)

    // 几只北归的大雁
    artStroke(Path().apply { moveTo(72f, 24f); lineTo(75.5f, 21f); lineTo(79f, 24f) }, ArtCream, 1.1f, 0.55f)
    artStroke(Path().apply { moveTo(80f, 16.5f); lineTo(83f, 14f); lineTo(86f, 16.5f) }, ArtCream, 1.0f, 0.48f)
    artStroke(Path().apply { moveTo(87f, 25f); lineTo(90f, 22.6f); lineTo(93f, 25f) }, ArtCream, 1.0f, 0.42f)
}

// ---------------- 武汉 · 黄鹤楼 ----------------

private fun DrawScope.drawYellowCraneTower() {
    artCircle(ArtGold, 23f, 21f, 12.5f, 0.14f)
    artCircle(ArtGold, 23f, 21f, 8f, 0.95f)

    // 江上的云气与远处的飞鸟
    artLine(ArtCream, 38f, 16f, 52f, 16f, 1.4f, 0.22f)
    artLine(ArtCream, 43f, 21f, 62f, 21f, 1.2f, 0.14f)
    artStroke(Path().apply { moveTo(76f, 22f); quadraticTo(80f, 17f, 84f, 21f); quadraticTo(87f, 17.5f, 90f, 21.5f) }, ArtCream, 1.2f, 0.58f)
    artStroke(Path().apply { moveTo(69f, 29f); lineTo(72f, 26.6f); lineTo(75f, 29f) }, ArtCream, 1.0f, 0.45f)

    val cx = 55f
    // 蛇山与长江水纹
    val mound = Path().apply {
        moveTo(18f, 90f)
        cubicTo(30f, 80f, 44f, 84f, 55f, 86f)
        cubicTo(68f, 80f, 80f, 82f, 92f, 90f)
        lineTo(92f, 93f)
        lineTo(18f, 93f)
        close()
    }
    artFill(mound, ArtCream, 0.12f)
    artLine(ArtCream, 4f, 92f, 20f, 92f, 1.1f, 0.26f)
    artLine(ArtCream, 78f, 94f, 96f, 94f, 1.1f, 0.26f)
    artLine(ArtCream, 10f, 96.5f, 30f, 96.5f, 1.0f, 0.18f)
    artLine(ArtCream, 66f, 97f, 86f, 97f, 1.0f, 0.18f)

    // 台基与四层楼身
    artRect(ArtCream, 36f, 82f, 38f, 5f, 0.30f, radius = 1.5f)
    artRect(ArtCream, cx - 13f, 67f, 26f, 16f, 0.54f, radius = 1.0f)
    artRect(ArtCream, cx - 10.5f, 52f, 21f, 12f, 0.54f, radius = 1.0f)
    artRect(ArtCream, cx - 8f, 40f, 16f, 10f, 0.54f, radius = 1.0f)
    artRect(ArtCream, cx - 5.5f, 31f, 11f, 9f, 0.54f, radius = 1.0f)

    // 底层拱门与小窗
    artRect(ArtDeepTeal, cx - 2.8f, 74f, 5.6f, 9f, 0.30f, radius = 2.4f)
    artRect(ArtDeepTeal, cx - 7.2f, 58f, 2.4f, 4.2f, 0.24f, radius = 0.9f)
    artRect(ArtDeepTeal, cx + 4.8f, 58f, 2.4f, 4.2f, 0.24f, radius = 0.9f)

    // 四重鎏金飞檐（檐角上翘）
    flaredRoof(cx, 72f, 24f, 11f, 9.5f, ArtWarmRoof, 0.92f, tipLift = 2.2f)
    flaredRoof(cx, 58f, 19f, 8.7f, 8.8f, ArtWarmRoof, 0.94f, tipLift = 2.0f)
    flaredRoof(cx, 47f, 14.5f, 6f, 8f, ArtWarmRoof, 0.95f, tipLift = 1.9f)
    flaredRoof(cx, 38f, 10.5f, 2.8f, 7.2f, ArtWarmRoof, 0.96f, tipLift = 1.8f)

    // 宝顶
    artLine(ArtWarmRoof, cx, 31.5f, cx, 22f, 1.7f, 0.92f)
    artCircle(ArtGold, cx, 21f, 2f, 0.98f)
}

// ---------------- 成都 · 熊猫与竹子 ----------------

private fun DrawScope.drawPandaBamboo() {
    artCircle(ArtGold, 22f, 20f, 11f, 0.13f)
    artCircle(ArtGold, 22f, 20f, 6.8f, 0.92f)

    // 三根竹子
    artLine(ArtMint, 15f, 92f, 12f, 16f, 2.6f, 0.55f)
    artLine(ArtMint, 23f, 93f, 24f, 26f, 1.9f, 0.42f)
    artLine(ArtMint, 86f, 92f, 88f, 22f, 2.4f, 0.50f)
    // 竹节
    listOf(
        Triple(12.4f, 30f, 2.8f), Triple(12.9f, 48f, 2.8f), Triple(13.5f, 66f, 2.8f), Triple(14.2f, 80f, 2.8f),
        Triple(23.8f, 36f, 2.0f), Triple(23.5f, 56f, 2.0f), Triple(23.1f, 76f, 2.0f),
        Triple(87.7f, 30f, 2.6f), Triple(87.1f, 48f, 2.6f), Triple(86.5f, 66f, 2.6f),
    ).forEach { (x, y, half) -> artLine(ArtMint, x - half, y, x + half, y, 0.9f, 0.68f) }

    fun bambooLeaf(x: Float, y: Float, dx: Float, dy: Float, alpha: Float) {
        val leaf = Path().apply {
            moveTo(x, y)
            quadraticTo(x + dx * 0.45f, y + dy * 0.15f - 2.2f, x + dx, y + dy)
            quadraticTo(x + dx * 0.45f, y + dy * 0.80f + 1.8f, x, y)
            close()
        }
        drawPath(leaf, ArtMint.copy(alpha = alpha))
    }
    bambooLeaf(12f, 26f, -9f, -4f, 0.55f)
    bambooLeaf(13f, 34f, 8f, 3f, 0.48f)
    bambooLeaf(11f, 44f, -8f, -3f, 0.42f)
    bambooLeaf(24f, 34f, 8f, -4f, 0.42f)
    bambooLeaf(12f, 60f, 8f, 3f, 0.38f)
    bambooLeaf(87f, 28f, 9f, 3f, 0.50f)
    bambooLeaf(87f, 38f, -8f, -3f, 0.42f)
    bambooLeaf(86f, 54f, 8f, 4f, 0.38f)
    bambooLeaf(88f, 16f, -7f, -4f, 0.45f)

    val cx = 55f
    val cy = 56f
    // 耳朵在头后面
    artCircle(ArtInk, 38f, 35f, 8.6f, 0.96f)
    artCircle(ArtInk, 72f, 35f, 8.6f, 0.96f)
    // 圆滚滚的暖白脑袋
    artCircle(ArtCream, cx, cy, 23f, 0.97f)

    // 斜斜的八字黑眼圈
    rotate(degrees = -22f, pivot = Offset(46f, 55f)) {
        drawOval(ArtInk.copy(alpha = 0.95f), topLeft = Offset(40.5f, 47f), size = Size(11f, 15f))
    }
    rotate(degrees = 22f, pivot = Offset(64f, 55f)) {
        drawOval(ArtInk.copy(alpha = 0.95f), topLeft = Offset(58.5f, 47f), size = Size(11f, 15f))
    }
    // 眼睛里的两点亮光
    artCircle(ArtCream, 46.8f, 53.5f, 1.9f, 0.95f)
    artCircle(ArtCream, 63.2f, 53.5f, 1.9f, 0.95f)

    // 腮红
    artCircle(ArtPink, 38.5f, 66.5f, 3f, 0.35f)
    artCircle(ArtPink, 71.5f, 66.5f, 3f, 0.35f)

    // 鼻子
    val nose = Path().apply {
        moveTo(50.5f, 63.2f)
        quadraticTo(55f, 61f, 59.5f, 63.2f)
        quadraticTo(58.6f, 67.2f, 55f, 67.8f)
        quadraticTo(51.4f, 67.2f, 50.5f, 63.2f)
        close()
    }
    artFill(nose, ArtInk, 0.90f)
    // 微笑的小嘴
    val mouth = Path().apply {
        moveTo(55f, 67.8f)
        quadraticTo(55f, 71f, 51f, 71.6f)
        moveTo(55f, 67.8f)
        quadraticTo(55f, 71f, 59f, 71.6f)
    }
    artStroke(mouth, ArtInk, 1.3f, 0.65f)
}
