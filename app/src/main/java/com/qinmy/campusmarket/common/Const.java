package com.qinmy.campusmarket.common;

/**
 * 全局常量：SharedPreferences 键名、广播 Action、ContentProvider 授权名、请求码。
 * 文件：common/Const.java
 */
public final class Const {

    private Const() {
    }

    /* ---------- SharedPreferences ---------- */
    public static final String SP_NAME = "campus_market_sp";
    public static final String KEY_LOGIN_USER_ID = "login_user_id";
    public static final String KEY_LOGIN_ACCOUNT = "login_account";
    public static final String KEY_LOGIN_NICKNAME = "login_nickname";
    public static final String KEY_REMEMBER = "remember_account";
    public static final String KEY_REMINDER_ON = "order_reminder_on";
    public static final String KEY_LAST_KEYWORD = "last_keyword";

    /* ---------- 广播 Action（自定义，数据变更通知） ---------- */
    public static final String ACTION_PRODUCT_CHANGED = "com.qinmy.campusmarket.action.PRODUCT_CHANGED";
    public static final String ACTION_CART_CHANGED = "com.qinmy.campusmarket.action.CART_CHANGED";
    public static final String ACTION_ORDER_CHANGED = "com.qinmy.campusmarket.action.ORDER_CHANGED";

    /* ---------- ContentProvider ---------- */
    public static final String AUTHORITY = "com.qinmy.campusmarket.provider";
    public static final String PATH_PRODUCT = "product";

    /* ---------- 页面请求码 ---------- */
    public static final int REQ_PUBLISH = 1001;
    public static final int REQ_PICK_CONTACT = 1002;
    public static final int REQ_REGISTER = 1003;
    public static final int REQ_PICK_IMAGE = 1004;
    public static final int REQ_PERM_CONTACTS = 2001;
    public static final int REQ_PERM_NOTIFICATION = 2002;

    /* ---------- Intent 传参键 ---------- */
    public static final String EXTRA_KEYWORD = "extra_keyword";
    public static final String EXTRA_CATEGORY = "extra_category";
    public static final String EXTRA_PRODUCT_ID = "extra_product_id";
    public static final String EXTRA_SELLER_ID = "extra_seller_id";
    public static final String EXTRA_ACCOUNT = "extra_account";
    public static final String EXTRA_CART_IDS = "extra_cart_ids";

    /* ---------- 业务常量 ---------- */
    public static final int STATUS_ON_SALE = 1;
    public static final int STATUS_SOLD = 2;
    public static final int STATUS_OFF = 0;

    public static final int ORDER_PENDING = 0;
    public static final int ORDER_PAID = 1;
    public static final int ORDER_FINISHED = 2;
    public static final int ORDER_CANCELED = 3;

    public static final String[] CATEGORIES = {"教材书籍", "电子数码", "生活用品", "运动健身", "代步工具", "其他"};
    public static final String[] CONDITIONS = {"全新", "95新", "9成新", "7成新", "有使用痕迹"};
}
