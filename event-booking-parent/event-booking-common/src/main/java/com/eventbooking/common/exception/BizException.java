package com.eventbooking.common.exception;

import lombok.Getter;

/**
 * 业务异常，携带错误码与 HTTP 状态。
 */
@Getter
public class BizException extends RuntimeException {

    /** 错误码字符串 */
    private final String code;

    /** HTTP 状态码 */
    private final int httpStatus;

    public BizException(ErrorCode errorCode) {
        this(errorCode.getCode(), errorCode.getMessage(), errorCode.getHttpStatus());
    }

    public BizException(ErrorCode errorCode, String message) {
        this(errorCode.getCode(), message, errorCode.getHttpStatus());
    }

    public BizException(String code, String message, int httpStatus) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }
}
