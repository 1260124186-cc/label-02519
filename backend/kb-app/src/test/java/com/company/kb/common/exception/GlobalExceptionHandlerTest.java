package com.company.kb.common.exception;

import com.company.kb.common.result.R;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("GlobalExceptionHandler 单元测试")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("业务异常返回对应错误码")
    void handleBizException() {
        BizException ex = new BizException(403, "无权限");
        R<Void> result = handler.handleBizException(ex);
        assertEquals(403, result.getCode());
        assertEquals("无权限", result.getMessage());
    }

    @Test
    @DisplayName("缺少请求头返回400")
    void handleMissingHeader() throws NoSuchMethodException {
        MissingRequestHeaderException ex = new MissingRequestHeaderException(
                "X-User-Id",
                new org.springframework.core.MethodParameter(
                        String.class.getMethod("toString"), -1));
        R<Void> result = handler.handleMissingHeader(ex);
        assertEquals(400, result.getCode());
        assertTrue(result.getMessage().contains("X-User-Id"));
    }

    @Test
    @DisplayName("系统异常返回500")
    void handleException() {
        R<Void> result = handler.handleException(new RuntimeException("test"));
        assertEquals(500, result.getCode());
        assertEquals("服务器处理请求时发生错误，请稍后重试或联系管理员", result.getMessage());
    }
}
