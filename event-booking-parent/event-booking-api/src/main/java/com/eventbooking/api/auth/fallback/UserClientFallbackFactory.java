package com.eventbooking.api.auth.fallback;

import com.eventbooking.api.auth.UserBatchQueryDTO;
import com.eventbooking.api.auth.UserBriefDTO;
import com.eventbooking.api.auth.UserClient;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 用户批量查询降级：显式返回失败。
 */
@Slf4j
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        if (cause instanceof BizException bizException) {
            throw bizException;
        }
        return new UserClient() {
            @Override
            public Result<List<UserBriefDTO>> batchGetUsers(UserBatchQueryDTO query) {
                log.warn("auth-service 批量用户查询降级", cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "账号服务暂不可用");
            }
        };
    }
}
