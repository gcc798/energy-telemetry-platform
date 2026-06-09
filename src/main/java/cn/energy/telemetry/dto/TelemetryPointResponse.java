package cn.energy.telemetry.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

/** 15 分钟遥测点查询响应。 */
public record TelemetryPointResponse(
        /** 遥测记录 ID。 */
        Long id,
        /** 设备 ID。 */
        Long deviceId,
        /** 遥测变量名。 */
        String variable,
        /** 采样时间。 */
        OffsetDateTime time,
        /** 采样值。 */
        BigDecimal value,
        /** 数据质量。 */
        String quality,
        /** 原始报文或采集侧扩展字段。 */
        Map<String, Object> raw
) {
}
