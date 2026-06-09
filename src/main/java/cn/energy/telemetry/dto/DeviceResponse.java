package cn.energy.telemetry.dto;

import java.time.OffsetDateTime;
import java.util.Map;

/** 设备详情响应，包含所属站点的轻量信息。 */
public record DeviceResponse(
        /** 设备 ID。 */
        Long id,
        /** 所属站点 ID。 */
        Long siteId,
        /** 所属站点编码。 */
        String siteCode,
        /** 所属站点名称。 */
        String siteName,
        /** 设备唯一编码。 */
        String code,
        /** 设备名称。 */
        String name,
        /** 设备类型。 */
        String type,
        /** 设备状态。 */
        String status,
        /** 设备扩展属性。 */
        Map<String, Object> metadata,
        /** 创建时间。 */
        OffsetDateTime createdAt
) {
}
