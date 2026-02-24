package com.company.kb.common.security;

import lombok.extern.slf4j.Slf4j;

import java.util.regex.Pattern;

/**
 * 敏感数据脱敏工具
 * <p>
 * 用于日志输出和 API 响应中的敏感信息脱敏。
 */
@Slf4j
public final class DataMasker {

    private DataMasker() {}

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "([a-zA-Z0-9._%+-]+)@([a-zA-Z0-9.-]+\\.[a-zA-Z]{2,})");
    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "(1[3-9]\\d)(\\d{4})(\\d{4})");
    private static final Pattern ID_CARD_PATTERN = Pattern.compile(
            "(\\d{6})(\\d{8})(\\d{3}[0-9Xx])");

    /**
     * 邮箱脱敏：user@example.com → u***@example.com
     */
    public static String maskEmail(String email) {
        if (email == null) return null;
        return EMAIL_PATTERN.matcher(email).replaceAll(m -> {
            String local = m.group(1);
            String domain = m.group(2);
            return local.charAt(0) + "***@" + domain;
        });
    }

    /**
     * 手机号脱敏：13812345678 → 138****5678
     */
    public static String maskPhone(String phone) {
        if (phone == null) return null;
        return PHONE_PATTERN.matcher(phone).replaceAll("$1****$3");
    }

    /**
     * 身份证脱敏：110101199001011234 → 110101********1234
     */
    public static String maskIdCard(String idCard) {
        if (idCard == null) return null;
        return ID_CARD_PATTERN.matcher(idCard).replaceAll("$1********$3");
    }

    /**
     * 通用文本脱敏：对文本中的邮箱和手机号进行脱敏
     */
    public static String maskSensitiveData(String text) {
        if (text == null) return null;
        String result = maskEmail(text);
        result = maskPhone(result);
        result = maskIdCard(result);
        return result;
    }
}
