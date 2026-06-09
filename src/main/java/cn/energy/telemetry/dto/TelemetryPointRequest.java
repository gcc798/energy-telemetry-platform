package cn.energy.telemetry.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

/** 15 分钟遥测点写入请求。 */
public record TelemetryPointRequest(
        /** 设备 ID。 */
        @NotNull Long deviceId,
        /** 遥测变量名，例如 energy。 */
        @NotBlank String variable,
        /** 采样时间。 */
        @NotNull OffsetDateTime time,
        /** 采样值。 */
        @NotNull BigDecimal value,
        /** 数据质量，空值时服务端按 GOOD 处理。 */
        String quality,
        /** 原始报文或采集侧扩展字段，最终写入 PostgreSQL jsonb 字段。 */
        Map<String, Object> raw
) {
}
