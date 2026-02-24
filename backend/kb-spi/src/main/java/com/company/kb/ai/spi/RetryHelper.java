package com.company.kb.ai.spi;

import java.util.function.Supplier;

/**
 * AI 调用重试工具
 * <p>
 * 为 Embedding / LLM / VectorStore 等远程调用提供统一的重试机制。
 * 支持指数退避和最大重试次数配置。
 */
public final class RetryHelper {

    private RetryHelper() {}

    /**
     * 带重试的执行
     *
     * @param action       要执行的操作
     * @param maxRetries   最大重试次数
     * @param baseDelayMs  基础延迟毫秒数（指数退避）
     * @param <T>          返回类型
     * @return 执行结果
     */
    public static <T> T withRetry(Supplier<T> action, int maxRetries, long baseDelayMs) {
        Exception lastException = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                return action.get();
            } catch (Exception e) {
                lastException = e;
                if (attempt < maxRetries) {
                    long delay = baseDelayMs * (1L << attempt); // 指数退避
                    try {
                        Thread.sleep(Math.min(delay, 30_000)); // 最大 30 秒
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("重试被中断", ie);
                    }
                }
            }
        }
        throw new RuntimeException("操作失败，已重试 " + maxRetries + " 次", lastException);
    }

    /**
     * 带重试的执行（默认 3 次重试，1 秒基础延迟）
     */
    public static <T> T withRetry(Supplier<T> action) {
        return withRetry(action, 3, 1000);
    }

    /**
     * 带重试的无返回值执行
     */
    public static void withRetryVoid(Runnable action, int maxRetries, long baseDelayMs) {
        withRetry(() -> { action.run(); return null; }, maxRetries, baseDelayMs);
    }
}
