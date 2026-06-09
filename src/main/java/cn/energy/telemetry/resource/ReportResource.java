package cn.energy.telemetry.resource;

import cn.energy.telemetry.dto.DailyReportResponse;
import cn.energy.telemetry.service.DailyReportService;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.time.LocalDate;

/** 报表 HTTP 入口。 */
@Path("/reports") // Jakarta REST 根路径：所有报表 API 都挂在 /reports 下。
@Produces(MediaType.APPLICATION_JSON) // 报表摘要统一输出 JSON。
public class ReportResource {
    private final DailyReportService dailyReportService;

    public ReportResource(DailyReportService dailyReportService) {
        this.dailyReportService = dailyReportService;
    }

    /** 生成指定日期的日报。 */
    @POST
    @Path("/daily-energy")
    public DailyReportResponse generateDaily(@QueryParam("day") String day) {
        return dailyReportService.generate(LocalDate.parse(day));
    }

    /** 查询指定日期的日报摘要。 */
    @GET
    @Path("/daily-energy")
    public DailyReportResponse summary(@QueryParam("day") String day) {
        return dailyReportService.summary(LocalDate.parse(day));
    }
}
