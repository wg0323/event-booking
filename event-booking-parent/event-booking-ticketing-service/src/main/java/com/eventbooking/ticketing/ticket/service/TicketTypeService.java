package com.eventbooking.ticketing.ticket.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.ticketing.EventTicketTypeSummaryDTO;
import com.eventbooking.api.ticketing.TicketTypeBriefDTO;
import com.eventbooking.ticketing.ticket.dto.TicketTypeCreateDTO;
import com.eventbooking.ticketing.ticket.dto.TicketTypeUpdateDTO;
import com.eventbooking.ticketing.ticket.entity.TicketType;

import java.util.List;

/**
 * 票档配置与只读查询服务。
 */
public interface TicketTypeService extends IService<TicketType> {

    List<TicketTypeBriefDTO> listPublicByEvent(Long eventId);

    List<EventTicketTypeSummaryDTO> listSummaries(List<Long> eventIds);

    List<TicketTypeBriefDTO> listOrganizer(Long userId, Long eventId);

    TicketTypeBriefDTO create(Long userId, Long eventId, TicketTypeCreateDTO dto);

    TicketTypeBriefDTO update(Long userId, Long eventId, Long ticketTypeId, TicketTypeUpdateDTO dto);
}
