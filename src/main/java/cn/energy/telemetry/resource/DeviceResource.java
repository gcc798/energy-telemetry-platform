package cn.energy.telemetry.resource;

import cn.energy.telemetry.dto.DeviceCreateRequest;
import cn.energy.telemetry.dto.DeviceResponse;
import cn.energy.telemetry.service.DeviceService;
import io.quarkus.logging.Log;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

/** 设备管理 HTTP 入口，缓存和查询策略交给 Service 层处理。 */
@Path("/devices") // Jakarta REST 根路径：所有设备 API 都挂在 /devices 下。
@Consumes(MediaType.APPLICATION_JSON) // 请求体默认使用 JSON。
@Produces(MediaType.APPLICATION_JSON) // 响应体默认输出 JSON。
public class DeviceResource {
    private final DeviceService deviceService;

    public DeviceResource(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    /** 创建设备。 */
    @POST
    public Response create(@Valid DeviceCreateRequest request) { // @Valid 触发请求 DTO 的 Jakarta Bean Validation。
        return Response.status(Response.Status.CREATED).entity(deviceService.create(request)).build();
    }

    /** 分页查询设备列表。 */
    @GET
    public List<DeviceResponse> list(@QueryParam("limit") @DefaultValue("50") int limit,
                                     @QueryParam("offset") @DefaultValue("0") int offset) {
        return deviceService.list(limit, offset);
    }

    /** 查询指定站点下的设备列表。 */
    @GET
    @Path("/site/{siteId}")
    public List<DeviceResponse> listBySite(@PathParam("siteId") Long siteId) {
        return deviceService.listBySite(siteId);
    }

    /** 查询设备详情，Service 层会优先读取 Redis cache。 */
    @GET
    @Path("/{id}")
    public DeviceResponse get(@PathParam("id") Long id) {
        return deviceService.get(id);
    }
}
