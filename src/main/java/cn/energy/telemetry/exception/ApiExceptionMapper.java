package cn.energy.telemetry.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;
import org.jooq.exception.DataAccessException;

/** 将业务异常和 jOOQ 数据异常转换为统一 JSON HTTP 响应。 */
@Provider // Jakarta REST Provider：让 Quarkus 自动注册异常映射器。
public class ApiExceptionMapper implements ExceptionMapper<RuntimeException> {

    /** 根据异常类型选择 HTTP 状态码。 */
    @Override
    public Response toResponse(RuntimeException exception) {
        if (exception instanceof NotFoundException) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", exception.getMessage()))
                    .build();
        }
        if (exception instanceof ConflictException) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(Map.of("error", exception.getMessage()))
                    .build();
        }
        if (exception instanceof DataAccessException) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", exception.getMessage()))
                    .build();
        }
        return Response.serverError()
                .entity(Map.of("error", exception.getMessage() == null ? "internal server error" : exception.getMessage()))
                .build();
    }
}
