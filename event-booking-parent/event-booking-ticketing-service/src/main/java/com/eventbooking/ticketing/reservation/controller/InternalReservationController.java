package com.eventbooking.ticketing.reservation.controller;

import com.eventbooking.api.ticketing.ReservationOrderDTO;
import com.eventbooking.api.ticketing.ReserveRequestDTO;
import com.eventbooking.api.ticketing.ReserveResultDTO;
import com.eventbooking.common.result.Result;
import com.eventbooking.ticketing.reservation.service.StockReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 库存预占内部接口（order 调用）。
 */
@Tag(name = "票务内部预占接口", description = "服务间库存预占、补预留与按订单查询，不经网关对外暴露")
@RestController
@RequestMapping("/internal/ticketing/reservations")
@RequiredArgsConstructor
public class InternalReservationController {

    private final StockReservationService stockReservationService;

    @Operation(summary = "Try 预留库存", description = "按订单原子校验并锁定库存并写入 RESERVED 预占；条件更新防超卖；同一订单票档重试幂等")
    @ApiResponse(responseCode = "200", description = "预占成功，返回价格与金额快照")
    @PostMapping("/try")
    public Result<ReserveResultDTO> tryReserve(@RequestBody ReserveRequestDTO request) {
        return Result.ok(stockReservationService.tryReserve(request));
    }

    @Operation(summary = "补预留库存", description = "晚期支付（关单后支付成功）场景重新占用库存；已释放预留可重新占用，幂等")
    @ApiResponse(responseCode = "200", description = "补预留成功")
    @PostMapping("/supplement")
    public Result<ReserveResultDTO> supplementReserve(@RequestBody ReserveRequestDTO request) {
        return Result.ok(stockReservationService.supplementReserve(request));
    }

    @Operation(summary = "按订单号查询预占", description = "返回订单各票档预占记录与状态，供订单核对任务使用")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @GetMapping("/orders/{orderNo}")
    public Result<ReservationOrderDTO> getByOrderNo(
            @Parameter(description = "订单号", required = true) @PathVariable String orderNo) {
        return Result.ok(stockReservationService.getByOrderNo(orderNo));
    }
}
