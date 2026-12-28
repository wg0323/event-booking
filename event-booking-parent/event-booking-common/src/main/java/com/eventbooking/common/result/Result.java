package com.eventbooking.common.result;

import lombok.Data;
import org.slf4j.MDC;

/**
 * 统一响应体。
 *
 * @param <T> 数据类型
 */
@Data
public class Result<T> {

    /** 响应码，成功为 OK */
    private String code;

    /** 提示信息 */
    private String message;

    /** 响应数据 */
    private T data;

    /** 链路追踪 ID */
    private String traceId;

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> ok(T data) {
        Result<T> result = new Result<>();
        result.setCode("OK");
        result.setMessage("success");
        result.setData(data);
        result.setTraceId(MDC.get("traceId"));
        return result;
    }

    public static <T> Result<T> fail(String code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        result.setTraceId(MDC.get("traceId"));
        return result;
    }
}
