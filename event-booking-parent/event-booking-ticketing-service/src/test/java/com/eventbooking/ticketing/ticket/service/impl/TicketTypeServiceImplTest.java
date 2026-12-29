package com.eventbooking.ticketing.ticket.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eventbooking.api.catalog.EventClient;
import com.eventbooking.api.ticketing.EventTicketTypeSummaryDTO;
import com.eventbooking.api.ticketing.TicketTypeBriefDTO;
import com.eventbooking.ticketing.ticket.entity.TicketType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

class TicketTypeServiceImplTest {

    @Test
    void should_compute_sale_status_and_price_range() {
        EventClient eventClient = mock(EventClient.class);
        TicketTypeServiceImpl service = spy(new TicketTypeServiceImpl(eventClient));
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        TicketType onSale = ticketType(1L, 100L, "普通票", "299.00", 100, 10, 5,
                now.minusDays(1), now.plusDays(1));
        TicketType soldOut = ticketType(2L, 100L, "早鸟票", "128.00", 50, 50, 0,
                now.minusDays(1), now.plusDays(1));
        TicketType notOnSale = ticketType(3L, 100L, "VIP票", "580.00", 20, 0, 0,
                now.plusDays(2), now.plusDays(5));
        TicketType ended = ticketType(4L, 100L, "现场票", "399.00", 20, 0, 0,
                now.minusDays(5), now.minusDays(1));
        doReturn(List.of(soldOut, onSale, notOnSale, ended)).when(service).list(any(LambdaQueryWrapper.class));

        List<TicketTypeBriefDTO> publicList = service.listPublicByEvent(100L);

        assertEquals(4, publicList.size());
        assertEquals("SOLD_OUT", publicList.get(0).getSaleStatus());
        assertEquals("ON_SALE", publicList.get(1).getSaleStatus());
        assertEquals("NOT_ON_SALE", publicList.get(2).getSaleStatus());
        assertEquals("ENDED", publicList.get(3).getSaleStatus());

        List<EventTicketTypeSummaryDTO> summaries = service.listSummaries(List.of(100L));
        assertEquals(1, summaries.size());
        EventTicketTypeSummaryDTO summary = summaries.get(0);
        assertEquals(0, new BigDecimal("128.00").compareTo(summary.getMinPrice()));
        assertEquals(0, new BigDecimal("580.00").compareTo(summary.getMaxPrice()));
        assertEquals("CNY", summary.getCurrency());
        assertTrue(summary.getTicketTypes().stream().anyMatch(t -> "ON_SALE".equals(t.getSaleStatus())));
    }

    @Test
    void should_return_empty_when_event_ids_empty() {
        EventClient eventClient = mock(EventClient.class);
        TicketTypeServiceImpl service = new TicketTypeServiceImpl(eventClient);

        assertTrue(service.listSummaries(List.of()).isEmpty());
        assertTrue(service.listSummaries(null).isEmpty());
    }

    private TicketType ticketType(Long id, Long eventId, String name, String price, int total, int sold, int locked,
                                  LocalDateTime saleStart, LocalDateTime saleEnd) {
        TicketType ticketType = new TicketType();
        ticketType.setId(id);
        ticketType.setEventId(eventId);
        ticketType.setName(name);
        ticketType.setPriceAmount(new BigDecimal(price));
        ticketType.setCurrency("CNY");
        ticketType.setTotalStock(total);
        ticketType.setSoldStock(sold);
        ticketType.setLockedStock(locked);
        ticketType.setMinPerOrder(1);
        ticketType.setMaxPerOrder(4);
        ticketType.setSaleStartTime(saleStart);
        ticketType.setSaleEndTime(saleEnd);
        ticketType.setTicketTypeStatus("ACTIVE");
        return ticketType;
    }
}
