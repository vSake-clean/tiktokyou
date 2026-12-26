package Z;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.view.View;

/**
 * Background of the mod settings hub: three soft glows (violet, pink, magenta, the colours of the app icon) on a
 * dark base. Drawn once per size into a half-resolution bitmap and scaled up; a custom accent colour shifts the
 * hue the same way TikTok You's header did.
 */
public final class z6 extends View {
    /** Accent the palette below is designed for; any other accent hue-shifts it. */
    public static final int BASE = 0xFF8A12FB;
    /** The base colour, then one colour per glow. */
    public static final int[] k = {0xFF12072B, 0xFF6A24FF, 0xFFFF4C86, 0xFFC020F0};
    /** Glows: centre x, centre y, radius x, radius y (x in widths, y in header heights), opacity. */
    public static final float[][] m = {
            {0.10f, 0.16f, 0.80f, 0.72f, 0.95f},
            {1.00f, 0.58f, 0.66f, 0.62f, 0.75f},
            {0.48f, 0.84f, 0.74f, 0.56f, 0.80f},
    };
    /** Fall-off of a glow, close to a Gaussian: a linear one shows a bright cone in the middle. */
    public static final float[] l = {0.0f, 0.25f, 0.5f, 0.75f, 1.0f};
    public static final float[] o = {1.0f, 0.80f, 0.40f, 0.11f, 0.0f};
    /** Header height the glows are laid out in, as a fraction of the view width. */
    public static final float HEADER = 0.8f;
    /** Rendering scale of the cached bitmap. */
    public static final int SCALE = 2;
    public final int[] a;
    public final Paint c = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    public final Rect d = new Rect();
    public final Rect e = new Rect();
    public Bitmap f;

    public z6(sf sfVar, int i) {
        super(sfVar);
        setWillNotDraw(false);
        this.a = a(k, i);
    }

    /** Shifts the hue of every colour by the difference between {@code i} and {@link #BASE}. */
    public static int[] a(int[] iArr, int i) {
        float f;
        if ((i | (-16777216)) == BASE) {
            return iArr;
        }
        float[] a = a(BASE);
        float[] a2 = a(i);
        int[] iArr2 = new int[iArr.length];
        for (int i2 = 0; i2 < iArr.length; i2++) {
            float[] a3 = a(iArr[i2]);
            float f3 = (((a2[0] + a3[0]) - a[0]) + 360.0f) % 360.0f;
            float f4 = a[1];
            if (f4 > 0.0f) {
                f = Math.max(0.0f, Math.min(1.0f, (a2[1] * a3[1]) / f4));
            } else {
                f = a2[1];
            }
            float max = Math.max(0.04f, Math.min(0.97f, (a2[2] + a3[2]) - a[2]));
            int i3 = iArr[i2] & (-16777216);
            float abs = (1.0f - Math.abs((max * 2.0f) - 1.0f)) * f;
            float abs2 = (1.0f - Math.abs(((f3 / 60.0f) % 2.0f) - 1.0f)) * abs;
            float f5 = max - (abs / 2.0f);
            float f6;
            float f7;
            float f8;
            if (f3 < 60.0f) {
                f6 = abs;
                f7 = abs2;
                f8 = 0.0f;
            } else if (f3 < 120.0f) {
                f6 = abs2;
                f7 = abs;
                f8 = 0.0f;
            } else if (f3 < 180.0f) {
                f6 = 0.0f;
                f7 = abs;
                f8 = abs2;
            } else if (f3 < 240.0f) {
                f6 = 0.0f;
                f7 = abs2;
                f8 = abs;
            } else if (f3 < 300.0f) {
                f6 = abs2;
                f7 = 0.0f;
                f8 = abs;
            } else {
                f6 = abs;
                f7 = 0.0f;
                f8 = abs2;
            }
            iArr2[i2] = (Math.round((f6 + f5) * 255.0f) << 16) | (Math.round((f7 + f5) * 255.0f) << 8) | Math.round((f8 + f5) * 255.0f) | i3;
        }
        return iArr2;
    }

    /** RGB to {hue, saturation, lightness}. */
    public static float[] a(int i) {
        float f = ((i >> 16) & 255) / 255.0f;
        float f2 = ((i >> 8) & 255) / 255.0f;
        float f3 = (i & 255) / 255.0f;
        float max = Math.max(f, Math.max(f2, f3));
        float min = Math.min(f, Math.min(f2, f3));
        float f4 = max - min;
        float f5 = (min + max) / 2.0f;
        if (f4 == 0.0f) {
            return new float[]{0.0f, 0.0f, f5};
        }
        float abs = f4 / (1.0f - Math.abs((f5 * 2.0f) - 1.0f));
        float f6 = (max == f ? ((f2 - f3) / f4) % 6.0f : max == f2 ? ((f3 - f) / f4) + 2.0f : ((f - f2) / f4) + 4.0f) * 60.0f;
        if (f6 < 0.0f) {
            f6 += 360.0f;
        }
        return new float[]{f6, abs, f5};
    }

    /** Renders the header picture: {@code w} wide, {@code h} tall, glows laid out in a header {@code hh} tall. */
    public final Bitmap a(int w, int h, float hh) {
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(this.a[0]);
        Paint paint = new Paint(Paint.DITHER_FLAG);
        for (int j = 0; j < m.length; j++) {
            float[] glow = m[j];
            int[] colors = new int[o.length];
            for (int s = 0; s < colors.length; s++) {
                colors[s] = (Math.round(255.0f * glow[4] * o[s]) << 24) | (this.a[j + 1] & 0xFFFFFF);
            }
            RadialGradient shader = new RadialGradient(0.0f, 0.0f, 1.0f, colors, l, Shader.TileMode.CLAMP);
            Matrix matrix = new Matrix();
            matrix.setScale(glow[2] * w, glow[3] * hh);
            matrix.postTranslate(glow[0] * w, glow[1] * hh);
            shader.setLocalMatrix(matrix);
            paint.setShader(shader);
            canvas.drawRect(0.0f, 0.0f, w, h, paint);
        }
        return bitmap;
    }

    @Override
    public final void onDraw(Canvas canvas) {
        Bitmap bitmap = this.f;
        int width = getWidth();
        int height = getHeight();
        if (bitmap == null || width <= 0 || height <= 0) {
            return;
        }
        int bw = bitmap.getWidth();
        int bh = bitmap.getHeight();
        int top = Math.min(height, bh * SCALE);
        this.d.set(0, 0, bw, bh);
        this.e.set(0, 0, width, top);
        canvas.drawBitmap(bitmap, this.d, this.e, this.c);
        if (top < height) {
            // below the picture every column keeps its last colour
            this.d.set(0, bh - 1, bw, bh);
            this.e.set(0, top, width, height);
            canvas.drawBitmap(bitmap, this.d, this.e, this.c);
        }
    }

    @Override
    public final void onSizeChanged(int i, int i2, int i3, int i4) {
        super.onSizeChanged(i, i2, i3, i4);
        if (i <= 0 || i2 <= 0) {
            return;
        }
        float header = i * HEADER;
        // tall enough for the lowest glow to fade out below the cards
        int h = (int) Math.min(i2, header * 1.4f);
        try {
            this.f = a(Math.max(1, i / SCALE), Math.max(1, h / SCALE), header / SCALE);
        } catch (Throwable th) {
            g7.a(6, "Header background failed", th);
            this.f = null;
        }
        invalidate();
    }
}
