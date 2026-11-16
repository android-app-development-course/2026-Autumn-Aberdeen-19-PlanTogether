package com.plantogether.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Collections
import java.util.concurrent.TimeUnit

/**
 * 地图瓦片（raster tile）的取与缓存。
 *
 * 为什么自己拉瓦片、不接地图 SDK：
 * - 地图 SDK 要单独申请 Key、要定位权限、APK 会涨十几 MB；
 * - 我们只需要「让人在地图上点一个位置」这一件事，自己画就够了。
 *
 * 瓦片来源是高德的公开瓦片服务（style=7 标准图，中文标注）。
 * 这是课程项目里的演示用法；真要商用得走高德官方的地图 SDK 授权。
 */
object MapTiles {

    const val TILE_SIZE = 256

    /** 高德瓦片有 4 个镜像域名，轮着用能少撞到限流。 */
    private val hosts = listOf("wprd01", "wprd02", "wprd03", "wprd04")

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    /** 内存缓存：最多 96 张。RGB_565 每张约 128KB，上限约 12MB。 */
    private val memory: MutableMap<String, Bitmap> = Collections.synchronizedMap(
        object : LinkedHashMap<String, Bitmap>(128, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean =
                size > 96
        },
    )

    private fun key(z: Int, x: Int, y: Int) = "$z/$x/$y"

    /** 同步查内存缓存 —— 拖动时每帧都要用，不能挂起。 */
    fun peek(z: Int, x: Int, y: Int): Bitmap? = memory[key(z, x, y)]

    private fun cacheFile(context: Context, z: Int, x: Int, y: Int): File =
        File(File(File(context.cacheDir, "map_tiles"), "$z"), "$x").let { dir ->
            dir.mkdirs()
            File(dir, "$y.png")
        }

    private fun urlFor(z: Int, x: Int, y: Int): String {
        val host = hosts[Math.floorMod(x + y, hosts.size)]
        return "https://$host.is.autonavi.com/appmaptile" +
            "?lang=zh_cn&size=1&scl=1&style=7&x=$x&y=$y&z=$z"
    }

    /**
     * 取一张瓦片：内存 → 磁盘 → 网络。
     * 失败返回 null（调用方画占位块，不要崩）。
     */
    suspend fun load(context: Context, z: Int, x: Int, y: Int): Bitmap? {
        peek(z, x, y)?.let { return it }
        val k = key(z, x, y)

        return withContext(Dispatchers.IO) {
            val file = cacheFile(context, z, x, y)
            if (file.exists() && file.length() > 0) {
                decode(file.readBytes())?.let { bmp ->
                    memory[k] = bmp
                    return@withContext bmp
                }
            }

            runCatching {
                val request = Request.Builder().url(urlFor(z, x, y)).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val bytes = response.body?.bytes() ?: return@use null
                    val bmp = decode(bytes) ?: return@use null
                    runCatching { file.writeBytes(bytes) }
                    memory[k] = bmp
                    bmp
                }
            }.getOrNull()
        }
    }

    private fun decode(bytes: ByteArray): Bitmap? = runCatching {
        val options = BitmapFactory.Options().apply {
            // 瓦片是地图底图，不需要高保真，省一半内存
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }.getOrNull()

    /** 退出登录/换服务器时不必清，但提供入口，方便以后加「清缓存」。 */
    fun clearMemory() = memory.clear()
}
