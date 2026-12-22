package com.qinmy.campusmarket.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.model.Product;
import com.qinmy.campusmarket.provider.MarketProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品表 product 的数据访问对象，封装增删改查。
 * 每次写操作后同时发出 ContentProvider 变更通知与自定义广播，实现列表自动刷新。
 * 文件：data/ProductDao.java  类：ProductDao
 */
public class ProductDao {

    /** 排序方式：0 最新发布，1 价格升序，2 价格降序 */
    public static final int SORT_NEW = 0;
    public static final int SORT_PRICE_ASC = 1;
    public static final int SORT_PRICE_DESC = 2;

    private final Context context;
    private final DBHelper helper;

    public ProductDao(Context context) {
        this.context = context.getApplicationContext();
        this.helper = DBHelper.getInstance(context);
    }

    /** 新增商品，返回自增主键 */
    public long insert(Product product) {
        ContentValues values = new ContentValues();
        values.put("name", product.getName());
        values.put("price", product.getPrice());
        values.put("category", product.getCategory());
        values.put("condition_level", product.getConditionLevel());
        values.put("description", product.getDescription());
        values.put("cover", product.getCover());
        values.put("seller_id", product.getSellerId());
        values.put("status", Const.STATUS_ON_SALE);
        values.put("created_at", System.currentTimeMillis());
        long id = helper.getWritableDatabase().insert(DBHelper.T_PRODUCT, null, values);
        notifyChanged();
        return id;
    }

    /** 修改商品，返回受影响行数 */
    public int update(Product product) {
        ContentValues values = new ContentValues();
        values.put("name", product.getName());
        values.put("price", product.getPrice());
        values.put("category", product.getCategory());
        values.put("condition_level", product.getConditionLevel());
        values.put("description", product.getDescription());
        values.put("cover", product.getCover());
        int rows = helper.getWritableDatabase().update(DBHelper.T_PRODUCT, values,
                "_id = ?", new String[]{String.valueOf(product.getId())});
        notifyChanged();
        return rows;
    }

    /** 删除商品，返回受影响行数（外键级联会同步删除购物车中的对应条目） */
    public int delete(long productId) {
        int rows = helper.getWritableDatabase().delete(DBHelper.T_PRODUCT,
                "_id = ?", new String[]{String.valueOf(productId)});
        notifyChanged();
        return rows;
    }

    public int updateStatus(long productId, int status) {
        ContentValues values = new ContentValues();
        values.put("status", status);
        int rows = helper.getWritableDatabase().update(DBHelper.T_PRODUCT, values,
                "_id = ?", new String[]{String.valueOf(productId)});
        notifyChanged();
        return rows;
    }

    public Product findById(long productId) {
        List<Product> list = query(null, null, null, false, SORT_NEW, productId);
        return list.isEmpty() ? null : list.get(0);
    }

    /** 首页使用：仅在售商品 */
    public List<Product> queryOnSale(String keyword, String category, int sortType) {
        return query(keyword, category, null, true, sortType, -1);
    }

    /** 我的发布使用：包含已售与下架 */
    public List<Product> queryBySeller(long sellerId) {
        return query(null, null, sellerId, false, SORT_NEW, -1);
    }

    /**
     * 统一的查询入口：关键词模糊匹配 + 分类精确匹配 + 卖家过滤 + 排序。
     * 通过 LEFT JOIN user 取出卖家昵称，省去列表页二次查询。
     */
    public List<Product> query(String keyword, String category, Long sellerId,
                               boolean onlyOnSale, int sortType, long productId) {
        StringBuilder sql = new StringBuilder(
                "SELECT p._id, p.name, p.price, p.category, p.condition_level, p.description,"
                        + " p.cover, p.seller_id, p.status, p.created_at, u.nickname"
                        + " FROM product p LEFT JOIN user u ON u._id = p.seller_id WHERE 1 = 1");
        List<String> args = new ArrayList<>();
        if (keyword != null && keyword.trim().length() > 0) {
            sql.append(" AND p.name LIKE ?");
            args.add("%" + keyword.trim() + "%");
        }
        if (category != null && category.length() > 0) {
            sql.append(" AND p.category = ?");
            args.add(category);
        }
        if (sellerId != null) {
            sql.append(" AND p.seller_id = ?");
            args.add(String.valueOf(sellerId));
        }
        if (onlyOnSale) {
            sql.append(" AND p.status = 1");
        }
        if (productId > 0) {
            sql.append(" AND p._id = ?");
            args.add(String.valueOf(productId));
        }
        if (sortType == SORT_PRICE_ASC) {
            sql.append(" ORDER BY p.price ASC");
        } else if (sortType == SORT_PRICE_DESC) {
            sql.append(" ORDER BY p.price DESC");
        } else {
            sql.append(" ORDER BY p.created_at DESC");
        }

        List<Product> result = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = db.rawQuery(sql.toString(), args.toArray(new String[0]));
        try {
            while (cursor.moveToNext()) {
                Product p = new Product();
                p.setId(cursor.getLong(cursor.getColumnIndexOrThrow("_id")));
                p.setName(cursor.getString(cursor.getColumnIndexOrThrow("name")));
                p.setPrice(cursor.getDouble(cursor.getColumnIndexOrThrow("price")));
                p.setCategory(cursor.getString(cursor.getColumnIndexOrThrow("category")));
                p.setConditionLevel(cursor.getString(cursor.getColumnIndexOrThrow("condition_level")));
                p.setDescription(cursor.getString(cursor.getColumnIndexOrThrow("description")));
                p.setCover(cursor.getString(cursor.getColumnIndexOrThrow("cover")));
                p.setSellerId(cursor.getLong(cursor.getColumnIndexOrThrow("seller_id")));
                p.setStatus(cursor.getInt(cursor.getColumnIndexOrThrow("status")));
                p.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow("created_at")));
                p.setSellerName(cursor.getString(cursor.getColumnIndexOrThrow("nickname")));
                result.add(p);
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    /** 商品发生变化：通知 ContentProvider 观察者 + 发出自定义广播 */
    private void notifyChanged() {
        context.getContentResolver().notifyChange(MarketProvider.URI_PRODUCT, null);
        Intent intent = new Intent(Const.ACTION_PRODUCT_CHANGED);
        intent.setPackage(context.getPackageName());
        context.sendBroadcast(intent);
    }
}
