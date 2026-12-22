package com.qinmy.campusmarket.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.model.CartItem;
import com.qinmy.campusmarket.data.model.Order;
import com.qinmy.campusmarket.data.model.OrderItem;
import com.qinmy.campusmarket.util.DateUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单表 orders 与订单明细表 order_item 的数据访问对象。
 * 下单在一个事务里完成"写订单 + 写明细快照 + 商品置为已售 + 清空已购购物车条目"。
 * 文件：data/OrderDao.java  类：OrderDao
 */
public class OrderDao {

    private final Context context;
    private final DBHelper helper;

    public OrderDao(Context context) {
        this.context = context.getApplicationContext();
        this.helper = DBHelper.getInstance(context);
    }

    /**
     * 下单：明细中的商品名与价格以快照方式写入 order_item，避免商品改价后历史订单失真。
     *
     * @return 成功返回订单号，失败返回 null
     */
    public String createOrder(long userId, String receiver, String phone,
                              String address, List<CartItem> items) {
        if (items == null || items.isEmpty()) {
            return null;
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        String orderNo = DateUtils.orderNo();
        double total = 0;
        for (CartItem item : items) {
            total += item.getSubtotal();
        }
        db.beginTransaction();
        try {
            ContentValues orderValues = new ContentValues();
            orderValues.put("order_no", orderNo);
            orderValues.put("user_id", userId);
            orderValues.put("receiver", receiver);
            orderValues.put("phone", phone);
            orderValues.put("address", address);
            orderValues.put("total", total);
            orderValues.put("status", Const.ORDER_PENDING);
            orderValues.put("created_at", System.currentTimeMillis());
            long orderId = db.insert(DBHelper.T_ORDER, null, orderValues);
            if (orderId < 0) {
                db.endTransaction();
                return null;
            }
            for (CartItem item : items) {
                ContentValues itemValues = new ContentValues();
                itemValues.put("order_id", orderId);
                itemValues.put("product_id", item.getProductId());
                itemValues.put("product_name", item.getProductName());
                itemValues.put("price", item.getPrice());
                itemValues.put("quantity", item.getQuantity());
                itemValues.put("cover", item.getCover());
                db.insert(DBHelper.T_ORDER_ITEM, null, itemValues);

                ContentValues soldValues = new ContentValues();
                soldValues.put("status", Const.STATUS_SOLD);
                db.update(DBHelper.T_PRODUCT, soldValues, "_id = ?",
                        new String[]{String.valueOf(item.getProductId())});

                db.delete(DBHelper.T_CART, "user_id = ? AND product_id = ?",
                        new String[]{String.valueOf(userId), String.valueOf(item.getProductId())});
            }
            db.setTransactionSuccessful();
        } catch (Exception e) {
            return null;
        } finally {
            db.endTransaction();
        }
        notifyChanged();
        return orderNo;
    }

    /** 查询订单列表，statusFilter < 0 表示全部；每条订单会带出明细 */
    public List<Order> list(long userId, int statusFilter) {
        List<Order> orders = new ArrayList<>();
        String selection = "user_id = ?";
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(userId));
        if (statusFilter >= 0) {
            selection += " AND status = ?";
            args.add(String.valueOf(statusFilter));
        }
        Cursor cursor = helper.getReadableDatabase().query(DBHelper.T_ORDER, null,
                selection, args.toArray(new String[0]), null, null, "created_at DESC");
        try {
            while (cursor.moveToNext()) {
                Order order = new Order();
                order.setId(cursor.getLong(cursor.getColumnIndexOrThrow("_id")));
                order.setOrderNo(cursor.getString(cursor.getColumnIndexOrThrow("order_no")));
                order.setUserId(cursor.getLong(cursor.getColumnIndexOrThrow("user_id")));
                order.setReceiver(cursor.getString(cursor.getColumnIndexOrThrow("receiver")));
                order.setPhone(cursor.getString(cursor.getColumnIndexOrThrow("phone")));
                order.setAddress(cursor.getString(cursor.getColumnIndexOrThrow("address")));
                order.setTotal(cursor.getDouble(cursor.getColumnIndexOrThrow("total")));
                order.setStatus(cursor.getInt(cursor.getColumnIndexOrThrow("status")));
                order.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow("created_at")));
                order.setItems(items(order.getId()));
                orders.add(order);
            }
        } finally {
            cursor.close();
        }
        return orders;
    }

    public List<OrderItem> items(long orderId) {
        List<OrderItem> items = new ArrayList<>();
        Cursor cursor = helper.getReadableDatabase().query(DBHelper.T_ORDER_ITEM, null,
                "order_id = ?", new String[]{String.valueOf(orderId)}, null, null, "_id ASC");
        try {
            while (cursor.moveToNext()) {
                OrderItem item = new OrderItem();
                item.setId(cursor.getLong(cursor.getColumnIndexOrThrow("_id")));
                item.setOrderId(cursor.getLong(cursor.getColumnIndexOrThrow("order_id")));
                item.setProductId(cursor.getLong(cursor.getColumnIndexOrThrow("product_id")));
                item.setProductName(cursor.getString(cursor.getColumnIndexOrThrow("product_name")));
                item.setPrice(cursor.getDouble(cursor.getColumnIndexOrThrow("price")));
                item.setQuantity(cursor.getInt(cursor.getColumnIndexOrThrow("quantity")));
                item.setCover(cursor.getString(cursor.getColumnIndexOrThrow("cover")));
                items.add(item);
            }
        } finally {
            cursor.close();
        }
        return items;
    }

    /** 更新订单状态；取消订单时把商品状态恢复为在售，便于再次交易 */
    public int updateStatus(long orderId, int status) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("status", status);
        int rows = db.update(DBHelper.T_ORDER, values, "_id = ?",
                new String[]{String.valueOf(orderId)});
        if (status == Const.ORDER_CANCELED) {
            Cursor cursor = db.query(DBHelper.T_ORDER_ITEM, new String[]{"product_id"},
                    "order_id = ?", new String[]{String.valueOf(orderId)}, null, null, null);
            try {
                while (cursor.moveToNext()) {
                    ContentValues onSale = new ContentValues();
                    onSale.put("status", Const.STATUS_ON_SALE);
                    db.update(DBHelper.T_PRODUCT, onSale, "_id = ?",
                            new String[]{String.valueOf(cursor.getLong(0))});
                }
            } finally {
                cursor.close();
            }
        }
        notifyChanged();
        return rows;
    }

    /** 待付款订单数量：供提醒服务与首页角标使用 */
    public int pendingCount(long userId) {
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM orders WHERE user_id = ? AND status = 0",
                new String[]{String.valueOf(userId)});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    /** 数据导出：把订单与明细写成 CSV，保存在应用外部私有目录，返回文件路径 */
    public String exportCsv(long userId) throws IOException {
        List<Order> orders = list(userId, -1);
        File dir = context.getExternalFilesDir("export");
        if (dir == null) {
            dir = context.getFilesDir();
        }
        File file = new File(dir, "orders_" + System.currentTimeMillis() + ".csv");
        FileOutputStream fos = new FileOutputStream(file);
        OutputStreamWriter writer = new OutputStreamWriter(fos, "UTF-8");
        try {
            writer.write("订单号,下单时间,收货人,电话,状态,商品名,单价,数量\n");
            for (Order order : orders) {
                for (OrderItem item : order.getItems()) {
                    writer.write(order.getOrderNo() + "," + DateUtils.format(order.getCreatedAt())
                            + "," + order.getReceiver() + "," + order.getPhone()
                            + "," + order.getStatusText() + "," + item.getProductName()
                            + "," + item.getPrice() + "," + item.getQuantity() + "\n");
                }
            }
            writer.flush();
        } finally {
            writer.close();
        }
        return file.getAbsolutePath();
    }

    private void notifyChanged() {
        Intent intent = new Intent(Const.ACTION_ORDER_CHANGED);
        intent.setPackage(context.getPackageName());
        context.sendBroadcast(intent);
    }
}
