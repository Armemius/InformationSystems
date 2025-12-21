package com.armemius.labwork.aspect;

import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.hibernate.SessionFactory;
import org.hibernate.stat.CacheRegionStatistics;
import org.hibernate.stat.Statistics;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class CacheLoggingAspect {

    @Lazy
    private final EntityManagerFactory entityManagerFactory;

    @Value("${spring.jpa.properties.hibernate.generate_statistics:false}")
    private boolean loggingEnabled;

    @AfterReturning(pointcut = "execution(* com.armemius.labwork.data.repository.*.*(..))")
    public void logCacheStats() {
        if (!loggingEnabled) {
            return;
        }

        SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        Statistics stats = sessionFactory.getStatistics();
        log.info("Global L2 Cache Hit Count: {}", stats.getSecondLevelCacheHitCount());
        log.info("Global L2 Cache Miss Count: {}", stats.getSecondLevelCacheMissCount());
        log.info("Global L2 Cache Put Count: {}", stats.getSecondLevelCachePutCount());

        CacheRegionStatistics organizationStats = stats.getCacheRegionStatistics("com.armemius.labwork.data.domain.Organization");
        if (organizationStats != null) {
            log.info("Organizations Cache Hits: {}, Misses: {}", organizationStats.getHitCount(), organizationStats.getMissCount());
        }
    }
}
