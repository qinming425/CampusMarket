package com.qinmy.campusmarket.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.ProductDao;
import com.qinmy.campusmarket.data.model.Product;
import com.qinmy.campusmarket.util.ImageUtils;
import com.qinmy.campusmarket.util.Prefs;

/**
 * 发布 / 编辑商品页：新增走 insert，编辑走 update；封面图压缩后保存到应用私有目录。
 * 保存成功后 setResult(RESULT_OK) 回传商品 id，由调用页刷新列表。
 * 文件：ui/PublishActivity.java  类：PublishActivity
 */
public class PublishActivity extends AppCompatActivity {

    private EditText etName;
    private EditText etPrice;
    private EditText etDesc;
    private Spinner spCategory;
    private Spinner spCondition;
    private ImageView ivCover;
    private TextView tvTitle;

    private ProductDao productDao;
    private long editId = -1;
    private String coverPath = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_publish);

        productDao = new ProductDao(this);
        etName = findViewById(R.id.et_name);
        etPrice = findViewById(R.id.et_price);
        etDesc = findViewById(R.id.et_desc);
        spCategory = findViewById(R.id.sp_category);
        spCondition = findViewById(R.id.sp_condition);
        ivCover = findViewById(R.id.iv_cover);
        tvTitle = findViewById(R.id.tv_title);

        spCategory.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, Const.CATEGORIES));
        spCondition.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, Const.CONDITIONS));
        ((ArrayAdapter<?>) spCategory.getAdapter()).setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        ((ArrayAdapter<?>) spCondition.getAdapter()).setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        editId = getIntent().getLongExtra(Const.EXTRA_PRODUCT_ID, -1);
        if (editId > 0) {
            tvTitle.setText("编辑商品");
            loadProduct();
        }

        ivCover.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("image/*");
                startActivityForResult(intent, Const.REQ_PICK_IMAGE);
            }
        });
        findViewById(R.id.btn_save).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void loadProduct() {
        Product product = productDao.findById(editId);
        if (product == null) {
            toast("商品不存在");
            finish();
            return;
        }
        etName.setText(product.getName());
        etPrice.setText(String.valueOf(product.getPrice()));
        etDesc.setText(product.getDescription());
        coverPath = product.getCover() == null ? "" : product.getCover();
        ImageUtils.load(ivCover, coverPath, R.drawable.ic_placeholder);
        for (int i = 0; i < Const.CATEGORIES.length; i++) {
            if (Const.CATEGORIES[i].equals(product.getCategory())) {
                spCategory.setSelection(i);
                break;
            }
        }
        for (int i = 0; i < Const.CONDITIONS.length; i++) {
            if (Const.CONDITIONS[i].equals(product.getConditionLevel())) {
                spCondition.setSelection(i);
                break;
            }
        }
    }

    /** 校验：名称必填、价格必须为大于 0 的数字、描述限制长度 */
    private void save() {
        String name = etName.getText().toString().trim();
        String priceText = etPrice.getText().toString().trim();
        String desc = etDesc.getText().toString().trim();
        if (TextUtils.isEmpty(name)) {
            toast("请填写商品名称");
            return;
        }
        if (TextUtils.isEmpty(priceText)) {
            toast("请填写价格");
            return;
        }
        double price;
        try {
            price = Double.parseDouble(priceText);
        } catch (NumberFormatException e) {
            toast("价格必须是数字");
            return;
        }
        if (price <= 0 || price > 100000) {
            toast("价格需在 0.01 ~ 100000 之间");
            return;
        }
        if (desc.length() > 200) {
            toast("描述不超过 200 字");
            return;
        }

        Product product = new Product();
        product.setName(name);
        product.setPrice(price);
        product.setCategory(spCategory.getSelectedItem().toString());
        product.setConditionLevel(spCondition.getSelectedItem().toString());
        product.setDescription(desc);
        product.setCover(coverPath);
        product.setSellerId(Prefs.getUserId(this));

        long resultId;
        if (editId > 0) {
            product.setId(editId);
            productDao.update(product);
            resultId = editId;
            toast("修改已保存");
        } else {
            resultId = productDao.insert(product);
            toast(resultId > 0 ? "发布成功" : "发布失败");
            if (resultId <= 0) {
                return;
            }
        }
        Intent data = new Intent();
        data.putExtra(Const.EXTRA_PRODUCT_ID, resultId);
        setResult(RESULT_OK, data);
        finish();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Const.REQ_PICK_IMAGE && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri == null) {
                return;
            }
            try {
                coverPath = ImageUtils.saveCompressed(this, uri, 720);
                ImageUtils.load(ivCover, coverPath, R.drawable.ic_placeholder);
                toast("封面已保存并压缩");
            } catch (Exception e) {
                toast("图片处理失败：" + e.getMessage());
            }
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
