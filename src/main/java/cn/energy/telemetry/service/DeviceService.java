package cn.energy.telemetry.service;

import cn.energy.telemetry.dto.DeviceCreateRequest;
import cn.energy.telemetry.dto.DeviceResponse;
import cn.energy.telemetry.exception.NotFoundException;
import cn.energy.telemetry.redis.CacheRedisService;
import cn.energy.telemetry.repository.DeviceRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.util.List;

/** 设备业务服务，负责设备缓存策略和 Repository 编排。 */
@ApplicationScoped // CDI 应用级 Bean：服务无状态，适合全局复用。
public class DeviceService {
    private static final Duration DEVICE_CACHE_TTL = Duration.ofMinutes(10);

    private final DeviceRepository deviceRepository;
    private final CacheRedisService cacheRedisService;

    public DeviceService(DeviceRepository deviceRepository, CacheRedisService cacheRedisService) {
        this.deviceRepository = deviceRepository;
        this.cacheRedisService = cacheRedisService;
    }

    /** 创建设备后立即写入缓存，便于后续详情查询命中 Redis。 */
    public DeviceResponse create(DeviceCreateRequest request) {
        DeviceResponse response = deviceRepository.create(request);
        cacheRedisService.set(cacheKey(response.id()), response, DEVICE_CACHE_TTL);
        return response;
    }

    /** 分页查询设备列表。 */
    public List<DeviceResponse> list(int limit, int offset) {
        return deviceRepository.list(limit, offset);
    }

    /** 查询某个站点下的设备。 */
    public List<DeviceResponse> listBySite(Long siteId) {
        return deviceRepository.listBySite(siteId);
    }

    /** 查询设备详情，先读 Redis cache，未命中再查 main 数据源。 */
    public DeviceResponse get(Long id) {
        DeviceResponse cached = cacheRedisService.get(cacheKey(id), DeviceResponse.class);
        if (cached != null) {
            return cached;
        }
        DeviceResponse response = deviceRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("device not found: " + id));
        cacheRedisService.set(cacheKey(id), response, DEVICE_CACHE_TTL);
        return response;
    }

    private String cacheKey(Long id) {
        return "device:" + id;
    }
}
