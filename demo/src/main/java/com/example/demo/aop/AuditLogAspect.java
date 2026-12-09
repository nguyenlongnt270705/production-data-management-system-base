package com.example.demo.aop;

import com.example.demo.annotations.AuditAction;
import com.example.demo.dto.request.LoginRequest;
import com.example.demo.enums.AuditResult;
import com.example.demo.exception.AppException;
import com.example.demo.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@RequiredArgsConstructor
@Slf4j
public class AuditLogAspect {

    private final AuditLogService auditLogService;

    @Around("@annotation(com.example.demo.annotations.AuditAction)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        String action = method.getAnnotation(AuditAction.class).value();
        String actor = resolveActor(joinPoint.getArgs());
        Long argTargetId = firstLongArg(joinPoint.getArgs());
        long start = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            Long targetId = argTargetId != null ? argTargetId : idOf(result);
            save(action, AuditResult.SUCCESS, actor, targetId, null, null, start);
            return result;
        } catch (Throwable ex) {
            String errorCode = ex instanceof AppException app
                    ? app.getErrorMessage().getErrorCode()
                    : ex.getClass().getSimpleName();
            save(action, AuditResult.FAILED, actor, argTargetId, errorCode, ex.getMessage(), start);
            throw ex;
        }
    }

    private void save(String action, AuditResult result, String actor, Long targetId,
                      String errorCode, String details, long start) {
        long durationMs = (System.nanoTime() - start) / 1_000_000;
        try {
            auditLogService.log(action, result, actor, targetId, errorCode, details, durationMs);
        } catch (Exception e) {
            log.error("Không ghi được audit log. action={}, result={}, actor={}, targetId={}",
                    action, result, actor, targetId, e);
        }
    }

    private static String resolveActor(Object[] args) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return auth.getName();
        }
        // Đăng nhập chưa có JWT → ghi email/sđt đã nhập để trace đăng nhập sai (không bao giờ ghi mật khẩu).
        for (Object arg : args) {
            if (arg instanceof LoginRequest login && login.identifier() != null) {
                return login.identifier().trim();
            }
        }
        return "anonymous";
    }

    private static Long firstLongArg(Object[] args) {
        for (Object arg : args) {
            if (arg instanceof Long id) {
                return id;
            }
        }
        return null;
    }

    /** Thao tác tạo mới không có id trong tham số → lấy getId() của DTO trả về (nếu có). */
    private static Long idOf(Object result) {
        if (result == null) {
            return null;
        }
        try {
            Method getter = result.getClass().getMethod("getId");
            return getter.invoke(result) instanceof Long id ? id : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
