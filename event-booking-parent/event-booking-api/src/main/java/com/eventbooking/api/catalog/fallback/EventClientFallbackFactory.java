package com.eventbooking.api.catalog.fallback;

import com.eventbooking.api.catalog.EventBatchQueryDTO;
import com.eventbooking.api.catalog.EventClient;
import com.eventbooking.api.catalog.EventSnapshotDTO;
import com.eventbooking.api.catalog.OrganizerBatchQueryDTO;
import com.eventbooking.api.catalog.OrganizerBriefDTO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 活动目录内部查询降级：显式返回失败。
 */
@Slf4j
@Component
public class EventClientFallbackFactory implements FallbackFactory<EventClient> {

    @Override
    public EventClient create(Throwable cause) {
        if (cause instanceof BizException bizException) {
            throw bizException;
        }
        return new EventClient() {
            @Override
            public Result<EventSnapshotDTO> getEventSnapshot(Long eventId) {
                log.warn("catalog-service 活动快照降级 eventId={}", eventId, cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "活动目录服务暂不可用");
            }

            @Override
            public Result<List<EventSnapshotDTO>> batchGetEventSnapshots(EventBatchQueryDTO query) {
                log.warn("catalog-service 批量活动快照降级", cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "活动目录服务暂不可用");
            }

            @Override
            public Result<OrganizerBriefDTO> getOrganizerBrief(Long organizerId) {
                log.warn("catalog-service 主办方快照降级 organizerId={}", organizerId, cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "活动目录服务暂不可用");
            }

            @Override
            public Result<List<OrganizerBriefDTO>> batchGetOrganizerBriefs(OrganizerBatchQueryDTO query) {
                log.warn("catalog-service 批量主办方快照降级", cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "活动目录服务暂不可用");
            }

            @Override
            public Result<OrganizerBriefDTO> getOrganizerByUser(Long userId) {
                log.warn("catalog-service 用户主办方查询降级 userId={}", userId, cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "活动目录服务暂不可用");
            }

            @Override
            public Result<Boolean> isOrganizerOwner(Long organizerId, Long userId) {
                log.warn("catalog-service 主办方归属校验降级 organizerId={} userId={}", organizerId, userId, cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "活动目录服务暂不可用");
            }
        };
    }
}
