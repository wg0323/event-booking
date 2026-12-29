package com.eventbooking.catalog.review.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.order.OrderPaidEventDTO;
import com.eventbooking.api.order.OrderRefundedEventDTO;
import com.eventbooking.catalog.review.entity.ReviewEligibility;
import com.eventbooking.catalog.review.mapper.ReviewEligibilityMapper;
import com.eventbooking.catalog.review.service.ReviewEligibilityService;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.consume.service.ConsumeRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 评价资格投影服务实现：支付成功置 ACTIVE，整单退款置 REVOKED。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewEligibilityServiceImpl extends ServiceImpl<ReviewEligibilityMapper, ReviewEligibility>
        implements ReviewEligibilityService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_REVOKED = "REVOKED";

    private final ConsumeRecordService consumeRecordService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleOrderPaid(String messageId, OrderPaidEventDTO event) {
        if (event == null || event.getOrderId() == null || event.getEventId() == null || event.getUserId() == null) {
            return;
        }
        if (!consumeRecordService.tryConsume(EventMessageConstant.CONSUMER_GROUP_CATALOG_ORDER, messageId)) {
            return;
        }
        LocalDateTime now = TimeUtils.nowUtc();
        ReviewEligibility existing = getOne(new LambdaQueryWrapper<ReviewEligibility>()
                .eq(ReviewEligibility::getEventId, event.getEventId())
                .eq(ReviewEligibility::getUserId, event.getUserId()), false);
        if (existing == null) {
            ReviewEligibility eligibility = new ReviewEligibility();
            eligibility.setId(IdWorker.getId());
            eligibility.setEventId(event.getEventId());
            eligibility.setUserId(event.getUserId());
            eligibility.setOrderId(event.getOrderId());
            eligibility.setEligibilityStatus(STATUS_ACTIVE);
            eligibility.setCreateTime(now);
            eligibility.setUpdateTime(now);
            try {
                save(eligibility);
            } catch (DuplicateKeyException e) {
                update(null, new LambdaUpdateWrapper<ReviewEligibility>()
                        .eq(ReviewEligibility::getEventId, event.getEventId())
                        .eq(ReviewEligibility::getUserId, event.getUserId())
                        .set(ReviewEligibility::getOrderId, event.getOrderId())
                        .set(ReviewEligibility::getEligibilityStatus, STATUS_ACTIVE)
                        .set(ReviewEligibility::getUpdateTime, now));
            }
        } else if (!STATUS_ACTIVE.equals(existing.getEligibilityStatus())
                || !event.getOrderId().equals(existing.getOrderId())) {
            update(null, new LambdaUpdateWrapper<ReviewEligibility>()
                    .eq(ReviewEligibility::getId, existing.getId())
                    .set(ReviewEligibility::getOrderId, event.getOrderId())
                    .set(ReviewEligibility::getEligibilityStatus, STATUS_ACTIVE)
                    .set(ReviewEligibility::getUpdateTime, now));
        }
        log.info("评价资格投影置为 ACTIVE eventId={} userId={} orderId={}",
                event.getEventId(), event.getUserId(), event.getOrderId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleOrderRefunded(String messageId, OrderRefundedEventDTO event) {
        if (event == null || event.getOrderId() == null || event.getEventId() == null || event.getUserId() == null) {
            return;
        }
        if (!consumeRecordService.tryConsume(EventMessageConstant.CONSUMER_GROUP_CATALOG_ORDER, messageId)) {
            return;
        }
        LocalDateTime now = TimeUtils.nowUtc();
        int updated = baseMapper.update(null, new LambdaUpdateWrapper<ReviewEligibility>()
                .eq(ReviewEligibility::getOrderId, event.getOrderId())
                .eq(ReviewEligibility::getUserId, event.getUserId())
                .set(ReviewEligibility::getEligibilityStatus, STATUS_REVOKED)
                .set(ReviewEligibility::getUpdateTime, now));
        log.info("评价资格投影撤销 eventId={} userId={} orderId={} updated={}",
                event.getEventId(), event.getUserId(), event.getOrderId(), updated);
    }
}
