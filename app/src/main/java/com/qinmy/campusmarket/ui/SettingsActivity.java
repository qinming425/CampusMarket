package com.qinmy.campusmarket.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebView;
import android.widget.CompoundButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.OrderDao;
import com.qinmy.campusmarket.data.UserDao;
import com.qinmy.campusmarket.data.model.User;
import com.qinmy.campusmarket.service.OrderReminderService;
import com.qinmy.campusmarket.util.Prefs;

import java.io.File;

/**
 * 设置页：个人信息、订单提醒开关（SharedPreferences 持久化）、我的发布、数据导出、
 * 清理缓存、用户协议（WebView）、版权说明与退出登录。
 * 文件：ui/SettingsActivity.java  类：SettingsActivity
 */
public class SettingsActivity extends AppCompatActivity {

    private SwitchCompat swReminder;
    private UserDao userDao;
    private OrderDao orderDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        userDao = new UserDao(this);
        orderDao = new OrderDao(this);
        swReminder = findViewById(R.id.sw_reminder);

        showProfile();
        setupClicks();
    }

    private void showProfile() {
        User user = userDao.findById(Prefs.getUserId(this));
        TextView tvNickname = findViewById(R.id.tv_nickname);
        TextView tvAccount = findViewById(R.id.tv_account);
        TextView tvPhone = findViewById(R.id.tv_phone);
        if (user == null) {
            tvNickname.setText("未登录");
            tvAccount.setText("");
            tvPhone.setText("");
            return;
        }
        tvNickname.setText(user.getNickname());
        tvAccount.setText("账号：" + user.getAccount());
        tvPhone.setText("手机号：" + (user.getPhone() == null ? "未填写" : user.getPhone()));
    }

    private void setupClicks() {
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // 提醒开关：写入 SharedPreferences，并真正启动/停止后台服务
        swReminder.setChecked(Prefs.isReminderOn(this));
        swReminder.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                Prefs.setReminderOn(SettingsActivity.this, isChecked);
                Intent service = new Intent(SettingsActivity.this, OrderReminderService.class);
                if (isChecked) {
                    startService(service);
                    toast("订单提醒已开启");
                } else {
                    stopService(service);
                    toast("订单提醒已关闭");
                }
            }
        });

        findViewById(R.id.tv_my_publish).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(SettingsActivity.this, ProductListActivity.class);
                intent.putExtra(Const.EXTRA_SELLER_ID, Prefs.getUserId(SettingsActivity.this));
                startActivity(intent);
            }
        });

        findViewById(R.id.tv_export).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportOrders();
            }
        });

        findViewById(R.id.tv_clear_cache).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClearCache();
            }
        });

        findViewById(R.id.tv_agreement).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAgreement();
            }
        });

        findViewById(R.id.tv_about).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAbout();
            }
        });

        findViewById(R.id.btn_logout).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmLogout();
            }
        });
    }

    /** 数据导出：把订单写成 CSV 存到应用外部私有目录（第 5 章 File 存储） */
    private void exportOrders() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final String path = orderDao.exportCsv(Prefs.getUserId(SettingsActivity.this));
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            new AlertDialog.Builder(SettingsActivity.this)
                                    .setTitle("导出成功")
                                    .setMessage("订单数据已导出为 CSV：\n" + path)
                                    .setPositiveButton("知道了", null)
                                    .show();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast("导出失败：" + e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private void confirmClearCache() {
        new AlertDialog.Builder(this)
                .setTitle("清理缓存")
                .setMessage("将删除已保存的商品封面图片缓存，是否继续？")
                .setNegativeButton("取消", null)
                .setPositiveButton("清理", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        File dir = new File(getFilesDir(), "product_img");
                        int count = 0;
                        File[] files = dir.listFiles();
                        if (files != null) {
                            for (File file : files) {
                                if (file.delete()) {
                                    count++;
                                }
                            }
                        }
                        toast("已清理 " + count + " 个缓存文件");
                    }
                })
                .show();
    }

    /** 用户协议用 WebView 加载 assets 内的 HTML（第 9 章 WebView） */
    private void showAgreement() {
        WebView webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(false);
        webView.loadUrl("file:///android_asset/agreement.html");
        new AlertDialog.Builder(this)
                .setTitle("用户协议")
                .setView(webView)
                .setPositiveButton("我已阅读", null)
                .show();
    }

    /** 版权说明：按期末课程设计要求注明开发作者姓名与学号 */
    private void showAbout() {
        String message = "校园集市 v1.0\n\n"
                + "开发作者：秦铭阳\n"
                + "学　　号：202434075304\n"
                + "课程名称：移动应用开发技术\n"
                + "技术栈：SQLite + ContentProvider + Service + 广播 + RecyclerView\n\n"
                + "版权说明：本应用为课程实践作品，仅供学习交流，禁止用于商业用途。";
        new AlertDialog.Builder(this)
                .setTitle("关于与版权说明")
                .setMessage(message)
                .setPositiveButton("关闭", null)
                .show();
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("退出登录")
                .setMessage("退出后需要重新输入账号密码，是否继续？")
                .setNegativeButton("取消", null)
                .setPositiveButton("退出", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        Prefs.logout(SettingsActivity.this);
                        stopService(new Intent(SettingsActivity.this, OrderReminderService.class));
                        Intent intent = new Intent(SettingsActivity.this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }
                })
                .show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
