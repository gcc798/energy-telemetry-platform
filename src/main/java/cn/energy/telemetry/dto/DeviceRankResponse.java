package cn.energy.telemetry.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 站点内设备能耗排名响应。 */
public record DeviceRankResponse(
        /** 站点 ID。 */
        Long siteId,
        /** 设备 ID。 */
        Long deviceId,
        /** 排名所属日期。 */
        LocalDate day,
        /** 当日总用电量。 */
        BigDecimal totalValue,
        /** 站点内排名序号，从 1 开始。 */
        int rankNo
) {
}
