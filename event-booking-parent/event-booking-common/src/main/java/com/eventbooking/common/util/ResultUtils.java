package com.eventbooking.common.util;

import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;

/**
 * 跨服务 Result 统一校验工具：非 OK 统一抛出业务异常。
 */
public final class ResultUtils {

    private ResultUtils() {
    }

    public static <T> T requireOk(Result<T> result) {
        if (result == null) {
            throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR);
        }
        if (!"OK".equals(result.getCode())) {
            ErrorCode errorCode = ErrorCode.fromCode(result.getCode());
            if (errorCode != null) {
                String message = result.getMessage() == null || result.getMessage().isBlank()
                        ? errorCode.getMessage() : result.getMessage();
                throw new BizException(errorCode, message);
            }
            throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR);
        }
        return result.getData();
    }
}
