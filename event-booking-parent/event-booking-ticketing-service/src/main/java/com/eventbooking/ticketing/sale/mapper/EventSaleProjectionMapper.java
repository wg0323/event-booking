package com.eventbooking.ticketing.sale.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.ticketing.sale.entity.EventSaleProjection;
import org.apache.ibatis.annotations.Mapper;

/**
 * 活动售卖投影 Mapper。
 */
@Mapper
public interface EventSaleProjectionMapper extends BaseMapper<EventSaleProjection> {
}
