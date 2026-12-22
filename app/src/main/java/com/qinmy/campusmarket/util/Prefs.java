package com.qinmy.campusmarket.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.qinmy.campusmarket.common.Const;

/**
 * SharedPreferences 封装：登录态、记住账号、提醒开关、最近搜索词的持久化。
 * 文件：util/Prefs.java  类：Prefs
 */
public final class Prefs {

    private Prefs() {
    }

    private static SharedPreferences sp(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(Const.SP_NAME, Context.MODE_PRIVATE);
    }

    /* ---------- 登录态 ---------- */
    public static void saveLogin(Context context, long userId, String account, String nickname) {
        sp(context).edit()
                .putLong(Const.KEY_LOGIN_USER_ID, userId)
                .putString(Const.KEY_LOGIN_ACCOUNT, account)
                .putString(Const.KEY_LOGIN_NICKNAME, nickname)
                .apply();
    }

    public static long getUserId(Context context) {
        return sp(context).getLong(Const.KEY_LOGIN_USER_ID, -1L);
    }

    public static String getAccount(Context context) {
        return sp(context).getString(Const.KEY_LOGIN_ACCOUNT, "");
    }

    public static String getNickname(Context context) {
        return sp(context).getString(Const.KEY_LOGIN_NICKNAME, "");
    }

    public static void logout(Context context) {
        sp(context).edit()
                .remove(Const.KEY_LOGIN_USER_ID)
                .remove(Const.KEY_LOGIN_ACCOUNT)
                .remove(Const.KEY_LOGIN_NICKNAME)
                .apply();
    }

    /* ---------- 记住账号 ---------- */
    public static void setRemember(Context context, boolean remember, String account) {
        sp(context).edit()
                .putBoolean(Const.KEY_REMEMBER, remember)
                .putString(Const.KEY_REMEMBER + "_account", remember ? account : "")
                .apply();
    }

    public static boolean isRemember(Context context) {
        return sp(context).getBoolean(Const.KEY_REMEMBER, false);
    }

    public static String getRememberAccount(Context context) {
        return sp(context).getString(Const.KEY_REMEMBER + "_account", "");
    }

    /* ---------- 提醒开关 ---------- */
    public static void setReminderOn(Context context, boolean on) {
        sp(context).edit().putBoolean(Const.KEY_REMINDER_ON, on).apply();
    }

    public static boolean isReminderOn(Context context) {
        return sp(context).getBoolean(Const.KEY_REMINDER_ON, true);
    }

    /* ---------- 最近搜索词 ---------- */
    public static void setLastKeyword(Context context, String keyword) {
        sp(context).edit().putString(Const.KEY_LAST_KEYWORD, keyword).apply();
    }

    public static String getLastKeyword(Context context) {
        return sp(context).getString(Const.KEY_LAST_KEYWORD, "");
    }
}
