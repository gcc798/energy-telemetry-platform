package cn.energy.telemetry.repository;

import static cn.energy.telemetry.jooq.report.Tables.DAILY_ENERGY_REPORT;

import cn.energy.telemetry.config.ReportDsl;
import cn.energy.telemetry.dto.DeviceEnergyAggregate;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.jooq.DSLContext;
import org.jooq.Query;
import org.jooq.impl.DSL;

/** 报表 Repository，只包含 report 数据源上的 jOOQ 查询。 */
@ApplicationScoped // CDI 应用级 Bean：封装报表库访问。
public class ReportRepository {
    private final DSLContext dsl;

    public ReportRepository(@ReportDsl DSLContext dsl) {
        this.dsl = dsl;
    }

    /** 在 jOOQ 事务内批量 upsert 日报明细。 */
    public int upsertDailyEnergy(LocalDate day, List<DeviceEnergyAggregate> rows) {
        return dsl.transactionResult(configuration -> {
            DSLContext tx = DSL.using(configuration);
            List<Query> queries = rows.stream()
                    .map(row -> tx.insertInto(DAILY_ENERGY_REPORT)
                            .set(DAILY_ENERGY_REPORT.REPORT_DAY, day)
                            .set(DAILY_ENERGY_REPORT.SITE_ID, row.siteId())
                            .set(DAILY_ENERGY_REPORT.DEVICE_ID, row.deviceId())
                            .set(DAILY_ENERGY_REPORT.TOTAL_VALUE, row.totalValue())
                            .set(DAILY_ENERGY_REPORT.MAX_VALUE, row.maxValue())
                            .set(DAILY_ENERGY_REPORT.MIN_VALUE, row.minValue())
                            .set(DAILY_ENERGY_REPORT.POINT_COUNT, row.pointCount())
                            .onConflict(DAILY_ENERGY_REPORT.REPORT_DAY, DAILY_ENERGY_REPORT.SITE_ID, DAILY_ENERGY_REPORT.DEVICE_ID)
                            .doUpdate()
                            .set(DAILY_ENERGY_REPORT.TOTAL_VALUE, row.totalValue())
                            .set(DAILY_ENERGY_REPORT.MAX_VALUE, row.maxValue())
                            .set(DAILY_ENERGY_REPORT.MIN_VALUE, row.minValue())
                            .set(DAILY_ENERGY_REPORT.POINT_COUNT, row.pointCount()))
                    .map(Query.class::cast)
                    .toList();
            return java.util.Arrays.stream(tx.batch(queries).execute()).sum();
        });
    }

    /** 汇总某日报表总值。 */
    public BigDecimal totalForDay(LocalDate day) {
        BigDecimal value = dsl.select(DSL.sum(DAILY_ENERGY_REPORT.TOTAL_VALUE))
                .from(DAILY_ENERGY_REPORT)
                .where(DAILY_ENERGY_REPORT.REPORT_DAY.eq(day))
                .fetchOne(0, BigDecimal.class);
        return value == null ? BigDecimal.ZERO : value;
    }

    /** 统计某日报表明细行数。 */
    public int countForDay(LocalDate day) {
        return dsl.fetchCount(DAILY_ENERGY_REPORT, DAILY_ENERGY_REPORT.REPORT_DAY.eq(day));
    }
}
