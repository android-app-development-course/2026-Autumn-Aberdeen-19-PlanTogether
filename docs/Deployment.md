# 上线部署

这份文档解决一个问题：**怎么让组员不用连你的电脑，装完 APP 就能用。**

前面几轮把地址烧进 APK（`scripts/build-for-team.ps1`）能顶一阵，但那个地址是你家/宿舍的路由器分配给你的，
你换网络就失效，你关机组员就断。要真正「谁都能用、你不在也行」，必须把后端放到一台一直开着的机器上。

---

> **✅ 已经部署好了。** 这台实例已经在跑：
>
> | 项 | 值 |
> |----|----|
> | 服务器 | 腾讯云轻量 · 广州 · 2核4G/60GB（Ubuntu 24.04.4 LTS） |
> | 公网地址 | `http://114.132.180.202:8080` |
> | 登录用户 | `ubuntu`（**不是 root**，root 密码登不进去） |
> | 程序位置 | `/opt/plantogether/app.jar` |
> | 数据目录 | `/opt/plantogether/data/`（H2 文件库，备份就拷这个目录） |
> | 配置 | `/etc/plantogether.env`（`chmod 600`，root 所有） |
> | 服务 | `plantogether.service`（`enabled` + `Restart=always`） |
> | 到期 | 2026-12-16 |
>
> 判活：`curl http://114.132.180.202:8080/api/health` → `{"status":"ok","service":"plantogether-backend","amap":"on"}`
>
> 下面的一到六节是**当时怎么做的**，留着给「换机器 / 重装 / 教别人」用。


## 一、先决定：放哪台机器

| 方案 | 花钱 | 需要什么 | 适合 |
|------|------|---------|------|
| **A. 国内轻量云服务器** | 学生机约 ¥38–99/年，普通约 ¥300/年 | 支付宝实名、开一台 Ubuntu | 推荐。国内访问快、稳定、便宜 |
| **B. Railway / Render** | 免费额度或 $5/月起 | 信用卡、能连国外服务 | 不想运维、能接受国内访问偏慢 |
| **C. 家里的旧电脑 + 穿透** | 免费 | 一台不关机的电脑 + 网络穿透 | 临时演示，不适合长期 |

**国内服务器用「IP + 端口」访问不需要备案** —— 备案只针对「域名 + 80/443 端口」。
我们这个项目就是走 `http://47.xx.xx.xx:8080/`，所以**买完开机就能用，不用等备案**。

下面以方案 A（阿里云/腾讯云的 Ubuntu 轻量应用服务器）为主线写，B 和 C 的差异放在最后一节。

---

## 二、服务器上要装什么

只需要 **JDK 21**。数据库用的是 H2（内嵌，跟着文件夹走），不需要单独装 MySQL。

```bash
# Ubuntu 22.04 / 24.04
sudo apt update
sudo apt install -y openjdk-21-jre-headless
java -version   # 应该看到 openjdk version "21.x"
```

如果源里没有 21，用这个：

```bash
sudo apt install -y wget apt-transport-https
wget -qO - https://packages.adoptium.net/artifactory/api/gpg/key/public | sudo tee /etc/apt/keyrings/adoptium.asc
echo "deb [signed-by=/etc/apt/keyrings/adoptium.asc] https://packages.adoptium.net/artifactory/deb $(. /etc/os-release && echo $VERSION_CODENAME) main" | sudo tee /etc/apt/sources.list.d/adoptium.list
sudo apt update && sudo apt install -y temurin-21-jre
```

---

## 三、把 jar 传上去

在**你自己的电脑**上打一个生产包：

```bash
cd /d/PlanTogether
JAVA_HOME="D:\Android\jbr" ./.tools/gradle-9.6.0/bin/gradle.bat -p backend bootJar
# 产物：backend/build/libs/plantogether-backend-0.0.1-SNAPSHOT.jar（约 66 MB）
```

传到服务器（把 `47.xx.xx.xx` 换成你的 IP）：

```bash
scp backend/build/libs/plantogether-backend-0.0.1-SNAPSHOT.jar root@47.xx.xx.xx:/opt/plantogether/app.jar
```

> Windows 上没有 `scp` 的话，用 WinSCP、MobaXterm，或者云控制台自带的「文件上传」。

---

## 四、配好密钥再启动

**这一步不能跳。** 生产模式下如果 JWT 密钥缺失或还是仓库里的占位串，服务会**拒绝启动**并告诉你原因
（见 `backend/src/main/kotlin/com/plantogether/config/ProductionConfigCheck.kt`）。

生成一个密钥（在服务器上跑）：

```bash
python3 -c "import base64,os;print(base64.b64encode(os.urandom(48)).decode())"
```

把输出记下来，然后：

```bash
sudo mkdir -p /opt/plantogether/data
cd /opt/plantogether

sudo tee /etc/plantogether.env > /dev/null <<'EOF'
SPRING_PROFILES_ACTIVE=prod
PLANTOGETHER_JWT_SECRET=把刚才那串粘进来
PLANTOGETHER_AMAP_KEY=你的高德Key
PORT=8080
EOF

sudo chmod 600 /etc/plantogether.env
```

先手动跑一次确认能起来：

```bash
sudo bash -c 'set -a; . /etc/plantogether.env; set +a; cd /opt/plantogether && java -jar app.jar'
```

看到这两行就对了：

```
生产模式配置检查通过（JWT 密钥 64 字节）
Tomcat started on port 8080 (http) with context path '/'
```

另开一个终端验证：

```bash
curl http://127.0.0.1:8080/api/health
# {"status":"ok","service":"plantogether-backend","amap":"on"}
```

`amap` 是 `on` 说明高德 Key 生效了；`off` 说明没读到（检查变量名）。

按 `Ctrl+C` 停掉手动跑的，接下来交给 systemd 托管。

---

## 五、交给 systemd（开机自启、挂了重拉）

```bash
sudo tee /etc/systemd/system/plantogether.service > /dev/null <<'EOF'
[Unit]
Description=PlanTogether backend
After=network.target

[Service]
Type=simple
User=root
WorkingDirectory=/opt/plantogether
EnvironmentFile=/etc/plantogether.env
ExecStart=/usr/bin/java -XX:MaxRAMPercentage=75 -jar /opt/plantogether/app.jar
Restart=always
RestartSec=5
StandardOutput=journal
StandardError=journal

[Install]
WantedBy=multi-user.target
EOF

sudo systemctl daemon-reload
sudo systemctl enable --now plantogether
sudo systemctl status plantogether   # 应该是 active (running)
sudo journalctl -u plantogether -f   # 看日志
```

---

## 六、放行端口

两层都要开，少一层都连不上：

**1. 云控制台的安全组**（阿里云叫「防火墙」，腾讯云叫「安全组」）
入方向加一条：协议 `TCP`、端口 `8080`、源 `0.0.0.0/0`。

**2. 服务器自己的 ufw**（如果开着）

```bash
sudo ufw allow 8080/tcp
sudo ufw status   # 确认 8080 是 ALLOW
```

然后**从你自己的电脑**试（不要只在服务器上 curl）：

```bash
curl http://47.xx.xx.xx:8080/api/health
```

通了才继续。不通的话按这个顺序查：`systemctl status plantogether` → `sudo ss -tlnp | grep 8080`
（看是不是只听在 127.0.0.1）→ 云控制台安全组 → ufw。

---

## 七、重新打 APK（把服务器地址烧进去）

```bash
cd /d/PlanTogether
powershell -ExecutionPolicy Bypass -File scripts/build-for-team.ps1 -Server http://47.xx.xx.xx:8080
```

> 脚本默认会去探测本机局域网地址。部署到服务器之后要传 `-Server`，让它直接烧服务器地址。

产出的 `dist/app-debug.apk` 就是这个「谁装都能用」的版本。发到 GitHub Release，组员下载装上就能用。

---

## 八、日常运维

**看日志**

```bash
sudo journalctl -u plantogether -n 100 --no-pager
```

**重启 / 停**

```bash
sudo systemctl restart plantogether
sudo systemctl stop plantogether
```

**更新版本**

```bash
scp plantogether-backend-0.0.1-SNAPSHOT.jar ubuntu@114.132.180.202:/opt/plantogether/app.jar.new
ssh ubuntu@114.132.180.202 "sudo mv /opt/plantogether/app.jar.new /opt/plantogether/app.jar && sudo systemctl restart plantogether"
```

数据库在 `/opt/plantogether/data/`，更新 jar 不会动它。

### 这台机器的实际操作（复制即用）

```bash
# 连上去
ssh ubuntu@114.132.180.202          # 密码见 /etc/plantogether.env 的保管人

# 看服务活着没
systemctl is-active plantogether

# 最近 100 行日志，跟着看
sudo journalctl -u plantogether -f

# 重启
sudo systemctl restart plantogether

# 改配置（高德 Key、JWT 密钥、端口都在这）
sudo nano /etc/plantogether.env
sudo systemctl restart plantogether

# 备份数据（停机拷，别在跑的时候拷）
sudo systemctl stop plantogether
sudo cp -a /opt/plantogether/data /home/ubuntu/backup-$(date +%F)
sudo systemctl start plantogether

# 更新 jar：本地打包 → 传上去 → 换掉 → 重启
#   本地：gradlew -p backend bootJar
#   然后：scp backend/build/libs/plantogether-backend-0.0.1-SNAPSHOT.jar ubuntu@114.132.180.202:/opt/plantogether/app.jar.new
#   最后：ssh ubuntu@114.132.180.202 "sudo mv /opt/plantogether/app.jar.new /opt/plantogether/app.jar && sudo systemctl restart plantogether"
```

### 已踩过的坑（这台机器上真实发生过的）

| 现象 | 原因 | 怎么解 |
|------|------|--------|
| `sudo ssh root@...` 提示 `Permission denied` | 腾讯云这台实例**不开放 root 密码登录**，只有 `ubuntu` 能密码登 | 用 `ubuntu` 登，再 `sudo` |
| 注册账号返回 500，日志 `The database is read only` | 手动试跑时用 `sudo java` 起过一次，H2 数据库文件被创建成 **root 所有**，systemd 用 `ubuntu` 跑就写不进去 | `sudo rm -rf /opt/plantogether/data && sudo mkdir -p /opt/plantogether/data && sudo chown -R ubuntu:ubuntu /opt/plantogether && sudo systemctl restart plantogether` |
| 从外网 `curl` 超时 | 云控制台防火墙没放行 8080 | 控制台 → 防火墙 → 加 TCP 8080 规则 |
| `pkill -f app.jar` 会把 ssh 会话自己杀掉 | `-f` 匹配整条命令行，ssh 那条命令里也含 `app.jar` 字样 | 用 `systemctl restart`，别用 pkill |


**备份数据库**（H2 支持在线备份，直接拷文件要在停机时做）

```bash
sudo systemctl stop plantogether
sudo tar czf /root/plantogether-$(date +%F).tar.gz /opt/plantogether/data
sudo systemctl start plantogether
```

---

## 九、上线前必须改的三件事

1. **JWT 密钥** —— 上面已经强制了，不配就起不来。
2. **高德 Key 换成新的** —— 之前那把在对话里公开过，去 https://console.amap.com/ 作废、重新生成。
3. **`ddl-auto: update` 的风险** —— 这个项目从第一轮就靠 Hibernate 自动改表，好处是升级不用写迁移脚本，
   坏处是**字段改名/删除时可能丢数据**。现在只有你一个人用、数据丢了重造都行，就先这样；
   等真有人用起来了，建议引 Flyway 把表结构固化成脚本。

---

## 十、其他方案

### Railway / Render（不想运维）

1. 把仓库连过去
2. 在项目设置里指定 **Root Directory = `backend`**，它会自动找到 `backend/Dockerfile`
3. 环境变量填 `SPRING_PROFILES_ACTIVE=prod`、`PLANTOGETHER_JWT_SECRET`、`PLANTOGETHER_AMAP_KEY`
4. 挂一个 Volume 到 `/app/data`（不挂的话重启就丢数据）
5. 部署完拿到一个 `https://xxx.up.railway.app` 之类的地址，用它打 APK

注意这两家的免费额度有限（Railway 免费图层 30 天后降到 $1/月额度，基本跑不动；
Render 免费层会休眠，冷启动十几秒），长期用还是要付费。

### 家里的电脑 + 网络穿透

用 Cloudflare Tunnel 之类把本机 8080 暴露到公网，不需要公网 IP。缺点是：
- 国内访问可能不稳定
- 电脑不能关
- 免费版有速率限制

只适合给组员看一眼，不适合交付。

---

## 十一、改了什么（部署相关的代码变动）

| 文件 | 做了什么 |
|------|---------|
| `backend/src/main/resources/application-prod.yml` | 新增。端口读 `PORT`、数据库路径读 `PLANTOGETHER_DB_PATH`、关掉 SQL 日志 |
| `backend/src/main/kotlin/com/plantogether/config/ProductionConfigCheck.kt` | 新增。生产模式下校验 JWT 密钥，不合格直接拒绝启动 |
| `backend/src/main/kotlin/com/plantogether/PlanTogetherApplication.kt` | `main()` 里先调校验，再启 Spring |
| `backend/Dockerfile` | 新增。多阶段构建，非 root 运行，带健康检查 |
| `backend/.dockerignore` | 新增。别把 build/ 和 data/ 塞进镜像 |
| `backend/src/main/resources/application.yml` | 没动 —— 开发时照旧 `gradle bootRun` |
