package cn.energy.telemetry.dto;

import java.time.OffsetDateTime;

/** 站点详情响应。 */
public record SiteResponse(
        /** 站点 ID。 */
        Long id,
        /** 站点唯一编码。 */
        String code,
        /** 站点名称。 */
        String name,
        /** 站点位置描述。 */
        String location,
        /** 创建时间。 */
        OffsetDateTime createdAt
) {
}
