package com.eventbooking.auth.account.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.auth.UserBriefDTO;
import com.eventbooking.auth.account.dto.MediaUploadDTO;
import com.eventbooking.auth.account.dto.UserInterestUpdateDTO;
import com.eventbooking.auth.account.dto.UserUpdateDTO;
import com.eventbooking.auth.account.entity.UserAccount;
import com.eventbooking.auth.account.vo.UserProfileVO;
import com.eventbooking.framework.storage.vo.StorageUploadVO;

import java.util.List;

/**
 * 用户资料与兴趣服务。
 */
public interface UserService extends IService<UserAccount> {

    UserProfileVO getProfile(Long userId);

    UserProfileVO updateProfile(Long userId, UserUpdateDTO dto);

    UserProfileVO updateInterests(Long userId, UserInterestUpdateDTO dto);

    StorageUploadVO createAvatarUploadUrl(Long userId, MediaUploadDTO dto);

    List<UserBriefDTO> batchGetUsers(List<Long> userIds);
}
