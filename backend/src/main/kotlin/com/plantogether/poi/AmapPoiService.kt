package com.plantogether.poi

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * 高德 POI 搜索代理。
 *
 * 为什么要在后端转发，而不是 App 直接调高德：
 * 1. **Key 安全**：把 Key 打进 APK，任何人 unzip 一下就能拿走，然后拿你的配额去刷；
 *    放在后端，Key 只存在于服务器环境变量里。
 * 2. **配额控制**：高德按 Key 限 QPS，后端集中做缓存和限流，比每台手机各自去打更稳。
 * 3. **合规**：第三方数据统一从服务端出口出去，日后要换数据源（或加价购）只改一处。
 *
 * 只读官方 API 返回的结构化字段，不抓取网页、不存储对方的评价正文 —— 这是合规边界。
 */
@Service
class AmapPoiService(
    @Value("\${app.amap.key:}") private val apiKey: String,
    // 允许改成自建/镜像端点：本地联调时可以用假响应把整条链路跑通，不必消耗真实配额
    @Value("\${app.amap.endpoint:https://restapi.amap.com/v5/place/text}") private val endpoint: String,
    // 逆地理编码走另一套 v3 接口，单独一个开关，方便联调时只指向其中一个假服务
    @Value("\${app.amap.regeo-endpoint:https://restapi.amap.com/v3/geocode/regeo}") private val regeoEndpoint: String,
    // 正向地理编码（地址 → 坐标），用于「输入地名直接跳过去」
    @Value("\${app.amap.geo-endpoint:https://restapi.amap.com/v3/geocode/geo}") private val geoEndpoint: String,
    private val objectMapper: ObjectMapper,
) {

    private val log = LoggerFactory.getLogger(AmapPoiService::class.java)

    /** 没配 Key 时功能整体隐身，App 里显示「还没接地图服务」而不是报错。 */
    val configured: Boolean get() = apiKey.isNotBlank()

    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build()

    /** 搜索结果缓存：同一个城市 + 关键词 5 分钟内直接复用，省配额。 */
    private data class CacheEntry(val at: Long, val value: PoiSearchResponse)

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    private companion object {
        const val CACHE_TTL_MS = 5 * 60 * 1000L
        const val MAX_CACHE_SIZE = 200
    }

    /**
     * 按关键词搜地点。[city] 为空时不限城市。
     *
     * 用 v5 接口而不是 v3：v5 的 `show_fields=business` 才能一次拿到营业时间，
     * v3 要额外再打一次「POI 详情」接口，翻倍消耗配额。
     */
    fun search(keyword: String, city: String?, limit: Int = 10): PoiSearchResponse {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) {
            return PoiSearchResponse(configured = configured, items = emptyList(), message = "请输入要搜索的店名或地点")
        }
        if (!configured) {
            return PoiSearchResponse(
                configured = false,
                items = emptyList(),
                message = "服务端还没配置高德 Key，暂时搜不了",
            )
        }

        val safeLimit = limit.coerceIn(1, 25)
        val cacheKey = "${city.orEmpty()}|$trimmed|$safeLimit"
        cache[cacheKey]?.let { entry ->
            if (System.currentTimeMillis() - entry.at < CACHE_TTL_MS) return entry.value
            cache.remove(cacheKey)
        }

        val response = runCatching { callAmap(trimmed, city, safeLimit) }
            .getOrElse { ex ->
                log.warn("高德 POI 搜索失败: keyword={}, city={}", trimmed, city, ex)
                return PoiSearchResponse(
                    configured = true,
                    items = emptyList(),
                    message = "地图服务暂时连不上，请稍后再试",
                )
            }

        if (cache.size > MAX_CACHE_SIZE) cache.clear()
        cache[cacheKey] = CacheEntry(System.currentTimeMillis(), response)
        return response
    }

    private fun callAmap(keyword: String, city: String?, limit: Int): PoiSearchResponse {
        val query = buildString {
            append("key=").append(enc(apiKey))
            append("&keywords=").append(enc(keyword))
            append("&page_size=").append(limit)
            append("&page_num=1")
            // business 才会带评分/人均/营业时间/电话
            append("&show_fields=business")
            city?.takeIf { it.isNotBlank() }?.let {
                append("&region=").append(enc(it))
                append("&city_limit=true")
            }
        }

        val request = HttpRequest.newBuilder()
            .uri(URI.create("$endpoint?$query"))
            .timeout(Duration.ofSeconds(6))
            .header("Accept", "application/json")
            .GET()
            .build()

        val body = httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body()
        val root = objectMapper.readTree(body)

        // 高德成功时 status = "1"，失败时 infocode 会说明原因（如 10001 = Key 不对）
        val status = root.path("status").asText()
        if (status != "1") {
            val infoCode = root.path("infocode").asText()
            val info = root.path("info").asText()
            log.warn("高德返回失败: status={}, infocode={}, info={}", status, infoCode, info)
            val message = explainInfoCode(infoCode)
            return PoiSearchResponse(configured = true, items = emptyList(), message = message)
        }

        val pois = root.path("pois")
        val items = if (pois.isArray) {
            pois.mapNotNull { node -> node.toSuggestion() }
        } else {
            emptyList()
        }
        return PoiSearchResponse(configured = true, items = items)
    }

    private fun JsonNode.toSuggestion(): PoiSuggestion? {
        val id = path("id").asText().takeIf { it.isNotBlank() } ?: return null
        val name = path("name").asText().takeIf { it.isNotBlank() } ?: return null

        // v5 的经纬度是 "120.1489,30.2587" 这种单字符串，v3 时代是分开的 lon/lat 字段
        val location = path("location").asText()
        val (lng, lat) = parseLocation(location)

        val business = path("business")
        return PoiSuggestion(
            id = id,
            name = name,
            address = path("address").asText().takeIf { it.isNotBlank() && it != "[]" },
            latitude = lat,
            longitude = lng,
            type = path("type").asText().takeIf { it.isNotBlank() },
            rating = business.path("rating").asText().takeIf { it.isNotBlank() && it != "[]" },
            avgCost = business.path("cost").asText().takeIf { it.isNotBlank() && it != "[]" },
            tag = business.path("tag").asText().takeIf { it.isNotBlank() && it != "[]" },
            openTimeToday = business.path("opentime_today").asText().takeIf { it.isNotBlank() && it != "[]" },
            tel = business.path("tel").asText().takeIf { it.isNotBlank() && it != "[]" },
            businessArea = business.path("business_area").asText().takeIf { it.isNotBlank() && it != "[]" },
        )
    }

    private fun parseLocation(raw: String): Pair<Double?, Double?> {
        val parts = raw.split(",")
        if (parts.size != 2) return null to null
        return parts[0].trim().toDoubleOrNull() to parts[1].trim().toDoubleOrNull()
    }

    // ---------------- 逆地理编码（经纬度 → 地址） ----------------

    /** 同样的「城市 + 坐标」5 分钟缓存，降到小数点后 4 位（约 11 米）后才当同一个点。 */
    private data class RegeoCacheEntry(val at: Long, val value: ReverseGeocodeResult)

    private val regeoCache = ConcurrentHashMap<String, RegeoCacheEntry>()

    /**
     * 把经纬度翻译成地址。[latitude]/[longitude] 越界或为 null 时直接返回空结果。
     *
     * 用 v3 的 `geocode/regeo`：v5 没有逆地理编码。`extensions=base` 只取
     * addressComponent + formatted_address，够显示街道和商圈，返回体也小
     * （`all` 会多带一堆道路交叉口和 POI 列表，白花流量）。
     */
    fun reverseGeocode(latitude: Double?, longitude: Double?, radius: Int = 200): ReverseGeocodeResult {
        if (!configured) {
            return ReverseGeocodeResult(
                address = null, province = null, city = null, district = null,
                township = null, street = null, businessArea = null,
                configured = false, message = "服务端还没配置高德 Key，暂时翻不了地址",
            )
        }
        if (latitude == null || longitude == null ||
            latitude !in -90.0..90.0 || longitude !in -180.0..180.0
        ) {
            return ReverseGeocodeResult(
                address = null, province = null, city = null, district = null,
                township = null, street = null, businessArea = null,
                configured = true, message = "坐标不合法",
            )
        }

        // 高德要求「经度,纬度」这个顺序，写反了会落到地球另一头
        val cacheKey = "%.4f,%.4f".format(Locale.US, longitude, latitude)
        regeoCache[cacheKey]?.let { entry ->
            if (System.currentTimeMillis() - entry.at < CACHE_TTL_MS) return entry.value
            regeoCache.remove(cacheKey)
        }

        val result = runCatching { callRegeo(latitude, longitude, radius.coerceIn(0, 3000)) }
            .getOrElse { ex ->
                log.warn("高德逆地理编码失败: lat={}, lng={}", latitude, longitude, ex)
                return ReverseGeocodeResult(
                    address = null, province = null, city = null, district = null,
                    township = null, street = null, businessArea = null,
                    configured = true, message = "地图服务暂时连不上，请稍后再试",
                )
            }

        if (regeoCache.size > MAX_CACHE_SIZE) regeoCache.clear()
        regeoCache[cacheKey] = RegeoCacheEntry(System.currentTimeMillis(), result)
        return result
    }

    private fun callRegeo(latitude: Double, longitude: Double, radius: Int): ReverseGeocodeResult {
        val location = "%.6f,%.6f".format(Locale.US, longitude, latitude)
        val query = buildString {
            append("key=").append(enc(apiKey))
            append("&location=").append(enc(location))
            append("&extensions=base")
            append("&radius=").append(radius)
            append("&batch=false")
        }

        val request = HttpRequest.newBuilder()
            .uri(URI.create("$regeoEndpoint?$query"))
            .timeout(Duration.ofSeconds(6))
            .header("Accept", "application/json")
            .GET()
            .build()

        val body = httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body()
        val root = objectMapper.readTree(body)

        if (root.path("status").asText() != "1") {
            val infoCode = root.path("infocode").asText()
            val info = root.path("info").asText()
            log.warn("高德逆地理编码返回失败: infocode={}, info={}", infoCode, info)
            val message = explainInfoCode(infoCode)
            return ReverseGeocodeResult(
                address = null, province = null, city = null, district = null,
                township = null, street = null, businessArea = null,
                configured = true, message = message,
            )
        }

        val regeocode = root.path("regeocode")
        val component = regeocode.path("addressComponent")
        // 高德在「没有内容」时会返回空数组 []，不是空字符串，得一起挡掉
        fun JsonNode.clean(): String? =
            asText().takeIf { it.isNotBlank() && it != "[]" }

        val businessAreas = component.path("businessAreas")
        val businessArea = if (businessAreas.isArray && businessAreas.size() > 0) {
            businessAreas[0].path("name").clean()
        } else {
            null
        }

        return ReverseGeocodeResult(
            address = regeocode.path("formatted_address").clean()?.takeIf { it.isNotEmpty() },
            province = component.path("province").clean(),
            city = component.path("city").clean(),
            district = component.path("district").clean(),
            township = component.path("township").clean(),
            street = component.path("streetNumber").path("street").clean(),
            businessArea = businessArea,
            configured = true,
        )
    }

    // ---------------- 跳转搜索（POI + 正向地理编码，两路合并） ----------------

    private data class LookupCacheEntry(val at: Long, val value: GeoLookupResponse)

    private val lookupCache = ConcurrentHashMap<String, LookupCacheEntry>()

    /**
     * 「搜个地方，让我跳过去」。同时打 POI 搜索和正向地理编码，把两边结果合起来。
     *
     * 为什么不只用 POI：POI 搜不动纯地址。「北山街32号」在 POI 里会被拆成关键词，
     * 返回那附近的餐厅；而地理编码能直接给出门牌坐标。
     *
     * 为什么不只用地理编码：「西湖断桥」在地理编码里只到「区县」级，偏两公里；
     * POI 却能精确到景点本身，还带 4.9 的评分。
     *
     * 所以两路都要，然后按距离去重：和某条 POI 结果相距不到 300 米的 geo 结果丢掉
     * （那基本是同一个地方的两种描述）。
     */
    fun lookupSpot(keyword: String, city: String?, limit: Int = 8): GeoLookupResponse {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) {
            return GeoLookupResponse(configured = configured, items = emptyList(), message = "请输入地名或地址")
        }
        if (!configured) {
            return GeoLookupResponse(
                configured = false,
                items = emptyList(),
                message = "服务端还没配置高德 Key，暂时搜不了",
            )
        }

        val safeLimit = limit.coerceIn(1, 15)
        val cacheKey = "lookup|${city.orEmpty()}|$trimmed|$safeLimit"
        lookupCache[cacheKey]?.let { entry ->
            if (System.currentTimeMillis() - entry.at < CACHE_TTL_MS) return entry.value
            lookupCache.remove(cacheKey)
        }

        // 高德是模糊匹配：搜「不存在的地方xyz」会返回一串「不存驿站」。
        // 那不算「找到了」，得先按字符重合度筛一道，否则用户输错一个字
        // 也会看到一堆陌生地名（还找不到哪个是自己要的）。
        val poiResponse = runCatching { search(trimmed, city, safeLimit) }.getOrNull()
        // POI 报错（Key 失效 / 配额 / 限流）时记下来，两路都空的时候要原样告诉用户，
        // 不然「配额用完了」会显示成「没找到这个地方」—— 用户会以为是自己搜错了
        val poiIssue = poiResponse?.message
        val poiItems = poiResponse
            ?.takeIf { it.configured }
            ?.items
            .orEmpty()
            .filter { !needsRelevanceCheck(trimmed) || sharesEnough(trimmed, it.name) || sharesEnough(trimmed, it.address) }
            .map { it.toGeoLocation() }

        val geoItems = runCatching { callGeo(trimmed, city, safeLimit) }
            .getOrElse { ex ->
                log.warn("高德地理编码失败: keyword={}, city={}", trimmed, city, ex)
                emptyList()
            }
            .filter { !needsRelevanceCheck(trimmed) || sharesEnough(trimmed, it.address) }

        // 合并的排序和去重要讲究，否则「北山街32号」会翻车：
        // 地理编码给出的是精确门牌（120.148970,30.259449），
        // 而 POI 那边会把「北山街32号」当成关键词，返回地址恰好是这栋楼的
        // 「钱江餐厅」「坚匏别墅」。两者相距不到 100 米 —— 如果简单地
        // 「geo 挨着 poi 就丢掉」，被丢的恰恰是用户真正要的那个门牌。
        //
        // 所以分三层：
        //   1. 精确的 geo（门牌号 / 兴趣点）排最前 —— 这是「你要的那个地址」本身
        //   2. POI 结果 —— 有店名、有评分，用来挑「去哪家」
        //   3. 粗糙的 geo（村庄/区县/城市）—— 只在没被前两层覆盖时补一条
        val preciseGeo = geoItems.filter { it.isPrecise() }
        val coarseGeo = geoItems.filterNot { it.isPrecise() }

        val merged = buildList {
            addAll(preciseGeo)
            addAll(poiItems)
            coarseGeo.forEach { candidate ->
                val tooClose = any { existing ->
                    distanceMeters(existing.latitude, existing.longitude, candidate.latitude, candidate.longitude) < 300.0
                }
                if (!tooClose) add(candidate)
            }
        }
            // 同一个名字 + 几乎同一个坐标只留一条（POI 有时会重复返回）
            .distinctBy { "${it.name.orEmpty()}|${"%.3f".format(Locale.US, it.latitude ?: 0.0)},${"%.3f".format(Locale.US, it.longitude ?: 0.0)}" }
            .take(safeLimit)

        val usedSources = when {
            poiItems.isNotEmpty() && geoItems.isNotEmpty() -> "poi+geo"
            poiItems.isNotEmpty() -> "poi"
            geoItems.isNotEmpty() -> "geo"
            else -> null
        }

        val response = if (merged.isEmpty()) {
            GeoLookupResponse(
                configured = true,
                items = emptyList(),
                usedSources = usedSources,
                message = poiIssue ?: "没找到「$trimmed」，换个说法试试（加个城市名通常更准）",
            )
        } else {
            GeoLookupResponse(configured = true, items = merged, usedSources = usedSources)
        }

        // 只缓存「真的搜到了」或「确实是空」的结果。
        // 高德报错（限流/配额/Key 失效）不缓存 —— 否则用户碰上一次限流，
        // 接下来 5 分钟搜什么都只会看到同一条错误。
        if (poiIssue == null) {
            if (lookupCache.size > MAX_CACHE_SIZE) lookupCache.clear()
            lookupCache[cacheKey] = LookupCacheEntry(System.currentTimeMillis(), response)
        }
        return response
    }

    /**
     * 把高德的 infocode 翻成人话。
     *
     * 10020 和 10021 常被混成一回事，其实是两种完全不同的处境：
     * - 10020 DAILY_QUERY_OVER_LIMIT：今天的免费额度用完了，等明天
     * - 10021 CUQPS_HAS_EXCEEDED_THE_LIMIT：每秒请求数超了，等两三秒就行
     * 把 10021 也说成「今日配额用完」会让用户以为一整天都不能用了。
     */
    private fun explainInfoCode(infoCode: String): String = when (infoCode) {
        "10001", "10002", "10003", "10004" -> "服务端的高德 Key 无效或已过期"
        "10020", "10029" -> "高德地图今日配额已用完，明天再试"
        "10021" -> "请求太频繁了，等几秒再试"
        else -> "地图服务返回异常，请稍后再试"
    }

    /**
     * 关键词和候选文本有没有足够重合？
     *
     * 高德是模糊匹配：搜「不存在的地方xyz」会返回一串叫「不存驿站」的店，
     * 搜错一个字也会出来一堆陌生地名。得筛一道，但不能筛太狠 ——
     * 「西湖断桥」和「杭州西湖风景名胜区-断桥残雪」之间**没有**连续三字相合
     * （只有「西湖」和「断桥」各自两字），按连续子串判会把这个正确答案筛掉。
     *
     * 所以用「最长公共子序列占关键词的比例」：
     * - 「西湖断桥」vs「杭州西湖风景名胜区-断桥残雪」→ 4/4 = 1.0，留下
     * - 「不存在的地方xyz」vs「不存驿站」→ 2/8 = 0.25，丢掉
     *
     * 阈值 0.6，至少两个字符 —— 太短的词（「寺」「湖」）靠别的规则兜。
     */
    /**
     * 要不要做「关键词重合度」这道筛。
     *
     * 这道筛是为中文准备的：高德对中文是模糊匹配，搜「不存在的地方xyz」会返回
     * 一串「不存驿站」，不筛的话用户看到的全是陌生地名。
     *
     * 但英文/数字关键词不能筛 —— 高德会把 Starbucks 正确匹配成「星巴克(岭南
     * 天地璟廷店)」，两者一个汉字都不重合，筛完就成了「没找到」。这种词干脆
     * 信高德自己的排序。
     */
    private fun needsRelevanceCheck(keyword: String): Boolean =
        keyword.any { it.code in 0x4E00..0x9FFF || it.code in 0x3400..0x4DBF }

    private fun sharesEnough(keyword: String, candidate: String?): Boolean {
        if (candidate.isNullOrBlank()) return false
        if (keyword.length <= 2) return candidate.contains(keyword)
        var best = 0
        val prev = IntArray(candidate.length + 1)
        val curr = IntArray(candidate.length + 1)
        for (i in 1..keyword.length) {
            for (j in 1..candidate.length) {
                curr[j] = if (keyword[i - 1] == candidate[j - 1]) {
                    prev[j - 1] + 1
                } else {
                    maxOf(prev[j], curr[j - 1])
                }
            }
            System.arraycopy(curr, 0, prev, 0, curr.size)
        }
        best = prev[candidate.length]
        if (best < 2) return false
        // 两边比例取大的那个。为什么不能只看「占关键词多少」：
        // 用户搜「佛山祖庙」，POI 返回的名字就叫「祖庙」——
        // 按关键词长度算是 2/4 = 0.5，会被当成不相关筛掉，
        // 可它明明是「关键词里包含了这个店的全名」。
        val byKeyword = best.toDouble() / keyword.length
        val byCandidate = best.toDouble() / candidate.length
        return maxOf(byKeyword, byCandidate) >= 0.6
    }

    /**
     * 这条地理编码结果够不够精确？「就是这儿」才算。
     *
     * 高德的 level 实测值：门址 / 门牌号 / 兴趣点 / 村庄 / 乡镇 / 区县 / 城市 / 省。
     * 注意「门址」和「门牌号」是两个不同的值，都得算精确 ——
     * 「北山街32号」返回的正是「门址」，只认「门牌」会把它漏掉。
     */
    private fun GeoLocation.isPrecise(): Boolean {
        val lv = level ?: return false
        return lv.contains("门") || lv.contains("兴趣点")
    }

    private fun PoiSuggestion.toGeoLocation() = GeoLocation(
        name = name,
        address = address,
        latitude = latitude,
        longitude = longitude,
        source = "poi",
        level = null,
        rating = rating,
    )

    private fun callGeo(keyword: String, city: String?, limit: Int): List<GeoLocation> {
        val query = buildString {
            append("key=").append(enc(apiKey))
            append("&address=").append(enc(keyword))
            city?.takeIf { it.isNotBlank() }?.let { append("&city=").append(enc(it)) }
            append("&batch=false")
        }

        val request = HttpRequest.newBuilder()
            .uri(URI.create("$geoEndpoint?$query"))
            .timeout(Duration.ofSeconds(6))
            .header("Accept", "application/json")
            .GET()
            .build()

        val body = httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body()
        val root = objectMapper.readTree(body)

        if (root.path("status").asText() != "1") {
            val infoCode = root.path("infocode").asText()
            val info = root.path("info").asText()
            log.warn("高德地理编码返回失败: infocode={}, info={}", infoCode, info)
            return emptyList()
        }

        val geocodes = root.path("geocodes")
        if (!geocodes.isArray) return emptyList()

        return geocodes.take(limit).mapNotNull { node ->
            val location = node.path("location").asText()
            val (lng, lat) = parseLocation(location)
            if (lat == null || lng == null) return@mapNotNull null
            val formatted = node.path("formatted_address").asText()
            GeoLocation(
                name = null,
                address = formatted.takeIf { it.isNotBlank() && it != "[]" },
                latitude = lat,
                longitude = lng,
                source = "geo",
                level = node.path("level").asText().takeIf { it.isNotBlank() && it != "[]" },
                rating = null,
            )
        }
    }

    /** 两点间距离（米），用 haversine。只用来判「是不是同一个地方」，精度够。 */
    private fun distanceMeters(lat1: Double?, lng1: Double?, lat2: Double?, lng2: Double?): Double {
        if (lat1 == null || lng1 == null || lat2 == null || lng2 == null) return Double.MAX_VALUE
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = kotlin.math.sin(dLat / 2).let { it * it } +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLng / 2).let { it * it }
        return 2 * r * kotlin.math.asin(kotlin.math.sqrt(a))
    }

    private fun enc(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)
}
