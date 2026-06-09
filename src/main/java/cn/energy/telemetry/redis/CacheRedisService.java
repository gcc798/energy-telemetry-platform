package cn.energy.telemetry.redis;

import cn.energy.telemetry.repository.JsonMapper;
import io.quarkus.redis.client.RedisClientName;
import io.vertx.mutiny.redis.client.RedisAPI;
import io.vertx.mutiny.redis.client.Response;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.List;

/** cache Redis 客户端封装，负责对象 JSON 序列化和 TTL 写入。 */
@ApplicationScoped // CDI 应用级 Bean：RedisAPI 是线程安全客户端代理，可复用。
public class CacheRedisService {
    private final RedisAPI redis;
    private final JsonMapper jsonMapper;

    public CacheRedisService(@RedisClientName("cache") RedisAPI redis, JsonMapper jsonMapper) { // Quarkus @RedisClientName 注入名为 cache 的 Redis 客户端。
        this.redis = redis;
        this.jsonMapper = jsonMapper;
    }

    /** 从缓存读取对象，未命中返回 null。 */
    public <T> T get(String key, Class<T> type) {
        Response response = redis.get(key).await().indefinitely();
        if (response == null) {
            return null;
        }
        return jsonMapper.read(response.toString(), type);
    }

    /** 写入缓存并设置过期时间。 */
    public void set(String key, Object value, Duration ttl) {
        redis.set(List.of(key, jsonMapper.write(value), "EX", String.valueOf(ttl.toSeconds())))
                .await()
                .indefinitely();
    }

    /** 删除指定缓存键。 */
    public void delete(String key) {
        redis.del(List.of(key)).await().indefinitely();
    }
}
