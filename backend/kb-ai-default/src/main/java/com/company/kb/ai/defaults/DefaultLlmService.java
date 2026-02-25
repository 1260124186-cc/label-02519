package com.company.kb.ai.defaults;

import com.company.kb.ai.spi.LlmService;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 默认 LLM 服务：回显上下文（仅用于开发测试）
 * <p>
 * 生产环境应替换为 OpenAI / Ollama 等真实实现。
 */
@Slf4j
public class DefaultLlmService implements LlmService {

    @Override
    public String chat(String systemPrompt, String userMessage) {
        return "[默认LLM] 收到问题: " + userMessage;
    }

    @Override
    public String chatWithContext(String systemPrompt, List<String> context, String question) {
        StringBuilder sb = new StringBuilder();
        sb.append("[默认LLM] 基于 ").append(context.size()).append(" 个文档片段回答:\n\n");
        sb.append("问题: ").append(question).append("\n\n");
        sb.append("相关内容:\n");
        for (int i = 0; i < context.size(); i++) {
            sb.append(i + 1).append(". ")
              .append(context.get(i), 0, Math.min(100, context.get(i).length()))
              .append("...\n");
        }
        return sb.toString();
    }

    @Override
    public String getModelName() {
        return "default";
    }

    @Override
    public int getMaxContextLength() {
        return 4096;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }
}
