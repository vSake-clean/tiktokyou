package Z;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;
import java.util.Locale;
import java.util.Map;

/**
 * SakeTok: which emoji the app shows in comments, DMs and reposts.
 *
 * TikTok decides with three AB settings, read once per process (X.0Dr5 / X.0EuA in the host):
 * 1 keeps ordinary Unicode emoji drawn by the phone's emoji font, 2 and 3 switch the comment box, the quick
 * emoji row under videos and DMs to TikTok's own "new emoji" images. TikTok You forced 2/2/3; SakeTok makes
 * it a choice and defaults to the phone's emoji. The Noto style keeps Unicode emoji but draws them with a
 * downloaded Noto Color Emoji font (Z.EmojiFont).
 */
public final class EmojiStyle {
    public static final int SYSTEM = 0;
    public static final int TIKTOK = 1;
    public static final int NOTO = 2;
    public static final String[] LABEL_KEYS = {"emoji_style_system", "emoji_style_tiktok", "emoji_style_noto"};
    public static final String[] ICONS = {"ic_system_font", "ic_tiktok", "ic_download"};

    private EmojiStyle() {
    }

    public static int style() {
        int s = y5.a().emojiStyle;
        return (s < 0 || s >= LABEL_KEYS.length) ? SYSTEM : s;
    }

    /** Puts the AB values for the chosen style into the auto overrides (Z.b3.h), before b3 applies them. */
    public static void applyOverrides(Map<String, Object> overrides) {
        boolean tiktok = style() == TIKTOK;
        overrides.put("tt_im_new_emoji", tiktok ? 2 : 1);
        overrides.put("tt_cmt_new_emoji", tiktok ? 2 : 1);
        overrides.put("tt_repost_new_emoji", tiktok ? 3 : 1);
    }

    static void save(int style) {
        ac.a().getClass();
        ac.e().setEmojiStyle(style);
    }

    static String megabytes(long bytes) {
        return String.format(Locale.US, "%.1f MB", bytes / 1048576.0d);
    }

    /** Appearance card: one radio row per style. A change applies after the app restarts. */
    public static LinearLayout card(final Context context, final hi hiVar) {
        LinearLayout card = hiVar.c();
        final RadioGroup group = new RadioGroup(context);
        group.setOrientation(1);
        RadioButton noto = null;
        for (int i = 0; i < LABEL_KEYS.length; i++) {
            RadioButton button = hiVar.a(i, k7.a(LABEL_KEYS[i]), ICONS[i]);
            button.setMinHeight(hi.a(context, 52.0f));
            button.setPadding(hi.a(context, 20.0f), 0, hi.a(context, 20.0f), 0);
            group.addView(button);
            if (i == NOTO) {
                noto = button;
            }
        }
        final RadioButton notoButton = noto;
        if (!EmojiFont.supported()) {
            notoButton.setEnabled(false);
            notoButton.setAlpha(0.5f);
            notoButton.setText(k7.a("emoji_style_noto") + " \u00b7 Android 12+");
        }
        showNotoIcon(context, hiVar, notoButton);
        group.check(style());
        final boolean[] quiet = {false};
        group.setOnCheckedChangeListener((radioGroup, id) -> {
            if (quiet[0]) {
                return;
            }
            if (id == NOTO && !EmojiFont.installed(context)) {
                // keep the current choice until the font is here
                group.post(() -> {
                    quiet[0] = true;
                    group.check(style());
                    quiet[0] = false;
                });
                askDownload(context, hiVar, group, notoButton, quiet);
                return;
            }
            save(id);
            Toast.makeText(context, k7.a("emoji_style_restart"), Toast.LENGTH_SHORT).show();
        });
        notoButton.setOnLongClickListener(v -> {
            if (!EmojiFont.installed(context) || EmojiFont.downloading || !(context instanceof Activity)) {
                return false;
            }
            fc sheet = new fc((Activity) context).b((CharSequence) k7.a("emoji_noto_remove_title"))
                    .a((CharSequence) String.format(k7.a("emoji_noto_remove_desc"),
                            megabytes(EmojiFont.file(context).length())));
            sheet.b(k7.a("emoji_noto_remove"), () -> {
                EmojiFont.delete(context);
                if (style() == NOTO) {
                    save(SYSTEM);
                    quiet[0] = true;
                    group.check(SYSTEM);
                    quiet[0] = false;
                }
                showNotoIcon(context, hiVar, notoButton);
                Toast.makeText(context, k7.a("emoji_style_restart"), Toast.LENGTH_SHORT).show();
            });
            sheet.d(k7.a("filter_cancel"), null);
            sheet.g();
            return true;
        });
        card.addView(group);
        return card;
    }

    /** The Noto row shows a download icon until the font is here, then a face drawn with the font itself. */
    static void showNotoIcon(Context context, hi hiVar, RadioButton button) {
        int size = hi.a(context, 20.0f);
        Bitmap face = EmojiFont.preview(context, size * 2);
        Drawable icon = face != null ? new BitmapDrawable(context.getResources(), face) : hiVar.b("ic_download");
        if (icon != null) {
            icon.setBounds(0, 0, size, size);
        }
        button.setCompoundDrawables(icon, null, button.getCompoundDrawables()[2], null);
    }

    static void askDownload(final Context context, final hi hiVar, final RadioGroup group, final RadioButton button,
                            final boolean[] quiet) {
        if (EmojiFont.downloading) {
            return;
        }
        Runnable start = () -> startDownload(context, hiVar, group, button, quiet);
        if (!(context instanceof Activity)) {
            start.run();
            return;
        }
        fc sheet = new fc((Activity) context).b((CharSequence) k7.a("emoji_noto_title"))
                .a((CharSequence) String.format(k7.a("emoji_noto_desc"), megabytes(EmojiFont.size()), EmojiFont.SOURCE));
        sheet.b(k7.a("emoji_noto_download"), start);
        sheet.d(k7.a("filter_cancel"), null);
        sheet.g();
    }

    static void startDownload(final Context context, final hi hiVar, final RadioGroup group, final RadioButton button,
                              final boolean[] quiet) {
        final String label = k7.a("emoji_style_noto");
        button.setText(label + " \u00b7 0%");
        EmojiFont.download(context, new EmojiFont.Listener() {
            @Override
            public void progress(int percent) {
                button.setText(label + " \u00b7 " + percent + "%");
            }

            @Override
            public void done(Throwable error) {
                button.setText(label);
                if (error != null) {
                    String why = error.getMessage() != null ? error.getMessage() : error.getClass().getSimpleName();
                    Toast.makeText(context, k7.a("emoji_noto_failed") + ": " + why, Toast.LENGTH_LONG).show();
                    return;
                }
                showNotoIcon(context, hiVar, button);
                save(NOTO);
                quiet[0] = true;
                group.check(NOTO);
                quiet[0] = false;
                Toast.makeText(context, k7.a("emoji_noto_ready"), Toast.LENGTH_LONG).show();
            }
        });
    }
}
