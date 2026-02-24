package com.company.kb.common.config;

import com.company.kb.common.result.R;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 简单的滑动窗口限流拦截器
 * <p>
 * 基于用户 ID 进行限流，防止单用户高频请求。
 * 生产环境建议替换为 Redis + Lua 分布式限流。
 */
@Slf4j
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    @Value("${kb.rate-limit.max-requests:60}")
    private int maxRequests;

    @Value("${kb.rate-limit.window-seconds:60}")
    private int windowSeconds;

    private final ConcurrentHashMap<String, WindowCounter> counters = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String userId = request.getHeader("X-User-Id");
        if (userId == null) return true;

        String key = userId + ":" + (System.currentTimeMillis() / (windowSeconds * 1000L));
        WindowCounter counter = counters.computeIfAbsent(key, k -> new WindowCounter());

        if (counter.incrementAndGet() > maxRequests) {
            log.warn("用户 {} 触发限流, 当前窗口请求数: {}", userId, counter.get());
            response.setStatus(429);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(objectMapper.writeValueAsString(
                    R.fail(429, "请求过于频繁，请稍后再试")));
            return false;
        }

        // 清理过期窗口
        long currentWindow = System.currentTimeMillis() / (windowSeconds * 1000L);
        counters.entrySet().removeIf(e -> {
            String[] parts = e.getKey().split(":");
            if (parts.length == 2) {
                try {
                    long window = Long.parseLong(parts[1]);
                    return window < currentWindow - 1;
                } catch (NumberFormatException ex) {
                    return true;
                }
            }
            return true;
        });

        return true;
    }

    private static class WindowCounter {
        private final AtomicInteger count = new AtomicInteger(0);

        int incrementAndGet() {
            return count.incrementAndGet();
        }

        int get() {
            return count.get();
        }
    }
}
