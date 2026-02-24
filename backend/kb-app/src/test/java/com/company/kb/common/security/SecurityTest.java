package com.company.kb.common.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("安全工具类测试")
class SecurityTest {

    // === XSS 过滤测试 ===

    @Test
    @DisplayName("XSS: script标签被清除")
    void xssScriptTag() {
        String cleaned = XssFilter.XssRequestWrapper.cleanXss("<script>alert('xss')</script>");
        assertFalse(cleaned.contains("<script>"));
        assertFalse(cleaned.contains("</script>"));
    }

    @Test
    @DisplayName("XSS: javascript协议被清除")
    void xssJavascriptProtocol() {
        String cleaned = XssFilter.XssRequestWrapper.cleanXss("javascript:alert(1)");
        assertFalse(cleaned.toLowerCase().contains("javascript:"));
    }

    @Test
    @DisplayName("XSS: 事件处理器被清除")
    void xssEventHandler() {
        String cleaned = XssFilter.XssRequestWrapper.cleanXss("<img onerror=alert(1)>");
        assertFalse(cleaned.contains("onerror"));
    }

    @Test
    @DisplayName("XSS: 正常文本不受影响")
    void xssNormalText() {
        String input = "Spring Boot 部署指南";
        String cleaned = XssFilter.XssRequestWrapper.cleanXss(input);
        assertEquals(input, cleaned);
    }

    // === SQL 注入检测测试 ===

    @ParameterizedTest
    @ValueSource(strings = {
            "1 OR 1=1",
            "'; DROP TABLE users; --",
            "UNION SELECT * FROM users",
            "1; DELETE FROM documents",
            "admin'--"
    })
    @DisplayName("SQL注入: 危险输入被检测到")
    void sqlInjectionDetected(String input) {
        assertTrue(SqlInjectionChecker.hasSqlInjectionRisk(input),
                "应检测到SQL注入风险: " + input);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Spring Boot 部署",
            "如何配置数据库连接",
            "Java 17 新特性",
            "知识库系统设计"
    })
    @DisplayName("SQL注入: 正常输入不误报")
    void sqlInjectionNormalInput(String input) {
        assertFalse(SqlInjectionChecker.hasSqlInjectionRisk(input),
                "不应误报: " + input);
    }

    @Test
    @DisplayName("SQL注入: 清洗移除注释和分号")
    void sqlSanitize() {
        assertEquals("test", SqlInjectionChecker.sanitize("test; -- comment"));
        assertEquals("test", SqlInjectionChecker.sanitize("test /* injection */"));
    }

    // === 数据脱敏测试 ===

    @Test
    @DisplayName("脱敏: 邮箱")
    void maskEmail() {
        assertEquals("u***@example.com", DataMasker.maskEmail("user@example.com"));
    }

    @Test
    @DisplayName("脱敏: 手机号")
    void maskPhone() {
        assertEquals("138****5678", DataMasker.maskPhone("13812345678"));
    }

    @Test
    @DisplayName("脱敏: 身份证")
    void maskIdCard() {
        assertEquals("110101********1234", DataMasker.maskIdCard("110101199001011234"));
    }

    @Test
    @DisplayName("脱敏: 混合文本")
    void maskMixed() {
        String input = "联系人邮箱 user@test.com，电话 13912345678";
        String masked = DataMasker.maskSensitiveData(input);
        assertFalse(masked.contains("user@test.com"));
        assertFalse(masked.contains("13912345678"));
        assertTrue(masked.contains("u***@test.com"));
        assertTrue(masked.contains("139****5678"));
    }

    @Test
    @DisplayName("脱敏: null安全")
    void maskNull() {
        assertNull(DataMasker.maskEmail(null));
        assertNull(DataMasker.maskPhone(null));
        assertNull(DataMasker.maskIdCard(null));
        assertNull(DataMasker.maskSensitiveData(null));
    }
}
