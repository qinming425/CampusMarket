package com.qinmy.campusmarket.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.qinmy.campusmarket.R;
import com.qinmy.campusmarket.common.Const;
import com.qinmy.campusmarket.data.UserDao;
import com.qinmy.campusmarket.data.model.User;
import com.qinmy.campusmarket.util.Prefs;

/**
 * 登录页：校验账号密码、保存登录态与"记住账号"，注册页通过 Intent 回传新账号。
 * 文件：ui/LoginActivity.java  类：LoginActivity
 */
public class LoginActivity extends AppCompatActivity {

    private EditText etAccount;
    private EditText etPassword;
    private CheckBox cbRemember;
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        userDao = new UserDao(this);

        etAccount = findViewById(R.id.et_account);
        etPassword = findViewById(R.id.et_password);
        cbRemember = findViewById(R.id.cb_remember);
        TextView btnLogin = findViewById(R.id.btn_login);
        TextView tvToRegister = findViewById(R.id.tv_to_register);

        // "记住账号"开关：从 SharedPreferences 回填，体现设置持久化
        if (Prefs.isRemember(this)) {
            cbRemember.setChecked(true);
            etAccount.setText(Prefs.getRememberAccount(this));
            etAccount.setSelection(etAccount.getText().length());
        }

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doLogin();
            }
        });

        tvToRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
                startActivityForResult(intent, Const.REQ_REGISTER);
            }
        });
    }

    private void doLogin() {
        String account = etAccount.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        if (TextUtils.isEmpty(account)) {
            toast("请输入账号");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            toast("请输入密码");
            return;
        }
        User user = userDao.login(account, password);
        if (user == null) {
            toast("账号或密码错误");
            return;
        }
        Prefs.saveLogin(this, user.getId(), user.getAccount(), user.getNickname());
        Prefs.setRemember(this, cbRemember.isChecked(), account);
        toast("欢迎回来，" + user.getNickname());
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Const.REQ_REGISTER && resultCode == RESULT_OK && data != null) {
            // 注册成功后回填账号，用户只需再输入密码
            String account = data.getStringExtra(Const.EXTRA_ACCOUNT);
            if (!TextUtils.isEmpty(account)) {
                etAccount.setText(account);
                etAccount.setSelection(account.length());
                etPassword.requestFocus();
            }
            toast("注册成功，请登录");
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
