package com.example.demo.security;

import com.example.demo.enums.AccessType;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Objects;

@RequiredArgsConstructor
@Component
@Slf4j
public class ApiRuleAuthorizer {

    private final ApiRuleRegistry apiRuleRegistry;
    private final ApiAccessRegistry apiAccessRegistry;

    public AuthorizationDecision decide(Authentication authentication, HttpServletRequest request) {

        if (authentication == null || authentication instanceof AnonymousAuthenticationToken
                || !authentication.isAuthenticated()) {
            return new AuthorizationDecision(false);
        }

        String path = request.getRequestURI().substring(request.getContextPath().length());

        // có rule skip annotation
        var rule = apiRuleRegistry.match(request.getMethod(), path);
        if (rule.isPresent()) {
            return new AuthorizationDecision(hasAuthority(authentication, rule.get().permissionCode()));
        }

        // k có rule dùng annotation
        var access = apiAccessRegistry.match(request.getMethod(), path);
        if (access.isPresent()) {
            if (access.get().type() == AccessType.AUTHENTICATED) {
                return new AuthorizationDecision(true);
            }
            return new AuthorizationDecision(hasAuthority(authentication, access.get().permissionCode()));
        }

        // k có rule & annotation,
        log.warn("Chưa có api rule hoặc @ApiAccess cho {} {}", request.getMethod(), path);
        return new AuthorizationDecision(false);
    }

    private boolean hasAuthority(Authentication authentication, String required) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> Objects.equals(a.getAuthority(), required));
    }
}
