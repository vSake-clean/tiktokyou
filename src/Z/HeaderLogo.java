package Z;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import java.lang.ref.WeakReference;

/**
 * SakeTok: the logo in the mod settings header. By default it is the app icon as a rounded tile; Appearance can
 * switch to the mark alone, the neon mark, or the older note (with a thin outline, or in a white circle).
 *
 * Assets (tools/make_icons.py), in mod_icons/: ic_hub_tile, ic_hub_mark, ic_hub_neon, ic_hub_logo_note (the note
 * alone), ic_hub_logo_bg (white disc) and ic_hub_logo_fg (smaller note).
 */
public final class HeaderLogo {
    public static final int TILE = 0;
    public static final int MARK = 1;
    public static final int NEON = 2;
    public static final int NOTE = 3;
    public static final int CIRCLE = 4;
    public static final String[] LABEL_KEYS = {
            "header_logo_tile", "header_logo_mark", "header_logo_neon", "header_logo_note", "header_logo_circle"};
    /** Outline of the older note, as a fraction of the bitmap size. */
    public static final float OUTLINE = 0.021f;

    /** The header ImageView currently on screen, refreshed when the style changes. */
    public static WeakReference<ImageView> current = new WeakReference<>(null);

    private HeaderLogo() {
    }

    public static int style() {
        int s = y5.a().headerLogoStyle;
        return (s < 0 || s >= LABEL_KEYS.length) ? TILE : s;
    }

    public static Bitmap render(Context context, int style) {
        switch (style) {
            case MARK:
                return hi.a(context, "ic_hub_mark");
            case NEON:
                return hi.a(context, "ic_hub_neon");
            case NOTE:
                return outlined(hi.a(context, "ic_hub_logo_note"));
            case CIRCLE:
                Bitmap bg = hi.a(context, "ic_hub_logo_bg");
                Bitmap fg = hi.a(context, "ic_hub_logo_fg");
                if (bg == null || fg == null) {
                    return bg != null ? bg : fg;
                }
                Bitmap out = bg.copy(Bitmap.Config.ARGB_8888, true);
                new Canvas(out).drawBitmap(fg, null, new Rect(0, 0, out.getWidth(), out.getHeight()), new Paint(Paint.FILTER_BITMAP_FLAG));
                return out;
            default:
                return hi.a(context, "ic_hub_tile");
        }
    }

    static Bitmap outlined(Bitmap note) {
        if (note == null) {
            return null;
        }
        float width = OUTLINE * note.getWidth();
        Bitmap out = Bitmap.createBitmap(note.getWidth(), note.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Bitmap alpha = note.extractAlpha();
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        paint.setColor(-1);
        // round dilation: the silhouette stamped around a circle of radius `width`
        int steps = Math.max(16, Math.round(width * 3.0f));
        for (int k = 0; k < steps; k++) {
            double ang = 2.0d * Math.PI * k / steps;
            canvas.drawBitmap(alpha, (float) (width * Math.cos(ang)), (float) (width * Math.sin(ang)), paint);
        }
        alpha.recycle();
        canvas.drawBitmap(note, 0.0f, 0.0f, null);
        return out;
    }

    /** Sets the header image and remembers the view so a style change applies at once. */
    public static void bind(ImageView view) {
        current = new WeakReference<>(view);
        view.setImageBitmap(render(view.getContext(), style()));
    }

    public static void set(int style) {
        ac.a().getClass();
        ac.e().setHeaderLogoStyle(style);
        ImageView view = current.get();
        if (view != null) {
            view.setImageBitmap(render(view.getContext(), style));
        }
    }

    /** Appearance card: one radio row per style, with a small preview of it. */
    public static LinearLayout card(Context context, hi hiVar) {
        LinearLayout card = hiVar.c();
        RadioGroup group = new RadioGroup(context);
        group.setOrientation(1);
        int size = hi.a(context, 24.0f);
        for (int i = 0; i < LABEL_KEYS.length; i++) {
            RadioButton button = hiVar.a(i, k7.a(LABEL_KEYS[i]), (String) null);
            button.setMinHeight(hi.a(context, 52.0f));
            button.setPadding(hi.a(context, 20.0f), 0, hi.a(context, 20.0f), 0);
            Bitmap preview = render(context, i);
            if (preview != null && (i == MARK || i == NEON)) {
                preview = plate(preview);
            }
            if (preview != null) {
                BitmapDrawable icon = new BitmapDrawable(context.getResources(), preview);
                icon.setBounds(0, 0, size, size);
                button.setCompoundDrawables(icon, null, button.getCompoundDrawables()[2], null);
            }
            group.addView(button);
        }
        group.check(style());
        group.setOnCheckedChangeListener((radioGroup, id) -> set(id));
        card.addView(group);
        return card;
    }

    /** The mark on a dark rounded plate, so the white shape shows on a light settings card too. */
    static Bitmap plate(Bitmap mark) {
        int size = mark.getWidth();
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        paint.setColor(0xFF1E0E3F);
        canvas.drawRoundRect(0.0f, 0.0f, size, size, size * 0.28f, size * 0.28f, paint);
        int pad = size / 8;
        canvas.drawBitmap(mark, null, new Rect(pad, pad, size - pad, size - pad), paint);
        return out;
    }
}
