package com.eventbooking.ticketing.ticket.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.order.OrderPaidEventDTO;
import com.eventbooking.api.ticketing.TicketRefundRequestDTO;
import com.eventbooking.api.ticketing.TicketRefundResultDTO;
import com.eventbooking.ticketing.ticket.entity.Ticket;
import com.eventbooking.ticketing.ticket.vo.TicketVO;

import java.util.List;

/**
 * 出票、退款作废与票券查询服务。
 */
public interface TicketIssueService extends IService<Ticket> {

    void issueTickets(String messageId, OrderPaidEventDTO event);

    TicketRefundResultDTO voidAndReturnStock(TicketRefundRequestDTO request);

    TicketRefundResultDTO getRefundResult(Long orderId);

    List<TicketVO> listMyTickets(Long userId, String status, String cursor, Integer limit);

    TicketVO getMyTicket(Long userId, Long ticketId);

    List<TicketVO> listByOrder(Long userId, Long orderId);
}
