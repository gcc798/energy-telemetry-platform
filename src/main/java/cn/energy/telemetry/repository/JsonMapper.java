package cn.energy.telemetry.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Map;
import org.jooq.JSONB;

/** JSON 转换工具，隔离 DTO Map、Redis JSON 字符串和 jOOQ JSONB 类型。 */
@ApplicationScoped // CDI 应用级 Bean：复用 Quarkus 管理的 ObjectMapper。
public class JsonMapper {
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;

    public JsonMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** 将 Map 转为 jOOQ JSONB，用于写入 PostgreSQL jsonb 字段。 */
    public JSONB toJson(Map<String, Object> value) {
        if (value == null) {
            return null;
        }
        try {
            return JSONB.valueOf(objectMapper.writeValueAsString(value));
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid JSON map", e);
        }
    }

    /** 将 jOOQ JSONB 转为 Map，避免 REST 层暴露 jOOQ 类型。 */
    public Map<String, Object> fromJson(JSONB value) {
        if (value == null || value.data() == null) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(value.data(), MAP_TYPE);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid JSON from database", e);
        }
    }

    /** 将任意对象序列化为 JSON 字符串，供 Redis 缓存使用。 */
    public String write(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid JSON value", e);
        }
    }

    /** 将 JSON 字符串反序列化为指定 DTO 类型。 */
    public <T> T read(String value, Class<T> type) {
        try {
            return objectMapper.readValue(value, type);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid JSON value", e);
        }
    }
}
