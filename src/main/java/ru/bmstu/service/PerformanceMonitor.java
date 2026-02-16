package ru.bmstu.service;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import ru.bmstu.annotation.Measured;

@Slf4j
@Aspect
@Component
public class PerformanceMonitor {

    @Measured
    public Object measureTime(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();

        try {
            Object result = joinPoint.proceed();
            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;

            String message = String.format("[PERFORMANCE] %s.%s выполнен за %d мс",
                    className, methodName, duration);

            log.info(message);
            System.out.println(" - " + message);

            return result;
        } catch (Throwable throwable) {
            log.error("[PERFORMANCE] {}.{} упал с ошибкой после {} мс",
                    className, methodName, System.currentTimeMillis() - startTime);
            throw throwable;
        }
    }
}