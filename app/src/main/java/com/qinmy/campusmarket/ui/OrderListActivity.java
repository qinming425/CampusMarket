package com.qinmy.campusmarket.ui;

import android.content.Context;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.adapter.OrderAdapter;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.OrderDao;
import com.qinmy.campusmarket.data.model.Order;
import com.qinmy.campusmarket.data.model.OrderItem;
import com.qinmy.campusmarket.receiver.DataChangeReceiver;
import com.qinmy.campusmarket.util.DateUtils;
import com.qinmy.campusmarket.util.Prefs;

import java.util.List;

/**
 * 我的订单页：按状态筛选、查看订单明细，长按可付款 / 取消 / 确认收货。
 * 文件：ui/OrderListActivity.java  类：OrderListActivity
 */
public class OrderListActivity extends AppCompatActivity
        implements OrderAdapter.OnOrderActionListener, DataChangeReceiver.OnDataChangedListener {

    private static final String[] FILTER_NAMES = {"全部", "待付款", "待发货", "已完成", "已取消"};
    private static final int[] FILTER_STATUS = {-1, Const.ORDER_PENDING, Const.ORDER_PAID,
            Const.ORDER_FINISHED, Const.ORDER_CANCELED};

    private RecyclerView rvOrders;
    private TextView tvEmpty;
    private LinearLayout llFilters;
    private OrderAdapter adapter;
    private OrderDao orderDao;
    private DataChangeReceiver dataChangeReceiver;
    private int statusFilter = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_list);
        orderDao = new OrderDao(this);

        rvOrders = findViewById(R.id.rv_orders);
        tvEmpty = findViewById(R.id.tv_empty);
        llFilters = findViewById(R.id.ll_filters);

        adapter = new OrderAdapter(this);
        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        rvOrders.setAdapter(adapter);

        buildFilters();

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void buildFilters() {
        llFilters.removeAllViews();
        for (int i = 0; i < FILTER_NAMES.length; i++) {
            final int status = FILTER_STATUS[i];
            TextView chip = new TextView(this);
            chip.setText(FILTER_NAMES[i]);
            chip.setTextSize(13);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(14), dp(6), dp(14), dp(6));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.rightMargin = dp(8);
            chip.setLayoutParams(params);
            chip.setBackgroundResource(R.drawable.bg_chip);
            chip.setSelected(status == statusFilter);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    statusFilter = status;
                    for (int j = 0; j < llFilters.getChildCount(); j++) {
                        llFilters.getChildAt(j).setSelected(llFilters.getChildAt(j) == v);
                    }
                    loadData();
                }
            });
            llFilters.addView(chip);
        }
    }

    private void loadData() {
        List<Order> orders = orderDao.list(Prefs.getUserId(this), statusFilter);
        adapter.setData(orders);
        tvEmpty.setVisibility(orders.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onOrderClick(Order order) {
        StringBuilder builder = new StringBuilder();
        for (OrderItem item : order.getItems()) {
            builder.append("· ").append(item.getProductName()).append(" ×").append(item.getQuantity())
                    .append("  ").append(DateUtils.money(item.getPrice())).append("\n");
        }
        String message = "订单号：" + order.getOrderNo()
                + "\n状态：" + order.getStatusText()
                + "\n下单时间：" + DateUtils.format(order.getCreatedAt())
                + "\n收货人：" + order.getReceiver() + " " + order.getPhone()
                + "\n地址：" + order.getAddress()
                + "\n\n商品明细：\n" + builder
                + "\n合计：" + DateUtils.money(order.getTotal());
        new AlertDialog.Builder(this)
                .setTitle("订单详情")
                .setMessage(message)
                .setPositiveButton("关闭", null)
                .show();
    }

    @Override
    public void onOrderLongClick(Order order) {
        if (order.getStatus() == Const.ORDER_PENDING) {
            String[] actions = {"模拟付款", "取消订单"};
            new AlertDialog.Builder(this)
                    .setTitle("订单操作")
                    .setItems(actions, new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface dialog, int which) {
                            if (which == 0) {
                                updateStatus(order, Const.ORDER_PAID, "已付款，等待卖家发货");
                            } else {
                                updateStatus(order, Const.ORDER_CANCELED, "订单已取消");
                            }
                        }
                    })
                    .show();
        } else if (order.getStatus() == Const.ORDER_PAID) {
            new AlertDialog.Builder(this)
                    .setTitle("确认收货")
                    .setMessage("确认已收到商品？")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("确认收货", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface dialog, int which) {
                            updateStatus(order, Const.ORDER_FINISHED, "交易完成");
                        }
                    })
                    .show();
        } else {
            toast("该订单无可执行操作，点击可查看详情");
        }
    }

    private void updateStatus(Order order, int status, String tip) {
        orderDao.updateStatus(order.getId(), status);
        toast(tip);
        loadData();
    }

    @Override
    protected void onStart() {
        super.onStart();
        dataChangeReceiver = new DataChangeReceiver(this);
        IntentFilter filter = new IntentFilter(Const.ACTION_ORDER_CHANGED);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(dataChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(dataChangeReceiver, filter);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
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
    public void onDataChanged(String action) {
        loadData();
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
