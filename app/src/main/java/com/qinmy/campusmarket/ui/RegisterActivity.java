package com.qinmy.campusmarket.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.UserDao;

/**
 * 注册页：校验账号长度、两次密码一致、手机号格式，注册成功后通过 setResult 回传账号。
 * 文件：ui/RegisterActivity.java  类：RegisterActivity
 */
public class RegisterActivity extends AppCompatActivity {

    private EditText etAccount;
    private EditText etNickname;
    private EditText etPhone;
    private EditText etPassword;
    private EditText etConfirm;
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        userDao = new UserDao(this);

        etAccount = findViewById(R.id.et_account);
        etNickname = findViewById(R.id.et_nickname);
        etPhone = findViewById(R.id.et_phone);
        etPassword = findViewById(R.id.et_password);
        etConfirm = findViewById(R.id.et_confirm);
        TextView btnRegister = findViewById(R.id.btn_register);
        TextView tvBackLogin = findViewById(R.id.tv_back_login);

        btnRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doRegister();
            }
        });
        tvBackLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void doRegister() {
        String account = etAccount.getText().toString().trim();
        String nickname = etNickname.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirm = etConfirm.getText().toString().trim();

        if (account.length() < 3) {
            toast("账号至少 3 位");
            return;
        }
        if (TextUtils.isEmpty(nickname)) {
            toast("请填写昵称");
            return;
        }
        if (!phone.matches("1\\d{10}")) {
            toast("手机号格式不正确");
            return;
        }
        if (password.length() < 6) {
            toast("密码至少 6 位");
            return;
        }
        if (!password.equals(confirm)) {
            toast("两次输入的密码不一致");
            return;
        }
        long id = userDao.register(account, password, nickname, phone);
        if (id < 0) {
            toast("该账号已被注册，请更换");
            return;
        }
        Intent data = new Intent();
        data.putExtra(Const.EXTRA_ACCOUNT, account);
        setResult(RESULT_OK, data);
        finish();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
