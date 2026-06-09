package cn.energy.telemetry.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 日报生成或查询的摘要响应。 */
public record DailyReportResponse(
        /** 报表日期。 */
        LocalDate day,
        /** 报表覆盖的设备数量。 */
        int deviceCount,
        /** 当日总用电量。 */
        BigDecimal totalValue
) {
}
