package com.eventbooking.ticketing.ticket.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.catalog.EventClient;
import com.eventbooking.api.catalog.EventSnapshotDTO;
import com.eventbooking.api.ticketing.EventTicketTypeSummaryDTO;
import com.eventbooking.api.ticketing.TicketTypeBriefDTO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.util.ResultUtils;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.ticketing.ticket.dto.TicketTypeCreateDTO;
import com.eventbooking.ticketing.ticket.dto.TicketTypeUpdateDTO;
import com.eventbooking.ticketing.ticket.entity.TicketType;
import com.eventbooking.ticketing.ticket.mapper.TicketTypeMapper;
import com.eventbooking.ticketing.ticket.service.TicketTypeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 票档配置与只读查询服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TicketTypeServiceImpl extends ServiceImpl<TicketTypeMapper, TicketType>
        implements TicketTypeService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_INACTIVE = "INACTIVE";
    private static final BigDecimal MAX_PRICE = new BigDecimal("9999999999.99");

    private final EventClient eventClient;

    @Override
    public List<TicketTypeBriefDTO> listPublicByEvent(Long eventId) {
        List<TicketType> ticketTypes = list(new LambdaQueryWrapper<TicketType>()
                .eq(TicketType::getEventId, eventId)
                .eq(TicketType::getTicketTypeStatus, STATUS_ACTIVE)
                .orderByAsc(TicketType::getPriceAmount)
                .orderByAsc(TicketType::getId));
        LocalDateTime now = TimeUtils.nowUtc();
        List<TicketTypeBriefDTO> result = new ArrayList<>();
        for (TicketType ticketType : ticketTypes) {
            result.add(toBrief(ticketType, now));
        }
        return result;
    }

    @Override
    public List<EventTicketTypeSummaryDTO> listSummaries(List<Long> eventIds) {
        List<EventTicketTypeSummaryDTO> result = new ArrayList<>();
        if (eventIds == null || eventIds.isEmpty()) {
            return result;
        }
        List<TicketType> ticketTypes = list(new LambdaQueryWrapper<TicketType>()
                .in(TicketType::getEventId, eventIds)
                .eq(TicketType::getTicketTypeStatus, STATUS_ACTIVE)
                .orderByAsc(TicketType::getPriceAmount)
                .orderByAsc(TicketType::getId));
        LocalDateTime now = TimeUtils.nowUtc();
        Map<Long, List<TicketType>> grouped = new LinkedHashMap<>();
        for (TicketType ticketType : ticketTypes) {
            grouped.computeIfAbsent(ticketType.getEventId(), key -> new ArrayList<>()).add(ticketType);
        }
        for (Map.Entry<Long, List<TicketType>> entry : grouped.entrySet()) {
            List<TicketType> items = entry.getValue();
            items.sort(Comparator.comparing(TicketType::getPriceAmount).thenComparing(TicketType::getId));
            EventTicketTypeSummaryDTO summary = new EventTicketTypeSummaryDTO();
            summary.setEventId(entry.getKey());
            summary.setCurrency(items.get(0).getCurrency());
            summary.setMinPrice(items.get(0).getPriceAmount());
            BigDecimal maxPrice = items.get(0).getPriceAmount();
            List<TicketTypeBriefDTO> briefs = new ArrayList<>(items.size());
            for (TicketType item : items) {
                if (item.getPriceAmount().compareTo(maxPrice) > 0) {
                    maxPrice = item.getPriceAmount();
                }
                briefs.add(toBrief(item, now));
            }
            summary.setMaxPrice(maxPrice);
            summary.setTicketTypes(briefs);
            result.add(summary);
        }
        return result;
    }

    @Override
    public List<TicketTypeBriefDTO> listOrganizer(Long userId, Long eventId) {
        requireEventOwner(userId, eventId);
        List<TicketType> ticketTypes = list(new LambdaQueryWrapper<TicketType>()
                .eq(TicketType::getEventId, eventId)
                .orderByAsc(TicketType::getId));
        LocalDateTime now = TimeUtils.nowUtc();
        List<TicketTypeBriefDTO> result = new ArrayList<>(ticketTypes.size());
        for (TicketType ticketType : ticketTypes) {
            result.add(toBrief(ticketType, now));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TicketTypeBriefDTO create(Long userId, Long eventId, TicketTypeCreateDTO dto) {
        requireEventOwner(userId, eventId);
        if (dto == null) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "请求体不能为空");
        }
        String name = dto.getName() == null ? "" : dto.getName().trim();
        if (name.isEmpty()) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "票档名称不能为空");
        }
        BigDecimal price = normalizePrice(dto.getPriceAmount());
        int minPerOrder = dto.getMinPerOrder() == null ? 1 : dto.getMinPerOrder();
        int maxPerOrder = dto.getMaxPerOrder() == null ? 4 : dto.getMaxPerOrder();
        if (minPerOrder > maxPerOrder) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "每单最少购买张数不能大于最多购买张数");
        }
        if (dto.getSaleStartTime() == null || dto.getSaleEndTime() == null
                || !dto.getSaleEndTime().isAfter(dto.getSaleStartTime())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "售卖结束时间必须晚于售卖开始时间");
        }
        LocalDateTime now = TimeUtils.nowUtc();
        TicketType entity = new TicketType();
        entity.setEventId(eventId);
        entity.setName(name);
        entity.setDescription(dto.getDescription());
        entity.setPriceAmount(price);
        entity.setCurrency(normalizeCurrency(dto.getCurrency()));
        entity.setTotalStock(dto.getTotalStock());
        entity.setSoldStock(0);
        entity.setLockedStock(0);
        entity.setMinPerOrder(minPerOrder);
        entity.setMaxPerOrder(maxPerOrder);
        entity.setSaleStartTime(dto.getSaleStartTime());
        entity.setSaleEndTime(dto.getSaleEndTime());
        entity.setTicketTypeStatus(STATUS_ACTIVE);
        entity.setVersion(0);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        try {
            save(entity);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "该活动下已存在同名票档");
        }
        return toBrief(entity, now);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TicketTypeBriefDTO update(Long userId, Long eventId, Long ticketTypeId, TicketTypeUpdateDTO dto) {
        requireEventOwner(userId, eventId);
        TicketType entity = getById(ticketTypeId);
        if (entity == null || !eventId.equals(entity.getEventId())) {
            throw new BizException(ErrorCode.TICKET_TYPE_NOT_FOUND);
        }
        if (dto == null) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "请求体不能为空");
        }
        if (StringUtils.hasText(dto.getName())) {
            entity.setName(dto.getName().trim());
        }
        if (dto.getDescription() != null) {
            entity.setDescription(dto.getDescription());
        }
        if (dto.getPriceAmount() != null) {
            entity.setPriceAmount(normalizePrice(dto.getPriceAmount()));
        }
        int sold = valueOrZero(entity.getSoldStock());
        int locked = valueOrZero(entity.getLockedStock());
        if (dto.getTotalStock() != null) {
            if (dto.getTotalStock() < sold + locked) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "总库存不能小于已售与已锁定数量之和");
            }
            entity.setTotalStock(dto.getTotalStock());
        }
        if (dto.getMinPerOrder() != null) {
            entity.setMinPerOrder(dto.getMinPerOrder());
        }
        if (dto.getMaxPerOrder() != null) {
            entity.setMaxPerOrder(dto.getMaxPerOrder());
        }
        if (entity.getMinPerOrder() == null || entity.getMaxPerOrder() == null
                || entity.getMinPerOrder() > entity.getMaxPerOrder()) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "每单最少购买张数不能大于最多购买张数");
        }
        if (dto.getSaleStartTime() != null) {
            entity.setSaleStartTime(dto.getSaleStartTime());
        }
        if (dto.getSaleEndTime() != null) {
            entity.setSaleEndTime(dto.getSaleEndTime());
        }
        if (entity.getSaleStartTime() == null || entity.getSaleEndTime() == null
                || !entity.getSaleEndTime().isAfter(entity.getSaleStartTime())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "售卖结束时间必须晚于售卖开始时间");
        }
        if (StringUtils.hasText(dto.getTicketTypeStatus())) {
            String status = dto.getTicketTypeStatus().trim().toUpperCase();
            if (!STATUS_ACTIVE.equals(status) && !STATUS_INACTIVE.equals(status)) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "票档状态仅支持 ACTIVE 或 INACTIVE");
            }
            entity.setTicketTypeStatus(status);
        }
        entity.setVersion(valueOrZero(entity.getVersion()) + 1);
        entity.setUpdateTime(TimeUtils.nowUtc());
        try {
            updateById(entity);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "该活动下已存在同名票档");
        }
        return toBrief(entity, TimeUtils.nowUtc());
    }

    private void requireEventOwner(Long userId, Long eventId) {
        EventSnapshotDTO snapshot = ResultUtils.requireOk(eventClient.getEventSnapshot(eventId));
        Boolean owner = ResultUtils.requireOk(eventClient.isOrganizerOwner(snapshot.getOrganizerId(), userId));
        if (!Boolean.TRUE.equals(owner)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权管理该活动的票档");
        }
    }

    private BigDecimal normalizePrice(BigDecimal price) {
        if (price == null) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "价格不能为空");
        }
        if (price.compareTo(BigDecimal.ZERO) < 0 || price.compareTo(MAX_PRICE) > 0) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "价格超出允许范围");
        }
        return price.setScale(2, RoundingMode.HALF_UP);
    }

    private String normalizeCurrency(String currency) {
        if (!StringUtils.hasText(currency)) {
            return "CNY";
        }
        String value = currency.trim().toUpperCase();
        if (value.length() > 8) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "币种编码不合法");
        }
        return value;
    }

    private TicketTypeBriefDTO toBrief(TicketType ticketType, LocalDateTime now) {
        TicketTypeBriefDTO dto = new TicketTypeBriefDTO();
        dto.setId(ticketType.getId());
        dto.setEventId(ticketType.getEventId());
        dto.setName(ticketType.getName());
        dto.setDescription(ticketType.getDescription());
        dto.setPriceAmount(ticketType.getPriceAmount());
        dto.setCurrency(ticketType.getCurrency());
        dto.setSaleStartTime(ticketType.getSaleStartTime());
        dto.setSaleEndTime(ticketType.getSaleEndTime());
        dto.setMinPerOrder(ticketType.getMinPerOrder());
        dto.setMaxPerOrder(ticketType.getMaxPerOrder());
        dto.setSaleStatus(computeSaleStatus(ticketType, now));
        dto.setRemainingStock(Math.max(0, valueOrZero(ticketType.getTotalStock())
                - valueOrZero(ticketType.getSoldStock()) - valueOrZero(ticketType.getLockedStock())));
        dto.setActive(STATUS_ACTIVE.equals(ticketType.getTicketTypeStatus()));
        return dto;
    }

    private String computeSaleStatus(TicketType ticketType, LocalDateTime now) {
        if (!STATUS_ACTIVE.equals(ticketType.getTicketTypeStatus())) {
            return "INACTIVE";
        }
        if (ticketType.getSaleStartTime() != null && now.isBefore(ticketType.getSaleStartTime())) {
            return "NOT_ON_SALE";
        }
        if (ticketType.getSaleEndTime() != null && now.isAfter(ticketType.getSaleEndTime())) {
            return "ENDED";
        }
        int total = valueOrZero(ticketType.getTotalStock());
        int sold = valueOrZero(ticketType.getSoldStock());
        int locked = valueOrZero(ticketType.getLockedStock());
        if (total - sold - locked <= 0) {
            return "SOLD_OUT";
        }
        return "ON_SALE";
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }
}
