package com.windukk.mod.hooks;

import Z.g7;
import Z.vp;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.Bundle;
import com.windukk.hook.HookMethod;
import java.lang.reflect.Method;
import ni.shikatu.kotlin.Metadata;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;

@Metadata(d1 = {"\u0000\u0017\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000*\u0001\u0000\b\n\u0018\u00002\u00020\u0001J\u0010\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0004\u001a\u00020\u0005H\u0014¨\u0006\u0006¸\u0006\u0000"}, d2 = {"ni/shikatu/extensions/HookUtilsKt$before$1", "Lcom/windukk/hook/HookMethod;", "beforeHookedMethod", "", "param", "Lcom/windukk/hook/HookMethod$HookMethodParam;", "ttmod:mod_release"}, k = 1, mv = {2, 4, 0}, xi = 48)

public final class DmFeedHooks$before$14 extends HookMethod {
    final  Method a;
    final  Method b;
    final  Method c;

    public DmFeedHooks$before$14(Method method, Method method2, Method method3) {
        this.a = method;
        this.b = method2;
        this.c = method3;
    }

    public void beforeHookedMethod(HookMethod.HookMethodParam hookMethodParam) {
        try {
            if (!DmFeedHooks.p()) {
                return;
            }
            Object value = hookMethodParam.args[0];
            Context context = value instanceof Context ? (Context) value : null;
            while (context instanceof ContextWrapper && !(context instanceof Activity)) {
                context = ((ContextWrapper) context).getBaseContext();
            }
            if (!(context instanceof Activity)) {
                return;
            }
            Object tabs = this.a.invoke(null, context);
            if (tabs == null) {
                return;
            }
            if (Intrinsics.areEqual(this.b.invoke(tabs, "FRIENDS_TAB"), Boolean.TRUE)) {
                vp panel = (vp) DmFeedHooks.c.get();
                if (panel != null) {
                    panel.a(true);
                }
            } else {
                Bundle bundle = new Bundle();
                bundle.putString("fromStart", "MainPage");
                this.c.invoke(tabs, bundle, "FRIENDS_TAB", Boolean.FALSE);
            }
            hookMethodParam.setResult((Object) null);
        } catch (Throwable th) {
            g7.a(6, g7.a("Unhandled hook exception on " + hookMethodParam.method.getName(), new Object[0]), th);
        }
    }
}
