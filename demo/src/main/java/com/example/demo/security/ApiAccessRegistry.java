package com.example.demo.security;

import com.example.demo.annotations.ApiAccess;
import com.example.demo.enums.AccessType;
import com.example.demo.repository.PermissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import java.util.*;

@Slf4j
@RequiredArgsConstructor
@Component
public class ApiAccessRegistry {

    public record AccessEntry(String httpMethod, PathPattern pattern, AccessType type, String permissionCode) {
    }

    private final ApplicationContext context;
    private final PermissionRepository permissionRepository;

    private final PathPatternParser parser = newParser();

    private static PathPatternParser newParser() {
        return new PathPatternParser();
    }

    private volatile List<AccessEntry> entries = List.of();

    @EventListener(ApplicationReadyEvent.class)
    public void scan() {
        RequestMappingHandlerMapping mapping = context.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class);

        Set<String> existingCodes = new HashSet<>(permissionRepository.findAllCodes());

        List<AccessEntry> result = new ArrayList<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> e : mapping.getHandlerMethods().entrySet()) {
            RequestMappingInfo info = e.getKey();
            HandlerMethod handler = e.getValue();

            // tìm trên method
            ApiAccess access = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), ApiAccess.class);
            if (access == null) {
                // tìm trên class
                access = AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), ApiAccess.class);
            }

            // skip
            if (access == null) {
                continue;
            }

            // annotation thiếu permission
            if (access.type() == AccessType.PERMISSION && access.permission().isBlank()) {
                log.warn("@ApiAccess(PERMISSION) thiếu permission tại {}, API sẽ bị từ chối", handler);
                continue;
            }

            // permission không có trong db
            String code = access.type() == AccessType.PERMISSION ? access.permission() : null;
            if (code != null && !existingCodes.contains(code)) {
                log.warn("@ApiAccess tại {} dùng permission '{}' chưa có trong DB", handler, code);
            }

            // api phải có cả method và path
            if (info.getPathPatternsCondition() == null || info.getMethodsCondition().getMethods().isEmpty()) {
                log.warn("Bỏ qua @ApiAccess tại {} vì mapping không khai báo HTTP method hoặc path", handler);
                continue;
            }

            for (RequestMethod method : info.getMethodsCondition().getMethods()) {
                for (PathPattern p : info.getPathPatternsCondition().getPatterns()) {
                    result.add(new AccessEntry(method.name(), parser.parse(p.getPatternString()), access.type(), code));
                }
            }
        }

        result.sort(Comparator.comparing(AccessEntry::pattern, PathPattern.SPECIFICITY_COMPARATOR));
        this.entries = List.copyOf(result);
        log.info("Đã nạp {} cấu hình @ApiAccess", entries.size());
    }

    public Optional<AccessEntry> match(String method, String path) {
        PathContainer container = PathContainer.parsePath(path);
        return entries.stream()
                .filter(e -> e.httpMethod().equalsIgnoreCase(method))
                .filter(e -> e.pattern().matches(container))
                .findFirst();
    }
}
