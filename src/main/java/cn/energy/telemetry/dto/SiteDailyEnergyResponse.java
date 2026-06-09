package cn.energy.telemetry.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 站点每日用电量聚合响应。 */
public record SiteDailyEnergyResponse(
        /** 站点 ID。 */
        Long siteId,
        /** 聚合日期。 */
        LocalDate day,
        /** 站点当日总用电量。 */
        BigDecimal totalValue,
        /** 参与聚合的遥测点数量。 */
        int pointCount
) {
}
