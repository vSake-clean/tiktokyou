package Z;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import com.ss.android.ugc.aweme.comment.model.CommentStickerStruct;
import com.ss.android.ugc.aweme.im.common.model.SetSticker;
import com.ss.android.ugc.aweme.im.common.model.StickerItem;
import com.ss.android.ugc.aweme.im.sticker.api.model.StickerSetInfo;
import com.windukk.hook.HookBridge;
import com.windukk.hook.HookMethod;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import org.json.JSONObject;

/**
 * SakeTok: the user's sticker packs inside TikTok's sticker panel (comments and DMs share it).
 *
 * Tabs: StickerPanelAssemViewModel.z93() flattens its per-section map (LLJJIJIL, X.0NKZ -> tabs) into the tab
 * row. Around that call the CURATED_SETS / SET_STICKERS lists are swapped for copies with the user's packs in
 * front (X.0hT0 tabs over a synthetic StickerSetInfo) and hidden TikTok packs left out, then put back. A pack's
 * page loads from the sticker repository cache, which Z.StickerPacks.publish fills.
 *
 * "Add to pack": a long-press on a sticker in the panel builds a MenuRow list for X.0kMd.LIZ, which gets one
 * more row; a long-press on a sticker in a comment (X.0kMq) builds a tooltip whose content gets one more line.
 */
public final class StickerPackHooks {
    static final WeakHashMap<Object, Boolean> panels = new WeakHashMap<>();
    static final ThreadLocal<Object[]> swapped = new ThreadLocal<>();
    static final ThreadLocal<AddAction> pendingRow = new ThreadLocal<>();
    static final ThreadLocal<Object[]> commentPress = new ThreadLocal<>();
    static final Handler main = new Handler(Looper.getMainLooper());

    static Class<?> tabClass;
    static Class<?> itemClass;
    static Object keyCurated;
    static Object keySets;
    static Method z93;
    static Method config;
    static Constructor<?> rowCtor;
    static Method lineFactory;
    static Object unit;

    private StickerPackHooks() {
    }

    public static void install() {
        try {
            hookTabs();
        } catch (Throwable th) {
            g7.a(6, "Sticker packs: tab hook failed", th);
        }
        try {
            hookPanelMenu();
        } catch (Throwable th) {
            g7.a(6, "Sticker packs: panel menu hook failed", th);
        }
        try {
            hookCommentMenu();
        } catch (Throwable th) {
            g7.a(6, "Sticker packs: comment menu hook failed", th);
        }
    }

    static Class<?> load(String name) throws ClassNotFoundException {
        return Class.forName(name, true, StickerPackHooks.class.getClassLoader());
    }

    /** Small host methods may be inlined into their callers; an interpreted caller always goes through the hook. */
    static void deoptimize(Class<?> cls, String name) {
        for (Method m : cls.getDeclaredMethods()) {
            if ((name == null || m.getName().equals(name)) && !Modifier.isAbstract(m.getModifiers())
                    && !Modifier.isNative(m.getModifiers())) {
                try {
                    HookBridge.deoptimizeMethod(m);
                } catch (Throwable th) {
                }
            }
        }
    }

    // ---- tabs ----

    static void hookTabs() throws Exception {
        Class<?> vm = load("com.ss.android.ugc.aweme.viewmodel.StickerPanelAssemViewModel");
        Class<?> sections = load("X.0NKZ");
        keyCurated = sections.getDeclaredField("CURATED_SETS").get(null);
        keySets = sections.getDeclaredField("SET_STICKERS").get(null);
        tabClass = load("X.0hT0");
        z93 = vm.getDeclaredMethod("z93");
        config = vm.getDeclaredMethod("A93");
        z93.setAccessible(true);
        config.setAccessible(true);
        HookBridge.hookMethod(z93, new TabsHook());
        deoptimize(vm, null);
        deoptimize(load("Y.AgS280S0100000_19_I1"), "emit$24");
        // a pack page in an error state offers "retry", which asks the server for the set: never for ours
        Method refresh = load("X.0kKx").getDeclaredMethod("refreshSetStickers", List.class, String.class);
        HookBridge.hookMethod(refresh, new HookMethod() {
            @Override
            public void beforeHookedMethod(HookMethod.HookMethodParam p) {
                Object arg = p.args[0];
                if (!(arg instanceof List)) {
                    return;
                }
                ArrayList<Object> theirs = new ArrayList<>();
                boolean ours = false;
                for (Object id : (List<?>) arg) {
                    if (id instanceof Long && ((Long) id).longValue() <= StickerPacks.FIRST_ID) {
                        ours = true;
                    } else {
                        theirs.add(id);
                    }
                }
                if (!ours) {
                    return;
                }
                refresh();
                if (theirs.isEmpty()) {
                    p.setResult(null);
                } else {
                    p.args[0] = theirs;
                }
            }
        });
        g7.a(4, "Sticker packs: tab hook installed", null);
    }

    static final class TabsHook extends HookMethod {
        @Override
        public void beforeHookedMethod(HookMethod.HookMethodParam p) {
            swapped.remove();
            try {
                Object vm = p.thisObject;
                synchronized (panels) {
                    panels.put(vm, Boolean.TRUE);
                }
                @SuppressWarnings("unchecked")
                Map<Object, List<Object>> map = (Map<Object, List<Object>>) StickerPacks.get(vm, "LLJJIJIL");
                List<?> order = (List<?>) StickerPacks.get(config.invoke(vm), "LL");
                Object target = order.contains(keyCurated) ? keyCurated : order.contains(keySets) ? keySets : null;
                if (map == null || target == null) {
                    return;
                }
                List<StickerPacks.Pack> packs = StickerPacks.packs();
                Object[] saved = {map, keyCurated, map.get(keyCurated), map.containsKey(keyCurated),
                        keySets, map.get(keySets), map.containsKey(keySets)};
                ArrayList<StickerPacks.Known> seen = new ArrayList<>();
                ArrayList<Object> mine = new ArrayList<>();
                for (StickerPacks.Pack pack : packs) {
                    if (!pack.stickers.isEmpty()) {
                        Object tab = tabClass.newInstance();
                        StickerPacks.set(tab, "LIZIZ", StickerPacks.toSetInfo(pack));
                        mine.add(tab);
                    }
                }
                for (Object key : new Object[]{keyCurated, keySets}) {
                    List<Object> list = map.get(key);
                    if (list == null && key != target) {
                        continue;
                    }
                    ArrayList<Object> out = new ArrayList<>();
                    if (key == target) {
                        out.addAll(mine);
                    }
                    if (list != null) {
                        for (Object item : list) {
                            if (tabClass.isInstance(item)) {
                                StickerSetInfo info = (StickerSetInfo) StickerPacks.get(item, "LIZIZ");
                                if (info != null && info.setId != null && info.setId.longValue() > 0) {
                                    seen.add(known(info));
                                    if (StickerPacks.isHidden(info.setId.longValue())) {
                                        continue;
                                    }
                                }
                            }
                            out.add(item);
                        }
                    }
                    map.put(key, out);
                }
                swapped.set(saved);
                StickerPacks.remember(seen);
                StickerPacks.publish(packs);
            } catch (Throwable th) {
                g7.a(6, "Sticker packs: tab swap failed", th);
            }
        }

        @Override
        public void afterHookedMethod(HookMethod.HookMethodParam p) {
            Object[] saved = swapped.get();
            swapped.remove();
            if (saved == null) {
                return;
            }
            @SuppressWarnings("unchecked")
            Map<Object, Object> map = (Map<Object, Object>) saved[0];
            for (int i = 1; i < saved.length; i += 3) {
                if ((Boolean) saved[i + 2]) {
                    map.put(saved[i], saved[i + 1]);
                } else {
                    map.remove(saved[i]);
                }
            }
        }
    }

    static StickerPacks.Known known(StickerSetInfo info) {
        StickerPacks.Known k = new StickerPacks.Known();
        k.id = info.setId.longValue();
        k.name = info.name != null ? info.name : String.valueOf(k.id);
        try {
            List<String> urls = info.iconUrl != null && info.iconUrl.midResolutionUrl != null
                    ? info.iconUrl.midResolutionUrl.getUrlList() : null;
            k.icon = urls != null && !urls.isEmpty() ? urls.get(0) : null;
        } catch (Throwable th) {
        }
        return k;
    }

    /** Rebuilds the tab row of every open sticker panel and the pack pages, after the packs changed. */
    static void refresh() {
        main.post(() -> {
            StickerPacks.publish(StickerPacks.packs());
            if (z93 == null) {
                return;
            }
            ArrayList<Object> list;
            synchronized (panels) {
                list = new ArrayList<>(panels.keySet());
            }
            for (Object vm : list) {
                try {
                    z93.invoke(vm);
                } catch (Throwable th) {
                    g7.a(5, "Sticker packs: panel refresh failed", th);
                }
            }
        });
    }

    // ---- "Add to pack" ----

    /** What the new menu line does: close TikTok's popup, then open the pack sheet. */
    static final class AddAction implements Runnable {
        final Context context;
        final JSONObject sticker;
        Object popup;
        Object owner;

        AddAction(Context context, JSONObject sticker) {
            this.context = context;
            this.sticker = sticker;
        }

        @Override
        public void run() {
            try {
                Object p = popup;
                if (p == null && owner != null) {
                    p = StickerPacks.get(owner, "LJJIII");
                }
                dismiss(p);
            } catch (Throwable th) {
            }
            main.post(() -> StickerPackUi.showAdd(context, sticker));
        }
    }

    static void dismiss(Object popup) {
        if (popup == null) {
            return;
        }
        try {
            Method showing = popup.getClass().getMethod("isShowing");
            if (Boolean.TRUE.equals(showing.invoke(popup))) {
                popup.getClass().getMethod("dismiss").invoke(popup);
            }
        } catch (Throwable th) {
            g7.a(5, "Sticker packs: cannot close popup", th);
        }
    }

    static int icon(Context context) {
        int id = 0;
        try {
            id = context.getResources().getIdentifier("icon_bookmark_collection", "raw", context.getPackageName());
        } catch (Throwable th) {
        }
        return id != 0 ? id : 0x7f010319;
    }

    static Object unit() throws Exception {
        if (unit == null) {
            Class<?> cls = load("kotlin.Unit");
            for (Field f : cls.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) && f.getType() == cls) {
                    f.setAccessible(true);
                    unit = f.get(null);
                    break;
                }
            }
        }
        return unit;
    }

    static Object function0(final Runnable action) throws Exception {
        Class<?> f0 = load("kotlin.jvm.functions.Function0");
        final Object result = unit();
        return Proxy.newProxyInstance(f0.getClassLoader(), new Class[]{f0}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "invoke":
                    action.run();
                    return result;
                case "equals":
                    return proxy == args[0];
                case "hashCode":
                    return System.identityHashCode(proxy);
                case "toString":
                    return "SakeTokAddToPack";
                default:
                    return null;
            }
        });
    }

    static void hookPanelMenu() throws Exception {
        Class<?> helper = load("X.0kMd");
        Method show = null;
        for (Method m : helper.getDeclaredMethods()) {
            Class<?>[] types = m.getParameterTypes();
            if (m.getName().equals("LIZ") && Modifier.isStatic(m.getModifiers()) && types.length == 7
                    && types[3] == List.class) {
                show = m;
            }
        }
        if (show == null) {
            throw new NoSuchMethodException("X.0kMd.LIZ(Context, View, ViewGroup, List, ...)");
        }
        itemClass = load("X.0kN2");
        rowCtor = load("X.0kMc").getConstructor(CharSequence.class, Integer.class,
                load("kotlin.jvm.functions.Function1"), boolean.class, load("kotlin.jvm.functions.Function0"));
        HookBridge.hookMethod(show, new PanelMenuHook());
        deoptimize(load("X.0kR9"), "LJIILIIL");
        deoptimize(load("X.0kMb"), "LIZ");
        g7.a(4, "Sticker packs: panel menu hook installed", null);
    }

    static final class PanelMenuHook extends HookMethod {
        @Override
        public void beforeHookedMethod(HookMethod.HookMethodParam p) {
            pendingRow.remove();
            try {
                @SuppressWarnings("unchecked")
                List<Object> rows = (List<Object>) p.args[3];
                Context context = (Context) p.args[0];
                if (rows == null || context == null) {
                    return;
                }
                JSONObject sticker = null;
                for (Object row : rows) {
                    sticker = findSticker(StickerPacks.get(row, "LJ"));
                    if (sticker != null) {
                        break;
                    }
                }
                if (sticker == null) {
                    return;
                }
                AddAction action = new AddAction(context, sticker);
                rows.add(rowCtor.newInstance(k7.a("sticker_pack_add"), Integer.valueOf(icon(context)), null, true,
                        function0(action)));
                pendingRow.set(action);
            } catch (Throwable th) {
                g7.a(6, "Sticker packs: cannot add the panel menu line", th);
            }
        }

        @Override
        public void afterHookedMethod(HookMethod.HookMethodParam p) {
            AddAction action = pendingRow.get();
            pendingRow.remove();
            if (action != null) {
                action.popup = p.getResult();
            }
        }
    }

    /** The sticker a popup line acts on, found among the objects its click lambda captured (two levels deep). */
    static JSONObject findSticker(Object root) {
        ArrayList<Object> level = new ArrayList<>();
        level.add(root);
        IdentityHashMap<Object, Boolean> seen = new IdentityHashMap<>();
        for (int depth = 0; depth < 3 && !level.isEmpty(); depth++) {
            ArrayList<Object> next = new ArrayList<>();
            for (Object o : level) {
                if (o == null || seen.put(o, Boolean.TRUE) != null) {
                    continue;
                }
                try {
                    JSONObject s = asSticker(o);
                    if (s != null) {
                        return s;
                    }
                } catch (Throwable th) {
                    g7.a(5, "Sticker packs: cannot read sticker " + o.getClass().getName(), th);
                }
                String name = o.getClass().getName();
                if (!name.startsWith("X.") && !name.startsWith("Y.") && !name.startsWith("kotlin.jvm.internal.")) {
                    continue;
                }
                for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                    for (Field f : c.getDeclaredFields()) {
                        if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) {
                            continue;
                        }
                        try {
                            f.setAccessible(true);
                            next.add(f.get(o));
                        } catch (Throwable th) {
                        }
                    }
                }
            }
            level = next;
        }
        return null;
    }

    static JSONObject asSticker(Object o) throws Exception {
        if (o instanceof SetSticker) {
            return StickerPacks.fromSetSticker((SetSticker) o);
        }
        if (o instanceof StickerItem) {
            return StickerPacks.fromStickerItem((StickerItem) o);
        }
        if (o instanceof CommentStickerStruct) {
            return StickerPacks.fromComment((CommentStickerStruct) o);
        }
        if (itemClass != null && itemClass.isInstance(o)) {
            Object set = StickerPacks.get(o, "LJ");
            if (set instanceof SetSticker) {
                return StickerPacks.fromSetSticker((SetSticker) set);
            }
            for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() == StickerItem.class && !Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        Object item = f.get(o);
                        if (item != null) {
                            return StickerPacks.fromStickerItem((StickerItem) item);
                        }
                    }
                }
            }
        }
        return null;
    }

    static void hookCommentMenu() throws Exception {
        Method press = load("X.0kMq").getDeclaredMethod("invokeSuspend", Object.class);
        Method build = load("X.0Jws").getDeclaredMethod("LIZIZ");
        lineFactory = load("X.0HQ9").getDeclaredMethod("LIZJ", View.class, CharSequence.class, int.class);
        lineFactory.setAccessible(true);
        HookBridge.hookMethod(press, new HookMethod() {
            @Override
            public void beforeHookedMethod(HookMethod.HookMethodParam p) {
                commentPress.set(new Object[]{p.thisObject});
            }

            @Override
            public void afterHookedMethod(HookMethod.HookMethodParam p) {
                commentPress.remove();
            }
        });
        HookBridge.hookMethod(build, new TooltipHook());
        HookBridge.deoptimizeMethod(press);
        g7.a(4, "Sticker packs: comment menu hook installed", null);
    }

    /** Adds the line to the tooltip X.0kMq is building (its content is one line, or a vertical LinearLayout). */
    static final class TooltipHook extends HookMethod {
        @Override
        public void beforeHookedMethod(HookMethod.HookMethodParam p) {
            Object[] state = commentPress.get();
            if (state == null || state[0] == null) {
                return;
            }
            Object press = state[0];
            state[0] = null;
            try {
                CommentStickerStruct struct = (CommentStickerStruct) StickerPacks.get(press, "LL");
                View anchor = (View) StickerPacks.get(press, "LLJJIJI");
                Object owner = StickerPacks.get(press, "LLJJIJIIJIL");
                JSONObject sticker = StickerPacks.fromComment(struct);
                Object cfg = StickerPacks.get(p.thisObject, "LLJJIJI");
                View content = (View) StickerPacks.get(cfg, "LJIIZILJ");
                if (sticker == null || anchor == null || content == null) {
                    return;
                }
                Context context = anchor.getContext();
                final AddAction action = new AddAction(context, sticker);
                action.owner = owner;
                View line = (View) lineFactory.invoke(null, anchor, k7.a("sticker_pack_add"), icon(context));
                line.setOnClickListener(v -> action.run());
                if (content instanceof LinearLayout && ((LinearLayout) content).getOrientation() == LinearLayout.VERTICAL) {
                    ((LinearLayout) content).addView(line);
                    return;
                }
                LinearLayout box = new LinearLayout(context);
                box.setOrientation(LinearLayout.VERTICAL);
                box.addView(content);
                box.addView(line);
                // a one-line tooltip reacts to a tap anywhere; that tap now belongs to its own line only
                final View.OnClickListener whole = (View.OnClickListener) StickerPacks.get(cfg, "LJIL");
                if (whole != null) {
                    StickerPacks.set(cfg, "LJIL", null);
                    content.setOnClickListener(v -> {
                        whole.onClick(v);
                        try {
                            dismiss(StickerPacks.get(owner, "LJJIII"));
                        } catch (Throwable th) {
                        }
                    });
                }
                StickerPacks.set(cfg, "LJIIZILJ", box);
            } catch (Throwable th) {
                g7.a(6, "Sticker packs: cannot add the comment menu line", th);
            }
        }
    }
}
