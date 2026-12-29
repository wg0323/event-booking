package com.eventbooking.order.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.order.order.entity.TicketOrder;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单 Mapper。
 */
@Mapper
public interface TicketOrderMapper extends BaseMapper<TicketOrder> {
}
