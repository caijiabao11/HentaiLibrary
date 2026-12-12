package com.example.administrator.lztsg.utils;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

import com.bumptech.glide.load.engine.bitmap_recycle.BitmapPool;
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation;
import com.bumptech.glide.load.resource.bitmap.TransformationUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import androidx.annotation.NonNull;

/**
 * 封面处理，顺序是：先去四周扫描白边 → 平摊封面取右半页 → 铺满目标区域。
 *
 * 1. 去白边：扫描图常见上下/左右带一圈接近纯白的留白，直接 centerCrop 会裁不干净，
 *    表现就是封面“没铺满、边缘露白”。这里按行/列亮度判断，最多裁掉单边 14%，
 *    超过就认为不是留白（白底封面），放弃裁剪。
 * 2. 取右半页：按宽高比自动识别两页平摊的封面（宽 >= 高 × 1.15），左半通常是
 *    封底/书脊，只保留右半。
 * 3. 铺满：交给 Glide 的 centerCrop 输出到目标尺寸。
 */
public class RightHalfCoverTransform extends BitmapTransformation {

    /** 带版本号，改了算法就换 key，避免命中旧的磁盘缓存 */
    private static final String ID = "com.example.administrator.lztsg.utils.RightHalfCoverTransform#trim-v2";
    private static final byte[] ID_BYTES = ID.getBytes(StandardCharsets.UTF_8);

    /** 宽高比达到该值就当作两页平摊封面，想更保守可以调大 */
    public static final float SPREAD_RATIO = 1.15f;

    /** 亮度 >= 该值视为扫描留白 */
    private static final int WHITE_LEVEL = 244;

    /** 单边最多裁掉的占比，防止把白底封面整片裁没 */
    private static final float MAX_TRIM_RATIO = 0.14f;

    /** 用于分析亮度的小图宽度，越小越快 */
    private static final int SAMPLE_WIDTH = 160;

    public static boolean isSpread(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled() || bitmap.getHeight() <= 0) {
            return false;
        }
        return (float) bitmap.getWidth() / bitmap.getHeight() >= SPREAD_RATIO;
    }

    @Override
    protected Bitmap transform(@NonNull BitmapPool pool,
                               @NonNull Bitmap toTransform,
                               int outWidth,
                               int outHeight) {
        Bitmap current = toTransform;
        boolean owned = false;

        // 1. 去掉四周扫描白边
        Bitmap trimmed = trimWhiteBorder(current);
        if (trimmed != null) {
            current = trimmed;
            owned = true;
        }

        // 2. 平摊封面只留右半页
        if (isSpread(current)) {
            Bitmap half = cropRightHalf(current);
            if (half != null) {
                if (owned) {
                    current.recycle();
                }
                current = half;
                owned = true;
            }
        }

        // 3. 铺满目标尺寸
        Bitmap result = current;
        if (outWidth > 0 && outHeight > 0) {
            result = TransformationUtils.centerCrop(pool, current, outWidth, outHeight);
        }
        if (owned && result != current && !current.isRecycled()) {
            current.recycle();
        }
        return result;
    }

    /**
     * 去掉四周接近纯白的边。裁剪量超过单边上限或裁完只剩不到一半面积时放弃。
     *
     * @return 新的图片；不需要处理时返回 null
     */
    private Bitmap trimWhiteBorder(Bitmap src) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (w < 60 || h < 60) {
            return null;
        }

        int sw = SAMPLE_WIDTH;
        int sh = Math.max(20, Math.round(h * (sw / (float) w)));
        int[] px = new int[sw * sh];
        try {
            Bitmap small = Bitmap.createScaledBitmap(src, sw, sh, false);
            small.getPixels(px, 0, sw, 0, 0, sw, sh);
            if (small != src) {
                small.recycle();
            }
        } catch (Throwable t) {
            // 硬件位图等无法读像素，直接跳过
            return null;
        }

        int limitX = Math.max(1, (int) (sw * MAX_TRIM_RATIO));
        int limitY = Math.max(1, (int) (sh * MAX_TRIM_RATIO));

        int top = 0;
        while (top < limitY && rowBrightness(px, sw, top) >= WHITE_LEVEL) {
            top++;
        }
        int bottom = sh - 1;
        while (bottom > sh - 1 - limitY && rowBrightness(px, sw, bottom) >= WHITE_LEVEL) {
            bottom--;
        }
        int left = 0;
        while (left < limitX && columnBrightness(px, sw, sh, left) >= WHITE_LEVEL) {
            left++;
        }
        int right = sw - 1;
        while (right > sw - 1 - limitX && columnBrightness(px, sw, sh, right) >= WHITE_LEVEL) {
            right--;
        }

        boolean nothingTrimmed = top == 0 && left == 0 && bottom == sh - 1 && right == sw - 1;
        if (nothingTrimmed) {
            return null;
        }
        // 裁得太狠，说明这不是留白而是白底封面
        if (bottom - top < sh / 2 || right - left < sw / 2) {
            return null;
        }

        float sx = w / (float) sw;
        float sy = h / (float) sh;
        int x = Math.max(0, Math.min(w - 1, Math.round(left * sx)));
        int y = Math.max(0, Math.min(h - 1, Math.round(top * sy)));
        int cw = Math.round((right - left + 1) * sx);
        int ch = Math.round((bottom - top + 1) * sy);
        if (x + cw > w) {
            cw = w - x;
        }
        if (y + ch > h) {
            ch = h - y;
        }
        if (cw < 40 || ch < 40 || (cw >= w && ch >= h)) {
            return null;
        }

        try {
            // 画到新图上，和源图彻底脱钩，后面回收源图也安全
            Bitmap out = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(out);
            canvas.drawBitmap(src, -x, -y, new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG));
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 取右半页，左半页直接跳过，不参与后续缩放 */
    private Bitmap cropRightHalf(Bitmap source) {
        int width = source.getWidth();
        int height = source.getHeight();
        int left = width / 2;
        int halfWidth = width - left;
        if (halfWidth <= 0) {
            return null;
        }
        try {
            Bitmap target = Bitmap.createBitmap(halfWidth, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(target);
            canvas.drawBitmap(source, -left, 0,
                    new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG));
            return target;
        } catch (Throwable t) {
            return null;
        }
    }

    private static int rowBrightness(int[] px, int width, int row) {
        int sum = 0;
        int offset = row * width;
        for (int i = 0; i < width; i++) {
            sum += brightness(px[offset + i]);
        }
        return sum / width;
    }

    private static int columnBrightness(int[] px, int width, int height, int col) {
        int sum = 0;
        for (int i = 0; i < height; i++) {
            sum += brightness(px[i * width + col]);
        }
        return sum / height;
    }

    private static int brightness(int color) {
        if (((color >>> 24) & 0xFF) < 200) {
            // 透明当作白，避免误判成内容
            return 255;
        }
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        return (r * 299 + g * 587 + b * 114) / 1000;
    }

    @Override
    public void updateDiskCacheKey(@NonNull MessageDigest messageDigest) {
        messageDigest.update(ID_BYTES);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RightHalfCoverTransform;
    }

    @Override
    public int hashCode() {
        return ID.hashCode();
    }
}