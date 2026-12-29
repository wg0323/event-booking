# Event Booking（活动预订系统）

> 面向城市活动参与者的活动发现、订阅提醒与购票平台，本仓库已交付 P0 阶段一「发现与订阅」与阶段二「交易闭环」的微服务后端与 Android 客户端。

## 📋 目录

- [项目简介](#项目简介)
- [界面预览](#界面预览)
- [技术栈](#技术栈)
- [项目结构](#项目结构)
- [环境要求](#环境要求)
- [快速开始](#快速开始)
- [配置说明](#配置说明)
- [部署指南](#部署指南)
- [常见问题](#常见问题)

## 项目简介

活动预订系统（Evenro）采用全微服务架构：后端为 Spring Cloud Alibaba 微服务，Android 客户端通过网关访问各服务。当前已完成 P0 阶段一与阶段二范围——阶段一用户可注册登录、浏览与搜索活动、查看真实票档价格、订阅活动/主办方并接收开售/变更/取消/临期提醒；阶段二打通主办方发布活动与票档、选票下单锁库存、优惠码、Mock 支付与出票、我的票券、超时释放、取消退款与 Seata Saga 退款补偿。真实微信/支付宝商户适配与上架前合规、阶段三/四能力（聊天、评价、地图、等待室、运营后台）仍待后续迭代。

### 核心功能

- √ 邮箱注册登录、6 位验证码（MailHog 捕获）、refresh 轮换、登出与密码重置后旧 token 立即失效
- √ 3 页引导、兴趣 6 选 3、15 个城市与常用国家/地区选择、基础个人资料与兴趣编辑
- √ 活动列表、首页推荐排序、MySQL ngram 全文检索（含单字前缀兜底与主办方名匹配）、分类/时间/城市/价格筛选、游标分页
- √ 活动详情含真实票档摘要、价格区间、已取消/已结束状态，票档服务异常时降级隐藏价格并提示
- √ 主办方主页（资料、活动数、已发布活动列表）与订阅者数量统计
- √ 活动/主办方订阅、提醒规则开关（必开规则不可关闭）、提醒任务生成与到期扫描
- √ 站内通知中心（未读/历史、分页、单条已读、全部已读、活动内跳转路由）
- √ Catalog 领域事件经本地消息表 Outbox + RabbitMQ 投递，订阅/通知服务消费幂等
- √ 业务写接口 `Idempotency-Key` + `Content-Digest` 幂等、雪花 ID 字符串化、网关 JWT + Redis 在线会话双层校验
- √ Android 客户端阶段一页面与交互，日历、附近入口置灰不可点击
- √ 主办方账号申请、Mock 收款账户开通、活动草稿创建/编辑/发布/取消（Seata AT 停售）
- √ 主办方票档配置、选票下单（幂等锁库存）、优惠码校验与核销、订单查询/取消/超时关单释放
- √ 支付单与 Mock 支付网关（手工模拟成功/失败/金额不符/延迟/重复/关单后回调）、回调验签与幂等、主动查单补偿、支付失败可重试
- √ 支付成功出票（Ed25519 静态签名票码 + 客户端动态时间水印）、我的票券与订单详情
- √ 全额退款 Seata Saga 编排（退款成功 -> 票券作废/库存回库 -> 通知；失败补偿回 PAID 并发 REFUND_FAILED）
- √ 活动取消联动：未支付订单关闭释放库存，已支付订单逐笔退款，持票人收到活动取消通知
- √ Android 客户端阶段二页面：选票下单、Mock 收银台、订单详情（含二维码票券）、我的订单与票券
- 真实微信/支付宝商户适配器联调、消息群聊、评价、地图、运营后台（规划中/上线前接入）

## 界面预览

以下为 Android 调试包连接本地后端与种子数据后的真实运行截图（模拟器 Pixel 10 Pro XL，1344×2992）。

| 引导页 | 登录页 |
| ---- | ---- |
| <img src="assets/app-onboarding.png" width="240" alt="引导页：首屏品牌插画与跳过/下一步" /> | <img src="assets/app-signin.png" width="240" alt="登录页：邮箱密码登录、忘记密码与游客浏览" /> |

| 首页 | 活动详情 |
| ---- | ---- |
| <img src="assets/app-home.png" width="240" alt="首页：问候、搜索、本周精选活动卡与分类入口，底部日历和附近置灰" /> | <img src="assets/app-event-detail.png" width="240" alt="活动详情：封面、价格、主办方、简介与真实票档列表" /> |

| 通知中心 |
| ---- |
| <img src="assets/app-notifications.png" width="240" alt="通知中心：未读分组、活动变更与开售提醒、历史通知" /> |

## 技术栈

| 分类 | 技术 | 版本 |
| ---- | ---- | ---- |
| 运行环境 | JDK | 17 |
| 后端基座 | Spring Boot | 3.5.16 |
| 微服务框架 | Spring Cloud / Spring Cloud Alibaba | 2025.0.3 / 2025.0.0.0 |
| 注册与配置中心 | Nacos | 3.0.3 |
| 网关 | Spring Cloud Gateway Server WebFlux | 随 Spring Cloud 2025.0.3 |
| 服务调用 | OpenFeign + Spring Cloud LoadBalancer + Sentinel | 随 2025.0.3 / 1.8.9 |
| 持久层 | MyBatis-Plus | 3.5.19 |
| 数据库 | MySQL | 8.4 |
| 缓存 | Redis / Redisson | 8.x / 3.52.0 |
| 消息队列 | RabbitMQ | 4.3-management |
| 鉴权 | Spring Security + jjwt | 6.5.x / 0.13.0 |
| 接口文档 | Knife4j（com.baizhukui fork） | 5.9.2 |
| 分布式事务 | Seata（AT 停售 + Saga 退款编排） | 2.5.0 |
| 对象存储 | MinIO | 随本地镜像（minio-java 8.6.0） |
| 邮件/链路 | MailHog / Zipkin（Micrometer Tracing + Brave） | 随本地镜像 |
| Android 构建 | Gradle / AGP / Kotlin / KSP | 9.6.0 / 9.5.0 / 2.3.21 / 2.3.16 |
| Android UI | Jetpack Compose + Material 3（Compose BOM 2025.09.00） | 随 BOM |
| Android 依赖 | Hilt / Retrofit / OkHttp / Kotlinx Serialization / Coil / DataStore | 2.61 / 2.11.0 / 4.12.0 / 1.9.0 / 2.7.0 / 1.1.7 |

## 项目结构

```text
event-booking/
├── event-booking-parent/              # 后端 Maven 聚合根（mvn 在此执行，仓库根不放 pom）
│   ├── event-booking-common/          # Result/PageResult/ErrorCode/BizException/枚举/JWT/工具
│   ├── event-booking-framework/       # 安全+JWT+Redis 会话、幂等切面、全局异常、Outbox、消费去重、对象存储、Feign
│   ├── event-booking-api/             # Feign 契约、跨服务 DTO 与事件 DTO（不含 Entity）
│   ├── event-booking-gateway/         # 8080：路由、JWT+会话只读校验、白名单、CORS、头剥离
│   ├── event-booking-auth/            # 8081：注册/登录/验证码/刷新/登出/密码重置/资料与兴趣
│   ├── event-booking-catalog-service/ # 8082：活动目录、搜索筛选、详情、主办方、Outbox 事件、dev 模拟
│   ├── event-booking-subscription-service/ # 8083：订阅、规则、提醒任务、扫描、消费 catalog 事件
│   ├── event-booking-notification-service/ # 8084：站内通知、已读、事务邮件、消费通知请求
│   ├── event-booking-ticketing-service/    # 8085：票档配置/库存预占/出票/票券/退款作废/AT 停售
│   ├── event-booking-order-service/        # 8086：订单、优惠码、超时关单、退款 Saga 编排
│   └── event-booking-payment-service/      # 8087：支付单、Mock 支付网关、回调验签、退款、查单补偿
├── event-booking-android/             # Android 客户端（Gradle + Version Catalog，单模块 :app）
├── db/                                # 建库/建表/种子数据 SQL（人工执行）
├── deploy/                            # docker-compose.yml、.env.example、Nacos 配置 yaml
├── scripts/                           # 初始化 Nacos、种子数据、服务启动、端到端冒烟脚本
├── assets/                            # README 界面预览截图
├── docs/                              # 需求/系统设计/拆分记录/接口契约（按约定不入 Git）
├── design/                            # 静态设计稿与素材（按约定不入 Git）
├── logs/                              # 本地运行日志（不入 Git）
└── README.md
```

## 环境要求

- JDK 17（本机实测 17.0.21.1）+ Maven 3.9+
- Docker Desktop（用于启动 Nacos 3.0.3、MySQL 8.4、Redis 8、RabbitMQ 4.3、MinIO、MailHog、Zipkin、Seata TC 2.5.0）
- Python 3.11+（运行 `scripts/seed_media.py` 与 `scripts/e2e-smoke.py`，需 `requests`）
- Git Bash（执行 `scripts/*.sh`）
- Android SDK：`platforms;android-36`、`build-tools;36.0.0` 及以上；Android 模拟器或真机
- 首次运行需联网拉取后端 Maven 依赖、Docker 镜像与 Android Gradle 依赖

## 快速开始

### 中间件与初始化

```bash
# 1. 准备本地环境变量：按需填写数据库/消息/对象存储/JWT/种子密码等（deploy/.env 不入库）
cp deploy/.env.example deploy/.env

# 2. 启动本地中间件（compose 项目名 event-booking；Nacos 3.0.3 / MySQL 8.4 / Redis 8 / RabbitMQ 4.3 / MinIO / MailHog / Zipkin；容器内存上限合计约 5.6G）
docker compose --env-file deploy/.env -f deploy/docker-compose.yml up -d

# 3. 初始化 Nacos 管理员密码、创建 dev 命名空间并导入 deploy/nacos/*.yaml（9 份配置）
bash scripts/init-nacos.sh

# 4. 初始化 7 个业务库/同名账号、建表、导入种子数据并上传种子图片到 MinIO（手工脚本，应用不自动执行 SQL）
bash scripts/seed-local.sh
```

### 后端启动

```bash
# 1. 进入后端聚合根打包，产物为各模块 target/*-1.0.0-SNAPSHOT.jar
cd event-booking-parent
mvn -Dmaven.test.skip=true package

# 2. 运行单元测试（pom 默认跳过测试编译，需显式关闭 maven.test.skip；验证 JWT/认证校验/订阅错误语义/票档状态计算）
mvn test -Dmaven.test.skip=false

# 3. 启动网关（8080，唯一对外入口；其他 7 个服务各开一个终端按同样方式启动）
cd ..
bash scripts/run-service.sh event-booking-parent/event-booking-gateway/target/event-booking-gateway-1.0.0-SNAPSHOT.jar

# 4. 启动认证服务（8081）
bash scripts/run-service.sh event-booking-parent/event-booking-auth/target/event-booking-auth-1.0.0-SNAPSHOT.jar

# 5. 启动活动目录服务（8082）
bash scripts/run-service.sh event-booking-parent/event-booking-catalog-service/target/event-booking-catalog-service-1.0.0-SNAPSHOT.jar

# 6. 启动订阅服务（8083）
bash scripts/run-service.sh event-booking-parent/event-booking-subscription-service/target/event-booking-subscription-service-1.0.0-SNAPSHOT.jar

# 7. 启动通知服务（8084）
bash scripts/run-service.sh event-booking-parent/event-booking-notification-service/target/event-booking-notification-service-1.0.0-SNAPSHOT.jar

# 8. 启动票务服务（8085）
bash scripts/run-service.sh event-booking-parent/event-booking-ticketing-service/target/event-booking-ticketing-service-1.0.0-SNAPSHOT.jar

# 9. 启动订单服务（8086）
bash scripts/run-service.sh event-booking-parent/event-booking-order-service/target/event-booking-order-service-1.0.0-SNAPSHOT.jar

# 10. 启动支付服务（8087）
bash scripts/run-service.sh event-booking-parent/event-booking-payment-service/target/event-booking-payment-service-1.0.0-SNAPSHOT.jar

# 11. 健康检查，网关返回 {"status":"UP"} 即启动成功（首次请求会初始化连接池，首次启动约需 1~3 分钟）
curl http://127.0.0.1:8080/actuator/health
```

接口文档地址（开发环境各服务直连）：`http://127.0.0.1:8081/doc.html`（auth）、`8082/doc.html`（catalog）、`8083/doc.html`（subscription）、`8084/doc.html`（notification）、`8085/doc.html`（ticketing）、`8086/doc.html`（order）、`8087/doc.html`（payment）；Nacos 控制台 `http://127.0.0.1:18080`；MailHog 邮件界面 `http://127.0.0.1:8025`；Zipkin `http://127.0.0.1:9411`。

### 端到端冒烟验证

```bash
# 1. 重置为全新种子数据（会清空 5 个业务库、开发队列与 Redis，仅限本地开发；需后端 6 服务已启动）
bash scripts/reset-local.sh

# 2. 执行阶段一 82 项接口冒烟（公开发现/搜索/认证/订阅/通知/幂等/Outbox 事件闭环/dev 模拟），需后端 8 服务已启动
python scripts/e2e-smoke.py

# 3. 执行阶段二 73 项交易闭环冒烟（下单/幂等/优惠码/Mock 支付回调/出票/退款 Saga/失败补偿/并发零超卖/超时释放/活动取消 AT）
python scripts/e2e-phase2-smoke.py
```

### Android 客户端

```bash
cd event-booking-android

# 1. 编译 Debug 包（默认网关 http://10.0.2.2:8080，产物 app/build/outputs/apk/debug/app-debug.apk）
./gradlew.bat assembleDebug

# 2. 运行 JVM 单元测试（校验、过滤参数、幂等头、拦截器、分页、各 ViewModel 与阶段二订单金额计算）
./gradlew.bat testDebugUnitTest

# 3. Lint 检查（当前 0 errors；仅未使用资源/新版本提示等 warning）
./gradlew.bat lintDebug

# 4. 如需连接局域网真机网关，构建时覆盖基址（真机还需把主机地址加入 debug 网络白名单）
./gradlew.bat assembleDebug -PgatewayBaseUrl=http://192.168.1.10:8080
```

模拟器启动后执行 `adb install -r app/build/outputs/apk/debug/app-debug.apk` 安装；首次使用种子账号登录：`linxiao@example.com`，密码取本机 `deploy/.env` 的 `SEED_DEV_PASSWORD`（明文不入 Git）。

## 配置说明

| 配置项 | 说明 | 默认值 |
| ---- | ---- | ---- |
| `deploy/.env` → `DB_PASSWORD` | 5 个业务库同名账号的密码（建库脚本与各服务数据源共用） | 无（必须填写） |
| `deploy/.env` → `JWT_SECRET` | 网关与业务服务共用的 HS256 签名密钥（至少 32 字节） | 无（必须填写） |
| `deploy/.env` → `NACOS_PASSWORD` | Nacos 3 管理员 `nacos` 的控制台/Admin API 密码（`init-nacos.sh` 用于初始化与登录） | 无（必须填写） |
| `deploy/.env` → `RABBITMQ_DEFAULT_USER` / `RABBITMQ_DEFAULT_PASS` | RabbitMQ 账号密码 | 无（必须填写） |
| `deploy/.env` → `MINIO_ROOT_USER` / `MINIO_ROOT_PASSWORD` | MinIO 凭据及服务生成预签名 URL 使用的 AK/SK | 无（必须填写） |
| `deploy/.env` → `MINIO_PUBLIC_ENDPOINT` | 客户端访问 MinIO 的地址（Android 模拟器访问宿主机需为 `http://10.0.2.2:9000`） | `http://10.0.2.2:9000` |
| `deploy/.env` → `SEED_DEV_PASSWORD` | 种子用户明文密码（仅 `seed-local.sh` 生成 BCrypt 哈希时使用，不写入仓库） | 无（必须填写） |
| `deploy/nacos/event-booking-common.yaml` → `event-booking.storage.*`、`idempotent.*`、`security.jwt.*` | 公共配置：对象存储、幂等 TTL/长度、JWT 密钥占位与有效期、Outbox 轮询参数 | 见文件 |
| `deploy/nacos/event-booking-gateway.yaml` → `security.public-paths` | 网关匿名白名单（登录/注册/公开 GET/健康检查），其余一律要求 Bearer token | 见文件 |
| `deploy/nacos/event-booking-*-service.yaml` → `spring.datasource.*`、`spring.data.redis.*`、`spring.rabbitmq.*`、`security.permit-all` | 各服务独立库账号、Redis/RabbitMQ 连接、服务级白名单与 Outbox/提醒/开发动作开关 | 见文件 |
| `deploy/nacos/event-booking-*-service.yaml` → `seata.*` | Seata 客户端事务分组 `event_booking_tx_group → default`、TC 地址 `SEATA_HOST:SEATA_PORT`（默认 127.0.0.1:8091）；catalog/ticketing 开启 AT 代理，order 关闭 AT 代理仅启用 Saga 引擎 | 见文件 |
| `deploy/nacos/event-booking-payment-service.yaml` → `event-booking.payment.mock.enabled` | 是否启用 Mock 支付网关（仅开发/测试为 true，生产必须关闭并配置真实渠道） | `true`（Nacos dev） |
| `deploy/nacos/event-booking-ticketing-service.yaml` → `event-booking.ticketing.ticket-sign.*` | Ed25519 票码签名 `kid` 与私钥；未显式配置时从 `JWT_SECRET` 派生开发密钥，生产必须配置独立密钥 | 空（开发派生） |
| `deploy/nacos/event-booking-order-service.yaml` → `event-booking.order.*` | 支付时限（默认 10 分钟）、预占宽限、关单扫描间隔、Saga 租户 | 见文件 |
| 各服务 `application.yml` → `spring.cloud.nacos.config.namespace` | Nacos 命名空间（默认 `dev`），通过环境变量 `NACOS_NAMESPACE` 覆盖 | `dev` |
| `event-booking-android/app/build.gradle.kts` → `debugGatewayBaseUrl` | Android 调试包网关地址，默认模拟器宿主机别名 | `http://10.0.2.2:8080` |

## 部署指南

1. 打包：`cd event-booking-parent && mvn -Dmaven.test.skip=true package`，每个服务产出可独立运行的 `target/event-booking-*-1.0.0-SNAPSHOT.jar`，运行日志写入仓库根 `logs/event-booking-*.log`（按时间 + 大小滚动）。
2. 单服务镜像：8 个服务各自提供 `Dockerfile`（如 `event-booking-parent/event-booking-gateway/Dockerfile`），先执行 `mvn package` 再在仓库根执行 `docker build -f event-booking-parent/event-booking-auth/Dockerfile -t event-booking-auth:1.0.0 .`（其余服务同理）；容器运行时通过环境变量注入 `JWT_SECRET`、`DB_PASSWORD`、`MINIO_ROOT_USER`、`MINIO_ROOT_PASSWORD`、`NACOS_*`、`RABBITMQ_*`、`ZIPKIN_ENDPOINT`。
3. 生产环境不要使用 `deploy/docker-compose.yml` 本地单机配置：Nacos 需集群 + 持久化 + 开启鉴权，MySQL/Redis/RabbitMQ/MinIO 使用托管或高可用实例并启用密码/TLS；仅暴露网关或外层负载均衡端口，业务服务、Nacos 控制台、Zipkin、邮件界面不暴露公网；各服务 `knife4j.production=true` 关闭文档；真实邮件服务与域名 SPF/DKIM/DMARC（D-03）、真实支付商户与结算模式（D-02）在上线阶段接入。
4. Android 发布：正式包需配置安全网关 HTTPS 地址与签名 keystore（不入库），release 配置已开启 R8/shrinkResources、禁止明文 HTTP 与敏感数据备份；Android SDK 30+ 上架前补充商店隐私标签、崩溃监控与隐私合规检查。

## 常见问题

**Q: 服务日志提示 Nacos 401 / “User not found”，或 `init-nacos.sh` 登录失败？**
A: Nacos 3.0.3 首次启动需要初始化管理员 `nacos` 密码（本地 compose 关闭了服务端 API 鉴权，但 Admin/Console API 默认仍要求管理员密码）。保持 `deploy/.env` 的 `NACOS_PASSWORD` 不变并重新执行 `bash scripts/init-nacos.sh`；若先前已用其他密码初始化，需改为该密码或清理 `event-booking-nacos` 的 `nacos-data` 卷后重来。

**Q: 注册/重置密码时收不到验证码？**
A: 开发环境不接真实邮件服务，验证码通过 SMTP 发往本地 MailHog。确认 `event-booking-mailhog` 容器已启动，打开 `http://127.0.0.1:8025` 查看最新邮件；6 位验证码 10 分钟有效、60 秒内不可重发，验证码错误累计 5 次后需重新获取。

**Q: 打包时报错 `Unable to rename ...jar to ...jar.original`？**
A: 目标 jar 正被正在运行的 Java 进程占用。先停止对应服务进程再执行 `mvn package`；启动服务后不要覆盖重打包（会导致运行中进程类加载异常），改代码后需重新打包并重启。

**Q: 首次请求健康检查返回空/超时？**
A: 首次启动需要连接 Nacos、建立数据库连接池与 Zipkin 上报，且首次健康检查会触发 Hikari 与 RabbitMQ 连接初始化。等待日志出现 `Started EventBooking...Application` 后再请求；首次启动耗时约 1~3 分钟，可使用日志确认进度。

**Q: 订阅一个不存在的活动/主办方为什么返回 404？**
A: 订阅服务会通过 Feign 查询 catalog 内部快照接口，下游返回不存在时统一映射为 `SUBSCRIPTION_TARGET_NOT_FOUND`；已取消活动返回 409 `SUBSCRIPTION_TARGET_UNAVAILABLE`。可通过 `deploy/nacos` 配置与各服务日志排查内部调用链。

**Q: Android 模拟器首页没有图片或提示网络错误？**
A: 确认 MinIO 已启动、种子脚本已上传图片（15 个对象），且 `deploy/.env` 的 `MINIO_PUBLIC_ENDPOINT` 为 `http://10.0.2.2:9000`（该地址同时用于后端生成预签名 URL）；若使用真机，请将网关与 MinIO 地址改为宿主机局域网地址并加入 `app/src/debug/res/xml/network_security_config.xml` 白名单。
