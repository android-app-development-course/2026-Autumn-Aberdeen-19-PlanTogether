FROM eclipse-temurin:21-jdk AS build
WORKDIR /src

# 先只拷构建脚本，让依赖解析这一层能被 Docker 缓存住 —— 改一行 Kotlin 不用重新下依赖
COPY gradle gradle
COPY gradlew gradlew
COPY settings.gradle.kts build.gradle.kts gradle.properties ./
RUN chmod +x gradlew && ./gradlew --no-daemon --version

COPY src src
RUN ./gradlew --no-daemon bootJar -x test

FROM eclipse-temurin:21-jre
WORKDIR /app

# 非 root 跑，别让容器里的进程有写系统的权限
RUN groupadd -r app && useradd -r -g app app \
    && mkdir -p /app/data && chown -R app:app /app

COPY --from=build /src/build/libs/*.jar /app/app.jar
USER app

# 云平台（Railway / Render / 阿里云）都读 PORT；自己买 VPS 不设就用 8080
ENV PORT=8080
EXPOSE 8080

# 用 prod profile 启动，JWT 密钥缺失会直接失败（见 ProductionConfigCheck）
ENV SPRING_PROFILES_ACTIVE=prod

# 健康检查走免登录的 /api/health
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
    CMD wget -qO- "http://127.0.0.1:${PORT}/api/health" >/dev/null 2>&1 || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
