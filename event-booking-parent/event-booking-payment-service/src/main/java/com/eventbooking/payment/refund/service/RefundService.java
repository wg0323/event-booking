package com.eventbooking.payment.refund.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.payment.RefundResultDTO;
import com.eventbooking.api.payment.RefundSubmitDTO;
import com.eventbooking.payment.gateway.VerifiedNotification;
import com.eventbooking.payment.refund.entity.RefundRecord;

/**
 * 退款服务：提交、查询与补偿。
 */
public interface RefundService extends IService<RefundRecord> {

    RefundResultDTO submitRefund(RefundSubmitDTO dto);

    RefundResultDTO getRefund(String refundNo);

    void syncPendingRefunds();

    RefundResultDTO getRefundResult(String refundNo);

    String applyRefundNotification(VerifiedNotification notification);

    RefundRecord findByRefundNo(String refundNo);
}
