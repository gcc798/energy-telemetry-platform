package cn.energy.telemetry.resource;

import cn.energy.telemetry.dto.SiteCreateRequest;
import cn.energy.telemetry.dto.SiteResponse;
import cn.energy.telemetry.service.SiteService;
import jakarta.validation.Valid;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

/** 站点管理 HTTP 入口，只负责参数接收和响应组装。 */
@Path("/sites") // Jakarta REST 根路径：所有站点 API 都挂在 /sites 下。
@Consumes(MediaType.APPLICATION_JSON) // 请求体默认使用 JSON。
@Produces(MediaType.APPLICATION_JSON) // 响应体默认输出 JSON。
public class SiteResource {
    private final SiteService siteService;

    public SiteResource(SiteService siteService) {
        this.siteService = siteService;
    }

    /** 创建站点。 */
    @POST
    public Response create(@Valid SiteCreateRequest request) { // @Valid 触发 Hibernate Validator 校验请求 DTO。
        return Response.status(Response.Status.CREATED).entity(siteService.create(request)).build();
    }

    /** 分页查询站点列表。 */
    @GET
    public List<SiteResponse> list(@QueryParam("limit") @DefaultValue("50") int limit,
                                   @QueryParam("offset") @DefaultValue("0") int offset) {
        return siteService.list(limit, offset);
    }

    /** 根据 ID 查询站点详情。 */
    @GET
    @Path("/{id}")
    public SiteResponse get(@PathParam("id") Long id) {
        return siteService.get(id);
    }
}
