package a;

import java.util.Map;
import java.util.Set;
import ni.shikatu.kotlin.collections.MapsKt;
import ni.shikatu.kotlin.collections.SetsKt;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;

public abstract class a {

    public static b a(c.b current, c.b candidate, long rejectedRevision, boolean startup, boolean changed) {
        boolean recovering = startup && rejectedRevision > 0;
        if (candidate != null && (candidate.f25b <= (current != null ? current.f25b : 0) || (recovering && candidate.f25b == rejectedRevision))) {
            candidate = null;
        }
        boolean different = false;
        if (candidate != null) {
            for (Object feature : candidate.f26c) {
                Set known = current != null ? current.f26c : null;
                if (!(known != null ? known : SetsKt.emptySet()).contains((String) feature)) {
                    different = true;
                    break;
                }
            }
            if (!different) {
                Map nextValues = candidate.d;
                Map currentValues = current != null ? current.d : null;
                different = !Intrinsics.areEqual(nextValues != null ? nextValues : MapsKt.emptyMap(), currentValues != null ? currentValues : MapsKt.emptyMap());
            }
        }
        boolean confirm = !recovering && (changed || startup) && !different;
        boolean apply = !startup && !confirm && candidate != null;
        return new b(apply ? candidate : current, candidate, confirm, apply);
    }
}
