package com.company.kb.common.config;

import com.company.kb.ai.spi.VectorStore;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * 向量数据库健康检查
 * 在 /actuator/health 中展示向量库状态
 */
@Component
@RequiredArgsConstructor
public class VectorStoreHealthIndicator implements HealthIndicator {

    private final VectorStore vectorStore;

    @Override
    public Health health() {
        try {
            boolean healthy = vectorStore.isHealthy();
            long count = vectorStore.count();

            if (healthy) {
                Health.Builder builder = Health.up()
                        .withDetail("type", vectorStore.getClass().getSimpleName());
                if (count >= 0) {
                    builder.withDetail("vectorCount", count);
                }
                return builder.build();
            } else {
                return Health.down()
                        .withDetail("type", vectorStore.getClass().getSimpleName())
                        .withDetail("reason", "健康检查失败")
                        .build();
            }
        } catch (Exception e) {
            return Health.down(e).build();
        }
    }
}
