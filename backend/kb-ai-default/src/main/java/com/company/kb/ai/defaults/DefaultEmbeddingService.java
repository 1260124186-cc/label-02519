package com.company.kb.ai.defaults;

import com.company.kb.ai.spi.EmbeddingService;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Random;

/**
 * 默认 Embedding 服务：基于文本 hashCode 生成伪向量
 * <p>
 * 仅用于开发测试，生产环境应替换为真实 Embedding 模型。
 */
@Slf4j
public class DefaultEmbeddingService implements EmbeddingService {

    private static final int DIM = 384;

    @Override
    public float[] embed(String text) {
        float[] vec = new float[DIM];
        Random r = new Random(text.hashCode());
        for (int i = 0; i < DIM; i++) vec[i] = r.nextFloat();
        return vec;
    }

    @Override
    public List<float[]> embedBatch(List<String> texts) {
        return texts.stream().map(this::embed).toList();
    }

    @Override
    public int dimension() {
        return DIM;
    }

    @Override
    public String getModelName() {
        return "default";
    }

    @Override
    public ModelInfo getModelInfo() {
        return ModelInfo.of("default-hash-embedding", DIM, -1, "local");
    }

    @Override
    public boolean isAvailable() {
        return true;
    }
}
