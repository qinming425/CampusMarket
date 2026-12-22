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
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.CartDao;
import com.qinmy.campusmarket.data.OrderDao;
import com.qinmy.campusmarket.data.UserDao;
import com.qinmy.campusmarket.data.model.CartItem;
import com.qinmy.campusmarket.data.model.User;
import com.qinmy.campusmarket.util.DateUtils;
import com.qinmy.campusmarket.util.Prefs;

import java.util.ArrayList;
import java.util.List;

/**
 * 结算页：填写收货信息、可从系统通讯录选择联系人，提交后生成订单与明细快照。
 * 文件：ui/CheckoutActivity.java  类：CheckoutActivity
 */
public class CheckoutActivity extends AppCompatActivity {

    private EditText etReceiver;
    private EditText etPhone;
    private EditText etAddress;
    private TextView tvItems;
    private TextView tvTotal;

    private final List<CartItem> selected = new ArrayList<>();
    private OrderDao orderDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        orderDao = new OrderDao(this);
        etReceiver = findViewById(R.id.et_receiver);
        etPhone = findViewById(R.id.et_phone);
        etAddress = findViewById(R.id.et_address);
        tvItems = findViewById(R.id.tv_items);
        tvTotal = findViewById(R.id.tv_total);

        long[] cartIds = getIntent().getLongArrayExtra(Const.EXTRA_CART_IDS);
        loadSelected(cartIds);
        prefillReceiver();

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btn_pick_contact).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickContact();
            }
        });
        findViewById(R.id.btn_submit).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submit();
            }
        });
    }

    /**
     * 默认用当前登录用户的昵称与手机号填充收货信息，默认地址为校内自提点，
     * 用户可以直接修改或用通讯录里的联系人覆盖。
     */
    private void prefillReceiver() {
        User user = new UserDao(this).findById(Prefs.getUserId(this));
        if (user != null) {
            etReceiver.setText(user.getNickname());
            etPhone.setText(user.getPhone() == null ? "" : user.getPhone());
        }
        etAddress.setText("校内自提点（图书馆北门）");
    }

    private void loadSelected(long[] cartIds) {
        List<CartItem> all = new CartDao(this).list(Prefs.getUserId(this));
        if (cartIds != null) {
            for (long id : cartIds) {
                for (CartItem item : all) {
                    if (item.getId() == id) {
                        selected.add(item);
                        break;
                    }
                }
            }
        }
        StringBuilder builder = new StringBuilder();
        double total = 0;
        for (CartItem item : selected) {
            builder.append(item.getProductName()).append(" ×").append(item.getQuantity())
                    .append("  ").append(DateUtils.money(item.getSubtotal())).append("\n");
            total += item.getSubtotal();
        }
        tvItems.setText(builder.length() == 0 ? "购物车为空，请返回重新选择" : builder.toString());
        tvTotal.setText("合计：" + DateUtils.money(total));
    }

    /** 系统通讯录 ACTION_PICK，选中后把姓名、手机号回填到收货信息（第 4 章结果回传） */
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
                toast("未授予通讯录权限，可手动填写收货人");
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Const.REQ_PICK_CONTACT && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri == null) {
                return;
            }
            Cursor cursor = getContentResolver().query(uri,
                    new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null);
            if (cursor != null) {
                try {
                    if (cursor.moveToFirst()) {
                        etReceiver.setText(cursor.getString(0));
                        etPhone.setText(cursor.getString(1).replace(" ", "").replace("-", ""));
                        toast("已填入通讯录联系人");
                    }
                } finally {
                    cursor.close();
                }
            }
        }
    }

    private void submit() {
        String receiver = etReceiver.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String address = etAddress.getText().toString().trim();

        if (selected.isEmpty()) {
            toast("没有可结算的商品");
            return;
        }
        if (TextUtils.isEmpty(receiver)) {
            toast("请填写收货人");
            return;
        }
        if (!phone.matches("1\\d{10}")) {
            toast("请填写 11 位手机号");
            return;
        }
        if (TextUtils.isEmpty(address)) {
            toast("请填写收货地址（如宿舍楼栋）");
            return;
        }
        String orderNo = orderDao.createOrder(Prefs.getUserId(this), receiver, phone, address, selected);
        if (orderNo == null) {
            toast("下单失败，请稍后重试");
            return;
        }
        toast("下单成功：" + orderNo);
        Intent intent = new Intent(this, OrderListActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
        finish();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
