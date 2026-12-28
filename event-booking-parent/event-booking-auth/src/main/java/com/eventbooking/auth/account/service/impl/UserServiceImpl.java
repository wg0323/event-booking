package com.eventbooking.auth.account.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.auth.UserBriefDTO;
import com.eventbooking.auth.account.dto.MediaUploadDTO;
import com.eventbooking.auth.account.dto.UserInterestUpdateDTO;
import com.eventbooking.auth.account.dto.UserUpdateDTO;
import com.eventbooking.auth.account.entity.UserAccount;
import com.eventbooking.auth.account.entity.UserInterest;
import com.eventbooking.auth.account.mapper.UserAccountMapper;
import com.eventbooking.auth.account.mapper.UserInterestMapper;
import com.eventbooking.auth.account.service.UserService;
import com.eventbooking.auth.account.vo.UserProfileVO;
import com.eventbooking.common.enums.CategoryEnum;
import com.eventbooking.common.enums.CityEnum;
import com.eventbooking.common.enums.CountryEnum;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.storage.service.StorageService;
import com.eventbooking.framework.storage.vo.StorageUploadVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 用户资料与兴趣服务实现。
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserAccountMapper, UserAccount> implements UserService {

    private static final String AVATAR_PREFIX = "avatar/";
    private static final Set<String> AVATAR_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final UserInterestMapper userInterestMapper;
    private final StorageService storageService;

    @Override
    public UserProfileVO getProfile(Long userId) {
        UserAccount account = requireActiveAccount(userId);
        return toProfile(account);
    }

    @Override
    public UserProfileVO updateProfile(Long userId, UserUpdateDTO dto) {
        UserAccount account = requireActiveAccount(userId);
        if (dto.getDisplayName() != null) {
            String displayName = dto.getDisplayName().trim();
            if (displayName.isEmpty()) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "昵称不能为空");
            }
            account.setDisplayName(displayName);
        }
        if (dto.getAvatarObjectKey() != null) {
            String key = dto.getAvatarObjectKey().trim();
            if (!key.startsWith(AVATAR_PREFIX) || key.contains("..")) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "头像对象 key 非法");
            }
            account.setAvatarObjectKey(key);
        }
        if (dto.getBirthDate() != null) {
            account.setBirthDate(dto.getBirthDate());
        }
        if (dto.getCityCode() != null) {
            if (CityEnum.fromCode(dto.getCityCode()) == null) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "城市编码不合法");
            }
            account.setCityCode(dto.getCityCode());
        }
        if (dto.getCountryCode() != null) {
            if (CountryEnum.fromCode(dto.getCountryCode()) == null) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "国家/地区编码不合法");
            }
            account.setCountryCode(dto.getCountryCode());
        }
        if (dto.getBio() != null) {
            account.setBio(dto.getBio().trim());
        }
        if (dto.getOnboardingCompleted() != null) {
            account.setOnboardingCompleted(dto.getOnboardingCompleted());
        }
        account.setUpdateTime(TimeUtils.nowUtc());
        updateById(account);
        return toProfile(account);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserProfileVO updateInterests(Long userId, UserInterestUpdateDTO dto) {
        requireActiveAccount(userId);
        List<String> rawCodes = dto.getCategoryCodes();
        if (rawCodes == null) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "兴趣分类列表不能为空");
        }
        Set<String> codes = new LinkedHashSet<>();
        for (String raw : rawCodes) {
            if (raw == null || raw.trim().isEmpty()) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "兴趣分类编码不能为空");
            }
            String code = raw.trim();
            if (CategoryEnum.fromCode(code) == null) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "兴趣分类编码不合法: " + code);
            }
            codes.add(code);
        }
        if (codes.size() > 3) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "兴趣分类最多选择 3 个");
        }
        userInterestMapper.delete(new LambdaQueryWrapper<UserInterest>().eq(UserInterest::getUserId, userId));
        LocalDateTime now = TimeUtils.nowUtc();
        for (String code : codes) {
            UserInterest interest = new UserInterest();
            interest.setUserId(userId);
            interest.setCategoryCode(code);
            interest.setCreateTime(now);
            interest.setUpdateTime(now);
            userInterestMapper.insert(interest);
        }
        return getProfile(userId);
    }

    @Override
    public StorageUploadVO createAvatarUploadUrl(Long userId, MediaUploadDTO dto) {
        requireActiveAccount(userId);
        String contentType = dto.getContentType().trim().toLowerCase();
        if (!AVATAR_CONTENT_TYPES.contains(contentType)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "仅支持 image/jpeg、image/png、image/webp");
        }
        String extension = switch (contentType) {
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> "jpg";
        };
        String objectKey = AVATAR_PREFIX + userId + "-" + UUID.randomUUID().toString().replace("-", "") + "." + extension;
        StorageUploadVO upload = storageService.presignedPutUrl(objectKey, contentType);
        if (upload == null) {
            throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR, "对象存储暂不可用");
        }
        return upload;
    }

    @Override
    public List<UserBriefDTO> batchGetUsers(List<Long> userIds) {
        List<UserBriefDTO> result = new ArrayList<>();
        if (userIds == null || userIds.isEmpty()) {
            return result;
        }
        List<UserAccount> accounts = listByIds(userIds);
        for (UserAccount account : accounts) {
            UserBriefDTO dto = new UserBriefDTO();
            dto.setId(account.getId());
            dto.setDisplayName(account.getDisplayName());
            dto.setAvatarObjectKey(account.getAvatarObjectKey());
            dto.setAvatarUrl(storageService.presignedGetUrl(account.getAvatarObjectKey()));
            result.add(dto);
        }
        return result;
    }

    private UserAccount requireActiveAccount(Long userId) {
        UserAccount account = getById(userId);
        if (account == null || "DELETED".equals(account.getAccountStatus())) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return account;
    }

    private UserProfileVO toProfile(UserAccount account) {
        UserProfileVO vo = new UserProfileVO();
        vo.setId(account.getId());
        vo.setEmail(account.getEmail());
        vo.setDisplayName(account.getDisplayName());
        vo.setAvatarObjectKey(account.getAvatarObjectKey());
        vo.setAvatarUrl(storageService.presignedGetUrl(account.getAvatarObjectKey()));
        vo.setBirthDate(account.getBirthDate());
        vo.setCityCode(account.getCityCode());
        vo.setCityName(CityEnum.nameOf(account.getCityCode()));
        vo.setCountryCode(account.getCountryCode());
        vo.setBio(account.getBio());
        vo.setOnboardingCompleted(Boolean.TRUE.equals(account.getOnboardingCompleted()));
        vo.setEmailVerified(account.getEmailVerifiedTime() != null);
        List<UserInterest> interests = userInterestMapper.selectList(
                new LambdaQueryWrapper<UserInterest>().eq(UserInterest::getUserId, account.getId())
                        .orderByAsc(UserInterest::getId));
        List<String> codes = new ArrayList<>();
        for (UserInterest interest : interests) {
            codes.add(interest.getCategoryCode());
        }
        vo.setInterests(codes);
        return vo;
    }
}
