package com.qinmy.campusmarket.ui;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.adapter.CartAdapter;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.CartDao;
import com.qinmy.campusmarket.data.model.CartItem;
import com.qinmy.campusmarket.receiver.DataChangeReceiver;
import com.qinmy.campusmarket.util.DateUtils;
import com.qinmy.campusmarket.util.Prefs;

import java.util.List;

/**
 * 购物车页：数量增减、勾选、删除、清空与去结算；数据变化由广播驱动刷新。
 * 文件：ui/CartActivity.java  类：CartActivity
 */
public class CartActivity extends AppCompatActivity
        implements CartAdapter.OnCartActionListener, DataChangeReceiver.OnDataChangedListener {

    private RecyclerView rvCart;
    private TextView tvTotal;
    private TextView tvEmpty;
    private CheckBox cbAll;
    private CartAdapter adapter;
    private CartDao cartDao;
    private DataChangeReceiver dataChangeReceiver;
    private boolean syncingAll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);
        cartDao = new CartDao(this);

        rvCart = findViewById(R.id.rv_cart);
        tvTotal = findViewById(R.id.tv_total);
        tvEmpty = findViewById(R.id.tv_empty);
        cbAll = findViewById(R.id.cb_all);

        adapter = new CartAdapter(this);
        rvCart.setLayoutManager(new LinearLayoutManager(this));
        rvCart.setAdapter(adapter);

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btn_clear).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClear();
            }
        });
        findViewById(R.id.btn_checkout).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                goCheckout();
            }
        });
        cbAll.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (syncingAll) {
                    return;
                }
                adapter.setAllChecked(isChecked);
                updateTotal();
            }
        });
    }

    private void loadData() {
        List<CartItem> list = cartDao.list(Prefs.getUserId(this));
        adapter.setData(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        updateTotal();
    }

    private void updateTotal() {
        tvTotal.setText("合计：" + DateUtils.money(adapter.getCheckedTotal()));
        syncingAll = true;
        cbAll.setChecked(adapter.isAllChecked());
        syncingAll = false;
    }

    @Override
    public void onQuantityChanged(CartItem item, int newQuantity) {
        cartDao.updateQuantity(item.getId(), newQuantity);
        loadData();
    }

    @Override
    public void onDelete(final CartItem item) {
        new AlertDialog.Builder(this)
                .setTitle("移除商品")
                .setMessage("确定将《" + item.getProductName() + "》移出购物车？")
                .setNegativeButton("取消", null)
                .setPositiveButton("移除", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        cartDao.remove(item.getId());
                        loadData();
                        toast("已移出购物车");
                    }
                })
                .show();
    }

    @Override
    public void onCheckedChanged() {
        updateTotal();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setTitle("清空购物车")
                .setMessage("将删除购物车中的全部商品，是否继续？")
                .setNegativeButton("取消", null)
                .setPositiveButton("清空", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        cartDao.clear(Prefs.getUserId(CartActivity.this));
                        loadData();
                        toast("购物车已清空");
                    }
                })
                .show();
    }

    /** 结算：把勾选条目的购物车 id 数组通过 Intent 传给结算页 */
    private void goCheckout() {
        List<CartItem> checked = adapter.getCheckedItems();
        if (checked.isEmpty()) {
            toast("请先勾选要结算的商品");
            return;
        }
        long[] ids = new long[checked.size()];
        for (int i = 0; i < checked.size(); i++) {
            ids[i] = checked.get(i).getId();
        }
        Intent intent = new Intent(this, CheckoutActivity.class);
        intent.putExtra(Const.EXTRA_CART_IDS, ids);
        startActivity(intent);
    }

    @Override
    protected void onStart() {
        super.onStart();
        dataChangeReceiver = new DataChangeReceiver(this);
        IntentFilter filter = new IntentFilter(Const.ACTION_CART_CHANGED);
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

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
