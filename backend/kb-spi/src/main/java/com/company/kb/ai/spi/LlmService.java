package com.company.kb.ai.spi;

import java.util.List;
import java.util.function.Consumer;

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

    /**
     * 流式对话生成（SSE 场景）
     * <p>
     * 默认实现回退到同步调用，子类可覆盖实现真正的流式输出。
     *
     * @param systemPrompt 系统提示词
     * @param context      检索到的上下文片段
     * @param question     用户问题
     * @param onToken      每个 token 的回调
     */
    default void chatWithContextStream(String systemPrompt, List<String> context,
                                        String question, Consumer<String> onToken) {
        String result = chatWithContext(systemPrompt, context, question);
        onToken.accept(result);
    }

    /**
     * 估算文本的 Token 数量（用于上下文窗口管理）
     * <p>
     * 默认实现按中文2字符/token、英文4字符/token 粗略估算。
     *
     * @param text 输入文本
     * @return 估算的 token 数
     */
    default int estimateTokens(String text) {
        if (text == null || text.isEmpty()) return 0;
        int cjk = 0, other = 0;
        for (char c : text.toCharArray()) {
            if (Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN) cjk++;
            else other++;
        }
        return (cjk + 1) / 2 + (other + 3) / 4;
    }
}
