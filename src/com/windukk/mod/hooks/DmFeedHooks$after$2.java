package com.windukk.mod.hooks;

import Z.g7;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import com.windukk.hook.HookMethod;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import ni.shikatu.kotlin.Lazy;
import ni.shikatu.kotlin.Metadata;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;

@Metadata(d1 = {"\u0000\u0017\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000*\u0001\u0000\b\n\u0018\u00002\u00020\u0001J\u0010\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0004\u001a\u00020\u0005H\u0014¨\u0006\u0006¸\u0006\u0000"}, d2 = {"ni/shikatu/extensions/HookUtilsKt$after$1", "Lcom/windukk/hook/HookMethod;", "afterHookedMethod", "", "param", "Lcom/windukk/hook/HookMethod$HookMethodParam;", "ttmod:mod_release"}, k = 1, mv = {2, 4, 0}, xi = 48)

public final class DmFeedHooks$after$2 extends HookMethod {
    final  Method a;
    final  Method b;
    final  Field c;
    final  Field d;
    final  Method e;
    final  Lazy f;

    public DmFeedHooks$after$2(Method method, Method method2, Field field, Field field2, Method method3, Lazy lazy) {
        this.a = method;
        this.b = method2;
        this.c = field;
        this.d = field2;
        this.e = method3;
        this.f = lazy;
    }

    public void afterHookedMethod(HookMethod.HookMethodParam hookMethodParam) {
        try {
            Object value = this.c.get(hookMethodParam.thisObject);
            if (!(value instanceof View) || !Intrinsics.areEqual(this.d.get(this.e.invoke(value, (Object[]) null)), "FRIENDS_TAB") || !DmFeedHooks.p()) {
                return;
            }
            View tab = (View) value;
            Object iconValue = this.a.invoke(tab, (Object[]) null);
            if (!(iconValue instanceof ImageView)) {
                return;
            }
            ImageView icon = (ImageView) iconValue;
            Object titleValue = this.b.invoke(tab, (Object[]) null);
            if (!(titleValue instanceof TextView)) {
                return;
            }
            Drawable.ConstantState state = (Drawable.ConstantState) this.f.getValue();
            if (state == null) {
                return;
            }
            Drawable drawable = state.newDrawable(icon.getResources());
            if (drawable == null) {
                return;
            }
            drawable = drawable.mutate();
            if (drawable == null) {
                return;
            }
            icon.setSelected(tab.isSelected());
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setImageDrawable(drawable);
            icon.setColorFilter(((TextView) titleValue).getCurrentTextColor(), PorterDuff.Mode.SRC_IN);
        } catch (Throwable th) {
            g7.a(6, g7.a("Unhandled hook exception on " + hookMethodParam.method.getName(), new Object[0]), th);
        }
    }
}
