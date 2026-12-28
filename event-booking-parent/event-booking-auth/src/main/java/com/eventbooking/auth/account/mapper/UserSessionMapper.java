package com.eventbooking.auth.account.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.auth.account.entity.UserSession;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户会话 Mapper。
 */
@Mapper
public interface UserSessionMapper extends BaseMapper<UserSession> {
}
