package cn.energy.telemetry.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.quarkus.jackson.ObjectMapperCustomizer;
import jakarta.inject.Singleton;

/** Jackson 全局配置，负责补充 Quarkus 默认 ObjectMapper 的时间类型支持。 */
@Singleton // Jakarta 单例 Bean：应用生命周期内只创建一个配置对象。
public class JacksonConfig implements ObjectMapperCustomizer {

    /** 注册 Java 8+ 时间类型模块，支持 LocalDate、OffsetDateTime 等 DTO 字段。 */
    @Override
    public void customize(ObjectMapper objectMapper) {
        objectMapper.registerModule(new JavaTimeModule());
    }
}
