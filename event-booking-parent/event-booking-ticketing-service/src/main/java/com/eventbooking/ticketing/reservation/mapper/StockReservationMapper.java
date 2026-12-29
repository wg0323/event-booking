package com.eventbooking.ticketing.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.ticketing.reservation.entity.StockReservation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 库存预占 Mapper。
 */
@Mapper
public interface StockReservationMapper extends BaseMapper<StockReservation> {
}
