# Energy Telemetry Platform

能源设备遥测分析平台，用于体验 Quarkus、jOOQ、PostgreSQL、Redis、多数据源、多 Redis 客户端、Flyway 和 Testcontainers。

业务模型包含站点、设备、电表遥测、日报结果，重点放在 jOOQ 复杂 SQL 与 Quarkus 多数据源集成。项目不使用 Hibernate ORM、Spring Boot、MyBatis、Lombok。

## 技术栈

- Java 21
- Quarkus 3.33.1
- Maven
- PostgreSQL / pgvector PostgreSQL 18 镜像
- jOOQ 3.20.0
- Flyway
- Redis Client
- Quarkus REST + Jackson
- JUnit 5
- Testcontainers

## 本机依赖

本工程默认使用你本机已启动的容器：

- PostgreSQL：`/Users/guoc/dev/docker/postgres18-pgvector/docker-compose.yml`
- Redis：`/Users/guoc/dev/docker/redis/docker-compose.yml`

连接信息：

- PostgreSQL：`localhost:5432`，用户 `postgres`，密码 `post123`
- main 数据源：`etp_main`
- telemetry 数据源：`etp_telemetry`
- report 数据源：`etp_report`
- Redis：`localhost:6379`，密码 `123456`
- cache Redis 客户端：DB `0`
- lock Redis 客户端：DB `1`
- rate-limit Redis 客户端：DB `2`

Flyway 不会自动创建 PostgreSQL database。它会在 datasource 已经能连接成功后，创建 `flyway_schema_history` 并执行表结构迁移。首次使用本机 pgvector 实例时，可以先执行：

```bash
scripts/create-local-databases.sh
```

如果需要用本工程自带 compose：

```bash
cd ~/dev/code_java/energy-telemetry-platform
docker compose up -d
```

## 启动应用

```bash
cd ~/dev/code_java/energy-telemetry-platform
mvn generate-sources quarkus:dev
```

`generate-sources` 会先按 `application.yaml` 连接真实 PostgreSQL，执行 Flyway 迁移并生成 jOOQ 代码。Quarkus dev mode 启动后，Flyway 也会在应用启动时再次校验并迁移 `main`、`telemetry`、`report` 三个命名数据源。

也就是说：启动工程会自动建表和升级表结构，但前提是 `etp_main`、`etp_telemetry`、`etp_report` 这三个 database 已经存在。

## 生成 jOOQ 代码

本工程采用真实库生成方式：

```bash
mvn generate-sources
```

执行顺序：

1. Maven 在 `initialize` 阶段读取 `src/main/resources/application.yaml`。
2. Flyway Maven Plugin 连接 `application.yaml` 中的三个 PostgreSQL 数据源并执行迁移。
3. jOOQ Codegen 再连接迁移后的真实库生成 main、telemetry、report 三套代码。

生成目录：

```text
target/generated-sources/jooq
```

`pom.xml` 中没有硬编码 JDBC URL、用户名、密码，生成插件使用的连接信息来自 `application.yaml`。

IDEA 中建议先在 Maven 面板执行 `generate-sources`，等待 `target/generated-sources/jooq` 生成后，再用 Maven 目标 `quarkus:dev` 或 Quarkus 插件启动。

## 执行测试

```bash
mvn test
```

测试使用 Testcontainers 启动 1 个 PostgreSQL 容器并创建 `etp_main/etp_telemetry/etp_report`，启动 1 个 Redis 容器并通过 DB `0/1/2` 区分三个 Redis 客户端。

注意：由于 `mvn test` 会经过 `generate-sources` 生命周期，测试前本机 PostgreSQL 也需要可连接，用于执行 Flyway Maven Plugin 和 jOOQ Codegen。

## 文档

- [jOOQ 使用与工程实践](docs/jooq-practice.md)
- [Quarkus 功能特性与本项目使用情况](docs/quarkus-features.md)
- [Quarkus 常用命令](docs/quarkus-commands.md)

## 项目结构

```text
src/main/java/cn/energy/telemetry/
  config/       jOOQ DSLContext、Jackson、CDI 限定符配置
  dto/          REST DTO，不暴露 jOOQ Record
  exception/    API 异常映射
  redis/        三个 Redis 客户端封装
  repository/   所有 jOOQ 查询
  resource/     REST API
  service/      业务逻辑
```

jOOQ 代码不提交到 `src/main/java`，由 Maven 生成到：

```text
target/generated-sources/jooq
```

## API 示例

```bash
curl -X POST http://localhost:8080/sites \
  -H 'Content-Type: application/json' \
  -d '{"code":"S001","name":"Shanghai Plant","location":"Shanghai"}'
```

```bash
curl -X POST http://localhost:8080/devices \
  -H 'Content-Type: application/json' \
  -d '{"siteId":1,"code":"D001","name":"Main Meter","type":"METER","status":"ONLINE","metadata":{"model":"M-100","phase":"A"}}'
```

```bash
curl -X POST http://localhost:8080/telemetry/15m/batch \
  -H 'Content-Type: application/json' \
  -d '[
    {"deviceId":1,"variable":"energy","time":"2026-06-09T00:00:00Z","value":10.5,"quality":"GOOD","raw":{"source":"simulator"}},
    {"deviceId":1,"variable":"energy","time":"2026-06-09T00:15:00Z","value":12.0,"quality":"GOOD","raw":{"source":"simulator"}}
  ]'
```

```bash
curl 'http://localhost:8080/telemetry/query?deviceId=1&variable=energy&from=2026-06-09T00:00:00Z&to=2026-06-10T00:00:00Z'
curl 'http://localhost:8080/telemetry/site-daily?day=2026-06-09'
curl 'http://localhost:8080/telemetry/site-top-devices?day=2026-06-09&topN=3'
curl 'http://localhost:8080/telemetry/growth?deviceId=1&variable=energy&from=2026-06-09T00:00:00Z&to=2026-06-10T00:00:00Z'
curl 'http://localhost:8080/telemetry/latest?deviceId=1&variable=energy'
curl 'http://localhost:8080/telemetry/quality-bad?limit=20'
curl 'http://localhost:8080/telemetry/raw-source?source=simulator'
curl -X POST 'http://localhost:8080/reports/daily-energy?day=2026-06-09'
```

## Prometheus 指标

应用启用 Quarkus Micrometer Prometheus registry 后，默认在主 HTTP 端口暴露指标：

```bash
curl 'http://localhost:8080/q/metrics'
```

Prometheus scrape 配置示例：

```yaml
scrape_configs:
  - job_name: energy-telemetry-platform
    metrics_path: /q/metrics
    static_configs:
      - targets: ['localhost:8080']
```

## 推荐阅读顺序

1. `src/main/java/cn/energy/telemetry/config/JooqConfig.java`
2. `src/main/java/cn/energy/telemetry/repository/TelemetryRepository.java`
3. `src/main/java/cn/energy/telemetry/repository/ReportRepository.java`
4. `src/main/java/cn/energy/telemetry/service/DailyReportService.java`
5. `src/main/java/cn/energy/telemetry/redis/*RedisService.java`
6. `src/test/java/cn/energy/telemetry/*Test.java`
