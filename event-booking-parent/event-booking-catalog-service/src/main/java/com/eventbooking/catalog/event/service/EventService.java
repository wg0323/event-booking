package com.eventbooking.catalog.event.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.catalog.EventSnapshotDTO;
import com.eventbooking.catalog.event.dto.DevSimulateDTO;
import com.eventbooking.catalog.event.dto.EventQueryDTO;
import com.eventbooking.catalog.event.dto.OrganizerEventCancelDTO;
import com.eventbooking.catalog.event.dto.OrganizerEventCreateDTO;
import com.eventbooking.catalog.event.dto.OrganizerEventUpdateDTO;
import com.eventbooking.catalog.event.entity.EventInfo;
import com.eventbooking.catalog.event.vo.EventDetailVO;
import com.eventbooking.catalog.event.vo.EventPageVO;

import java.util.List;

/**
 * 活动目录查询、事件发布与主办方活动管理服务。
 */
public interface EventService extends IService<EventInfo> {

    EventPageVO listEvents(EventQueryDTO query);

    EventPageVO listOrganizerEvents(Long organizerId, String scope, String cursor, Integer limit);

    EventDetailVO getDetail(Long eventId);

    EventSnapshotDTO getSnapshot(Long eventId);

    List<EventSnapshotDTO> batchSnapshots(List<Long> eventIds);

    void simulate(Long eventId, DevSimulateDTO dto);

    EventDetailVO getOrganizerEvent(Long userId, Long eventId);

    EventDetailVO createOrganizerEvent(Long userId, OrganizerEventCreateDTO dto);

    EventDetailVO updateOrganizerEvent(Long userId, Long eventId, OrganizerEventUpdateDTO dto);

    EventDetailVO publishOrganizerEvent(Long userId, Long eventId);

    EventDetailVO cancelOrganizerEvent(Long userId, Long eventId, OrganizerEventCancelDTO dto);
}
