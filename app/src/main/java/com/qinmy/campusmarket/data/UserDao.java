package com.qinmy.campusmarket.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.qinmy.campusmarket.data.model.User;
import com.qinmy.campusmarket.util.SecurityUtils;

/**
 * 用户表 user 的数据访问对象：注册、登录校验、资料查询与更新。
 * 文件：data/UserDao.java  类：UserDao
 */
public class UserDao {

    private final DBHelper helper;

    public UserDao(Context context) {
        this.helper = DBHelper.getInstance(context);
    }

    /** 账号是否已被注册 */
    public boolean isAccountExists(String account) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = db.query(DBHelper.T_USER, new String[]{"_id"},
                "account = ?", new String[]{account}, null, null, null);
        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    /**
     * 注册：密码先做 SHA-256 摘要再入库。
     *
     * @return 新用户 id；账号已存在返回 -1
     */
    public long register(String account, String password, String nickname, String phone) {
        if (isAccountExists(account)) {
            return -1;
        }
        ContentValues values = new ContentValues();
        values.put("account", account);
        values.put("password", SecurityUtils.sha256(password));
        values.put("nickname", nickname);
        values.put("phone", phone);
        values.put("created_at", System.currentTimeMillis());
        return helper.getWritableDatabase().insert(DBHelper.T_USER, null, values);
    }

    /**
     * 登录校验：按账号取出摘要后与输入密码的摘要比对。
     *
     * @return 校验通过返回 User，否则返回 null
     */
    public User login(String account, String password) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = db.query(DBHelper.T_USER,
                new String[]{"_id", "account", "password", "nickname", "phone"},
                "account = ?", new String[]{account}, null, null, null);
        try {
            if (!cursor.moveToFirst()) {
                return null;
            }
            String saved = cursor.getString(cursor.getColumnIndexOrThrow("password"));
            if (!saved.equals(SecurityUtils.sha256(password))) {
                return null;
            }
            User user = new User();
            user.setId(cursor.getLong(cursor.getColumnIndexOrThrow("_id")));
            user.setAccount(cursor.getString(cursor.getColumnIndexOrThrow("account")));
            user.setNickname(cursor.getString(cursor.getColumnIndexOrThrow("nickname")));
            user.setPhone(cursor.getString(cursor.getColumnIndexOrThrow("phone")));
            return user;
        } finally {
            cursor.close();
        }
    }

    public User findById(long userId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = db.query(DBHelper.T_USER,
                new String[]{"_id", "account", "nickname", "phone"},
                "_id = ?", new String[]{String.valueOf(userId)}, null, null, null);
        try {
            if (!cursor.moveToFirst()) {
                return null;
            }
            User user = new User();
            user.setId(cursor.getLong(cursor.getColumnIndexOrThrow("_id")));
            user.setAccount(cursor.getString(cursor.getColumnIndexOrThrow("account")));
            user.setNickname(cursor.getString(cursor.getColumnIndexOrThrow("nickname")));
            user.setPhone(cursor.getString(cursor.getColumnIndexOrThrow("phone")));
            return user;
        } finally {
            cursor.close();
        }
    }

    public int updateProfile(long userId, String nickname, String phone) {
        ContentValues values = new ContentValues();
        values.put("nickname", nickname);
        values.put("phone", phone);
        return helper.getWritableDatabase().update(DBHelper.T_USER, values,
                "_id = ?", new String[]{String.valueOf(userId)});
    }
}
