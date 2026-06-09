package cn.energy.telemetry.redis;

import io.quarkus.redis.client.RedisClientName;
import io.vertx.mutiny.redis.client.RedisAPI;
import io.vertx.mutiny.redis.client.Response;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** lock Redis 客户端封装，使用 SET NX EX 模拟分布式锁。 */
@ApplicationScoped // CDI 应用级 Bean：供报表服务复用。
public class LockRedisService {
    private final RedisAPI redis;

    public LockRedisService(@RedisClientName("lock") RedisAPI redis) { // 注入名为 lock 的 Redis 客户端，对应 Redis DB 1。
        this.redis = redis;
    }

    /** 尝试获取锁，成功返回随机 token，失败返回空。 */
    public Optional<String> tryLock(String key, Duration ttl) {
        String token = UUID.randomUUID().toString();
        Response response = redis.set(List.of(key, token, "NX", "EX", String.valueOf(ttl.toSeconds())))
                .await()
                .indefinitely();
        return response == null ? Optional.empty() : Optional.of(token);
    }

    /** 仅当 token 匹配时释放锁，避免误删其它调用方持有的锁。 */
    public void unlock(String key, String token) {
        Response current = redis.get(key).await().indefinitely();
        if (current != null && token.equals(current.toString())) {
            redis.del(List.of(key)).await().indefinitely();
        }
    }
}
