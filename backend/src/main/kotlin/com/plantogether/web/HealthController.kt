package com.plantogether.web

import com.plantogether.poi.AmapPoiService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * 健康检查，不需要登录 —— App 的「服务器设置」用它试连。
 *
 * `amap` 这个字段是给队友看的：连上了之后至少能知道「这台服务器有没有接高德」，
 * 免得搜店名搜不出东西时以为是 App 坏了。没配 Key 不算错，只是一个能力开关。
 */
@RestController
@RequestMapping("/api")
class HealthController(
    private val amapPoiService: AmapPoiService,
) {

    @GetMapping("/health")
    fun health(): Map<String, String> = mapOf(
        "status" to "ok",
        "service" to "plantogether-backend",
        "amap" to if (amapPoiService.configured) "on" else "off",
    )
}
