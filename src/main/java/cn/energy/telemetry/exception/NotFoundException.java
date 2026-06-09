package cn.energy.telemetry.exception;

/** 资源不存在异常，对应 HTTP 404。 */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
