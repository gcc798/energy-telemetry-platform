package cn.energy.telemetry.resource;

import cn.energy.telemetry.dto.DeviceRankResponse;
import cn.energy.telemetry.dto.GrowthResponse;
import cn.energy.telemetry.dto.SiteDailyEnergyResponse;
import cn.energy.telemetry.dto.TelemetryBatchResult;
import cn.energy.telemetry.dto.TelemetryPointRequest;
import cn.energy.telemetry.dto.TelemetryPointResponse;
import cn.energy.telemetry.service.TelemetryService;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** 遥测写入和分析查询 HTTP 入口。 */
@Path("/telemetry") // Jakarta REST 根路径：所有遥测 API 都挂在 /telemetry 下。
@Consumes(MediaType.APPLICATION_JSON) // 批量写入接口接收 JSON 数组。
@Produces(MediaType.APPLICATION_JSON) // 查询结果统一输出 JSON。
public class TelemetryResource {
    private final TelemetryService telemetryService;

    public TelemetryResource(TelemetryService telemetryService) {
        this.telemetryService = telemetryService;
    }

    /** 批量写入 15 分钟遥测点，Repository 层使用 jOOQ batch upsert。 */
    @POST
    @Path("/15m/batch")
    public TelemetryBatchResult batchUpsert(List<@Valid TelemetryPointRequest> points) { // 容器元素 @Valid 会校验 List 内每个点位。
        return telemetryService.batchUpsert(points);
    }

    /** 按设备、变量和时间范围查询遥测点。 */
    @GET
    @Path("/query")
    public List<TelemetryPointResponse> query(@QueryParam("deviceId") Long deviceId,
                                              @QueryParam("variable") String variable,
                                              @QueryParam("from") String from,
                                              @QueryParam("to") String to,
                                              @QueryParam("limit") @DefaultValue("100") int limit,
                                              @QueryParam("offset") @DefaultValue("0") int offset) {
        return telemetryService.query(deviceId, variable, OffsetDateTime.parse(from), OffsetDateTime.parse(to), limit, offset);
    }

    /** 按站点聚合某天总用电量。 */
    @GET
    @Path("/site-daily")
    public List<SiteDailyEnergyResponse> siteDaily(@QueryParam("day") String day) {
        return telemetryService.aggregateSiteDaily(LocalDate.parse(day));
    }

    /** 查询每个站点某天用电量 Top N 设备。 */
    @GET
    @Path("/site-top-devices")
    public List<DeviceRankResponse> topDevices(@QueryParam("day") String day,
                                               @QueryParam("topN") @DefaultValue("3") int topN) {
        return telemetryService.topDevices(LocalDate.parse(day), topN);
    }

    /** 查询设备某变量在时间范围内的环比增长。 */
    @GET
    @Path("/growth")
    public List<GrowthResponse> growth(@QueryParam("deviceId") Long deviceId,
                                       @QueryParam("variable") String variable,
                                       @QueryParam("from") String from,
                                       @QueryParam("to") String to) {
        return telemetryService.growth(deviceId, variable, OffsetDateTime.parse(from), OffsetDateTime.parse(to));
    }

    /** 查询指定设备变量的最近一条遥测。 */
    @GET
    @Path("/latest")
    public TelemetryPointResponse latest(@QueryParam("deviceId") Long deviceId,
                                         @QueryParam("variable") String variable) {
        return telemetryService.latest(deviceId, variable);
    }

    /** 查询数据质量非 GOOD 的异常遥测点。 */
    @GET
    @Path("/quality-bad")
    public List<TelemetryPointResponse> badQuality(@QueryParam("limit") @DefaultValue("50") int limit) {
        return telemetryService.badQuality(limit);
    }

    /** 按 raw jsonb 中的 source 字段查询遥测点。 */
    @GET
    @Path("/raw-source")
    public List<TelemetryPointResponse> byRawSource(@QueryParam("source") String source,
                                                   @QueryParam("limit") @DefaultValue("50") int limit) {
        return telemetryService.byRawSource(source, limit);
    }
}
