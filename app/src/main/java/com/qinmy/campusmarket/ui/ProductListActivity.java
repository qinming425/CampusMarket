package com.qinmy.campusmarket.ui;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.adapter.ProductAdapter;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.ProductDao;
import com.qinmy.campusmarket.data.model.Product;
import com.qinmy.campusmarket.receiver.DataChangeReceiver;
import com.qinmy.campusmarket.util.Prefs;

import java.util.List;

/**
 * 商品列表页：接收关键词 / 分类 / 卖家 ID 三种 Intent 参数，支持排序与我的发布管理。
 * 文件：ui/ProductListActivity.java  类：ProductListActivity
 */
public class ProductListActivity extends AppCompatActivity implements DataChangeReceiver.OnDataChangedListener {

    private RecyclerView rvList;
    private TextView tvTitle;
    private TextView tvSort;
    private TextView tvEmpty;

    private ProductAdapter adapter;
    private ProductDao productDao;
    private DataChangeReceiver dataChangeReceiver;

    private String keyword;
    private String category;
    private long sellerId = -1;
    private int sortType = ProductDao.SORT_NEW;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_list);

        productDao = new ProductDao(this);
        keyword = getIntent().getStringExtra(Const.EXTRA_KEYWORD);
        category = getIntent().getStringExtra(Const.EXTRA_CATEGORY);
        sellerId = getIntent().getLongExtra(Const.EXTRA_SELLER_ID, -1);

        rvList = findViewById(R.id.rv_list);
        tvTitle = findViewById(R.id.tv_title);
        tvSort = findViewById(R.id.tv_sort);
        tvEmpty = findViewById(R.id.tv_empty);

        tvTitle.setText(buildTitle());
        tvSort.setText("排序：最新");

        adapter = new ProductAdapter(new ProductAdapter.OnProductActionListener() {
            @Override
            public void onItemClick(Product product) {
                Intent intent = new Intent(ProductListActivity.this, ProductDetailActivity.class);
                intent.putExtra(Const.EXTRA_PRODUCT_ID, product.getId());
                startActivity(intent);
            }

            @Override
            public void onItemLongClick(Product product) {
                if (product.getSellerId() == Prefs.getUserId(ProductListActivity.this)) {
                    showOwnerMenu(product);
                }
            }
        });
        rvList.setLayoutManager(new GridLayoutManager(this, 2));
        rvList.setAdapter(adapter);

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        tvSort.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sortType = (sortType + 1) % 3;
                tvSort.setText("排序：" + sortName());
                loadData();
            }
        });
    }

    private String buildTitle() {
        if (sellerId > 0) {
            return "我的发布";
        }
        if (keyword != null && keyword.length() > 0) {
            return "搜索：" + keyword;
        }
        if (category != null && category.length() > 0) {
            return "分类：" + category;
        }
        return "全部商品";
    }

    private String sortName() {
        if (sortType == ProductDao.SORT_PRICE_ASC) {
            return "价格从低到高";
        }
        if (sortType == ProductDao.SORT_PRICE_DESC) {
            return "价格从高到低";
        }
        return "最新";
    }

    /** 我的发布：长按弹编辑/删除菜单，删除走确认对话框 */
    private void showOwnerMenu(final Product product) {
        final String[] actions = {"编辑商品", "删除商品"};
        new AlertDialog.Builder(this)
                .setTitle(product.getName())
                .setItems(actions, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        if (which == 0) {
                            Intent intent = new Intent(ProductListActivity.this, PublishActivity.class);
                            intent.putExtra(Const.EXTRA_PRODUCT_ID, product.getId());
                            startActivityForResult(intent, Const.REQ_PUBLISH);
                        } else {
                            confirmDelete(product);
                        }
                    }
                })
                .show();
    }

    private void confirmDelete(final Product product) {
        new AlertDialog.Builder(this)
                .setTitle("确认删除")
                .setMessage("删除后该商品及其购物车条目将一并移除，是否继续？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        productDao.delete(product.getId());
                        toast("已删除《" + product.getName() + "》");
                        loadData();
                    }
                })
                .show();
    }

    private void loadData() {
        List<Product> list;
        if (sellerId > 0) {
            list = productDao.queryBySeller(sellerId);
        } else {
            list = productDao.queryOnSale(keyword, category, sortType);
        }
        adapter.setData(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onStart() {
        super.onStart();
        dataChangeReceiver = new DataChangeReceiver(this);
        IntentFilter filter = new IntentFilter(Const.ACTION_PRODUCT_CHANGED);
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
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Const.REQ_PUBLISH && resultCode == RESULT_OK) {
            loadData();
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
