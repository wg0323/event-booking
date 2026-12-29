package com.eventbooking.ticketing.reservation.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.order.OrderClosedEventDTO;
import com.eventbooking.api.ticketing.ReservationOrderDTO;
import com.eventbooking.api.ticketing.ReserveRequestDTO;
import com.eventbooking.api.ticketing.ReserveResultDTO;
import com.eventbooking.ticketing.reservation.entity.StockReservation;

/**
 * 库存预占服务（Try / 补预留 / 释放 / 查询）。
 */
public interface StockReservationService extends IService<StockReservation> {

    ReserveResultDTO tryReserve(ReserveRequestDTO request);

    ReserveResultDTO supplementReserve(ReserveRequestDTO request);

    ReservationOrderDTO getByOrderNo(String orderNo);

    void releaseByOrderNo(String orderNo);

    void handleOrderClosed(String messageId, OrderClosedEventDTO event);

    int releaseExpired();

    void reconcileAndLog();
}
