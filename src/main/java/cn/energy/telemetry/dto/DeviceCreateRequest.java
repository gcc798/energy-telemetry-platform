package cn.energy.telemetry.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

/** 创建设备请求。 */
public record DeviceCreateRequest(
        /** 所属站点 ID，不能为空。 */
        @NotNull Long siteId,
        /** 设备唯一编码，不能为空。 */
        @NotBlank String code,
        /** 设备名称，不能为空。 */
        @NotBlank String name,
        /** 设备类型，例如 METER、INVERTER。 */
        @NotBlank String type,
        /** 设备状态，例如 ONLINE、OFFLINE。 */
        @NotBlank String status,
        /** 设备扩展属性，最终写入 PostgreSQL jsonb 字段。 */
        Map<String, Object> metadata
) {
}
