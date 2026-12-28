package com.eventbooking.auth.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 保存用户兴趣分类请求。
 */
@Data
@Schema(description = "保存用户兴趣分类请求")
public class UserInterestUpdateDTO {

    @Schema(description = "兴趣分类编码列表（0~3 个，合法值：MUSIC/ART/TECH/SPORTS/FOOD/DESIGN）", example = "[\"MUSIC\",\"DESIGN\"]")
    @NotNull(message = "兴趣分类列表不能为空")
    private List<String> categoryCodes;
}
