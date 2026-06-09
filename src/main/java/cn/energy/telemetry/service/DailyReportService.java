package cn.energy.telemetry.service;

import cn.energy.telemetry.dto.DailyReportResponse;
import cn.energy.telemetry.dto.DeviceEnergyAggregate;
import cn.energy.telemetry.exception.ConflictException;
import cn.energy.telemetry.redis.CacheRedisService;
import cn.energy.telemetry.redis.LockRedisService;
import cn.energy.telemetry.repository.DeviceRepository;
import cn.energy.telemetry.repository.ReportRepository;
import cn.energy.telemetry.repository.TelemetryRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** 日报业务服务，串联遥测聚合、报表写入、缓存和 Redis 锁。 */
@ApplicationScoped // CDI 应用级 Bean：报表服务无会话状态。
public class DailyReportService {
    private final DeviceRepository deviceRepository;
    private final TelemetryRepository telemetryRepository;
    private final ReportRepository reportRepository;
    private final CacheRedisService cacheRedisService;
    private final LockRedisService lockRedisService;

    public DailyReportService(DeviceRepository deviceRepository,
                              TelemetryRepository telemetryRepository,
                              ReportRepository reportRepository,
                              CacheRedisService cacheRedisService,
                              LockRedisService lockRedisService) {
        this.deviceRepository = deviceRepository;
        this.telemetryRepository = telemetryRepository;
        this.reportRepository = reportRepository;
        this.cacheRedisService = cacheRedisService;
        this.lockRedisService = lockRedisService;
    }

    /** 生成某天日报，使用 Redis lock 防止并发重复生成。 */
    public DailyReportResponse generate(LocalDate day) {
        String lockKey = "lock:daily-report:" + day;
        Optional<String> token = lockRedisService.tryLock(lockKey, Duration.ofSeconds(60));
        if (token.isEmpty()) {
            throw new ConflictException("daily report is already being generated: " + day);
        }
        try {
            List<DeviceEnergyAggregate> rows = telemetryRepository.aggregateDeviceEnergy(deviceRepository.listDeviceSiteRefs(), day);
            reportRepository.upsertDailyEnergy(day, rows);
            BigDecimal total = rows.stream()
                    .map(DeviceEnergyAggregate::totalValue)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            DailyReportResponse response = new DailyReportResponse(day, rows.size(), total);
            cacheRedisService.set("report:daily:" + day, response, Duration.ofHours(6));
            return response;
        } finally {
            lockRedisService.unlock(lockKey, token.get());
        }
    }

    /** 查询日报摘要，优先读取 Redis cache。 */
    public DailyReportResponse summary(LocalDate day) {
        DailyReportResponse cached = cacheRedisService.get("report:daily:" + day, DailyReportResponse.class);
        if (cached != null) {
            return cached;
        }
        DailyReportResponse response = new DailyReportResponse(day, reportRepository.countForDay(day), reportRepository.totalForDay(day));
        cacheRedisService.set("report:daily:" + day, response, Duration.ofHours(6));
        return response;
    }
}
