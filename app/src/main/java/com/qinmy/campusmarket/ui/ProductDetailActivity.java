package com.qinmy.campusmarket.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.CartDao;
import com.qinmy.campusmarket.data.ProductDao;
import com.qinmy.campusmarket.data.UserDao;
import com.qinmy.campusmarket.data.model.Product;
import com.qinmy.campusmarket.data.model.User;
import com.qinmy.campusmarket.util.DateUtils;
import com.qinmy.campusmarket.util.ImageUtils;
import com.qinmy.campusmarket.util.Prefs;

/**
 * 商品详情页：展示商品完整信息；本人发布的商品可编辑/删除；
 * 支持加入购物车、立即购买，并可通过系统通讯录 ACTION_PICK 选取联系人后联系卖家。
 * 文件：ui/ProductDetailActivity.java  类：ProductDetailActivity
 */
public class ProductDetailActivity extends AppCompatActivity {

    private ProductDao productDao;
    private CartDao cartDao;
    private UserDao userDao;
    private Product product;

    private ImageView ivCover;
    private TextView tvName;
    private TextView tvPrice;
    private TextView tvCategory;
    private TextView tvCondition;
    private TextView tvSeller;
    private TextView tvTime;
    private TextView tvDesc;
    private LinearLayout llOwnerOps;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        productDao = new ProductDao(this);
        cartDao = new CartDao(this);
        userDao = new UserDao(this);

        long productId = getIntent().getLongExtra(Const.EXTRA_PRODUCT_ID, -1);
        product = productDao.findById(productId);
        if (product == null) {
            toast("商品不存在或已被删除");
            finish();
            return;
        }

        ivCover = findViewById(R.id.iv_cover);
        tvName = findViewById(R.id.tv_name);
        tvPrice = findViewById(R.id.tv_price);
        tvCategory = findViewById(R.id.tv_category);
        tvCondition = findViewById(R.id.tv_condition);
        tvSeller = findViewById(R.id.tv_seller);
        tvTime = findViewById(R.id.tv_time);
        tvDesc = findViewById(R.id.tv_desc);
        llOwnerOps = findViewById(R.id.ll_owner_ops);

        bindProduct();
        setupClicks();
    }

    private void bindProduct() {
        tvName.setText(product.getName());
        tvPrice.setText(DateUtils.money(product.getPrice()));
        tvCategory.setText("分类：" + product.getCategory());
        tvCondition.setText("成色：" + (product.getConditionLevel() == null ? "未填写" : product.getConditionLevel()));
        String sellerName = product.getSellerName() == null ? "匿名同学" : product.getSellerName();
        tvSeller.setText("卖家：" + sellerName);
        tvTime.setText("发布时间：" + DateUtils.format(product.getCreatedAt()));
        tvDesc.setText(TextUtils.isEmpty(product.getDescription())
                ? "卖家未填写描述" : product.getDescription());
        ImageUtils.load(ivCover, product.getCover(), R.drawable.ic_placeholder);
        llOwnerOps.setVisibility(product.getSellerId() == Prefs.getUserId(this)
                ? View.VISIBLE : View.GONE);
    }

    private void setupClicks() {
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btn_cart).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cartDao.add(Prefs.getUserId(ProductDetailActivity.this), product.getId(), 1);
                toast("已加入购物车");
            }
        });
        findViewById(R.id.btn_buy).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cartDao.add(Prefs.getUserId(ProductDetailActivity.this), product.getId(), 1);
                startActivity(new Intent(ProductDetailActivity.this, CartActivity.class));
            }
        });
        findViewById(R.id.btn_contact).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickContact();
            }
        });
        findViewById(R.id.btn_edit).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ProductDetailActivity.this, PublishActivity.class);
                intent.putExtra(Const.EXTRA_PRODUCT_ID, product.getId());
                startActivityForResult(intent, Const.REQ_PUBLISH);
            }
        });
        findViewById(R.id.btn_delete).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDelete();
            }
        });
    }

    /** 第 6 章：读取系统通讯录需要一个"选联系人"的入口，先申请权限再拉起 ACTION_PICK */
    private void pickContact() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            startPickContact();
        } else {
            requestPermissions(new String[]{Manifest.permission.READ_CONTACTS},
                    Const.REQ_PERM_CONTACTS);
        }
    }

    private void startPickContact() {
        Intent intent = new Intent(Intent.ACTION_PICK,
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
        startActivityForResult(intent, Const.REQ_PICK_CONTACT);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == Const.REQ_PERM_CONTACTS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startPickContact();
            } else {
                toast("未授予通讯录权限，无法选择联系人");
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Const.REQ_PICK_CONTACT && resultCode == RESULT_OK && data != null) {
            showContact(data.getData());
        } else if (requestCode == Const.REQ_PUBLISH && resultCode == RESULT_OK) {
            product = productDao.findById(product.getId());
            if (product != null) {
                bindProduct();
            }
        }
    }

    /** 从 ACTION_PICK 返回的 URI 中读取联系人姓名与号码 */
    private void showContact(Uri uri) {
        if (uri == null) {
            return;
        }
        Cursor cursor = getContentResolver().query(uri,
                new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null);
        String name = "联系人";
        String number = "";
        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    name = cursor.getString(0);
                    number = cursor.getString(1);
                }
            } finally {
                cursor.close();
            }
        }
        User seller = userDao.findById(product.getSellerId());
        String sellerPhone = seller == null || seller.getPhone() == null ? "未留电话" : seller.getPhone();
        final String targetNumber = sellerPhone;
        new AlertDialog.Builder(this)
                .setTitle("联系卖家")
                .setMessage("卖家：" + (product.getSellerName() == null ? "匿名同学" : product.getSellerName())
                        + "\n卖家电话：" + sellerPhone
                        + "\n\n你选择的联系人：" + name + "（" + number + "）")
                .setNegativeButton("关闭", null)
                .setPositiveButton("拨打卖家电话", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        if ("未留电话".equals(targetNumber)) {
                            toast("卖家未留电话");
                            return;
                        }
                        Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + targetNumber));
                        startActivity(dial);
                    }
                })
                .show();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("确认删除")
                .setMessage("删除后不可恢复，是否继续？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        productDao.delete(product.getId());
                        toast("已删除");
                        finish();
                    }
                })
                .show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
