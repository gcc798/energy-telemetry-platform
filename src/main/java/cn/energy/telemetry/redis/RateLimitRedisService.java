package cn.energy.telemetry.redis;

import io.quarkus.redis.client.RedisClientName;
import io.vertx.mutiny.redis.client.RedisAPI;
import io.vertx.mutiny.redis.client.Response;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

/** rate-limit Redis 客户端封装，按键执行分钟窗口计数。 */
@ApplicationScoped // CDI 应用级 Bean：供请求过滤器复用。
public class RateLimitRedisService {
    private final RedisAPI redis;

    public RateLimitRedisService(@RedisClientName("rate-limit") RedisAPI redis) { // 注入名为 rate-limit 的 Redis 客户端，对应 Redis DB 2。
        this.redis = redis;
    }

    /** 对指定 key 自增并设置 60 秒窗口，返回是否仍在限额内。 */
    public boolean allow(String key, int maxPerMinute) {
        Response count = redis.incr(key).await().indefinitely();
        long value = count.toLong();
        if (value == 1L) {
            redis.expire(List.of(key, "60")).await().indefinitely();
        }
        return value <= maxPerMinute;
    }
}
