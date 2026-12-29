package com.eventbooking.payment.refund.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.payment.refund.entity.RefundRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 退款记录 Mapper。
 */
@Mapper
public interface RefundRecordMapper extends BaseMapper<RefundRecord> {
}
