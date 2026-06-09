package cn.energy.telemetry.exception;

/** 资源冲突异常，对应 HTTP 409。 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
