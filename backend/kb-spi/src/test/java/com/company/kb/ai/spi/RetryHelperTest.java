package com.company.kb.ai.spi;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("RetryHelper 单元测试")
class RetryHelperTest {

    @Test
    @DisplayName("首次成功不重试")
    void successOnFirstAttempt() {
        String result = RetryHelper.withRetry(() -> "ok", 3, 10);
        assertEquals("ok", result);
    }

    @Test
    @DisplayName("第三次成功")
    void successOnThirdAttempt() {
        AtomicInteger attempts = new AtomicInteger(0);
        String result = RetryHelper.withRetry(() -> {
            if (attempts.incrementAndGet() < 3) throw new RuntimeException("fail");
            return "ok";
        }, 3, 10);
        assertEquals("ok", result);
        assertEquals(3, attempts.get());
    }

    @Test
    @DisplayName("超过最大重试次数抛异常")
    void exceedMaxRetries() {
        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                RetryHelper.withRetry(() -> { throw new RuntimeException("always fail"); }, 2, 10));
        assertTrue(ex.getMessage().contains("已重试 2 次"));
    }

    @Test
    @DisplayName("无返回值重试")
    void retryVoid() {
        AtomicInteger count = new AtomicInteger(0);
        RetryHelper.withRetryVoid(() -> {
            if (count.incrementAndGet() < 2) throw new RuntimeException("fail");
        }, 3, 10);
        assertEquals(2, count.get());
    }

    @Test
    @DisplayName("默认参数重试")
    void defaultRetry() {
        String result = RetryHelper.withRetry(() -> "default");
        assertEquals("default", result);
    }
}
