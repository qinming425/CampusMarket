package com.qinmy.campusmarket.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 日期格式化工具。文件：util/DateUtils.java  类：DateUtils
 */
public final class DateUtils {

    private static final SimpleDateFormat FULL =
            new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);

    private DateUtils() {
    }

    public static String format(long millis) {
        return FULL.format(new Date(millis));
    }

    public static String orderNo() {
        return "CM" + new SimpleDateFormat("yyyyMMddHHmmss", Locale.CHINA)
                .format(new Date()) + (int) (Math.random() * 900 + 100);
    }

    public static String money(double value) {
        return "¥" + String.format(Locale.CHINA, "%.2f", value);
    }
}
