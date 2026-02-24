package com.company.kb.common.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.Getter;
import org.springframework.stereotype.Component;

/**
 * 业务指标收集器
 * <p>
 * 通过 Micrometer 暴露自定义业务指标到 Prometheus / Actuator。
 * 指标包括：RAG 调用次数/耗时、文档操作计数、搜索计数等。
 */
@Getter
@Component
public class MetricsCollector {

    private final Counter ragRequestCounter;
    private final Counter ragEmptyResultCounter;
    private final Counter searchRequestCounter;
    private final Counter documentCreateCounter;
    private final Counter documentPublishCounter;
    private final Counter documentDeleteCounter;
    private final Counter permissionDeniedCounter;
    private final Timer ragExecutionTimer;
    private final Timer searchExecutionTimer;
    private final Timer embeddingTimer;

    public MetricsCollector(MeterRegistry registry) {
        this.ragRequestCounter = Counter.builder("kb.rag.requests")
                .description("RAG 请求总数")
                .register(registry);

        this.ragEmptyResultCounter = Counter.builder("kb.rag.empty_results")
                .description("RAG 检索无结果次数")
                .register(registry);

        this.searchRequestCounter = Counter.builder("kb.search.requests")
                .description("搜索请求总数")
                .register(registry);

        this.documentCreateCounter = Counter.builder("kb.document.creates")
                .description("文档创建次数")
                .register(registry);

        this.documentPublishCounter = Counter.builder("kb.document.publishes")
                .description("文档发布次数")
                .register(registry);

        this.documentDeleteCounter = Counter.builder("kb.document.deletes")
                .description("文档删除次数")
                .register(registry);

        this.permissionDeniedCounter = Counter.builder("kb.permission.denied")
                .description("权限拒绝次数")
                .register(registry);

        this.ragExecutionTimer = Timer.builder("kb.rag.execution_time")
                .description("RAG 执行耗时")
                .register(registry);

        this.searchExecutionTimer = Timer.builder("kb.search.execution_time")
                .description("搜索执行耗时")
                .register(registry);

        this.embeddingTimer = Timer.builder("kb.embedding.execution_time")
                .description("Embedding 执行耗时")
                .register(registry);
    }
}
