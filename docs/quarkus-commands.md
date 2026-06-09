# Quarkus 常用命令

以下命令均在工程根目录执行：

```bash
cd ~/dev/code_java/energy-telemetry-platform
```

## 开发模式

```bash
mvn generate-sources quarkus:dev
```

作用：

- 先执行 Flyway Maven Plugin 和 jOOQ Codegen，保证 `target/generated-sources/jooq` 存在。
- 启动 Quarkus 热加载开发模式。
- 修改 Java 或配置后自动重新加载。
- 应用启动时再次执行 Flyway 迁移校验。

## 执行测试

```bash
mvn test
```

作用：

- 编译主代码和测试代码。
- `generate-sources` 阶段会先连接 `application.yaml` 中配置的本机 PostgreSQL，执行 Flyway 迁移并生成 jOOQ 代码。
- 启动 `@QuarkusTest`。
- 通过 Testcontainers 启动 PostgreSQL 和 Redis。

因此执行测试前，本机 PostgreSQL 需要已启动，且 `etp_main`、`etp_telemetry`、`etp_report` 三个 database 已存在。

## 只编译不跑测试

```bash
mvn -DskipTests test
```

适合快速验证语法、依赖和 Quarkus 构建期注入。

## 生成 jOOQ 代码

```bash
mvn generate-sources
```

作用：

- Maven 初始化阶段解析 `src/main/resources/application.yaml`，把 Quarkus 数据源配置转成 Maven 属性。
- Flyway Maven Plugin 连接真实 PostgreSQL，分别迁移 `etp_main`、`etp_telemetry`、`etp_report`。
- jOOQ Codegen 再连接迁移后的真实库读取表、字段、索引、唯一键等元数据。
- 生成 main、telemetry、report 三套 jOOQ 表代码。
- 输出到 `target/generated-sources/jooq`。

首次生成前先执行：

```bash
scripts/create-local-databases.sh
```

Flyway 只负责建表，不负责创建 PostgreSQL database。

## 打包

```bash
mvn package
```

输出：

```text
target/quarkus-app/
```

运行：

```bash
java -jar target/quarkus-app/quarkus-run.jar
```

## 清理构建产物

```bash
mvn clean
```

会删除 `target/`，包括 jOOQ codegen 输出和测试报告。

## 使用指定配置覆盖

Quarkus 支持通过系统属性覆盖配置：

```bash
mvn generate-sources quarkus:dev -Dquarkus.http.port=8081
```

也可以通过环境变量覆盖，例如：

```bash
QUARKUS_HTTP_PORT=8081 mvn generate-sources quarkus:dev
```

## 查看依赖树

```bash
mvn dependency:tree
```

用于排查 Quarkus、jOOQ、PostgreSQL JDBC、Testcontainers 等依赖版本。
