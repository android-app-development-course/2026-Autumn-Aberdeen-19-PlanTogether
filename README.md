# PlanTogether 团队旅行规划 App

> 2026 秋季 · 阿伯丁 · 组 19 课程项目 —— PlanTogether: Helping decisions easier, one outing at a time

把团队旅行里散落在各处的链接、地点、想法，汇聚成一个大家一起看、一起决定、一起用的行程计划。

> 当前状态：MVP 闭环已跑通 —— 建行程 → 发邀请码拉人 → 一起加地点/链接 → 讨论 → 投票定案 → 行前清单 → 预算 → 导出。

## 一、目录结构

```
D:\PlanTogether\
├── README.md                  ← 本文件（查询入口）
├── PlanTogether_English_Business_Plan.md  ← 商业计划书（原始需求）
├── G19 Business Plan.pptx     ← 小组汇报 PPT
├── docs\
│   ├── Change_Log.md                   ← 迭代记录（每次改了什么）
│   └── Deployment.md                   ← 部署到服务器的完整手册（上线就走这份）
├── scripts\
│   ├── api-smoke.ps1          ← 后端接口冒烟测试（113 项断言）
│   ├── seed-demo.ps1          ← 生成一份可用的演示数据
│   ├── package-for-team.ps1   ← 打包成「源码 zip + APK」发给组员
│   └── build-for-team.ps1     ← 打一个自带后端地址的 APK（组员装完就能用）
├── dist\                      ← 打包产物（源码 zip / APK），不参与开发
├── backend\                   ← 后端（Spring Boot + Kotlin）
│   ├── build.gradle.kts
│   └── src\main\kotlin\com\plantogether\
│       ├── config\SecurityConfig.kt            ← 安全配置
│       ├── common\                             ← 统一异常处理（400/401/403/404）
│       ├── security\                           ← JWT 认证
│       ├── user\                               ← 注册 / 登录 / me
│       └── trip\                               ← 行程域（下面单独展开）
│           ├── TripAccessor.kt                 ← 统一权限入口（读/写/仅创建者）
│           ├── TripService.kt                  ← 行程 + 地点 + 成员
│           ├── LinkService.kt                  ← 链接收藏箱
│           ├── CommentService.kt               ← 讨论区
│           ├── ChecklistService.kt             ← 行前清单
│           ├── DecisionService.kt              ← 群决策投票
│           ├── ActivityLogger.kt               ← 轻量编辑历史（同时触发实时推送）
│           ├── TripEventBroker.kt              ← SSE 连接管理 + 心跳
│           ├── TripEvents.kt                   ← 事务提交后再推，避免读到旧数据
│           ├── TripExportService.kt            ← 导出 Markdown
│           ├── TripCleanup.kt                  ← 删除行程时按外键顺序清理
│           └── *Controller / *Dtos / *Repository
├── android\                   ← Android App（Kotlin + Compose）
│   └── app\src\main\
│       ├── AndroidManifest.xml                 ← 权限、分享接收、邀请深链
│       ├── kotlin\com\plantogether\app\
│       │   ├── MainActivity.kt                 ← 入口：分享 + 深链（运行中亦可）
│       │   ├── data\                           ← ApiModels / ApiService / ApiClient / TokenStore
│       │   │   ├── TripRealtimeClient.kt       ← SSE 客户端（自动重连）
│       │   │   ├── ReadStateStore.kt           ← 每趟行程「读到哪」的本地记录（未读红点）
│       │   │   ├── SettingsStore.kt            ← 服务器地址等本机设置（DataStore）
│       │   │   ├── ChatTranscriptParser.kt     ← 解压微信导出的 zip，读出聊天记录
│       │   │   ├── MapTiles.kt                 ← 地图瓦片下载 + 内存/磁盘两级缓存
│       │   │   └── ChatTripExtractor.kt        ← 从聊天文字里认出地点/待定/待办/预算
│       │   └── ui\                             ← 界面层
│       │       ├── PlanTogetherApp.kt          ← 路由 + 启动态恢复 + 分享/深链处理
│       │       ├── MainViewModel.kt            ← 登录态 / 行程列表 / 加入行程 / 未读 / 服务器地址
│       │       ├── LoginScreen.kt              ← 登录注册 + 服务器设置入口
│       │       ├── ServerSettingsDialog.kt     ← 改后端地址并试连
│       │       ├── FormInputs.kt               ← 日期/时间选择器、输入校验、数字键盘
│       │       ├── TripListScreen.kt           ← 行程列表（下拉刷新 + 未读圆点）
│       │       ├── CreateTripScreen.kt         ← 新建行程
│       │       ├── TripDetailScreen.kt         ← 行程详情（总览主页 + 功能页 + 成员面板 + 未读点）
│       │       ├── TripModules.kt              ← 行程主页的快捷入口大卡片（7 个模块 + 手绘图标）
│       │       ├── TripDetailViewModel.kt      ← 单趟行程的读写 + SSE + 兜底轮询
│       │       ├── ItineraryTab.kt             ← 按天行程 + 地点编辑器
│       │       ├── ReorderablePlaceList.kt     ← 长按拖动排序
│       │       ├── MapTab.kt                   ← 「地图」模块：真地图 + 下方地点列表
│       │       ├── TripMap.kt                  ← 真实瓦片地图（编号图钉 + 拖动缩放 + 重叠避让）
│       │       ├── MapPicker.kt                ← 地图选点（拖准星 / 搜地名取经纬度）
│       │       ├── SchematicMap.kt             ← 旧的示意图画布（已不再被 MapTab 使用）
│       │       ├── LinksTab.kt                 ← 链接收藏箱
│       │       ├── DiscussionTab.kt            ← 讨论
│       │       ├── DecisionsTab.kt             ← 投票决策
│       │       ├── ChecklistTab.kt             ← 清单
│       │       ├── BudgetTab.kt                ← 预算
│       │       ├── QrCode.kt / InviteQrDialog.kt ← 邀请二维码（ZXing）
│       │       ├── Formatting.kt               ← 金额/日期/分组格式化
│       │       ├── ExternalLookup.kt           ← 「看点评」跳点评/美团/高德/小红书
│       │       ├── PoiPicker.kt                ← 搜店名自动补全（高德 POI）
│       │       ├── ChatImportScreen.kt         ← 聊天记录导入预览页（逐条勾选）
│       │       ├── ChatImportViewModel.kt      ← 导入流程：解析 → 勾选 → 写入行程
│       │       ├── SaveLinkDialog.kt           ← 分享进来的链接选行程保存
│       │       ├── theme\Theme.kt           ← 配色 / 圆角 / 字号 / 金额样式（设计系统）
│       │       └── UIKit.kt                   ← 共用小组件：AppCard / Pill / PriceTag / EmptyState / SectionLabel
│       └── res\                                ← 图标/字符串/主题资源
│   └── src\test\kotlin\...\ChatTranscriptParserTest.kt  ← 聊天解析/抽取的单元测试（18 例）
└── .tools\                    ← 开发工具（Gradle、AEHD 驱动、截图）
```

## 二、如何运行

### 环境（已配置好）
- Android Studio：`D:\Android`（自带 JDK）
- Android SDK：`C:\Users\alex\AppData\Local\Android\Sdk`
- 本地 Gradle：`D:\PlanTogether\.tools\gradle-9.6.0`
- 依赖走阿里云镜像（Maven Central / Google 直连被墙）

### 启动步骤
1. **启动后端**（二选一）：
   - 用 IntelliJ IDEA / Android Studio 打开 `backend\`，运行 `PlanTogetherApplication`
   - 或命令行：
     ```bash
     JAVA_HOME="D:\\Android\\jbr" /d/PlanTogether/.tools/gradle-9.6.0/bin/gradle.bat -p D:/PlanTogether/backend bootRun
     ```
     > 项目已带 Gradle Wrapper：在 `backend\` 里执行 `gradlew.bat bootRun` 也可以（首次会自动下载 Gradle 9.6，走腾讯镜像）。
2. **启动模拟器**（AVD `Medium_Phone_API_37.0`）
3. **转发端口**（用模拟器 + 默认地址时才需要）：
   ```bash
   adb reverse tcp:8080 tcp:8080
   ```
4. **运行 App**：Android Studio 打开 `android\` 目录，点 Run

> ℹ️ 默认地址是 `http://127.0.0.1:8080/`，配合 `adb reverse` 用。
> 换成真机、或后端跑在另一台电脑上时，**不用改代码**：登录页底部点「服务器设置」，
> 填电脑的局域网地址（如 `http://192.168.1.8:8080`），点「保存并测试」，
> 看到绿色「✓ 已连接」即可。地址会存本地，下次启动自动生效。

### 想要一份现成数据？

```powershell
# 后端已启动的前提下
powershell -ExecutionPolicy Bypass -File scripts\seed-demo.ps1
```

会创建两个账号和一趟带地点、链接、投票、清单、评论的行程：

| 账号 | 密码 | 角色 |
|------|------|------|
| `demo@plantogether.app` | `password123` | 创建者 |
| `mate@plantogether.app` | `password123` | 可编辑成员 |

### 想验证后端改动？

```powershell
powershell -ExecutionPolicy Bypass -File scripts\api-smoke.ps1
```

覆盖注册、邀请码加入、角色权限、协作编辑、评论、投票改票、定案、清单、动态、导出、级联删除、变更计数、乐观锁冲突、成员主动退出、错误提示是否说人话、高德 POI 代理与评分快照、地图链接自动生成、健康检查高德开关、逆地理编码、正向地理编码，共 113 项断言。

## 三、技术栈

| 端 | 技术 |
|----|------|
| 后端 | Spring Boot 3.5.16 · Kotlin 2.4.21 · Spring Security + JWT · JPA + H2（PostgreSQL 兼容模式）· SSE（SseEmitter） |
| App | Kotlin · Jetpack Compose · AGP 9.4.1（内置 Kotlin 2.2.10）· Retrofit + Gson · Navigation · DataStore · OkHttp SSE · ZXing |
| 数据库 | H2 文件库（`backend/data/`，上线前切 PostgreSQL） |

## 四、已实现功能

### 账号
- ✅ 注册 / 登录（JWT）
- ✅ **token 本地持久化**：重启 App 不用重新登录（DataStore，只存 token 和昵称，不存密码）
- ✅ 启动时用 `/api/auth/me` 校验登录态；401 自动清 token 回登录页，断网时不会莫名被登出

### 行程与协作（核心）
- ✅ 行程增删改查；删除时按外键顺序级联清理地点/链接/评论/清单/决策/动态
- ✅ **邀请码加入**：创建者拿到 8 位邀请码，队友在「加入行程」里输入即可加入（大小写不敏感、重复加入幂等）
- ✅ **三种角色**：`OWNER` 创建者 / `EDITOR` 可编辑 / `VIEWER` 只读；后端每个接口都校验，App 按权限隐藏按钮
- ✅ **成员管理**：查看成员列表与加入时间、改角色、移除成员（仅创建者）
- ✅ **成员主动退出**：成员可自己退出行程；创建者不允许退出（需删除行程）
- ✅ **邀请码轮换**：旧码立即失效，用于收回没用掉的邀请
- ✅ **自动同步（SSE 实时推送）**：页面打开时建立长连接，任何人改动都会在 1–2 秒内出现在你屏幕上；
  断开时自动重连（最多 5 次），并保留 30 秒兜底轮询
- ✅ **未读红点**：行程列表上有「有新动态」圆点，快捷入口卡片上标出哪个模块有新内容；离开详情页即记为已读
- ✅ **并发保护**：行程/地点/链接/清单/决策带版本号，用旧版本提交返回 409 并自动刷新提示；投票撞车自动重试一次
- ✅ **长按拖动排序**：行程页长按地点即可拖动调整当天顺序，松手保存（也保留 ↑↓ 按钮）
- ✅ **我的行程** = 自己创建的 + 被邀请加入的，卡片上标注「队友的行程」和我的角色
- ✅ 邀请码复制 / 分享到微信等（系统分享面板）
- ✅ **邀请深链 + 二维码**：`plantogether://join/CODE`，扫二维码或点链接可直接打开 App 并自动加入

### 收集与整理
- ✅ 地点增删改：名称、地址、经纬度、日期、起止时间、预算、停留时长、备注、备选方案、地图链接
- ✅ **按天分组**的行程视图（D1/D2…，每天显示预算小计），未定日期的地点单独成组
- ✅ 手动排序（↑↓），顺序就是地图上的连线顺序
- ✅ 地点卡片显示「由谁添加」，方便追责/感谢
- ✅ 链接收藏箱：URL + 自己的标题/来源/标签/说明，可编辑可删除，显示提交人
- ✅ 地点卡片一键「查评价」：先看已有信息（评分/人均/营业时间），再选大众点评 / 美团 / 高德 /
  小红书打开该店搜索页（装了 App 就进 App，没装走浏览器）；也可以复制地点名。
  只做跳转，不抓取对方的评价正文
- ✅ **搜店名自动补全**：添加地点时输入店名，从高德带出地址、经纬度、评分、人均、营业时间，
  只覆盖能确认的字段，你写好的备注/预算/时间不会被冲掉
- ✅ **系统分享面板接入（冷启动和 App 已运行时都支持）**：从点评/B站/地图分享链接进来，选行程、补标题说明后保存

### 一起决定
- ✅ **讨论区**：全组发言，可挂到某个地点下（「关于楼外楼」），作者或创建者可删
- ✅ **投票**：发起问题 + 多个候选选项，每人一票、点一下投票、再点取消、改票自动覆盖
- ✅ **出结果**：选定某个选项标为「已出结果」，可重新开放或取消投票；发起人或创建者可删
- ✅ **行前清单**：勾选完成、负责人、进度条、编辑、删除
- ✅ **预算页（计划预算，不是账本）**：地点预算合计（计划）、人均、按天预算、地点预算明细、预算目标与超支提示
- ✅ **动态（轻量编辑历史）**：谁在什么时候加了地点/发了言/投了票/改了角色，最近 50 条

### 收尾
- ✅ **导出 Markdown**：整趟行程导出为可读文本（行程/链接/决策/清单/预算/成员/讨论），可复制或直接分享
- ✅ 地图模块：**真实地图**（高德瓦片）上打编号图钉，拖动平移、＋/－ 缩放、「全」一键包住所有地点，点图钉或点列表都能高亮；重叠的图钉会自动摊开并拉一根细线指回真实位置
- ✅ **只要填了经纬度就有「地图」按钮**：没手抄地图链接的地点，后端自动拼一个高德 marker 链接
  （`uri.amap.com/marker?position=lng,lat&name=店名`），老数据不用重填；你自己填的链接优先

### 使用体验（第六轮补齐）
- ✅ **服务器地址可配置**：登录页底部「服务器设置」可改后端地址，保存前自动试连并给出中文提示
  （格式不对 / 找不到主机 / 连不上 / 超时分开报）；地址存本地，下次启动自动生效。
  这样同一个 APK 装到别人手机上，填一次局域网 IP 就能用
- ✅ **日期 / 时间用选择器**：日历和 24 小时表盘代替手输 `yyyy-MM-dd`，选错格式不可能再发生
- ✅ **输入立刻报错**：预计人数、预算、经纬度、停留时长填错时输入框变红并提示（如「请填整数」），
  不会静默把值丢掉；数字栏位自动弹数字键盘
- ✅ **下拉刷新**：行程列表、行程主页和每个功能页都支持下拉刷新（下拉失败不清空已有内容）
- ✅ **后端错误说中文**：日期/数字格式错、缺参数、服务器内部异常都有可读提示，不再返回英文技术细节或堆栈

### 界面（第九轮重做）
原来只有一个 `primary` 蓝，加一堆散落的 `RoundedCornerShape`（8dp/10dp/12dp/16dp 混用），
没有圆角规范和字号规范，一屏里什么都在抢注意力。第九轮把设计系统重建了一遍：

- ✅ **配色**：深海水青 `#0F6E6E` 做主色，暖米色 `#FFFBF3` 做底（不是纯白），
  珊瑚 `#D2694C` **只给金额和冲突提示**。一屏里只有一个暖色落点，钱在哪一眼就看到
- ✅ **圆角与字号**：`AppShapes` 五档（8/12/16/22/28dp）统一收口，裸 `RoundedCornerShape`
  只剩二维码白底这类特例；标题全部加粗 + 负字距，正文行高放宽（21–24sp）
- ✅ **共用组件库 `UIKit.kt`**：`AppCard`（白底 + 1dp 极细描边，比 Material `Card` 更轻）、
  `Pill`（胶囊徽章）、`PriceTag`（金额统一珊瑚色加粗）、`SectionLabel`（左侧 3dp 色条的小标题）、
  `EmptyState`（空态统一版式）、`SoftDivider`、`DestinationBadge`（用目的地首字当卡片封面色块）、
  `NumberBadge`、`MetaLine`、`ScreenHeader`
- ✅ **每屏只有一个主按钮**：整宽 52dp 色块；其余操作退成小号文字按钮，不再和主按钮抢位置
- ✅ **列表页顶栏收口**：原来四个 `TextButton`（刷新/加入/新建/退出）平铺在标题右边，
  现在合成一个「更多」菜单，刷新改成下拉
- ✅ **地点卡变成真正的卡片**：圆形序号 + 名称 + 时间段胶囊 + 金额靠右 + 次要动作行 + 分割线 + 编辑删除
- ✅ 地图、投票、清单、预算、讨论、链接、登录、新建行程、聊天导入**逐屏套用**同一套视觉

### 品牌 Logo 与进入界面（第十九轮）

设计了一个真正的品牌标志 **「路线图钉」**：白色地图图钉里有一条从起点弯向终点的路线，
终点用暖杏色点亮（Plan 路线 + Together 一起 + 目的地）。同一套图形复用到：

- **桌面图标**：青绿渐变底 + 路线图钉的自适应图标（含 Android 13+ 主题单色图标）
- **Android 12+ 系统启动画面**：圆形徽章，避免被系统圆边裁掉
- **冷启动窗口**：暖米色底 + 居中 Logo，深色模式自动换深夜底，不再白屏闪一下
- **Compose 启动页**：Logo 呼吸动效 + 柔光圆 + 虚线路线 + `PlanTogether` 字标与标语
- **登录页**：74dp Logo 字标区、登录/注册胶囊分段开关、密码显示/隐藏、
  青绿渐变主按钮、服务器地址胶囊条

首页和行程详情头部换成青绿渐变品牌头图；
全 App 的卡片圆角放大一档并加了很轻的暖色投影，`DestinationBadge`、`EmptyState` 同步升级。
这一轮**没有改后端、接口、数据库和业务逻辑**，也没有引入新的依赖。

### 行程主页 ·「快捷入口」大卡片（第二十轮，第二十三轮定稿为柔和纯色多色版）

行程详情不再是顶部一排横滑的胶囊页签，而是分两层：

- **行程主页**：渐变行程封面 + 「快捷入口」大卡片
  - **六张等大的柔和纯色大卡片**（2 列 × 3 行）：行程、地图、链接、讨论、投票、清单；
    低饱和的浅色底（薄荷、雾蓝、淡紫、浅玫、杏黄、豆绿）+ 同系深色墨字 + 线性图标，
    没有渐变、没有装饰光圈；底部大标题 + 实时摘要
  - 摘要直接来自数据：如「4 个地点」「4 个地点已定位」「2 条收藏」「2 条发言」
    「1 个进行中」「已完成 1 / 3」；有未读的模块标题旁有暖杏色小圆点
  - 实际共 7 个功能，**预算**用柔和桃子色通栏大卡片放在下面
  （深棕墨字，摘要如「已计划 ¥755 · 目标 ¥2000」），
  避免 7 张放两列时最后一张落单
  - 7 个线性图标全部是 Canvas 手绘，没有引入图标库
  - 深色模式自动换成「深色同系底 + 浅色墨字」，不刺眼
- **点击卡片后**：整屏显示对应功能页，顶栏变成功能名（如「预算」）+
  左上角「‹ 总览」；系统返回键也先回行程主页。原有 7 个功能页的代码和业务逻辑未改

常见手机上一屏就能看全六张卡片，下面的预算横幅提示还可继续下滑。
截图：`.tools\shots\ui-overview-soft.png`、`ui-overview-soft-bottom.png`。

### 行程封面 · 省级行政区地标小景（第二十四至二十六轮：34 个省级行政区 / 35 幅）

- 行程主页顶部封面卡右上角：目的地命中白名单时，在留白处画一组 Canvas 手绘小景
  - 杭州 → 西湖：夕阳光晕、垂柳、飞鸟、雷峰塔、断桥、水纹、荷叶与荷花
  - 北京 → 天坛祈年殿；上海 → 东方明珠与天际线；广州 → 广州塔（小蛮腰）
  - 西安 → 大雁塔与城墙；武汉 → 黄鹤楼与蛇山江水；成都 → 熊猫与竹子
  - 第二十五轮新增：
    - 重庆 → 洪崖洞吊脚楼灯火与一轮明月
    - 天津 → 永乐桥上的天津之眼摩天轮
    - 南京 → 明城墙、城楼、秦淮画舫与梅花
    - 苏州 → 粉墙黛瓦的园林月洞门
    - 长沙 → 爱晚亭与飘落的枫叶
    - 哈尔滨 → 圣索菲亚教堂的洋葱顶
    - 青岛 → 栈桥尽头的回澜阁与海鸥
    - 厦门 → 世茂双子帆塔与帆船
    - 桂林 → 漓江边的象鼻山与水月洞
    - 拉萨 → 红山上的布达拉宫
  - 第二十六轮补齐 18 个省级行政区（合计 34 个省级行政区全部覆盖，共 35 幅；江苏有南京、苏州两幅）：
    - 河北 → 赵州桥；山西 → 悬空寺；内蒙古 → 草原蒙古包与羊群；辽宁 → 沈阳故宫大政殿
    - 吉林 → 长白山天池；安徽 → 黄山迎客松；江西 → 滕王阁；河南 → 龙门石窟卢舍那大佛
    - 海南 → 椰林沙滩；贵州 → 黄果树瀑布；云南 → 大理崇圣寺三塔与洱海；甘肃 → 敦煌月牙泉
    - 青海 → 青海湖、雪山与油菜花田；宁夏 → 西夏王陵；新疆 → 天山天池与云杉
    - 香港 → 维多利亚港天际线与红帆船；澳门 → 大三巴牌坊；台湾 → 台北 101
- 用小景占用封面右上角的留白，不挡标题、日期和人数/角色胶囊；
  人数较多换行时胶囊用 FlowRow 自动换行
- **每个省级行政区至少一幅**：输入省名、省会或别名里的城市/地标，会展示该省级行政区的代表画面；
  部分地标位于省内的非省会城市（如安徽 → 黄山、山东 → 栈桥、广西 → 桂林象鼻山），
  所以输入省会时展示的是「全省代表画面」而不是省会本地建筑
- **小地方仍不画**：莫干山、千岛湖、乌镇等不在别名表里的具体小目的地
  保持原来的虚线路线，不会因为落在某个省就自动套用省景；`莫干山` 不会因为名字里有「山」被误伤
- 匹配白名单在 `CityLandmarks.kt` 的 `landmarkForDestination()`：中文别名按包含、
  英文拼音按整词（`xi'an` / `xian` 可匹配；`xianggang` 是香港，不会误配到西安）
- 新增城市：在 `CityLandmark` 枚举加一项、在 `aliases` 加别名、写一个 `drawXxx()` 函数即可

截图：`.tools\shots\ui-lm-final-hangzhou.png`（杭州 Demo）；首批七城预览在 `.tools\shots\lm-*.png`，
第二十五轮十城预览在 `.tools\shots\lm2-sheet.png` 与 `lm2-*.png`，
第二十六轮十八个省级行政区预览在 `.tools\shots\lm3-sheet-a.png` / `lm3-sheet-b.png` / `lm3-sheet-c.png` 与 `lm3-*.png`。

### 体验细节修订（第二十七轮，按体验评价）

这一轮不添新功能，只把已有功能里的触控、术语和可读性修顺：

- **小按钮不再是「点不中的字」**：行程卡的「上移 / 下移 / 编辑 / 删除」、清单的「编辑 / 删除」、
  投票的「设为结果 / 删除选项 / 添加选项 / 取消投票 / 重新开放 / 删除」、讨论的「删除」、
  地图页的「导航 ›」都统一保证至少 44dp 高的点击区；地图的 ＋ / － / 全 从 38dp 放大到 48dp，
  并补了「放大地图 / 缩小地图 / 显示全部地点」的读屏说明；点图钉的命中半径从 30px 改成 26dp。
- **危险操作要二次确认**：讨论删除发言、投票删除选项、取消投票都先弹确认框，说明会产生什么后果；
  删除按钮保持红色，取消类按钮用主色或弱化文字。
- **一张地图，一眼看出哪天去哪儿**：地图页按天给图钉配色（与行程页的日期分组一致），
  同一天的地点按行程顺序连成带白底的路线，图例和下方编号列表同色；图钉整体放大一档，
  选中状态加一圈同色外环；重叠图钉摊开时仍拉线指回真实位置。
- **术语说人话**：投票页的「决策」全部改叫「投票」（已定案 → 已出结果，定案 → 设为结果）；
  行程封面「邀请队友的暗号」→「邀请队友的邀请码」；地点卡的「看点评」→「查评价」、
  「复制店名」→「复制地点名」、「去哪里看这家店」→「看看大家怎么说」。
- **预算不再像流水账**：改叫「地点预算合计（计划）」「按天预算」「地点预算明细」，
  并在底部明确写「这里只汇总成员手填的地点计划预算，不是实际支出，也不含实时票价、汇率或平台报价；
  暂不记录谁付了钱和结算」。本轮**没有**新增实际支付/垫付/结算账本，预算仍是计划数。
- **可读性与大字号**：次级文字透明度提高（深色 0.76→0.92、浅色 0.68→0.90），
  暖色强调字 `#D2694C` 加深为 `#A8442E`；进度条去掉末端多余的圆点（`drawStopIndicator = {}`、`gapSize = 0.dp`）；
  行程主页便签卡片比例由 1.2 调为 1.3，一屏多看一截；系统字号映射限制在 85%–130%，
  既照顾放大字号，又不让顶栏标题和卡片摘要被截断；顶栏标题固定 19sp。
- **从功能页回来不再弹回顶部**：行程主页的滚动位置用 `rememberScrollState` 保留，
  进入功能页再按系统返回键回到原来的位置。

本轮无后端、接口、数据库改动，无新依赖。
验证：`gradle testDebugUnitTest assembleDebug` BUILD SUCCESSFUL；26 个单元测试全部通过；
模拟器 API 37 逐屏看过概览（顶/底、深色、1.5 倍字号）、地图、行程、预算、投票（含两个确认框）、
清单（含删除确认）、讨论（含删除确认）和链接页。截图在 `.tools\shots\r27-*.png`。

### 创建行程修复（第二十八轮，0.25）

- **问题**：一个账号成功创建第一个行程后，再点「新建行程」并点「创建行程」会瞬间回到列表，看起来像没反应。
  服务端没有「一个账号只能创建 1 个行程」的限制，之前创建的行程也不会丢。
- **根因**：`MainViewModel.createState` 在上一次成功后一直停在 `Success`。再次进入 `CreateTripScreen` 时，
  `LaunchedEffect(createState)` 立刻收到旧的 `Success` 并调用 `onDone()` 弹栈，新建页刚打开就被自动关掉。
- **修复**：在 `CreateTripScreen.kt` 消费到 `Success` 后先 `viewModel.resetCreateState()` 再 `onDone()`；
  同时加 `DisposableEffect`，用系统返回键/手势离开时也清掉上次的状态（包括上一次的报错）。
- **验证**：用已有 1 个行程的 `tester01` 登录 0.25 APK，连续创建 `FixCheck25`、`FixCheck25B` 两个行程均成功并回到列表；
  API 确认列表变为 3 个行程，清理临时行程后恢复为原来的 `Hangzhou`。`versionCode 25 / versionName 0.25`，
  `gradle testDebugUnitTest assembleDebug` BUILD SUCCESSFUL，26 个单元测试全部通过。

### 地图选点（第十一轮，第十二轮修好拖动）
- ✅ 在地点编辑器里点「在地图上选点 ›」，拖动地图把红色准星对准地方，坐标自动回填（保留 5 位小数）
- ✅ 支持缩放（3–18 级）、跨省跨市拖动、断网时仍可取值（只是没底图）
- ✅ 零权限、零新依赖：瓦片自己拉自己画，没有引入任何地图 SDK
- ✅ 选完点会清掉过期的自动地图链接，由后端按新坐标重新生成
- ✅ 拖动是连续的（第十一轮那版每帧都拿旧基准重算，只能挪十几像素，第十二轮已修）

## 四之一、从微信群聊记录生成行程

微信 8.0.78 之后，**多选消息 → 转发到其他应用 → 选择 PlanTogether**，微信会自己把这段聊天
打成一个 zip（里面有 `聊天记录.txt` 和附件）交给 App。App 在本机解开、读出文字，
认出「地点 / 待定 / 待办 / 预算」四类东西，**逐条给你确认后**才写进行程。

```
行程列表 → 聊天导入 → 选 zip（或粘贴文字）→ 预览勾选 → 选一趟行程 → 导入 N 条
```

| 聊天里长这样 | 认成什么 |
|-------------|---------|
| 「想去西湖断桥」「中午吃楼外楼，人均 150」 | 地点（带日期/时间/预算） |
| 「住民宿还是住酒店，你们觉得呢」 | 待定（生成一个带选项的投票） |
| 「记得带充电宝」「谁去订票？」 | 待办（清单项） |
| 「预算 人均 500」 | 行程预算 |

几条设计上的硬规矩：

- **只建议，不自动写。** 预览页逐条可勾选、可就地改名、可整条丢掉；没勾的不会进数据库
- **聊天不出本机。** 解析全在手机上做，原文不上传；只有你勾选后的结构化条目才发给后端
- **不覆盖已有内容。** 目标行程的目的地/日期/预算缺了才补，已有的绝不改
- **重复导入不会翻倍。** 第二次导同一份聊天，已在行程里的条目会被跳过并告诉你跳了几条
- **目的地不当地点。** 「去杭州」填进行程的目的地，不会多出一张叫「杭州」的地点卡

解析器不用 LLM、不联网、零新依赖（`java.util.zip` + 正则）。
规则在 `ChatTripExtractor.kt` 里，`ChatTranscriptParserTest.kt` 用 18 个用例钉住了这些行为。

> 注：微信**没有**开放「读取聊天记录」的 API，也**不要**去写读屏（AccessibilityService）——
> 微信 8 的聊天界面读不到任何文本节点，那条路实测走不通，也违反平台条款。
> 能做的只有接住微信主动交出来的那份 zip。

## 四之二、餐饮点评数据怎么接的

结论先说：**结构化评分只从高德拿，大众点评和美团只能跳转。** 这不是偷懒，是三家开放程度不同：

| 平台 | 有 C 端搜索 API 吗 | 能给什么 | 我们怎么用 |
|------|------------------|---------|-----------|
| 高德地图 | ✅ 有（v5 POI 搜索，`show_fields=business`） | 评分、人均、营业时间、特色菜、电话、商圈 | 后端代理调用，落地到地点卡片 |
| 大众点评 | ❌ 没有 | 真实食客评价正文 | 跳过去看 |
| 美团 | ❌ 没有 | 团购/优惠 | 跳过去看 |

美团和大众点评的开放平台是给商家和服务商做团购核销的，没有公开的「按店名搜评分」接口；
它们的网页有登录墙和反爬，抓取既违规也不稳。所以：

- **想知道值不值得去** → 看高德那份数据（App 里已经显示在地点卡片上）
- **想看别人吃过怎么说** → 点「看点评」跳到点评/美团，那是它们的主场

高德 Key 放在**后端**，不放进 APK：

```
# PowerShell 里给后端传 Key
$env:PLANTOGETHER_AMAP_KEY="你的Key"; gradle bootRun
```

Key 申请：https://lbs.amap.com/api/webservice/create-project-and-key （选「Web服务」类型，个人可申请，有免费额度）。
**不配 Key 也能跑**——搜索框会显示「这个服务器还没接地图服务，先手动填吧」，其他功能不受影响。
登录页「服务器设置 → 保存并测试」连上之后，会直接告诉你这台服务器的高德是「已接好」还是「没配 Key」，
不用等搜不出东西才猜。

为什么不在 App 里直接调高德：APK 是可以被 unzip 的，Key 打进去等于送人；放后端还能统一做缓存
（同一个城市 + 关键词 5 分钟内复用，省配额）。

同一把 Key 还接了**逆地理编码**（v3 `geocode/regeo`），用在地图选点里：

- 拖动准星时**不发请求**，停手 700ms 之后才查一次 —— 拖的过程中一直查会把配额烧光
- 查到的地址显示在经纬度下面一行（`📍 广东省广州市南沙区横沥镇`）
- 点「用这个位置」时，如果「地址」栏还空着，就顺手把它填上；**你写过的地址不会被覆盖**
- 缓存按小数点后 4 位（约 11 米）合并，同一个点来回拖不会重复消耗
- 没配 Key 时这一行整块不显示，不占地方也不报错

配额上这是一笔额外开销：每次选点停手算一次调用。日常使用一天几十次完全在免费额度内。

## 四之三、地图选点是怎么做的（没有地图 SDK）

地点编辑器里「纬度 / 经度」下面有一行 **「在地图上选点 ›」**，点开就是一张能拖能缩的真地图，
把红色准星拖到地方，点「用这个位置」，坐标自动回填。

这件事**没有引入任何地图 SDK**：

| 常见做法 | 代价 | 我们选的 |
|---------|------|---------|
| 接高德/百度地图 SDK | 要单独申请 SDK Key、要定位权限、APK 涨十几 MB | ❌ |
| 嵌入 WebView 开网页地图 | 交互别扭、要处理网页和原生之间回传 | ❌ |
| **自己拉瓦片 + Canvas 绘制** | 只是画图，零权限、零新依赖 | ✅ |

实现分两块：

- `data/MapTiles.kt`：按 `z/x/y` 去高德瓦片服务取 256×256 的 PNG，**内存 → 磁盘 → 网络**三级取，
  内存里最多留 96 张（RGB_565，约 12MB），磁盘缓存在 `cacheDir/map_tiles/`。4 个镜像域名轮着用。
- `ui/MapPicker.kt`：Web Mercator 投影自己算（`worldX/worldY/lngOf/latOf`），
  把视野内的瓦片画到 `Canvas` 上，`detectDragGestures` 改中心点；停手 700ms 后
  调 `/api/poi/regeo` 把坐标翻成「📍 广东省广州市南沙区横沥镇」显示在下面。

### 正向地理编码：输地名直接跳过去（第十四轮）

选点弹窗顶部有个搜索框，输「佛山祖庙」「北山街32号」就跳过去，不用在图上拖半天。

为什么要两路合并，单靠任何一路都不行：

| 输入 | 只用 POI | 只用地理编码 | 合并后 |
| --- | --- | --- | --- |
| `北山街32号` | 返回「钱江餐厅」「坚匏别墅」（地址恰好是这栋楼的店） | 精确到门牌 `120.148970,30.259449` | 门牌排第一，店在后面 |
| `西湖断桥` | 「断桥残雪」评分 4.9，坐标准 | 「西湖**区**」级别，偏 2 公里 | POI 结果 |
| `佛山祖庙` | 「祖庙」4.8 | 「禅城区祖庙」村庄级 | POI 在前，geo 补一条 |

规则：`level` 含「门」或「兴趣点」的 geo 排最前 → POI 结果 → 粗糙 geo 只在 300 米内
没被覆盖时补一条。搜英文（`KFC`、`Starbucks`）跳过字符重合度筛，直接信高德的排序，
否则「星巴克(岭南天地璟廷店)」会被当成不相关丢掉。

搜索会带上行程的目的地做 `city` 限定；行程没写目的地时，用地图当前视野反查到的城市兜底。
不带城市的话搜 `KFC` 会跳到北京的店。

两个交互取舍：

- **准星钉在屏幕正中、地图跟手拖**，而不是「点一下地图、图钉飞过去」—— 手指不会挡住目标位置，
  缩放到街道级别时尤其明显（截图上能看清「断桥残雪」「白堤」这些瓦片标注）
- 缩放按钮单独放在右侧，不占用拖拽手势区

选点回填时还会**清掉旧的地图链接**：坐标变了，之前自动拼出来的 `position=...` 就过期了
（点开还是老位置），清掉后由后端按新坐标重新生成；用户手填的其它链接不动。

> 瓦片直连高德公开服务，是为课程演示。真要商用得走高德官方地图 SDK 的授权，
> 不然属于未获授权的资源使用。

## 四之四、行程地图：真地图 + 编号图钉（第十五轮）

「地图」模块原来是自研的**示意图**——只按经纬度的相对位置画几个点连成线。它唯一能回答的是
「序号对不对」，看不出地点在城市的哪儿、附近有什么街道和地标，实际用不起来。现在换成真地图：

- 底图和选点器**共用同一份瓦片缓存**（`data/MapTiles.kt`），所以同样零 SDK、零权限、零新依赖
- 每个地点打一个编号图钉，编号与下方列表的 `1`、`2`、`3` 一一对应
- 拖动平移、右侧 `＋ / －` 缩放、`全` 一键缩放到刚好包住所有地点
- 点图钉高亮列表里对应的那一条，点列表也会高亮地图上的图钉
- 图钉命中判定用「离哪个最近、且在 30px 内」，不要求精确点到那个小圆圈（手指比图钉大得多）

### 图钉挤在一起怎么办

西湖断桥和楼外楼实际只隔 600 米，在「装下所有地点」的视野里必然重叠成一坨，编号根本看不清。
纯靠放大解决不了——用户想看的恰恰是全貌。所以做了**碰撞避让**：

1. 按屏幕距离 30px 贪心聚类
2. 一簇里超过一个点的，沿质心均匀摊开一圈（半径随人数涨，2 个点 20px、3 个点 26px…）
3. 从摊开的位置**拉一条细线连回真实位置**，免得摊开之后看不出本来在哪儿

关键是**绘制和点选用的是同一份摊开后的坐标**：如果只画的时候摊开、点击还按原始坐标判定，
点了会跳到别人的图钉上。所以坐标由一个 `spreadMarkers()` 统一算出来，
`Canvas` 画它、`detectTapGestures` 也查它。

> 摊开只是显示层的避让，**经纬度本身没有被改动**，存进后端的还是真实坐标。

## 五、权限模型

| 操作 | OWNER | EDITOR | VIEWER |
|------|:-----:|:------:|:------:|
| 查看行程及全部内容 | ✅ | ✅ | ✅ |
| 增删改地点 / 链接 | ✅ | ✅ | ❌ |
| 发表评论、投票、改清单 | ✅ | ✅ | ❌ |
| 导出 / 查看动态 | ✅ | ✅ | ✅ |
| 主动退出行程 | ❌（需删除行程） | ✅ | ✅ |
| 修改行程基本信息、轮换邀请码、管理成员、删除行程 | ✅ | ❌ | ❌ |

实现上所有子资源都走 `TripAccessor`（`read` / `write` / `ownerOnly`），不会出现某个接口忘记鉴权的情况。

## 六、后端接口一览

```
# 账号
POST   /api/auth/register
POST   /api/auth/login
GET    /api/auth/me

# 行程
GET    /api/trips
POST   /api/trips
POST   /api/trips/join                     { inviteCode }
GET    /api/trips/{id}
PUT    /api/trips/{id}                     (仅 OWNER)
DELETE /api/trips/{id}                     (仅 OWNER，级联清理)
POST   /api/trips/{id}/invite-code/rotate  (仅 OWNER)

# 成员 / 动态
GET    /api/trips/{id}/members
PUT    /api/trips/{id}/members/{memberId}  { role: EDITOR|VIEWER }
DELETE /api/trips/{id}/members/{memberId}  (仅 OWNER)
DELETE /api/trips/{id}/members/me          (成员主动退出)
GET    /api/trips/{id}/activity
GET    /api/trips/{id}/revision            → { revision }  轻量变更计数
GET    /api/trips/{id}/stream              → text/event-stream（SSE，推送 revision）

# 地点
GET    /api/trips/{id}/places
POST   /api/trips/{id}/places
PUT    /api/trips/{id}/places/{placeId}
DELETE /api/trips/{id}/places/{placeId}
PUT    /api/trips/{id}/places/reorder      [placeId, ...]

# 链接
GET    /api/trips/{id}/links
POST   /api/trips/{id}/links
PUT    /api/trips/{id}/links/{linkId}
DELETE /api/trips/{id}/links/{linkId}

# 讨论
GET    /api/trips/{id}/comments
POST   /api/trips/{id}/comments            { body, placeId? }
DELETE /api/trips/{id}/comments/{commentId}

# 清单
GET    /api/trips/{id}/checklist
POST   /api/trips/{id}/checklist
PUT    /api/trips/{id}/checklist/{itemId}
DELETE /api/trips/{id}/checklist/{itemId}

# 决策投票
GET    /api/trips/{id}/decisions
POST   /api/trips/{id}/decisions           { title, notes?, options: [...] }
PUT    /api/trips/{id}/decisions/{did}/status   { status: OPEN|DECIDED|CANCELLED, decidedOptionId? }
DELETE /api/trips/{id}/decisions/{did}
POST   /api/trips/{id}/decisions/{did}/options  { title }
DELETE /api/trips/{id}/decisions/{did}/options/{oid}
POST   /api/trips/{id}/decisions/{did}/options/{oid}/vote

# 导出
GET    /api/trips/{id}/export              → text/markdown

# 健康检查（免登录，App「服务器设置」试连用）
GET    /api/health   → { status: "ok", service: "plantogether-backend", amap: "on" | "off" }

# 地图 / POI（代理高德，Key 不出后端）
GET    /api/poi/search?q=西湖&city=杭州&limit=10
       → { configured, items: [{ name, address, latitude, longitude, type,
            rating, avgCost, tag, openTimeToday, tel, businessArea }], message? }

GET    /api/poi/regeo?lat=23.0276&lng=113.121
GET    /api/poi/lookup?q=佛山祖庙&city=佛山
       → { configured, usedSources: "poi"|"geo"|"poi+geo", items: [
             { name, address, latitude, longitude, source, level?, rating? } ] }
       纯地址靠地理编码、店铺靠 POI，两路合并去重后按精度排序
       → { configured, address, province, city, district, township, street,
            businessArea, message? }
       坐标缺失或越界时不报错，返回 { configured: true, message: "坐标不合法" }
```

错误约定：`400` 参数/业务校验失败，`401` 未登录或 token 失效，`403` 无权限或不是成员，`404` 资源不存在，`409` 版本冲突（内容已被别人改过），`500` 服务端异常（只返回「服务器出了点问题，请稍后重试」，不暴露堆栈）。响应体统一为 `{"error": "中文提示"}`，App 直接展示。

写接口（`PUT`）可以带 `version` 字段：服务端发现版本不一致就返回 409，避免两个人同时编辑时后保存的静默覆盖。

## 七、日后加功能 / 改 UI

| 想改什么 | 文件 |
|---------|------|
| 主题色/配色 | `android\...\ui\theme\Theme.kt` |
| 圆角/字号/共用组件 | `android\...\ui\UIKit.kt`（AppCard / Pill / PriceTag / EmptyState…） |
| 某个功能页的布局 | `android\...\ui\<Xxx>Tab.kt`；快捷入口卡片在 `TripModules.kt` |
| 行程详情的外壳/顶部菜单 | `android\...\ui\TripDetailScreen.kt` |
| 某个功能的读写逻辑 | `android\...\ui\TripDetailViewModel.kt` |
| 网络接口 | `android\...\data\ApiService.kt` + `ApiModels.kt` |
| 登录/行程列表 | `android\...\ui\LoginScreen.kt`、`TripListScreen.kt`、`MainViewModel.kt` |
| 后端某个域的接口 | `backend\...\trip\` 或 `user\` 下的 Controller/Service/Dtos/Repository |
| 权限规则 | `backend\...\trip\TripAccessor.kt` |
| 导出的 Markdown 结构 | `backend\...\trip\TripExportService.kt` |
| App 图标 | `android\...\res\drawable\ic_launcher_foreground.xml` |

## 八、已知限制

- 排序用「长按拖动」或 ↑↓ 按钮，但**只支持同一天内**调整（跨天顺序由日期决定）
- 地图是**真实地图**（高德瓦片），但不做路线规划、距离、用时或导航：只把地点按真实位置钉在图上。
  地图页底部会列出「没有坐标的地点（N）」，补上经纬度就会出现在图上
- 图钉重叠是物理必然（西湖断桥和楼外楼只隔 600 米），所以挤在一起的会**自动摊开并拉线**指回真实位置；
  摊开只是显示层的避让，坐标本身没动
- **地图瓦片是高德公开服务**：需要联网（断网时底图空白，坐标仍可取）；
  瓦片是为演示直连的，商用需走高德官方 SDK 授权
- 分享进来只取文本里的第一个 http(s) 链接；分享纯文本时会整段当作链接（可手动改）
- 不抓取任何第三方页面内容，标题/说明需用户自己写（这是产品边界，不是缺陷）
- **聊天记录导入是规则匹配，不是理解**：认出的是封闭词表里的地点/待办/决策，写得越含糊越容易漏。
  一次最多 60 条建议；跨多天、长句、方言俚语会漏
- 导入只处理**文字**。聊天里的图片/视频附件会被跳过（App 里会告诉你跳了几个）
- 微信导出一次最多 100 条消息，更长的一段聊天要分批导出、分几次导入
- 实时性靠 **SSE 长连接**：App 在后台/锁屏时连接会断开，重连后补拉一次；没有系统级推送通知
- 未读红点是「详情页的红点 + 列表圆点」，不区分具体谁改的，也没有角标数字
- 并发保护是"检测冲突 + 提示刷新"，不是自动合并；两人改同一字段时后提交的一方需要重新编辑
- 无图片/封面、无模板、无离线缓存、无分页
- 没有图标库，界面里的图标是文字符号和色块拼的（`‹ 返回`、`＋ 添加`、`↑ ↓`）
- 后端仍是 H2 文件库 + 开发用 JWT 密钥（`application.yml`），上线前必须换 PostgreSQL + 强随机密钥，并补 Flyway 迁移

## 九、下一步可以做什么

1. **体验细节**：插画式空态（现在是文字符号）、列表虚拟化（当前行程页用普通 Column 以支持拖拽）、更细的离线提示
1.2 **换成真图标**：现在没有引入图标库，界面上的图标都用文字符号（`‹`、`＋`、`↑↓`）和色块凑。接 `material-icons-extended` 或自绘 SVG 后观感还能上一档
1.5 **聊天导入更进一步**：把规则换成「规则打底 + 本地小模型兜底」，处理写得更随意的群聊；
   导入后生成一段行程摘要，一键发回微信群（顺带带邀请码，是自然的拉人入口）
2. **点评数据加深**：高德只给评分/人均，不给评价正文。可以做一个「点评/美团链接自动识别店名」的粘贴框，
   用户贴进链接后自动跳到该店搜索页，少一次手动输入
3. **通知**：接入系统推送（FCM/厂商通道），别人投票/评论时能在通知栏提醒；@提醒与已读回执
4. **协作效率**：成员各自的「我负责的清单」视图、按人筛选动态
5. **行程模板**：把一趟行程存成模板，下次一键复制
6. **分享加强**：把 `plantogether://` 升级成带域名的 App Links，没装 App 时能落到网页介绍页
7. **上线准备**：PostgreSQL + Flyway、密钥外置、接口限流、日志脱敏、隐私政策页
8. **数据分析**：按商业计划书的关键指标打点（激活行程、邀请接受率、协作完成率、90 天复用）

## 十、怎么把项目发给组员

先想清楚对方要做什么，再选发送方式。

### 方式零：装完就能用（已经是常态了）

后端已经部署在一台一直开着的服务器上：

```
http://114.132.180.202:8080
```

组员拿到的 APK 永远不用换地址，你关机、换网络、断网都不影响他们。

打这个包：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-for-team.ps1 -Server http://114.132.180.202:8080
```

服务器怎么装的、怎么运维、出问题怎么查，全在 [docs/Deployment.md](docs/Deployment.md)。
（当初选型：一台 Ubuntu 轻量云服务器，学生机 ¥38–99/年，用「IP + 8080 端口」访问**不需要备案**。）

部署好之后，打包装 APK：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-for-team.ps1 -Server http://47.xx.xx.xx:8080
```

脚本会先探一次 `/api/health`（连不上就明确报错，不会让你发一个装了就废的包），
然后把这个地址烧进 APK，产出 `dist\app-debug.apk`。发到 Release，组员下载安装即可。

**如果暂时还没部署**，去掉 `-Server` 也能用 —— 脚本会自己找出你电脑当前能用的地址：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-for-team.ps1
```

它会做四件事：

1. 列出本机所有 IPv4（会跳过 VMware 虚拟网卡，并把 Radmin VPN 这类 VPN 地址**排在后面**，
   让「同一 WiFi」的那个地址成为第一候选，组员不用先等一次超时）
2. 逐个探活 `http://<ip>:8080/api/health`，只留下真的通的（同时告诉你高德 Key 接没接）
3. 用 `-Pplantogether.defaultBaseUrl=http://a:8080,http://b:8080` 编出一个**自带地址**的 APK
4. 复制到 `dist\app-debug.apk`，并打印这段地址，方便你直接粘给组员

**兜底逻辑**：APK 里可以带多个候选地址。启动时依次探活（每个 1.8 秒，最多试 4 个），
谁先答话用谁。所以「同一 WiFi 走内网地址、不在同一网络走 Radmin VPN 地址」这一个包能兼顾两种人。

**没部署的时候要注意**：你换了网络、路由器重新分配了 IP、或者换了电脑，
DHCP 地址就会变，得重打一次包、重新发。App 连不上时会自己去试下一个候选，
但**候选列表本身是编译期烧进去的**，改不了。这也是为什么要走服务器。

### 方式一：让他们自己跑起来（要一起开发时用）

1. 发 `dist\PlanTogether-src.zip`（只含源码，约 400 KB，不含 build/.tools/本地数据）
2. 对方解压后：
   - 装 Android Studio（自带 JDK 和 SDK 管理）
   - `backend\` 用 Android Studio / IDEA 打开，运行 `PlanTogetherApplication`
   - `android\` 用 Android Studio 打开，等 Gradle 同步（首次会下载 Gradle 9.6，走腾讯镜像）
   - 起模拟器 → 执行 `adb reverse tcp:8080 tcp:8080` → 点 Run
3. 说明：
   - `local.properties`（SDK 路径）和 `backend/data/`（本地数据库）**故意没打包**，对方打开时自动生成
   - 界面里的东西都在 README「四、已实现功能」里，演示数据可以用 `scripts\seed-demo.ps1` 生成

### 方式二：发普通的 APK，让他们自己填地址

如果不想每次换网络都重新打包，就发一个**不烧地址**的包（直接 `gradle assembleDebug`，不带
`-Pplantogether.defaultBaseUrl`），然后教他们：

- 打开 App → 登录页底部「服务器设置」→ 填你电脑的局域网地址（如 `http://192.168.1.5:8080`）
  →「保存并测试」→ 出现绿色「✓ 已连接」即可用
- 填过的地址会存在手机本地，下次打开不用再填
- 前提是手机和电脑在同一个 Wi-Fi、电脑防火墙放行 8080
- 忘了改过什么的时候点「恢复默认」，会回到打包时定的那个地址（没烧地址就是 `127.0.0.1`）

只在电脑上用模拟器时，什么都不用改：执行 `adb reverse tcp:8080 tcp:8080` 后直接用默认的 `127.0.0.1`。

微信/QQ 传 APK 可能被拦截，建议用网盘、数据线或企业微信。

### 方式三：长期协作（推荐）

- 建一个 Gitee / 公司内网 Git 仓库，把源码推上去，组员 `git clone`
- 好处：能看到每次改动（`docs\Change_Log.md`）、可以提 issue、各自开分支

### ⚠️ 组员从 GitHub 上能拿到什么

**仓库里没有 APK。** `.gitignore` 第 17 行排除了 `dist/`，所以 `git clone` 下来只有源码：

| 组员想要 | 从哪儿拿 |
|---------|---------|
| 装到手机上直接看界面 | **Releases 页**下载 `app-debug.apk`（不是 Code → Download ZIP） |
| 改代码 / 一起开发 | `git clone` 源码，按上面「方式一」跑起来 |
| 只看文档 / 商业计划 | 仓库首页的 README / `.md` / `.pptx` |

三条容易被误会的点：

1. **点「Code → Download ZIP」拿到的是源码，不是安装包**，解压出来是 `android/` 和 `backend/` 两个目录，装不了。
2. **就算装了 APK，也要连后端才有数据**。三种包的区别：
   - **连服务器的包**（`build-for-team.ps1 -Server http://47.x.x.x:8080` 打的）：装完直接能用，
     任何时候都行，跟你电脑无关
   - **连你本机的包**（`build-for-team.ps1` 不带 `-Server`）：装完能用，但要求你电脑开着、
     后端在跑、并且他和你在同一个网络
   - **普通调试包**：默认地址是 `127.0.0.1:8080`，在组员手机上指向他自己，
     必须在登录页「服务器设置」里改成你的局域网 IP（见「方式二」）
3. **地图相关功能有三块，只有一块需要联网/Key**：

| 功能 | 需要什么 | 没有时会怎样 |
|------|---------|------------|
| 「地图」模块真实地图 | 只要地点填了经纬度 + 手机能联网拉瓦片 | 空白提示 + 底部列出「没有坐标的地点（N）」 |
| 地点卡「地图」按钮 | 只要地点填了经纬度 | 现在会自动拼高德链接，所以有坐标就有按钮 |
| 搜店名带出评分 | 后端配 `PLANTOGETHER_AMAP_KEY` | 显示「这个服务器还没接地图服务，先手动填吧」 |

「服务器设置 → 保存并测试」连上之后会直接写明高德是否已接好，不用靠猜。

### 发送清单

| 文件 | 大小 | 用途 |
|------|------|------|
| `dist\PlanTogether-src.zip` | 约 5.4 MB | 源码，别人能跑能改（含商业计划书） |
| `dist\app-debug.apk` | 约 13.8 MB | 直接装手机（用 `build-for-team.ps1` 打的话自带地址） |
| `docs\Change_Log.md` | 约 70 KB | 说明每轮做了什么，方便对方快速了解 |

> APK 从 20.6 MB 掉到 14.4 MB 是因为开了 `buildConfig = true` 之后构建顺手做了对齐/去重，
> 内容没少（142 个条目、8 个 so、4 套 ABI 都还在），只是包结构更紧凑。
