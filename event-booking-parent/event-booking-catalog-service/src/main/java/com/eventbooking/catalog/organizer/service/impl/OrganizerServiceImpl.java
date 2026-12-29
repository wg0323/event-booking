package com.eventbooking.catalog.organizer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.catalog.OrganizerBriefDTO;
import com.eventbooking.catalog.event.entity.EventInfo;
import com.eventbooking.catalog.event.mapper.EventInfoMapper;
import com.eventbooking.catalog.organizer.dto.OrganizerApplyDTO;
import com.eventbooking.catalog.organizer.dto.OrganizerUpdateDTO;
import com.eventbooking.catalog.organizer.dto.PayoutOnboardingDTO;
import com.eventbooking.catalog.organizer.entity.OrganizerPayoutAccount;
import com.eventbooking.catalog.organizer.entity.OrganizerProfile;
import com.eventbooking.catalog.organizer.mapper.OrganizerPayoutAccountMapper;
import com.eventbooking.catalog.organizer.mapper.OrganizerProfileMapper;
import com.eventbooking.catalog.organizer.service.OrganizerService;
import com.eventbooking.catalog.organizer.vo.OrganizerAccountVO;
import com.eventbooking.catalog.organizer.vo.OrganizerVO;
import com.eventbooking.catalog.organizer.vo.PayoutAccountVO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.storage.service.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 主办方账号管理、公开查询与内部简要信息服务实现。
 */
@Service
@RequiredArgsConstructor
public class OrganizerServiceImpl extends ServiceImpl<OrganizerProfileMapper, OrganizerProfile>
        implements OrganizerService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_ACTIVE = "ACTIVE";

    private final EventInfoMapper eventInfoMapper;
    private final OrganizerPayoutAccountMapper payoutAccountMapper;
    private final StorageService storageService;

    @Override
    public OrganizerVO getOrganizer(Long organizerId) {
        OrganizerProfile profile = requireProfile(organizerId);
        OrganizerVO vo = new OrganizerVO();
        vo.setId(profile.getId());
        vo.setName(profile.getName());
        vo.setBio(profile.getBio());
        vo.setAvatarUrl(storageService.presignedGetUrl(profile.getAvatarObjectKey()));
        vo.setOrganizerStatus(profile.getOrganizerStatus());
        Long count = eventInfoMapper.selectCount(new LambdaQueryWrapper<EventInfo>()
                .eq(EventInfo::getOrganizerId, organizerId)
                .eq(EventInfo::getEventStatus, "PUBLISHED")
                .gt(EventInfo::getEndTime, TimeUtils.nowUtc()));
        vo.setEventCount(count == null ? 0 : count.intValue());
        return vo;
    }

    @Override
    public OrganizerProfile requireProfile(Long organizerId) {
        OrganizerProfile profile = getById(organizerId);
        if (profile == null) {
            throw new BizException(ErrorCode.CATALOG_ORGANIZER_NOT_FOUND);
        }
        return profile;
    }

    @Override
    public OrganizerBriefDTO getBrief(Long organizerId) {
        return toBrief(requireProfile(organizerId));
    }

    @Override
    public List<OrganizerBriefDTO> batchGetBriefs(List<Long> organizerIds) {
        List<OrganizerBriefDTO> result = new ArrayList<>();
        if (organizerIds == null || organizerIds.isEmpty()) {
            return result;
        }
        List<OrganizerProfile> profiles = listByIds(organizerIds);
        for (OrganizerProfile profile : profiles) {
            result.add(toBrief(profile));
        }
        return result;
    }

    @Override
    public OrganizerProfile requireByUserId(Long userId) {
        OrganizerProfile profile = getOne(new LambdaQueryWrapper<OrganizerProfile>()
                .eq(OrganizerProfile::getUserId, userId), false);
        if (profile == null) {
            throw new BizException(ErrorCode.CATALOG_ORGANIZER_NOT_FOUND_BY_USER);
        }
        return profile;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrganizerAccountVO applyOrganizer(Long userId, OrganizerApplyDTO dto) {
        OrganizerProfile existing = getOne(new LambdaQueryWrapper<OrganizerProfile>()
                .eq(OrganizerProfile::getUserId, userId), false);
        if (existing != null) {
            throw new BizException(ErrorCode.CATALOG_ORGANIZER_ALREADY_EXISTS);
        }
        if (dto == null || !StringUtils.hasText(dto.getName())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "主办方名称不能为空");
        }
        LocalDateTime now = TimeUtils.nowUtc();
        OrganizerProfile profile = new OrganizerProfile();
        profile.setUserId(userId);
        profile.setName(dto.getName().trim());
        profile.setBio(dto.getBio());
        profile.setAvatarObjectKey(dto.getAvatarObjectKey());
        profile.setContactEmail(dto.getContactEmail());
        profile.setOrganizerStatus(STATUS_PENDING);
        profile.setCreateTime(now);
        profile.setUpdateTime(now);
        try {
            save(profile);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.CATALOG_ORGANIZER_ALREADY_EXISTS);
        }
        return buildAccountVO(profile);
    }

    @Override
    public OrganizerAccountVO getMyOrganizer(Long userId) {
        return buildAccountVO(requireByUserId(userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrganizerAccountVO updateMyOrganizer(Long userId, OrganizerUpdateDTO dto) {
        OrganizerProfile profile = requireByUserId(userId);
        if (dto == null) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "请求体不能为空");
        }
        if (StringUtils.hasText(dto.getName())) {
            profile.setName(dto.getName().trim());
        }
        if (dto.getBio() != null) {
            profile.setBio(dto.getBio());
        }
        if (dto.getAvatarObjectKey() != null) {
            profile.setAvatarObjectKey(dto.getAvatarObjectKey());
        }
        if (dto.getContactEmail() != null) {
            profile.setContactEmail(dto.getContactEmail());
        }
        profile.setUpdateTime(TimeUtils.nowUtc());
        updateById(profile);
        return buildAccountVO(profile);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrganizerAccountVO onboardPayoutAccount(Long userId, PayoutOnboardingDTO dto) {
        OrganizerProfile profile = requireByUserId(userId);
        if (!STATUS_ACTIVE.equals(profile.getOrganizerStatus())) {
            throw new BizException(ErrorCode.CATALOG_ORGANIZER_NOT_ACTIVE);
        }
        if (dto == null || !StringUtils.hasText(dto.getProvider())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "收款渠道不能为空");
        }
        String provider = dto.getProvider().trim().toUpperCase();
        if (!"WECHAT".equals(provider) && !"ALIPAY".equals(provider)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "收款渠道仅支持 WECHAT 或 ALIPAY");
        }
        LocalDateTime now = TimeUtils.nowUtc();
        OrganizerPayoutAccount account = payoutAccountMapper.selectOne(
                new LambdaQueryWrapper<OrganizerPayoutAccount>()
                        .eq(OrganizerPayoutAccount::getOrganizerId, profile.getId())
                        .eq(OrganizerPayoutAccount::getProvider, provider), false);
        if (account == null) {
            account = new OrganizerPayoutAccount();
            account.setOrganizerId(profile.getId());
            account.setProvider(provider);
            account.setProviderAccountId("MOCK_ACCT_" + profile.getId() + "_" + provider);
            account.setAccountStatus(STATUS_ACTIVE);
            account.setPayoutsEnabled(1);
            account.setCreateTime(now);
            account.setUpdateTime(now);
            payoutAccountMapper.insert(account);
        } else {
            account.setProviderAccountId("MOCK_ACCT_" + profile.getId() + "_" + provider);
            account.setAccountStatus(STATUS_ACTIVE);
            account.setPayoutsEnabled(1);
            account.setUpdateTime(now);
            payoutAccountMapper.updateById(account);
        }
        return buildAccountVO(profile);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrganizerAccountVO activateOrganizerForDev(Long organizerId) {
        OrganizerProfile profile = requireProfile(organizerId);
        profile.setOrganizerStatus(STATUS_ACTIVE);
        profile.setUpdateTime(TimeUtils.nowUtc());
        updateById(profile);
        return buildAccountVO(profile);
    }

    @Override
    public OrganizerPayoutAccount findActivePayoutAccount(Long organizerId, boolean requireActive,
                                                          boolean requirePayoutsEnabled) {
        List<OrganizerPayoutAccount> accounts = payoutAccountMapper.selectList(
                new LambdaQueryWrapper<OrganizerPayoutAccount>()
                        .eq(OrganizerPayoutAccount::getOrganizerId, organizerId));
        for (OrganizerPayoutAccount account : accounts) {
            boolean statusOk = !requireActive || STATUS_ACTIVE.equals(account.getAccountStatus());
            boolean payoutsOk = !requirePayoutsEnabled
                    || (account.getPayoutsEnabled() != null && account.getPayoutsEnabled() == 1);
            if (statusOk && payoutsOk) {
                return account;
            }
        }
        return null;
    }

    private OrganizerAccountVO buildAccountVO(OrganizerProfile profile) {
        OrganizerAccountVO vo = new OrganizerAccountVO();
        vo.setId(profile.getId());
        vo.setUserId(profile.getUserId());
        vo.setName(profile.getName());
        vo.setBio(profile.getBio());
        vo.setAvatarObjectKey(profile.getAvatarObjectKey());
        vo.setAvatarUrl(storageService.presignedGetUrl(profile.getAvatarObjectKey()));
        vo.setContactEmail(profile.getContactEmail());
        vo.setOrganizerStatus(profile.getOrganizerStatus());
        List<PayoutAccountVO> payoutAccounts = new ArrayList<>();
        List<OrganizerPayoutAccount> accounts = payoutAccountMapper.selectList(
                new LambdaQueryWrapper<OrganizerPayoutAccount>()
                        .eq(OrganizerPayoutAccount::getOrganizerId, profile.getId()));
        for (OrganizerPayoutAccount account : accounts) {
            PayoutAccountVO payoutVO = new PayoutAccountVO();
            payoutVO.setId(account.getId());
            payoutVO.setProvider(account.getProvider());
            payoutVO.setProviderAccountId(account.getProviderAccountId());
            payoutVO.setAccountStatus(account.getAccountStatus());
            payoutVO.setPayoutsEnabled(account.getPayoutsEnabled() != null && account.getPayoutsEnabled() == 1);
            payoutAccounts.add(payoutVO);
        }
        vo.setPayoutAccounts(payoutAccounts);
        return vo;
    }

    private OrganizerBriefDTO toBrief(OrganizerProfile profile) {
        OrganizerBriefDTO dto = new OrganizerBriefDTO();
        dto.setId(profile.getId());
        dto.setName(profile.getName());
        dto.setBio(profile.getBio());
        dto.setAvatarObjectKey(profile.getAvatarObjectKey());
        dto.setAvatarUrl(storageService.presignedGetUrl(profile.getAvatarObjectKey()));
        dto.setOrganizerStatus(profile.getOrganizerStatus());
        return dto;
    }
}
