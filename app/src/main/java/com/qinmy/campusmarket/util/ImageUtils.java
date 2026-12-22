package com.qinmy.campusmarket.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 图片工具：发布商品时把相册图片压缩后写入应用私有目录（第 5 章 File 存储），
 * 列表展示时按目标尺寸采样解码，避免大图 OOM。
 * 文件：util/ImageUtils.java  类：ImageUtils
 */
public final class ImageUtils {

    private static final ExecutorService POOL = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ImageUtils() {
    }

    /** 把相册选中的图片压缩保存到 files/product_img/，返回绝对路径（存库字段 cover） */
    public static String saveCompressed(Context context, Uri source, int maxEdge) throws IOException {
        InputStream input = context.getContentResolver().openInputStream(source);
        if (input == null) {
            throw new IOException("无法读取所选图片");
        }
        byte[] raw = readAll(input);
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(raw, 0, raw.length, bounds);
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = calcSampleSize(bounds.outWidth, bounds.outHeight, maxEdge);
        Bitmap bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.length, opts);
        if (bitmap == null) {
            throw new IOException("图片解码失败");
        }
        Bitmap scaled = scaleDown(bitmap, maxEdge);
        File dir = new File(context.getFilesDir(), "product_img");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("创建图片目录失败");
        }
        File target = new File(dir, "p_" + System.currentTimeMillis() + ".jpg");
        FileOutputStream output = new FileOutputStream(target);
        try {
            scaled.compress(Bitmap.CompressFormat.JPEG, 80, output);
            output.flush();
        } finally {
            output.close();
            if (scaled != bitmap) {
                bitmap.recycle();
            }
            scaled.recycle();
        }
        return target.getAbsolutePath();
    }

    /** 异步加载本地图片，path 为空时显示占位图 */
    public static void load(final ImageView imageView, final String path, final int placeholderRes) {
        if (path == null || path.length() == 0 || !new File(path).exists()) {
            imageView.setImageResource(placeholderRes);
            return;
        }
        imageView.setTag(path);
        imageView.setImageResource(placeholderRes);
        POOL.execute(new Runnable() {
            @Override
            public void run() {
                final Bitmap bitmap = decodeSampled(path, 480);
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (path.equals(imageView.getTag()) && bitmap != null) {
                            imageView.setImageBitmap(bitmap);
                        }
                    }
                });
            }
        });
    }

    private static Bitmap decodeSampled(String path, int maxEdge) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = calcSampleSize(options.outWidth, options.outHeight, maxEdge);
        return BitmapFactory.decodeFile(path, opts);
    }

    private static int calcSampleSize(int width, int height, int maxEdge) {
        int sample = 1;
        while (width / sample > maxEdge || height / sample > maxEdge) {
            sample *= 2;
        }
        return sample;
    }

    private static Bitmap scaleDown(Bitmap bitmap, int maxEdge) {
        int max = Math.max(bitmap.getWidth(), bitmap.getHeight());
        if (max <= maxEdge) {
            return bitmap;
        }
        float ratio = maxEdge / (float) max;
        return Bitmap.createScaledBitmap(bitmap,
                (int) (bitmap.getWidth() * ratio), (int) (bitmap.getHeight() * ratio), true);
    }

    private static byte[] readAll(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int len;
        try {
            while ((len = input.read(buffer)) != -1) {
                output.write(buffer, 0, len);
            }
        } finally {
            input.close();
        }
        return output.toByteArray();
    }
}
