package cn.energy.telemetry.dto;

import java.math.BigDecimal;

/** 单台设备某日用电量聚合结果。 */
public record DeviceEnergyAggregate(
        /** 站点 ID。 */
        Long siteId,
        /** 设备 ID。 */
        Long deviceId,
        /** 聚合总值。 */
        BigDecimal totalValue,
        /** 最大采样值。 */
        BigDecimal maxValue,
        /** 最小采样值。 */
        BigDecimal minValue,
        /** 参与聚合的采样点数量。 */
        int pointCount
) {
}
