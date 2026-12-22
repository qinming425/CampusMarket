package com.qinmy.campusmarket.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.model.CartItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 购物车表 cart 的数据访问对象：加入购物车时若已存在则累加数量。
 * 文件：data/CartDao.java  类：CartDao
 */
public class CartDao {

    private final Context context;
    private final DBHelper helper;

    public CartDao(Context context) {
        this.context = context.getApplicationContext();
        this.helper = DBHelper.getInstance(context);
    }

    /** 加入购物车：利用 UNIQUE(user_id, product_id) 做存在即累加 */
    public int add(long userId, long productId, int quantity) {
        SQLiteDatabase db = helper.getWritableDatabase();
        int rows = 0;
        Cursor cursor = db.query(DBHelper.T_CART, new String[]{"_id", "quantity"},
                "user_id = ? AND product_id = ?",
                new String[]{String.valueOf(userId), String.valueOf(productId)},
                null, null, null);
        try {
            if (cursor.moveToFirst()) {
                long cartId = cursor.getLong(0);
                int newQty = cursor.getInt(1) + quantity;
                ContentValues values = new ContentValues();
                values.put("quantity", newQty);
                rows = db.update(DBHelper.T_CART, values, "_id = ?",
                        new String[]{String.valueOf(cartId)});
            } else {
                ContentValues values = new ContentValues();
                values.put("user_id", userId);
                values.put("product_id", productId);
                values.put("quantity", quantity);
                values.put("created_at", System.currentTimeMillis());
                rows = (int) db.insert(DBHelper.T_CART, null, values);
            }
        } finally {
            cursor.close();
        }
        notifyChanged();
        return rows;
    }

    /** 查询某用户购物车，联表 product 取商品名、价格、封面 */
    public List<CartItem> list(long userId) {
        String sql = "SELECT c._id, c.user_id, c.product_id, c.quantity,"
                + " p.name, p.price, p.cover, p.seller_id"
                + " FROM cart c INNER JOIN product p ON p._id = c.product_id"
                + " WHERE c.user_id = ? ORDER BY c.created_at DESC";
        List<CartItem> result = new ArrayList<>();
        Cursor cursor = helper.getReadableDatabase()
                .rawQuery(sql, new String[]{String.valueOf(userId)});
        try {
            while (cursor.moveToNext()) {
                CartItem item = new CartItem();
                item.setId(cursor.getLong(0));
                item.setUserId(cursor.getLong(1));
                item.setProductId(cursor.getLong(2));
                item.setQuantity(cursor.getInt(3));
                item.setProductName(cursor.getString(4));
                item.setPrice(cursor.getDouble(5));
                item.setCover(cursor.getString(6));
                item.setSellerId(cursor.getLong(7));
                result.add(item);
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    public int updateQuantity(long cartId, int quantity) {
        if (quantity <= 0) {
            return remove(cartId);
        }
        ContentValues values = new ContentValues();
        values.put("quantity", quantity);
        int rows = helper.getWritableDatabase().update(DBHelper.T_CART, values,
                "_id = ?", new String[]{String.valueOf(cartId)});
        notifyChanged();
        return rows;
    }

    public int remove(long cartId) {
        int rows = helper.getWritableDatabase().delete(DBHelper.T_CART,
                "_id = ?", new String[]{String.valueOf(cartId)});
        notifyChanged();
        return rows;
    }

    public int clear(long userId) {
        int rows = helper.getWritableDatabase().delete(DBHelper.T_CART,
                "user_id = ?", new String[]{String.valueOf(userId)});
        notifyChanged();
        return rows;
    }

    /** 购物车角标数量（商品件数求和），首页底部导航使用 */
    public int count(long userId) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT SUM(quantity) FROM cart WHERE user_id = ?",
                new String[]{String.valueOf(userId)});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    private void notifyChanged() {
        Intent intent = new Intent(Const.ACTION_CART_CHANGED);
        intent.setPackage(context.getPackageName());
        context.sendBroadcast(intent);
    }
}
