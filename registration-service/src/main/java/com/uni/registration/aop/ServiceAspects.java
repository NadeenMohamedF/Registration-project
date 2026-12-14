package com.uni.registration.aop;

import com.uni.registration.common.ApiException;
import com.uni.registration.security.AuthUser;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Three aspects in one class:
 *  1. @Around         - execution time of methods annotated with @LogExecutionTime
 *  2. @AfterReturning - audit trail for methods annotated with @Audited
 *  3. @AfterThrowing  - business-rule failures (ApiException) raised in the service layer
 */
@Aspect
@Component
public class ServiceAspects {
    private static final Logger timingLog = LoggerFactory.getLogger("TIMING");
    private static final Logger auditLog = LoggerFactory.getLogger("AUDIT");
    private static final Logger ruleLog = LoggerFactory.getLogger("RULE-FAILURE");

    @Around("@annotation(com.uni.registration.aop.LogExecutionTime)")
    public Object timing(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.nanoTime();
        try {
            return pjp.proceed();
        } finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            timingLog.info("{} took {} ms", pjp.getSignature().toShortString(), ms);
        }
    }

    @AfterReturning(pointcut = "@annotation(audited)", returning = "result")
    public void audit(JoinPoint jp, Audited audited, Object result) {
        String action = audited.value().isEmpty()
                ? ((MethodSignature) jp.getSignature()).getMethod().getName() : audited.value();
        auditLog.info("user={} action={} args={}", currentUser(), action, jp.getArgs().length);
    }

    @AfterThrowing(pointcut = "execution(* com.uni.registration.service..*(..))", throwing = "ex")
    public void ruleFailure(JoinPoint jp, ApiException ex) {
        ruleLog.warn("{} rejected: {} {}", jp.getSignature().toShortString(), ex.getStatus().value(), ex.getMessage());
    }

    private String currentUser() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getPrincipal() instanceof AuthUser u ? u.email() + "(" + u.role() + ")" : "anonymous";
    }
}
