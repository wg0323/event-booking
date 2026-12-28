package com.eventbooking.framework.consume.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.framework.consume.entity.ConsumeRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 消费去重记录 Mapper。
 */
@Mapper
public interface ConsumeRecordMapper extends BaseMapper<ConsumeRecord> {
}
