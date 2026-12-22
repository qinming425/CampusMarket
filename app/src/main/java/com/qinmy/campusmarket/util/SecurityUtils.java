package com.qinmy.campusmarket.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 密码摘要工具：注册时保存 SHA-256 摘要而不是明文，登录时比对摘要。
 * 文件：util/SecurityUtils.java  类：SecurityUtils
 */
public final class SecurityUtils {

    /** 固定盐值 + 单向前缀，避免直接撞库 */
    private static final String SALT = "campus_market@2026:";

    private SecurityUtils() {
    }

    public static String sha256(String raw) {
        if (raw == null) {
            return "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((SALT + raw).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                String hex = Integer.toHexString(b & 0xFF);
                if (hex.length() == 1) {
                    sb.append('0');
                }
                sb.append(hex);
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException | java.io.UnsupportedEncodingException e) {
            return String.valueOf(raw.hashCode());
        }
    }
}
