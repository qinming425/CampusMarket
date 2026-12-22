package com.qinmy.campusmarket.ui;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.adapter.ProductAdapter;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.CartDao;
import com.qinmy.campusmarket.data.OrderDao;
import com.qinmy.campusmarket.data.ProductDao;
import com.qinmy.campusmarket.data.model.Product;
import com.qinmy.campusmarket.provider.MarketProvider;
import com.qinmy.campusmarket.receiver.DataChangeReceiver;
import com.qinmy.campusmarket.service.OrderReminderService;
import com.qinmy.campusmarket.util.HttpUtil;
import com.qinmy.campusmarket.util.Prefs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 主界面：分类筛选 + 商品网格 + 搜索入口 + 网络公告 + 底部导航 + 发布入口。
 * 通过 ContentObserver 监听 ContentProvider 变更，通过广播监听购物车/订单变更，实现全局自动刷新。
 * 文件：ui/MainActivity.java  类：MainActivity
 */
public class MainActivity extends AppCompatActivity implements DataChangeReceiver.OnDataChangedListener {

    private static final String CATEGORY_ALL = "全部";

    private EditText etSearch;
    private TextView tvPending;
    private TextView tvNavCart;
    private TextView tvEmpty;
    private LinearLayout llCategories;
    private RecyclerView rvProducts;
    private SwipeRefreshLayout srlRefresh;
    private ProductAdapter adapter;

    private ProductDao productDao;
    private CartDao cartDao;
    private OrderDao orderDao;

    private DataChangeReceiver dataChangeReceiver;
    private ContentObserver productObserver;
    private OrderReminderService reminderService;
    private boolean bound;

    private String currentCategory = CATEGORY_ALL;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            reminderService = ((OrderReminderService.LocalBinder) service).getService();
            bound = true;
            updatePendingBanner();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            reminderService = null;
            bound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        productDao = new ProductDao(this);
        cartDao = new CartDao(this);
        orderDao = new OrderDao(this);

        initViews();
        buildCategoryChips();
        setupProductList();
        setupClicks();

        // 监听自定义 ContentProvider 的商品数据变化（第 6 章）
        productObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                loadProducts();
            }
        };
        getContentResolver().registerContentObserver(MarketProvider.URI_PRODUCT, true, productObserver);

        startReminderService();
        requestNotificationPermission();

        TextView tvHello = findViewById(R.id.tv_hello);
        tvHello.setText("你好，" + Prefs.getNickname(this));
    }

    private void initViews() {
        etSearch = findViewById(R.id.et_search);
        tvPending = findViewById(R.id.tv_pending);
        tvNavCart = findViewById(R.id.tv_nav_cart);
        tvEmpty = findViewById(R.id.tv_empty);
        llCategories = findViewById(R.id.ll_categories);
        rvProducts = findViewById(R.id.rv_products);
        srlRefresh = findViewById(R.id.srl_refresh);
    }

    /** 分类条按 Const.CATEGORIES 动态生成，选中态用 selector 背景区分 */
    private void buildCategoryChips() {
        llCategories.removeAllViews();
        List<String> categories = new ArrayList<>();
        categories.add(CATEGORY_ALL);
        Collections.addAll(categories, Const.CATEGORIES);
        for (final String category : categories) {
            TextView chip = new TextView(this);
            chip.setText(category);
            chip.setTextSize(13);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(14), dp(7), dp(14), dp(7));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.rightMargin = dp(8);
            chip.setLayoutParams(params);
            chip.setBackgroundResource(R.drawable.bg_chip);
            chip.setSelected(CATEGORY_ALL.equals(category));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    currentCategory = category;
                    for (int i = 0; i < llCategories.getChildCount(); i++) {
                        View child = llCategories.getChildAt(i);
                        child.setSelected(child == v);
                    }
                    loadProducts();
                }
            });
            llCategories.addView(chip);
        }
    }

    private void setupProductList() {
        adapter = new ProductAdapter(new ProductAdapter.OnProductActionListener() {
            @Override
            public void onItemClick(Product product) {
                Intent intent = new Intent(MainActivity.this, ProductDetailActivity.class);
                intent.putExtra(Const.EXTRA_PRODUCT_ID, product.getId());
                startActivity(intent);
            }

            @Override
            public void onItemLongClick(Product product) {
                if (product.getSellerId() == Prefs.getUserId(MainActivity.this)) {
                    toast("长按可进入「我的发布」中编辑或删除");
                }
            }
        });
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        rvProducts.setAdapter(adapter);

        srlRefresh.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                loadProducts();
            }
        });
    }

    private void setupClicks() {
        findViewById(R.id.btn_search).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                search();
            }
        });
        etSearch.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    search();
                    return true;
                }
                return false;
            }
        });
        findViewById(R.id.btn_notice).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showNotices();
            }
        });
        tvPending.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, OrderListActivity.class));
            }
        });
        findViewById(R.id.fab_publish).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, PublishActivity.class);
                startActivityForResult(intent, Const.REQ_PUBLISH);
            }
        });
        findViewById(R.id.ll_nav_cart).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, CartActivity.class));
            }
        });
        findViewById(R.id.ll_nav_order).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, OrderListActivity.class));
            }
        });
        findViewById(R.id.ll_nav_mine).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
    }

    /** 搜索：把关键词通过 Intent 显式传给结果页（第 4 章 Intent 传参） */
    private void search() {
        String keyword = etSearch.getText().toString().trim();
        if (TextUtils.isEmpty(keyword)) {
            toast("请输入搜索关键词");
            return;
        }
        Prefs.setLastKeyword(this, keyword);
        Intent intent = new Intent(this, ProductListActivity.class);
        intent.putExtra(Const.EXTRA_KEYWORD, keyword);
        startActivity(intent);
    }

    /** 联网获取公告 JSON，失败时 HttpUtil 内部回退到本地 assets */
    private void showNotices() {
        HttpUtil.loadNotices(this, new HttpUtil.NoticeCallback() {
            @Override
            public void onResult(List<String> notices, String tip) {
                // 列表与来源说明合并到同一段文本，避免 setItems 与 setMessage 同时使用导致列表被覆盖
                StringBuilder builder = new StringBuilder();
                for (int i = 0; i < notices.size(); i++) {
                    builder.append(i + 1).append(". ").append(notices.get(i)).append("\n");
                }
                builder.append("\n").append(tip);
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("校园公告")
                        .setMessage(builder.toString())
                        .setPositiveButton("知道了", null)
                        .show();
            }
        });
    }

    private void loadProducts() {
        String category = CATEGORY_ALL.equals(currentCategory) ? null : currentCategory;
        List<Product> list = productDao.queryOnSale(null, category, ProductDao.SORT_NEW);
        adapter.setData(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        srlRefresh.setRefreshing(false);
    }

    private void updateCartBadge() {
        int count = cartDao.count(Prefs.getUserId(this));
        tvNavCart.setText(count > 0 ? "购物车·" + count : "购物车");
    }

    /** 待付款提醒条：优先用绑定的 Service 查询，服务未连接时回落查库 */
    private void updatePendingBanner() {
        long userId = Prefs.getUserId(this);
        if (userId <= 0) {
            return;
        }
        int count = bound && reminderService != null
                ? reminderService.getPendingCount() : orderDao.pendingCount(userId);
        if (count > 0) {
            tvPending.setVisibility(View.VISIBLE);
            tvPending.setText("你有 " + count + " 笔待付款订单，点击查看");
        } else {
            tvPending.setVisibility(View.GONE);
        }
    }

    private void startReminderService() {
        if (Prefs.isReminderOn(this)) {
            startService(new Intent(this, OrderReminderService.class));
            bindService(new Intent(this, OrderReminderService.class),
                    serviceConnection, Context.BIND_AUTO_CREATE);
        }
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    Const.REQ_PERM_NOTIFICATION);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        dataChangeReceiver = new DataChangeReceiver(this);
        IntentFilter filter = new IntentFilter();
        filter.addAction(Const.ACTION_PRODUCT_CHANGED);
        filter.addAction(Const.ACTION_CART_CHANGED);
        filter.addAction(Const.ACTION_ORDER_CHANGED);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(dataChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(dataChangeReceiver, filter);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProducts();
        updateCartBadge();
        updatePendingBanner();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (dataChangeReceiver != null) {
            unregisterReceiver(dataChangeReceiver);
            dataChangeReceiver = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (productObserver != null) {
            getContentResolver().unregisterContentObserver(productObserver);
        }
        if (bound) {
            unbindService(serviceConnection);
            bound = false;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Const.REQ_PUBLISH && resultCode == RESULT_OK) {
            toast("商品已发布");
            loadProducts();
        }
    }

    @Override
    public void onDataChanged(String action) {
        loadProducts();
        updateCartBadge();
        updatePendingBanner();
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
