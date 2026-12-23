package Z;

import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import ni.shikatu.kotlin.Unit;
import ni.shikatu.kotlin.collections.ArraysKt;
import ni.shikatu.kotlin.collections.CollectionsKt;
import ni.shikatu.kotlin.jvm.functions.Function1;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;
import ni.shikatu.kotlin.jvm.internal.Ref;

public abstract class gs {
    public static final LinkedHashSet a = new LinkedHashSet();

    public static final CharSequence a(ss ssVar) {
        return k7.a(ssVar.b);
    }

    public static final void a(LinearLayout linearLayout, hi hiVar, final ss... ssVarArr) {
        final TextView textView = new TextView(linearLayout.getContext());
        textView.setVisibility(8);
        textView.setTextSize(14.0f);
        textView.setTextColor(hiVar.e());
        textView.setPadding(hi.a(hiVar.a, 16.0f), hi.a(hiVar.a, 12.0f), hi.a(hiVar.a, 16.0f), hi.a(hiVar.a, 12.0f));
        final int i = hiVar.b ? -15241 : -7715072;
        float a2 = hi.a(hiVar.a, 16.0f);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor((16777215 & i) | 402653184);
        gradientDrawable.setCornerRadius(a2);
        textView.setBackground(gradientDrawable);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.bottomMargin = hi.a(hiVar.a, 8.0f);
        Unit unit = Unit.INSTANCE;
        linearLayout.addView(textView, layoutParams);
        textView.addOnAttachStateChangeListener(new es(new Function1() {
            public final Object invoke(Object obj) {
                return gs.a(ssVarArr, textView, i, (List) obj);
            }
        }));
    }

    public static final Unit a(ss[] ssVarArr, TextView textView, int i, List list) {
        List disabled;
        if (ssVarArr.length == 0 || list.contains(ss.d)) {
            disabled = list;
        } else {
            disabled = new ArrayList();
            for (Object feature : list) {
                if (ArraysKt.contains(ssVarArr, (ss) feature)) {
                    disabled.add(feature);
                }
            }
        }
        textView.setVisibility(disabled.isEmpty() ? 8 : 0);
        if (!disabled.isEmpty()) {
            SpannableStringBuilder builder = new SpannableStringBuilder(k7.a("remote_disabled"));
            builder.setSpan(new StyleSpan(1), 0, builder.length(), 33);
            builder.setSpan(new ForegroundColorSpan(i), 0, builder.length(), 33);
            builder.append((CharSequence) "\n").append((CharSequence) CollectionsKt.joinToString$default(disabled, " · ", (CharSequence) null, (CharSequence) null, 0, (CharSequence) null, new Function1() {
                public final Object invoke(Object obj) {
                    return gs.a((ss) obj);
                }
            }, 30, (Object) null));
            textView.setText(builder);
        }
        return Unit.INSTANCE;
    }

    public static final void a(final TextView textView, final boolean z, ss... ssVarArr) {
        if (ssVarArr.length == 0) {
            return;
        }
        final CharSequence text = textView.getText();
        final List asList = ArraysKt.asList(ssVarArr);
        final Ref.ObjectRef objectRef = new Ref.ObjectRef();
        textView.addOnAttachStateChangeListener(new es(new Function1() {
            public final Object invoke(Object obj) {
                return gs.a(asList, objectRef, textView, text, z, (List) obj);
            }
        }));
    }

    public static final Unit a(List features, Ref.ObjectRef objectRef, TextView textView, CharSequence text, boolean z, List disabled) {
        ss.c.getClass();
        String key = null;
        if (!features.isEmpty()) {
            boolean anyEnabled = false;
            if (!disabled.contains(ss.d)) {
                for (Object feature : features) {
                    if (!disabled.contains((ss) feature)) {
                        anyEnabled = true;
                        break;
                    }
                }
            }
            if (!anyEnabled) {
                key = "remote_disabled";
            } else if (features.contains(ss.f) && disabled.contains(ss.f)) {
                key = "remote_feed_disabled";
            } else if (features.contains(ss.g) && disabled.contains(ss.g)) {
                key = "remote_captions_disabled";
            } else if (features.contains(ss.h) && disabled.contains(ss.h)) {
                key = "remote_audio_disabled";
            }
        }
        if (Intrinsics.areEqual(key, objectRef.element)) {
            return Unit.INSTANCE;
        }
        objectRef.element = key;
        if (key == null) {
            textView.setText(text);
        } else {
            SpannableStringBuilder builder = new SpannableStringBuilder(text).append((CharSequence) "\n");
            int start = builder.length();
            builder.append((CharSequence) k7.a(key));
            builder.setSpan(new AbsoluteSizeSpan(12, true), start, builder.length(), 33);
            builder.setSpan(new ForegroundColorSpan(z ? -15241 : -7715072), start, builder.length(), 33);
            textView.setText(builder);
        }
        return Unit.INSTANCE;
    }
}
