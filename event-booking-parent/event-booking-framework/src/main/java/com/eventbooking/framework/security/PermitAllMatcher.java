package com.eventbooking.framework.security;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 解析并匹配白名单配置（条目格式 "METHOD /path/**" 或 "/path/**"）。
 */
@Component
@RequiredArgsConstructor
public class PermitAllMatcher {

    private final SecurityProperties securityProperties;

    public boolean matches(HttpServletRequest request) {
        for (String entry : securityProperties.getPermitAll()) {
            if (buildMatcher(entry).matches(request)) {
                return true;
            }
        }
        return false;
    }

    public List<RequestMatcher> matchers() {
        List<RequestMatcher> matchers = new ArrayList<>();
        for (String entry : securityProperties.getPermitAll()) {
            matchers.add(buildMatcher(entry));
        }
        return matchers;
    }

    private RequestMatcher buildMatcher(String entry) {
        String value = entry == null ? "" : entry.trim();
        int spaceIndex = value.indexOf(' ');
        if (spaceIndex > 0) {
            String method = value.substring(0, spaceIndex).trim();
            String path = value.substring(spaceIndex + 1).trim();
            return new AntPathRequestMatcher(path, method);
        }
        return new AntPathRequestMatcher(value);
    }
}
