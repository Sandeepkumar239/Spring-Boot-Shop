package com.interviewprep.shop.util;

import java.util.Arrays;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Demonstrates @Around advice on a custom annotation.
 *
 * Aspect classes need both @Aspect AND @Component (Spring needs to manage the bean).
 * Spring AOP is proxy-based — calls from outside the bean go through the proxy and
 * trigger the advice; self-invocation does NOT.
 */
@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    @Around("@annotation(logExecution)")
    public Object logAround(ProceedingJoinPoint pjp, LogExecution logExecution) throws Throwable {
        String method = ((MethodSignature) pjp.getSignature()).getMethod().getName();
        String tag = logExecution.value().isBlank() ? method : logExecution.value();

        long t0 = System.nanoTime();
        try {
            Object result = pjp.proceed();
            long ms = (System.nanoTime() - t0) / 1_000_000;
            log.info("[{}] args={} -> ok in {} ms", tag, Arrays.toString(pjp.getArgs()), ms);
            return result;
        } catch (Throwable ex) {
            long ms = (System.nanoTime() - t0) / 1_000_000;
            log.warn("[{}] args={} -> failed in {} ms: {}",
                    tag, Arrays.toString(pjp.getArgs()), ms, ex.toString());
            throw ex;
        }
    }
}
