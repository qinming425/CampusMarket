package com.qinmy.campusmarket.provider;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.DBHelper;

/**
 * 自定义 ContentProvider：把商品数据以 content://com.qinmy.campusmarket.provider/product 的
 * 形式对外共享，写入后通过 notifyChange 通知所有 ContentObserver 刷新界面。
 * 文件：provider/MarketProvider.java  类：MarketProvider
 */
public class MarketProvider extends ContentProvider {

    public static final String CONTENT_TYPE_DIR =
            "vnd.android.cursor.dir/vnd." + Const.AUTHORITY + "." + Const.PATH_PRODUCT;
    public static final String CONTENT_TYPE_ITEM =
            "vnd.android.cursor.item/vnd." + Const.AUTHORITY + "." + Const.PATH_PRODUCT;

    public static final Uri URI_PRODUCT =
            Uri.parse("content://" + Const.AUTHORITY + "/" + Const.PATH_PRODUCT);

    private static final int CODE_DIR = 1;
    private static final int CODE_ITEM = 2;
    private static final UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        MATCHER.addURI(Const.AUTHORITY, Const.PATH_PRODUCT, CODE_DIR);
        MATCHER.addURI(Const.AUTHORITY, Const.PATH_PRODUCT + "/#", CODE_ITEM);
    }

    private SQLiteDatabase db;

    @Override
    public boolean onCreate() {
        Context context = getContext();
        db = context == null ? null : DBHelper.getInstance(context).getWritableDatabase();
        return db != null;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection,
                        @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        Cursor cursor;
        switch (MATCHER.match(uri)) {
            case CODE_DIR:
                cursor = db.query(DBHelper.T_PRODUCT, projection, selection, selectionArgs,
                        null, null, sortOrder == null ? "created_at DESC" : sortOrder);
                break;
            case CODE_ITEM:
                cursor = db.query(DBHelper.T_PRODUCT, projection, appendId(selection),
                        appendIdArgs(uri, selectionArgs), null, null, sortOrder);
                break;
            default:
                throw new IllegalArgumentException("不支持的 URI：" + uri);
        }
        Context context = getContext();
        if (context != null) {
            cursor.setNotificationUri(context.getContentResolver(), uri);
        }
        return cursor;
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        return MATCHER.match(uri) == CODE_DIR ? CONTENT_TYPE_DIR : CONTENT_TYPE_ITEM;
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        if (MATCHER.match(uri) != CODE_DIR) {
            throw new IllegalArgumentException("insert 只支持集合 URI：" + uri);
        }
        long id = db.insert(DBHelper.T_PRODUCT, null, values);
        if (id > 0) {
            notifyChange();
            return ContentUris.withAppendedId(URI_PRODUCT, id);
        }
        return null;
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) {
        int rows;
        if (MATCHER.match(uri) == CODE_ITEM) {
            rows = db.delete(DBHelper.T_PRODUCT, appendId(selection), appendIdArgs(uri, selectionArgs));
        } else {
            rows = db.delete(DBHelper.T_PRODUCT, selection, selectionArgs);
        }
        if (rows > 0) {
            notifyChange();
        }
        return rows;
    }

    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values,
                      @Nullable String selection, @Nullable String[] selectionArgs) {
        int rows;
        if (MATCHER.match(uri) == CODE_ITEM) {
            rows = db.update(DBHelper.T_PRODUCT, values, appendId(selection),
                    appendIdArgs(uri, selectionArgs));
        } else {
            rows = db.update(DBHelper.T_PRODUCT, values, selection, selectionArgs);
        }
        if (rows > 0) {
            notifyChange();
        }
        return rows;
    }

    private void notifyChange() {
        Context context = getContext();
        if (context != null) {
            context.getContentResolver().notifyChange(URI_PRODUCT, null);
        }
    }

    private String appendId(@Nullable String selection) {
        return selection == null || selection.length() == 0 ? "_id = ?" : selection + " AND _id = ?";
    }

    private String[] appendIdArgs(Uri uri, @Nullable String[] selectionArgs) {
        String id = uri.getLastPathSegment();
        if (selectionArgs == null || selectionArgs.length == 0) {
            return new String[]{id};
        }
        String[] args = new String[selectionArgs.length + 1];
        System.arraycopy(selectionArgs, 0, args, 0, selectionArgs.length);
        args[selectionArgs.length] = id;
        return args;
    }
}
