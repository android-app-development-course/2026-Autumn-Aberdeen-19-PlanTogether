package com.plantogether.config

import org.slf4j.LoggerFactory

/**
 * 上线前的最后一道闸：生产模式下 JWT 密钥必须是外部传进来的强密钥。
 *
 * 为什么需要它：仓库里 `application.yml` 那个 `PLANTOGETHER_DEV_SECRET_KEY_CHANGE_ME...`
 * 是明文写在版本库里的占位串，任何人翻到源码都能拿它伪造任意用户的 token。
 * 开发时省事，上线就等于把门开着。与其写一段注释提醒，不如让它直接启动失败 ——
 * 部署时忘了配变量，宁可起不来也不要裸奔。
 *
 * 为什么在 main() 里而不是做成 @Component：一开始用的是 @PostConstruct，
 * 结果 JwtService 的构造函数先抛了 `WeakKeyException: key byte array is 0 bits`，
 * 用户看到的是一大段 jjwt 堆栈，而不是「你没配密钥」。检查必须比所有 Bean 都早。
 */
object ProductionConfigCheck {

    private val log = LoggerFactory.getLogger(ProductionConfigCheck::class.java)

    /** 供 main 调用；不通过就抛异常，让进程立刻退出。 */
    fun verifyOrFail(
        profile: String? = System.getenv("SPRING_PROFILES_ACTIVE"),
        secret: String? = System.getenv("PLANTOGETHER_JWT_SECRET"),
    ) {
        val isProd = profile.orEmpty().split(',').any { it.trim().equals("prod", ignoreCase = true) }
        if (!isProd) return

        val value = secret.orEmpty()
        val bytes = value.toByteArray(Charsets.UTF_8).size
        when {
            value.isBlank() -> fail(
                "生产模式必须设置 PLANTOGETHER_JWT_SECRET 环境变量。\n" +
                    "  生成一个：openssl rand -base64 48\n" +
                    "  然后：export PLANTOGETHER_JWT_SECRET=\"刚才那串\"",
            )

            value.contains("CHANGE_ME") || value.contains("DEV_SECRET") -> fail(
                "PLANTOGETHER_JWT_SECRET 还是开发用的占位串，换成一个真随机值。\n" +
                    "  生成一个：openssl rand -base64 48",
            )

            bytes < 32 -> fail(
                "PLANTOGETHER_JWT_SECRET 太短了（当前 $bytes 字节，至少要 32 字节 / 256 位）。\n" +
                    "  生成一个：openssl rand -base64 48",
            )

            else -> log.info("生产模式配置检查通过（JWT 密钥 $bytes 字节）")
        }
    }

    private fun fail(message: String): Nothing {
        log.error("启动被拒绝：$message")
        throw IllegalStateException(message)
    }
}
