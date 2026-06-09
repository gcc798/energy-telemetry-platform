package cn.energy.telemetry.config;

import jakarta.inject.Qualifier;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** telemetry 数据源 DSLContext 的 CDI 限定符。 */
@Qualifier // Jakarta 限定符：用于区分同类型的多个 Bean。
@Retention(RetentionPolicy.RUNTIME) // 运行期保留，CDI 容器才能读取。
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD}) // 可用于字段、构造器参数和生产者方法。
public @interface TelemetryDsl {
}
