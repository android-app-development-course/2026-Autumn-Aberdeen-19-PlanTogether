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
        // xian 是 xianggang 的前缀：不能因为去香港就把黄鹤楼/大雁塔画出来。
        assertNull(landmarkForDestination("xianggang"))
        assertNull(landmarkForDestination("Xianggang"))
        // 英文别名仍然可以独立成词或带标点出现。
        assertEquals(CityLandmark.WildGoosePagoda, landmarkForDestination("Xian, Shaanxi"))
    }
}
