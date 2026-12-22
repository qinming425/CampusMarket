package com.qinmy.campusmarket.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.data.DBHelper;
import com.qinmy.campusmarket.util.Prefs;

/**
 * 欢迎界面：展示品牌页 1.8 秒，同时完成建库（首次安装时在这里创建 5 张表与初始数据），
 * 然后根据 SharedPreferences 中的登录态决定进入主界面还是登录页。
 * 文件：ui/SplashActivity.java  类：SplashActivity
 */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY = 1800L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // 提前触发建库与初始数据写入，避免首页首次查询时等待
        DBHelper.getInstance(this).getWritableDatabase();

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                Intent intent;
                if (Prefs.getUserId(SplashActivity.this) > 0) {
                    intent = new Intent(SplashActivity.this, MainActivity.class);
                } else {
                    intent = new Intent(SplashActivity.this, LoginActivity.class);
                }
                startActivity(intent);
                finish();
            }
        }, SPLASH_DELAY);
    }
}
