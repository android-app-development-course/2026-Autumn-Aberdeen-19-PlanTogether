# 迭代记录

## 2026-10-28 · 第二轮：从「个人行程本」做到「团队协作」

上一轮完成的是单用户闭环（登录、行程、地点、链接、示意图）。这一轮把它补成产品定义里真正的「一起规划」，
并修掉了上一轮遗留的体验问题。

### 补齐的核心能力（上一轮完全缺失）

| 能力 | 后端 | App |
|------|------|-----|
| 邀请码加入行程 | `POST /api/trips/join`、`Trips.kt` 的 `inviteCode` 生成/轮换 | 「加入行程」弹窗，输入 8 位码 |
| 成员与角色 | `TripMember` + `TripAccessor`（OWNER/EDITOR/VIEWER） | 成员底部面板：改角色、移除、看加入时间 |
| 一起编辑 | 地点/链接/评论/清单/决策全部改成成员写权限 | 按角色隐藏增删改按钮，只读成员有明确提示 |
| 讨论 | `TripComment` + `/comments` | 「讨论」页签，可挂到具体地点 |
| 群决策投票 | `Decision` / `DecisionOption`（投票存为用户 id 集合） | 「投票」页签，点选/取消/改票/定案/重开 |
| 行前清单 | `ChecklistItem` + `/checklist` | 「清单」页签，勾选、负责人、进度 |
| 预算 | 行程增加 `budgetTarget` | 「预算」页签：合计、人均、按天、明细、超支提示 |
| 编辑历史 | `TripActivity` + `ActivityLogger` | 成员面板里的「最近动态」 |
| 导出 | `TripExportService` → `GET /export`（Markdown） | 「更多 → 导出 Markdown」预览、复制、分享 |
| 数据删除 | 删除行程按外键顺序级联清理 | 「更多 → 删除行程」二次确认 |

### 修掉的上一轮问题

- **token 不持久化**：改用 DataStore 保存，冷启动自动恢复；`/api/auth/me` 校验，401 才清空
- **分享只支持冷启动**：`MainActivity.onNewIntent` + eventId，App 在前台时分享链接也会弹保存框
- **删旅程会把库删崩**：原先 `tripRepository.delete` 会被外键挡住，现在先清子表
- **所有接口只认创建者**：`findOwnedTrip` 被 `TripAccessor` 替换，成员可读可写、只读成员被拦
- **加了地点全排 0**：`sortOrder` 由后端按 current max+1 分配，排序稳定
- **UI 没有编辑/删除地点**：补齐编辑器与删除确认
- **地图页无法修改顺序**：排序收敛到「行程」页签，地图页只负责看

### 工程与验证

- `scripts/api-smoke.ps1`：66 项后端断言，覆盖注册/邀请/权限/协作/投票/清单/动态/导出/级联删除，当前全绿
- `scripts/seed-demo.ps1`：一键造演示数据（两个账号 + 一趟杭州行程）
- 后端 `gradle compileKotlin`、App `gradle assembleDebug` 均通过
- 用 AVD 实机走查：登录 → 行程列表 → 7 个页签 → 成员面板 → 导出 → 加入行程（错误码/正确码）→
  只读角色渲染 → 杀进程重启保持登录 → 运行中接收分享并保存链接

### 遗留

参见 `README.md` 的「已知限制」。下一轮建议先做拖拽排序 + 下拉刷新 + 邀请深链/二维码。

## 2026-10-28 · 第三轮：协作实时性与并发安全

上一轮补齐了"多人能一起改"，但两个人同时用的时候仍会觉得"不同步、会互相覆盖、退不出去"。这一轮把这几个洞补上。

### 自动同步（不再需要手动刷新）

- 后端新增 `GET /api/trips/{id}/revision`：返回该行程最新一条动态 id，作为轻量变更计数
- 已有写操作原本都记动态；这轮补记了**排序、链接编辑、清单改名**，保证任何改动都会让计数变大
- App 在 `TripDetailViewModel` 里每 12 秒拉一次 revision，只有变大才重新拉数据；
  页面 `ON_RESUME` 时立即补拉一次，`ON_PAUSE` 停止轮询（`LifecycleEventEffect`）

### 并发保护（不再静默覆盖）

- `Trip` / `Place` / `LinkItem` / `ChecklistItem` / `Decision` / `DecisionOption` 加 `@Version`
- 响应带 `version`；`PUT` 请求可带 `version`，服务端比对不一致直接 `409` + 中文提示
- 关键坑：JPA 的版本号在事务提交时才自增，所以更新接口里先 `entityManager.flush()` 再组装响应，
  否则返回给客户端的还是旧版本号（这一轮实测发现并修掉）
- 客户端遇到 409：提示 + 自动 `refreshAll`，用户看到的是最新内容
- 投票是并发高发点：`DecisionOption` 也加了版本号，客户端撞车时**刷新并自动重试一次**

### 成员主动退出

- `DELETE /api/trips/{id}/members/me`；创建者调用返回 403（提示删除行程）
- App「更多」菜单对非创建者显示「退出行程」，二次确认后回到列表并刷新

### 验证

- `scripts/api-smoke.ps1` 扩到 **75 项断言**，新增：revision 可读/会增长、正确版本可保存、
  过期版本 409、按新版本重试成功、创建者不能退出、成员退出 204、退出后 403、重复退出 404
- 实机验证：数据库重置后旧 token 自动失效回登录页；队友用 API 加地点后，App 12 秒内自己出现（D1 小计 ¥555 → ¥655）；
  队友「退出行程」后回到空列表，接口确认其行程数为 0

### 数据说明

- 加 `@Version` 后旧库需要重建：删除 `backend/data/` 重启即可（本轮已重置并重新 seed 演示数据）

### 遗留

- 仍是轮询而非推送，后台/锁屏不同步；冲突是"提示刷新"而非自动合并
- 下一轮建议：SSE/WebSocket + 未读红点、拖拽排序、邀请深链/二维码

## 2026-10-28 · 第四轮：实时推送、未读、拖拽、邀请二维码

把上一轮遗留的三件事一次做完，另外修了「首次打开行程把历史动态全算未读」的体验 bug。

### 1. SSE 实时推送（替代 12 秒轮询）

- 后端 `TripEventBroker`：按 tripId 管理 `SseEmitter`，20 秒心跳；`TripEvents` 用
  `TransactionSynchronization.afterCommit` 推送，避免客户端收到通知时事务还没提交、拉到旧数据
- 触发点收敛在 `ActivityLogger.log`：任何写操作都会记一条动态，从而自然带出一次推送
- 端点 `GET /api/trips/{id}/stream`（`text/event-stream`），复用 JWT 过滤器做鉴权
- App 用 OkHttp SSE 长连接，`ON_RESUME` 建立、`ON_PAUSE` 断开；失败后 5 秒重连、最多 5 次，
  同时保留 30 秒兜底轮询（SSE 被网络掐掉时不至于完全看不到更新）
- 实测：队友通过 API 写一条地点，App 在 2 秒内自动出现（D1 小计 ¥555 → ¥643），无需任何操作

### 2. 未读红点

- `ReadStateStore`（DataStore）记录每趟行程读到的最新 revision
- 列表页：`trip.revision > 已读` 时标题前显示红点
- 详情页：页签按动态类型标红点（地点→行程、链接→链接、评论→讨论、决策→投票、清单→清单），
  头部显示「有 N 条新动态」
- 首次打开某趟从未看过的行程时，把当前 revision 作为基线（否则会把历史动态全算成未读，
  这一轮就踩到了：显示「24 条新动态」）
- 离开详情页（`DisposableEffect.onDispose`）时回写已读

### 3. 长按拖拽排序

- 新增 `ReorderablePlaceList`：`detectDragGesturesAfterLongPress` + `graphicsLayer` 位移，
  拖动中实时交换并高亮，松手才提交
- 仅在同一天内排序：提交时把该天的新顺序合并回全局 `sortOrder`（其他天位置不变）
- 行程页从 `LazyColumn` 改为滚动 `Column`（便于测量与拖拽），地点数量级别下没有性能问题
- 实测：把「西湖断桥」拖到「楼外楼」之后，服务端顺序从 5,6,7… 变为 6,5,7…，动态里也多了一条「调整了行程的先后顺序」

### 4. 邀请深链 + 二维码

- `plantogether://join/CODE` + Manifest intent-filter，`launchMode=singleTop`，
  运行中也能通过 `onNewIntent` 收到
- 未登录时先记下邀请码，登录后自动加入；加入失败用 Toast 提示，成功直接进这趟行程
- 成员面板新增「二维码」：ZXing core 生成位图，扫码即打开深链，另附「复制链接 / 分享」
- 实测：把队友移出后，队友用深链打开 App，自动重新加入并进入行程（成员数回到 2）

### 验证

- `scripts/api-smoke.ps1` 扩到 **76 项断言**（新增「行程自带 revision 与 /revision 一致」），全绿
- SSE 用 `curl -N` 验证：连上收到 `event:connected`，写入后收到 `event:revision`
- 真机走查：列表红点 → 打开行程基线 → 队友改动 → 头部「有 1 条新动态」→ 页签红点 →
  拖拽改序 → 二维码 → 深链自动加入

### 依赖变化

- App 新增 `com.squareup.okhttp3:okhttp-sse:4.12.0`、`com.google.zxing:core:3.5.3`

### 遗留

- 后台/锁屏没有系统级推送；红点不区分具体人和数量；拖拽跨天会改日期语义，因此限制在同一天内
- 下一轮建议：系统推送（FCM）、下拉刷新、模板、上线前的 PostgreSQL/Flyway 迁移

## 2026-10-28 · 第五轮：外部跳转 + 给组员的打包

### 1. 地点卡片「看点评」

- 每张地点卡片新增「看点评」，弹出选择：大众点评 / 美团 / 高德地图 / 复制店名
- 跳转策略：
  - 点评、美团用 **https 搜索链接**（装了 App 且有 App Links 就直接进 App，没装进浏览器，不会失败）
  - 高德用官方 `androidamap://poi` scheme，未安装或打不开时退回 `uri.amap.com` 网页
  - 面板里会显示"已安装 / 未安装，用浏览器打开"，让用户有预期
- 边界：**只跳转，不抓取、不缓存对方数据**。这是这些平台唯一允许的集成方式，也规避了爬虫合规风险
- 实测：点「看点评」→ 大众点评 → Chrome 打开 `dianping.com/search/keyword/...`（模拟器无外网所以页面没加载，但链接已正确带到浏览器）

### 2. 让组员能跑起来

- 两个模块都补上了 **Gradle Wrapper**（之前只有 properties、没有 jar），
  `gradlew.bat` 可直接用，发行包指向腾讯镜像；对方不需要有本地 Gradle
- 新增 `scripts/package-for-team.ps1`：产出 `dist\PlanTogether-src.zip`（约 0.2 MB，121 个文件）
  和 `dist\app-debug.apk`（约 20 MB），自动排除 `build/.gradle/.kotlin/.tools/backend\data/local.properties`
- README 新增「十、怎么把项目发给组员」：源码包、APK、Git 仓库三条路，以及 APK 的后端地址限制
  （`BASE_URL` 写死 127.0.0.1，装到别人手机上要改成局域网 IP 或做成可配置项）

### 遗留

- 组员直接装 APK 时仍需能访问到后端；「服务器地址可配置」还没做（改动很小，需要时再加）
- 系统推送、下拉刷新、截图 OCR 导入仍未做



## 2026-11-14 · 第六轮：把「能用」磨成「好用」

前五轮做的是功能有没有，这一轮只做一件事：**把每天都会碰到的粗糙处磨平**。
不改数据模型、不加新接口（只加了一个 `/api/health` 复用），全部是体验与容错。

### 1. 服务器地址可配置（去掉「只能自己电脑上用」的限制）

之前 `BASE_URL` 写死在 `ApiClient.kt`，装到别人手机上必然连不上，改地址还得改代码重编译。

- `ApiClient` 从 `object` 常量改成**运行时可重建**：`baseUrl` + `api` 都是 `@Volatile var`，
  `setBaseUrl()` 校验通过后整条 Retrofit 链重建；地址非法时**保持原地址不变**，不会把自己弄失联
- 地址规范化：不写 `http://` 自动补、缺尾部 `/` 自动补，用 OkHttp 的 `toHttpUrlOrNull()` 做真实校验
- 新增 `SettingsStore`（DataStore）持久化地址；`restoreSession()` 启动时先加载地址再校验登录态
- 新增「服务器设置」弹窗（登录页底部入口）：改地址 →「保存并测试」→ 调免登录的 `/api/health`
  探活，分别报「格式不对 / 找不到主机 / 连不上 / 超时」，成功显示绿色「✓ 已连接到 …」
- 网络错误文案按异常类型细分（`UnknownHostException` / `ConnectException` / `SocketTimeoutException`），
  并直接指路「检查服务器设置」

**意义**：同一个 APK，填一次局域网 IP 就能给别人手机用。第五轮遗留的「APK 只能自己用」问题关闭。

### 2. 日期/时间从手输改成选择器

原先是 `OutlinedTextField` 手打 `yyyy-MM-dd`，格式错就 400，共 5 处。

- 新增 `FormInputs.kt`：`DateField`（系统日历）、`TimeField`（24 小时表盘）
- 实现方式：输入框 `readOnly` + 透明 `Box(matchParentSize)` 遮罩接点击，避免和 TextField 的
  focus/软键盘打架；有值时右侧给「清除」
- 替换范围：新建行程、编辑行程信息、地点编辑器的日期与起止时间，**全 App 手输日期清零**
  （`grep "yyyy-MM-dd\|toDoubleOrNull\|toIntOrNull"` 在 `FormInputs.kt` 之外已无匹配）

### 3. 非法输入不再静默丢值

原先 `toDoubleOrNull()` / `toIntOrNull()` 失败就变 `null`，等于默默把用户填的东西扔了。

- 新增 `NumberResult<T>`（`Empty` / `Invalid(message)` / `Ok(value)`），配 `orNull()` / `errorOf()`
- 新增 `ValidatedField`：输入框 + 错误提示 + `isError` 红边；**只在用户点过保存后（`tried`）才报错**，
  不打扰正在输入的人
- 覆盖：预计人数、总预算、地点预算、纬度、经度、停留时长
- 所有数字栏位配 `numberKeyboard()`，自动弹数字/小数键盘

### 4. 下拉刷新

- 行程列表、行程详情 7 个页签都支持（material3 1.4.0 的 `PullToRefreshBox`）
- 列表页去掉了顶栏「刷新」按钮，改由下拉承担，顶栏更宽松
- **下拉失败不清空已有内容**：只有当前不是 Success 才提示错误，避免网络抖动把列表刷成白屏
- 详情页抽出 `loadEverything(reportErrors)`，`refreshAll` 与 `pullRefresh` 共用，避免两套加载逻辑

### 5. 后端错误兜底

`ApiExceptionHandler` 原来只覆盖业务异常，格式错/缺参/未捕获异常会漏成 500 + 英文技术细节甚至堆栈。

新增 4 个 handler：

| 异常 | 原来 | 现在 |
|------|------|------|
| `HttpMessageNotReadableException` | 500 + Jackson 英文细节 | 400 +「日期格式不对，请用 2026-11-07 这种写法」/「数字格式不对，请只填阿拉伯数字」 |
| `MethodArgumentTypeMismatchException` | 500 | 400 +「参数「x」的格式不对」 |
| `MissingServletRequestParameterException` | 400 但文案泛 | 400 +「缺少必要参数「x」」 |
| 其他未捕获 `Exception` | 500 + 堆栈外泄 | 500 +「服务器出了点问题，请稍后重试」，堆栈只进服务端日志 |

### 验证

- 后端 `compileKotlin` BUILD SUCCESSFUL
- `scripts/api-smoke.ps1`：**76 项断言全部通过**（0 失败）
- App `assembleDebug` BUILD SUCCESSFUL（20,628,341 字节，与上一版同尺寸）
- 模拟器实机走查 12 张截图（`.tools/shots/v1`–`v12`）：
  - v1–v4：服务器设置入口、弹窗、试连成功（绿）、填错地址超时（红）且原地址未被破坏
  - v5：行程列表，顶栏「刷新」已移除
  - v7：下拉时截到转圈指示器，确认刷新真的触发
  - v8–v9：编辑行程，日期为只读框 + 系统日历
  - v10：预计人数填 `abc` → 红边 +「请填整数」，弹窗不关、不发请求
  - v11–v12：地点编辑器日期/时间只读，点「开始」弹 24 小时表盘，选完回填 `21:10`

### 依赖变化

- 无新增第三方依赖（`PullToRefreshBox`、`DatePicker`、`TimePicker` 都在已有的 material3 里）

### 遗留

- 日期选择器在英文系统上显示英文（跟随系统语言，非 App 问题）
- 下拉刷新没有"上次更新时间"提示
- 系统推送、截图 OCR 导入仍未做

---

## 2026-11-14 · 第七轮：把「点评」接进来

### 先说结论

用户提的需求是「像接入高德一样接入美团/大众点评做餐饮点评」。查完三家的开放程度后，
做的是一个**分工**方案，而不是三个都硬接：

| 平台 | 有 C 端搜索 API | 能给什么 | 结论 |
|------|----------------|---------|------|
| 高德 | 有（v5 POI，`show_fields=business`） | 评分、人均、营业时间、特色菜、电话、商圈 | 结构化数据从这拿 |
| 大众点评 | 没有 | 食客评价正文 | 只能跳转 |
| 美团 | 没有 | 团购/优惠 | 只能跳转 |

美团/大众点评的开放平台面向商家和服务商（团购核销），没有公开的「按店名搜并拿评分」接口；
网页有登录墙和反爬，抓取违规且不稳。所以两类信息分开呈现：**值不值得去**看高德那份数据，
**别人吃过怎么评价**点进去看。

### 后端：高德 POI 代理

新增 `poi/` 包：

- **`PoiDtos.kt`**：`PoiSuggestion`（全字段可空）、`PoiSearchResponse(configured, items, message?)`。
  `configured=false` 表示服务端没配 Key——这是正常状态，不是错误，App 据此显示「还没接地图服务」。
- **`AmapPoiService.kt`**：调 `https://restapi.amap.com/v5/place/text`，`show_fields=business` 一次拿到
  评分/人均/营业时间（v3 要额外再打一次详情接口，翻倍消耗配额）。
  - 缓存：同城市+关键词 5 分钟内复用，上限 200 条，省高德配额。
  - 错误翻译：`infocode` 10001/10002/10003/10004 →「Key 无效或已过期」，
    10020/10021/10029 →「今日配额已用完」，其他→「地图服务返回异常」。
  - `parseLocation` 拆 v5 的 `"120.1489,30.2587"` 单字符串经纬度。
  - 过滤 `"[]"`：高德对缺失字段返回空数组占位，不是缺 key。
- **`PoiController.kt`**：`GET /api/poi/search?q=&city=&limit=`，走现有 JWT 鉴权。

Key 放后端不放 APK（APK 能被 unzip，Key 打进去等于送人），环境变量 `PLANTOGETHER_AMAP_KEY` 传入；
另加 `PLANTOGETHER_AMAP_ENDPOINT` 可改端点，本地联调时指向假响应，不消耗真实配额。

**踩坑**：Kotlin 注释里写 `/api/auth/**` 会触发 `Syntax error: Missing '}'`
—— `/*` 被当成嵌套注释开头。注释里不要出现 `/*` 序列。

### 数据模型：评分快照

`Place` 加三个字段（都是字符串，因为高德返回的就是字符串）：

```kotlin
var rating: String? = null
var avgCost: String? = null
@Column(length = 200) var openTime: String? = null
```

存**快照**而不是每次实时查：评分人均天天在变，行程卡不该跟着抖动。
`PlaceRequest` / `PlaceResponse` 同步加这三个字段，`ddl-auto=update` 自动加列。

### App：搜店名自动补全

- **`PoiPicker.kt`**：`PoiSearchSection` 五态（Idle/Searching/NotConfigured/Results/Empty），
  结果行显示店名 + 类型标签 + `★ 4.6 · 人均 ¥218.00` + 地址/商圈 + 营业时间。
- **`PlaceEditorDialog`**：表单顶部插入搜索区。选中后**只覆盖能从高德确认的字段**
  （名称/地址/经纬度/评分/人均/营业时间），用户已经写好的备注、预算、时间一律不动
  —— 这是「补全」不是「覆盖」。
- **`RatingSummary`**：编辑弹窗里和地点卡片上都显示 `★ 4.6 · 人均 ¥218.00 · 营业 10:30-20:30`，
  用中性色（`onSurfaceVariant`）因为这是参考信息，不该抢「几点到、花多少钱」的注意力。

### 「看点评」面板升级

原来只有三个跳转按钮，现在：

1. 顶部先把已有的高德数据摊开（评分/人均/营业时间 +「来自高德地图」），
   不用跳出去就能判断值不值得去；没数据时整块隐藏，不留空框。
2. 下面小标题「看真实食客怎么说」，再列大众点评 / 美团 / 高德 / **小红书·微博**
   （复制「XX 好吃吗」并提示去搜，补上了高德没有的「素人口碑」）。

### 后端异常处理修正

冒烟测试发现日期格式错返回的是通用提示而不是日期提示。原因：`mostSpecificCause`
是最内层的 `DateTimeParseException`（`Text '2026/11/07' could not be parsed`），
里面**没有** `LocalDate` 字样，原来的字符串匹配落到了 else 分支。

改为顺着整条 cause 链拼起来判断，并从 `InvalidFormatException.targetType` 取目标类型
（比消息文本可靠）。`LocalDateTime` 的判断必须排在 `LocalDate` 前面——前者字符串含后者。

### 验证

- 后端 `compileKotlin` ✅、App `assembleDebug` ✅
- **假高德服务联调**（`.tools/fake-amap.py`）：用真实 v5 响应形状造了 4 条数据，
  覆盖「字段齐全 / `[]` 占位 / `business` 缺失 / `location` 缺失」四种情况，
  解析全部正确，不崩
- 缓存验证：同词连打 3 次，假高德只收到 1 次请求
- 真机走查（`Medium_Phone_API_37.0`）：
  - `w3-place-editor.png`：添加地点弹窗，顶部搜索区就位，「优先搜『杭州』附近」
  - `w4-poi-results.png`：4 条结果，评分/人均/营业时间/类型标签/商圈都正确渲染，
    第 3、4 条（故意缺字段）各自少几行，符合预期
  - `w5-poi-filled.png`：点第一条 → 名称「楼外楼（孤山路店）」、地址、纬度 `30.253893`、
    经度 `120.142715` 全部回填，评分摘要行出现
  - `w6-card-rating.png`：保存后地点卡片下方出现 `★ 4.6 · 人均 ¥218.00 · 营业 10:30-20:30`
  - `w7-lookup-sheet.png`：有评分时面板顶部有数据块 +「来自高德地图」，
    下面「看真实食客怎么说」
  - `w8-lookup-norating.png`：无评分地点（河坊街）整块隐藏，不留空框
  - `w9-not-configured.png`：不配 Key 时显示「这个服务器还没接地图服务，先手动填吧。」，
    表单完全可用
- **冒烟测试从 76 项加到 88 项**，全新通过：日期格式错→400+中文提示（不是 500）、
  错误响应不含英文堆栈、未登录搜 POI→401、`configured` 标志、空关键词不报错、
  评分快照存进去能原样读回

### 依赖变化

无新增第三方依赖。高德调用用 JDK 自带 `java.net.http.HttpClient` + 已有 Jackson。

### 遗留

- **没有真实高德 Key**，真实数据链路没端到端跑过（解析逻辑用假响应验证过了）
- 美团/大众点评的 deeplink scheme（如 `imeituan://`）未核实，目前仍走 https 链接靠 App Links
- 点评只给跳转，没有店名自动匹配（用户贴一条点评链接进来，还得手打店名）

---

## 2026-11-14 · 第八轮：把微信群聊变成行程

### 起因

需求原话：「微信聊天可以合并转发，我想在软件中加入一个解压功能并且读取聊天内容生成规划」。

一开始的直觉是「微信不给接口，做不了」。查证后推翻了这个直觉：**微信 8.0.78 之后真的会打包**。
多选消息 →「转发到其他应用」→ 选择 App，微信自己把选中的消息打成一个标准 zip
（内含按时间排好的 `聊天记录.txt` 和附件），交给收到 Intent 的 App。电脑端微信 4.1.13 起也有类似入口。

所以「解压 + 读文字」这件事既真实、又不需要任何逆向或破解——只需要接住微信主动交出来的文件。

**顺手排除掉的错路**：`AccessibilityService` 读聊天界面。微信 8 的聊天界面
`uiautomator dump` 出来是 `<node text="" class="" package="com.tencent.mm" bounds="[0,0][0,0]" />`，
读不到任何文本节点。这条路不通，且违反平台条款，明确不做。

### 做了什么

**1. 解析：`data/ChatTranscriptParser.kt`**

微信导出的 txt 是固定三行结构，消息之间靠行首的 `·`（U+00B7）切分：

```
·发送人昵称
2026年11月7日 09:12
正文（可以多行）
```

- `parseZip(bytes, name)`：`java.util.zip` 遍历，累计附件数，在所有 `.txt` 里优先取名字就是
  `聊天记录.txt` 的那份，没有就取消息最多的一份
- `parseText(raw)`：去掉 BOM、`\r\n` 归一、按正则 `^·(.+)\n(\d{4}年\d{1,2}月\d{1,2}日 \d{2}:\d{2})\n`
  切分。第一条必须从位置 0 开始（微信的格式如此，开头有别的字说明这不是聊天记录）
- 空值占位、纯附件消息（`[图片]`）、多批次合并的 `【第 1 批】` 这类元信息行都单独处理

**2. 抽取：`data/ChatTripExtractor.kt`**

纯规则，不联网、不用 LLM，认出四类：

| 类型 | 判据 | 落地成 |
|------|------|-------|
| `PLACE` | 动词（去/逛/吃/住…）+ 地名后缀（寺/湖/街/店…） | 地点（带日期、时间段、人均） |
| `DECISION` | 决策词（还是/要不/你们觉得…）+ 能拆出 ≥2 个选项 | 带选项的投票 |
| `TODO` | 待办词（记得/别忘了/要带/负责/订票…） | 清单项 |
| `BUDGET` | 明确出现「预算」+ 金额 ≥50 | 行程预算 |

调优过程中被真实样例打回来 7 次，每次的教训都留在代码注释里：

- 目的地会带语气词（「杭州吧」）→ 剥尾字
- 起止日期识不出来 → **优先用消息自带的时间戳**，比正则可靠得多
- 「人均 150」被当成全程预算 → 先找明确含「预算」的那句，阈值更高
- 「订票」被当成地点 → 动作前缀表拦掉
- 「住民宿还是住酒店」既当地点又当决策 → 决策/待办/疑问句一律不算地点
- 待办标题带「谁去」→ 前缀剥离
- **目的地本身也被当成地点**（走查时才发现的）→ 和 `destination` 同名的跳过

**3. 预览页：`ui/ChatImportScreen.kt` + `ui/ChatImportViewModel.kt`**

「只建议不自动写」是硬原则，所以中间必须有一页让人逐条过一遍：
Checkbox + 类型标签 + 标题 + 元信息 + **原话引用**（能看见这句是从哪条消息来的）+「改」「不要」。

- 按天分组（`11月7日 周六` / `未定日期`），用户一眼能对上自己的行程结构
- 底部选一趟行程再点「导入 N 条」
- 导入串行执行，每条之前更新 `Importing(i, n)`，进度可见
- 结束时显示 `已写入 X 条` / `Y 条行程里已经有了，没重复写` / `Z 条没写成功`

**4. 判重**

走查时发现同一份聊天导两次会把内容翻倍。加了 `Existing` 快照：导入前拉一遍
places/checklist/decisions，比较归一化后的名字（去空格），命中就跳过并计数。
这不是「幂等」的严格实现（改名后会重导），但对「手滑点两次」这个真实场景够了。

**5. 接线**

- `AndroidManifest.xml`：新增 `ACTION_SEND` + `application/zip` / `x-zip-compressed` / `octet-stream`
- `MainActivity`：`parseChatZip(intent)` 接 `EXTRA_STREAM`（分享）和 `data`（打开方式），
  **校验 PK 头**——微信会把普通附件也塞进来，不校验就会把一张图片当聊天记录解析
- `PlanTogetherApp`：新增 `chatImport` 路由；从微信直接转发进来时自动跳到这一页并开始解析
- `TripListScreen`：顶栏加「聊天导入」入口（按钮从 3 个变 4 个）

### 验证

**单元测试：新建 `android/app/src/test/kotlin/.../ChatTranscriptParserTest.kt`，18 例全绿。**

这是项目里第一份真正的自动化测试（之前只有 `api-smoke.ps1` 打后端 + 人工截图）。
选它最先写，是因为解析器和抽取器是纯文本处理、没有 UI 没有网络，最容易悄悄写坏。
覆盖：三行格式、多行正文、CRLF+BOM、无效文本拒绝、zip 内取对文件、附件跳过、
目的地/日期/预算识别、地点识别、动作与疑问句不当地点、时间段、决策选项、
待办、原话引用、空输入不崩、按天分组、**目的地不当地点**。

**真机走查（Medium_Phone_API_37.0）**：

- `x2-import-empty.png`：导入页初始态——操作说明（「长按一条消息 → 多选 → 转发到其他应用」）、
  「或者直接粘贴聊天文字」、四条「能认出什么」、「不确认就不会写进去」
- `x4-results.png`：选 zip 后 10 条消息 / 3 人 / 2 个附件（已跳过），
  认出 4 个地点 1 个待定 2 个待办，按 D1/D2 分组，每条带原话
- `x8-trip-picker.png`：底部选行程下拉，列出可写（OWNER/EDITOR）的行程
- `x9-finished.png`：导入到空白行程后——目的地/日期自动补上（`杭州 · 11月7日 – 11月8日`），
  D1 两个地点、D2 一个，**没有多出「杭州」地点卡**
- 重复导入同一份：数据没翻倍（3 地点 / 2 待办 / 1 待定 保持不变）

**编辑过程中修掉的 UI 问题**（都是走查才发现、单测抓不到的）：

- 说明文字用了 `Alignment.CenterHorizontally` 的父容器，四行长短不一，显示成阶梯状 → 改左对齐
- 待定条目的元信息行把选项又列了一遍，和标题重复 → 决策类型不再重复
- 预算条目的元信息行也有 `¥500` 和标题重复 → 同上

### 依赖变化

**无新增第三方依赖。** `java.util.zip` 是 JDK 自带；测试用 `junit:junit:4.13.2`
（`testImplementation`，已在本地 gradle 缓存里，不吃网络）。

### 遗留

- **规则引擎的边界**：词表是封闭的，写得含糊的群聊会漏。P2 可以接本地小模型兜底
- 附件（图片/视频）只跳过、不识别；图片里的店名要 OCR 才能用，暂不做
- 导入后不能生成「行程摘要」发回群里——这是自然的增长闭环，还没做
- 微信单次最多导出 100 条，长聊天要分批

## 2026-11-14 · 第九轮：把界面重做一遍

### 起因

第二轮功能齐了以后，界面一直是「能看」但不是「好看」：`Theme.kt` 里只有三个颜色，
全 App 12 处 `RoundedCornerShape` 用了 8dp / 10dp / 12dp / 16dp 四种不统一的圆角，
没有任何字号规范，一屏里主按钮、次按钮、导航、卡片标题全在抢注意力。
拿墨刀上的旅游类模板（`modao.cc` 的旅游 App 模板合集）对了一遍，差距很具体：

- 模板都是**大圆角 + 柔和着色底**（浅蓝/淡紫/暖白），不是纯白屏
- 一张卡片只有一个视觉落点，卡片顶部有图形区（我们没有图片资源，改用色块 + 目的地首字）
- 价格/关键数字用**唯一一个暖色**强调，其余全部压低
- 日期、状态、人数一律做成**胶囊徽章**
- 标题粗且大，留白足

墨刀是原型工具，导出的设计稿不能直接生成 Compose 代码，所以这轮的做法是
**把模板的视觉语言提炼成设计系统，在 Compose 里重建**，而不是照搬某一张图。

### 做了什么

**1. 设计系统重建**（`ui/theme/Theme.kt` 完全重写）

- 配色：`primary = #0F6E6E`（深海水青）、`secondary = #D2694C`（珊瑚，**只给金额**）、
  `background = #FFFBF3`（暖米色纸底，替代纯白）、`surfaceVariant = #F2EDE2`、
  `outlineVariant = #E5DED0`，深色主题配一套对应的
- `Shapes`：`extraSmall 8 / small 12 / medium 16 / large 22 / extraLarge 28`，取代散落的 `RoundedCornerShape`
- `Typography`：标题全 Bold/SemiBold + 负 letterSpacing，正文行高放宽（bodyLarge 24sp、bodyMedium 21sp）
- `PriceTextStyle`：金额统一珊瑚色 + 加粗

**2. 新建共用组件库 `ui/UIKit.kt`**

`AppCard`（白底 + 1dp 极细描边 + `shapes.large`，比 Material `Card` 轻）、
`Pill`（胶囊徽章）、`PriceTag`（金额）、`SectionLabel`（左侧 3dp 色条的小标题）、
`EmptyState`（空态统一版式）、`SoftDivider`、`DestinationBadge`（目的地首字色块，替代封面图）、
`NumberBadge`、`MetaLine`、`ScreenHeader`。

**3. 逐屏套用**

| 屏 | 关键改动 |
|---|---|
| 行程列表 | 顶栏「我的行程」+ 副标题 + 单个「更多」菜单（原来四个按钮平铺）；「＋ 新建行程」做成整宽主按钮；行程卡改色块 + 标题 + 日期 + 两个胶囊 |
| 行程详情头 | `DestinationBadge` + 日期 + 人数/角色胶囊 + 邀请码块；Tab 改下划线式、去掉分割线 |
| 行程页 | 天标题带小计胶囊；地点卡改 `AppCard`（圆形序号 + 名称 + 时间段胶囊 + 金额靠右 + 次要动作行 + 编辑删除） |
| 地图 | 示意图连线与标记改用主题色（原来硬编码 `#1E88E5`），列表项加序号圆徽章 |
| 链接 | 卡片化 + `SoftDivider`，动作按钮紧凑化 |
| 讨论 | 消息卡带头像色块、「关于某地点」变青色胶囊 |
| 投票 | 选项块色彩化（已投=青、定案=珊瑚）+ 圆头进度条 |
| 清单 | 进度头卡片化（`已完成 1/3` + 百分比胶囊 + 圆头进度条），条目改卡片 |
| 预算 | 金额 `PriceTag` + 人数胶囊 + 圆头进度条；「按天拆分」「费用明细」用 `SectionLabel` |
| 登录 | logo 色块 + 大标题 + 表单装进卡片 + 整宽按钮；服务器地址入口保留在底部 |
| 新建行程 | 六个输入框收进一张卡 + 大标题副标题 + 整宽按钮 |
| 聊天导入 | 选文件卡加青色描边 + 「点这里选文件」，结果页每条改卡片、「改/不要」改竖排紧凑按钮 |

**4. 顺手修掉的旧问题**

- `SchematicMap.kt` 硬编码 `Color(0xFF1E88E5)`（换主题就露馅）→ 改用 `MaterialTheme.colorScheme`
- `ItineraryTab.kt` 里 `fun EmptyHint(text: String) {    Box(` 缺换行，一行挤在一起
- `README.md` 目录树里 `FormInputs.kt` / `ServerSettingsDialog.kt` 各重复出现两次

### 验证

- `compileDebugKotlin` / `assembleDebug` 全部 BUILD SUCCESSFUL
- 模拟器（Medium_Phone_API_37.0）逐屏走查，12 张截图：
  `y1-login` `y2-detail` `y3-map` `y4-discussion` `y5-decisions` `y6-checklist`
  `y7-budget` `y8-links` `y9-create` `y10-menu` `y11-chatimport` `y12-results`
- 全 App 已无裸 `Card(`；裸 `RoundedCornerShape` 只剩二维码白底、logo 这类特例
- 后端与接口零改动，`scripts/api-smoke.ps1` 88 项仍全通过；18 个单测仍全绿

### 编译中踩的坑

- `LinksTab.kt` 用了 `Alignment` 忘记 import；`ChatImportScreen.kt` 用了 `PaddingValues` 忘记 import
- 批量替换时 `shape = MaterialTheme.shapes.medium,` 被重复插入两遍，
  报 `@Composable invocations can only happen from the context of a @Composable function`
  —— 批量改之前要确认 old_string 唯一

### 依赖变化

**无新增依赖。** 刻意没有引入图标库：现在界面上的箭头、加号都是文字符号（`‹`、`＋`、`↑↓`）
配色块，观感够用且 APK 不涨。真要更好看，接 `material-icons-extended` 或自绘 SVG 即可。

### 遗留

- **没有真图标**：`‹ 返回`、`＋ 添加` 这类还是文字符号，是这轮最明显的妥协
- **没有插画**：空态是文字符号 + 色块，不是插画
- **没有动效**：页面切换、卡片入场都是默认的，没有过渡动画
- **深色主题没走查**：配色定义了，但只在浅色下截图验证过
- 行程页仍是普通 `Column`（为了支持长按拖拽排序），行程很长时没有虚拟化

## 2026-11-16 · 第十轮：队友说「地图用不了」

### 起因

组员在群里反馈「从 GitHub 下的版本地图用不了」。先把事实一条条核对完，再动手：

- 仓库 `origin/main` = 本地 `HEAD`（`15e61e4`），推送早就成功了
- 仓库里**没有任何 APK**：`.gitignore:17` 排除 `dist/`
- 但 **GitHub Releases 里有 `v0.9`**，asset 就是 `app-debug.apk`（md5 `91d74b9d`，
  和本地 `dist/app-debug.apk` 一致）—— 所以组员拿到的确实是第九轮那版
- 那版 APK 本身没坏：Release 里的包能正常装上、能登录、能看行程

问题出在「地图」这件事被拆成了三块能力，而三块的门槛不一样：

| 能力 | 真正的前提 | 当时的表现 |
|------|-----------|-----------|
| 「地图」Tab 示意图 | 地点填了经纬度 | 种子数据里 4 个地点只有 1 个有 `mapLink` |
| 地点卡「地图」按钮 | `place.mapLink` 非空才渲染 | 3 个地点**根本没有按钮** |
| 搜店名带出评分 | 后端配 `PLANTOGETHER_AMAP_KEY` | 不配时只有一句「先手动填吧」 |

第一条和第二条咬在一起：`mapLink` 是纯手填字段，后端只存不生成。所以「有坐标但没手抄链接」
的地点就没有地图按钮 —— 队友看到一堆地点没有地图入口，自然判断成「地图坏了」。

### 改了什么

**1. 有坐标就自动生成地图链接**（`backend/src/main/kotlin/com/plantogether/trip/TripService.kt`）

`Place.toResponse()` 里原来直接 `mapLink = mapLink`，改成：

```kotlin
mapLink = mapLink?.takeIf { it.isNotBlank() } ?: autoMapLink(latitude, longitude, name)
```

```kotlin
private fun autoMapLink(latitude: Double?, longitude: Double?, name: String): String? {
    if (latitude == null || longitude == null) return null
    val encoded = URLEncoder.encode(name, StandardCharsets.UTF_8)
    return "https://uri.amap.com/marker?position=$longitude,$latitude&name=$encoded&coordinate=gaode&callnative=1"
}
```

三个要点：

- **读时生成，不写库** —— 老数据不用迁移，重启就生效
- **用户手填的链接永远优先**，只在空的时候才拼
- 没有坐标时依旧返回 `null`（不编造位置）

**2. 健康检查带上高德开关**（`backend/src/main/kotlin/com/plantogether/web/HealthController.kt`）

原来只返回 `{status, service}`，现在多一个字段：

```json
{"status":"ok","service":"plantogether-backend","amap":"off"}
```

`amap` 直接读 `AmapPoiService.configured`（即 `apiKey.isNotBlank()`）。

**3. 「服务器设置」连上就告诉你高德接没接**（`MainViewModel.kt` + `ServerSettingsDialog.kt`）

`ServerCheck.Ok` 加了一个 `amapOn: Boolean?` 字段，试连成功后按值追加一行：

- `true` → 「地图数据：已接好（能搜店名带出评分）」
- `false` → 「地图数据：这台服务器没配高德 Key，搜店名不可用，其他功能不受影响」
- `null`（老后端没这个字段）→ 不显示

这样队友不用等搜不出东西才来问。

**4. 「地图」Tab 列出缺坐标的地点**（`android/app/src/main/kotlin/com/plantogether/app/ui/MapTab.kt`）

新增 `unplotted`，列表底部多一块：

```
▍没有坐标的地点（1）
临时无坐标地点
补上经纬度（编辑地点时搜店名最快），它们就会出现在上图。
```

空态文案也从两行改成三行，直接告诉你去哪儿补坐标。

### 验证

- 后端 `compileKotlin` BUILD SUCCESSFUL；`GET /api/health` → `{"...","amap":"off"}`
- `GET /api/trips/3/places` 四个地点**全部**有 `mapLink`（三个是自动拼的，西湖断桥保留手填那条）
- App `compileDebugKotlin` / `assembleDebug` BUILD SUCCESSFUL
- 模拟器走查：
  - 详情页三个原本没按钮的地点，现在都有「地图」
  - 「地图」Tab 底部出现「没有坐标的地点（1）」（临时造了个无坐标地点验证，验完已删）
  - 服务器设置试连后显示「✓ 已连接到…」+「地图数据：这台服务器没配高德 Key…」
- 冒烟测试从 88 项扩到 **93 项**（新增「地图链接自动生成 / 健康检查高德开关」一节共 5 条：
  有坐标自动出链接、手填链接优先、没坐标不编造、健康检查免登录、健康检查带 amap 开关），全通过
- 清理：临时地点 id=257 已 DELETE，四个地点恢复原状

### 依赖变化

**无新增依赖。**

### 遗留

- 自动拼的是 `uri.amap.com/marker`，**默认用高德**。如果用户手机只装了百度地图，点开会走浏览器。
  要更聪明得在地点里存「用户偏好地图」，属于产品决策，这轮没做
- 高德 Key 仍未配，真实 POI 数据（评分/人均/营业时间）依然是假响应验证过的
- 示意图仍然不画真实路线，缺坐标的地点只列名字不列原因（比如「没填」和「只填了一个」没区分）

## 2026-11-16 · 第十一轮：在地图上选点

### 起因

用户反馈：「我在自己添加地点的时候无法通过地图选点」。

第十轮把「有坐标就自动出地图链接」补上了，但坐标本身还是得**手抄**——大多数人根本不知道自己
要去的地方是东经多少度。打开高德复制坐标再贴回来，是这一整条流程里最反人类的一步。

### 先验证，再动手

接地图最省事的办法是上高德/百度地图 SDK，但它要单独申请 SDK Key、要定位权限、APK 涨十几 MB，
而我们只需要「让人在地图上点一个位置」这一件事。于是先测「能不能自己拉瓦片」：

| 服务 | 结果 |
|------|------|
| `tile.openstreetmap.org` | ❌ `http=000`，12 秒超时（本机不可达） |
| `webrd01.is.autonavi.com`（`style=8`） | ✅ 200 / 16,635 字节 / 0.2 秒 |
| `wprd01.is.autonavi.com`（`style=7`） | ✅ 200 / 97,176 字节 / 0.2 秒 |

参数实测：`scl=1` → 256×256，`scl=2` → 512×512；`style=7` 是标准路网图，`style=8` 是卫星叠加。
选 **`style=7` + `scl=1` + 256px**，并下载了杭州西湖断桥的 `z=16 / x=54640 / y=26984` 瓦片看图，
确认「白堤」「断桥残雪」这些标注与真实地理吻合 —— 方案可行。

**结论：不接 SDK，自己拉瓦片 + Canvas 绘制。零权限、零新依赖。**

### 做了什么

**1. `data/MapTiles.kt`（新建）—— 瓦片的取与缓存**

```kotlin
private fun urlFor(z: Int, x: Int, y: Int): String {
    val host = hosts[Math.floorMod(x + y, hosts.size)]
    return "https://$host.is.autonavi.com/appmaptile" +
        "?lang=zh_cn&size=1&scl=1&style=7&x=$x&y=$y&z=$z"
}
```

- 三级取：**内存 → 磁盘 → 网络**。内存用 `LinkedHashMap(accessOrder = true)` 做 LRU，最多 96 张
- 解码用 `Bitmap.Config.RGB_565`：底图不需要高保真，省一半内存（96 张约 12MB）
- 磁盘缓存在 `cacheDir/map_tiles/{z}/{x}/{y}.png`，第二次打开同一片区域不再走网络
- 4 个镜像域名轮换（`wprd01`–`wprd04`），少撞限流
- `peek()` 是同步的内存查询 —— 拖动时每帧都要用，不能挂起

**2. `ui/MapPicker.kt`（新建）—— 地图对话框**

Web Mercator 投影自己算，四种换算各一个函数（`worldX` / `worldY` / `lngOf` / `latOf`），
`tileRange` 按当前视野算出要画哪些瓦片，`LaunchedEffect` 把缺的逐张拉回来。

交互上做了一个取舍：**准星钉在屏幕正中，地图跟着手指拖**，而不是「点一下地图、图钉再飞过去」。
理由是手指会挡住目标位置，缩放到街道级别时尤其明显。

其他细节：

- 跨 180 度经线时给 `dx` 补一个整圈（`± worldSize`），不然地图边上会空一条
- 缩放 3–18 级，切换时重置 `failedTiles` / `tileVersion`
- 加载中右上角转圈；拉失败**不重试**（网络烂时重试会打成死循环），只显示「底图没加载出来，检查一下网络」
- 底部实时显示当前中心点的经纬度（5 位小数），选完按 5 位小数回填

**3. `ui/ItineraryTab.kt` —— 地点编辑器接线**

纬度/经度那一行下面加一个 `TextButton("在地图上选点 ›")`。选点器自己是一个全屏 `Dialog`，
放在编辑器 `Dialog` **外面当兄弟节点**，不嵌在里面 —— 两层 Dialog 叠起来时下层会吃掉触摸事件。

回填时还多做了一件事：**清掉过期的自动地图链接**。

```kotlin
if (mapLink.contains("position=")) {
    mapLink = ""
}
```

因为坐标一变，之前自动拼的 `uri.amap.com/marker?position=老坐标` 就指错地方了。
机器拼的那种直接清掉交给后端重新生成，用户手填的链接不动。

**4. `backend/src/main/kotlin/com/plantogether/common/ApiExceptionHandler.kt` —— 顺手修的 404 bug**

走查时用 `GET /api/trips/3/places/5` 探接口，返回的是 `500 服务器出了点问题`。实际原因是我们
只实现了 `PUT/DELETE /places/{id}`，没有 `GET`，Spring 抛 `NoResourceFoundException` /
`HttpRequestMethodNotSupportedException`，全掉进了兜底 handler，把「路径写错了」说成「服务器出事故了」。

补了两个 handler：

```kotlin
@ExceptionHandler(NoResourceFoundException::class)
fun handleNoResource(ex: NoResourceFoundException) = ... 404 "没有这个接口：${ex.resourcePath}"

@ExceptionHandler(HttpRequestMethodNotSupportedException::class)
fun handleMethodNotSupported(ex: HttpRequestMethodNotSupportedException) = ... 405 "这个地址不支持 ${ex.method} 请求"
```

### 验证

- 瓦片方案先离线验证：断桥瓦片下载看图，地理对得上
- 后端 `compileKotlin` BUILD SUCCESSFUL；`GET /api/nope` → 404，`GET /api/trips/3/places/5` → 405
- App `compileDebugKotlin` / `assembleDebug` BUILD SUCCESSFUL
- 模拟器走查（`D:\PlanTogether\.tools\shots\`）：
  - `p2-editor.png`：地点编辑器里出现「在地图上选点 ›」
  - `p3-picker.png` / `p6-picker-final.png`：地图打开，准星落在西湖断桥，能看到街道和地名标注
  - 拖动：经度从 `120.14890` 变到 `120.14948` —— **当时我把这个当成正常了，其实这正是
    下面第十二轮修的那个 bug 的症状：`adb swipe` 只有一帧，而每帧都拿旧基准重算，
    所以只挪了 14 像素**
  - 缩放：连点两次「＋」，视野收紧到能看清「断桥残雪」「平湖秋月」
  - 回填：选点后纬度/经度变成 `30.25893 / 120.14932`，同时地图链接被清空
  - 保存后 `GET /api/trips/3/places` 拿到新坐标，`mapLink` 是后端按新坐标重新生成的
    （`position=120.14932,30.25893`）—— 整条链路闭合
- 冒烟测试 **93 项全通过**；单元测试 18 例全绿（本轮没动解析逻辑，只是确认没波及）
- 走查后把演示数据改回原坐标（西湖断桥 `30.2587 / 120.1489`）

### 依赖变化

**无新增依赖。** 瓦片用现有的 OkHttp 拉，用 `androidx.compose.foundation.Canvas` 画。

### 遗留

- 瓦片是高德公开服务，**为课程演示直连**；商用需走高德官方地图 SDK 授权
- 没有「按地名搜过去」的入口：现在打开地图要么落在已有坐标，要么落在全国视野（zoom 4）。
  接了高德 POI 之后可以把搜索结果显示在地图上，但这轮没做
- 断网时只有空白底图，坐标仍可拖取（这个行为是对的，只是没人会想在没有图的情况下选点）
- 瓦片没有做「预取相邻级别」，放大时会有短暂的空白块

---

## 2026-11-16 · 第十二轮：修「地图选点拖不动」

### 起因

第十一轮交付后，实测反馈：**「我点开地图选点无法拖动中心点选择其他地方」**。

### 根因

`android/app/src/main/kotlin/com/plantogether/app/ui/MapPicker.kt` 的拖动处理器长这样：

```kotlin
.pointerInput(zoom) {
    detectDragGestures { change, dragAmount ->
        change.consume()
        centerLng = lngOf(centerX - dragAmount.x).coerceIn(-180.0, 180.0)
        centerLat = latOf(centerY - dragAmount.y).coerceIn(-85.0, 85.0)
    }
}
```

`centerX` / `centerY` 是在 composition 里算出来的普通 `val`（`worldX(centerLng)` / `worldY(centerLat)`）。
而 `pointerInput` 的 key 只有 `zoom` —— 拖动过程中 `zoom` 不变，这个块**不会重建**，
闭包就一直握着「拖动开始那一帧」的旧中心点。

于是每一帧的计算变成「旧中心点 − 这一帧的位移」，而不是「当前中心点 − 这一帧的位移」：
位移不累积，永远回到原点附近抖一下。表现出来就是「点下去好像动了一点，然后就卡住了」。

回看第十一轮的走查数据：`adb shell input swipe` 只产生极少量移动事件，
经度只变了 `0.0006°`（zoom 15 下约 14 像素）—— 那正好是最后一帧的量，
当时被我当成「拖动生效」记录下来了，实际是 bug 的第一个证据。

### 改了什么

`MapPicker.kt` 里改成从 state 现读中心点：

```kotlin
.pointerInput(zoom) {
    detectDragGestures { change, dragAmount ->
        change.consume()
        // 必须从 state 现读中心点，不能用在 composition 里算好的 centerX / centerY
        val liveX = worldX(centerLng)
        val liveY = worldY(centerLat)
        centerLng = lngOf(liveX - dragAmount.x).coerceIn(-180.0, 180.0)
        centerLat = latOf(liveY - dragAmount.y).coerceIn(-85.0, 85.0)
    }
}
```

等价写法还有 `rememberUpdatedState(centerLng)`，但现读 state 更直白，少一层间接。

### 顺手修的两个显示问题

1. **地图画到标题上**：`Canvas` 不像 View 那样默认裁剪，首行瓦片的 `dstOffset.y` 是负数，
   会一路画到上方的标题和说明文字上，看起来像「标题被切掉了」。
   给地图 `Box` 加了 `.clipToBounds()`。
2. **Dialog 顶到状态栏下面**：`Dialog` 不经过 `Scaffold`，默认不会让开系统栏。
   给 `Surface` 加了 `.systemBarsPadding()`。

### 验证

- 拖动：起点 `34.00000 / 108.00000` → 一次 300px 拖动后 `11.93843 / 132.16558`
  （zoom 4 下 300px ≈ 26°，与投影计算相符），可以连续拖、位移正常累积
- 精确落点：拖到 `31.56585 / 118.93186`，截图确认准星落在长江下游、能看到南京/无锡/杭州等地名
- 缩放：连点「＋」到城市级别，瓦片正常加载（缓存目录 `cache/map_tiles/` 累计 413 张瓦片）
- 回填：点「用这个位置」后，编辑器里纬度变成 `31.56585`、经度变成 `118.93186`，地图链接清空
- 编译：`assembleDebug` BUILD SUCCESSFUL，APK 20,628,341 字节

### 依赖变化

**无新增依赖。**

### 遗留

- 这次只修了 `MapPicker.kt`。全项目另外只有 `ReorderablePlaceList.kt` 用了 `pointerInput`，
  它用的是 `dragOffset += amount.y` 累加，没有同样的问题（已核对）
- 拖动时地图没有惯性/回弹，松手就停 —— 简单但够用

## 2026-11-16 · 第十三轮：接上高德真实 Key，并把逆地理编码接进来

### 起因

用户自己在高德控制台申请到了「Web服务」类型的 Key，问「如果我想接高德我需要怎么接」。
上一轮（第七轮）已经把后端代理写好了，只是没配 Key 一直跑在 `configured=false` 的降级态。
这一轮把 Key 真正配进去，并把同一把 Key 的另一个能力（逆地理编码）接上。

### 配 Key 的过程

Key 只走环境变量 `PLANTOGETHER_AMAP_KEY`，**不写进 `application.yml`**（那个文件跟着 git 走）：

```
# 当前会话生效
$env:PLANTOGETHER_AMAP_KEY="你的Key"；gradle bootRun

# 长期生效（写进用户环境变量）
[Environment]::SetEnvironmentVariable('PLANTOGETHER_AMAP_KEY','你的Key','User')
```

配好之后 `GET /api/health` 从 `amap:"off"` 变成 `amap:"on"`，App 的「服务器设置 → 保存并测试」
会多出一行「地图数据：已接好（能搜店名带出评分）」。

真实链路验证（不是假响应）：`POST /api/auth/login` 拿 token →
`GET /api/poi/search?q=楼外楼&city=杭州` → 返回 3 条，`楼外楼(杭州西湖风景名胜区店)`
评分 4.6 / 人均 155.00 / 营业 10:30-14:00 16:30-20:30，经纬度 `30.250209,120.140723`。

### 新增：逆地理编码（经纬度 → 地址）

**后端**

- `poi/PoiDtos.kt` 新增 `ReverseGeocodeResult`：`address / province / city / district /
  township / street / businessArea / configured / message`，全部可空
- `poi/AmapPoiService.kt` 新增 `fun reverseGeocode(latitude: Double?, longitude: Double?, radius: Int = 200)`
  - 走 v3 的 `geocode/regeo`（v5 没有逆地理编码），`extensions=base` 只取
    `addressComponent` + `formatted_address`，不取 `all`（`all` 会多带道路交叉口和 POI 列表，白花流量）
  - 高德要求 `location=经度,纬度` 这个顺序，写反会落到地球另一头 —— 代码里用 `"%.6f,%.6f".format(Locale.US, longitude, latitude)`
  - 缓存按小数点后 4 位（约 11 米）合并，5 分钟内同一个点直接复用
  - 坐标缺失或越界返回 `{ configured: true, message: "坐标不合法" }`，**不是 400**
  - infocode 翻译复用搜索那套（10001-10004 = Key 无效，10020/10021/10029 = 配额用完）
  - 高德「没有内容」时返回空数组 `[]` 而不是空串，`clean()` 一并挡掉
- `poi/PoiController.kt` 新增 `GET /api/poi/regeo?lat=&lng=&radius=`，参数都是可空的
- `application.yml` 新增 `app.amap.regeo-endpoint`，同样可用 `PLANTOGETHER_AMAP_REGEO_ENDPOINT` 覆盖

**App**

- `data/ApiModels.kt` 新增 `ReverseGeocodeResult`，带两个计算属性：
  - `shortLabel`：拼「省 + 市 + 区 + 街道」，缺哪段跳哪段，全缺时退回整句 `address`
  - `hasContent`：没配 Key / 没查到时为 false，调用方据此整行不占地方
- `data/ApiService.kt` 新增 `GET api/poi/regeo`
- `ui/MapPicker.kt`：
  - `LaunchedEffect(centerLat, centerLng)` 里 **先 `delay(700)` 再查** —— 拖动过程中一直查会把配额烧光
  - 经纬度那行下面显示 `📍 广东省广州市南沙区横沥镇`（primary 色）；查的过程中显示「正在认这个位置…」
  - `onPick` 签名从 `(Double, Double) -> Unit` 改成 `(Double, Double, String?) -> Unit`，多回传一个地址
- `ui/ItineraryTab.kt`：接住第三个参数，**地址栏空着才填**，用户写过的绝不覆盖

### 验证

- 后端 `compileKotlin` BUILD SUCCESSFUL；`GET /api/poi/regeo?lat=23.0276&lng=113.121`
  → `{"address":"广东省佛山市禅城区祖庙街道鸿业新天地和苑兆祥公园","province":"广东省","city":"佛山市","district":"禅城区","township":"祖庙街道","street":"福宁路","businessArea":"祖庙","configured":true}`
- 未登录 → 401；缺参数、越界坐标 → 200 + `"坐标不合法"`（不是 500）
- App 走查（截图 `u1-regeo.png` / `u2-dragged.png`）：选点弹窗底部出现 `📍 广东省广州市南沙区横沥镇`；
  拖动后地址跟着变（`22.77264 / 113.46996`）；点「用这个位置」后编辑器地址栏自动填上同一句
- 单测 18 例全绿；冒烟 **93 → 103 项全通过**（新增逆地理编码 9 条断言）

### 依赖变化

**无新增依赖。** 逆地理编码是同一把 Key 的另一个 HTTP 接口，还是 `java.net.http.HttpClient`。

### 遗留

- 逆地理编码目前只用在「地图选点」。地点卡片上还没有显示「这是哪儿」，因为
  `Place.address` 本来就是用户自己填的，再叠一层高德地址反而啰嗦
- 没做「按地名搜过去」：选点里只能拖，不能输入「佛山祖庙」直接跳。要做的话得接
  `v3/geocode/geo`（正向地理编码），半小时的活
- 配额：现在一次选点停手算一次调用。如果以后给地点卡片也加自动地址，要把缓存 TTL 拉长

## 2026-11-16 · 第十四轮：输地名直接跳过去（正向地理编码）

### 起因

第十三轮把逆地理编码接上之后，用户在地图选点里报了一个别扭的地方：
**要定位到某个地方，只能在图上拖**。想加一个店，得先把地图拖到大致位置、再缩放、
再微调准星——比在地图上搜一次慢得多。

### 做了什么

**后端：`GET /api/poi/lookup`**

一次请求同时打两路高德，合并去重后返回：

- `v5/place/text`（POI）—— 有名的地方，带评分、坐标精确
- `v3/geocode/geo`（地理编码）—— 纯地址，能精确到门牌

两路各有盲区，先做了对照实测才定下合并规则：

| 输入 | POI | 地理编码 |
| --- | --- | --- |
| `北山街32号` | 钱江餐厅、坚匏别墅（地址恰好在这栋楼） | 门牌级 `120.148970,30.259449` |
| `西湖断桥` | 断桥残雪 4.9，坐标准 | 西湖**区**，偏 2 公里 |
| `西湖断桥`（不带 city） | — | **错到山东**：`山东省聊城市阳谷县西湖镇断桥` |

合并顺序：精确 geo（`level` 含「门」或「兴趣点」）→ POI → 粗糙 geo（村庄/区县，300 米内
已被覆盖的丢掉）。`distinctBy` 名字 + 3 位小数的坐标。

**顺带修掉的三件事**

1. `10021` 和 `10020` 被混成一句「今日配额已用完」。实际 `10021 CUQPS_HAS_EXCEEDED_THE_LIMIT`
   是每秒限流，等几秒就好；`10020 DAILY_QUERY_OVER_LIMIT` 才是当天用完。分开说之后
   才看清自己是被限流了，不是额度没了。
2. 报错结果被写进 5 分钟缓存 —— 碰上一次限流，接下来 5 分钟搜什么都显示同一条错误。
   改成只在 `poiIssue == null` 时写缓存。
3. 英文关键词全搜不到。高德把 `Starbucks` 正确匹配成「星巴克(岭南天地璟廷店)」，但
   我们的「字符重合度」筛子发现两者一个汉字都不重合，直接丢掉了。改成只在关键词含
   中文时才筛（`needsRelevanceCheck` 看 `0x4E00..0x9FFF`）。

**App：选点弹窗顶部搜索框**

- `OutlinedTextField` + 「搜」按钮，IME 上按搜索也能触发
- 结果浮层压在 Canvas 上（`Alignment.TopCenter`），最多 260dp 高，可滚动
- 每条：标题 + `★ 4.2` + 地址；geo 结果多一个「地址」小胶囊
- 点一条 → 按 `zoomFor` 跳过去（门牌/兴趣点 17 级，村庄/乡镇 15 级，区县 13 级，省市 10 级）
- 跳完自动触发逆地理编码，底部那行 `📍 …` 跟着更新

**搜索为什么要带城市**

第一版没带 `city`，搜 `KFC` 返回的是**北京西铁营万达广场店**——高德全库排序跟这趟行程
没关系。现在传行程目的地；目的地空着（「还没定去哪」）时，用地图当前视野反查到的城市兜底。

### 验证

- 后端 6 组关键词实测：纯地址、景点、地名+城市、乱搜、英文品牌、无城市，结果都符合预期
- 模拟器走查：`v1-picker-search.png`（搜索框）、`v2-typed.png`、`v3-results.png`（北京店，
  修复前）、`v4-city-results.png`（广州 8 家肯德基）、`v5-jumped.png`（跳到花城大道，
  底部认出「广东省广州市天河区冼村街道花城大道」）、`v6-backfilled.png`（回填编辑器）
- 单测 18 例全绿
- 冒烟 103 → **113 项全通过**（新增 10 条，含「纯地址靠地理编码命中」「搜不到不报 500」）

### 依赖变化

无新增。地理编码走已有的 `java.net.http.HttpClient`。

### 遗留

- 搜索结果不显示距离。用户在一个陌生城市搜「KFC」时，8 家店哪家近只能靠地址自己判断
- 没做历史记录 / 联想输入
- 配额：输入时不会自动搜，只有点「搜」或按搜索键才发请求（避免每敲一个字烧一次配额）
- 地图当前视野反查城市要等 700ms 防抖，快速拖动后立刻点搜索可能用到上一个城市

---

## 2026-11-16 · 第十五轮：地图页换成真地图，图钉不再挤成一坨

### 起因

「地图」页签一直是自研的**示意图**：只把有经纬度的地点按相对位置画成点和线。
它的信息量约等于「序号对不对」—— 看不出地点在城市的哪儿，附近有什么街道、湖、地标，
也没法拖、没法缩。用户看到真地图渲染出来之后立刻指着说：**①②③④ 挤在一起，看不清哪个是哪个。**

那两个点（西湖断桥、楼外楼）实际只隔 600 米，在「装下所有地点」的视野里必然重叠。
这不是 bug，是「全貌视图」和「精确位置」两个需求天生冲突。放大能分开，可用户要看的恰恰是全貌。

### 做了什么

**新文件 `ui/TripMap.kt`**（约 430 行）

| 部分 | 做法 |
| --- | --- |
| 底图 | 复用 `data/MapTiles.kt`，和选点器共用同一份内存/磁盘缓存，零 SDK 零权限 |
| 投影 | Web Mercator 自己算（`worldX/worldY/lngOf/latOf`），与选点器同一套公式 |
| 视野 | `fitViewport()` 反推「哪个 zoom 能让所有地点刚好落进视口」，留 25% 边距 |
| 交互 | `detectDragGestures` 平移 + 右侧 `＋/－/全`；`detectTapGestures` 选图钉 |
| 点选 | 按「离哪个最近且在 30px 内」判定，不要求精确命中那个小圆 |

**图钉碰撞避让 —— 这一轮的重点**

```
raw（屏幕坐标）
  → 30px 贪心聚类
  → 单点簇：原样
  → 多点簇：沿质心均匀摊开一圈（半径 20f + (n-2)*6f）
      └ 从摊开位置拉一条 1.5px 半透明细线连回真实位置
```

这里有个**必须踩过的坑**：绘制和点选必须用**同一份摊开后的坐标**。
如果只画的时候摊开、`detectTapGestures` 还按原始坐标判定，点了会选中别人的图钉 ——
图上明明点的是 2 号，高亮的却是 3 号。所以坐标统一由 `spreadMarkers()` 算出来，
`Canvas` 画它、点击也查它，二者不可能不一致。

**`MapTab.kt` 改造**

- 顶部从 `SchematicMap` 换成 `TripMap`
- 底部列表的「打开地图 ›」改成「导航 ›」（更符合它其实会跳高德 App 的行为）
- 选中态的说明文字跟着改（「已选中「X」，点列表里另一条可以换」）
- 地图不可用（`failedTiles`）时给「N 张底图没加载出来，检查一下网络 + 重试」

`SchematicMap.kt` 保留但**不再被任何地方引用**，留给以后做「小尺寸缩略图」用；
已在 README 目录树里标注「旧的示意图画布（已不再被 MapTab 使用）」。

### 验证

- 图钉编号 `1`、`2` 与下方列表严格对应（之前误画成 `0`、`1`，已修）
- 三个挤在西湖边的图钉（断桥 / 楼外楼 / 灵隐寺）摊开后编号清晰可读，连线指回真实位置
- 点图钉 `4`（河坊街）→ 列表第 4 行变色；点列表第 2 行 → 地图上高亮移到楼外楼
- 拖动、`＋/－`、`全` 均正常；瓦片从 `cache/map_tiles/` 复用，不重复下载
- 单测 18 例全绿；冒烟 **113 项全通过 / 0 失败**
- 走查截图：`m1-open.png`、`m2-map.png`、`m3-maparea.png`（修好编号后）、
  `m4-selected.png`、`m5-pintap.png`、`m5-pins-zoom.png`（摊开效果放大图）

### 顺带说明

- 摊开**只影响显示**，经纬度没被改动，存进后端的是真实坐标
- 视野随「地点集合」变化自动重算（`fitKey` 变化时才动），用户手动拖过之后不会被强行拉回
- 图钉用 `rememberUpdatedState` 传进点击闭包，避免闭包捕获旧坐标

### 依赖变化

无新增。仍然是 `Canvas` + 已有的 OkHttp 缓存。

### 遗留

- 拖动没有惯性
- 图钉只显示编号，不显示名字（缩到街道级时名字会互相压）
- 没做「按天筛选图钉」（4 个地点还好，20 个地点的行程会想看「只看 D2」）
- 地图当前视野不会持久化，退出再进回到「装下所有地点」的初始视野

## 2026-11-16 · 第十六轮：打一个「组员装完就能用」的包

### 起因

上一轮解释完「APK 能下载但体验和你不一样」之后，用户选了方案 B：

> 「b做法怎么样？暂时不想花钱搞服务器，但是我也想他们有一样的使用体验」

穷举下来只有三条路：A 组员手动填地址（每次换网络都要教一遍）、B 把地址烧进 APK、
C 部署到服务器（要花钱）。B 是唯一能做到「装完打开就能用」又不花钱的。

### 为什么不是简单地改 `DEFAULT_BASE_URL`

最粗暴的做法是把 `ApiClient.DEFAULT_BASE_URL` 改成 `http://10.252.149.89:8080/`。没这么做是因为：

- `10.252.149.89` 是 DHCP 分配的校园网地址，**换网络就变**，改一次要重打包、重发一次
- 组员可能和用户不在同一个网络（有人在家、有人用流量），一个地址兜不住
- 调试时（模拟器 + `adb reverse`）反而需要 `127.0.0.1`，写死就把自己堵死了

### 做成了什么

**打包期**（`android/app/build.gradle.kts`）

- `versionCode` 1 → **15**、`versionName` `"1.0"` → **`"0.15"`**（十五轮迭代一直没动过版本号）
- `buildFeatures` 加 `buildConfig = true`（不加的话 `BuildConfig` 类根本不生成）
- 新增 `buildConfigField("String", "BAKED_BASE_URL", ...)`，值来自
  `-Pplantogether.defaultBaseUrl=http://a:8080,http://b:8080`，**支持逗号分隔多候选**

**运行期**（`data/ApiClient.kt`）

```kotlin
val bakedBaseUrls: List<String> = BuildConfig.BAKED_BASE_URL
    .split(',').mapNotNull { normalizeBaseUrl(it) }.distinct()

val initialBaseUrl: String get() = bakedBaseUrls.firstOrNull() ?: DEFAULT_BASE_URL
val hasBakedBaseUrl: Boolean get() = bakedBaseUrls.isNotEmpty()

suspend fun probeBaseUrl(): String? {
    val candidates = (bakedBaseUrls + DEFAULT_BASE_URL).distinct()
    for (candidate in candidates.take(4)) {
        val ok = withTimeoutOrNull(1_800) {
            runCatching { buildApi(candidate).health() }.isSuccess
        } ?: false
        if (ok) return candidate
    }
    return null
}
```

`baseUrl` / `api` 的初值都从 `initialBaseUrl` 来（不再是硬编码的 `DEFAULT_BASE_URL`）。

**启动链**（`ui/MainViewModel.restoreSession()`）优先级从高到低：

1. 用户在「服务器设置」里存过的地址
2. 烧进去的候选地址，逐个探活，谁先答话用谁
3. 都不通 → 保持第一个候选（让错误信息指向真正试过的地址，而不是静默换成同样连不上的 `127.0.0.1`）

探活有 `1_800ms` 超时、最多试 4 个，最坏情况启动多等 7 秒；实际同 WiFi 下是毫秒级。

**「恢复默认」的行为改了**：以前回到写死的 `127.0.0.1`，现在回到 `ApiClient.initialBaseUrl`
（烧过地址的包就回到那个地址），语义从「回到开发机」变成「回到出厂设置」。

**设置弹窗**（`ui/ServerSettingsDialog.kt`）：装的是带地址的包时，多显示一行灰字
「这个包装机时自带服务器地址（…、…），打开时会自动挑一个通的。连不上说明对方电脑没开或换了网络。」
普通调试包不显示这行。

**打包脚本**（新增 `scripts/build-for-team.ps1`）

四步：① 找本机 IPv4（跳过 VMware 虚拟网卡，**把 Radmin VPN 这类 VPN 地址排到后面**，
让「同一 WiFi」那个地址成为第一候选）② 逐个探活 `/api/health`，只留通的 ③ 传给 gradle
④ 复制到 `dist/` 并打印地址清单。

只写地址排序这一段的原因：第一次跑的时候 Radmin 的 `26.161.98.176` 被排在前面，
组员如果只是同一 WiFi，第一个候选会白等 1.8 秒超时。排序后正确了。

### 验证

| 场景 | 结果 |
|------|------|
| 模拟器装带地址的包、**不执行** `adb reverse` | 登录页底部显示 `http://10.252.149.89:8080/`，登录成功，行程列表正常 |
| 设置弹窗 | 显示「这个包装机时自带服务器地址（…、…）」+「当前生效：http://10.252.149.89:8080/」 |
| 第一个候选指向死地址 `10.255.255.1` | 自动回落到第二个 `10.252.149.89`，登录页显示的也是后者 |
| `BuildConfig.java` 生成物 | `BAKED_BASE_URL = "http://10.252.149.89:8080,http://26.161.98.176:8080"` |
| APK dex 抽检 | `BAKED_BASE_URL`、两个 IP 都能在 `classes3.dex` / `classes5.dex` 找到 |

顺带确认：本机三个防火墙 profile 全是 `State OFF`，不需要额外放行 8080；
`Get-NetTCPConnection -LocalPort 8080` 的 `LocalAddress` 是 `::`（监听所有网卡，不是只监听回环）。

### 依赖变化

无新增。

### 遗留

- **地址是编译期烧进去的**：用户换网络 / IP 变了就必须重跑 `build-for-team.ps1` 重发。
  想彻底解决要么部署服务器（方案 C），要么让 App 支持「扫描局域网找后端」（更复杂，收益不大）。
- 探活最多试 4 个候选、每个 1.8 秒，网络很差时启动会慢几秒。
- 还没解决「组员的电脑和用户不在同一网络、也没装 Radmin」的情况 —— 那种只能填地址或走服务器。
- 高德 Key 仍在对话中公开过，需要用户自行作废重发。

---

## 2026-11-16 · 第十七轮：部署到一台一直开着的服务器

### 起因

第十六轮把后端地址烧进了 APK（方案 B），组员装完就能用 —— 但有两个躲不开的毛病：

1. **地址是 DHCP 分配的**。用户换网络、路由器重新分配 IP，包就废了，得重新打包重新发。
2. **依赖用户电脑开机**。用户合上电脑、断网、休眠，组员全都用不了。

用户的原话是「b做法怎么样？暂时不想花钱搞服务器，但是我也想他们有一样的使用体验」，
看到这两个问题后改主意：**「还是方案c吧」**。

这一轮不写功能，只做「让它能长期跑在别人的机器上」该有的东西。

### 做了什么

#### 1. 生产配置（`application-prod.yml`，新文件）

开发用的 `application.yml` 一个字没动 —— 它带着便利的默认值（H2 文件库、明文 JWT 占位串），
留着是对的。生产走 `--spring.profiles.active=prod`，覆盖成：

| 项 | 生产值 | 为什么 |
|----|--------|--------|
| `server.port` | `${PORT:8080}` | 云平台普遍用 `PORT` 环境变量指定端口 |
| `server.shutdown` | `graceful` | 收到 SIGTERM 先处理完手上的请求再退，systemd 重启时不掐断正在写的请求 |
| `spring.datasource.url` | `jdbc:h2:file:${PLANTOGETHER_DB_PATH:./data/plantogether}` | 数据目录可指定，方便挂载卷/备份 |
| `app.jwt.secret` | `${PLANTOGETHER_JWT_SECRET:}` | **默认空**，强制从环境变量注入 |
| `spring.jpa.properties.hibernate.format_sql` | 不开 | 生产日志别刷屏 |

#### 2. 启动前拒绝不安全的配置（`ProductionConfigCheck.kt`，新文件）

生产模式下 JWT 密钥用开发那串占位串 = 任何人都能伪造别人的登录态。所以加了启动前检查：

```kotlin
object ProductionConfigCheck {
    fun verifyOrFail(profile: String? = System.getenv("SPRING_PROFILES_ACTIVE"),
                     secret: String? = System.getenv("PLANTOGETHER_JWT_SECRET")) {
        val isProd = profile.orEmpty().split(',').any { it.trim().equals("prod", ignoreCase = true) }
        if (!isProd) return
        // 空 / 占位串 / 短于 32 字节 -> 抛 IllegalStateException，进程起不来
    }
}
```

**这里踩了个坑，值得记下来**：第一版做成 `@Component` + `@PostConstruct`，
结果 `JwtService` 的构造函数先执行，`Keys.hmacShaKeyFor(空串)` 直接抛
`io.jsonwebtoken.security.WeakKeyException: The specified key byte array is 0 bits...`，
用户看到的是一大段 jjwt 堆栈，根本不知道是自己没配密钥。

改成在 `main()` 里、`runApplication` **之前**调用：

```kotlin
fun main(args: Array<String>) {
    // 生产模式下先校验密钥，再启动 Spring —— 顺序反了就只会看到 jjwt 的一堆堆栈
    ProductionConfigCheck.verifyOrFail()
    runApplication<PlanTogetherApplication>(*args)
}
```

三种错误配置的实测输出：

| 情况 | 输出 |
|------|------|
| 不设 `PLANTOGETHER_JWT_SECRET` | `启动被拒绝：生产模式必须设置 PLANTOGETHER_JWT_SECRET 环境变量。` + 生成命令 |
| 还是开发占位串 | `启动被拒绝：PLANTOGETHER_JWT_SECRET 还是开发用的占位串，换成一个真随机值。` |
| 太短（`short`） | `启动被拒绝：PLANTOGETHER_JWT_SECRET 太短了（当前 5 字节，至少要 32 字节 / 256 位）。` |
| 正常（64 字节） | `生产模式配置检查通过（JWT 密钥 64 字节）` + `Tomcat started on port 18081` |

#### 3. Dockerfile（可选，但写了）

多阶段构建：`eclipse-temurin:21-jdk` 编译 → `eclipse-temurin:21-jre` 运行。

- 先只 `COPY gradle gradlew settings.gradle.kts build.gradle.kts gradle.properties` 再跑
  `./gradlew --no-daemon --version`，让依赖层进缓存 —— 改源码不用重新下依赖
- 运行阶段建非 root 用户 `app`
- `HEALTHCHECK` 打 `/api/health`，容器平台能据此判活
- `ENTRYPOINT` 带 `-XX:MaxRAMPercentage=75`，容器里别按宿主机内存算堆

#### 4. 部署手册（`docs/Deployment.md`，新文件）

11 节，从「买哪台机器」写到「上线前必改三件事」。几个要点：

- **国内服务器用「IP + 端口」访问不需要备案**（备案只管域名 + 80/443），开机就能用
- systemd unit 带 `Restart=always`，进程挂了自动拉起来
- 两层放行缺一不可：云控制台安全组 + 机器上的 `ufw`，排查顺序写在手册里
- 停机备份只需要拷 `data/` 目录（H2 文件库）

#### 5. 打包脚本支持指定服务器（`build-for-team.ps1 -Server`）

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-for-team.ps1 -Server http://47.xx.xx.xx:8080
```

给了 `-Server` 就跳过本机 IP 探测，只探一次指定的 `/api/health`；**连不上直接报错中止**，
不让你发一个装了就废的包。

### 验证

| 场景 | 结果 |
|------|------|
| `compileKotlin` / `bootJar` | BUILD SUCCESSFUL |
| 生产模式 + 无密钥 | 拒绝启动，中文提示带生成命令 |
| 生产模式 + 占位串 | 拒绝启动 |
| 生产模式 + 5 字节密钥 | 拒绝启动，提示当前长度 |
| 生产模式 + 64 字节密钥，`PORT=18081` | 正常启动，`/api/health` 返回 `{"status":"ok",...,"amap":"on"}` |
| 生产模式下访问 `/api/poi/regeo`（未登录） | 401（鉴权正常） |
| `build-for-team.ps1 -Server <通的地址>` | 探活 OK → BUILD SUCCESSFUL → `dist/app-debug.apk` md5 `63252a1eaaafd9e29a5eb34f01ff55d9` |
| `build-for-team.ps1 -Server http://10.255.255.1:8080` | 正确报「连不上 …。先确认服务器上的服务起来了、安全组放行了 8080。」并中止 |
| `build-for-team.ps1`（不带 -Server，老路径） | 仍正常，仍打印「同一 WiFi / Radmin / 手动填」那段提醒 |

`openssl` 在本机不存在，生成密钥用：
`python -c "import base64,os;print(base64.b64encode(os.urandom(48)).decode())"`

### 依赖变化

无新增。Dockerfile 用的是公开镜像，不影响 Gradle 构建。

### 遗留

- **服务器还没买**。这一轮只把「部署需要的东西」做齐了，实际上线还需要用户去开一台机器。
- H2 文件库在并发写多的时候会锁，几个人用没事，真做产品要换 PostgreSQL。
- `ddl-auto: update` 在生产的风险已经写进手册（改了字段名不会帮你迁移），目前靠 H2 的话
  建议在改 schema 前先备份 `data/`。
- 没有 HTTPS。走 `http://IP:8080` 意味着流量在公网上是明文（JWT 也一样）。
  要好就得买域名 + 证书，那就绕回备案了。
- 高德 Key 仍在对话中公开过，需要用户自行作废重发。

---

## 2026-11-16 · 第十八轮：真的部署到服务器上了

### 起因

第十七轮把「部署需要的东西」做齐了，但服务器还没买。这一轮把它跑起来了：

- 腾讯云轻量应用服务器，广州，2核4G/60GB，Ubuntu 24.04.4 LTS，到期 2026-12-16
- 公网地址 `http://114.132.180.202:8080`

### 过程中的四件事

#### 1. root 密码登不进去

用户给的是 root 密码，`ssh root@...` 一直是 `Permission denied (publickey,password)`。
用 paramiko 逐个试用户名才找到答案：**这台实例只有 `ubuntu` 能密码登录**，root 被禁。

```python
for u in ['ubuntu', 'lighthouse', 'admin', 'root']:
    # ubuntu -> LOGIN OK，其余全是 AuthenticationException
```

腾讯云的 Ubuntu 镜像都是这样，不是密码错了。

#### 2. 装 JDK 21

```bash
sudo apt-get install -y openjdk-21-jre-headless   # 得到 openjdk 21.0.13
```

用的 `jre-headless` 不是 `jdk` —— 生产只跑不改编译，省 200MB。

#### 3. H2 数据库文件被建成了 root 所有

第一次手动试跑我用 `sudo bash -c 'java -jar ...'`，H2 在 `/opt/plantogether/data/`
创建了 `plantogether.mv.db`，owner 是 **root**。后来交给 systemd（`User=ubuntu`）跑，
数据库直接是只读的，注册账号报 500：

```
org.h2.jdbc.JdbcSQLNonTransientException: The database is read only; SQL statement:
insert into users (created_at,display_name,email,password_hash,id) values (?,?,?,?,default) [90097-232]
```

修法：停服务 → 删掉那个 data 目录 → 用 `ubuntu` 重建 → 重启。

**教训：手动试跑也要用最终跑服务的那个用户身份**，否则会产生 root 拥有的文件。
更彻底的做法是试跑前就 `sudo -u ubuntu`。

#### 4. `pkill -f app.jar` 把 ssh 会话自己杀了

写完 systemd unit 后我想先干掉手动跑的 java 进程，用了
`pkill -f 'java -jar /opt/plantogether/app.jar'`。结果 ssh 那条命令的命令行里**也含** `app.jar`
字样，pkill 把自己的 ssh 会话一起干掉了 —— 表现是命令直接返回 `[exit: -1]`，什么都没输出，
systemd unit 也没装上去（`ls /etc/systemd/system/plantogether.service` 不存在）。

**教训：远程执行别用 `pkill -f`，改用 `systemctl restart`。**

### 最终落地的配置

`/etc/plantogether.env`（`chmod 600`，root 所有）：

```
PLANTOGETHER_JWT_SECRET=<64 字节 base64 随机串>
PLANTOGETHER_AMAP_KEY=0b36a2ffd653fa37a04a70e2688e570b
PLANTOGETHER_DB_PATH=/opt/plantogether/data/plantogether
PORT=8080
```

`/etc/systemd/system/plantogether.service`：

```ini
[Service]
Type=simple
User=ubuntu
WorkingDirectory=/opt/plantogether
EnvironmentFile=/etc/plantogether.env
Environment=SPRING_PROFILES_ACTIVE=prod
ExecStart=/usr/bin/java -XX:MaxRAMPercentage=60 -Xss512k -jar /opt/plantogether/app.jar
Restart=always
RestartSec=5
NoNewPrivileges=true
PrivateTmp=true
ProtectSystem=full
ProtectHome=read-only
ReadWritePaths=/opt/plantogether
```

`enabled` + `Restart=always` —— 开机会自启，进程挂了 5 秒后自己拉起来。

### 验证

| 项 | 结果 |
|----|------|
| `curl http://114.132.180.202:8080/api/health`（从本地电脑，走公网） | `{"status":"ok","service":"plantogether-backend","amap":"on"}` |
| 延迟（连打三次） | 0.021s / 0.023s / 0.018s |
| `GET /api/trips` 未登录 | 401 |
| 注册账号 | 返回 token，userId=1 |
| 高德 POI（服务器上的真 Key） | `q=楼外楼&city=杭州` 返回 2 条，评分 4.6 / 4.4 |
| SSE 未登录 | 401（鉴权正常） |
| `systemctl is-enabled plantogether` | `enabled` |
| 内存占用 | java RSS **376 MB**，整机用了 1.2G / 3.6G |
| `scripts/seed-demo.ps1 -Base http://114.132.180.202:8080` | 灌好演示数据，行程 id=1，邀请码 `53AB166C` |
| 新 APK 装到模拟器 | 登录页显示 `http://114.132.180.202:8080/`，demo 账号登录成功，行程详情正常 |

### 顺手改的脚本

- `scripts/seed-demo.ps1` 加 `-Base` 参数（默认还是 `http://127.0.0.1:8080`），
  这样能直接把演示数据灌到服务器上，不用手动 curl。
- `scripts/build-for-team.ps1` 上一轮已经加了 `-Server`，这轮就是用它打的包：
  `-Server http://114.132.180.202:8080` → `dist/app-debug.apk` md5 `2a6744b17c146e602d3a13cfed9186bc`。

### 依赖变化

无新增。服务器上只装了 `openjdk-21-jre-headless`。

### 遗留

- **没有 HTTPS**。走 `http://114.132.180.202:8080`，流量和 JWT 在公网都是明文。
  要 HTTPS 就得域名 + 证书 + 备案，目前不做。
- **H2 文件库**。几个人用没问题，并发写多了会锁。
- **`ddl-auto: update`**。改字段名不会自动迁移，动 schema 前要先备份 `data/`。
- **到期 2026-12-16**，忘了续费就停。
- 服务器上还跑着 Caddy（占用 80 端口）和 Hermes agent 进程（约 228MB），
  都不是我们的，没动它们。
- 高德 Key 仍在对话中公开过，需要用户自行作废重发。

## 2026-12-18 · 第十九轮：品牌 Logo 与「进入界面」重做

### 起因

前十八轮功能已经齐了，但第一眼还是「能用的课程作业」：

- 启动页只有一行 PlanTogether 字 + 一个转圈，没有品牌感；
- 桌面图标还是模板的蓝底白图钉（`#1E88E5`），和 App 里的青绿设计系统对不上；
- 登录页只是「绿方块里写个 P」，表单、按钮、页脚都还是默认 Material 长相；
- 首页/行程详情的信息全靠平铺，没有视觉重心。

这一轮只动外观与进入体验，**不改后端、接口、数据库和业务逻辑**。

### 1. 新品牌标志：路线图钉

「一个白色地图图钉，钉头里一条从起点弯向终点的路线，终点用暖杏色点亮」——
对应产品名 Plan（路线）+ Together（一起）+ 旅行的目的地。

- `res/drawable/ic_brand_mark.xml`：青绿渐变圆角方块 + 图钉，用于启动页与登录页
- `res/drawable/ic_brand_pin.xml`：透明底白色图钉，放在青绿渐变头图上
- `res/drawable/ic_launcher_foreground.xml`：重画的图钉前景（缩到 0.84 落在自适应图标安全区）
- `res/drawable/ic_launcher_background.xml`：青绿渐变 + 柔光
- `res/drawable/ic_launcher_monochrome.xml`：Android 13+ 主题图标用的单色图钉
- `res/drawable/ic_splash_icon.xml`：Android 12+ 系统启动画面专用圆形徽章（避免被系统圆边裁掉）

### 2. 启动 / 进入界面

- **冷启动窗口**：`values/themes.xml` 与 `values-night/themes.xml` 把 `windowBackground`
  换成暖米色底 + 居中 Logo（深色模式换深夜底色），不再白屏一闪
- **Android 12+ 系统 SplashScreen**：`values-v31` / `values-night-v31` 配好
  `windowSplashScreenBackground` 与 `windowSplashScreenAnimatedIcon`（圆形徽章）
- **Compose 启动页重做**（`AppSplash`）：品牌标志带轻微呼吸动效，背后两圈光环；
  背景用柔光圆 + 虚线路线呼应；下方 `PlanTogether` + 标语 + 细进度环 + 底部 `PLAN · TOGETHER · GO`
- **登录页重做**（`LoginScreen`）：
  - 顶部 Logo 74dp + PlanTogether 字标 + 标语，成为「进入界面」的视觉中心
  - 登录 / 注册改成胶囊分段开关
  - 密码框加「显示 / 隐藏」切换
  - 主按钮换成青绿渐变 + 软投影的 `PrimaryButton`
  - 服务器地址收进安静的胶囊条
  - 背景加柔光圆和虚线路线；登录、注册、加载、报错逻辑原样保留

### 3. 全 App 的视觉统一

- **Theme.kt**：新增 `BrandColors` / `BrandHeroBrush`；圆角整体放大一档（10/14/18/24/30dp）；
  标题字重与字号层次收紧，正文行高放宽
- **UIKit.kt**：
  - `AppCard` 加一层很轻的暖色投影，白卡片从米色纸底浮起来
  - `DestinationBadge` 改柔和渐变底
  - `EmptyState` 图标底改渐变，文字居中
  - 新增 `BrandMark` / `BrandPin` / `PrimaryButton`
- **首页（行程列表）**：顶部做成青绿渐变品牌头图（Logo + 字标 + 「更多」胶囊 +
  大标题 + 名额信息 + 白色「＋ 新建行程」主按钮）；顺手补上 `statusBarsPadding`，
  标题不再贴着状态栏。行程卡片加角色高亮胶囊与右侧圆形箭头，未读红点保留
- **行程详情**：顶部行程信息卡换成渐变封面（目的地徽章、日期、人数、邀请码、新动态），
  页签从下划线 Tab 改成可横滑的胶囊，选中实心青绿；未读圆点在选中页签上换成暖杏色
- **新建行程**：补 `WindowInsets.safeDrawing` 安全区，顶部加小 Logo，主按钮换 `PrimaryButton`

### 验证

| 项 | 结果 |
|---|---|
| `gradle -p android assembleDebug -Pplantogether.defaultBaseUrl=http://114.132.180.202:8080` | BUILD SUCCESSFUL |
| 版本号 | `versionCode 16` / `versionName 0.16` |
| `gradle -p android testDebugUnitTest` | 18 个用例全部通过 |
| 模拟器 API 37 安装新版 | 登录页新 Logo、标题、分段开关、密码显示切换正常 |
| 用 demo 账号登录 | 行程列表渐变头图、两张行程卡片正常；打开杭州 Demo 详情，渐变封面 + 胶囊页签正常 |
| 新建行程页 | 安全区/按钮/Logo 正常 |
| 深色模式 | 登录页、行程列表均正常（渐变头图固定配白字） |
| 冷启动 | 系统圆形徽章 Splash（Android 12+ 路径）→ Compose Logo 呼吸启动页衔接正常 |
| 应用信息页图标 | 新圆形青绿图钉徽章正常显示 |

截图在 `.tools\shots\ui-*.png`、`splash3-*.png`（本地验证用，不进源码包）。

### 依赖变化

无新增依赖。图标全部是手写 VectorDrawable，不引入图标库或图片资源。

### 遗留

- 自绘的线条装饰（虚线路线）在小屏或横屏下不会自适应调整构图，但不会遮挡内容；
- 其它页签（地图 / 链接 / 讨论 / 投票 / 清单 / 预算）沿用第九轮的设计系统，
  这次共享组件升级会自动继承圆角和投影，但未逐屏重排；
- launcher icon 需要在真机桌面看最终裁切效果（模拟器是圆形遮罩，已确认正常）。

## 2026-12-18 · 第二十轮：行程主页改成「快捷入口」大卡片

### 起因

行程详情顶部的横滑胶囊页签实际有 7 个（行程 / 地图 / 链接 / 讨论 / 投票 / 清单 / 预算），
一屏只能看到五六项，`预算` 还会被挤出屏幕。用户希望像参考图那样：
**把选项做成一张张大色块，点一下再进入对应页面**，而不是一排小页签挤在顶部。

### 做了什么

- **行程详情分两层**（`TripDetailScreen.kt`）：
  - 默认进入「行程主页」（`activeModule = -1`）：顶栏仍是 返回 / 行程名 / 成员 / 更多，
    下面依次是渐变行程封面、`快捷入口` 标题、大卡片网格；整页支持下拉刷新
  - 点任意卡片后，整屏只显示对应功能（仍复用原有的 `ItineraryTab` / `MapTab` 等，
    业务逻辑零改动）；顶栏标题变成功能名（如「预算」），左上角按钮变成「‹ 总览」，
    同时隐藏「成员 / 更多」，避免在功能页里显乱
  - 加 `BackHandler`：功能页按系统返回键先回「行程主页」，在主页再按才退出行程
- **新增 `TripModules.kt`**（手写，无新依赖）：
  - **六张等大的渐变大卡片**（2 列 × 3 行）：行程（青绿）、地图（蓝）、链接（紫）、
    讨论（玫红）、投票（琥珀）、清单（绿）——和参考图一样的大色块 + 白色线性图标 + 大字标签
  - 每张卡片带：左上角图标、右上角圆形箭头、底部标题 + 实时摘要
    （如「4 个地点」「4 个地点已定位」「2 条收藏」「2 条发言」「1 个进行中」「已完成 1 / 3」）；
    未读的模块在标题旁显示暖杏色小圆点（沿用原来的未读映射）
  - **预算**保留为同一色系的通栏大卡片（正好六张方块之后凑成一屏节奏，也避免 7 张
    放两列落单）；摘要显示「已计划 ¥755 · 目标 ¥2000」
  - 7 个线性图标全部用 `Canvas` 在 24×24 网格上手绘（路线、地图、链接、气泡、
    投票勾选、清单、¥ 硬币），圆头描边，白色；不引图标库、不用位图
  - 卡片尺寸用 `aspectRatio(1.2f)`，比纯正方形略扁，常见手机上六个入口一屏看全；
    内边距/图标尺寸按窄屏收紧，小屏也不会挤掉标题
- **视觉延续第十九轮**：卡片圆角 28dp、渐变底色 + 两团柔光、柔和同色投影；
  三张已实现的大卡片（首页/行程封面/快捷入口）同一套语言

### 验证

| 项 | 结果 |
|---|---|
| `gradle -p android assembleDebug -Pplantogether.defaultBaseUrl=http://114.132.180.202:8080` | BUILD SUCCESSFUL |
| 版本号 | `versionCode 17` / `versionName 0.17` |
| `gradle -p android testDebugUnitTest` | 18 个用例全部通过 |
| 模拟器 API 37 安装新版，demo 账号进入杭州行程 | 行程主页：封面 + 六张渐变卡片一屏可见，底部预算横幅可滑动到 |
| 点击「预算」卡片 | 进入预算页，顶栏「‹ 总览 预算」，原有预算内容完整 |
| 系统返回键 | 从预算页回到行程主页（不是直接退出整个行程） |
| 点击「行程」卡片 | 进入行程页，顶栏「‹ 总览 行程」，原有地点列表/添加按钮完整 |
| 底部预算横幅 | 显示实时摘要「已计划 ¥755 · 目标 ¥2000」 |

截图：`.tools\shots\ui-overview2.png`、`ui-overview-bottom.png`、`ui-module-budget.png`、`ui-module-itinerary.png`。

### 依赖变化

无新增依赖。新增一个源码文件 `android/app/src/main/kotlin/com/plantogether/app/ui/TripModules.kt`。

### 遗留

- 七张卡片按 2 列排列时最后一张单独成行会落单，因此预算做成通栏横幅；如果之后想要
  8 张同尺寸方块，可以再加一张「成员与邀请」卡片（本轮未加，保持用户说的「六个」）。
- 功能页内不再显示「成员 / 更多」；需要邀请成员、导出、编辑行程信息或查看成员时，先点「‹ 总览」。
  刷新不受影响，功能页内仍可下拉刷新或从总览的「更多」里点刷新。

## 2026-12-18 · 第二十一轮：快捷入口改成柔和纯色

### 起因

用户看完第二十轮后反馈：大色块可以，但想要**柔和纯色**——不要高饱和渐变和装饰光圈。

### 做了什么（`TripModules.kt`）

- 六张卡片从「高饱和渐变 + 两团白色光圈」改成**低饱和柔和纯色便签风**：
  - 行程 薄荷 `#D6EFE8` / 墨 `#0E5E5A`
  - 地图 雾蓝 `#DCE8FB` / 墨 `#2753A3`
  - 链接 淡紫 `#E9E1F9` / 墨 `#5537A8`
  - 讨论 浅玫 `#F8DFE6` / 墨 `#9A3050`
  - 投票 杏黄 `#FAEDD4` / 墨 `#8A5A10`
  - 清单 豆绿 `#D8F0E0` / 墨 `#17694C`
  - 预算 柔和桃 `#FBE4D9` / 墨 `#96432A`（通栏横幅同样改纯色）
- 全部去掉 `Brush.linearGradient` 和 `ModuleBackdrop`（白光圈）：卡片就是一块干净的纯色
- 文字、图标、右上角箭头改用同系深色「墨色」，图标和箭头放在半透明白色小瓷片里；
  摘要文字透明度调到 68%，在浅底上依然看得清
- 投影从 10dp 收到 8dp，阴影颜色也换成同系墨色的低透明度，整体更轻
- 深色模式自动适配：底色用「墨色 26% 叠在暗底上」，文字换成浅色同系墨；
  未读小圆点改用主题的 secondary，深浅两种主题都看得见
- `TripModule` 的 `start / end` 字段换成语义更清楚的 `surface / ink`

### 验证

| 项 | 结果 |
|---|---|
| `gradle -p android assembleDebug -Pplantogether.defaultBaseUrl=http://114.132.180.202:8080` | BUILD SUCCESSFUL |
| 版本号 | `versionCode 18` / `versionName 0.18` |
| `gradle -p android testDebugUnitTest` | 18 个用例全部通过 |
| 模拟器 API 37 浅色 | 六张柔和纯色卡片 + 预算横幅正常；一屏仍能看全六个入口 |
| 模拟器 API 37 深色 | 卡片变成深色同系底 + 浅墨字，标题/摘要可读 |

截图：`.tools\shots\ui-overview-soft.png`、`ui-overview-soft-bottom.png`、`ui-overview-soft-dark.png`。

### 依赖变化

无。只改了 `TripModules.kt` 一处配色/字段和版本号。

## 2026-12-18 · 第二十二轮：所有快捷方块统一墨绿色底

### 起因

用户反馈：以浅色背景为例，所有方块都用那个墨绿色当底色——不要再每张一个颜色。

### 做了什么（`TripModules.kt`）

- 去掉 `TripModule` 的 `surface / ink` 字段和整套多色配色表，改成三个统一常量：
  - `TileGreen = #0E5E5A`（上一版「行程」卡片用的那个墨绿色）
  - `TileCream = #F7FAF4`（暖白文字 / 图标）
  - `TileChip = 12% 白`（图标、箭头背后的半透明小瓷片）
- **六张等大的快捷入口方块 + 预算通栏横幅全部用同一个墨绿色底**，没有渐变、没有光圈；
  图标、标题用暖白，摘要用 72% 暖白；未读小圆点用暖杏色 `#FFD28C`
- 投影也统一换成墨绿色的低透明度，8dp 轻轻浮起
- 不再按深浅主题换卡片颜色：深色模式下仍是同一套墨绿底 + 暖白字（仅页面背景按主题变暗）
- 布局、尺寸、图标、点击跳转逻辑完全没变（一屏仍可见全部六张卡片）

### 验证

| 项 | 结果 |
|---|---|
| `gradle -p android assembleDebug -Pplantogether.defaultBaseUrl=http://114.132.180.202:8080` | BUILD SUCCESSFUL |
| 版本号 | `versionCode 19` / `versionName 0.19` |
| `gradle -p android testDebugUnitTest` | 18 个用例全部通过 |
| 模拟器 API 37 浅色 | 六个方块 + 预算横幅均为同一墨绿色 `#0E5E5A`，暖白标题/摘要/图标清晰 |
| 模拟器 API 37 深色 | 墨绿卡片 + 暖白字仍正常可读 |

截图：`.tools\shots\ui-overview-green.png`、`ui-overview-green-bottom.png`、`ui-overview-green-dark.png`。

### 依赖变化

无。只改 `TripModules.kt` 的配色和版本号。

## 2026-12-18 · 第二十三轮：按用户要求改回柔和纯色多色版

### 起因

第二十二轮把方块统一成墨绿色后，用户发来第二十一轮的浅色截图，说「改回这种」。
也就是回到**低饱和多色柔和纯色**（薄荷 / 雾蓝 / 淡紫 / 浅玫 / 杏黄 / 豆绿 + 桃子色预算横幅），
而不是统一墨绿。

### 做了什么

- `TripModules.kt` 从 `693ff65`（第二十一轮）原样恢复：
  - `TripModule` 重新带上 `surface / ink`（浅色底 + 同系深色墨字）
  - 六张卡片的柔和纯色与墨色、预算桃子色、`isSystemInDarkTheme()` 深色模式适配全部回来
  - 布局、尺寸、图标、跳转逻辑不变
- 版本号升到 `versionCode 20` / `versionName 0.20`
- 同步更新 README 的「快捷入口」说明和截图引用；第二十二轮的墨绿版本作为历史保留在提交记录里

### 验证

| 项 | 结果 |
|---|---|
| `gradle -p android assembleDebug -Pplantogether.defaultBaseUrl=http://114.132.180.202:8080` | BUILD SUCCESSFUL |
| 版本号 | `versionCode 20` / `versionName 0.20` |
| `gradle -p android testDebugUnitTest` | 18 个用例全部通过 |
| 模拟器 API 37 浅色 | 与用户提供的截图一致：六张柔和多色卡片 + 桃子色预算横幅 |

### 依赖变化

无。

## 2026-12-18 · 第二十四轮：行程封面加城市地标小景（杭州·西湖等 7 城）

### 起因

用户希望在行程主页上面的卡片（顶部封面）加一点城市元素：比如杭州就加西湖的元素；
程序面向短期出行，小地方没有标志性建筑就不加，大城市有标志性建筑可以加。

### 做了什么

- 新增 `CityLandmarks.kt`：`CityLandmark` 白名单 + `landmarkForDestination(destination)` +
  `CityLandmarkArt(...)`，全部是 Canvas 手绘小景，没有引入图片或新依赖
  - 杭州 → 西湖：暖金太阳与光晕、垂柳、两只飞鸟、五层雷峰塔、断桥拱、水纹、荷叶、粉色荷花
  - 北京 → 天坛祈年殿；上海 → 东方明珠与天际线；广州 → 广州塔（小蛮腰）与江水
  - 西安 → 大雁塔与城墙、飞雁；武汉 → 黄鹤楼与蛇山江水；成都 → 熊猫与竹子
- `TripDetailScreen.kt` 的 `TripHeader`：右上角留白处放 `CityLandmarkArt`（82dp × 80dp），
  不挡标题、日期和人数/角色胶囊；胶囊行从 `Row` 换成 `FlowRow`，人多时自动换行
- 未命中白名单（莫干山、千岛湖、乌镇、空白等）**什么都不画**，保留原来的虚线路线背景
- 匹配规则：中文别名按包含，英文拼音按整词/去掉空格撇号后精确匹配；
  `xianggang` 不会因为前缀误中 `xian`
- 新增 `CityLandmarksTest.kt` 4 个用例覆盖映射、小地方不配图、拼音防误伤

### 验证

| 项 | 结果 |
|---|---|
| `gradle -p android testDebugUnitTest assembleDebug`（带默认 baseUrl） | BUILD SUCCESSFUL |
| 单元测试 | 22 个全部通过（原 18 + 新增 4） |
| 版本号 | `versionCode 21` / `versionName 0.21` |
| 模拟器 API 37 实机 | 依次预览杭州/北京/上海/广州/西安/武汉/成都七城小景；莫干山不画，回退虚线 |
| 布局 | 杭州 Demo 封面人数 2 人 + 创建者胶囊仍单行，小景在右上角不挡字；其它城市同样正常 |
| 临时数据 | 预览用 scratch 行程 id=4 已 `DELETE`，demo 账号仍只有原 2 个行程 |

截图：`.tools\shots\ui-lm-final-hangzhou.png`；七城预览 `lm-*.png`。

### 依赖变化

无。只新增 `CityLandmarks.kt` 及测试，改了 `TripDetailScreen.kt`、版本号、README。

## 2026-12-18 · 第二十五轮：城市地标小景扩到 17 城

### 起因

用户问「可以再多一些城市吗」。首批 7 城（杭州、北京、上海、广州、西安、武汉、成都）不变，
继续按「有明确城市标志才画、小地方不硬凑」的白名单原则新增 10 城。

### 新增的 10 个城市（`CityLandmarks.kt`）

| 城市 | 地标小景 | 可选别名 / 拼音 |
|---|---|---|
| 重庆 | 洪崖洞层叠吊脚楼、暖色灯窗、明月星星 | 重庆 / chongqing / 洪崖洞 |
| 天津 | 天津之眼摩天轮、海河桥拱、A 字支架 | 天津 / tianjin / 天津之眼 / 津门 |
| 南京 | 明城墙垛口、重檐城楼、秦淮画舫、梅花 | 南京 / nanjing / 金陵 / 夫子庙 / 秦淮河 |
| 苏州 | 粉墙黛瓦、园林月洞门、亭子与竹 | 苏州 / suzhou / 姑苏 / 拙政园 / 虎丘 |
| 长沙 | 爱晚亭朱柱重檐、枫叶、灯笼 | 长沙 / changsha / 星城 / 爱晚亭 / 岳麓山 |
| 哈尔滨 | 圣索菲亚教堂洋葱顶、十字架、拱窗 | 哈尔滨 / harbin / 冰城 / 圣索菲亚 / 索菲亚教堂 |
| 青岛 | 栈桥回澜阁、海鸥、海浪 | 青岛 / qingdao / 岛城 / 栈桥 / 五四广场 |
| 厦门 | 世茂双子帆塔、小帆船 | 厦门 / xiamen / 鹭岛 / 鼓浪屿 / 世茂海峡 |
| 桂林 | 漓江象鼻山、水月洞、竹筏 | 桂林 / guilin / 象鼻山 / 漓江 |
| 拉萨 | 红山布达拉宫：白宫两翼、红宫、金顶、之字石阶 | 拉萨 / lhasa / 布达拉宫 / 日光城 |

- 新增暖珊瑚色 `ArtCoral`，画朱漆柱、红宫等暖色细节；继续只用 Canvas 手绘，没有新依赖
- 统一带夕阳/光晕 + 水面或地面线条的小景语言；画幅仍为 82dp × 80dp 的右上角留白
- `CityLandmarkArt` / `landmarkForDestination` / `TripHeader` 布局逻辑未变
- 在 `CityLandmarksTest.kt` 新增两个测试：第二批次城市名与拼音映射、别名（如洪崖洞、
  天津之眼、姑苏、鹭岛、布达拉宫、象鼻山）能命中正确枚举
- 版本号升到 `versionCode 22` / `versionName 0.22`；README 城市清单同步更新

### 验证

| 项 | 结果 |
|---|---|
| `gradle -p android testDebugUnitTest assembleDebug`（带默认 baseUrl） | BUILD SUCCESSFUL，无编译警告 |
| 单元测试 | 24 个全部通过（原 22 + 新增 2） |
| 设备版本 | `versionCode=22` / `versionName=0.22` |
| 模拟器 API 37 实机 | 重庆、天津、南京、苏州、长沙、哈尔滨、青岛、厦门、桂林、拉萨 10 城逐张预览正常 |
| 回归 | 首批 7 城与「莫干山不画」未受影响；临时预览行程 id=5 已删除，demo 账号仍是原 2 个行程 |

截图：`.tools\shots\lm2-sheet.png`（十城联络表）；各城原图 `lm2-chongqing.png` 等；放大细节 `lm2-guilin-crop.png`、`lm2-lhasa-crop.png`。

### 依赖变化

无。仅改 `CityLandmarks.kt`、`CityLandmarksTest.kt`、版本号、README、Change_Log。

## 2026-12-18 · 第二十六轮：地标小景补齐全部 34 个省级行政区（35 幅）

### 起因

用户反馈「再加多，保证起码每个省份都要有」。在第二十五轮 17 城（覆盖 16 个省级行政区）基础上，
补齐到 23 省 + 5 自治区 + 4 直辖市 + 2 特别行政区，共 34 个省级行政区，全部都有代表画面。

### 做了什么（`CityLandmarks.kt`）

- `CityLandmark` 枚举新增 18 项（35 项 / 34 个省级行政区；南京 + 苏州同属江苏）：
  | 省级行政区 | 画面 | 代表城市/地标 |
  |---|---|---|
  | 河北 | 赵州桥大拱、两小拱、栏杆与芦草 | 河北 / 石家庄 / 赵州桥 |
  | 山西 | 恒山峭壁上的悬空寺三殿与细木柱 | 山西 / 太原 / 大同 / 悬空寺 |
  | 内蒙古 | 草地上的蒙古包、羊群与流云 | 内蒙古 / 呼和浩特 / 呼伦贝尔 |
  | 辽宁 | 沈阳故宫大政殿：红墙重檐金瓦与白石台基 | 辽宁 / 沈阳 / 盛京 |
  | 吉林 | 长白山天池、雪岭与岳桦林 | 吉林 / 长春 / 长白山 |
  | 安徽 | 黄山奇峰、云海与迎客松 | 安徽 / 合肥 / 黄山 |
  | 江西 | 赣江边滕王阁三层绿瓦朱柱 | 江西 / 南昌 / 滕王阁 |
  | 河南 | 龙门石窟卢舍那大佛、头光与伊水 | 河南 / 郑州 / 洛阳 / 龙门石窟 |
  | 海南 | 椰林、沙滩、海浪与贝壳 | 海南 / 三亚 / 海口 |
  | 贵州 | 黄果树瀑布水帘、水潭与观景亭 | 贵州 / 贵阳 / 安顺 / 黄果树 |
  | 云南 | 大理崇圣寺三塔、苍山雪帽与洱海 | 云南 / 昆明 / 大理 / 洱海 |
  | 甘肃 | 敦煌鸣沙山、月牙泉与月泉阁 | 甘肃 / 兰州 / 敦煌 / 月牙泉 |
  | 青海 | 青海湖、雪山与油菜花田 | 青海 / 西宁 / 青海湖 |
  | 宁夏 | 贺兰山下的西夏王陵夯土陵塔 | 宁夏 / 银川 / 西夏王陵 |
  | 新疆 | 天山雪峰、天池与云杉 | 新疆 / 乌鲁木齐 / 天山天池 / 喀什 |
  | 香港 | 维多利亚港天际线（中银、IFC）、红帆船与灯影 | 香港 / hongkong / xianggang / 维多利亚港 |
  | 澳门 | 大三巴牌坊：石阶、立面、三角楣十字架 | 澳门 / macau / 大三巴 |
  | 台湾 | 台北 101 竹节塔身、裙楼与祥云 | 台湾 / 台北 / 高雄 / 台北101 |
- 原有 16 个条目也补了省名/拼音别名（如 广东 guangdong、江苏 jiangsu、山东 shandong、济南 jinan 等），
  保证 34 个省级行政区名本身都能直接命中；每个条目的别名见 `cityLandmarkAliases`。
- 新增 `ArtLake = #93D9E2`（湖水/海面）；新增辅助函数 `daliPagoda()`、`xiaTomb()`；
  其余 18 个 `drawXxx()` 全部是 Canvas 手绘，没有图片、没有新依赖。
- **口径说明**：输入省名、省会或别名里的城市/地标，展示该省级行政区的代表画面；
  部分地标不在省会（如 安徽 → 黄山、山东 → 栈桥、广西 → 桂林象鼻山），因此输入省会时看到的是全省代表画面。
  未列入别名的小地方（莫干山、千岛湖、乌镇等）仍不画，保留虚线路线。
- 清理了容易误伤的别名：香港别名里的「九龙」已去掉（避免把重庆九龙坡误认成香港）；
  `xianggang` 从原来「不会误中 xian」的测试改为合法映射到香港，仍保证 `xianning` 等未知词不命中。

### 测试（`CityLandmarksTest.kt`，8 个用例）

- 新增「34 个省级行政区每个都有且各有不同画面」「18 个新城的省会/地标/拼音别名」两个用例；
  枚举总数断言为 35，江苏仍分别命中南京城墙/苏州园林；小地方 no art、拼音整词匹配回归保留。
- 单元测试合计 26 个全部通过（解析 18 + 地标 8）。

### 验证

| 项 | 结果 |
|---|---|
| `gradle -p android testDebugUnitTest assembleDebug`（带默认 baseUrl） | BUILD SUCCESSFUL，无编译警告 |
| 单元测试 | 26 个全部通过 |
| 版本号 | `versionCode 23` / `versionName 0.23` |
| 模拟器 API 37 实机 | 以省名逐一预览新增 18 个省级行政区（河北…台湾），封面小景全部正常、不挡文字 |
| 回归 | 前两批 17 城未受影响；demo 账号仍是原 2 个行程（临时预览行程 id=6 已 DELETE） |

截图：`.tools\shots\lm3-sheet-a.png`（河北/山西/内蒙古/辽宁/吉林/安徽）、
`lm3-sheet-b.png`（江西/河南/海南/贵州/云南/甘肃）、`lm3-sheet-c.png`（青海/宁夏/新疆/香港/澳门/台湾）；
原图 `lm3-*.png`。

### 依赖变化

无。改 `CityLandmarks.kt`、`CityLandmarksTest.kt`、版本号、README、Change_Log。

## 2026-12-18 · 第二十七轮：按体验评价修触控、术语、地图与预算表述

依据 `D:\PLAN DS评价工作区\PlanTogether-体验评价.md` 逐条斟酌。取舍原则：
**能直接改好的交互/文案问题立即修；需要新数据模型或新业务的大改（真实记账、垫付结算）不硬做，
先把文案改成不误导。** 用户之前选定的柔和纯色多色卡片、青绿品牌头图、手绘地标小景全部保留。

### 改了什么

| 评价里的问题 | 本轮处理 | 涉及文件 |
|---|---|---|
| 危险操作与次要按钮太小、样式不统一 | 行程卡四个操作、清单编辑/删除、投票各操作、讨论删除、地图「导航 ›」都保证 ≥44dp 高点击区；地图 ＋/－/全 38→48dp，补读屏描述；图钉命中 30px→26dp | `ItineraryTab.kt`、`ChecklistTab.kt`、`DecisionsTab.kt`、`DiscussionTab.kt`、`MapTab.kt`、`TripMap.kt` |
| 删发言/删选项/取消投票可能误触且没有说明 | 讨论删除、投票删除选项、取消投票都新增二次确认 AlertDialog，讲清不可恢复/会移除什么；确认键红色，取消键中性 | `DiscussionTab.kt`、`DecisionsTab.kt` |
| 「决策」和「投票」混着叫，暗号/看点评等词不统一 | 用户可见的决策全部改「投票」（已出结果、设为结果、发起新投票、取消投票）；「暗号」→「邀请码」、「看点评」→「查评价」、「复制店名」→「复制地点名」、「去哪里看这家店」→「看看大家怎么说」、关键词改为「怎么样」 | `DecisionsTab.kt`、`TripDetailScreen.kt`、`ItineraryTab.kt`、`ExternalLookup.kt`、`TripModules.kt` |
| 预算看起来像真实花费 | 改名为「地点预算合计（计划）」「按天预算」「地点预算明细」，底部说明明确不是实际支出、不记录付款与结算；**未新增**账本/垫付/结算功能 | `BudgetTab.kt` |
| 地图图钉挤、小、看不出一天和路线 | 图钉放大并加阴影/白环；按天固定 7 色配色（深色可配白字）；同一天按顺序画白底彩色路线；图例与列表编号同色；选中图钉加外环；重叠摊开半径/间距按 dp 计算 | `TripMap.kt`、`MapTab.kt` |
| 次要文字太淡、进度条末端有孤立圆点 | 次级文字透明度深色 0.76→0.92、浅色 0.68→0.90；暖色强调 `#D2694C`→`#A8442E`；进度条 `gapSize = 0.dp` + `drawStopIndicator = {}` 去掉末端圆点 | `TripModules.kt`、`theme/Theme.kt`、`BudgetTab.kt`、`ChecklistTab.kt`、`DecisionsTab.kt` |
| 卡片太高、一屏内容少；大字号会挤坏排版 | 便签比例 1.2→1.3；系统字号映射限制在 85%–130%；顶栏标题固定 19sp；卡片摘要字号随着系统字体受控放大 | `TripModules.kt`、`theme/Theme.kt`、`TripDetailScreen.kt` |
| 进入功能页回来滚动位置丢失 | 行程主页滚动状态提升到 `TripDetailScreen`，进出功能页不重置 | `TripDetailScreen.kt` |

另外顺手修正了行程主页地图摘要里的「按天」措辞和预算说明，保持与功能页一致。

### 没有做什么

- **没有实现真实的支付/垫付/AA 结算账本**：评价里提到的「费用明细像流水、没有实际花费」根源是数据模型只有地点计划预算；
  本轮明确文案为计划预算，不改后端表结构和接口，避免半套账本误导用户。
- 没有引入任何图片、图标库、地图 SDK 或新依赖；所有地图连线与配色都是 Canvas + 现有 Compose。
- 没有改已有柔和纯色多色方案、地标小景、品牌 Logo 与启动页。

### 验证

| 项 | 结果 |
|---|---|
| `gradle testDebugUnitTest assembleDebug`（带服务器默认地址） | BUILD SUCCESSFUL |
| 单元测试 | 26 个全部通过（解析 18 + 地标 8） |
| 版本号 | `versionCode 24` / `versionName 0.24` |
| 模拟器 API 37 | 行程主页顶/底（字号、对比度、卡片高度）；地图页（按天配色、路线、图例、放大按钮）；行程页（查评价、上移下移等）；预算页（新标题、进度条无末端圆点、说明）；投票页及删除选项/取消投票确认框；清单页及删除确认框；讨论页及删除确认框；链接页均正常 |
| 交互回归 | 进入功能页后系统返回保留概览滚动位置；1.5 倍系统字号下概览无横向溢出（标题按设计省略号）；深色模式正常 |
| 数据清理 | demo 账号仍为原 2 个行程，无临时预览数据 |

截图：`.tools\shots\r27-list.png`、`r27-overview.png`、`r27-overview-bottom.png`、`r27-overview-retained.png`、
`r27-map.png`、`r27-itinerary.png`、`r27-budget.png`、`r27-vote.png`、`r27-vote-dialog.png`、
`r27-vote-cancel-dialog.png`、`r27-checklist.png`、`r27-checklist-dialog.png`、`r27-discussion.png`、
`r27-discussion-dialog.png`、`r27-links.png`、`r27-font15.png`、`r27-dark.png`。

## 2026-12-19 · 第二十八轮：修复「只能创建一个行程」/ 新建行程点创建没反应

### 问题

测试反馈：账号成功创建一个行程后，再点「新建行程」并点「创建行程」没有反应，像是每个账号只能建一个。
检查公网后端与数据库：没有「一个账号只能创建一个行程」的限制；`tripRepository.save(trip)` 每次都会新建一条，
`listTrips()` 也是把 owned + joined 全部返回。问题在客户端。

### 根因与修复

- `MainViewModel.createTrip()` 成功后把 `_createState` 设为 `CreateState.Success`，成功页面的回调只是
  `navController.popBackStack()`，没有把状态改回 `Idle`。
- 再次进入 `CreateTripScreen` 时 `LaunchedEffect(createState)` 立刻看到上一次残留的 `Success`，
  马上执行 `onDone()` 弹栈，新建页面刚出现就被关掉，所以看起来是「点创建没反应」。
- `CreateTripScreen.kt` 改为：消费到 `Success` 后先 `viewModel.resetCreateState()`，再 `onDone()`；
  另加 `DisposableEffect(viewModel) { onDispose { viewModel.resetCreateState() } }`，
  用系统返回键或手势离开新建页时也清掉状态，避免上一次的报错/加载态残留到下一次。
- 不改后端、接口、数据库；不改其他页面。版本升到 `versionCode 25 / versionName 0.25`，重新打出内置公网地址的 APK。

### 验证

| 项 | 结果 |
|---|---|
| `gradle testDebugUnitTest assembleDebug`（带公网默认地址） | BUILD SUCCESSFUL |
| 单元测试 | 26 个全部通过（解析 18 + 地标 8） |
| 版本号 | `versionCode 25` / `versionName 0.25` |
| 模拟器 API 37 | 用已有一个行程（`Hangzhou`）的 `tester01` 登录 0.25：首次新建 `FixCheck25` 成功回到列表；再次点「新建行程」仍停留在新建页；继续创建 `FixCheck25B` 成功，列表显示 3 个行程 |
| 数据清理 | API 删除两个临时回归行程后，`tester01` 只剩原来的 `Hangzhou` 行程 |

截图：`.tools\shots\r28-start.png`、`r28-tester01-list.png`、`r28-create-open.png`、`r28-after-create1.png`、
`r28-create-second-open.png`、`r28-after-create2.png`。
