package cn.energy.telemetry.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** 设备变量相邻采样点的环比增长响应。 */
public record GrowthResponse(
        /** 设备 ID。 */
        Long deviceId,
        /** 遥测变量名。 */
        String variable,
        /** 当前采样时间。 */
        OffsetDateTime time,
        /** 当前采样值。 */
        BigDecimal value,
        /** 上一个采样值，由 SQL lag 窗口函数得到。 */
        BigDecimal previousValue,
        /** 当前值与上一个值的差值。 */
        BigDecimal delta
) {
}
