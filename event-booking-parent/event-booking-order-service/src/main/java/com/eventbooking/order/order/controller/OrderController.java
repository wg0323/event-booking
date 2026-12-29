package com.eventbooking.order.order.controller;

import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.idempotent.Idempotent;
import com.eventbooking.framework.security.CurrentUserProvider;
import com.eventbooking.order.order.dto.CreateOrderDTO;
import com.eventbooking.order.order.dto.PayOrderDTO;
import com.eventbooking.order.order.service.OrderService;
import com.eventbooking.order.order.vo.OrderPageVO;
import com.eventbooking.order.order.vo.OrderVO;
import com.eventbooking.order.order.vo.PayVO;
import com.eventbooking.order.voucher.dto.VoucherValidateDTO;
import com.eventbooking.order.voucher.vo.VoucherValidateVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单与支付发起接口。
 */
@Tag(name = "订单交易", description = "下单锁库存、发起支付、订单查询、取消订单、优惠码校验与主办方订单查看")
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(summary = "创建订单并锁库存", description = "幂等：同一 Idempotency-Key 返回同一订单；校验活动在售、票档库存与限购、优惠码；成功后订单待支付（10 分钟有效）")
    @ApiResponse(responseCode = "200", description = "下单成功，返回订单与支付截止时间")
    @ApiResponse(responseCode = "409", description = "余票不足、活动不可售或状态冲突")
    @ApiResponse(responseCode = "400", description = "参数或优惠码不合法")
    @Idempotent
    @PostMapping("/orders")
    public Result<OrderVO> createOrder(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody CreateOrderDTO dto) {
        return Result.ok(orderService.createOrder(currentUserId(), idempotencyKey, dto));
    }

    @Operation(summary = "发起支付", description = "校验订单归属、待支付与有效期后创建支付单并返回客户端调起参数；同一 Idempotency-Key 幂等返回同一支付单")
    @ApiResponse(responseCode = "200", description = "支付单创建成功，返回调起参数")
    @ApiResponse(responseCode = "409", description = "订单不可支付或已过期")
    @ApiResponse(responseCode = "400", description = "支付渠道不支持")
    @Idempotent
    @PostMapping("/orders/{orderId}/pay")
    public Result<PayVO> payOrder(
            @Parameter(description = "订单 ID", required = true) @PathVariable Long orderId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody PayOrderDTO dto) {
        return Result.ok(orderService.payOrder(currentUserId(), orderId, idempotencyKey, dto));
    }

    @Operation(summary = "查询订单详情", description = "仅可查看本人订单；返回对外状态、是否可支付、明细与金额快照")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @ApiResponse(responseCode = "404", description = "订单不存在")
    @GetMapping("/orders/{orderId}")
    public Result<OrderVO> getOrder(
            @Parameter(description = "订单 ID", required = true) @PathVariable Long orderId) {
        return Result.ok(orderService.getOrder(currentUserId(), orderId));
    }

    @Operation(summary = "取消待支付订单", description = "仅待支付订单本人可取消；CAS 关闭并释放预占库存与优惠码；已关闭订单重复取消幂等返回")
    @ApiResponse(responseCode = "200", description = "取消成功，返回最新订单")
    @ApiResponse(responseCode = "409", description = "订单已支付或当前状态不可取消")
    @Idempotent
    @PostMapping("/orders/{orderId}/cancel")
    public Result<OrderVO> cancelOrder(
            @Parameter(description = "订单 ID", required = true) @PathVariable Long orderId,
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return Result.ok(orderService.cancelOrder(currentUserId(), orderId));
    }

    @Operation(summary = "查询我的订单列表", description = "按订单 ID 倒序游标分页，可按对外状态过滤")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @GetMapping("/orders")
    public Result<OrderPageVO> listOrders(
            @Parameter(description = "订单状态过滤：PENDING_PAYMENT/PAID/CLOSED/REFUNDING/REFUNDED", required = false)
            @RequestParam(required = false) String status,
            @Parameter(description = "分页游标，上一页最后一条订单 ID", required = false)
            @RequestParam(required = false) String cursor,
            @Parameter(description = "每页条数，默认 10，最大 50", required = false)
            @RequestParam(required = false) Integer limit) {
        return Result.ok(orderService.listOrders(currentUserId(), status, cursor, limit));
    }

    @Operation(summary = "校验优惠码", description = "按活动、订单票面金额与用户已用次数校验优惠码是否可用，并返回预计优惠金额")
    @ApiResponse(responseCode = "200", description = "校验完成；valid=false 表示不可用及原因")
    @Idempotent
    @PostMapping("/vouchers/validate")
    public Result<VoucherValidateVO> validateVoucher(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody VoucherValidateDTO dto) {
        return Result.ok(orderService.validateVoucher(currentUserId(), dto));
    }

    @Operation(summary = "主办方查看活动订单", description = "仅活动所属主办方可查看；按订单 ID 倒序游标分页，可按状态过滤")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @ApiResponse(responseCode = "403", description = "无权查看该活动订单")
    @ApiResponse(responseCode = "404", description = "活动不存在")
    @GetMapping("/organizer/events/{eventId}/orders")
    public Result<OrderPageVO> organizerOrders(
            @Parameter(description = "活动 ID", required = true) @PathVariable Long eventId,
            @Parameter(description = "订单状态过滤：PENDING_PAYMENT/PAID/CLOSED/REFUNDING/REFUNDED", required = false)
            @RequestParam(required = false) String status,
            @Parameter(description = "分页游标，上一页最后一条订单 ID", required = false)
            @RequestParam(required = false) String cursor,
            @Parameter(description = "每页条数，默认 10，最大 50", required = false)
            @RequestParam(required = false) Integer limit) {
        return Result.ok(orderService.listOrganizerOrders(currentUserId(), eventId, status, cursor, limit));
    }

    private Long currentUserId() {
        String userId = currentUserProvider.getUserId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return Long.valueOf(userId);
    }
}
