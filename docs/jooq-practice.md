# jOOQ 使用与工程实践

## 为什么使用 jOOQ

本工程的查询重点是遥测分析，不是对象关系映射。jOOQ 更适合这类场景：

- SQL 语义直接：CTE、窗口函数、`on conflict`、JSONB 查询都能在 Java 中表达。
- 类型安全：表、字段、主键、唯一键来自 codegen，减少字符串 SQL。
- 数据源边界清晰：main、telemetry、report 三个 `DSLContext` 独立注入。
- 事务可控：报表写入使用 jOOQ transaction，不依赖 ORM 隐式 flush。

## Codegen

`pom.xml` 中配置了三套 jOOQ codegen：

- `generate-main-jooq` -> `cn.energy.telemetry.jooq.main`
- `generate-telemetry-jooq` -> `cn.energy.telemetry.jooq.telemetry`
- `generate-report-jooq` -> `cn.energy.telemetry.jooq.report`

本工程采用更接近生产的生成方式：

1. 先启动 PostgreSQL。
2. `scripts/create-local-databases.sh` 创建 `etp_main`、`etp_telemetry`、`etp_report` 三个 database。
3. Maven `initialize` 阶段读取 `src/main/resources/application.yaml`，把 Quarkus 数据源和 Flyway 配置转成 Maven 属性。
4. Maven `generate-sources` 阶段先执行 Flyway Maven Plugin，分别迁移三个真实 database。
5. jOOQ Codegen 使用 `org.jooq.meta.postgres.PostgresDatabase` 连接真实 PostgreSQL，按迁移后的表结构生成代码。

生成命令：

```bash
mvn generate-sources
```

输出目录：

```text
target/generated-sources/jooq
```

生成代码只存在于 Maven 生命周期中。jOOQ Maven Plugin 会把 `target/generated-sources/jooq` 加入编译 source root，源码目录只保留业务代码和 Flyway SQL，不提交 jOOQ 生成物。

注意：`mvn generate-sources` 需要本机 PostgreSQL 可连接，且三个 database 已存在。Flyway 会建表和维护 `flyway_schema_history`，不会创建 PostgreSQL database 本身。

## DSLContext 注入

`JooqConfig` 为三个命名数据源生产三个 `DSLContext`：

- `@MainDsl`：主数据，站点和设备。
- `@TelemetryDsl`：遥测数据，15 分钟点位和日聚合。
- `@ReportDsl`：报表结果，日报和排名报表。

Repository 只注入自己需要的数据源，避免跨库查询边界混乱。

## 本工程覆盖的 jOOQ 能力

- `join`：`DeviceRepository.baseSelect` 中 `device` join `site`。
- `group by`：`TelemetryRepository.aggregateSiteDaily`、`aggregateDeviceEnergy`。
- `order by`、`limit`、`offset`：列表查询、遥测范围查询、最近一条查询。
- CTE：`TelemetryRepository.aggregateSiteDaily`。
- window function：`TelemetryRepository.topDevicesBySite`。
- `row_number`：每站点设备用电量 Top N。
- `lag`：设备变量环比增长。
- JSONB 查询：`TelemetryRepository.findByRawSource` 使用 `raw->>'source'`。
- upsert：`TelemetryRepository.batchUpsert`、`ReportRepository.upsertDailyEnergy`。
- batch：遥测点和日报明细批量写入。
- transaction：`ReportRepository.upsertDailyEnergy` 在事务中写入日报。

## 跨数据源实践

PostgreSQL 不支持在普通 JDBC 连接中直接跨 database join。本工程保持三个 Quarkus named datasource：

- `main` 连接 `etp_main`
- `telemetry` 连接 `etp_telemetry`
- `report` 连接 `etp_report`

站点聚合需要主数据维度时，流程是：

1. `DeviceRepository.listDeviceSiteRefs` 从 main 数据源读取 `device_id -> site_id`。
2. `TelemetryRepository.deviceDimension` 把这些维度转成 jOOQ `VALUES` 派生表。
3. telemetry 查询在 etp_telemetry 内 join 该派生表后执行 group by、CTE、窗口函数。

这能体现多数据源边界，也避免把跨库 join 写成不可运行的 SQL。

## Repository 约束

- Resource 层不写 SQL。
- Service 层不写 SQL，只编排 Repository、Redis 和业务异常。
- Repository 层不返回 jOOQ Record，统一映射成 DTO。
- 复杂 SQL 保留在 Repository，必要处添加中文注释说明 SQL 意图。
