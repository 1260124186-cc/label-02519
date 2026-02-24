package com.company.kb.common.security;

import lombok.extern.slf4j.Slf4j;

import java.util.regex.Pattern;

/**
 * SQL 注入检测工具
 * <p>
 * 用于对用户输入进行 SQL 注入风险检测。
 * MyBatis-Plus 的 #{} 参数绑定已防止大部分注入，
 * 此工具用于额外的输入校验层。
 */
@Slf4j
public final class SqlInjectionChecker {

    private SqlInjectionChecker() {}

    private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile(
            "(?i)(\\b(select|insert|update|delete|drop|alter|create|exec|execute|union|" +
            "truncate|declare|xp_|sp_|0x)\\b)|(--)|(;\\s*$)|(\\b(or|and)\\b\\s+\\d+\\s*=\\s*\\d+)",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * 检测输入是否包含 SQL 注入风险
     *
     * @param input 用户输入
     * @return true 表示存在风险
     */
    public static boolean hasSqlInjectionRisk(String input) {
        if (input == null || input.isEmpty()) return false;
        return SQL_INJECTION_PATTERN.matcher(input).find();
    }

    /**
     * 清洗输入中的 SQL 注入风险字符
     *
     * @param input 用户输入
     * @return 清洗后的字符串
     */
    public static String sanitize(String input) {
        if (input == null) return null;
        // 移除 SQL 注释
        String cleaned = input.replaceAll("--.*$", "").replaceAll("/\\*.*?\\*/", "");
        // 移除多余的分号
        cleaned = cleaned.replaceAll(";\\s*$", "");
        return cleaned.trim();
    }
}
