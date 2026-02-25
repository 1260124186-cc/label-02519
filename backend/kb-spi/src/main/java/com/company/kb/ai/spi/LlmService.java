package com.company.kb.ai.spi;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * LLM（大语言模型）服务抽象接口
 * <p>
 * 所有 LLM 实现（OpenAI / 本地 Ollama / 自定义）必须实现此接口。
 * 支持单轮对话、多轮对话、RAG 上下文、流式输出、Function Calling 等能力。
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
     * 多轮对话生成
     * <p>
     * 支持完整的对话历史，适用于聊天机器人场景。
     *
     * @param systemPrompt 系统提示词
     * @param messages     对话历史，格式为 [{"role": "user/assistant", "content": "..."}]
     * @return 模型回复
     */
    default String chatMultiTurn(String systemPrompt, List<ChatMessage> messages) {
        // 默认实现：只取最后一条用户消息
        String lastUserMsg = messages.stream()
                .filter(m -> "user".equals(m.getRole()))
                .reduce((first, second) -> second)
                .map(ChatMessage::getContent)
                .orElse("");
        return chat(systemPrompt, lastUserMsg);
    }

    /**
     * 流式多轮对话
     *
     * @param systemPrompt 系统提示词
     * @param messages     对话历史
     * @param onToken      每个 token 的回调
     */
    default void chatMultiTurnStream(String systemPrompt, List<ChatMessage> messages,
                                      Consumer<String> onToken) {
        String result = chatMultiTurn(systemPrompt, messages);
        onToken.accept(result);
    }

    /**
     * Function Calling（工具调用）
     * <p>
     * 让模型决定是否调用指定的函数，并返回函数调用参数。
     * 适用于需要模型与外部系统交互的场景。
     *
     * @param systemPrompt 系统提示词
     * @param userMessage  用户消息
     * @param functions    可用函数定义列表
     * @return 函数调用结果，如果模型决定不调用函数则返回普通文本回复
     */
    default FunctionCallResult chatWithFunctions(String systemPrompt, String userMessage,
                                                  List<FunctionDefinition> functions) {
        // 默认实现：不支持 Function Calling，直接返回普通回复
        return FunctionCallResult.textResponse(chat(systemPrompt, userMessage));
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

    /**
     * 获取模型的最大上下文窗口大小
     *
     * @return 最大 token 数，默认 4096
     */
    default int getMaxContextLength() {
        return 4096;
    }

    /**
     * 获取模型名称
     *
     * @return 模型标识符
     */
    default String getModelName() {
        return "unknown";
    }

    /**
     * 检查服务是否可用
     *
     * @return true 表示服务正常
     */
    default boolean isAvailable() {
        try {
            chat("test", "ping");
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== 内部数据类 ====================

    /**
     * 对话消息
     */
    record ChatMessage(String role, String content) {
        public String getRole() { return role; }
        public String getContent() { return content; }

        public static ChatMessage user(String content) {
            return new ChatMessage("user", content);
        }

        public static ChatMessage assistant(String content) {
            return new ChatMessage("assistant", content);
        }

        public static ChatMessage system(String content) {
            return new ChatMessage("system", content);
        }
    }

    /**
     * 函数定义（用于 Function Calling）
     */
    record FunctionDefinition(
            String name,
            String description,
            Map<String, Object> parameters
    ) {
        public static FunctionDefinition of(String name, String description, Map<String, Object> parameters) {
            return new FunctionDefinition(name, description, parameters);
        }
    }

    /**
     * 函数调用结果
     */
    record FunctionCallResult(
            boolean isFunctionCall,
            String functionName,
            Map<String, Object> arguments,
            String textResponse
    ) {
        public static FunctionCallResult functionCall(String name, Map<String, Object> args) {
            return new FunctionCallResult(true, name, args, null);
        }

        public static FunctionCallResult textResponse(String text) {
            return new FunctionCallResult(false, null, null, text);
        }
    }
}
