package com.eventbooking.api.catalog;

import com.eventbooking.api.catalog.fallback.EventClientFallbackFactory;
import com.eventbooking.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 活动目录服务内部只读接口（订阅、提醒、通知渲染使用）。
 */
@FeignClient(name = "event-booking-catalog-service", path = "/internal/catalog",
        fallbackFactory = EventClientFallbackFactory.class)
public interface EventClient {

    @GetMapping("/events/{eventId}/snapshot")
    Result<EventSnapshotDTO> getEventSnapshot(@PathVariable("eventId") Long eventId);

    @PostMapping("/events/batch")
    Result<List<EventSnapshotDTO>> batchGetEventSnapshots(@RequestBody EventBatchQueryDTO query);

    @GetMapping("/organizers/{organizerId}/brief")
    Result<OrganizerBriefDTO> getOrganizerBrief(@PathVariable("organizerId") Long organizerId);

    @PostMapping("/organizers/batch")
    Result<List<OrganizerBriefDTO>> batchGetOrganizerBriefs(@RequestBody OrganizerBatchQueryDTO query);

    @GetMapping("/organizers/by-user/{userId}")
    Result<OrganizerBriefDTO> getOrganizerByUser(@PathVariable("userId") Long userId);

    @GetMapping("/organizers/{organizerId}/owner")
    Result<Boolean> isOrganizerOwner(@PathVariable("organizerId") Long organizerId,
                                     @RequestParam("userId") Long userId);
}
