package com.qinmy.campusmarket.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * 数据变更广播接收者：页面在 onStart 注册、onStop 注销，收到广播后刷新列表。
 * 文件：receiver/DataChangeReceiver.java  类：DataChangeReceiver
 */
public class DataChangeReceiver extends BroadcastReceiver {

    private static final String TAG = "DataChangeReceiver";

    /** 回调交给页面实现，避免接收者直接持有 Activity 的强引用字段 */
    public interface OnDataChangedListener {
        void onDataChanged(String action);
    }

    private final OnDataChangedListener listener;

    public DataChangeReceiver(OnDataChangedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? "" : intent.getAction();
        Log.d(TAG, "接收到广播：" + action);
        if (listener != null) {
            listener.onDataChanged(action);
        }
    }
}
