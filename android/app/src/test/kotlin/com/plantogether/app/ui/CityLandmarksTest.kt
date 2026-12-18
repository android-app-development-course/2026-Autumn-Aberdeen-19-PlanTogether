package com.plantogether.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 地标白名单的回归测试：只给「有明确标志」的大城市画小景，
 * 小地方、空白目的地和容易误伤的拼音不能乱配图案。
 */
class CityLandmarksTest {

    @Test
    fun `hangzhou destinations get west lake`() {
        assertEquals(CityLandmark.WestLake, landmarkForDestination("杭州"))
        assertEquals(CityLandmark.WestLake, landmarkForDestination("杭州市"))
        assertEquals(CityLandmark.WestLake, landmarkForDestination("周末去杭州（Demo）"))
        assertEquals(CityLandmark.WestLake, landmarkForDestination("杭州西湖"))
        assertEquals(CityLandmark.WestLake, landmarkForDestination("hangzhou"))
        assertEquals(CityLandmark.WestLake, landmarkForDestination("Hangzhou"))
    }

    @Test
    fun `other supported landmark cities map to their own art`() {
        assertEquals(CityLandmark.TempleOfHeaven, landmarkForDestination("北京"))
        assertEquals(CityLandmark.TempleOfHeaven, landmarkForDestination("beijing"))
        assertEquals(CityLandmark.OrientalPearl, landmarkForDestination("上海"))
        assertEquals(CityLandmark.CantonTower, landmarkForDestination("广州"))
        assertEquals(CityLandmark.WildGoosePagoda, landmarkForDestination("西安市"))
        assertEquals(CityLandmark.WildGoosePagoda, landmarkForDestination("xi'an"))
        assertEquals(CityLandmark.YellowCraneTower, landmarkForDestination("武汉"))
        assertEquals(CityLandmark.PandaBamboo, landmarkForDestination("成都"))
    }

    @Test
    fun `second batch of landmark cities maps by city name and pinyin`() {
        val cases = listOf(
            Triple("重庆", "chongqing", CityLandmark.Hongyadong),
            Triple("天津", "tianjin", CityLandmark.TianjinEye),
            Triple("南京", "nanjing", CityLandmark.NanjingCityWall),
            Triple("苏州", "suzhou", CityLandmark.SuzhouGarden),
            Triple("长沙", "changsha", CityLandmark.AiwanPavilion),
            Triple("哈尔滨", "harbin", CityLandmark.SaintSophia),
            Triple("青岛", "qingdao", CityLandmark.ZhanqiaoPavilion),
            Triple("厦门", "xiamen", CityLandmark.XiamenTwinSails),
            Triple("桂林", "guilin", CityLandmark.ElephantTrunkHill),
            Triple("拉萨", "lhasa", CityLandmark.PotalaPalace),
        )
        for ((cn, pinyin, expected) in cases) {
            assertEquals(expected, landmarkForDestination(cn))
            assertEquals(expected, landmarkForDestination("周末去${cn}（Demo）"))
            assertEquals(expected, landmarkForDestination(pinyin))
        }
    }

    @Test
    fun `second batch aliases cover nicknames and landmarks`() {
        assertEquals(CityLandmark.Hongyadong, landmarkForDestination("洪崖洞"))
        assertEquals(CityLandmark.NanjingCityWall, landmarkForDestination("金陵"))
        assertEquals(CityLandmark.SuzhouGarden, landmarkForDestination("姑苏"))
        assertEquals(CityLandmark.AiwanPavilion, landmarkForDestination("岳麓山"))
        assertEquals(CityLandmark.SaintSophia, landmarkForDestination("索菲亚教堂"))
        assertEquals(CityLandmark.ZhanqiaoPavilion, landmarkForDestination("栈桥"))
        assertEquals(CityLandmark.XiamenTwinSails, landmarkForDestination("鼓浪屿"))
        assertEquals(CityLandmark.ElephantTrunkHill, landmarkForDestination("漓江"))
        assertEquals(CityLandmark.PotalaPalace, landmarkForDestination("布达拉宫"))
    }

    @Test
    fun `every provincial level region has its own illustration`() {
        // 23 省 + 5 自治区 + 4 直辖市 + 2 特别行政区 = 34 个省级行政区。
        val byRegion = linkedMapOf(
            "北京" to CityLandmark.TempleOfHeaven,
            "天津" to CityLandmark.TianjinEye,
            "上海" to CityLandmark.OrientalPearl,
            "重庆" to CityLandmark.Hongyadong,
            "河北" to CityLandmark.ZhaozhouBridge,
            "山西" to CityLandmark.HangingTemple,
            "辽宁" to CityLandmark.ShenyangPalace,
            "吉林" to CityLandmark.ChangbaiLake,
            "黑龙江" to CityLandmark.SaintSophia,
            "江苏" to CityLandmark.NanjingCityWall,
            "浙江" to CityLandmark.WestLake,
            "安徽" to CityLandmark.HuangshanPine,
            "福建" to CityLandmark.XiamenTwinSails,
            "江西" to CityLandmark.TengwangPavilion,
            "山东" to CityLandmark.ZhanqiaoPavilion,
            "河南" to CityLandmark.LongmenGrottoes,
            "湖北" to CityLandmark.YellowCraneTower,
            "湖南" to CityLandmark.AiwanPavilion,
            "广东" to CityLandmark.CantonTower,
            "海南" to CityLandmark.HainanIsland,
            "四川" to CityLandmark.PandaBamboo,
            "贵州" to CityLandmark.HuangguoshuWaterfall,
            "云南" to CityLandmark.DaliPagodas,
            "陕西" to CityLandmark.WildGoosePagoda,
            "甘肃" to CityLandmark.CrescentLake,
            "青海" to CityLandmark.QinghaiLake,
            "台湾" to CityLandmark.Taipei101,
            "内蒙古" to CityLandmark.GrasslandYurt,
            "广西" to CityLandmark.ElephantTrunkHill,
            "西藏" to CityLandmark.PotalaPalace,
            "宁夏" to CityLandmark.WesternXiaTombs,
            "新疆" to CityLandmark.TianshanLake,
            "香港" to CityLandmark.VictoriaHarbour,
            "澳门" to CityLandmark.RuinsOfStPauls,
        )
        assertEquals(34, byRegion.size)
        assertEquals("每个省级行政区要有不同的画面", 34, byRegion.values.toSet().size)
        for ((region, expected) in byRegion) {
            assertEquals("省名：$region", expected, landmarkForDestination(region))
            assertEquals("省名带旅行前缀：$region", expected, landmarkForDestination("周末去${region}（Demo）"))
        }
        // 35 幅画 / 34 个省级行政区：江苏有南京和苏州两幅。
        assertEquals(35, CityLandmark.entries.size)
        assertEquals(CityLandmark.NanjingCityWall, landmarkForDestination("南京"))
        assertEquals(CityLandmark.SuzhouGarden, landmarkForDestination("苏州"))
        assertEquals(CityLandmark.NanjingCityWall, landmarkForDestination("江苏"))
    }

    @Test
    fun `third batch aliases cover capitals landmarks and pinyin`() {
        val cases = listOf(
            Triple("石家庄", "hebei", CityLandmark.ZhaozhouBridge),
            Triple("赵州桥", "zhaozhou", CityLandmark.ZhaozhouBridge),
            Triple("太原", "datong", CityLandmark.HangingTemple),
            Triple("悬空寺", "shanxi", CityLandmark.HangingTemple),
            Triple("呼和浩特", "hohhot", CityLandmark.GrasslandYurt),
            Triple("呼伦贝尔", "hulunbuir", CityLandmark.GrasslandYurt),
            Triple("沈阳", "shenyang", CityLandmark.ShenyangPalace),
            Triple("沈阳故宫", "liaoning", CityLandmark.ShenyangPalace),
            Triple("长春", "changchun", CityLandmark.ChangbaiLake),
            Triple("长白山", "jilin", CityLandmark.ChangbaiLake),
            Triple("合肥", "hefei", CityLandmark.HuangshanPine),
            Triple("黄山", "huangshan", CityLandmark.HuangshanPine),
            Triple("南昌", "nanchang", CityLandmark.TengwangPavilion),
            Triple("滕王阁", "jiangxi", CityLandmark.TengwangPavilion),
            Triple("郑州", "zhengzhou", CityLandmark.LongmenGrottoes),
            Triple("龙门石窟", "luoyang", CityLandmark.LongmenGrottoes),
            Triple("三亚", "sanya", CityLandmark.HainanIsland),
            Triple("海口", "haikou", CityLandmark.HainanIsland),
            Triple("贵阳", "guiyang", CityLandmark.HuangguoshuWaterfall),
            Triple("黄果树", "guizhou", CityLandmark.HuangguoshuWaterfall),
            Triple("昆明", "kunming", CityLandmark.DaliPagodas),
            Triple("大理", "dali", CityLandmark.DaliPagodas),
            Triple("洱海", "yunnan", CityLandmark.DaliPagodas),
            Triple("兰州", "lanzhou", CityLandmark.CrescentLake),
            Triple("敦煌", "dunhuang", CityLandmark.CrescentLake),
            Triple("月牙泉", "gansu", CityLandmark.CrescentLake),
            Triple("西宁", "xining", CityLandmark.QinghaiLake),
            Triple("青海湖", "qinghai", CityLandmark.QinghaiLake),
            Triple("银川", "yinchuan", CityLandmark.WesternXiaTombs),
            Triple("西夏王陵", "ningxia", CityLandmark.WesternXiaTombs),
            Triple("乌鲁木齐", "urumqi", CityLandmark.TianshanLake),
            Triple("天山天池", "xinjiang", CityLandmark.TianshanLake),
            Triple("喀什", "kashgar", CityLandmark.TianshanLake),
            Triple("香港", "hongkong", CityLandmark.VictoriaHarbour),
            Triple("维多利亚港", "xianggang", CityLandmark.VictoriaHarbour),
            Triple("澳门", "macau", CityLandmark.RuinsOfStPauls),
            Triple("大三巴", "macao", CityLandmark.RuinsOfStPauls),
            Triple("台北", "taipei", CityLandmark.Taipei101),
            Triple("台湾", "taiwan", CityLandmark.Taipei101),
            Triple("台北101", "台北101", CityLandmark.Taipei101),
            Triple("高雄", "kaohsiung", CityLandmark.Taipei101),
        )
        for ((cn, latin, expected) in cases) {
            assertEquals("城市/地标：$cn", expected, landmarkForDestination(cn))
            assertEquals("拼音/英文：$latin", expected, landmarkForDestination(latin))
        }
    }

    @Test
    fun `small places without an agreed landmark stay clean`() {
        assertNull(landmarkForDestination("莫干山"))
        assertNull(landmarkForDestination("千岛湖"))
        assertNull(landmarkForDestination("乌镇"))
        assertNull(landmarkForDestination("h"))
        assertNull(landmarkForDestination(""))
        assertNull(landmarkForDestination("   "))
        assertNull(landmarkForDestination(null))
    }

    @Test
    fun `latin aliases are matched as words not raw substrings`() {
        // xian 是 xianggang 的前缀：xianggang 现在是香港的合法别名，会得到维多利亚港；
        // 但不是别名的词（如 xianning）不能因为前缀被误判成西安。
        assertEquals(CityLandmark.VictoriaHarbour, landmarkForDestination("xianggang"))
        assertEquals(CityLandmark.VictoriaHarbour, landmarkForDestination("Xianggang"))
        assertNull(landmarkForDestination("xianning"))
        // 英文别名仍然可以独立成词或带标点出现。
        assertEquals(CityLandmark.WildGoosePagoda, landmarkForDestination("Xian, Shaanxi"))
    }
}
