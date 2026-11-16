package com.plantogether

import com.plantogether.config.ProductionConfigCheck
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class PlanTogetherApplication

fun main(args: Array<String>) {
    // 生产模式下先校验密钥，再启动 Spring —— 顺序反了就只会看到 jjwt 的一堆堆栈
    ProductionConfigCheck.verifyOrFail()
    runApplication<PlanTogetherApplication>(*args)
}
