package com.eventbooking.subscription.subscription.service.impl;

import com.eventbooking.api.catalog.EventClient;
import com.eventbooking.api.catalog.EventSnapshotDTO;
import com.eventbooking.api.catalog.OrganizerBriefDTO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.consume.service.ConsumeRecordService;
import com.eventbooking.framework.outbox.service.OutboxService;
import com.eventbooking.subscription.subscription.mapper.ReminderTaskMapper;
import com.eventbooking.subscription.subscription.mapper.SubscriptionRuleMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceImplTest {

    @Mock
    private SubscriptionRuleMapper subscriptionRuleMapper;
    @Mock
    private ReminderTaskMapper reminderTaskMapper;
    @Mock
    private EventClient eventClient;
    @Mock
    private OutboxService outboxService;
    @Mock
    private ConsumeRecordService consumeRecordService;
    @Mock
    private TransactionTemplate transactionTemplate;

    @InjectMocks
    private SubscriptionServiceImpl subscriptionService;

    @Test
    void should_throw_target_not_found_when_event_missing() {
        when(eventClient.getEventSnapshot(999L)).thenReturn(
                Result.fail(ErrorCode.CATALOG_EVENT_NOT_FOUND.getCode(), "活动不存在"));

        BizException exception = assertThrows(BizException.class,
                () -> subscriptionService.subscribe(1L, "EVENT", 999L));

        assertEquals(ErrorCode.SUBSCRIPTION_TARGET_NOT_FOUND.getCode(), exception.getCode());
        verifyNoInteractions(transactionTemplate, outboxService);
    }

    @Test
    void should_throw_target_unavailable_when_event_cancelled() {
        EventSnapshotDTO snapshot = new EventSnapshotDTO();
        snapshot.setId(2L);
        snapshot.setEventStatus("CANCELLED");
        when(eventClient.getEventSnapshot(2L)).thenReturn(Result.ok(snapshot));

        BizException exception = assertThrows(BizException.class,
                () -> subscriptionService.subscribe(1L, "EVENT", 2L));

        assertEquals(ErrorCode.SUBSCRIPTION_TARGET_UNAVAILABLE.getCode(), exception.getCode());
        verifyNoInteractions(transactionTemplate, outboxService);
    }

    @Test
    void should_throw_target_not_found_when_organizer_missing() {
        when(eventClient.getOrganizerBrief(88L)).thenReturn(
                Result.fail(ErrorCode.CATALOG_ORGANIZER_NOT_FOUND.getCode(), "主办方不存在"));

        BizException exception = assertThrows(BizException.class,
                () -> subscriptionService.subscribe(1L, "ORGANIZER", 88L));

        assertEquals(ErrorCode.SUBSCRIPTION_TARGET_NOT_FOUND.getCode(), exception.getCode());
    }

    @Test
    void should_reject_unknown_target_type() {
        BizException exception = assertThrows(BizException.class,
                () -> subscriptionService.subscribe(1L, "UNKNOWN", 1L));

        assertEquals(ErrorCode.VALIDATION_ERROR.getCode(), exception.getCode());
        verifyNoInteractions(eventClient);
    }

}
