package com.eventbooking.ticketing.sale.controller;

import com.eventbooking.api.ticketing.StopSaleRequestDTO;
import com.eventbooking.api.ticketing.StopSaleResultDTO;
import com.eventbooking.common.result.Result;
import com.eventbooking.ticketing.sale.service.EventSaleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 活动停售内部接口（catalog 活动取消 AT 分支调用）。
 */
@Tag(name = "票务内部停售接口", description = "catalog 活动取消时停售票档并更新售卖投影，不经网关对外暴露")
@RestController
@RequestMapping("/internal/ticketing/sale-control")
@RequiredArgsConstructor
public class InternalSaleControlController {

    private final EventSaleService eventSaleService;

    @Operation(summary = "停售活动", description = "更新活动售卖投影为 CANCELLED 并停用该活动全部票档；按活动版本幂等；参与 Seata AT 全局事务")
    @ApiResponse(responseCode = "200", description = "停售成功")
    @PostMapping("/stop-sale")
    public Result<StopSaleResultDTO> stopSale(@RequestBody StopSaleRequestDTO request) {
        return Result.ok(eventSaleService.stopSale(request));
    }
}
