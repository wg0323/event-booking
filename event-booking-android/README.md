# event-booking-android（Evenro Android 客户端 · P0 阶段 1）

Kotlin + Jetpack Compose + Material 3 单 Activity 客户端，覆盖阶段 1「发现与订阅」：启动引导、注册登录与邮箱验证、忘记密码、兴趣/城市引导、首页、活动列表、搜索与筛选、活动详情（含票档摘要与订阅）、主办方主页、我的订阅（提醒设置/取消/撤销）、通知中心、我的与基础资料编辑。

接口严格遵循 `docs/phase1-api-contract.md`，视觉 token 与组件沿用 `design/event-booking/` 静态稿与 `docs/ui-baseline.md`。

## 环境要求

- JDK 17
- Android SDK（`platforms;android-36`、`build-tools;36.0.0` 及以上），SDK 路径写入工程根目录 `local.properties`（不入库）：

  ```properties
  sdk.dir=D\:\\Android\\Sdk
  ```

- 首次构建需联网下载 Gradle 9.6.0 发行版与 Maven 依赖（Google Maven / Maven Central）

## 版本基线（已实测通过）

| 组件 | 版本 |
| --- | --- |
| Gradle Wrapper | 9.6.0（`gradlew.bat` / `./gradlew`） |
| Android Gradle Plugin | 9.5.0（启用内置 Kotlin，无需 `kotlin-android` 插件） |
| Kotlin / Compose 编译器插件 / Serialization 插件 | 2.3.21 |
| KSP | 2.3.16 |
| Hilt | 2.61（`hilt-android` + `hilt-android-compiler` via KSP） |
| Compose BOM | 2025.09.00（Material3 1.3.2） |
| compileSdk / targetSdk / minSdk | 36 / 36 / 26 |

> 说明：初选 Compose BOM 2026.12.00 与 navigation 2.10.2 时，AAR 元数据要求 `compileSdk >= 37`，而本机仅安装 android-36/36.1，故统一固定到兼容 compileSdk 36 的稳定版本组合（见 `gradle/libs.versions.toml`）。

## 构建与运行

```bash
cd event-booking-android

# Debug 构建（默认网关 http://10.0.2.2:8080，模拟器访问宿主机）
./gradlew.bat assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk

# 单元测试
./gradlew.bat testDebugUnitTest
# 报告：app/build/reports/tests/testDebugUnitTest/index.html
```

### 修改网关地址

调试包网关基址为 `BuildConfig.GATEWAY_BASE_URL`，默认 `http://10.0.2.2:8080`（Android 模拟器访问宿主机 `127.0.0.1:8080`）。两种修改方式：

1. 构建时通过 Gradle 属性覆盖（不改代码，推荐）：

   ```bash
   ./gradlew.bat assembleDebug -PgatewayBaseUrl=http://192.168.1.10:8080
   ```

   若使用真机联调，还需把该主机地址加入 `app/src/debug/res/xml/network_security_config.xml` 的明文白名单（目前白名单仅 `10.0.2.2`、`localhost`、`127.0.0.1`）。

2. 直接修改 `app/build.gradle.kts` 中 `debugGatewayBaseUrl` 的默认值。

Release 构建默认 `https://api.evenro.example.com` 且禁止任何明文 HTTP（`app/src/main/res/xml/network_security_config.xml` 为全量拒绝，debug 源集覆盖为本地白名单）；`allowBackup=false`，并声明 `data_extraction_rules` 与 `fullBackupContent`（`backup_rules.xml`）全量排除。

## 网络与安全约定

- 统一响应解包 `Result{code,message,data,traceId}`，HTTP 错误体解析 `code/message` → 用户可读文案（`ErrorMapper`）。
- `GatewayInterceptor` 自动处理：
  - 已登录时对非匿名认证接口附加 `Authorization: Bearer <accessToken>`；
  - 所有 `POST/PUT/PATCH` 自动补齐 `Idempotency-Key`（UUID）与 `Content-Digest: sha-256=:<Base64(SHA-256(原始 body 字节))>:`，并缓存/重发请求体字节；
  - 业务接口返回 401 时发出会话失效事件，根导航清理 DataStore 会话并跳转登录页（带「登录已过期」提示）。
- `SessionManager`（DataStore `evenro_session`）持久化 access/refresh token 与用户缓存；`AppPreferencesStore`（DataStore `evenro_prefs`）记录 3 页引导完成状态。
- 登录前意图（订阅/通知/订阅列表等）存入 `PendingNavigationStore`，登录成功后自动恢复跳转。

## 工程结构（单模块 `:app`，包结构按 core / feature 分层）

```
app/src/main/java/com/evenro/eventbooking/
├─ app/                  # MainActivity、EvenroApp(NavHost)、AppRoutes、AppViewModel、NavigationDepsViewModel
├─ core/
│  ├─ common/            # UiText、SubmitState、Formatters、Validators、EventFilter/EventQueryBuilder、PagingMerge、RouteResolver、PendingNavigationStore、CatalogFilterStore
│  ├─ data/              # Auth/User/Catalog/Subscription/Notification Repository（接口 + 默认实现）
│  ├─ datastore/         # SessionManager(SessionSource)、AppPreferencesStore
│  ├─ designsystem/      # theme（EvenroColors/EvenroType/EvenroShapes/EvenroTheme）、component（按钮/输入/卡片/状态/弹层/底部导航）
│  ├─ model/             # 领域模型、分类/城市/国家常量、RuleCatalog
│  └─ network/           # ApiEnvelope、ApiExecutor、GatewayInterceptor、Idempotency/ContentDigest、api/、dto/
├─ di/                   # AppModule、NetworkModule（Retrofit/OkHttp/Hilt 绑定、@IoDispatcher）
└─ feature/
   ├─ splash/            # Splash + 启动分流（引导/登录/兴趣/首页）
   ├─ onboarding/        # 3 页引导、选择兴趣（6 选 3）、选择城市/国家
   ├─ auth/              # SignIn / SignUp / VerifyEmail / ResetPassword
   ├─ home/              # 首页（热门/分类/近期热门、下拉刷新、心形订阅）
   ├─ events/            # 活动列表（即将开始/往期、分页、重试）
   ├─ search/            # 搜索（350ms 防抖、热门搜索、结果计数、空态/清除）
   ├─ filters/           # 筛选（分类多选、时间、城市、价格、重置/应用并返回数量）
   ├─ eventdetail/       # 活动详情（票档摘要、订阅切换、取消/结束态、阶段 2 购票提示）
   ├─ organizer/         # 主办方主页（About/Events、订阅者数、订阅管理）
   ├─ subscriptions/     # 我的订阅（活动/主办方、提醒设置半屏层、取消/撤销）
   ├─ notifications/     # 通知中心（未读/历史、全部已读、单条已读、routePath 跳转、分页、下拉刷新）
   └─ profile/           # 我的（统计、入口、退出登录）、编辑资料基础版
```

说明：采用**单模块**以降低构建复杂度与编译时间；包内按 feature/core 组织，依赖方向为 `app → feature → core`，feature 之间不直接依赖（共享的筛选条件通过 `core.common.CatalogFilterStore`、登录态通过 `core.datastore.SessionSource`、订阅数据通过 `core.data` 仓库），Route（有状态）与 Screen（无状态纯函数）分文件存放，导航集中在 `app` 的 `EvenroApp`。

## 阶段 1 范围与约定

- 底部导航固定四栏：首页 / 日历 / 附近 / 我的；**日历、附近置灰且不可点击**（阶段 3 恢复）。
- 活动详情「立即购票」按钮保留，点击提示「阶段 2 开放」，不跳转不存在的页面；已取消/已结束活动按钮禁用并展示对应横幅。
- 分享、搜索筛选中的地图距离、私信、我的票券、主办方中心、设置与隐私等未在阶段 1 开放的入口，点击给出「阶段 N 开放」提示或置灰。
- 票档服务降级（`priceAvailable=false`）时隐藏价格区并展示可点击重试的提示。
- 通知仅站内展示（不接系统推送）。
- 图片加载：Coil 加载后端预签名 URL，失败/空地址回落到设计稿随包素材；图标由 `design/assets/android/icons/*.svg` 转换为 VectorDrawable（`res/drawable/ic_*.xml`），照片素材复制到 `res/drawable-nodpi/`，空态插画转换为矢量图（`img_empty_*.xml`）。

## 测试

`app/src/test/java/...` 下的 JVM 单元测试（`runTest` + `TestDispatcher`，无 `Thread.sleep`，`MainDispatcherRule` 替换 Main）：

- `ValidatorsTest`：邮箱、密码强度、确认密码、姓名、6 位验证码、纯数字过滤
- `FormattersTest`：金额格式化/价格展示、活动时间与详情时间、相对时间、提醒摘要、日期边界
- `EventQueryBuilderTest`：搜索/筛选参数构造（今天/明天/本周/自定义、分类规范化、城市/价格/scope/cursor/limit、校验）
- `PagingAndMiscTest`：分页按 id 去重合并、routePath 解析、RuleCatalog 规则合并（必开锁定）
- `IdempotencyTest` / `GatewayInterceptorTest`（MockWebServer）：SHA-256 Content-Digest、幂等头开关、Bearer 注入、匿名接口、401 会话失效触发
- `ErrorMapperTest`：错误码 → 文案映射
- `SignInViewModelTest`、`VerifyEmailViewModelTest`、`SelectInterestsViewModelTest`、`SelectCityViewModelTest`、`FiltersViewModelTest`、`SearchViewModelTest`（防抖/分页/空态/清除筛选）、`SubscriptionsViewModelTest`（规则合并保存/取消/撤销重订阅）、`NotificationsViewModelTest`（分页合并/已读/全部已读）

## 生产级差距（超出本次需求，仅告知）

- release 签名与 keystore 管理、混淆 mapping 归档未配置（需业务提供签名材料）
- 崩溃/ANR 监控、推送通道（阶段 1 明确不做系统推送）、隐私合规模块未接入
- 真机联调的明文白名单仅覆盖本机模拟器宿主地址，切换局域网地址需按上文调整 debug 白名单
