package com.eventbooking.ticketing.ticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.ticketing.ticket.entity.Ticket;
import org.apache.ibatis.annotations.Mapper;

/**
 * 票券 Mapper。
 */
@Mapper
public interface TicketMapper extends BaseMapper<Ticket> {
}
