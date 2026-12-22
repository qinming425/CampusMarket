package com.qinmy.campusmarket.service;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.data.OrderDao;
import com.qinmy.campusmarket.ui.OrderListActivity;
import com.qinmy.campusmarket.util.Prefs;

/**
 * 订单提醒服务：Started + Bound 两种方式都支持。
 * startService 后按固定周期扫描待付款订单并发送通知；bindService 后可实时取到待付款笔数。
 * 文件：service/OrderReminderService.java  类：OrderReminderService
 */
public class OrderReminderService extends Service {

    private static final String TAG = "OrderReminderService";
    public static final String CHANNEL_ID = "order_reminder";
    private static final long INTERVAL = 60 * 1000L;
    private static final long NOTIFY_GAP = 5 * 60 * 1000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final IBinder binder = new LocalBinder();
    private OrderDao orderDao;
    private long lastNotifyAt;

    /** 让 Activity 能拿到服务实例，属于 Bound Service 的典型用法 */
    public class LocalBinder extends Binder {
        public OrderReminderService getService() {
            return OrderReminderService.this;
        }
    }

    private final Runnable checkTask = new Runnable() {
        @Override
        public void run() {
            checkPendingOrders();
            handler.postDelayed(this, INTERVAL);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        orderDao = new OrderDao(this);
        Log.i(TAG, "onCreate：服务创建");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.i(TAG, "onStartCommand：开始周期性检查待付款订单");
        handler.removeCallbacks(checkTask);
        handler.postDelayed(checkTask, 2000);
        return START_STICKY;
    }

    private void checkPendingOrders() {
        long userId = Prefs.getUserId(this);
        if (userId <= 0 || orderDao == null) {
            return;
        }
        int count = orderDao.pendingCount(userId);
        Log.i(TAG, "检查待付款订单数量：" + count);
        if (count > 0 && System.currentTimeMillis() - lastNotifyAt > NOTIFY_GAP) {
            lastNotifyAt = System.currentTimeMillis();
            showNotification(count);
        }
    }

    private void showNotification(int count) {
        Intent intent = new Intent(this, OrderListActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, flags);
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }
        builder.setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("校园集市订单提醒")
                .setContentText("你有 " + count + " 笔订单待付款，点击查看")
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(1001, builder.build());
        }
    }

    /** 供绑定方查询待付款笔数 */
    public int getPendingCount() {
        long userId = Prefs.getUserId(this);
        return userId <= 0 || orderDao == null ? 0 : orderDao.pendingCount(userId);
    }

    @Override
    public IBinder onBind(Intent intent) {
        Log.i(TAG, "onBind：Activity 已绑定服务");
        return binder;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        Log.i(TAG, "onUnbind：Activity 已解绑服务");
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        Log.i(TAG, "onDestroy：服务停止，移除定时任务");
        super.onDestroy();
    }
}
