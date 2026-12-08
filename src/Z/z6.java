package Z;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;

/**
 * Background of the mod settings hub. SakeTok draws a static purple gradient with soft waves (the same
 * palette as the launcher icon, see tools/make_icons.py purple_waves) instead of TikTok You's animated pink
 * gradient. The picture is rendered once per size into a half-resolution bitmap and scaled up; a custom
 * accent colour shifts its hue the same way the original did.
 */
public final class z6 extends View {
    /** Accent the palette below is designed for; any other accent hue-shifts it. */
    public static final int BASE = 0xFF8A12FB;
    /** Vertical background stops, top to bottom of the header area. */
    public static final int[] k = {0xFF1E084A, 0xFF3A0E8C, 0xFF5B12C0};
    public static final float[] l = {0.0f, 0.5f, 1.0f};
    /** Waves: base line, tilt, amplitude, wavelength (in widths), phase, fade depth (fractions of the header). */
    public static final float[][] m = {
            {0.45f, 0.25f, 0.06f, 1.4f, 0.4f, 0.35f},
            {0.62f, -0.25f, 0.05f, 1.1f, 2.2f, 0.25f},
            {0.80f, 0.18f, 0.04f, 0.9f, 3.4f, 0.20f},
    };
    public static final int[] n = {0xFF8A12FB, 0xFFB04DFF, 0xFFD96BFF};
    public static final float[] o = {0.45f, 0.40f, 0.30f};
    /** Header height the waves are laid out in, as a fraction of the view width. */
    public static final float HEADER = 0.8f;
    /** Rendering scale of the cached bitmap. */
    public static final int SCALE = 2;
    public final int[] a;
    public final int[] b;
    public final Paint c = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    public final Rect d = new Rect();
    public final Rect e = new Rect();
    public Bitmap f;

    public z6(sf sfVar, int i) {
        super(sfVar);
        setWillNotDraw(false);
        this.a = a(k, i);
        this.b = a(n, i);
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

    /** Renders the header picture: {@code w} wide, {@code h} tall, waves laid out in a header {@code hh} tall. */
    public final Bitmap a(int w, int h, float hh) {
        int[] px = new int[w * h];
        float[][] rgb = new float[this.b.length][];
        for (int j = 0; j < this.b.length; j++) {
            int c = this.b[j];
            rgb[j] = new float[]{(c >> 16) & 255, (c >> 8) & 255, c & 255};
        }
        float[][] edges = new float[m.length][w];
        for (int j = 0; j < m.length; j++) {
            float[] wave = m[j];
            for (int x = 0; x < w; x++) {
                float xx = x / (float) w;
                edges[j][x] = wave[0] + (wave[1] * (xx - 0.5f)) + (wave[2] * (float) Math.sin((6.283185307179586d * xx / wave[3]) + wave[4]));
            }
        }
        float[] base = new float[3];
        for (int y = 0; y < h; y++) {
            float yy = y / hh;
            b(Math.min(1.0f, yy), base);
            for (int x = 0; x < w; x++) {
                float r = base[0];
                float g = base[1];
                float bl = base[2];
                for (int j = 0; j < m.length; j++) {
                    float e = edges[j][x];
                    // signed distance to the wave edge in pixels, for an anti-aliased one pixel edge
                    float dist = (yy - e) * hh;
                    if (dist > -0.5f) {
                        float cover = Math.min(1.0f, dist + 0.5f);
                        float al = cover * o[j] * (1.0f - (Math.min(1.0f, Math.max(0.0f, yy - e) / m[j][5]) * 0.85f));
                        float[] col = rgb[j];
                        r = (r * (1.0f - al)) + (col[0] * al);
                        g = (g * (1.0f - al)) + (col[1] * al);
                        bl = (bl * (1.0f - al)) + (col[2] * al);
                    }
                }
                px[(y * w) + x] = (-16777216) | (Math.round(r) << 16) | (Math.round(g) << 8) | Math.round(bl);
            }
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
    }

    /** Background gradient colour at {@code t} (0 = top, 1 = bottom of the header) into {@code out}. */
    public final void b(float t, float[] out) {
        int i = 0;
        while (i < l.length - 2 && t > l[i + 1]) {
            i++;
        }
        float u = Math.max(0.0f, Math.min(1.0f, (t - l[i]) / (l[i + 1] - l[i])));
        int c0 = this.a[i];
        int c1 = this.a[i + 1];
        for (int s = 0; s < 3; s++) {
            int sh = 16 - (s * 8);
            float v0 = (c0 >> sh) & 255;
            float v1 = (c1 >> sh) & 255;
            out[s] = v0 + ((v1 - v0) * u);
        }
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
        // tall enough for the deepest wave to fade out completely
        int h = (int) Math.min(i2, header * 1.25f);
        try {
            this.f = a(Math.max(1, i / SCALE), Math.max(1, h / SCALE), header / SCALE);
        } catch (Throwable th) {
            g7.a(6, "Header background failed", th);
            this.f = null;
        }
        invalidate();
    }
}
