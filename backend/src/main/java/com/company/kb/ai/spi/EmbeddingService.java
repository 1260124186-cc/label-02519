package com.company.kb.ai.spi;

import java.util.List;

/**
 * Embedding 服务抽象接口
 * <p>
 * 所有 Embedding 实现（OpenAI / 本地模型 / 自定义）必须实现此接口。
 * 通过 Spring 配置切换实现，禁止硬编码。
 */
public interface EmbeddingService {

    /**
     * 将单段文本转为向量
     */
    float[] embed(String text);

    /**
     * 批量文本转向量
     */
    List<float[]> embedBatch(List<String> texts);

    /**
     * 向量维度
     */
    int dimension();
}
