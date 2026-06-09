package cn.energy.telemetry.dto;

import jakarta.validation.constraints.NotBlank;

/** 创建站点请求。 */
public record SiteCreateRequest(
        /** 站点唯一编码。 */
        @NotBlank String code,
        /** 站点名称。 */
        @NotBlank String name,
        /** 站点位置描述。 */
        String location
) {
}
