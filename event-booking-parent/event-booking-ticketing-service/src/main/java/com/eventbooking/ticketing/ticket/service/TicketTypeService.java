package com.eventbooking.ticketing.ticket.service;

import com.eventbooking.api.ticketing.EventTicketTypeSummaryDTO;
import com.eventbooking.api.ticketing.TicketTypeBriefDTO;
import com.eventbooking.ticketing.ticket.entity.TicketType;

import java.util.List;

/**
 * 票档只读与摘要服务（阶段 1）。
 */
public interface TicketTypeService extends com.baomidou.mybatisplus.spring.service.IService<TicketType> {

    List<TicketTypeBriefDTO> listPublicByEvent(Long eventId);

    List<EventTicketTypeSummaryDTO> listSummaries(List<Long> eventIds);
}
