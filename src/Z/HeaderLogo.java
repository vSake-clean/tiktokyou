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
 * SakeTok: the logo in the mod settings header. By default the note is drawn on its own with a thin white
 * outline; Appearance can switch to a thicker or dark outline, no outline, or the white circle.
 *
 * Assets (tools/make_icons.py): mod_icons/ic_hub_logo_note.png is the note alone (80% of the canvas), the
 * circle style uses ic_hub_logo_bg (white disc) and ic_hub_logo_fg (smaller note).
 */
public final class HeaderLogo {
    public static final int WHITE_THIN = 0;
    public static final int WHITE_MEDIUM = 1;
    public static final int DARK_THIN = 2;
    public static final int NONE = 3;
    public static final int CIRCLE = 4;
    public static final String[] LABEL_KEYS = {
            "header_logo_white_thin", "header_logo_white_medium", "header_logo_dark_thin", "header_logo_none",
            "header_logo_circle"};
    /** Outline width as a fraction of the bitmap size, per style. */
    public static final float[] WIDTH = {0.021f, 0.036f, 0.021f, 0.0f, 0.0f};
    public static final int[] COLOR = {-1, -1, 0xFF140F1F, 0, 0};

    /** The header ImageView currently on screen, refreshed when the style changes. */
    public static WeakReference<ImageView> current = new WeakReference<>(null);

    private HeaderLogo() {
    }

    public static int style() {
        int s = y5.a().headerLogoStyle;
        return (s < 0 || s >= LABEL_KEYS.length) ? WHITE_THIN : s;
    }

    public static Bitmap render(Context context, int style) {
        if (style == CIRCLE) {
            Bitmap bg = hi.a(context, "ic_hub_logo_bg");
            Bitmap fg = hi.a(context, "ic_hub_logo_fg");
            if (bg == null || fg == null) {
                return bg != null ? bg : fg;
            }
            Bitmap out = bg.copy(Bitmap.Config.ARGB_8888, true);
            new Canvas(out).drawBitmap(fg, null, new Rect(0, 0, out.getWidth(), out.getHeight()), new Paint(Paint.FILTER_BITMAP_FLAG));
            return out;
        }
        Bitmap note = hi.a(context, "ic_hub_logo_note");
        if (note == null) {
            return null;
        }
        float width = WIDTH[style] * note.getWidth();
        if (width <= 0.0f) {
            return note;
        }
        Bitmap out = Bitmap.createBitmap(note.getWidth(), note.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Bitmap alpha = note.extractAlpha();
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        paint.setColor(COLOR[style]);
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
        int size = hiVar.a(24.0f);
        for (int i = 0; i < LABEL_KEYS.length; i++) {
            RadioButton button = hiVar.a(i, k7.a(LABEL_KEYS[i]), (String) null);
            button.setMinHeight(hiVar.a(52.0f));
            button.setPadding(hiVar.a(20.0f), 0, hiVar.a(20.0f), 0);
            Bitmap preview = render(context, i);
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
}
