package com.qinmy.campusmarket.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.qinmy.campusmarket.util.SecurityUtils;

/**
 * SQLite 数据库帮助类：负责建库、建表、创建索引、写入初始数据与版本升级。
 * 文件：data/DBHelper.java  类：DBHelper
 */
public class DBHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "campus_market.db";
    public static final int DB_VERSION = 1;

    /* ---------------- 表名 ---------------- */
    public static final String T_USER = "user";
    public static final String T_PRODUCT = "product";
    public static final String T_CART = "cart";
    public static final String T_ORDER = "orders";
    public static final String T_ORDER_ITEM = "order_item";

    /* ---------------- 建表 DDL ---------------- */
    public static final String DDL_USER =
            "CREATE TABLE user(" +
                    "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "account TEXT NOT NULL UNIQUE," +
                    "password TEXT NOT NULL," +
                    "nickname TEXT NOT NULL," +
                    "phone TEXT," +
                    "created_at INTEGER NOT NULL)";

    public static final String DDL_PRODUCT =
            "CREATE TABLE product(" +
                    "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT NOT NULL," +
                    "price REAL NOT NULL CHECK(price >= 0)," +
                    "category TEXT NOT NULL," +
                    "condition_level TEXT," +
                    "description TEXT," +
                    "cover TEXT," +
                    "seller_id INTEGER NOT NULL," +
                    "status INTEGER NOT NULL DEFAULT 1," +
                    "created_at INTEGER NOT NULL," +
                    "FOREIGN KEY(seller_id) REFERENCES user(_id) ON DELETE CASCADE)";

    public static final String DDL_CART =
            "CREATE TABLE cart(" +
                    "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "user_id INTEGER NOT NULL," +
                    "product_id INTEGER NOT NULL," +
                    "quantity INTEGER NOT NULL DEFAULT 1 CHECK(quantity > 0)," +
                    "created_at INTEGER NOT NULL," +
                    "UNIQUE(user_id, product_id)," +
                    "FOREIGN KEY(user_id) REFERENCES user(_id) ON DELETE CASCADE," +
                    "FOREIGN KEY(product_id) REFERENCES product(_id) ON DELETE CASCADE)";

    public static final String DDL_ORDER =
            "CREATE TABLE orders(" +
                    "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "order_no TEXT NOT NULL UNIQUE," +
                    "user_id INTEGER NOT NULL," +
                    "receiver TEXT NOT NULL," +
                    "phone TEXT NOT NULL," +
                    "address TEXT," +
                    "total REAL NOT NULL," +
                    "status INTEGER NOT NULL DEFAULT 0," +
                    "created_at INTEGER NOT NULL," +
                    "FOREIGN KEY(user_id) REFERENCES user(_id) ON DELETE CASCADE)";

    public static final String DDL_ORDER_ITEM =
            "CREATE TABLE order_item(" +
                    "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "order_id INTEGER NOT NULL," +
                    "product_id INTEGER NOT NULL," +
                    "product_name TEXT NOT NULL," +
                    "price REAL NOT NULL," +
                    "quantity INTEGER NOT NULL," +
                    "cover TEXT," +
                    "FOREIGN KEY(order_id) REFERENCES orders(_id) ON DELETE CASCADE)";

    public static final String DDL_INDEX_PRODUCT_CATEGORY =
            "CREATE INDEX idx_product_category ON product(category)";
    public static final String DDL_INDEX_PRODUCT_SELLER =
            "CREATE INDEX idx_product_seller ON product(seller_id)";
    public static final String DDL_INDEX_ORDER_ITEM_ORDER =
            "CREATE INDEX idx_order_item_order ON order_item(order_id)";

    private static volatile DBHelper instance;

    private DBHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    /** 单例：避免多处 new 造成数据库多连接 */
    public static DBHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (DBHelper.class) {
                if (instance == null) {
                    instance = new DBHelper(context);
                }
            }
        }
        return instance;
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // 打开外键约束，保证 product.seller_id / order_item.order_id 的级联生效
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(DDL_USER);
        db.execSQL(DDL_PRODUCT);
        db.execSQL(DDL_CART);
        db.execSQL(DDL_ORDER);
        db.execSQL(DDL_ORDER_ITEM);
        db.execSQL(DDL_INDEX_PRODUCT_CATEGORY);
        db.execSQL(DDL_INDEX_PRODUCT_SELLER);
        db.execSQL(DDL_INDEX_ORDER_ITEM_ORDER);
        insertSeedData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 课程项目数据可重建：升级时删表重建，避免手写复杂迁移脚本
        db.execSQL("DROP TABLE IF EXISTS " + T_ORDER_ITEM);
        db.execSQL("DROP TABLE IF EXISTS " + T_ORDER);
        db.execSQL("DROP TABLE IF EXISTS " + T_CART);
        db.execSQL("DROP TABLE IF EXISTS " + T_PRODUCT);
        db.execSQL("DROP TABLE IF EXISTS " + T_USER);
        onCreate(db);
    }

    /** 首次安装写入一个演示账号与 8 条商品，保证首次运行列表非空 */
    private void insertSeedData(SQLiteDatabase db) {
        long now = System.currentTimeMillis();
        ContentValues user = new ContentValues();
        user.put("account", "demo");
        user.put("password", SecurityUtils.sha256("123456"));
        user.put("nickname", "校园小助手");
        user.put("phone", "13800000000");
        user.put("created_at", now);
        long sellerId = db.insert(T_USER, null, user);

        String[][] seeds = {
                {"移动应用开发技术（教材）", "25.0", "教材书籍", "9成新", "第 2 版，无笔记，附赠实验指导书复印件。"},
                {"iPad 2021 保护壳", "39.0", "电子数码", "95新", "深空灰，带键盘，键盘功能正常。"},
                {"小米 LED 台灯", "79.0", "生活用品", "全新", "未拆封，宿舍学习用刚好。"},
                {"羽毛球拍一对", "45.0", "运动健身", "9成新", "含三只球，拍面无线。"},
                {"山地自行车", "320.0", "代步工具", "7成新", "26 寸，刹车刚换，校内可看车。"},
                {"考研数学复习全书", "30.0", "教材书籍", "95新", "做过前三章，后附真题册完整。"},
                {"真无线蓝牙耳机", "129.0", "电子数码", "全新", "未拆封，支持主动降噪。"},
                {"宿舍折叠收纳箱", "15.0", "生活用品", "9成新", "两只装，可折叠，容量 45L。"}
        };
        for (String[] s : seeds) {
            ContentValues cv = new ContentValues();
            cv.put("name", s[0]);
            cv.put("price", Double.parseDouble(s[1]));
            cv.put("category", s[2]);
            cv.put("condition_level", s[3]);
            cv.put("description", s[4]);
            cv.put("cover", "");
            cv.put("seller_id", sellerId);
            cv.put("status", 1);
            cv.put("created_at", now);
            db.insert(T_PRODUCT, null, cv);
        }
    }
}
