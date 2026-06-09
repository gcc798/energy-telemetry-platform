package cn.energy.telemetry.service;

import cn.energy.telemetry.dto.DeviceRankResponse;
import cn.energy.telemetry.dto.GrowthResponse;
import cn.energy.telemetry.dto.SiteDailyEnergyResponse;
import cn.energy.telemetry.dto.TelemetryBatchResult;
import cn.energy.telemetry.dto.TelemetryPointRequest;
import cn.energy.telemetry.dto.TelemetryPointResponse;
import cn.energy.telemetry.repository.DeviceRepository;
import cn.energy.telemetry.repository.TelemetryRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** 遥测业务服务，负责跨 main/telemetry 数据源的查询编排。 */
@ApplicationScoped // CDI 应用级 Bean：由 Quarkus 容器托管生命周期。
public class TelemetryService {
    private final TelemetryRepository telemetryRepository;
    private final DeviceRepository deviceRepository;

    public TelemetryService(TelemetryRepository telemetryRepository, DeviceRepository deviceRepository) {
        this.telemetryRepository = telemetryRepository;
        this.deviceRepository = deviceRepository;
    }

    /** 批量写入遥测点。 */
    public TelemetryBatchResult batchUpsert(List<TelemetryPointRequest> points) {
        return new TelemetryBatchResult(points.size(), telemetryRepository.batchUpsert(points));
    }

    /** 按设备、变量和时间范围查询遥测点。 */
    public List<TelemetryPointResponse> query(Long deviceId, String variable, OffsetDateTime from, OffsetDateTime to, int limit, int offset) {
        return telemetryRepository.query(deviceId, variable, from, to, limit, offset);
    }

    /** 聚合每个站点某天总用电量。 */
    public List<SiteDailyEnergyResponse> aggregateSiteDaily(LocalDate day) {
        return telemetryRepository.aggregateSiteDaily(deviceRepository.listDeviceSiteRefs(), day);
    }

    /** 查询每个站点的用电量 Top N 设备。 */
    public List<DeviceRankResponse> topDevices(LocalDate day, int topN) {
        return telemetryRepository.topDevicesBySite(deviceRepository.listDeviceSiteRefs(), day, topN);
    }

    /** 查询设备变量环比增长。 */
    public List<GrowthResponse> growth(Long deviceId, String variable, OffsetDateTime from, OffsetDateTime to) {
        return telemetryRepository.growth(deviceId, variable, from, to);
    }

    /** 查询最近一条遥测点。 */
    public TelemetryPointResponse latest(Long deviceId, String variable) {
        return telemetryRepository.latest(deviceId, variable);
    }

    /** 查询质量异常遥测点。 */
    public List<TelemetryPointResponse> badQuality(int limit) {
        return telemetryRepository.badQuality(limit);
    }

    /** 按 raw jsonb 的 source 字段查询。 */
    public List<TelemetryPointResponse> byRawSource(String source, int limit) {
        return telemetryRepository.findByRawSource(source, limit);
    }
}
