package com.qinmy.campusmarket.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * 网络工具：用 HttpURLConnection 访问 HTTP 接口、解析 JSON 得到公告列表；
 * 断网或解析失败时回退到 assets/notice.json，保证界面始终有内容。
 * 文件：util/HttpUtil.java  类：HttpUtil
 */
public final class HttpUtil {

    /** 公开的 JSON 测试接口，返回数组，元素含 title 字段 */
    private static final String NOTICE_URL = "https://jsonplaceholder.typicode.com/posts?_limit=5";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private HttpUtil() {
    }

    public interface NoticeCallback {
        void onResult(List<String> notices, String tip);
    }

    /** 后台线程取数据，主线程回调，避免 NetworkOnMainThreadException */
    public static void loadNotices(final Context context, final NoticeCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<String> notices;
                String tip;
                try {
                    notices = parseNotices(get(NOTICE_URL));
                    tip = "数据来源：网络接口（JSON）";
                } catch (Exception e) {
                    notices = readFromAssets(context);
                    tip = "网络不可用，已回退本地数据：" + e.getClass().getSimpleName();
                }
                final List<String> result = notices;
                final String finalTip = tip;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        callback.onResult(result, finalTip);
                    }
                });
            }
        }).start();
    }

    /** 最基础的 HTTP GET，返回响应正文 */
    public static String get(String urlString) throws IOException {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(urlString).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setRequestProperty("Accept", "application/json");
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP 状态码异常：" + connection.getResponseCode());
            }
            InputStream input = connection.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"));
            StringBuilder builder = new StringBuilder();
            String line;
            try {
                while ((line = reader.readLine()) != null) {
                    builder.append(line);
                }
            } finally {
                reader.close();
            }
            return builder.toString();
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /** 解析公告 JSON 数组，取前 5 条 title 字段 */
    public static List<String> parseNotices(String json) throws Exception {
        List<String> list = new ArrayList<>();
        JSONArray array = new JSONArray(json);
        for (int i = 0; i < array.length() && i < 5; i++) {
            JSONObject object = array.optJSONObject(i);
            if (object != null) {
                String title = object.optString("title");
                if (title != null && title.length() > 0) {
                    list.add(title);
                }
            }
        }
        return list;
    }

    private static List<String> readFromAssets(Context context) {
        List<String> list = new ArrayList<>();
        InputStream input = null;
        try {
            input = context.getAssets().open("notice.json");
            BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"));
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
            reader.close();
            list = parseNotices(builder.toString());
        } catch (Exception e) {
            list.add("校园集市公告：线下交易请在校内公共区域完成。");
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (IOException ignored) {
                }
            }
        }
        return list;
    }
}
