# Quarkus 功能特性与本项目使用情况

本文用于回答两个问题：

- Quarkus 主要有哪些能力。
- `quarkus-energy-telemetry-platform` 当前已经使用了哪些能力，还有哪些 Quarkus 能力尚未使用。

校验时间：2026-06-10。Quarkus 扩展生态变化很快，官方扩展目录包含数量庞大的扩展，因此本文按能力域归纳，不逐个枚举扩展。

## Quarkus 核心特性

| 能力域 | Quarkus 提供的能力 | 常见扩展或入口 |
| --- | --- | --- |
| 构建期优化 | 在构建期完成大量框架分析、依赖注入解析、配置处理和元数据生成，减少运行期反射与启动成本。 | Quarkus Maven Plugin、Quarkus extensions |
| 开发体验 | 开发模式、Live Reload、Dev UI、Continuous Testing、Dev Services。 | `mvn quarkus:dev`、Dev UI、Dev Services |
| REST API | Jakarta REST 风格接口、JSON 序列化、过滤器、异常映射、参数绑定。 | `quarkus-rest`、`quarkus-rest-jackson` |
| CDI 依赖注入 | Arc CDI 容器，支持 Bean 生命周期、构造器注入、生产者方法、限定符。 | `quarkus-arc` |
| 配置系统 | MicroProfile Config、profile、系统属性、环境变量、YAML 配置。 | `quarkus-config-yaml` |
| 数据访问 | JDBC/Agroal 连接池、命名数据源、Hibernate ORM/Panache、Reactive SQL Client、Flyway/Liquibase。 | `quarkus-agroal`、`quarkus-jdbc-*`、`quarkus-hibernate-orm`、`quarkus-flyway` |
| 缓存与外部存储 | Redis、Infinispan、MongoDB、Elasticsearch、应用缓存注解。 | `quarkus-redis-client`、`quarkus-cache` |
| 响应式能力 | 基于 Vert.x 和 Mutiny 的异步 API、响应式 SQL、响应式消息。 | Mutiny、Reactive SQL Client、SmallRye Reactive Messaging |
| 消息与集成 | Kafka、AMQP、MQTT、Pulsar、Camel 等消息或集成能力。 | `quarkus-smallrye-reactive-messaging-*`、Camel Quarkus |
| 可观测性 | Health、Metrics、OpenTelemetry、日志集成、Tracing。 | `quarkus-smallrye-health`、`quarkus-micrometer`、`quarkus-opentelemetry` |
| 安全 | OIDC、JWT、OAuth2、Basic Auth、权限注解、安全身份传播。 | `quarkus-oidc`、`quarkus-smallrye-jwt` |
| API 文档 | OpenAPI 和 Swagger UI。 | `quarkus-smallrye-openapi` |
| 后台任务 | 定时任务、批处理、命令行应用。 | `quarkus-scheduler`、`@QuarkusMain` |
| 云原生交付 | Native executable、容器镜像构建、Kubernetes/OpenShift 资源生成。 | `quarkus-container-image-*`、`quarkus-kubernetes` |
| 测试 | `@QuarkusTest`、测试资源、测试 profile、Rest Assured 集成、连续测试。 | `quarkus-junit5`、`@QuarkusTestResource` |
| 其它接口形态 | GraphQL、gRPC、WebSockets、Qute 模板、Mailer。 | `quarkus-smallrye-graphql`、`quarkus-grpc`、`quarkus-websockets-next` |

## 本项目已经使用的 Quarkus 能力

| 已使用能力 | 项目证据 | 用途 |
| --- | --- | --- |
| Quarkus 平台 BOM 与 Maven Plugin | `pom.xml` 中 `quarkus-bom`、`quarkus-maven-plugin`，版本 `3.33.1` | 统一 Quarkus 扩展版本，执行构建期增强、代码生成和应用打包。 |
| 开发模式 | `docs/quarkus-commands.md` 中使用 `mvn generate-sources quarkus:dev` | 本地开发时启用热加载开发模式。 |
| REST API | `quarkus-rest`；`SiteResource`、`DeviceResource`、`TelemetryResource`、`ReportResource` 使用 `@Path`、`@GET`、`@POST` | 暴露站点、设备、遥测、日报 REST 接口。 |
| JSON 序列化 | `quarkus-rest-jackson`；`application.yaml` 配置 `quarkus.jackson.serialization-inclusion`；`JacksonConfig` 实现 `ObjectMapperCustomizer` | REST 请求/响应使用 Jackson；支持 `LocalDate`、`OffsetDateTime` 等时间类型。 |
| CDI / Arc | `quarkus-arc`；大量 `@ApplicationScoped`、构造器注入、`@Produces`、自定义限定符 `@MainDsl`/`@TelemetryDsl`/`@ReportDsl` | 管理 Resource、Service、Repository、Redis Service 和 jOOQ `DSLContext` 生命周期。 |
| MicroProfile Config | `RateLimitFilter` 使用 `@ConfigProperty` 注入 `energy.rate-limit.*` | 通过配置控制限流开关和每分钟阈值。 |
| YAML 配置 | `quarkus-config-yaml`；主配置文件为 `src/main/resources/application.yaml` | 使用 YAML 管理 HTTP、数据源、Flyway、Redis 和业务限流配置。 |
| Agroal / JDBC 数据源 | `quarkus-agroal`、`quarkus-jdbc-postgresql`；`application.yaml` 配置 `main`、`telemetry`、`report` 三个命名数据源 | 为 jOOQ 提供 PostgreSQL 连接池，并按业务域隔离数据库。 |
| 命名数据源注入 | `JooqConfig` 使用 `@DataSource("main")`、`@DataSource("telemetry")`、`@DataSource("report")` | 分别创建三套 jOOQ `DSLContext`。 |
| Flyway 迁移 | `quarkus-flyway`；`application.yaml` 中三个数据源都配置 `migrate-at-start: true`；`src/main/resources/db/migration/*` | 应用启动时自动迁移主数据、遥测和报表库表结构。 |
| Redis Client | `quarkus-redis-client`；`application.yaml` 配置 `cache`、`lock`、`rate-limit` 三个 Redis 客户端；代码使用 `@RedisClientName` | 实现设备/报表缓存、分布式锁模拟、接口限流计数。 |
| Hibernate Validator / Bean Validation | `quarkus-hibernate-validator`；DTO 使用 `@NotNull`、`@NotBlank`，Resource 参数使用 `@Valid` | 校验 REST 请求体。 |
| Metrics / Micrometer / Prometheus | `quarkus-micrometer-registry-prometheus`；`application.yaml` 配置 `quarkus.micrometer.export.prometheus.*` | 暴露 Prometheus 抓取端点 `GET /q/metrics`，自动采集 HTTP、JVM、系统、Redis 等可用指标。 |
| Jakarta REST Provider | `ApiExceptionMapper`、`RateLimitFilter` 使用 `@Provider` | 统一异常响应，并在请求进入业务逻辑前执行限流。 |
| Quarkus Test | `quarkus-junit5`；测试类使用 `@QuarkusTest`、`@QuarkusTestResource(EnergyTestResource.class)` | 在 Quarkus 测试运行时中验证 CDI、REST、数据源、Redis 等集成。 |
| 测试资源配置覆盖 | `EnergyTestResource` 实现 `QuarkusTestResourceLifecycleManager` | 测试启动 PostgreSQL/Redis Testcontainers，并覆盖 Quarkus 数据源和 Redis 配置。 |

## 项目使用但不属于 Quarkus 核心扩展的能力

| 能力 | 项目证据 | 说明 |
| --- | --- | --- |
| jOOQ | `pom.xml` 中 `org.jooq:jooq` 和 `jooq-codegen-maven`；Repository 使用生成表类 | Quarkus 没有直接托管 jOOQ，本项目通过 Quarkus 数据源和 CDI 自己集成。 |
| Testcontainers | `EnergyTestResource` 手动启动 PostgreSQL 和 Redis 容器 | 这是测试基础设施；没有使用 Quarkus Dev Services 自动拉起服务。 |
| Flyway Maven Plugin | `pom.xml` 中 `flyway-maven-plugin` 在 `generate-sources` 前迁移数据库 | 这是为了让 jOOQ Codegen 读取真实库元数据；运行期迁移仍由 `quarkus-flyway` 负责。 |

## 当前未使用或显式关闭的 Quarkus 能力

| 未使用能力 | 当前状态 | 如果以后需要，适合的场景 |
| --- | --- | --- |
| Dev Services | `application.yaml` 中 `quarkus.datasource.devservices.enabled: false`、`quarkus.redis.devservices.enabled: false` | 希望 dev/test 自动启动临时 PostgreSQL、Redis，减少本机依赖时可启用。 |
| Continuous Testing | 未见专门文档或配置 | 希望在 `quarkus:dev` 中保存代码后自动跑相关测试时使用。 |
| Dev UI 专项能力 | 开发模式可访问基础 Dev UI，但项目没有接入 OpenAPI、Health、Metrics 等可视化扩展 | 需要运行期配置、扩展状态、接口文档、健康检查页面时补充。 |
| Hibernate ORM / Panache | 未引入 `quarkus-hibernate-orm`、`quarkus-hibernate-orm-panache`，README 明确不使用 Hibernate ORM | 本项目当前选择 jOOQ；如果需要实体关系映射和 Repository 风格 CRUD，可考虑。 |
| Reactive SQL Client | 未引入 `quarkus-reactive-pg-client` 等扩展 | 高并发异步 I/O、端到端 Mutiny 流式处理时可考虑。 |
| 响应式 REST 返回类型 | Resource 当前返回普通 DTO/List/Response，没有返回 `Uni`、`Multi` | 如果需要非阻塞接口或流式响应，可逐步引入。 |
| REST Client | 未引入 `quarkus-rest-client` 或 `quarkus-rest-client-jackson` | 调用外部 HTTP 服务时可使用类型安全客户端。 |
| OpenAPI / Swagger UI | 未引入 `quarkus-smallrye-openapi` | 需要自动生成接口文档、给前端或联调用 Swagger UI 时使用。 |
| Health Check | 未引入 `quarkus-smallrye-health` | 需要 Kubernetes/负载均衡探活、数据库和 Redis 健康状态暴露时使用。 |
| OpenTelemetry / Tracing | 未引入 `quarkus-opentelemetry` | 需要链路追踪、跨服务调用观测时使用。 |
| Security / OIDC / JWT | 未引入 `quarkus-oidc`、`quarkus-smallrye-jwt` 等安全扩展 | 需要登录、鉴权、服务间身份传递、角色权限时使用。 |
| Scheduler | 未引入 `quarkus-scheduler`，日报通过 REST 手动触发 | 如果日报需要定时自动生成，可用 `@Scheduled`。 |
| Reactive Messaging / Kafka / AMQP | 未引入消息扩展 | 遥测点位改为消息队列写入、削峰、异步消费时使用。 |
| Fault Tolerance | 未引入 `quarkus-smallrye-fault-tolerance` | 调外部服务或 Redis/数据库操作需要重试、超时、熔断时使用。 |
| Cache 扩展 | 未引入 `quarkus-cache` | 当前用 Redis 手写缓存；如果需要注解式方法缓存，可引入。 |
| 显式事务边界 | 运行时 features 中包含 `narayana-jta`，但业务代码未使用 `@Transactional`，jOOQ 写入当前没有显式事务封装 | 需要跨多个写操作的事务边界时，应补明确的事务策略。当前 jOOQ 写法应按数据源和业务显式控制事务。 |
| Native executable | 未见 native profile、GraalVM/Mandrel 配置或构建命令 | 需要更快启动、更低内存、容器冷启动优化时使用；要额外验证 jOOQ、Jackson、Redis 等兼容性。 |
| 容器镜像/Kubernetes 资源生成 | 未引入 `quarkus-container-image-*`、`quarkus-kubernetes` | 需要由 Quarkus 直接生成镜像或 Kubernetes/OpenShift YAML 时使用。 |
| GraphQL / gRPC / WebSockets | 未引入对应扩展 | 需要非 REST API 形态时使用。 |
| Qute 模板 / Web 页面 | 未引入 `quarkus-qute` | 需要服务端渲染页面时使用。 |
| Mailer | 未引入 `quarkus-mailer` | 需要邮件通知时使用。 |
| Kotlin / Scala 等其它 JVM 语言支持 | 项目当前是 Java 21 | 需要多语言开发时再引入。 |

## 当前架构判断

本项目已经使用了 Quarkus 的核心后端能力：REST、JSON、CDI、配置、多命名数据源、Flyway、Redis、Bean Validation、Prometheus 指标和 Quarkus 集成测试。数据访问策略明确选择 jOOQ，而不是 Hibernate ORM/Panache，因此当前工程更适合复杂 SQL、报表分析、多库隔离和显式数据访问控制。

短期最值得补的 Quarkus 能力通常是：

1. `quarkus-smallrye-openapi`：让 REST API 自动生成 Swagger UI，便于联调。
2. `quarkus-smallrye-health`：暴露数据库、Redis、应用健康状态，便于部署探活。
3. 自定义业务 Meter：在已有 Prometheus 指标基础上，补充遥测写入量、日报生成耗时、缓存命中率等业务指标。
4. `quarkus-scheduler`：如果日报要自动生成，可以把当前 REST 触发改为定时任务。
5. `quarkus-smallrye-jwt` 或 `quarkus-oidc`：如果 API 要对外开放，需要补认证鉴权。

暂不建议为了“用 Quarkus”而引入 Hibernate ORM/Panache，因为项目 README 已明确不使用 Hibernate ORM，且当前 jOOQ 模式更贴合遥测分析和复杂 SQL 查询。

## 官方参考

- Quarkus 官网：https://quarkus.io/
- Quarkus Guides：https://quarkus.io/guides/
- Quarkus Extensions：https://quarkus.io/extensions/
- Quarkus Dev UI：https://quarkus.io/guides/dev-ui
- Quarkus Dev Services：https://quarkus.io/guides/dev-services
- Quarkus Continuous Testing：https://quarkus.io/guides/continuous-testing
- Quarkus Datasource Guide：https://quarkus.io/guides/datasource
- Quarkus Redis Guide：https://quarkus.io/guides/redis
- Quarkus Hibernate ORM Guide：https://quarkus.io/guides/hibernate-orm
- Quarkus Reactive SQL Clients：https://quarkus.io/guides/reactive-sql-clients
