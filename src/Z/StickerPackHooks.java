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
 * Tabs: StickerPanelAssemViewModel.Ma3() flattens its per-section map (LL, X.0LDr -> tabs) into the tab
 * row. Around that call the CURATED_SETS / SET_STICKERS lists are swapped for copies with the user's packs in
 * front (X.12p9 tabs over a synthetic StickerSetInfo) and hidden TikTok packs left out, then put back. A pack's
 * page loads from the sticker repository cache, which Z.StickerPacks.publish fills.
 *
 * "Add to pack": a long-press on a sticker in the panel builds a MenuRow list for X.12mm.LIZ, which gets one
 * more row; a long-press on a sticker in a comment (X.12np) builds a tooltip whose content gets one more line.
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
    static Method rebuildTabs;
    static Method config;
    static Constructor<?> rowCtor;
    static Method lineFactory;
    static Object unit;
    static String lastTabs;

    private StickerPackHooks() {
    }

    public static void install() {
        try {
            hookTabs();
        } catch (Throwable th) {
            StickerPacks.error("tab hook failed", th);
        }
        try {
            hookPanelMenu();
        } catch (Throwable th) {
            StickerPacks.error("panel menu hook failed", th);
        }
        try {
            hookCommentMenu();
        } catch (Throwable th) {
            StickerPacks.error("comment menu hook failed", th);
        }
        try {
            traceLongPress();
        } catch (Throwable th) {
            StickerPacks.error("long-press trace failed", th);
        }
        try {
            hookSend(load("X.0wFj"));
            pin(load("X.0w8q"), "emit", null);
            pin(load("X.0wFt"), "emit", null);
        } catch (Throwable th) {
            StickerPacks.error("DM send hook failed", th);
        }
    }

    // ---- sending in DMs ----

    static final java.util.HashSet<Class<?>> sendClasses = new java.util.HashSet<>();
    static boolean runtimeSendChecked;

    /** The message service TikTok really uses may come from a dynamic feature module: hook it once the panel opens. */
    static void hookRuntimeSend() {
        if (runtimeSendChecked) {
            return;
        }
        runtimeSendChecked = true;
        try {
            Class<?> apiCls = load("com.ss.android.ugc.aweme.im.sticker.api.IMStickerApi");
            Object holder = apiCls.getField("LIZ").get(null);
            Method get = holder.getClass().getDeclaredMethod("LIZIZ");
            get.setAccessible(true);
            Object api = get.invoke(holder);
            Object service = apiCls.getMethod("getImStickerMessageService").invoke(api);
            if (service != null) {
                hookSend(service.getClass());
            }
        } catch (Throwable th) {
            StickerPacks.error("cannot find the DM sticker message service", th);
        }
    }

    /**
     * In a DM a sticker from a TikTok set goes out as a SetSticker (LJIILLIIL), a favourite as a StickerItem (LJIIIZ); the
     * server refuses a favourite sent the SetSticker way (no set id), which leaves the message with a "!".
     * StickerPacks.sendAsItem says which way a pack sticker goes.
     */
    static void hookSend(Class<?> cls) {
        synchronized (sendClasses) {
            if (!sendClasses.add(cls)) {
                return;
            }
        }
        Method setSend = null;
        Method favSend = null;
        for (Method m : cls.getDeclaredMethods()) {
            Class<?>[] t = m.getParameterTypes();
            if (m.getName().equals("LJIILLIIL") && t.length == 12 && t[4] == SetSticker.class) {
                setSend = m;
            } else if (m.getName().equals("LJIIIZ") && t.length == 13 && t[4] == StickerItem.class) {
                favSend = m;
            }
        }
        if (setSend == null || favSend == null || Modifier.isAbstract(setSend.getModifiers())) {
            StickerPacks.debug("no DM sticker send methods in " + cls.getName());
            return;
        }
        try {
            final Method fav = favSend;
            fav.setAccessible(true);
            final Constructor<?> extra = fav.getParameterTypes()[5].getDeclaredConstructors()[0];
            extra.setAccessible(true);
            HookBridge.hookMethod(setSend, new HookMethod() {
                @Override
                public void beforeHookedMethod(HookMethod.HookMethodParam p) {
                    Object s = p.args[4];
                    if (!(s instanceof SetSticker) || ((SetSticker) s).stickerId == null) {
                        return;
                    }
                    long id = ((SetSticker) s).stickerId.longValue();
                    JSONObject o = StickerPacks.packedSticker(id);
                    if (o == null || !StickerPacks.sendAsItem(o)) {
                        return;
                    }
                    try {
                        StickerItem item = StickerPacks.toStickerItem(o);
                        Object[] a = p.args;
                        fav.invoke(p.thisObject, a[0], a[1], a[2], a[3], item, extra.newInstance(new Object[] {null}),
                                a[5], a[6], a[7], a[8], a[9], a[10], a[11]);
                        p.setResult(null);
                        StickerPacks.debug("DM: sent pack sticker " + id + " as a favourite");
                    } catch (Throwable th) {
                        StickerPacks.error("DM: cannot send pack sticker " + id + " as a favourite", th);
                    }
                }
            });
            StickerPacks.debug("DM send hooked: " + cls.getName());
        } catch (Throwable th) {
            StickerPacks.error("cannot hook DM send in " + cls.getName(), th);
        }
    }

    /** Logs which view and listener handle each long press, to find TikTok's handler where ours does not fire. */
    static void traceLongPress() throws Exception {
        Class<?> check = Class.forName("android.view.View$CheckForLongPress");
        final Field outer = check.getDeclaredField("this$0");
        outer.setAccessible(true);
        final Field info = View.class.getDeclaredField("mListenerInfo");
        info.setAccessible(true);
        HookBridge.hookMethod(check.getDeclaredMethod("run"), new HookMethod() {
            @Override
            public void beforeHookedMethod(HookMethod.HookMethodParam p) {
                try {
                    View v = (View) outer.get(p.thisObject);
                    Object li = v != null ? info.get(v) : null;
                    Object listener = null;
                    if (li != null) {
                        Field f = li.getClass().getDeclaredField("mOnLongClickListener");
                        f.setAccessible(true);
                        listener = f.get(li);
                    }
                    StickerPacks.debug("long press: " + (v != null ? v.getClass().getName() : null) + ", listener "
                            + (listener != null ? listener.getClass().getName() : null));
                } catch (Throwable th) {
                    StickerPacks.error("long press trace", th);
                }
            }
        });
    }

    static Class<?> load(String name) throws ClassNotFoundException {
        return Class.forName(name, true, StickerPackHooks.class.getClassLoader());
    }

    /**
     * Keeps a host method interpreted for good, so calls it makes always reach our hooks even if ART would inline
     * them. A plain deoptimization lasts only until the JIT compiles the method again (the panel's long-press handler
     * runs on every touch, so that is soon); a hooked method is marked never to compile, and deoptimizing it then
     * moves its original code to the interpreter for good. The hook only logs, when given a label.
     */
    static void pin(final Class<?> cls, final String name, final String label) {
        for (Method m : cls.getDeclaredMethods()) {
            if (!m.getName().equals(name) || Modifier.isAbstract(m.getModifiers()) || Modifier.isNative(m.getModifiers())) {
                continue;
            }
            try {
                // deoptimized before the hook copies it, so the copy that runs the original starts out interpreted
                // (the order of the version that worked), and again after, for the copy itself
                HookBridge.deoptimizeMethod(m);
                final boolean[] seen = new boolean[1];
                HookBridge.hookMethod(m, new HookMethod() {
                    @Override
                    public void beforeHookedMethod(HookMethod.HookMethodParam p) {
                        if (label != null) {
                            StickerPacks.debug(label);
                        } else if (!seen[0]) {
                            seen[0] = true;
                            StickerPacks.debug("first call of " + cls.getName() + "." + name);
                        }
                    }
                });
                HookBridge.deoptimizeMethod(m);
            } catch (Throwable th) {
                StickerPacks.error("cannot pin " + cls.getName() + "." + name, th);
            }
        }
    }

    static final java.util.HashSet<Class<?>> repoClasses = new java.util.HashSet<>();

    /**
     * Our pack ids never reach a repository: getSetStickersFlow returns the pack's own flow, and "retry" on a
     * pack page (refreshSetStickers) leaves them out instead of asking the server.
     */
    static void hookRepo(Class<?> cls) {
        synchronized (repoClasses) {
            if (!repoClasses.add(cls)) {
                return;
            }
        }
        try {
            HookBridge.hookMethod(cls.getMethod("getSetStickersFlow", long.class), new HookMethod() {
                @Override
                public void beforeHookedMethod(HookMethod.HookMethodParam p) {
                    Object arg = p.args[0];
                    if (arg instanceof Long && ((Long) arg).longValue() <= StickerPacks.FIRST_ID) {
                        Object flow = StickerPacks.flow(((Long) arg).longValue());
                        if (flow != null) {
                            p.setResult(flow);
                        }
                    }
                }
            });
            StickerPacks.debug("repository hooked: " + cls.getName());
        } catch (Throwable th) {
            StickerPacks.error("cannot hook repository " + cls.getName(), th);
        }
        try {
            HookBridge.hookMethod(cls.getMethod("refreshSetStickers", List.class, String.class), new HookMethod() {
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
        } catch (Throwable th) {
            StickerPacks.error("cannot guard refresh in " + cls.getName(), th);
        }
    }

    // ---- tabs ----

    static void hookTabs() throws Exception {
        Class<?> vm = load("com.ss.android.ugc.aweme.viewmodel.StickerPanelAssemViewModel");
        Class<?> sections = load("X.0LDr");
        keyCurated = sections.getDeclaredField("CURATED_SETS").get(null);
        keySets = sections.getDeclaredField("SET_STICKERS").get(null);
        tabClass = load("X.12p9");
        rebuildTabs = vm.getDeclaredMethod("Ma3");
        config = vm.getDeclaredMethod("Na3");
        rebuildTabs.setAccessible(true);
        config.setAccessible(true);
        HookBridge.hookMethod(rebuildTabs, new TabsHook());
        pin(vm, "ab3", null);
        pin(load("Y.AgS266S0100000_28_I1"), "emit$23", null);
        pin(load("Y.AgS264S0100000_26_I1"), "emit$45", null);
        // pack pages ask the sticker repository for a set; the classes known in the base APK get the hook now,
        // the one TikTok really uses (from a dynamic feature module) when the panel first builds its tabs
        hookRepo(load("X.0Jbs"));
        hookRepo(load("X.12ly"));
        pin(load("X.12oN"), "invokeSuspend", null);
        try {
            hookSearchTab();
        } catch (Throwable th) {
            StickerPacks.error("search tab hook failed", th);
        }
        StickerPacks.debug("tab hook installed");
    }

    /** A tap on the search tab also opens the search field (l0 of the tab row's click listener is the tab). */
    static void hookSearchTab() throws Exception {
        final Class<?> click = load("Y.ACListenerS43S0201000_28_I1");
        HookBridge.hookMethod(click.getMethod("onClick", View.class), new HookMethod() {
            @Override
            public void afterHookedMethod(HookMethod.HookMethodParam p) {
                try {
                    Object tab = StickerPacks.get(p.thisObject, "l0");
                    if (!tabClass.isInstance(tab)) {
                        return;
                    }
                    StickerSetInfo info = (StickerSetInfo) StickerPacks.get(tab, "LIZIZ");
                    if (info != null && info.setId != null && info.setId.longValue() == StickerSearch.ID) {
                        Context context = ((View) p.args[0]).getContext();
                        main.post(() -> StickerSearch.open(context));
                    }
                } catch (Throwable th) {
                    StickerPacks.error("cannot open the search", th);
                }
            }
        });
        StickerPacks.debug("search tab hook installed");
    }

    static final class TabsHook extends HookMethod {
        @Override
        public void beforeHookedMethod(HookMethod.HookMethodParam p) {
            swapped.remove();
            try {
                Object vm = p.thisObject;
                synchronized (panels) {
                    if (panels.put(vm, Boolean.TRUE) == null) {
                        StickerSearch.query = "";
                    }
                }
                @SuppressWarnings("unchecked")
                Map<Object, List<Object>> map = (Map<Object, List<Object>>) StickerPacks.get(vm, "LL");
                List<?> order = (List<?>) StickerPacks.get(config.invoke(vm), "LL");
                Object target = order.contains(keyCurated) ? keyCurated : order.contains(keySets) ? keySets : null;
                if (map == null || target == null) {
                    StickerPacks.debug("tabs: no set section in " + order);
                    return;
                }
                Object repo = StickerPacks.repo();
                if (repo != null) {
                    hookRepo(repo.getClass());
                }
                hookRuntimeSend();
                List<StickerPacks.Pack> packs = StickerPacks.packs();
                Object[] saved = {map, keyCurated, map.get(keyCurated), map.containsKey(keyCurated),
                        keySets, map.get(keySets), map.containsKey(keySets)};
                ArrayList<StickerPacks.Known> seen = new ArrayList<>();
                ArrayList<Object> mine = new ArrayList<>();
                for (StickerPacks.Pack pack : packs) {
                    Object tab = tabClass.newInstance();
                    StickerPacks.set(tab, "LIZIZ", StickerPacks.toSetInfo(pack));
                    mine.add(tab);
                }
                if (StickerSearch.hasStickers()) {
                    Object tab = tabClass.newInstance();
                    StickerPacks.set(tab, "LIZIZ", StickerPacks.toSetInfo(StickerSearch.ID, k7.a("sticker_search"),
                            StickerSearch.icon()));
                    mine.add(tab);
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
                StickerPacks.cleanFavourites();
                StickerRefresh.run();
                String line = "tabs: section " + target + ", " + packs.size() + " own, " + seen.size() + " TikTok";
                if (!line.equals(lastTabs)) {
                    lastTabs = line;
                    StickerPacks.debug(line);
                }
            } catch (Throwable th) {
                StickerPacks.error("tab swap failed", th);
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
            if (rebuildTabs == null) {
                return;
            }
            ArrayList<Object> list;
            synchronized (panels) {
                list = new ArrayList<>(panels.keySet());
            }
            for (Object vm : list) {
                try {
                    rebuildTabs.invoke(vm);
                } catch (Throwable th) {
                    StickerPacks.error("panel refresh failed", th);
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
            StickerPacks.debug("add to pack tapped, sticker " + StickerPacks.stickerId(sticker));
            try {
                Object p = popup;
                if (p == null && owner != null) {
                    p = StickerPacks.get(owner, "LJJII");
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
            StickerPacks.error("cannot close popup", th);
        }
    }

    static int icon(Context context) {
        int id = 0;
        try {
            id = context.getResources().getIdentifier("icon_bookmark_collection", "raw", context.getPackageName());
        } catch (Throwable th) {
        }
        return id != 0 ? id : 0x7f01031c;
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
        Class<?> helper = load("X.12mm");
        Method show = null;
        for (Method m : helper.getDeclaredMethods()) {
            Class<?>[] types = m.getParameterTypes();
            if (m.getName().equals("LIZ") && Modifier.isStatic(m.getModifiers()) && types.length == 7
                    && types[3] == List.class) {
                show = m;
            }
        }
        if (show == null) {
            throw new NoSuchMethodException("X.12mm.LIZ(Context, View, ViewGroup, List, ...)");
        }
        itemClass = load("X.12pE");
        rowCtor = load("X.12ml").getConstructor(CharSequence.class, Integer.class,
                load("kotlin.jvm.functions.Function1"), boolean.class, load("kotlin.jvm.functions.Function0"));
        HookBridge.hookMethod(show, new PanelMenuHook());
        pin(load("X.12qj"), "LJIILIIL", null);
        pin(load("X.12mk"), "LIZ", "sticker long-press menu (0kMb)");
        StickerPacks.debug("panel menu hook installed");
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
                StringBuilder kinds = new StringBuilder();
                for (Object row : rows) {
                    Object click = StickerPacks.get(row, "LJ");
                    kinds.append(click != null ? click.getClass().getName() : "null").append(' ');
                    sticker = findSticker(click);
                    if (sticker != null) {
                        break;
                    }
                }
                StickerPacks.debug("panel menu: " + rows.size() + " rows [" + kinds.toString().trim() + "], sticker "
                        + (sticker != null ? StickerPacks.stickerId(sticker) : "not found"));
                if (sticker == null) {
                    return;
                }
                AddAction action = new AddAction(context, sticker);
                rows.add(rowCtor.newInstance(k7.a("sticker_pack_add"), Integer.valueOf(icon(context)), null, true,
                        function0(action)));
                pendingRow.set(action);
            } catch (Throwable th) {
                StickerPacks.error("cannot add the panel menu line", th);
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
                    StickerPacks.error("cannot read sticker " + o.getClass().getName(), th);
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
        Method press = load("X.12np").getDeclaredMethod("invokeSuspend", Object.class);
        Method build = load("X.0NWd").getDeclaredMethod("LIZIZ");
        lineFactory = load("X.0O3g").getDeclaredMethod("LIZJ", View.class, CharSequence.class, int.class);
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
        pin(load("X.12nq"), "onLongClick", "comment sticker long-press (0kMp)");
        HookBridge.deoptimizeMethod(press);
        StickerPacks.debug("comment menu hook installed");
    }

    /** Adds the line to the tooltip X.12np is building (its content is one line, or a vertical LinearLayout). */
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
                StickerPacks.debug("comment tooltip: sticker " + (struct != null ? struct.id : null) + " -> "
                        + (sticker != null ? "ok" : "unusable") + ", content "
                        + (content != null ? content.getClass().getName() : null));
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
                            dismiss(StickerPacks.get(owner, "LJJII"));
                        } catch (Throwable th) {
                        }
                    });
                }
                StickerPacks.set(cfg, "LJIIZILJ", box);
            } catch (Throwable th) {
                StickerPacks.error("cannot add the comment menu line", th);
            }
        }
    }
}
