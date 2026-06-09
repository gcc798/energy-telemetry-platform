package cn.energy.telemetry.dto;

/** 设备与站点的轻量维度关系，用于跨数据源分析时传递维度。 */
public record DeviceSiteRef(
        /** 设备 ID。 */
        Long deviceId,
        /** 站点 ID。 */
        Long siteId
) {
}
