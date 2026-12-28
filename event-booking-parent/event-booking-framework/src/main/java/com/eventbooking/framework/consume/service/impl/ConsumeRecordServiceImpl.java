package com.eventbooking.framework.consume.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.consume.entity.ConsumeRecord;
import com.eventbooking.framework.consume.mapper.ConsumeRecordMapper;
import com.eventbooking.framework.consume.service.ConsumeRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 消息消费去重实现：先查后插，唯一键冲突兜底。
 */
@Service
@RequiredArgsConstructor
public class ConsumeRecordServiceImpl implements ConsumeRecordService {

    private final ConsumeRecordMapper consumeRecordMapper;

    @Override
    public boolean tryConsume(String consumerGroup, String messageId) {
        Long count = consumeRecordMapper.selectCount(new QueryWrapper<ConsumeRecord>()
                .eq("consumer_group", consumerGroup)
                .eq("message_id", messageId));
        if (count != null && count > 0) {
            return false;
        }
        ConsumeRecord record = new ConsumeRecord();
        record.setConsumerGroup(consumerGroup);
        record.setMessageId(messageId);
        LocalDateTime now = TimeUtils.nowUtc();
        record.setCreateTime(now);
        record.setUpdateTime(now);
        try {
            consumeRecordMapper.insert(record);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }
}
