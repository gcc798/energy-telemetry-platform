package cn.energy.telemetry.resource;

import cn.energy.telemetry.redis.RateLimitRedisService;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** REST 请求限流过滤器，使用独立 Redis DB 记录每分钟计数。 */
@Provider // Jakarta REST Provider：让 Quarkus 自动发现并注册该过滤器。
@Priority(Priorities.AUTHENTICATION) // 在较早阶段执行，避免业务逻辑先被调用。
public class RateLimitFilter implements ContainerRequestFilter {
    private final RateLimitRedisService rateLimitRedisService;
    private final boolean enabled;
    private final int maxPerMinute;

    public RateLimitFilter(
            RateLimitRedisService rateLimitRedisService,
            @ConfigProperty(name = "energy.rate-limit.enabled", defaultValue = "true") boolean enabled, // MicroProfile Config 注入限流开关。
            @ConfigProperty(name = "energy.rate-limit.per-minute", defaultValue = "100") int maxPerMinute) { // 注入每分钟阈值。
        this.rateLimitRedisService = rateLimitRedisService;
        this.enabled = enabled;
        this.maxPerMinute = maxPerMinute;
    }

    /** 对每个请求按 X-Client-Id 和分钟窗口执行计数限流。 */
    @Override
    public void filter(ContainerRequestContext requestContext) {
        if (!enabled) {
            return;
        }
        String client = requestContext.getHeaderString("X-Client-Id");
        if (client == null || client.isBlank()) {
            client = "anonymous";
        }
        String minute = DateTimeFormatter.ofPattern("yyyyMMddHHmm").format(OffsetDateTime.now());
        if (!rateLimitRedisService.allow("rate:" + client + ":" + minute, maxPerMinute)) {
            requestContext.abortWith(Response.status(429).entity(java.util.Map.of("error", "rate limit exceeded")).build());
        }
    }
}
