package cn.energy.telemetry.config;

import io.agroal.api.AgroalDataSource;
import io.quarkus.agroal.DataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;

/** 为三个 Quarkus 命名数据源分别创建 jOOQ DSLContext。 */
@ApplicationScoped // CDI 应用级 Bean：DSLContext 工厂随应用启动创建并复用。
public class JooqConfig {

    /** 生产 main 数据源对应的 DSLContext，用于站点、设备等主数据查询。 */
    @Produces // CDI 生产者方法：把返回值注册为可注入 Bean。
    @ApplicationScoped // 生产出的 DSLContext 以应用级生命周期复用。
    @MainDsl // 自定义限定符：避免三个 DSLContext 注入时产生歧义。
    DSLContext mainDsl(@DataSource("main") AgroalDataSource dataSource) { // Quarkus @DataSource 选择名为 main 的连接池。
        return DSL.using(dataSource, SQLDialect.POSTGRES);
    }

    /** 生产 telemetry 数据源对应的 DSLContext，用于遥测数据写入和分析查询。 */
    @Produces
    @ApplicationScoped
    @TelemetryDsl
    DSLContext telemetryDsl(@DataSource("telemetry") AgroalDataSource dataSource) { // Quarkus @DataSource 选择名为 telemetry 的连接池。
        return DSL.using(dataSource, SQLDialect.POSTGRES);
    }

    /** 生产 report 数据源对应的 DSLContext，用于报表结果写入和查询。 */
    @Produces
    @ApplicationScoped
    @ReportDsl
    DSLContext reportDsl(@DataSource("report") AgroalDataSource dataSource) { // Quarkus @DataSource 选择名为 report 的连接池。
        return DSL.using(dataSource, SQLDialect.POSTGRES);
    }
}
