package com.windukk.mod.hooks;

import Z.oe;
import Z.qe;
import Z.re;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.widget.TextView;
import com.windukk.hook.HookMethod;
import java.util.Map;

public class SignatureFakerHooks extends HookMethod {

    public void beforeHookedMethod(HookMethod.HookMethodParam hookMethodParam) {
        Object obj;
        if (re.c()) {
            Object obj2 = hookMethodParam.thisObject;
            if (obj2 instanceof TextView) {
                TextView textView = (TextView) obj2;
                Object[] objArr = hookMethodParam.args;
                if (objArr.length != 0) {
                    Object obj3 = objArr[0];
                    if (obj3 instanceof CharSequence) {
                        CharSequence charSequence = (CharSequence) obj3;
                        boolean marked = charSequence instanceof Spanned
                                && ((qe[]) ((Spanned) charSequence).getSpans(0, charSequence.length(), qe.class)).length > 0;
                        if (TextUtils.isEmpty(charSequence) || marked) {
                            obj = charSequence;
                        } else {
                            SpannableStringBuilder spannableStringBuilder = new SpannableStringBuilder(charSequence);
                            spannableStringBuilder.setSpan(new qe(), 0, spannableStringBuilder.length(), 33);
                            obj = spannableStringBuilder;
                        }
                        if (obj != charSequence) {
                            hookMethodParam.args[0] = obj;
                        }
                        Map map = re.b;
                        if (map.containsKey(textView)) {
                            return;
                        }
                        map.put(textView, Boolean.TRUE);
                        textView.post(new oe(textView));
                    }
                }
            }
        }
    }
}
