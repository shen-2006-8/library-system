package com.imeic.book.common;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 密码工具：MD5 摘要（与 SSM 骨架原有口径一致，不引入额外加密依赖）
 */
public final class PasswordUtil {

    private PasswordUtil() {
    }

    /**
     * 计算 MD5 十六进制小写摘要
     */
    public static String md5(String raw) {
        if (raw == null) {
            return "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] bytes = digest.digest(raw.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException | java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException("密码摘要计算失败", e);
        }
    }

    /**
     * 校验明文与库内摘要是否一致（恒定时间比较，避免计时侧信道）
     */
    public static boolean matches(String raw, String stored) {
        if (raw == null || stored == null || stored.isEmpty()) {
            return false;
        }
        String candidate = md5(raw);
        return MessageDigest.isEqual(candidate.getBytes(), stored.getBytes());
    }
}
