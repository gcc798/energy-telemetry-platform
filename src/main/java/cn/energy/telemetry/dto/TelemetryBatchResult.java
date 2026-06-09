package cn.energy.telemetry.dto;

/** 批量写入遥测数据的执行结果。 */
public record TelemetryBatchResult(
        /** 请求写入的点位数量。 */
        int requested,
        /** 数据库实际影响行数。 */
        int affected
) {
}
