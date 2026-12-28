package com.eventbooking.api.auth;

import com.eventbooking.api.auth.fallback.UserClientFallbackFactory;
import com.eventbooking.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 账号服务内部接口：批量用户资料。
 */
@FeignClient(name = "event-booking-auth", path = "/internal/users",
        fallbackFactory = UserClientFallbackFactory.class)
public interface UserClient {

    @PostMapping("/batch")
    Result<List<UserBriefDTO>> batchGetUsers(@RequestBody UserBatchQueryDTO query);
}
