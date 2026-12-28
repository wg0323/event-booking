package com.eventbooking.auth.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.auth.auth.entity.VerificationCode;
import org.apache.ibatis.annotations.Mapper;

/**
 * 邮箱验证码 Mapper。
 */
@Mapper
public interface VerificationCodeMapper extends BaseMapper<VerificationCode> {
}
