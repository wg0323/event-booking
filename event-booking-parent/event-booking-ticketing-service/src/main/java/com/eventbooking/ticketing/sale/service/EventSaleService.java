package com.eventbooking.ticketing.sale.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.catalog.CatalogEventDTO;
import com.eventbooking.api.ticketing.StopSaleRequestDTO;
import com.eventbooking.api.ticketing.StopSaleResultDTO;
import com.eventbooking.ticketing.sale.entity.EventSaleProjection;

/**
 * 活动售卖投影与停售服务（含 Seata AT 分支）。
 */
public interface EventSaleService extends IService<EventSaleProjection> {

    EventSaleProjection findByEventId(Long eventId);

    void handleCatalogEvent(String messageId, String eventType, CatalogEventDTO event);

    StopSaleResultDTO stopSale(StopSaleRequestDTO request);
}
