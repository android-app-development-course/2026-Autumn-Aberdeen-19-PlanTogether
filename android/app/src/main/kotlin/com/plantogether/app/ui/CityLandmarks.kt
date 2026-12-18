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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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

    /** 重庆：洪崖洞层叠的吊脚楼灯火。 */
    Hongyadong("重庆"),

    /** 天津：永乐桥上的天津之眼摩天轮。 */
    TianjinEye("天津"),

    /** 南京：明城墙、城楼与秦淮画舫、梅花。 */
    NanjingCityWall("南京"),

    /** 苏州：粉墙黛瓦里的园林月洞门。 */
    SuzhouGarden("苏州"),

    /** 长沙：岳麓山爱晚亭与枫叶。 */
    AiwanPavilion("长沙"),

    /** 哈尔滨：圣索菲亚教堂的洋葱顶。 */
    SaintSophia("哈尔滨"),

    /** 青岛：栈桥尽头的回澜阁。 */
    ZhanqiaoPavilion("青岛"),

    /** 厦门：海边的双子帆塔。 */
    XiamenTwinSails("厦门"),

    /** 桂林：漓江边的象鼻山。 */
    ElephantTrunkHill("桂林"),

    /** 拉萨：红山上的布达拉宫。 */
    PotalaPalace("拉萨"),

    /** 河北：赵州桥的一弯石拱。 */
    ZhaozhouBridge("河北"),

    /** 山西：恒山脚下的悬空寺。 */
    HangingTemple("山西"),

    /** 内蒙古：草原上的蒙古包与羊群。 */
    GrasslandYurt("内蒙古"),

    /** 辽宁：沈阳故宫大政殿。 */
    ShenyangPalace("辽宁"),

    /** 吉林：长白山天池。 */
    ChangbaiLake("吉林"),

    /** 安徽：黄山迎客松。 */
    HuangshanPine("安徽"),

    /** 江西：赣江边的滕王阁。 */
    TengwangPavilion("江西"),

    /** 河南：龙门石窟的卢舍那大佛。 */
    LongmenGrottoes("河南"),

    /** 海南：椰风海韵的沙滩。 */
    HainanIsland("海南"),

    /** 贵州：黄果树瀑布。 */
    HuangguoshuWaterfall("贵州"),

    /** 云南：苍山洱海间的崇圣寺三塔。 */
    DaliPagodas("云南"),

    /** 甘肃：敦煌鸣沙山下的月牙泉。 */
    CrescentLake("甘肃"),

    /** 青海：青海湖、雪山与油菜花。 */
    QinghaiLake("青海"),

    /** 宁夏：贺兰山下的西夏王陵。 */
    WesternXiaTombs("宁夏"),

    /** 新疆：天山天池与雪峰云杉。 */
    TianshanLake("新疆"),

    /** 香港：维多利亚港天际线与红帆船。 */
    VictoriaHarbour("香港"),

    /** 澳门：大三巴牌坊。 */
    RuinsOfStPauls("澳门"),

    /** 台湾：台北 101。 */
    Taipei101("台湾"),
}

private val cityLandmarkAliases: List<Pair<CityLandmark, List<String>>> = listOf(
    CityLandmark.WestLake to listOf("杭州", "hangzhou", "浙江", "zhejiang", "西湖", "westlake"),
    CityLandmark.TempleOfHeaven to listOf("北京", "beijing", "天坛"),
    CityLandmark.OrientalPearl to listOf("上海", "shanghai", "东方明珠"),
    CityLandmark.CantonTower to listOf("广州", "guangzhou", "广东", "guangdong", "羊城", "广州塔", "小蛮腰"),
    CityLandmark.WildGoosePagoda to listOf("西安", "xian", "陕西", "shaanxi", "大雁塔", "长安"),
    CityLandmark.YellowCraneTower to listOf("武汉", "wuhan", "湖北", "hubei", "黄鹤楼"),
    CityLandmark.PandaBamboo to listOf("成都", "chengdu", "四川", "sichuan", "蓉城", "熊猫基地"),
    CityLandmark.Hongyadong to listOf("重庆", "chongqing", "洪崖洞"),
    CityLandmark.TianjinEye to listOf("天津", "tianjin", "天津之眼", "津门"),
    CityLandmark.NanjingCityWall to listOf("南京", "nanjing", "江苏", "jiangsu", "金陵", "夫子庙", "秦淮河"),
    CityLandmark.SuzhouGarden to listOf("苏州", "suzhou", "姑苏", "拙政园", "虎丘"),
    CityLandmark.AiwanPavilion to listOf("长沙", "changsha", "湖南", "hunan", "星城", "爱晚亭", "岳麓山"),
    CityLandmark.SaintSophia to listOf("哈尔滨", "harbin", "黑龙江", "heilongjiang", "冰城", "圣索菲亚", "索菲亚教堂"),
    CityLandmark.ZhanqiaoPavilion to listOf("青岛", "qingdao", "山东", "shandong", "济南", "jinan", "岛城", "栈桥", "五四广场"),
    CityLandmark.XiamenTwinSails to listOf("厦门", "xiamen", "福建", "fujian", "福州", "fuzhou", "鹭岛", "鼓浪屿", "世茂海峡"),
    CityLandmark.ElephantTrunkHill to listOf("桂林", "guilin", "广西", "guangxi", "南宁", "nanning", "象鼻山", "漓江"),
    CityLandmark.PotalaPalace to listOf("拉萨", "lhasa", "西藏", "xizang", "tibet", "布达拉宫", "日光城"),
    // 第三批：补齐全 34 个省级行政区（含省名、省会/首府与代表地标）
        CityLandmark.ZhaozhouBridge to listOf("河北", "hebei", "石家庄", "shijiazhuang", "赵州桥", "zhaozhou", "赵县", "正定"),
    CityLandmark.HangingTemple to listOf("山西", "shanxi", "太原", "taiyuan", "大同", "datong", "悬空寺", "恒山"),
    CityLandmark.GrasslandYurt to listOf(
        "内蒙古", "内蒙", "neimenggu", "呼和浩特", "hohhot", "呼伦贝尔", "hulunbuir", "锡林郭勒", "锡林浩特",
        "鄂尔多斯", "ordos", "包头", "baotou", "赤峰", "chifeng", "乌兰察布", "巴彦淖尔", "通辽", "阿拉善",
        "满洲里", "阿尔山", "额济纳",
    ),
    CityLandmark.ShenyangPalace to listOf("辽宁", "liaoning", "沈阳", "shenyang", "沈阳故宫", "大政殿", "盛京"),
    CityLandmark.ChangbaiLake to listOf(
        "吉林", "jilin", "长春", "changchun", "长白山", "长白山天池", "延边", "延吉", "yanji", "通化", "白山",
    ),
    CityLandmark.HuangshanPine to listOf("安徽", "anhui", "合肥", "hefei", "黄山", "huangshan", "黄山风景区", "迎客松", "宏村", "徽州"),
    CityLandmark.TengwangPavilion to listOf("江西", "jiangxi", "南昌", "nanchang", "滕王阁", "景德镇", "婺源", "上饶"),
    CityLandmark.LongmenGrottoes to listOf("河南", "henan", "郑州", "zhengzhou", "洛阳", "luoyang", "龙门石窟", "少林寺", "开封", "kaifeng"),
    CityLandmark.HainanIsland to listOf(
        "海南", "hainan", "海南岛", "三亚", "sanya", "海口", "haikou", "万宁", "陵水", "琼海", "天涯海角", "亚龙湾",
    ),
    CityLandmark.HuangguoshuWaterfall to listOf("贵州", "guizhou", "贵阳", "guiyang", "安顺", "anshun", "黄果树", "黄果树瀑布", "荔波", "黔东南", "西江千户苗寨"),
    CityLandmark.DaliPagodas to listOf("云南", "yunnan", "昆明", "kunming", "大理", "dali", "崇圣寺三塔", "洱海", "丽江", "lijiang", "玉龙雪山", "香格里拉"),
    CityLandmark.CrescentLake to listOf("甘肃", "gansu", "兰州", "lanzhou", "敦煌", "dunhuang", "月牙泉", "鸣沙山", "莫高窟", "嘉峪关", "张掖"),
    CityLandmark.QinghaiLake to listOf("青海", "qinghai", "西宁", "xining", "青海湖", "茶卡盐湖", "茶卡", "格尔木", "玉树", "海东"),
    CityLandmark.WesternXiaTombs to listOf("宁夏", "ningxia", "银川", "yinchuan", "西夏王陵", "西夏陵", "沙湖", "中卫", "沙坡头", "石嘴山", "吴忠", "固原"),
    CityLandmark.TianshanLake to listOf(
        "新疆", "xinjiang", "乌鲁木齐", "urumqi", "天山", "天山天池", "伊犁", "ili", "喀什", "kashgar", "阿勒泰", "altay",
        "喀纳斯", "赛里木湖", "那拉提", "吐鲁番", "turpan",
    ),
    CityLandmark.VictoriaHarbour to listOf(
        "香港", "香港特别行政区", "hongkong", "xianggang", "维多利亚港", "维港", "尖沙咀", "中环", "铜锣湾", "港岛", "香港岛", "新界",
    ),
    CityLandmark.RuinsOfStPauls to listOf("澳门", "澳门特别行政区", "macau", "macao", "大三巴", "大三巴牌坊", "路氹", "氹仔"),
    CityLandmark.Taipei101 to listOf(
        "台湾", "台灣", "台湾省", "taiwan", "台北", "台北101", "taipei", "新北", "桃园", "台中", "台南", "高雄", "kaohsiung",
        "基隆", "花莲", "台东", "宜兰", "垦丁", "阿里山", "日月潭",
    ),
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
                CityLandmark.Hongyadong -> drawHongyadong()
                CityLandmark.TianjinEye -> drawTianjinEye()
                CityLandmark.NanjingCityWall -> drawNanjingCityWall()
                CityLandmark.SuzhouGarden -> drawSuzhouGarden()
                CityLandmark.AiwanPavilion -> drawAiwanPavilion()
                CityLandmark.SaintSophia -> drawSaintSophia()
                CityLandmark.ZhanqiaoPavilion -> drawZhanqiaoPavilion()
                CityLandmark.XiamenTwinSails -> drawXiamenTwinSails()
                CityLandmark.ElephantTrunkHill -> drawElephantTrunkHill()
                CityLandmark.PotalaPalace -> drawPotalaPalace()
                CityLandmark.ZhaozhouBridge -> drawZhaozhouBridge()
                CityLandmark.HangingTemple -> drawHangingTemple()
                CityLandmark.GrasslandYurt -> drawGrasslandYurt()
                CityLandmark.ShenyangPalace -> drawShenyangPalace()
                CityLandmark.ChangbaiLake -> drawChangbaiLake()
                CityLandmark.HuangshanPine -> drawHuangshanPine()
                CityLandmark.TengwangPavilion -> drawTengwangPavilion()
                CityLandmark.HainanIsland -> drawHainanIsland()
                CityLandmark.HuangguoshuWaterfall -> drawHuangguoshuWaterfall()
                CityLandmark.DaliPagodas -> drawDaliPagodas()
                CityLandmark.CrescentLake -> drawCrescentLake()
                CityLandmark.QinghaiLake -> drawQinghaiLake()
                CityLandmark.WesternXiaTombs -> drawWesternXiaTombs()
                CityLandmark.TianshanLake -> drawTianshanLake()
                CityLandmark.VictoriaHarbour -> drawVictoriaHarbour()
                CityLandmark.RuinsOfStPauls -> drawRuinsOfStPauls()
                CityLandmark.Taipei101 -> drawTaipei101()
                CityLandmark.LongmenGrottoes -> drawLongmenGrottoes()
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
private val ArtCoral = Color(0xFFF0A184)
private val ArtLake = Color(0xFF93D9E2)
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

// ---------------- 重庆 · 洪崖洞 ----------------

private fun DrawScope.drawHongyadong() {
    // 山城夜色：一轮明月和几颗星
    artCircle(ArtGold, 20f, 20f, 11f, 0.12f)
    artCircle(ArtCream, 20f, 20f, 6.2f, 0.92f)
    listOf(
        Triple(72f, 15f, 1.0f), Triple(82f, 24f, 0.8f), Triple(92f, 14f, 0.7f),
        Triple(62f, 10f, 0.7f), Triple(8f, 44f, 0.7f),
    ).forEach { (x, y, radius) -> artCircle(ArtCream, x, y, radius, 0.55f) }

    // 远处山城的轮廓
    val ridge = Path().apply {
        moveTo(0f, 88f)
        cubicTo(14f, 78f, 26f, 80f, 36f, 72f)
        cubicTo(50f, 60f, 66f, 66f, 78f, 58f)
        cubicTo(88f, 54f, 96f, 60f, 100f, 65f)
        lineTo(100f, 92f)
        lineTo(0f, 92f)
        close()
    }
    artFill(ridge, ArtCream, 0.08f)

    // 洪崖洞：从下到上四重吊脚楼，飞檐一层层收窄
    artRect(ArtCream, 16f, 72f, 74f, 16f, 0.30f, radius = 1.2f)
    for (y in listOf(77f, 82f)) {
        for (x in listOf(22f, 34f, 46f, 58f, 70f, 80f)) {
            artRect(ArtGold, x, y, 4f, 3.2f, 0.86f, radius = 0.4f)
        }
    }
    flaredRoof(53f, 73.5f, 40f, 30f, 7f, ArtWarmRoof, 0.90f, tipLift = 1.8f)

    artRect(ArtCream, 25f, 56f, 56f, 12f, 0.38f, radius = 1.1f)
    for (y in listOf(60f, 64f)) {
        for (x in listOf(30f, 40f, 50f, 60f, 70f)) {
            artRect(ArtGold, x, y, 3.6f, 2.8f, 0.80f, radius = 0.4f)
        }
    }
    flaredRoof(53f, 57.5f, 32f, 22f, 6.5f, ArtWarmRoof, 0.92f, tipLift = 1.6f)

    artRect(ArtCream, 34f, 43f, 38f, 10f, 0.46f, radius = 1f)
    for (y in listOf(46f, 49.5f)) {
        for (x in listOf(38f, 47f, 56f, 65f)) {
            artRect(ArtGold, x, y, 3.2f, 2.4f, 0.86f, radius = 0.35f)
        }
    }
    flaredRoof(53f, 44.5f, 24f, 15f, 6f, ArtWarmRoof, 0.94f, tipLift = 1.4f)

    artRect(ArtCream, 44f, 33f, 18f, 7f, 0.55f, radius = 0.8f)
    flaredRoof(53f, 34f, 15f, 6f, 6f, ArtWarmRoof, 0.96f, tipLift = 1.4f)
    artLine(ArtCream, 53f, 28f, 53f, 23f, 1.4f, 0.9f)
    artCircle(ArtGold, 53f, 22f, 1.4f, 0.95f)

    // 吊脚楼的木柱与嘉陵江的水纹、灯影
    artLine(ArtCream, 22f, 88f, 17f, 95f, 1.4f, 0.45f)
    artLine(ArtCream, 84f, 88f, 89f, 95f, 1.4f, 0.45f)
    artLine(ArtCream, 40f, 88f, 40f, 93f, 1.1f, 0.30f)
    artLine(ArtCream, 66f, 88f, 66f, 93f, 1.1f, 0.30f)
    artLine(ArtGold, 8f, 93f, 20f, 93f, 1.0f, 0.35f)
    artLine(ArtGold, 30f, 93f, 46f, 93f, 1.0f, 0.30f)
    artLine(ArtCream, 52f, 95.5f, 72f, 95.5f, 1.0f, 0.24f)
    artLine(ArtGold, 80f, 93f, 96f, 93f, 1.0f, 0.32f)
    artLine(ArtCream, 8f, 97f, 28f, 97f, 1.0f, 0.20f)
}

// ---------------- 天津 · 天津之眼 ----------------

private fun DrawScope.drawTianjinEye() {
    artCircle(ArtGold, 21f, 20f, 12f, 0.14f)
    artCircle(ArtGold, 21f, 20f, 7.8f, 0.94f)
    artStroke(Path().apply { moveTo(4f, 33f); lineTo(22f, 33f) }, ArtCream, 1.2f, 0.22f)
    artStroke(Path().apply { moveTo(12f, 38f); lineTo(30f, 38f) }, ArtCream, 1.0f, 0.16f)
    artStroke(
        Path().apply { moveTo(76f, 18f); quadraticTo(79f, 15f, 82f, 17.6f); quadraticTo(85f, 14.6f, 89f, 17f) },
        ArtCream, 1.0f, 0.55f,
    )

    // 海河上的永乐桥桥面与桥拱
    artRect(ArtCream, 12f, 80.5f, 86f, 3f, 0.50f, radius = 1f)
    artLine(ArtCream, 12f, 80f, 98f, 80f, 1.2f, 0.42f)
    artStroke(Path().apply { moveTo(24f, 83.5f); quadraticTo(58f, 106f, 92f, 83.5f) }, ArtCream, 2.2f, 0.50f)
    artStroke(Path().apply { moveTo(32f, 83.5f); quadraticTo(58f, 97f, 84f, 83.5f) }, ArtCream, 0.9f, 0.30f)
    for (x in listOf(20f, 34f, 46f, 70f, 82f, 94f)) {
        artCircle(ArtDeepTeal, x, 85.5f, 1.3f, 0.35f)
    }

    // 摩天轮
    val cx = 58f
    val cy = 43f
    val r = 27.5f
    for (i in 0 until 16) {
        val angle = i * (PI.toFloat() / 8f)
        val ex = cx + cos(angle) * r
        val ey = cy + sin(angle) * r
        artLine(ArtCream, cx, cy, ex, ey, if (i % 2 == 0) 0.9f else 0.6f, if (i % 2 == 0) 0.34f else 0.20f)
    }
    drawCircle(ArtCream.copy(alpha = 0.88f), r, Offset(cx, cy), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
    drawCircle(ArtCream.copy(alpha = 0.40f), r - 4f, Offset(cx, cy), style = Stroke(width = 0.8f))
    for (i in 0 until 16) {
        val angle = i * (PI.toFloat() / 8f)
        val ex = cx + cos(angle) * r
        val ey = cy + sin(angle) * r
        val gold = i % 2 == 0
        artCircle(if (gold) ArtGold else ArtCream, ex, ey, 1.9f, if (gold) 0.95f else 0.80f)
    }
    // 轮轴与 A 形支架
    artLine(ArtCream, cx - 2f, cy + 1f, 37f, 80f, 2.2f, 0.72f)
    artLine(ArtCream, cx + 2f, cy + 1f, 79f, 80f, 2.2f, 0.72f)
    artLine(ArtCream, 45f, 66f, 71f, 66f, 1.2f, 0.40f)
    artCircle(ArtGold, cx, cy, 3.2f, 0.96f)
    artCircle(ArtCream, cx, cy, 1.2f, 0.85f)

    // 河面水纹
    artLine(ArtCream, 6f, 91f, 26f, 91f, 1.1f, 0.28f)
    artLine(ArtCream, 34f, 94f, 52f, 94f, 1.0f, 0.22f)
    artLine(ArtCream, 66f, 92f, 88f, 92f, 1.1f, 0.26f)
    artLine(ArtCream, 18f, 96f, 38f, 96f, 1.0f, 0.18f)
    artLine(ArtCream, 74f, 96.5f, 96f, 96.5f, 1.0f, 0.20f)
}

// ---------------- 南京 · 明城墙与秦淮 ----------------

private fun DrawScope.drawNanjingCityWall() {
    artCircle(ArtGold, 82f, 19f, 11f, 0.13f)
    artCircle(ArtGold, 82f, 19f, 6.8f, 0.93f)

    // 南京市花——梅花，从左上角探出来
    artStroke(Path().apply { moveTo(2f, 41f); cubicTo(12f, 34f, 22f, 30f, 34f, 24f) }, ArtCream, 1.3f, 0.55f)
    fun blossom(x: Float, y: Float, size: Float, alpha: Float) {
        for (i in 0 until 5) {
            val angle = i * (2f * PI.toFloat() / 5f) - PI.toFloat() / 2f
            artCircle(ArtPink, x + cos(angle) * size, y + sin(angle) * size, size * 0.78f, alpha)
        }
        artCircle(ArtGold, x, y, size * 0.58f, 0.95f)
    }
    blossom(17f, 34f, 3.4f, 0.85f)
    blossom(31f, 25f, 2.8f, 0.75f)
    blossom(10f, 38f, 2.2f, 0.65f)

    // 城墙与垛口
    artRect(ArtCream, 4f, 64f, 92f, 23f, 0.36f, radius = 1f)
    for (y in listOf(70.5f, 77.5f, 83f)) artLine(ArtCream, 8f, y, 92f, y, 0.7f, 0.18f)
    for (x in listOf(6f, 17f, 28f, 39f, 50f, 61f, 72f, 83f)) {
        artRect(ArtCream, x, 59.2f, 7.2f, 5.4f, 0.56f, radius = 0.8f)
    }

    // 城门洞：深色的拱形门洞
    val gate = Path().apply {
        moveTo(46f, 87f)
        lineTo(46f, 77f)
        quadraticTo(54f, 65.5f, 62f, 77f)
        lineTo(62f, 87f)
        close()
    }
    artFill(gate, ArtDeepTeal, 0.62f)
    artStroke(gate, ArtCream, 1.0f, 0.35f)

    // 城楼：两层重檐
    artRect(ArtCream, 38f, 50f, 32f, 13f, 0.58f, radius = 1f)
    for (x in listOf(42f, 50f, 58f, 65f)) artRect(ArtDeepTeal, x, 54f, 3.6f, 6.5f, 0.50f, radius = 0.8f)
    flaredRoof(54f, 51f, 23f, 13f, 8f, ArtCream, 0.95f, tipLift = 1.4f)
    artRect(ArtCream, 44f, 37f, 20f, 10f, 0.62f, radius = 0.8f)
    for (x in listOf(47.5f, 56.5f)) artRect(ArtDeepTeal, x, 40.5f, 3.4f, 5.2f, 0.48f, radius = 0.8f)
    flaredRoof(54f, 38f, 16f, 8f, 7.5f, ArtCream, 0.96f, tipLift = 1.3f)
    artLine(ArtCream, 54f, 31f, 54f, 25f, 1.4f, 0.9f)
    artCircle(ArtGold, 54f, 24f, 1.6f, 0.95f)

    // 秦淮河上的小画舫与水纹
    val hull = Path().apply { moveTo(10f, 91f); quadraticTo(21f, 97f, 32f, 91f); close() }
    artFill(hull, ArtWarmRoof, 0.55f)
    artRect(ArtCream, 16f, 87.5f, 10f, 3.6f, 0.45f, radius = 0.8f)
    artLine(ArtGold, 40f, 92f, 56f, 92f, 1.0f, 0.30f)
    artLine(ArtCream, 62f, 94f, 84f, 94f, 1.0f, 0.25f)
    artLine(ArtCream, 44f, 96f, 70f, 96f, 1.0f, 0.18f)
    artLine(ArtCream, 80f, 91f, 96f, 91f, 1.0f, 0.25f)
}

// ---------------- 苏州 · 园林月洞门 ----------------

private fun DrawScope.drawSuzhouGarden() {
    artCircle(ArtGold, 20f, 20f, 11f, 0.12f)
    artCircle(ArtGold, 20f, 20f, 6.8f, 0.92f)

    // 粉墙：顶部微微拱起
    val wall = Path().apply {
        moveTo(12f, 88f)
        lineTo(12f, 44f)
        quadraticTo(50f, 37f, 88f, 44f)
        lineTo(88f, 88f)
        close()
    }
    artFill(wall, ArtCream, 0.42f)

    // 黛瓦压顶：深色瓦带 + 一排瓦当
    val cap = Path().apply {
        moveTo(8f, 42f)
        quadraticTo(50f, 33f, 92f, 42f)
        lineTo(92f, 46.5f)
        quadraticTo(50f, 38f, 8f, 46.5f)
        close()
    }
    artFill(cap, ArtDeepTeal, 0.66f)
    for (i in 0..11) {
        val x = 10.5f + i * 7.2f
        val t = ((x - 8f) / 84f).coerceIn(0f, 1f)
        val y = 46.5f - 17f * t * (1f - t) - 1.2f
        artCircle(ArtCream, x, y, 1.15f, 0.32f)
    }

    // 月洞门：深色的圆洞里望见一座小亭、竹叶和一轮月
    val gateX = 50f
    val gateY = 68f
    val gateR = 18.5f
    artCircle(ArtDeepTeal, gateX, gateY, gateR, 0.78f)
    drawCircle(ArtCream.copy(alpha = 0.88f), gateR, Offset(gateX, gateY), style = Stroke(width = 2.4f))
    drawCircle(ArtCream.copy(alpha = 0.35f), gateR - 3f, Offset(gateX, gateY), style = Stroke(width = 0.8f))

    // 洞里的月与竹
    artCircle(ArtGold, 57.5f, 58f, 3.2f, 0.90f)
    artLine(ArtMint, 39f, 83f, 40.5f, 57f, 1.5f, 0.52f)
    artLine(ArtMint, 40f, 65f, 35.5f, 61.5f, 1.1f, 0.55f)
    artLine(ArtMint, 40f, 71f, 36f, 68.5f, 1.1f, 0.48f)
    artLine(ArtMint, 40f, 61f, 43.5f, 58f, 1.1f, 0.50f)
    artLine(ArtMint, 40f, 76f, 44f, 73f, 1.0f, 0.40f)

    // 洞里的亭：飞檐 + 柱子 + 台基
    flaredRoof(54f, 70f, 11f, 4f, 6f, ArtWarmRoof, 0.94f, tipLift = 1.2f)
    artLine(ArtCream, 48f, 70f, 48f, 82f, 1.4f, 0.72f)
    artLine(ArtCream, 60f, 70f, 60f, 82f, 1.4f, 0.72f)
    artLine(ArtCream, 54f, 70f, 54f, 82f, 0.9f, 0.38f)
    artLine(ArtCream, 47f, 82f, 61f, 82f, 1.2f, 0.55f)
    artLine(ArtCream, 46f, 83.5f, 62f, 83.5f, 0.9f, 0.35f)
    artCircle(ArtGold, 49.5f, 77.5f, 1.3f, 0.78f)
    artCircle(ArtGold, 58.5f, 77.5f, 1.3f, 0.78f)

    // 墙外右侧的一枝竹影
    artLine(ArtMint, 92f, 88f, 94.5f, 58f, 1.6f, 0.48f)
    artLine(ArtMint, 93.5f, 70f, 89.5f, 66f, 1.1f, 0.45f)
    artLine(ArtMint, 93f, 78f, 97f, 73.5f, 1.1f, 0.42f)
    artLine(ArtMint, 94f, 63f, 90.5f, 59f, 1.0f, 0.42f)

    // 墙脚与石阶
    artLine(ArtCream, 10f, 88f, 90f, 88f, 1.3f, 0.30f)
    artOval(ArtCream, 34f, 88f, 32f, 3f, 0.22f)
    artLine(ArtCream, 8f, 93f, 30f, 93f, 1.0f, 0.20f)
    artLine(ArtCream, 68f, 94f, 90f, 94f, 1.0f, 0.20f)
}

// ---------------- 长沙 · 爱晚亭 ----------------

private fun DrawScope.drawAiwanPavilion() {
    artCircle(ArtGold, 20f, 21f, 12f, 0.13f)
    artCircle(ArtGold, 20f, 21f, 7.6f, 0.93f)

    // 枫叶：用旋转的椭圆当叶片
    fun mapleLeaf(x: Float, y: Float, degrees: Float, size: Float, color: Color, alpha: Float) {
        rotate(degrees = degrees, pivot = Offset(x, y)) {
            drawOval(color.copy(alpha = alpha), topLeft = Offset(x - size, y - size * 0.56f), size = Size(size * 2f, size * 1.12f))
            artLine(color, x - size * 0.7f, y, x + size * 0.6f, y, 0.7f, alpha * 0.65f)
        }
    }
    artStroke(Path().apply { moveTo(2f, 31f); quadraticTo(14f, 21f, 32f, 16f) }, ArtCream, 1.3f, 0.55f)
    mapleLeaf(15f, 25f, -32f, 3.4f, ArtPink, 0.88f)
    mapleLeaf(25f, 19f, 18f, 3.0f, ArtGold, 0.90f)
    mapleLeaf(9f, 29f, -52f, 2.6f, ArtCoral, 0.85f)
    mapleLeaf(33f, 15f, 34f, 2.4f, ArtPink, 0.75f)
    mapleLeaf(16f, 48f, -24f, 2.8f, ArtGold, 0.72f)
    mapleLeaf(86f, 31f, 42f, 3.2f, ArtCoral, 0.82f)
    mapleLeaf(78f, 50f, -36f, 2.6f, ArtGold, 0.76f)
    mapleLeaf(91f, 58f, 52f, 2.8f, ArtPink, 0.80f)
    mapleLeaf(69f, 23f, -46f, 2.4f, ArtPink, 0.70f)

    // 小山包
    artOval(ArtMint, 4f, 82f, 92f, 14f, 0.14f)
    artOval(ArtCream, 22f, 86f, 64f, 8f, 0.13f)

    // 台基与台阶
    artRect(ArtCream, 27f, 82f, 54f, 5f, 0.34f, radius = 1.2f)
    artLine(ArtCream, 25f, 86f, 83f, 86f, 1.2f, 0.40f)
    artLine(ArtCream, 20f, 89f, 88f, 89f, 1.1f, 0.25f)

    // 四根朱漆柱与栏杆
    artLine(ArtCoral, 37f, 64f, 37f, 83f, 2.4f, 0.90f)
    artLine(ArtCoral, 71f, 64f, 71f, 83f, 2.4f, 0.90f)
    artLine(ArtCoral, 46f, 64f, 46f, 82f, 2.0f, 0.72f)
    artLine(ArtCoral, 62f, 64f, 62f, 82f, 2.0f, 0.72f)
    artLine(ArtCream, 37f, 80f, 71f, 80f, 1.3f, 0.58f)
    artLine(ArtCream, 48f, 80f, 48f, 83f, 0.9f, 0.40f)
    artLine(ArtCream, 54f, 80f, 54f, 83f, 0.9f, 0.40f)
    artLine(ArtCream, 60f, 80f, 60f, 83f, 0.9f, 0.40f)

    // 重檐：爱晚亭的红柱绿瓦，这里用暖金屋顶配青绿底
    flaredRoof(54f, 66f, 28f, 15f, 9f, ArtWarmRoof, 0.94f, tipLift = 2.2f)
    artRect(ArtCream, 42f, 53f, 24f, 7f, 0.56f, radius = 0.8f)
    for (x in listOf(46f, 52f, 58f)) artRect(ArtDeepTeal, x, 55f, 2.4f, 3.4f, 0.38f, radius = 0.6f)
    flaredRoof(54f, 53f, 18f, 6f, 8f, ArtWarmRoof, 0.96f, tipLift = 2.0f)
    artLine(ArtCream, 54f, 45f, 54f, 36f, 1.6f, 0.95f)
    artCircle(ArtGold, 54f, 35f, 1.8f, 0.96f)

    // 飞檐下的两盏小灯笼
    artLine(ArtCream, 32f, 64f, 32f, 68f, 1.0f, 0.55f)
    artCircle(ArtGold, 32f, 70f, 1.9f, 0.92f)
    artLine(ArtCream, 76f, 64f, 76f, 68f, 1.0f, 0.55f)
    artCircle(ArtGold, 76f, 70f, 1.9f, 0.92f)
}

// ---------------- 哈尔滨 · 圣索菲亚教堂 ----------------

private fun DrawScope.drawSaintSophia() {
    artCircle(ArtGold, 20f, 18f, 10f, 0.11f)
    artCircle(ArtGold, 20f, 18f, 6f, 0.88f)
    listOf(
        Triple(74f, 16f, 1.1f), Triple(84f, 26f, 0.8f), Triple(92f, 38f, 0.8f),
        Triple(12f, 46f, 0.7f), Triple(60f, 12f, 0.8f), Triple(36f, 20f, 0.7f),
    ).forEach { (x, y, radius) -> artCircle(ArtCream, x, y, radius, 0.55f) }

    // 洋葱顶
    fun onion(cx: Float, tipY: Float, s: Float, alpha: Float) {
        val p = Path().apply {
            moveTo(cx, tipY)
            cubicTo(cx - 3f * s, tipY + 5f * s, cx - 11f * s, tipY + 12f * s, cx - 11f * s, tipY + 19f * s)
            cubicTo(cx - 11f * s, tipY + 25f * s, cx - 4f * s, tipY + 26f * s, cx - 3.5f * s, tipY + 30f * s)
            lineTo(cx + 3.5f * s, tipY + 30f * s)
            cubicTo(cx + 4f * s, tipY + 26f * s, cx + 11f * s, tipY + 25f * s, cx + 11f * s, tipY + 19f * s)
            cubicTo(cx + 11f * s, tipY + 12f * s, cx + 3f * s, tipY + 5f * s, cx, tipY)
            close()
        }
        artFill(p, ArtWarmRoof, alpha)
        artStroke(
            Path().apply {
                moveTo(cx - 6f * s, tipY + 20f * s)
                quadraticTo(cx - 4f * s, tipY + 14f * s, cx - 1.5f * s, tipY + 10f * s)
            },
            ArtCream, 0.9f * s + 0.3f, 0.40f,
        )
    }

    // 两翼与钟楼式侧塔
    artRect(ArtCream, 20f, 70f, 16f, 18f, 0.36f, radius = 1f)
    artRect(ArtCream, 64f, 70f, 16f, 18f, 0.36f, radius = 1f)
    for (y in listOf(74f, 79f, 84f)) {
        artLine(ArtCream, 22f, y, 34f, y, 0.7f, 0.22f)
        artLine(ArtCream, 66f, y, 78f, y, 0.7f, 0.22f)
    }
    onion(28f, 53f, 0.5f, 0.84f)
    onion(72f, 53f, 0.5f, 0.84f)
    artLine(ArtGold, 28f, 47f, 28f, 53f, 1.2f, 0.90f)
    artLine(ArtGold, 25.6f, 49.4f, 30.4f, 49.4f, 1.1f, 0.90f)
    artLine(ArtGold, 72f, 47f, 72f, 53f, 1.2f, 0.90f)
    artLine(ArtGold, 69.6f, 49.4f, 74.4f, 49.4f, 1.1f, 0.90f)

    // 中央鼓座、砖墙与主洋葱顶
    artRect(ArtCream, 43f, 46f, 14f, 12f, 0.55f, radius = 1f)
    artRect(ArtCream, 36f, 56f, 28f, 32f, 0.52f, radius = 1.5f)
    for (y in listOf(61f, 68f, 75f, 82f)) artLine(ArtCream, 37f, y, 63f, y, 0.6f, 0.16f)

    // 拱窗与大门
    fun archWindow(x: Float, yTop: Float, w: Float, h: Float, color: Color, alpha: Float) {
        val p = Path().apply {
            moveTo(x, yTop + h)
            lineTo(x, yTop + w * 0.55f)
            quadraticTo(x, yTop, x + w / 2f, yTop)
            quadraticTo(x + w, yTop, x + w, yTop + w * 0.55f)
            lineTo(x + w, yTop + h)
            close()
        }
        artFill(p, color, alpha)
    }
    archWindow(38.5f, 64f, 4.8f, 15f, ArtDeepTeal, 0.56f)
    archWindow(56.7f, 64f, 4.8f, 15f, ArtDeepTeal, 0.56f)
    archWindow(45f, 72f, 10f, 16f, ArtDeepTeal, 0.62f)
    archWindow(44.6f, 49f, 3.2f, 6f, ArtDeepTeal, 0.44f)
    archWindow(48.4f, 49f, 3.2f, 6f, ArtDeepTeal, 0.44f)
    archWindow(52.2f, 49f, 3.2f, 6f, ArtDeepTeal, 0.44f)

    onion(50f, 18f, 1.05f, 0.96f)
    // 主穹顶上的十字架
    artLine(ArtGold, 50f, 8f, 50f, 19f, 1.5f, 0.95f)
    artLine(ArtGold, 45.5f, 12.5f, 54.5f, 12.5f, 1.5f, 0.95f)

    // 雪地
    artOval(ArtCream, 8f, 86f, 84f, 8f, 0.14f)
    artLine(ArtCream, 12f, 92f, 32f, 92f, 1.0f, 0.22f)
    artLine(ArtCream, 68f, 93f, 90f, 93f, 1.0f, 0.22f)
}

// ---------------- 青岛 · 栈桥回澜阁 ----------------

private fun DrawScope.drawZhanqiaoPavilion() {
    artCircle(ArtGold, 22f, 21f, 12f, 0.13f)
    artCircle(ArtGold, 22f, 21f, 7.6f, 0.94f)

    fun gull(x: Float, y: Float, s: Float, alpha: Float) {
        val p = Path().apply {
            moveTo(x - 4f * s, y)
            quadraticTo(x - 2f * s, y - 2.6f * s, x, y - 0.3f * s)
            quadraticTo(x + 2f * s, y - 2.6f * s, x + 4f * s, y)
        }
        artStroke(p, ArtCream, 1.0f, alpha)
    }
    gull(74f, 20f, 1.0f, 0.55f)
    gull(84f, 28f, 0.8f, 0.45f)
    gull(64f, 30f, 0.7f, 0.40f)

    // 栈桥：长长的桥面从岸边一直伸到回澜阁
    artRect(ArtCream, 4f, 80f, 92f, 2.4f, 0.28f, radius = 0.8f)
    artLine(ArtCream, 4f, 82f, 96f, 82f, 2.6f, 0.45f)
    for (x in listOf(10f, 22f, 34f, 46f, 58f, 70f, 82f, 92f)) artLine(ArtCream, x, 82f, x, 89f, 1.5f, 0.30f)

    val cx = 58f
    // 台基与两层八角楼身
    artRect(ArtCream, 36f, 78f, 44f, 4f, 0.40f, radius = 1.2f)
    artLine(ArtCream, 34f, 81.5f, 82f, 81.5f, 1.0f, 0.45f)
    artRect(ArtCream, 43f, 61f, 30f, 18f, 0.50f, radius = 1f)
    for (x in listOf(48f, 64f, 70f)) artRect(ArtDeepTeal, x, 67f, 4f, 8f, 0.38f, radius = 2f)
    artRect(ArtDeepTeal, 53.5f, 68f, 9f, 11f, 0.55f, radius = 2f)
    artRect(ArtCream, 48f, 48f, 20f, 11f, 0.55f, radius = 0.8f)
    for (x in listOf(52f, 57f, 62f)) artRect(ArtDeepTeal, x, 52f, 2.6f, 4.6f, 0.38f, radius = 1f)

    flaredRoof(cx, 63f, 26f, 14f, 8.5f, ArtWarmRoof, 0.93f, tipLift = 1.6f)
    flaredRoof(cx, 49f, 18f, 6f, 8.5f, ArtWarmRoof, 0.96f, tipLift = 1.8f)
    artLine(ArtCream, cx, 40f, cx, 32f, 1.5f, 0.90f)
    artCircle(ArtGold, cx, 31f, 1.7f, 0.96f)
    artCircle(ArtGold, 40f, 64f, 1.5f, 0.90f)
    artCircle(ArtGold, 76f, 64f, 1.5f, 0.90f)

    // 海面的波纹
    artStroke(
        Path().apply { moveTo(4f, 91f); quadraticTo(12f, 88f, 20f, 91f); quadraticTo(28f, 94f, 36f, 91f) },
        ArtMint, 1.2f, 0.45f,
    )
    artStroke(
        Path().apply { moveTo(62f, 92f); quadraticTo(70f, 89f, 78f, 92f); quadraticTo(86f, 95f, 94f, 92f) },
        ArtMint, 1.2f, 0.45f,
    )
    artLine(ArtCream, 8f, 95f, 30f, 95f, 1.0f, 0.24f)
    artLine(ArtCream, 70f, 96f, 94f, 96f, 1.0f, 0.22f)
}

// ---------------- 厦门 · 双子帆塔 ----------------

private fun DrawScope.drawXiamenTwinSails() {
    artCircle(ArtGold, 21f, 20f, 12f, 0.13f)
    artCircle(ArtGold, 21f, 20f, 7.8f, 0.94f)
    artStroke(
        Path().apply { moveTo(72f, 19f); quadraticTo(75f, 16f, 78f, 18.6f); quadraticTo(81f, 15.6f, 85f, 18f) },
        ArtCream, 1.0f, 0.55f,
    )
    artStroke(
        Path().apply { moveTo(82f, 30f); quadraticTo(84f, 28f, 86f, 29.8f); quadraticTo(88f, 27.8f, 91f, 29.4f) },
        ArtCream, 0.9f, 0.42f,
    )

    // 远处的鼓浪屿岛影
    artOval(ArtCream, 0f, 70f, 26f, 13f, 0.10f)
    artOval(ArtCream, 8f, 73f, 20f, 9f, 0.12f)

    // 世茂双子塔：像两片迎风的船帆
    val left = Path().apply {
        moveTo(30f, 88f)
        cubicTo(32f, 72f, 38f, 46f, 48f, 22f)
        cubicTo(49f, 44f, 50f, 68f, 52f, 88f)
        close()
    }
    artFill(left, ArtCream, 0.88f)
    clipPath(left) {
        for (i in 0..12) {
            val y = 28f + i * 4.8f
            artLine(ArtDeepTeal, 28f, y, 56f, y, 0.7f, 0.16f)
        }
    }
    val right = Path().apply {
        moveTo(56f, 88f)
        cubicTo(56f, 70f, 60f, 48f, 69f, 28f)
        cubicTo(70f, 48f, 73f, 70f, 78f, 88f)
        close()
    }
    artFill(right, ArtGold, 0.82f)
    clipPath(right) {
        for (i in 0..12) {
            val y = 32f + i * 4.6f
            artLine(ArtDeepTeal, 54f, y, 81f, y, 0.7f, 0.16f)
        }
    }
    // 塔尖的桅杆
    artLine(ArtCream, 48f, 24f, 48f, 16f, 1.1f, 0.80f)
    artLine(ArtCream, 69f, 30f, 69f, 22f, 1.1f, 0.80f)

    // 基座、海面和一艘小帆船
    artRect(ArtCream, 24f, 86f, 62f, 4f, 0.30f, radius = 1.2f)
    artLine(ArtCream, 6f, 92f, 28f, 92f, 1.1f, 0.28f)
    artLine(ArtCream, 34f, 95f, 56f, 95f, 1.0f, 0.22f)
    artLine(ArtCream, 64f, 92f, 90f, 92f, 1.1f, 0.26f)
    artLine(ArtCream, 72f, 96f, 96f, 96f, 1.0f, 0.20f)
    artLine(ArtCream, 10f, 92f, 25f, 92f, 1.5f, 0.55f)
    artLine(ArtCream, 18f, 92f, 18f, 84f, 1.0f, 0.55f)
    val sail = Path().apply { moveTo(18f, 84f); lineTo(18f, 91f); lineTo(25f, 91f); close() }
    artFill(sail, ArtWarmRoof, 0.58f)
}

// ---------------- 桂林 · 象鼻山 ----------------

private fun DrawScope.drawElephantTrunkHill() {
    artCircle(ArtGold, 21f, 19f, 11f, 0.13f)
    artCircle(ArtGold, 21f, 19f, 7.4f, 0.94f)
    artStroke(
        Path().apply { moveTo(74f, 17f); quadraticTo(77f, 14f, 80f, 16.6f); quadraticTo(83f, 13.6f, 87f, 16f) },
        ArtCream, 1.0f, 0.55f,
    )

    // 远处的小峰林
    val far = Path().apply {
        moveTo(38f, 76f)
        cubicTo(46f, 60f, 54f, 56f, 62f, 58f)
        cubicTo(66f, 44f, 74f, 40f, 80f, 44f)
        cubicTo(88f, 46f, 92f, 58f, 96f, 64f)
        lineTo(96f, 86f)
        lineTo(38f, 86f)
        close()
    }
    artFill(far, ArtCream, 0.10f)

    // 象鼻山：山体像一头把长鼻伸进漓江饮水的大象
    val hill = Path().apply {
        moveTo(96f, 87f)
        cubicTo(94f, 74f, 89f, 62f, 78f, 53f)
        cubicTo(68f, 37f, 50f, 33f, 42f, 46f)
        cubicTo(35f, 46f, 30f, 52f, 26f, 60f)
        cubicTo(21f, 68f, 19f, 78f, 17f, 87f)
        cubicTo(16f, 92f, 21f, 94f, 26f, 92f)
        cubicTo(30f, 89f, 31f, 80f, 36f, 72f)
        cubicTo(48f, 82f, 62f, 86f, 96f, 87f)
        close()
    }
    artFill(hill, ArtCream, 0.82f)
    // 山体上的一点青绿肌理
    artStroke(
        Path().apply { moveTo(52f, 48f); quadraticTo(62f, 42f, 74f, 52f) },
        ArtDeepTeal, 1.4f, 0.22f,
    )
    artStroke(
        Path().apply { moveTo(62f, 58f); quadraticTo(72f, 56f, 82f, 66f) },
        ArtDeepTeal, 1.2f, 0.18f,
    )

    // 水月洞：山脚下圆圆的洞，洞口贴着江面
    artCircle(ArtDeepTeal, 47f, 77f, 10f, 0.72f)
    drawCircle(ArtCream.copy(alpha = 0.35f), 10f, Offset(47f, 77f), style = Stroke(width = 1.2f))
    // 洞口里的一弯倒影
    artLine(ArtCream, 42f, 66f, 52f, 66f, 1.1f, 0.22f)

    // 漓江的水纹与一张小竹筏
    artLine(ArtCream, 4f, 90f, 22f, 90f, 1.1f, 0.30f)
    artStroke(
        Path().apply { moveTo(54f, 92f); quadraticTo(62f, 89f, 70f, 92f); quadraticTo(78f, 95f, 86f, 92f) },
        ArtMint, 1.2f, 0.42f,
    )
    artLine(ArtCream, 8f, 95f, 30f, 95f, 1.0f, 0.24f)
    artLine(ArtCream, 60f, 96f, 92f, 96f, 1.0f, 0.24f)
    artLine(ArtWarmRoof, 74f, 93.5f, 90f, 93.5f, 1.6f, 0.60f)
    artLine(ArtCream, 82f, 93.5f, 84f, 88f, 0.9f, 0.50f)
    artLine(ArtCream, 84f, 88f, 88f, 89f, 0.9f, 0.40f)
}

// ---------------- 拉萨 · 布达拉宫 ----------------

private fun DrawScope.drawPotalaPalace() {
    artCircle(ArtGold, 19f, 18f, 11f, 0.12f)
    artCircle(ArtGold, 19f, 18f, 7f, 0.90f)
    // 高原上的白云
    artStroke(
        Path().apply { moveTo(64f, 22f); quadraticTo(70f, 18f, 76f, 21f); quadraticTo(82f, 19f, 88f, 22f) },
        ArtCream, 1.2f, 0.32f,
    )
    artStroke(
        Path().apply { moveTo(72f, 29f); quadraticTo(78f, 26f, 84f, 28.4f) },
        ArtCream, 1.0f, 0.24f,
    )

    // 远处的山影与红山山坡
    artOval(ArtCream, -12f, 58f, 46f, 32f, 0.08f)
    artOval(ArtCream, 68f, 56f, 46f, 34f, 0.08f)
    val hill = Path().apply {
        moveTo(2f, 90f)
        cubicTo(16f, 78f, 28f, 82f, 40f, 76f)
        cubicTo(60f, 70f, 74f, 78f, 98f, 86f)
        lineTo(98f, 93f)
        lineTo(2f, 93f)
        close()
    }
    artFill(hill, ArtCream, 0.12f)
    // 山脚的白宫台基
    artRect(ArtCream, 12f, 87f, 76f, 4f, 0.28f, radius = 1.2f)

    // 两翼白宫：向内收的斜墙
    val leftWing = Path().apply {
        moveTo(18f, 88f)
        lineTo(25f, 60f)
        lineTo(42f, 57f)
        lineTo(44f, 88f)
        close()
    }
    artFill(leftWing, ArtCream, 0.52f)
    val rightWing = Path().apply {
        moveTo(60f, 88f)
        lineTo(62f, 57f)
        lineTo(79f, 60f)
        lineTo(86f, 88f)
        close()
    }
    artFill(rightWing, ArtCream, 0.52f)

    // 中央红宫
    val center = Path().apply {
        moveTo(38f, 88f)
        lineTo(41f, 44f)
        lineTo(59f, 44f)
        lineTo(62f, 88f)
        close()
    }
    artFill(center, ArtCoral, 0.55f)

    // 白宫与红宫上的小窗
    for (y in listOf(64f, 70f, 76f, 82f)) {
        for (x in listOf(26.5f, 32.5f, 38.5f)) artRect(ArtDeepTeal, x, y, 2.6f, 3.4f, 0.42f, radius = 0.5f)
        for (x in listOf(63.5f, 69.5f, 75.5f)) artRect(ArtDeepTeal, x, y, 2.6f, 3.4f, 0.42f, radius = 0.5f)
    }
    for (y in listOf(50f, 56f, 62f, 68f, 74f, 80f)) {
        for (x in listOf(43.2f, 47.4f, 51.6f, 55.8f)) artRect(ArtGold, x, y, 2.4f, 3.2f, 0.78f, radius = 0.4f)
    }

    // 之字形石阶，从山脚一直爬向红宫
    val stairs = Path().apply {
        moveTo(58f, 88f)
        lineTo(50f, 82f)
        lineTo(56f, 76f)
        lineTo(48f, 70f)
        lineTo(52f, 64f)
    }
    artStroke(stairs, ArtCream, 1.4f, 0.42f)

    // 金顶小殿与宝顶
    artRect(ArtCream, 42f, 36f, 16f, 8f, 0.62f, radius = 0.8f)
    flaredRoof(50f, 37f, 12f, 5f, 5.5f, ArtWarmRoof, 0.95f, tipLift = 1.0f)
    flaredRoof(43f, 38f, 7f, 3f, 4.5f, ArtWarmRoof, 0.90f, tipLift = 0.8f)
    flaredRoof(57f, 38f, 7f, 3f, 4.5f, ArtWarmRoof, 0.90f, tipLift = 0.8f)
    artLine(ArtCream, 50f, 30f, 50f, 24f, 1.4f, 0.90f)
    artCircle(ArtGold, 50f, 23.4f, 1.5f, 0.95f)
}

// ---------------- 河北 · 赵州桥 ----------------

private fun DrawScope.drawZhaozhouBridge() {
    // 晨光与远山
    artCircle(ArtGold, 81f, 17f, 10f, 0.14f)
    artCircle(ArtGold, 81f, 17f, 6.2f, 0.95f)
    artStroke(
        Path().apply { moveTo(10f, 22f); quadraticTo(16f, 18f, 22f, 21f); quadraticTo(28f, 17f, 35f, 20f) },
        ArtCream, 1.0f, 0.38f,
    )
    val hills = Path().apply {
        moveTo(0f, 57f)
        cubicTo(15f, 49f, 28f, 50f, 40f, 55f)
        cubicTo(55f, 47f, 73f, 49f, 100f, 55f)
        quadraticTo(50f, 68f, 0f, 57f)
        close()
    }
    artFill(hills, ArtCream, 0.09f)

    // 桥台与主拱：一弯浅石色的大拱托着平缓的桥面
    val arch = Path().apply {
        moveTo(11f, 83f)
        cubicTo(19f, 68f, 31f, 60f, 50f, 59f)
        cubicTo(69f, 60f, 81f, 68f, 89f, 83f)
        lineTo(79f, 83f)
        cubicTo(72f, 72f, 62f, 66f, 50f, 65f)
        cubicTo(38f, 66f, 28f, 72f, 21f, 83f)
        close()
    }
    artFill(arch, ArtCream, 0.84f)
    val leftBase = Path().apply {
        moveTo(3f, 55f); lineTo(22f, 55f); lineTo(24f, 84f); lineTo(3f, 84f); close()
    }
    artFill(leftBase, ArtCream, 0.70f)
    val rightBase = Path().apply {
        moveTo(78f, 55f); lineTo(97f, 55f); lineTo(97f, 84f); lineTo(76f, 84f); close()
    }
    artFill(rightBase, ArtCream, 0.70f)
    // 桥肩上的两个小拱（赵州桥的敞肩拱）
    artStroke(Path().apply { moveTo(25f, 72f); quadraticTo(30f, 62f, 35f, 72f) }, ArtDeepTeal, 1.5f, 0.55f)
    artStroke(Path().apply { moveTo(65f, 72f); quadraticTo(70f, 62f, 75f, 72f) }, ArtDeepTeal, 1.5f, 0.55f)
    // 桥面、栏杆与石柱
    artRect(ArtCream, 3f, 51f, 94f, 5f, 0.95f, radius = 2.2f)
    for (x in listOf(10f, 21f, 32f, 43f, 50f, 57f, 68f, 79f, 90f)) {
        artLine(ArtCream, x, 52f, x, 46.5f, 1.2f, 0.85f)
        artCircle(ArtGold, x, 46f, 1.2f, 0.82f)
    }
    artLine(ArtCream, 7f, 49f, 93f, 49f, 1.1f, 0.45f)
    // 石缝
    artLine(ArtWarmRoof, 30f, 67f, 38f, 63.5f, 0.75f, 0.45f)
    artLine(ArtWarmRoof, 62f, 63.5f, 70f, 67f, 0.75f, 0.45f)
    artLine(ArtWarmRoof, 8f, 70f, 8f, 82f, 0.75f, 0.38f)
    artLine(ArtWarmRoof, 92f, 70f, 92f, 82f, 0.75f, 0.38f)
    // 水纹与倒影
    artLine(ArtCream, 2f, 86f, 98f, 86f, 1.2f, 0.26f)
    artLine(ArtCream, 14f, 90f, 34f, 90f, 1f, 0.30f)
    artLine(ArtCream, 66f, 91f, 86f, 91f, 1f, 0.30f)
    artStroke(Path().apply { moveTo(25f, 89f); quadraticTo(50f, 95f, 75f, 89f) }, ArtCream, 1.1f, 0.30f)
    artOval(ArtGold, 42f, 91f, 16f, 4f, 0.25f)
}

// ---------------- 山西 · 悬空寺 ----------------

private fun DrawScope.drawHangingTemple() {
    // 远山、夕阳与流云
    artCircle(ArtGold, 20f, 18f, 10f, 0.13f)
    artCircle(ArtGold, 20f, 18f, 6f, 0.95f)
    artStroke(
        Path().apply { moveTo(28f, 15f); quadraticTo(33f, 11f, 38f, 14f); quadraticTo(42f, 11f, 46f, 13.5f) },
        ArtCream, 1f, 0.32f,
    )
    val far = Path().apply {
        moveTo(0f, 68f); lineTo(10f, 58f); lineTo(18f, 62f); lineTo(28f, 50f); lineTo(36f, 64f); lineTo(46f, 70f)
        quadraticTo(20f, 90f, 0f, 68f); close()
    }
    artFill(far, ArtCream, 0.07f)
    // 右侧陡峭的恒山崖壁
    val cliff = Path().apply {
        moveTo(30f, 90f)
        cubicTo(40f, 80f, 46f, 65f, 52f, 45f)
        cubicTo(56f, 30f, 66f, 18f, 80f, 12f)
        cubicTo(86f, 10f, 94f, 9f, 100f, 9f)
        lineTo(100f, 90f)
        close()
    }
    artFill(cliff, ArtWarmRoof, 0.22f)
    val cliffShade = Path().apply {
        moveTo(62f, 90f)
        cubicTo(68f, 63f, 70f, 35f, 86f, 14f)
        lineTo(100f, 11f); lineTo(100f, 90f); close()
    }
    artFill(cliffShade, ArtCream, 0.10f)
    artLine(ArtCream, 70f, 24f, 68f, 40f, 0.9f, 0.28f)
    artLine(ArtCream, 78f, 26f, 74f, 48f, 0.9f, 0.24f)
    // 阁楼下的细木柱与斜撑
    for (x in listOf(27f, 34f, 41f, 48f, 55f, 62f, 69f, 73f)) {
        artLine(ArtWarmRoof, x, 60f, x - 1.5f, 70f, 1.1f, 0.68f)
    }
    val walkway = Path().apply { moveTo(22f, 60f); quadraticTo(48f, 55f, 76f, 58f) }
    artStroke(walkway, ArtCream, 1.4f, 0.85f)
    // 三座紧贴崖壁的小殿：左右低、中间高
    // 左殿
    artRect(ArtCream, 24f, 46f, 15f, 14f, 0.72f, radius = 1.0f)
    artLine(ArtCoral, 27f, 47f, 27f, 59f, 1.3f, 0.9f)
    artLine(ArtCoral, 32f, 47f, 32f, 59f, 1.3f, 0.9f)
    artLine(ArtCoral, 37f, 47f, 37f, 59f, 1.3f, 0.9f)
    flaredRoof(31.5f, 47f, 12f, 6f, 5.5f, ArtGold, 0.92f, tipLift = 2.0f)
    flaredRoof(31.5f, 42.5f, 8f, 3.5f, 4.5f, ArtWarmRoof, 0.88f, tipLift = 1.2f)
    // 中殿（最高）
    artRect(ArtCream, 41f, 36f, 20f, 24f, 0.75f, radius = 1.0f)
    for (x in listOf(44.5f, 50f, 55.5f)) artLine(ArtCoral, x, 37f, x, 59f, 1.4f, 0.9f)
    artRect(ArtDeepTeal, 48.5f, 51f, 5f, 8f, 0.55f, radius = 2f)
    flaredRoof(51f, 46f, 16f, 9f, 6f, ArtGold, 0.95f, tipLift = 2.6f)
    flaredRoof(51f, 41f, 11f, 5f, 6.5f, ArtWarmRoof, 0.93f, tipLift = 2.0f)
    artLine(ArtCream, 51f, 34.5f, 51f, 30.5f, 1f, 0.8f)
    // 右殿
    artRect(ArtCream, 62f, 46f, 15f, 14f, 0.70f, radius = 1.0f)
    artLine(ArtCoral, 65f, 47f, 65f, 59f, 1.3f, 0.9f)
    artLine(ArtCoral, 70f, 47f, 70f, 59f, 1.3f, 0.9f)
    artLine(ArtCoral, 75f, 47f, 75f, 59f, 1.3f, 0.9f)
    flaredRoof(69.5f, 47f, 12f, 6f, 5.5f, ArtGold, 0.88f, tipLift = 2.0f)
    flaredRoof(69.5f, 42.5f, 8f, 3.5f, 4.5f, ArtWarmRoof, 0.86f, tipLift = 1.2f)
    // 悬在崖上的小灯笼与山脚水纹
    artCircle(ArtCoral, 46f, 51f, 1.4f, 0.9f)
    artCircle(ArtCoral, 56f, 51f, 1.4f, 0.9f)
    artLine(ArtCream, 0f, 81f, 40f, 81f, 1f, 0.22f)
    artLine(ArtCream, 10f, 86f, 34f, 86f, 1f, 0.22f)
    artLine(ArtCream, 42f, 88f, 92f, 88f, 1.1f, 0.22f)
    artLine(ArtCream, 56f, 92f, 86f, 92f, 1f, 0.2f)
}

// ---------------- 内蒙古 · 草原蒙古包 ----------------

private fun DrawScope.drawGrasslandYurt() {
    // 夕阳、云朵与飞鸟
    artCircle(ArtGold, 78f, 18f, 11f, 0.14f)
    artCircle(ArtGold, 78f, 18f, 6.6f, 0.95f)
    artStroke(
        Path().apply { moveTo(26f, 17f); quadraticTo(36f, 12f, 46f, 16f); quadraticTo(52f, 13f, 58f, 15f) },
        ArtCream, 1.1f, 0.35f,
    )
    artStroke(
        Path().apply { moveTo(50f, 24f); quadraticTo(54f, 21f, 58f, 23f); quadraticTo(62f, 20f, 66f, 22f) },
        ArtCream, 1.0f, 0.45f,
    )
    // 起伏的草原
    val back = Path().apply {
        moveTo(0f, 62f)
        cubicTo(18f, 52f, 34f, 56f, 50f, 60f)
        cubicTo(68f, 53f, 84f, 55f, 100f, 62f)
        lineTo(100f, 90f); lineTo(0f, 90f); close()
    }
    artFill(back, ArtMint, 0.14f)
    val mid = Path().apply {
        moveTo(0f, 72f)
        cubicTo(22f, 62f, 42f, 68f, 62f, 70f)
        cubicTo(78f, 65f, 90f, 67f, 100f, 72f)
        lineTo(100f, 92f); lineTo(0f, 92f); close()
    }
    artFill(mid, ArtMint, 0.11f)
    // 远处的两顶小蒙古包
    artOval(ArtCream, 10f, 58f, 15f, 9f, 0.38f)
    artLine(ArtGold, 17.5f, 58f, 17.5f, 54f, 1f, 0.55f)
    artOval(ArtCream, 78f, 59f, 13f, 8f, 0.32f)
    // 主蒙古包：圆顶、彩带与尖顶
    val dome = Path().apply {
        moveTo(27f, 74f)
        cubicTo(27f, 62f, 36f, 53f, 50f, 53f)
        cubicTo(64f, 53f, 73f, 62f, 73f, 74f)
        close()
    }
    artFill(dome, ArtCream, 0.94f)
    artStroke(Path().apply { moveTo(30f, 67f); quadraticTo(50f, 57f, 70f, 67f) }, ArtGold, 1.5f, 0.8f)
    artStroke(Path().apply { moveTo(27f, 72.5f); quadraticTo(50f, 76f, 73f, 72.5f) }, ArtCoral, 1.4f, 0.7f)
    artCircle(ArtGold, 50f, 51.5f, 2.2f, 0.95f)
    artLine(ArtGold, 50f, 49f, 50f, 44f, 1.1f, 0.85f)
    // 门：珊瑚色门框 + 墨色门洞
    artRect(ArtCoral, 44.5f, 59f, 11f, 15f, 0.95f, radius = 3f)
    artRect(ArtDeepTeal, 47f, 62f, 6f, 12f, 0.78f, radius = 2f)
    artLine(ArtGold, 50f, 62f, 50f, 74f, 0.8f, 0.6f)
    // 围栏花纹：小圆点
    for (x in listOf(33f, 39f, 61f, 67f)) {
        artCircle(ArtCoral, x, 68f, 1.1f, 0.7f)
        artCircle(ArtCoral, x, 72f, 1.1f, 0.55f)
    }
    // 羊群
    val sheep = listOf(18f to 80f, 24f to 84f, 77f to 81f, 84f to 85f, 66f to 86f)
    for ((sx, sy) in sheep) {
        artOval(ArtCream, sx, sy, 6f, 3.8f, 0.85f)
        artCircle(ArtCream, sx + 6f, sy + 1.6f, 1.4f, 0.85f)
        artLine(ArtCream, sx + 1.8f, sy + 3.4f, sx + 1.6f, sy + 5.5f, 0.7f, 0.65f)
        artLine(ArtCream, sx + 4.2f, sy + 3.4f, sx + 4.4f, sy + 5.5f, 0.7f, 0.65f)
    }
    // 近处草叶
    for (x in listOf(10f, 36f, 58f, 90f)) {
        artLine(ArtMint, x, 90f, x - 1.5f, 86f, 0.9f, 0.45f)
        artLine(ArtMint, x + 1f, 90f, x + 2.5f, 85.5f, 0.9f, 0.4f)
    }
}

// ---------------- 辽宁 · 沈阳故宫大政殿 ----------------

private fun DrawScope.drawShenyangPalace() {
    // 暮色与流云
    artCircle(ArtGold, 19f, 17f, 10f, 0.13f)
    artCircle(ArtGold, 19f, 17f, 6f, 0.95f)
    artStroke(
        Path().apply { moveTo(66f, 16f); quadraticTo(72f, 12f, 79f, 15f); quadraticTo(85f, 12f, 92f, 15f) },
        ArtCream, 1.0f, 0.32f,
    )
    // 丹墀白石台基
    artRect(ArtCream, 10f, 82f, 80f, 6f, 0.55f, radius = 1.8f)
    artRect(ArtCream, 22f, 76f, 56f, 7f, 0.40f, radius = 1.5f)
    for (x in listOf(16f, 24f, 32f, 40f, 60f, 68f, 76f, 84f)) artLine(ArtCream, x, 82f, x + 1.5f, 88f, 0.8f, 0.32f)
    // 下檐朱红殿身
    val lowerBody = Path().apply {
        moveTo(30f, 80f); lineTo(34f, 58f); lineTo(66f, 58f); lineTo(70f, 80f); close()
    }
    artFill(lowerBody, ArtCoral, 0.93f)
    // 殿门与格扇窗
    artRect(ArtDeepTeal, 45f, 62f, 10f, 18f, 0.70f, radius = 2.2f)
    artLine(ArtGold, 50f, 63f, 50f, 80f, 1f, 0.55f)
    for (x in listOf(36f, 40f, 60f, 64f)) {
        for (y in listOf(64f, 69f, 74f)) artRect(ArtCream, x, y, 2.6f, 3.4f, 0.52f, radius = 0.5f)
    }
    // 下檐：宽大的飞檐
    flaredRoof(50f, 59f, 36f, 20f, 9.5f, ArtGold, 0.96f, tipLift = 3.6f)
    artLine(ArtWarmRoof, 18f, 56f, 82f, 56f, 1.0f, 0.55f)
    // 上层朱红鼓座
    artRect(ArtCoral, 36f, 44f, 28f, 13f, 0.92f, radius = 1.2f)
    for (x in listOf(40f, 45f, 50f, 55f, 60f)) artLine(ArtDeepTeal, x, 47f, x, 56f, 1.1f, 0.32f)
    for (x in listOf(42f, 48f, 54f, 60f)) artRect(ArtCream, x, 48f, 2.5f, 5.2f, 0.42f, radius = 0.4f)
    // 上檐与攒尖宝顶
    flaredRoof(50f, 45f, 27f, 8f, 10f, ArtGold, 0.98f, tipLift = 3.0f)
    artLine(ArtWarmRoof, 30f, 41f, 70f, 41f, 1f, 0.5f)
    artRect(ArtWarmRoof, 43f, 32f, 14f, 4.6f, 0.9f, radius = 1f)
    flaredRoof(50f, 34f, 12f, 4f, 5.5f, ArtWarmRoof, 0.96f, tipLift = 1.8f)
    artLine(ArtGold, 50f, 28.5f, 50f, 23f, 1.3f, 0.92f)
    artCircle(ArtGold, 50f, 22.6f, 1.9f, 0.98f)
    // 台基前的小石狮与地面阴影
    artCircle(ArtCream, 21f, 80f, 2.2f, 0.55f)
    artCircle(ArtCream, 79f, 80f, 2.2f, 0.55f)
    artLine(ArtDeepTeal, 6f, 91f, 94f, 91f, 1.1f, 0.25f)
}

// ---------------- 吉林 · 长白山天池 ----------------

private fun DrawScope.drawChangbaiLake() {
    // 高原的太阳与流云
    artCircle(ArtGold, 17f, 17f, 10f, 0.13f)
    artCircle(ArtGold, 17f, 17f, 6f, 0.95f)
    artStroke(
        Path().apply { moveTo(64f, 16f); quadraticTo(72f, 12f, 80f, 15f); quadraticTo(88f, 12f, 96f, 16f) },
        ArtCream, 1.1f, 0.3f,
    )
    artStroke(Path().apply { moveTo(24f, 23f); quadraticTo(29f, 20f, 34f, 22f) }, ArtCream, 1.0f, 0.45f)
    // 火山口群峰
    val rim = Path().apply {
        moveTo(0f, 69f)
        lineTo(10f, 53f); lineTo(18f, 46f); lineTo(24f, 37f); lineTo(31f, 47f)
        lineTo(39f, 43f); lineTo(46f, 49f); lineTo(54f, 44f); lineTo(62f, 36f); lineTo(69f, 40f)
        lineTo(77f, 29f); lineTo(85f, 46f); lineTo(92f, 52f); lineTo(100f, 67f)
        quadraticTo(50f, 86f, 0f, 69f)
        close()
    }
    artFill(rim, ArtCream, 0.19f)
    // 雪顶
    val snow1 = Path().apply { moveTo(24f, 37f); lineTo(31f, 47f); lineTo(27f, 45f); lineTo(24f, 48f); lineTo(21f, 44f); close() }
    artFill(snow1, ArtCream, 0.85f)
    val snow2 = Path().apply { moveTo(77f, 29f); lineTo(85f, 46f); lineTo(80f, 43f); lineTo(77f, 46f); lineTo(73f, 42f); close() }
    artFill(snow2, ArtCream, 0.88f)
    val snow3 = Path().apply { moveTo(62f, 36f); lineTo(69f, 42f); lineTo(65f, 41f); lineTo(61f, 44f); lineTo(58f, 41f); close() }
    artFill(snow3, ArtCream, 0.72f)
    // 天池：蓝绿色的火山口湖面
    val lake = Path().apply {
        moveTo(15f, 61f)
        cubicTo(26f, 53f, 40f, 52f, 50f, 53f)
        cubicTo(63f, 52f, 76f, 55f, 85f, 61f)
        cubicTo(74f, 76f, 27f, 78f, 15f, 61f)
        close()
    }
    artFill(lake, ArtLake, 0.62f)
    artStroke(Path().apply { moveTo(24f, 61f); cubicTo(36f, 57f, 56f, 57f, 72f, 61f) }, ArtCream, 1.1f, 0.45f)
    artStroke(Path().apply { moveTo(33f, 67f); quadraticTo(50f, 71f, 68f, 66f) }, ArtCream, 1.0f, 0.32f)
    artStroke(Path().apply { moveTo(39f, 60f); quadraticTo(50f, 62f, 60f, 60f) }, ArtCream, 0.9f, 0.40f)
    // 前景的岳桦林剪影
    for ((x, y, s) in listOf(Triple(6f, 82f, 1f), Triple(14f, 86f, 1.25f), Triple(91f, 83f, 1.05f), Triple(83f, 88f, 0.8f))) {
        val w = 5.5f * s
        val h = 13f * s
        artLine(ArtWarmRoof, x, y, x, y - h * 0.3f, 1.2f * s, 0.55f)
        artFill(Path().apply { moveTo(x, y - h); lineTo(x - w, y - h * 0.3f); lineTo(x + w, y - h * 0.3f); close() }, ArtMint, 0.42f)
        artFill(Path().apply { moveTo(x, y - h * 0.75f); lineTo(x - w * 1.2f, y); lineTo(x + w * 1.2f, y); close() }, ArtMint, 0.36f)
    }
    artStroke(
        Path().apply { moveTo(0f, 88f); quadraticTo(22f, 91f, 44f, 88f); quadraticTo(66f, 85f, 80f, 88f) },
        ArtMint, 1.2f, 0.35f,
    )
}

// ---------------- 安徽 · 黄山迎客松 ----------------

private fun DrawScope.drawHuangshanPine() {
    // 朝阳光晕
    artCircle(ArtGold, 79f, 18f, 11f, 0.13f)
    artCircle(ArtGold, 79f, 18f, 6f, 0.95f)
    // 远峰（淡）
    val farPeaks = Path().apply {
        moveTo(0f, 72f); lineTo(8f, 60f); lineTo(14f, 64f); lineTo(22f, 48f); lineTo(30f, 60f); lineTo(38f, 54f); lineTo(46f, 66f)
        lineTo(46f, 90f); lineTo(0f, 90f); close()
    }
    artFill(farPeaks, ArtCream, 0.09f)
    // 主峰的花岗岩崖壁
    val cliff = Path().apply {
        moveTo(38f, 92f)
        cubicTo(44f, 82f, 46f, 68f, 52f, 56f)
        cubicTo(56f, 48f, 63f, 44f, 70f, 43f)
        cubicTo(74f, 34f, 82f, 30f, 90f, 32f)
        cubicTo(94f, 30f, 98f, 30f, 100f, 32f)
        lineTo(100f, 92f)
        close()
    }
    artFill(cliff, ArtCream, 0.16f)
    val cliffLight = Path().apply {
        moveTo(58f, 92f)
        cubicTo(62f, 78f, 64f, 62f, 72f, 46f)
        cubicTo(78f, 38f, 86f, 35f, 94f, 35f)
        lineTo(100f, 36f); lineTo(100f, 92f); close()
    }
    artFill(cliffLight, ArtCream, 0.12f)
    artLine(ArtCream, 66f, 58f, 70f, 75f, 1f, 0.28f)
    artLine(ArtCream, 80f, 46f, 80f, 62f, 1f, 0.24f)
    // 云海
    artOval(ArtCream, -6f, 74f, 48f, 8f, 0.14f)
    artOval(ArtCream, 36f, 78f, 40f, 7f, 0.14f)
    artStroke(Path().apply { moveTo(6f, 80f); quadraticTo(20f, 77f, 34f, 80f) }, ArtCream, 1.1f, 0.32f)
    // 迎客松：从崖壁斜出的树干与左伸的枝
    val trunk = Path().apply {
        moveTo(66f, 64f)
        cubicTo(64f, 56f, 63f, 50f, 58f, 44f)
        cubicTo(55f, 40f, 52f, 38f, 49f, 37f)
    }
    artStroke(trunk, ArtWarmRoof, 2.6f, 0.95f)
    val branchLeft = Path().apply {
        moveTo(56f, 43f); cubicTo(46f, 40f, 36f, 37f, 24f, 38f); quadraticTo(18f, 38f, 12f, 36f)
    }
    artStroke(branchLeft, ArtWarmRoof, 2.0f, 0.92f)
    val branchLow = Path().apply { moveTo(53f, 41f); quadraticTo(42f, 44f, 34f, 46f) }
    artStroke(branchLow, ArtWarmRoof, 1.5f, 0.88f)
    val branchRight = Path().apply { moveTo(59f, 44f); quadraticTo(66f, 39f, 74f, 37f) }
    artStroke(branchRight, ArtWarmRoof, 1.5f, 0.85f)
    // 松针云片：层层叠叠的绿
    artOval(ArtMint, 42f, 27f, 26f, 9.5f, 0.92f)
    artOval(ArtMint, 34f, 23f, 16f, 7f, 0.82f)
    artOval(ArtMint, 8f, 30f, 24f, 8f, 0.90f)
    artOval(ArtMint, 4f, 26f, 14f, 6f, 0.76f)
    artOval(ArtMint, 26f, 40f, 20f, 7.5f, 0.84f)
    artOval(ArtMint, 56f, 31f, 21f, 8f, 0.86f)
    artOval(ArtMint, 66f, 35f, 14f, 6.5f, 0.72f)
    artCircle(ArtMint, 47f, 38f, 4.5f, 0.78f)
    artCircle(ArtMint, 25f, 36f, 4.0f, 0.76f)
    // 高光小点
    artCircle(ArtCream, 48f, 30f, 1.0f, 0.55f)
    artCircle(ArtCream, 16f, 32f, 1.0f, 0.5f)
    artCircle(ArtCream, 64f, 34f, 1.0f, 0.5f)
    // 山脚的小树与岩缝
    artStroke(Path().apply { moveTo(74f, 92f); quadraticTo(76f, 80f, 82f, 74f) }, ArtMint, 1.4f, 0.35f)
    artOval(ArtMint, 74f, 72f, 15f, 6f, 0.35f)
}

// ---------------- 江西 · 滕王阁 ----------------

private fun DrawScope.drawTengwangPavilion() {
    // 晚霞与飞鸟
    artCircle(ArtGold, 19f, 18f, 10f, 0.13f)
    artCircle(ArtGold, 19f, 18f, 6f, 0.95f)
    artStroke(
        Path().apply { moveTo(68f, 15f); quadraticTo(73f, 11f, 78f, 14f); quadraticTo(83f, 11f, 88f, 14f) },
        ArtCream, 1.0f, 0.34f,
    )
    artStroke(Path().apply { moveTo(62f, 22f); quadraticTo(66f, 19f, 70f, 21f) }, ArtCream, 0.9f, 0.34f)
    // 赣江水面
    artOval(ArtLake, 4f, 85f, 92f, 10f, 0.22f)
    artLine(ArtCream, 4f, 88f, 96f, 88f, 1.1f, 0.30f)
    artLine(ArtCream, 12f, 92f, 36f, 92f, 1f, 0.25f)
    artLine(ArtCream, 62f, 92f, 88f, 92f, 1f, 0.25f)
    // 白石高台与台阶
    val terrace = Path().apply { moveTo(18f, 86f); lineTo(30f, 76f); lineTo(70f, 76f); lineTo(82f, 86f); close() }
    artFill(terrace, ArtCream, 0.32f)
    for (y in listOf(78f, 80.5f, 83f, 85.5f)) {
        val inset = (y - 76f) * 0.8f
        artLine(ArtCream, 32f + inset, y, 68f - inset, y, 0.75f, 0.22f)
    }
    for (x in listOf(46f, 48.5f, 51f, 53.5f)) artLine(ArtCream, x, 76f, x, 86f, 0.7f, 0.3f)
    // 第一层殿身
    artRect(ArtCoral, 35f, 60f, 30f, 16f, 0.93f, radius = 0.8f)
    for (x in listOf(39f, 44f, 56f, 61f)) artLine(ArtCream, x, 62f, x, 76f, 1.1f, 0.55f)
    artRect(ArtDeepTeal, 47f, 65f, 6f, 11f, 0.72f, radius = 2.4f)
    // 第一重绿瓦飞檐
    flaredRoof(50f, 61f, 35f, 19f, 8.5f, ArtMint, 0.92f, tipLift = 3.2f)
    artLine(ArtCream, 19f, 58f, 81f, 58f, 1.0f, 0.35f)
    // 第二层
    artRect(ArtCoral, 40f, 44f, 20f, 13f, 0.93f, radius = 0.8f)
    for (x in listOf(44f, 50f, 56f)) artLine(ArtCream, x, 46f, x, 55f, 1.0f, 0.55f)
    for (x in listOf(43f, 47f, 53f, 57f)) artRect(ArtCream, x, 46f, 2.2f, 5.2f, 0.35f, radius = 0.4f)
    flaredRoof(50f, 46f, 29f, 14f, 8f, ArtMint, 0.95f, tipLift = 2.8f)
    artLine(ArtCream, 24f, 43f, 76f, 43f, 1.0f, 0.35f)
    // 顶层
    artRect(ArtCoral, 45f, 33f, 10f, 9f, 0.95f, radius = 0.6f)
    artRect(ArtDeepTeal, 48.2f, 35f, 3.6f, 6f, 0.6f, radius = 1f)
    flaredRoof(50f, 34f, 20f, 5f, 9f, ArtMint, 0.98f, tipLift = 2.6f)
    artLine(ArtCream, 32f, 30f, 68f, 30f, 0.8f, 0.3f)
    artLine(ArtGold, 50f, 25f, 50f, 19.5f, 1.4f, 0.95f)
    artCircle(ArtGold, 50f, 18.8f, 1.9f, 0.98f)
    // 小灯笼与水中倒影
    for (x in listOf(37f, 63f)) {
        artLine(ArtGold, x, 58f, x, 61f, 0.8f, 0.6f)
        artCircle(ArtCoral, x, 62.5f, 1.4f, 0.9f)
    }
    artLine(ArtGold, 40f, 90f, 60f, 90f, 1.4f, 0.22f)
    artLine(ArtGold, 44f, 94f, 56f, 94f, 1.2f, 0.18f)
}

// ---------------- 河南 · 龙门石窟 ----------------

private fun DrawScope.drawLongmenGrottoes() {
    // 伊水边的太阳与流云
    artCircle(ArtGold, 82f, 17f, 10f, 0.13f)
    artCircle(ArtGold, 82f, 17f, 5.8f, 0.95f)
    artStroke(
        Path().apply { moveTo(10f, 16f); quadraticTo(17f, 12f, 25f, 15f); quadraticTo(31f, 12f, 37f, 15f) },
        ArtCream, 1.0f, 0.32f,
    )
    // 岩壁
    val rock = Path().apply {
        moveTo(0f, 38f)
        cubicTo(16f, 29f, 32f, 28f, 48f, 30f)
        cubicTo(64f, 27f, 84f, 30f, 100f, 38f)
        lineTo(100f, 88f); lineTo(0f, 88f); close()
    }
    artFill(rock, ArtCream, 0.09f)
    artLine(ArtCream, 8f, 44f, 18f, 48f, 1f, 0.20f)
    artLine(ArtCream, 84f, 42f, 94f, 46f, 1f, 0.20f)
    // 两侧的小龛
    artRect(ArtCream, 8f, 51f, 11f, 16f, 0.15f, radius = 5f)
    artRect(ArtCream, 82f, 52f, 10f, 15f, 0.13f, radius = 5f)
    artRect(ArtCream, 11f, 56f, 5f, 8f, 0.36f, radius = 2f)
    artRect(ArtCream, 84.5f, 56f, 5f, 8f, 0.30f, radius = 2f)
    // 中央大龛的暖光
    val niche = Path().apply {
        moveTo(22f, 84f); lineTo(22f, 48f)
        cubicTo(22f, 30f, 34f, 21f, 50f, 21f)
        cubicTo(66f, 21f, 78f, 30f, 78f, 48f)
        lineTo(78f, 84f); close()
    }
    artFill(niche, ArtWarmRoof, 0.20f)
    artStroke(niche, ArtCream, 1.3f, 0.38f)
    // 卢舍那大佛：头光、面容与端坐的身躯
    artCircle(ArtGold, 50f, 41f, 12.5f, 0.16f)
    artCircle(ArtGold, 50f, 41f, 9f, 0.28f)
    artCircle(ArtCream, 50f, 41f, 6.2f, 0.96f)
    artCircle(ArtCream, 50f, 34.4f, 2.5f, 0.96f)
    artOval(ArtCream, 42.4f, 38.8f, 2.2f, 5.0f, 0.9f)
    artOval(ArtCream, 55.4f, 38.8f, 2.2f, 5.0f, 0.9f)
    // 低垂的眉眼与微笑
    artLine(ArtWarmRoof, 46f, 40.6f, 48.4f, 41.2f, 0.8f, 0.75f)
    artLine(ArtWarmRoof, 51.6f, 41.2f, 54f, 40.6f, 0.8f, 0.75f)
    artLine(ArtWarmRoof, 48.6f, 45.2f, 51.4f, 45.2f, 0.8f, 0.7f)
    // 双肩与袈裟
    val body = Path().apply {
        moveTo(34f, 76f)
        cubicTo(34f, 64f, 40f, 50f, 50f, 49f)
        cubicTo(60f, 50f, 66f, 64f, 66f, 76f)
        close()
    }
    artFill(body, ArtCream, 0.86f)
    // 盘坐的双膝、衣褶与双手
    artOval(ArtCream, 27f, 65f, 46f, 11f, 0.92f)
    artOval(ArtWarmRoof, 43f, 65.5f, 14f, 6f, 0.55f)
    artStroke(Path().apply { moveTo(38f, 57f); quadraticTo(41f, 62f, 39f, 68f) }, ArtWarmRoof, 0.9f, 0.55f)
    artStroke(Path().apply { moveTo(62f, 57f); quadraticTo(59f, 62f, 61f, 68f) }, ArtWarmRoof, 0.9f, 0.55f)
    artStroke(Path().apply { moveTo(44f, 54f); quadraticTo(50f, 58f, 56f, 54f) }, ArtWarmRoof, 0.9f, 0.5f)
    // 莲花座与石阶
    artOval(ArtWarmRoof, 27f, 73f, 46f, 7f, 0.72f)
    for (x in listOf(33f, 41f, 50f, 59f, 67f)) artLine(ArtCream, x, 74f, x - 1f, 78f, 0.9f, 0.42f)
    artRect(ArtCream, 18f, 80f, 64f, 4f, 0.25f, radius = 1.5f)
    // 伊水与倒影
    artLine(ArtCream, 0f, 88f, 100f, 88f, 1.3f, 0.28f)
    artLine(ArtCream, 14f, 92f, 42f, 92f, 1f, 0.24f)
    artLine(ArtCream, 58f, 92f, 86f, 92f, 1f, 0.24f)
    artLine(ArtGold, 40f, 91f, 60f, 91f, 1.3f, 0.30f)
}

// ---------------- 海南 · 椰风海韵 ----------------

private fun DrawScope.drawHainanIsland() {
    // 烈日与光晕
    artCircle(ArtGold, 78f, 17f, 11f, 0.14f)
    artCircle(ArtGold, 78f, 17f, 6.6f, 0.96f)
    // 海鸥
    artStroke(
        Path().apply { moveTo(54f, 17f); quadraticTo(58f, 13f, 62f, 16f); quadraticTo(66f, 13f, 70f, 16f) },
        ArtCream, 1.0f, 0.42f,
    )
    artStroke(
        Path().apply { moveTo(62f, 26f); quadraticTo(65f, 23f, 68f, 25f); quadraticTo(71f, 23f, 74f, 25f) },
        ArtCream, 0.9f, 0.35f,
    )
    // 海面
    val sea = Path().apply {
        moveTo(0f, 56f); quadraticTo(24f, 52f, 48f, 55f); quadraticTo(74f, 58f, 100f, 54f)
        lineTo(100f, 88f); lineTo(0f, 88f); close()
    }
    artFill(sea, ArtLake, 0.28f)
    artStroke(
        Path().apply { moveTo(4f, 63f); quadraticTo(14f, 61f, 24f, 63f); quadraticTo(34f, 65f, 44f, 63f) },
        ArtCream, 1.1f, 0.38f,
    )
    artStroke(
        Path().apply { moveTo(56f, 68f); quadraticTo(68f, 66f, 78f, 68f); quadraticTo(86f, 70f, 96f, 68f) },
        ArtCream, 1.1f, 0.32f,
    )
    artStroke(Path().apply { moveTo(30f, 74f); quadraticTo(42f, 72f, 52f, 74f) }, ArtCream, 1.0f, 0.28f)
    // 沙滩
    val sand = Path().apply {
        moveTo(0f, 82f); cubicTo(22f, 76f, 42f, 82f, 60f, 80f); cubicTo(76f, 78f, 90f, 82f, 100f, 84f)
        lineTo(100f, 100f); lineTo(0f, 100f); close()
    }
    artFill(sand, ArtWarmRoof, 0.52f)
    artStroke(
        Path().apply { moveTo(0f, 84f); cubicTo(22f, 78f, 42f, 84f, 60f, 82f); cubicTo(76f, 80f, 90f, 84f, 100f, 86f) },
        ArtCream, 1.1f, 0.34f,
    )
    // 左侧高大的椰子树：弯曲的树干与六片羽叶
    artOval(ArtDeepTeal, 22f, 88f, 22f, 4f, 0.28f)
    artStroke(Path().apply { moveTo(33f, 88f); quadraticTo(22f, 60f, 30f, 28f) }, ArtWarmRoof, 3.0f, 0.96f)
    for (i in 1..6) {
        val y = 84f - i * 8f
        artLine(ArtGold, 31.4f - i * 0.4f, y, 28.2f - i * 0.4f, y - 1.2f, 0.8f, 0.45f)
    }
    val fronds = listOf(
        Path().apply { moveTo(30f, 27f); quadraticTo(16f, 16f, 3f, 26f) },
        Path().apply { moveTo(30f, 27f); quadraticTo(20f, 8f, 8f, 9f) },
        Path().apply { moveTo(30f, 27f); quadraticTo(30f, 8f, 28f, 4f) },
        Path().apply { moveTo(30f, 27f); quadraticTo(42f, 12f, 54f, 14f) },
        Path().apply { moveTo(30f, 27f); quadraticTo(48f, 22f, 60f, 30f) },
        Path().apply { moveTo(30f, 27f); quadraticTo(46f, 34f, 54f, 42f) },
    )
    for (p in fronds) artStroke(p, ArtMint, 2.0f, 0.88f)
    artCircle(ArtGold, 28f, 29f, 1.9f, 0.9f)
    artCircle(ArtGold, 33f, 30f, 1.9f, 0.82f)
    // 右侧的小椰子树
    artOval(ArtDeepTeal, 68f, 88f, 16f, 3.5f, 0.25f)
    artStroke(Path().apply { moveTo(72f, 86f); quadraticTo(78f, 66f, 78f, 44f) }, ArtWarmRoof, 2.2f, 0.82f)
    val fronds2 = listOf(
        Path().apply { moveTo(78f, 44f); quadraticTo(66f, 34f, 58f, 42f) },
        Path().apply { moveTo(78f, 44f); quadraticTo(72f, 28f, 64f, 28f) },
        Path().apply { moveTo(78f, 44f); quadraticTo(84f, 28f, 92f, 34f) },
        Path().apply { moveTo(78f, 44f); quadraticTo(92f, 38f, 98f, 48f) },
        Path().apply { moveTo(78f, 44f); quadraticTo(90f, 50f, 94f, 58f) },
    )
    for (p in fronds2) artStroke(p, ArtMint, 1.6f, 0.70f)
    // 沙滩上的小贝壳
    artOval(ArtCream, 54f, 90f, 5f, 2.5f, 0.72f)
    artLine(ArtWarmRoof, 56.5f, 90.4f, 56.5f, 92.1f, 0.6f, 0.6f)
    artCircle(ArtPink, 86f, 92f, 1.4f, 0.7f)
}

// ---------------- 贵州 · 黄果树瀑布 ----------------

private fun DrawScope.drawHuangguoshuWaterfall() {
    // 溪谷上方的暖阳与流云
    artCircle(ArtGold, 82f, 14f, 9f, 0.14f)
    artCircle(ArtGold, 82f, 14f, 5.2f, 0.95f)
    artStroke(
        Path().apply { moveTo(12f, 16f); quadraticTo(20f, 12f, 28f, 15f); quadraticTo(34f, 12f, 40f, 14.5f) },
        ArtCream, 1.1f, 0.35f,
    )
    // 青翠的两岸峡谷
    val leftCliff = Path().apply {
        moveTo(0f, 36f); cubicTo(10f, 26f, 22f, 24f, 34f, 26f)
        cubicTo(34f, 42f, 28f, 64f, 24f, 84f); lineTo(0f, 92f); close()
    }
    artFill(leftCliff, ArtMint, 0.22f)
    val rightCliff = Path().apply {
        moveTo(100f, 34f); cubicTo(90f, 26f, 78f, 24f, 68f, 26f)
        cubicTo(68f, 44f, 72f, 64f, 76f, 84f); lineTo(100f, 92f); close()
    }
    artFill(rightCliff, ArtMint, 0.20f)
    // 崖顶的绿树
    for (x in listOf(5f, 15f, 25f, 78f, 88f, 95f)) artCircle(ArtMint, x, 26f - (x % 7f), 6f, 0.30f)
    // 瀑布主体：从崖顶垂下的白色水帘
    val fall = Path().apply {
        moveTo(33f, 24f); quadraticTo(50f, 19f, 67f, 24f)
        cubicTo(69f, 40f, 72f, 58f, 76f, 76f)
        quadraticTo(50f, 86f, 24f, 76f)
        cubicTo(28f, 58f, 31f, 40f, 33f, 24f)
        close()
    }
    artFill(fall, ArtCream, 0.82f)
    // 水丝的层次
    val streaks = listOf(
        Path().apply { moveTo(39f, 26f); cubicTo(38f, 42f, 36f, 58f, 33f, 75f) },
        Path().apply { moveTo(46f, 24f); cubicTo(46f, 44f, 44f, 62f, 42f, 79f) },
        Path().apply { moveTo(53f, 24f); cubicTo(54f, 44f, 55f, 64f, 55f, 81f) },
        Path().apply { moveTo(60f, 26f); cubicTo(62f, 42f, 64f, 60f, 68f, 76f) },
    )
    for (p in streaks) artStroke(p, ArtLake, 1.4f, 0.65f)
    artStroke(Path().apply { moveTo(35f, 24f); quadraticTo(50f, 20f, 65f, 24f) }, ArtCream, 2.0f, 0.9f)
    // 飞溅的水雾与水潭
    artOval(ArtCream, 18f, 70f, 62f, 10f, 0.16f)
    artOval(ArtLake, 8f, 80f, 84f, 14f, 0.38f)
    artCircle(ArtCream, 30f, 77f, 2.0f, 0.55f)
    artCircle(ArtCream, 40f, 81f, 1.5f, 0.5f)
    artCircle(ArtCream, 64f, 78f, 2.2f, 0.55f)
    artCircle(ArtCream, 54f, 83f, 1.6f, 0.5f)
    artLine(ArtCream, 10f, 86f, 30f, 86f, 1.0f, 0.35f)
    artLine(ArtCream, 62f, 88f, 88f, 88f, 1.0f, 0.32f)
    artLine(ArtCream, 24f, 91f, 52f, 91f, 0.9f, 0.28f)
    // 右侧观景小亭
    artRect(ArtCream, 88.5f, 64f, 6f, 5f, 0.75f, radius = 0.6f)
    flaredRoof(91.5f, 64f, 6.5f, 2.5f, 3.5f, ArtGold, 0.9f, tipLift = 1.2f)
    artLine(ArtCream, 91.5f, 60.5f, 91.5f, 54f, 1.5f, 0.7f)
    artLine(ArtCream, 91.5f, 64f, 91.5f, 70f, 1.2f, 0.7f)
    // 水雾边缘淡淡的虹
    artStroke(Path().apply { moveTo(34f, 72f); quadraticTo(50f, 66f, 66f, 72f) }, ArtGold, 1.2f, 0.38f)
    artStroke(Path().apply { moveTo(38f, 75f); quadraticTo(50f, 70f, 62f, 75f) }, ArtCoral, 1.1f, 0.32f)
}

// ---------------- 云南 · 崇圣寺三塔 ----------------

private fun DrawScope.daliPagoda(
    cx: Float,
    baseY: Float,
    topY: Float,
    halfBase: Float,
    tiers: Int,
    alpha: Float,
) {
    val halfTop = halfBase * 0.52f
    val body = Path().apply {
        moveTo(cx - halfBase, baseY)
        lineTo(cx - halfTop, topY)
        lineTo(cx + halfTop, topY)
        lineTo(cx + halfBase, baseY)
        close()
    }
    artFill(body, ArtCream, alpha)
    // 塔身每层的腰檐
    for (i in 1 until tiers) {
        val t = i / tiers.toFloat()
        val y = baseY - (baseY - topY) * t
        val half = halfBase - (halfBase - halfTop) * t + 1.4f
        artLine(ArtGold, cx - half, y, cx + half, y, 1.4f, alpha * 0.8f)
        artCircle(ArtGold, cx - half, y, 0.9f, alpha * 0.7f)
        artCircle(ArtGold, cx + half, y, 0.9f, alpha * 0.7f)
    }
    // 券门与小窗
    artRect(ArtDeepTeal, cx - 1.2f, baseY - 6f, 2.4f, 6f, 0.42f, radius = 1.2f)
    for (i in 1..2) {
        val y = baseY - (baseY - topY) * (i / 3f)
        artLine(ArtDeepTeal, cx - 1.5f, y, cx + 1.5f, y, 1.2f, 0.30f)
    }
    // 塔刹
    artLine(ArtCream, cx, topY, cx, topY - halfBase * 0.95f, 1.2f, alpha * 0.95f)
    artCircle(ArtGold, cx, topY - halfBase * 0.95f, 1.4f, alpha)
}

private fun DrawScope.drawDaliPagodas() {
    // 苍山与晚霞
    artCircle(ArtGold, 18f, 18f, 10f, 0.13f)
    artCircle(ArtGold, 18f, 18f, 5.8f, 0.95f)
    artStroke(
        Path().apply { moveTo(66f, 14f); quadraticTo(72f, 10f, 78f, 13f); quadraticTo(84f, 10f, 90f, 13f) },
        ArtCream, 1.0f, 0.32f,
    )
    val cangshan = Path().apply {
        moveTo(0f, 62f); lineTo(12f, 48f); lineTo(20f, 52f); lineTo(32f, 38f); lineTo(42f, 51f); lineTo(54f, 36f)
        lineTo(66f, 50f); lineTo(78f, 40f); lineTo(90f, 52f); lineTo(100f, 46f); lineTo(100f, 70f); lineTo(0f, 70f); close()
    }
    artFill(cangshan, ArtCream, 0.10f)
    val snowCaps = listOf(Triple(32f, 38f, 6f), Triple(54f, 36f, 6f), Triple(78f, 40f, 5f), Triple(12f, 48f, 4f))
    for ((px, py, w) in snowCaps) {
        val cap = Path().apply {
            moveTo(px, py); lineTo(px + w, py + w * 1.8f); lineTo(px + w * 0.35f, py + w * 1.5f)
            lineTo(px, py + w * 2.0f); lineTo(px - w * 0.45f, py + w * 1.5f); lineTo(px - w, py + w * 1.8f); close()
        }
        artFill(cap, ArtCream, 0.42f)
    }
    // 洱海的水面
    val lake = Path().apply {
        moveTo(0f, 82f); quadraticTo(28f, 79f, 50f, 81f); quadraticTo(76f, 83f, 100f, 80f)
        lineTo(100f, 93f); lineTo(0f, 93f); close()
    }
    artFill(lake, ArtLake, 0.24f)
    artLine(ArtCream, 4f, 85f, 22f, 85f, 1.0f, 0.3f)
    artLine(ArtCream, 74f, 86f, 96f, 86f, 1.0f, 0.3f)
    artLine(ArtCream, 34f, 90f, 62f, 90f, 1.0f, 0.25f)
    // 倒影
    for (cx in listOf(50f, 28f, 72f)) artLine(ArtCream, cx - 3f, 88f, cx + 3f, 88f, 1.4f, 0.22f)
    // 三塔：主塔居中高耸，两座小塔分立两侧
    daliPagoda(50f, 80f, 25f, 8.2f, 10, 0.95f)
    daliPagoda(28f, 80f, 47f, 5.4f, 7, 0.82f)
    daliPagoda(72f, 80f, 47f, 5.4f, 7, 0.82f)
    // 岸边的水草
    for (x in listOf(8f, 16f, 86f, 94f)) {
        artLine(ArtMint, x, 90f, x - 1f, 85f, 0.9f, 0.45f)
        artLine(ArtMint, x + 1f, 90f, x + 2f, 86f, 0.9f, 0.4f)
    }
}

// ---------------- 甘肃 · 敦煌月牙泉 ----------------

private fun DrawScope.drawCrescentLake() {
    // 沙漠落日
    artCircle(ArtGold, 77f, 18f, 11f, 0.14f)
    artCircle(ArtGold, 77f, 18f, 7f, 0.96f)
    // 远处沙丘
    val duneBack = Path().apply {
        moveTo(0f, 58f); cubicTo(16f, 46f, 34f, 48f, 50f, 56f); cubicTo(66f, 50f, 84f, 48f, 100f, 58f)
        lineTo(100f, 90f); lineTo(0f, 90f); close()
    }
    artFill(duneBack, ArtWarmRoof, 0.22f)
    val duneMid = Path().apply {
        moveTo(0f, 68f); cubicTo(18f, 56f, 38f, 62f, 56f, 66f); cubicTo(74f, 60f, 90f, 64f, 100f, 70f)
        lineTo(100f, 92f); lineTo(0f, 92f); close()
    }
    artFill(duneMid, ArtWarmRoof, 0.28f)
    // 沙丘的脊线
    artStroke(Path().apply { moveTo(12f, 54f); quadraticTo(28f, 47f, 44f, 53f) }, ArtCream, 1.0f, 0.28f)
    artStroke(Path().apply { moveTo(62f, 55f); quadraticTo(78f, 49f, 94f, 55f) }, ArtCream, 1.0f, 0.24f)
    // 月牙泉：一弯两头尖尖的蓝色月牙
    val lake = Path().apply {
        moveTo(22f, 64f)
        cubicTo(30f, 80f, 70f, 80f, 78f, 64f)
        cubicTo(69f, 73f, 58f, 74.5f, 50f, 74.5f)
        cubicTo(42f, 74.5f, 31f, 73f, 22f, 64f)
        close()
    }
    artFill(lake, ArtLake, 0.90f)
    artStroke(Path().apply { moveTo(30f, 72f); quadraticTo(44f, 77f, 60f, 75.5f) }, ArtCream, 1.0f, 0.55f)
    artStroke(Path().apply { moveTo(44f, 79f); quadraticTo(50f, 80f, 56f, 78.6f) }, ArtCream, 0.8f, 0.4f)
    // 泉边的芦苇
    for (x in listOf(18f, 21f, 82f, 85f)) {
        artLine(ArtMint, x, 78f, x - 1.4f, 68f, 0.9f, 0.55f)
        artCircle(ArtWarmRoof, x - 1.4f, 67f, 1.0f, 0.75f)
    }
    // 月泉阁：泉边的小楼阁
    artRect(ArtCoral, 66f, 53f, 12f, 12f, 0.85f, radius = 0.8f)
    artLine(ArtCream, 70f, 54f, 70f, 65f, 1.0f, 0.55f)
    artLine(ArtCream, 74f, 54f, 74f, 65f, 1.0f, 0.55f)
    flaredRoof(72f, 54f, 11f, 5f, 4.8f, ArtGold, 0.94f, tipLift = 1.8f)
    artRect(ArtCoral, 68f, 45f, 8f, 5.5f, 0.88f, radius = 0.6f)
    flaredRoof(72f, 46f, 8f, 2.5f, 4.5f, ArtWarmRoof, 0.92f, tipLift = 1.4f)
    artLine(ArtGold, 72f, 41.5f, 72f, 36.5f, 1.1f, 0.9f)
    // 沙丘上的风纹
    artStroke(Path().apply { moveTo(6f, 80f); quadraticTo(14f, 77f, 24f, 80f) }, ArtCream, 1.0f, 0.28f)
    artStroke(Path().apply { moveTo(54f, 86f); quadraticTo(64f, 83f, 76f, 86f) }, ArtCream, 1.0f, 0.24f)
    artStroke(Path().apply { moveTo(30f, 89f); quadraticTo(40f, 86f, 52f, 89f) }, ArtCream, 1.0f, 0.22f)
}

// ---------------- 青海 · 青海湖 ----------------

private fun DrawScope.drawQinghaiLake() {
    // 高原的太阳与飞鸟
    artCircle(ArtGold, 81f, 15f, 10f, 0.14f)
    artCircle(ArtGold, 81f, 15f, 5.8f, 0.95f)
    artStroke(
        Path().apply { moveTo(14f, 15f); quadraticTo(19f, 11f, 24f, 14f); quadraticTo(28f, 11f, 32f, 13.5f) },
        ArtCream, 1.0f, 0.36f,
    )
    // 远处的雪山
    val range = Path().apply {
        moveTo(0f, 52f); lineTo(12f, 38f); lineTo(20f, 43f); lineTo(30f, 27f); lineTo(40f, 40f); lineTo(50f, 34f)
        lineTo(62f, 22f); lineTo(74f, 37f); lineTo(84f, 33f); lineTo(100f, 48f)
        lineTo(100f, 58f); lineTo(0f, 58f); close()
    }
    artFill(range, ArtCream, 0.20f)
    val caps = listOf(Triple(30f, 27f, 6.5f), Triple(62f, 22f, 7.5f), Triple(12f, 38f, 4.5f), Triple(84f, 33f, 4.5f))
    for ((px, py, w) in caps) {
        val cap = Path().apply {
            moveTo(px, py); lineTo(px + w, py + w * 1.8f); lineTo(px + w * 0.35f, py + w * 1.45f); lineTo(px, py + w * 2f)
            lineTo(px - w * 0.4f, py + w * 1.5f); lineTo(px - w, py + w * 1.8f); close()
        }
        artFill(cap, ArtCream, 0.82f)
    }
    // 青海湖：蓝绿色的湖面
    val lake = Path().apply {
        moveTo(0f, 54f); cubicTo(20f, 50f, 36f, 53f, 50f, 52f); cubicTo(68f, 50f, 84f, 53f, 100f, 52f)
        lineTo(100f, 76f); lineTo(0f, 76f); close()
    }
    artFill(lake, ArtLake, 0.62f)
    artStroke(
        Path().apply { moveTo(6f, 58f); quadraticTo(22f, 56f, 38f, 58f); quadraticTo(50f, 60f, 62f, 58f) },
        ArtCream, 1.1f, 0.35f,
    )
    artStroke(Path().apply { moveTo(46f, 64f); quadraticTo(64f, 62f, 82f, 64f) }, ArtCream, 1.0f, 0.32f)
    artStroke(Path().apply { moveTo(14f, 69f); quadraticTo(26f, 67f, 36f, 69f) }, ArtCream, 0.9f, 0.3f)
    artStroke(Path().apply { moveTo(68f, 70f); quadraticTo(78f, 68f, 90f, 70f) }, ArtCream, 0.9f, 0.28f)
    // 前景的油菜花田：金黄花海
    val field = Path().apply {
        moveTo(0f, 73f); cubicTo(24f, 69f, 50f, 72f, 70f, 72f); cubicTo(84f, 71f, 94f, 72f, 100f, 73f)
        lineTo(100f, 95f); lineTo(0f, 95f); close()
    }
    artFill(field, ArtGold, 0.62f)
    artStroke(
        Path().apply { moveTo(0f, 74f); cubicTo(24f, 70f, 50f, 73f, 70f, 73f); cubicTo(84f, 72f, 94f, 73f, 100f, 74f) },
        ArtCream, 1.0f, 0.36f,
    )
    // 花田的垄与花点
    for (i in 0..7) {
        val y = 78f + i * 2.2f
        artLine(ArtWarmRoof, 2f, y, 98f, y, 0.7f, 0.25f)
    }
    val dots = listOf(
        Triple(8f, 80f, 1.2f), Triple(20f, 84f, 1.0f), Triple(32f, 80f, 0.9f), Triple(44f, 86f, 1.2f),
        Triple(56f, 81f, 0.8f), Triple(68f, 87f, 1.1f), Triple(80f, 82f, 0.9f), Triple(92f, 86f, 1.1f),
    )
    for ((x, y, r) in dots) artCircle(ArtCream, x, y, r, 0.72f)
}

// ---------------- 宁夏 · 西夏王陵 ----------------

private fun DrawScope.xiaTomb(cx: Float, baseY: Float, height: Float, halfBase: Float, alpha: Float) {
    val topY = baseY - height
    val halfTop = halfBase * 0.28f
    val shape = Path().apply {
        moveTo(cx - halfBase, baseY)
        lineTo(cx - halfBase * 0.62f, baseY - height * 0.45f)
        lineTo(cx - halfTop, topY + height * 0.10f)
        lineTo(cx - halfTop * 0.8f, topY)
        lineTo(cx + halfTop * 0.8f, topY)
        lineTo(cx + halfTop, topY + height * 0.10f)
        lineTo(cx + halfBase * 0.62f, baseY - height * 0.45f)
        lineTo(cx + halfBase, baseY)
        close()
    }
    artFill(shape, ArtWarmRoof, alpha)
    // 层级夯土线
    for (t in listOf(0.22f, 0.42f, 0.62f, 0.8f)) {
        val y = baseY - height * t
        val hw = halfBase * (1f - t * 0.72f)
        artLine(ArtCream, cx - hw, y, cx + hw, y, 1.0f, alpha * 0.45f)
    }
    // 受光面
    val light = Path().apply {
        moveTo(cx + halfTop * 0.8f, topY)
        lineTo(cx + halfTop, topY + height * 0.10f)
        lineTo(cx + halfBase * 0.62f, baseY - height * 0.45f)
        lineTo(cx + halfBase, baseY)
        lineTo(cx + halfBase * 0.15f, baseY)
        lineTo(cx + halfBase * 0.1f, topY + height * 0.1f)
        close()
    }
    artFill(light, ArtCream, alpha * 0.22f)
    // 塔顶小龛
    artRect(ArtDeepTeal, cx - halfTop * 0.35f, topY + height * 0.16f, halfTop * 0.7f, height * 0.14f, 0.35f, radius = 0.6f)
}

private fun DrawScope.drawWesternXiaTombs() {
    // 贺兰山与落日
    artCircle(ArtGold, 81f, 19f, 11f, 0.14f)
    artCircle(ArtGold, 81f, 19f, 6.8f, 0.96f)
    artStroke(
        Path().apply { moveTo(12f, 16f); quadraticTo(20f, 12f, 28f, 15f); quadraticTo(34f, 12f, 40f, 14f) },
        ArtCream, 1.0f, 0.32f,
    )
    val helan = Path().apply {
        moveTo(0f, 62f); lineTo(10f, 50f); lineTo(18f, 54f); lineTo(28f, 42f); lineTo(36f, 51f); lineTo(46f, 36f)
        lineTo(56f, 48f); lineTo(66f, 43f); lineTo(76f, 52f); lineTo(86f, 44f); lineTo(100f, 56f)
        lineTo(100f, 74f); lineTo(0f, 74f); close()
    }
    artFill(helan, ArtCream, 0.13f)
    artStroke(Path().apply { moveTo(18f, 54f); lineTo(28f, 42f); lineTo(36f, 51f) }, ArtCream, 1.0f, 0.25f)
    artStroke(Path().apply { moveTo(46f, 36f); lineTo(56f, 48f); lineTo(66f, 43f) }, ArtCream, 1.0f, 0.22f)
    // 戈壁与沙丘
    val gobi = Path().apply {
        moveTo(0f, 68f); cubicTo(22f, 62f, 44f, 66f, 62f, 68f); cubicTo(80f, 64f, 92f, 66f, 100f, 70f)
        lineTo(100f, 94f); lineTo(0f, 94f); close()
    }
    artFill(gobi, ArtWarmRoof, 0.30f)
    // 王陵：三座夯土陵塔，中间最大
    xiaTomb(22f, 84f, 20f, 10f, 0.42f)
    xiaTomb(80f, 85f, 22f, 11f, 0.45f)
    xiaTomb(51f, 86f, 44f, 20f, 0.78f)
    // 前景的砾石与荒草
    for (x in listOf(8f, 34f, 68f, 92f)) {
        artLine(ArtWarmRoof, x, 92f, x - 1.3f, 87f, 0.9f, 0.5f)
        artLine(ArtWarmRoof, x + 1f, 92f, x + 2f, 88f, 0.9f, 0.45f)
    }
    artLine(ArtCream, 4f, 90f, 22f, 90f, 1.0f, 0.25f)
    artLine(ArtCream, 72f, 92f, 94f, 92f, 1.0f, 0.22f)
}

// ---------------- 新疆 · 天山天池 ----------------

private fun DrawScope.drawTianshanLake() {
    // 天山上的太阳与雄鹰
    artCircle(ArtGold, 80f, 15f, 9f, 0.14f)
    artCircle(ArtGold, 80f, 15f, 5.2f, 0.95f)
    artStroke(
        Path().apply { moveTo(12f, 17f); quadraticTo(18f, 12f, 24f, 15.5f); quadraticTo(30f, 11f, 36f, 14.5f) },
        ArtCream, 1.0f, 0.38f,
    )
    // 雪峰：三座锯齿状的主峰
    val range = Path().apply {
        moveTo(0f, 58f); lineTo(12f, 46f); lineTo(22f, 35f); lineTo(30f, 45f); lineTo(38f, 43f); lineTo(50f, 24f)
        lineTo(62f, 44f); lineTo(70f, 42f); lineTo(82f, 33f); lineTo(92f, 45f); lineTo(100f, 50f)
        lineTo(100f, 64f); lineTo(0f, 64f); close()
    }
    artFill(range, ArtCream, 0.18f)
    // 雪盖
    val snowCenter = Path().apply {
        moveTo(50f, 24f); lineTo(61f, 42f); lineTo(55f, 39f); lineTo(50f, 43f); lineTo(45f, 38f); lineTo(40f, 40f); close()
    }
    artFill(snowCenter, ArtCream, 0.90f)
    val snowLeft = Path().apply {
        moveTo(22f, 35f); lineTo(30f, 45f); lineTo(26f, 43.5f); lineTo(22f, 46f); lineTo(19f, 43f); close()
    }
    artFill(snowLeft, ArtCream, 0.76f)
    val snowRight = Path().apply {
        moveTo(82f, 33f); lineTo(90f, 45f); lineTo(86f, 43f); lineTo(82f, 46f); lineTo(78f, 42f); close()
    }
    artFill(snowRight, ArtCream, 0.80f)
    // 山腰的薄雾
    artStroke(Path().apply { moveTo(6f, 56f); quadraticTo(22f, 53f, 38f, 56f) }, ArtCream, 1.4f, 0.28f)
    artStroke(Path().apply { moveTo(60f, 56f); quadraticTo(76f, 53f, 94f, 56f) }, ArtCream, 1.4f, 0.26f)
    // 天池湖面
    val lake = Path().apply {
        moveTo(4f, 62f); cubicTo(24f, 57f, 60f, 57f, 96f, 62f); cubicTo(86f, 78f, 20f, 82f, 4f, 62f); close()
    }
    artFill(lake, ArtLake, 0.68f)
    // 雪峰与云的倒影
    artStroke(Path().apply { moveTo(28f, 68f); quadraticTo(50f, 60f, 72f, 68f) }, ArtCream, 1.1f, 0.42f)
    artStroke(Path().apply { moveTo(18f, 74f); quadraticTo(36f, 70f, 52f, 74f) }, ArtCream, 1.0f, 0.32f)
    artStroke(Path().apply { moveTo(56f, 77f); quadraticTo(72f, 72f, 86f, 73f) }, ArtCream, 1.0f, 0.30f)
    // 前景的云杉：左三棵右一棵
    val pines = listOf(Triple(14f, 88f, 1.0f), Triple(24f, 90f, 1.25f), Triple(34f, 88f, 0.82f), Triple(88f, 90f, 1.1f))
    for ((x, base, s) in pines) {
        val h = 22f * s
        val w = 7f * s
        artLine(ArtWarmRoof, x, base, x, base - h * 0.3f, 1.2f * s, 0.55f)
        artFill(
            Path().apply { moveTo(x, base - h); lineTo(x - w, base - h * 0.42f); lineTo(x + w, base - h * 0.42f); close() },
            ArtMint, 0.55f,
        )
        artFill(
            Path().apply { moveTo(x, base - h * 0.78f); lineTo(x - w * 1.25f, base - h * 0.2f); lineTo(x + w * 1.25f, base - h * 0.2f); close() },
            ArtMint, 0.48f,
        )
        artFill(
            Path().apply { moveTo(x, base - h * 0.55f); lineTo(x - w * 1.35f, base); lineTo(x + w * 1.35f, base); close() },
            ArtMint, 0.42f,
        )
    }
    // 湖岸线
    artStroke(Path().apply { moveTo(0f, 86f); quadraticTo(24f, 90f, 44f, 86f) }, ArtMint, 1.1f, 0.32f)
}

// ---------------- 香港 · 维多利亚港 ----------------

private fun DrawScope.drawVictoriaHarbour() {
    // 高处的太阳与流云
    artCircle(ArtGold, 80f, 16f, 10f, 0.14f)
    artCircle(ArtGold, 80f, 16f, 5.8f, 0.95f)
    artStroke(
        Path().apply { moveTo(12f, 16f); quadraticTo(20f, 12f, 28f, 15f); quadraticTo(34f, 12f, 40f, 15f) },
        ArtCream, 1.0f, 0.32f,
    )
    // 太平山的淡影
    val peak = Path().apply {
        moveTo(0f, 58f); cubicTo(14f, 44f, 26f, 38f, 40f, 47f); cubicTo(54f, 50f, 66f, 52f, 100f, 55f)
        lineTo(100f, 66f); lineTo(0f, 66f); close()
    }
    artFill(peak, ArtCream, 0.10f)
    // 远处的天际线：高低错落的楼群
    artRect(ArtCream, 6f, 50f, 6f, 18f, 0.34f, radius = 0.5f)
    artRect(ArtCream, 14f, 42f, 7f, 26f, 0.42f, radius = 0.6f)
    artRect(ArtCream, 23f, 46f, 5f, 22f, 0.36f, radius = 0.5f)
    artRect(ArtCream, 30f, 34f, 9f, 34f, 0.55f, radius = 0.6f)
    // 中银大厦的三角几何切面
    artLine(ArtCream, 30f, 40f, 39f, 62f, 1.2f, 0.8f)
    artLine(ArtCream, 30f, 54f, 39f, 40f, 1.2f, 0.7f)
    artLine(ArtCream, 34.5f, 29f, 34.5f, 34f, 1.1f, 0.8f)
    artRect(ArtCream, 42f, 47f, 6f, 21f, 0.42f, radius = 0.5f)
    // 国际金融中心（IFC）：最高的那座
    val ifc = Path().apply {
        moveTo(49f, 68f); lineTo(51f, 28f); lineTo(54f, 19f); lineTo(57f, 28f); lineTo(59f, 68f); close()
    }
    artFill(ifc, ArtCream, 0.82f)
    artLine(ArtMint, 54f, 23f, 54f, 64f, 0.9f, 0.55f)
    artLine(ArtMint, 51.5f, 30f, 51.5f, 64f, 0.7f, 0.35f)
    artRect(ArtCream, 62f, 40f, 7f, 28f, 0.52f, radius = 0.5f)
    artLine(ArtWarmRoof, 62f, 44f, 69f, 44f, 0.8f, 0.5f)
    artLine(ArtWarmRoof, 62f, 50f, 69f, 50f, 0.8f, 0.4f)
    artRect(ArtCream, 72f, 46f, 6f, 22f, 0.40f, radius = 0.5f)
    artRect(ArtCream, 80f, 38f, 8f, 30f, 0.58f, radius = 0.6f)
    artLine(ArtMint, 84f, 41f, 84f, 64f, 0.8f, 0.4f)
    artRect(ArtCream, 90f, 48f, 6f, 20f, 0.38f, radius = 0.5f)
    // 楼脚的水岸灯带
    artLine(ArtGold, 4f, 68f, 96f, 68f, 1.3f, 0.6f)
    // 海港水面
    artFill(
        Path().apply {
            moveTo(0f, 70f); quadraticTo(30f, 67f, 50f, 70f); quadraticTo(76f, 72f, 100f, 69f)
            lineTo(100f, 94f); lineTo(0f, 94f); close()
        },
        ArtLake, 0.20f,
    )
    // 水面上的灯影
    for ((x, w) in listOf(54f to 2.6f, 65f to 3f, 84f to 3.4f, 34f to 3f, 18f to 2.4f)) {
        artLine(ArtGold, x - w, 73f, x + w, 73f, 1.2f, 0.45f)
        artLine(ArtGold, x - w * 0.7f, 76f, x + w * 0.7f, 76f, 1.0f, 0.32f)
    }
    artStroke(
        Path().apply { moveTo(4f, 86f); quadraticTo(20f, 83f, 36f, 86f); quadraticTo(50f, 88f, 64f, 85f) },
        ArtCream, 1.0f, 0.35f,
    )
    // 红帆船：两只珊瑚红的帆与木色船身
    val hull = Path().apply { moveTo(57f, 82f); quadraticTo(72f, 86f, 87f, 82f); lineTo(83f, 88f); lineTo(62f, 88f); close() }
    artFill(hull, ArtWarmRoof, 0.95f)
    artLine(ArtCream, 60f, 84f, 85f, 84f, 0.9f, 0.5f)
    artLine(ArtCream, 70f, 82f, 70f, 66f, 1.3f, 0.9f)
    val mainSail = Path().apply { moveTo(72f, 67f); quadraticTo(84f, 74f, 83f, 81f); lineTo(72f, 81f); close() }
    artFill(mainSail, ArtCoral, 0.95f)
    val foreSail = Path().apply { moveTo(68f, 70f); quadraticTo(62f, 76f, 63f, 81f); lineTo(68f, 81f); close() }
    artFill(foreSail, ArtCoral, 0.92f)
    for (y in listOf(72f, 75f, 78f)) artLine(ArtCream, 72.5f, y, 78.5f + (y - 72f) * 0.9f, y, 0.8f, 0.5f)
    artStroke(
        Path().apply { moveTo(52f, 90f); quadraticTo(62f, 87f, 72f, 90f); quadraticTo(80f, 92f, 92f, 89f) },
        ArtCream, 1.1f, 0.42f,
    )
    // 左侧远处的小帆影
    artLine(ArtCream, 12f, 82f, 12f, 74f, 1.1f, 0.42f)
    artFill(Path().apply { moveTo(13f, 75f); lineTo(19f, 81f); lineTo(13f, 81f); close() }, ArtCream, 0.32f)
}

// ---------------- 澳门 · 大三巴牌坊 ----------------

private fun DrawScope.drawRuinsOfStPauls() {
    // 南湾的阳光和云
    artCircle(ArtGold, 81f, 16f, 10f, 0.14f)
    artCircle(ArtGold, 81f, 16f, 5.8f, 0.95f)
    artStroke(
        Path().apply { moveTo(12f, 16f); quadraticTo(20f, 12f, 28f, 15f); quadraticTo(34f, 12f, 40f, 14f) },
        ArtCream, 1.0f, 0.32f,
    )
    // 后方的绿荫山丘
    artOval(ArtMint, -8f, 62f, 44f, 26f, 0.10f)
    artOval(ArtMint, 68f, 60f, 42f, 28f, 0.10f)
    // 石阶
    for (i in 0..3) {
        artRect(ArtCream, 24f + i * 3f, 82f + i * 2.4f, 52f - i * 6f, 2.4f, 0.55f - i * 0.08f)
    }
    // 牌坊立面：下宽上窄的五层石墙
    val facade = Path().apply {
        moveTo(26f, 82f); lineTo(26f, 50f); lineTo(33f, 50f); lineTo(33f, 43f); lineTo(39f, 43f); lineTo(39f, 38f)
        lineTo(45f, 38f); lineTo(45f, 31f); lineTo(55f, 31f); lineTo(55f, 38f); lineTo(61f, 38f); lineTo(61f, 43f)
        lineTo(67f, 43f); lineTo(67f, 50f); lineTo(74f, 50f); lineTo(74f, 82f); close()
    }
    artFill(facade, ArtCream, 0.78f)
    // 山花（三角楣）与十字架
    val pediment = Path().apply { moveTo(37f, 38f); lineTo(50f, 24f); lineTo(63f, 38f); close() }
    artFill(pediment, ArtCream, 0.88f)
    artLine(ArtWarmRoof, 50f, 24f, 50f, 16.5f, 1.4f, 0.95f)
    artLine(ArtWarmRoof, 46.8f, 20f, 53.2f, 20f, 1.3f, 0.95f)
    artCircle(ArtGold, 50f, 27.5f, 2.6f, 0.78f)
    // 石柱与檐口
    for (x in listOf(29f, 34f, 39f, 44f, 56f, 61f, 66f, 71f)) artLine(ArtWarmRoof, x, 50f, x, 82f, 1.2f, 0.50f)
    for ((y, l, r) in listOf(Triple(50f, 26f, 74f), Triple(56f, 28f, 72f), Triple(43f, 33f, 67f), Triple(38f, 39f, 61f))) {
        artLine(ArtWarmRoof, l, y, r, y, 1.2f, 0.55f)
    }
    // 门洞：中央拱门与两侧小龛
    artRect(ArtDeepTeal, 45f, 62f, 10f, 20f, 0.78f, radius = 5f)
    artRect(ArtDeepTeal, 35.5f, 68f, 5.5f, 9.5f, 0.60f, radius = 2.6f)
    artRect(ArtDeepTeal, 59f, 68f, 5.5f, 9.5f, 0.60f, radius = 2.6f)
    artRect(ArtDeepTeal, 35f, 58f, 5f, 6.5f, 0.62f, radius = 2f)
    artRect(ArtDeepTeal, 60f, 58f, 5f, 6.5f, 0.62f, radius = 2f)
    artRect(ArtDeepTeal, 47f, 53f, 6f, 7.5f, 0.62f, radius = 3f)
    // 石缝和雕花高光
    artLine(ArtWarmRoof, 30f, 58f, 44f, 58f, 0.7f, 0.34f)
    artLine(ArtWarmRoof, 56f, 58f, 70f, 58f, 0.7f, 0.34f)
    artLine(ArtGold, 28f, 76f, 44f, 76f, 0.9f, 0.35f)
    artLine(ArtGold, 56f, 76f, 72f, 76f, 0.9f, 0.35f)
    // 两侧的小花与草地
    for (x in listOf(10f, 16f, 82f, 88f)) {
        artLine(ArtMint, x, 86f, x, 79f, 0.9f, 0.45f)
        artCircle(ArtPink, x, 78f, 1.6f, 0.75f)
        artCircle(ArtGold, x + 4f, 83f, 1.2f, 0.55f)
    }
    artStroke(Path().apply { moveTo(6f, 90f); quadraticTo(18f, 87f, 28f, 90f) }, ArtCream, 1.0f, 0.28f)
    artStroke(Path().apply { moveTo(72f, 91f); quadraticTo(82f, 88f, 94f, 90f) }, ArtCream, 1.0f, 0.24f)
}

// ---------------- 台湾 · 台北 101 ----------------

private fun DrawScope.drawTaipei101() {
    // 山城的晨光与流云
    artCircle(ArtGold, 20f, 17f, 10f, 0.14f)
    artCircle(ArtGold, 20f, 17f, 5.8f, 0.95f)
    artStroke(
        Path().apply { moveTo(68f, 14f); quadraticTo(74f, 10f, 80f, 13f); quadraticTo(86f, 10f, 92f, 13f) },
        ArtCream, 1.0f, 0.32f,
    )
    // 远山与城市轮廓
    val hill = Path().apply {
        moveTo(0f, 76f); lineTo(10f, 66f); lineTo(20f, 70f); lineTo(34f, 62f); lineTo(46f, 70f); lineTo(58f, 64f)
        lineTo(74f, 72f); lineTo(88f, 64f); lineTo(100f, 72f)
        lineTo(100f, 90f); lineTo(0f, 90f); close()
    }
    artFill(hill, ArtCream, 0.08f)
    artRect(ArtCream, 8f, 75f, 6f, 12f, 0.28f, radius = 0.5f)
    artRect(ArtCream, 18f, 72f, 5f, 15f, 0.24f, radius = 0.5f)
    artRect(ArtCream, 74f, 74f, 6f, 13f, 0.26f, radius = 0.5f)
    artRect(ArtCream, 84f, 70f, 5f, 17f, 0.30f, radius = 0.5f)
    // 台北 101 的裙楼
    artRect(ArtCream, 33f, 82f, 34f, 6f, 0.78f, radius = 1.4f)
    artRect(ArtDeepTeal, 46f, 83.5f, 8f, 4.5f, 0.55f, radius = 1f)
    // 塔身：八段上宽下窄、像竹节一样层叠的玻璃塔节
    for (i in 0 until 8) {
        val baseY = 81f - i * 6.25f
        val topY = baseY - 5.3f
        val halfBottom = 6.6f - i * 0.26f
        val halfTop = halfBottom + 1.55f
        val tier = Path().apply {
            moveTo(50f - halfBottom, baseY)
            lineTo(50f - halfTop, topY)
            lineTo(50f + halfTop, topY)
            lineTo(50f + halfBottom, baseY)
            close()
        }
        artFill(tier, if (i % 2 == 0) ArtMint else ArtCream, if (i % 2 == 0) 0.88f else 0.78f)
        // 每一节的檐口亮线
        artLine(ArtCream, 50f - halfTop, topY, 50f + halfTop, topY, 1.25f, 0.9f)
        // 玻璃幕墙的竖向分格
        artLine(ArtDeepTeal, 50f, topY + 0.8f, 50f, baseY - 0.4f, 0.65f, 0.28f)
    }
    // 塔顶的珠宝与尖塔
    artRect(ArtCream, 46.5f, 28f, 7f, 4.5f, 0.85f, radius = 0.8f)
    artLine(ArtGold, 50f, 31f, 50f, 12.5f, 1.5f, 0.96f)
    artCircle(ArtGold, 50f, 23f, 1.7f, 0.95f)
    artLine(ArtGold, 50f, 18.5f, 50f, 15.5f, 1.0f, 0.8f)
    // 塔身周围的祥云
    artStroke(
        Path().apply { moveTo(6f, 52f); quadraticTo(14f, 49f, 22f, 52f); quadraticTo(28f, 49f, 34f, 51f) },
        ArtCream, 1.1f, 0.36f,
    )
    artStroke(
        Path().apply { moveTo(66f, 56f); quadraticTo(74f, 53f, 82f, 56f); quadraticTo(88f, 53f, 94f, 55f) },
        ArtCream, 1.1f, 0.32f,
    )
    // 地面
    artLine(ArtCream, 6f, 90f, 94f, 90f, 1.1f, 0.28f)
}
