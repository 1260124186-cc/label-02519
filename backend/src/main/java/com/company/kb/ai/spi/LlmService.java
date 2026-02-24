package com.company.kb.ai.spi;

import java.util.List;

/**
 * LLM（大语言模型）服务抽象接口
 * <p>
 * 所有 LLM 实现（OpenAI / 本地 Ollama / 自定义）必须实现此接口。
 */
public interface LlmService {

    /**
     * 单轮对话生成
     *
     * @param systemPrompt 系统提示词
     * @param userMessage  用户消息
     * @return 模型回复
     */
    String chat(String systemPrompt, String userMessage);

    /**
     * 带上下文的对话生成（RAG 场景）
     *
     * @param systemPrompt 系统提示词
     * @param context      检索到的上下文片段
     * @param question     用户问题
     * @return 模型回复
     */
    String chatWithContext(String systemPrompt, List<String> context, String question);
}
