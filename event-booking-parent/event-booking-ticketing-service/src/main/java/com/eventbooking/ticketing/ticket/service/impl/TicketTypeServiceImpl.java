package com.eventbooking.ticketing.ticket.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.ticketing.EventTicketTypeSummaryDTO;
import com.eventbooking.api.ticketing.TicketTypeBriefDTO;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.ticketing.ticket.entity.TicketType;
import com.eventbooking.ticketing.ticket.mapper.TicketTypeMapper;
import com.eventbooking.ticketing.ticket.service.TicketTypeService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 票档只读与摘要服务实现。
 */
@Service
public class TicketTypeServiceImpl extends ServiceImpl<TicketTypeMapper, TicketType> implements TicketTypeService {

    private static final String STATUS_ACTIVE = "ACTIVE";

    @Override
    public List<TicketTypeBriefDTO> listPublicByEvent(Long eventId) {
        List<TicketType> ticketTypes = list(new LambdaQueryWrapper<TicketType>()
                .eq(TicketType::getEventId, eventId)
                .eq(TicketType::getTicketTypeStatus, STATUS_ACTIVE)
                .orderByAsc(TicketType::getPriceAmount)
                .orderByAsc(TicketType::getId));
        LocalDateTime now = TimeUtils.nowUtc();
        List<TicketTypeBriefDTO> result = new ArrayList<>();
        for (TicketType ticketType : ticketTypes) {
            result.add(toBrief(ticketType, now));
        }
        return result;
    }

    @Override
    public List<EventTicketTypeSummaryDTO> listSummaries(List<Long> eventIds) {
        List<EventTicketTypeSummaryDTO> result = new ArrayList<>();
        if (eventIds == null || eventIds.isEmpty()) {
            return result;
        }
        List<TicketType> ticketTypes = list(new LambdaQueryWrapper<TicketType>()
                .in(TicketType::getEventId, eventIds)
                .eq(TicketType::getTicketTypeStatus, STATUS_ACTIVE)
                .orderByAsc(TicketType::getPriceAmount)
                .orderByAsc(TicketType::getId));
        LocalDateTime now = TimeUtils.nowUtc();
        Map<Long, List<TicketType>> grouped = new LinkedHashMap<>();
        for (TicketType ticketType : ticketTypes) {
            grouped.computeIfAbsent(ticketType.getEventId(), key -> new ArrayList<>()).add(ticketType);
        }
        for (Map.Entry<Long, List<TicketType>> entry : grouped.entrySet()) {
            List<TicketType> items = entry.getValue();
            items.sort(Comparator.comparing(TicketType::getPriceAmount).thenComparing(TicketType::getId));
            EventTicketTypeSummaryDTO summary = new EventTicketTypeSummaryDTO();
            summary.setEventId(entry.getKey());
            summary.setCurrency(items.get(0).getCurrency());
            summary.setMinPrice(items.get(0).getPriceAmount());
            BigDecimal maxPrice = items.get(0).getPriceAmount();
            List<TicketTypeBriefDTO> briefs = new ArrayList<>(items.size());
            for (TicketType item : items) {
                if (item.getPriceAmount().compareTo(maxPrice) > 0) {
                    maxPrice = item.getPriceAmount();
                }
                briefs.add(toBrief(item, now));
            }
            summary.setMaxPrice(maxPrice);
            summary.setTicketTypes(briefs);
            result.add(summary);
        }
        return result;
    }

    private TicketTypeBriefDTO toBrief(TicketType ticketType, LocalDateTime now) {
        TicketTypeBriefDTO dto = new TicketTypeBriefDTO();
        dto.setId(ticketType.getId());
        dto.setEventId(ticketType.getEventId());
        dto.setName(ticketType.getName());
        dto.setDescription(ticketType.getDescription());
        dto.setPriceAmount(ticketType.getPriceAmount());
        dto.setCurrency(ticketType.getCurrency());
        dto.setSaleStartTime(ticketType.getSaleStartTime());
        dto.setSaleEndTime(ticketType.getSaleEndTime());
        dto.setMinPerOrder(ticketType.getMinPerOrder());
        dto.setMaxPerOrder(ticketType.getMaxPerOrder());
        dto.setSaleStatus(computeSaleStatus(ticketType, now));
        return dto;
    }

    private String computeSaleStatus(TicketType ticketType, LocalDateTime now) {
        if (!STATUS_ACTIVE.equals(ticketType.getTicketTypeStatus())) {
            return "INACTIVE";
        }
        if (ticketType.getSaleStartTime() != null && now.isBefore(ticketType.getSaleStartTime())) {
            return "NOT_ON_SALE";
        }
        if (ticketType.getSaleEndTime() != null && now.isAfter(ticketType.getSaleEndTime())) {
            return "ENDED";
        }
        int total = valueOrZero(ticketType.getTotalStock());
        int sold = valueOrZero(ticketType.getSoldStock());
        int locked = valueOrZero(ticketType.getLockedStock());
        if (total - sold - locked <= 0) {
            return "SOLD_OUT";
        }
        return "ON_SALE";
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }
}
