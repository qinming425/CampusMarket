package com.qinmy.campusmarket;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import com.qinmy.campusmarket.service.OrderReminderService;

/**
 * 应用入口：集中创建通知渠道，避免在 Service 中重复创建。
 * 文件：App.java  类：CampusMarketApp
 */
public class CampusMarketApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                NotificationChannel channel = new NotificationChannel(
                        OrderReminderService.CHANNEL_ID,
                        "订单提醒",
                        NotificationManager.IMPORTANCE_DEFAULT);
                channel.setDescription("待付款订单提醒");
                manager.createNotificationChannel(channel);
            }
        }
    }
}
