package com.eventbooking.catalog.event.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.catalog.EventSnapshotDTO;
import com.eventbooking.catalog.event.dto.DevSimulateDTO;
import com.eventbooking.catalog.event.dto.EventQueryDTO;
import com.eventbooking.catalog.event.entity.EventInfo;
import com.eventbooking.catalog.event.vo.EventDetailVO;
import com.eventbooking.catalog.event.vo.EventPageVO;

import java.util.List;

/**
 * 活动目录查询与事件发布服务。
 */
public interface EventService extends IService<EventInfo> {

    EventPageVO listEvents(EventQueryDTO query);

    EventPageVO listOrganizerEvents(Long organizerId, String scope, String cursor, Integer limit);

    EventDetailVO getDetail(Long eventId);

    EventSnapshotDTO getSnapshot(Long eventId);

    List<EventSnapshotDTO> batchSnapshots(List<Long> eventIds);

    void simulate(Long eventId, DevSimulateDTO dto);
}
