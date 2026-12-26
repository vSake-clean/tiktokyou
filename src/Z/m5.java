package Z;

import android.os.Bundle;
import android.text.TextUtils;
import com.ss.android.ugc.aweme.commerce.AwemeCommerceStruct;
import com.ss.android.ugc.aweme.feed.model.ACLCommonShare;
import com.ss.android.ugc.aweme.feed.model.AnchorCommonStruct;
import com.ss.android.ugc.aweme.feed.model.Aweme;
import com.ss.android.ugc.aweme.feed.model.AwemeRawAd;
import com.ss.android.ugc.aweme.feed.model.AwemeStatistics;
import com.ss.android.ugc.aweme.feed.model.FeedItemList;
import com.ss.android.ugc.aweme.feed.model.PaidContentInfo;
import com.ss.android.ugc.aweme.feed.model.Video;
import com.ss.android.ugc.aweme.feed.model.banner.BannerCommonStruct;
import com.ss.android.ugc.aweme.feed.model.cardinsert.CardInsertInfo;
import com.ss.android.ugc.aweme.profile.model.User;
import com.windukk.hook.HookBridge;
import com.windukk.hook.ReplaceMethod;
import com.windukk.mod.hooks.FeedHooks;
import com.windukk.mod.hooks.FlagSecureHooks;
import com.windukk.mod.hooks.FontHooks;
import com.windukk.stable.RemoteConfig;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import ni.shikatu.kotlin.Result;
import ni.shikatu.kotlin.ResultKt;
import ni.shikatu.kotlin.jvm.internal.Intrinsics;
import ni.shikatu.kotlin.ranges.RangesKt;

public abstract class m5 {
    public static volatile String a;
    public static final List b;
    public static volatile List c;
    public static volatile Field d;
    public static volatile boolean e;
    public static volatile HashSet f;

    static {
        b = Arrays.asList("save", "save_photo", "now_save", "save_no_watermark");
        c = Collections.EMPTY_LIST;
    }

    public static void a() {
        try {
            HookBridge.hookMethod(db.b.a(db.a.a(), new Class[]{String.class}), new c5());
        } catch (Throwable th) {
            Object obj = g7.a;
            g7.a(6, String.valueOf("Panel_download_bar feature-gate hook failed: %s"), th);
        }
        try {
            HookBridge.hookMethod(cb.b.a(cb.a.a(), new Class[0]), ReplaceMethod.returnConstant(Boolean.FALSE));
        } catch (Throwable th) {
            Object obj = g7.a;
            g7.a(6, String.valueOf("Share-download account-gate hook failed"), th);
        }
        try {
            HookBridge.hookMethod(Class.forName("com.ss.android.ugc.aweme.feed.model.AwemeExtKt").getMethod("isSharedStoryVisible", new Class[]{Aweme.class}), ReplaceMethod.returnConstant(Boolean.TRUE));
        } catch (Throwable th) {
            Object obj = g7.a;
            g7.a(6, String.valueOf("isSharedStoryVisible hook failed"), th);
        }
        try {
            Class action = com.windukk.mod.l0.a.a();
            Method keyMethod = com.windukk.mod.l0.b.a(action, new Class[0]);
            Method optionalMethod = null;
            try {
                optionalMethod = com.windukk.mod.l0.g.a(action, new Class[0]);
            } catch (Throwable th) {
            }
            Class optionalClass = null;
            try {
                optionalClass = Class.forName("X.0fiZ", false, w7.class.getClassLoader());
            } catch (Throwable th) {
            }
            Field items = null;
            Field secondary = null;
            Field layout = null;
            Field source = null;
            try {
                Class config = com.windukk.mod.d1.a.a();
                items = com.windukk.mod.d1.b.a(config);
                secondary = com.windukk.mod.d1.c.a(config);
                layout = com.windukk.mod.d1.d.a(config);
                source = com.windukk.mod.d1.e.a(config);
                HookBridge.hookAllConstructors(config, new com.windukk.mod.hooks.c(items, secondary, layout, source, action, keyMethod, optionalMethod));
            } catch (Throwable th) {
                Object obj = g7.a;
                g7.a(6, String.valueOf("Share-panel config hook failed"), th);
            }
            if (items != null) {
                try {
                    Class binder = com.windukk.mod.b1.a.a();
                    String bindName = com.windukk.mod.b1.b.c[0];
                    for (Method method : binder.getDeclaredMethods()) {
                        if (bindName.equals(method.getName()) && method.getParameterTypes().length == 4) {
                            HookBridge.hookMethod(method, new com.windukk.mod.hooks.g(items, secondary, layout, source, action, keyMethod, optionalMethod));
                            try {
                                HookBridge.deoptimizeMethod(method);
                            } catch (Throwable th) {
                            }
                        }
                    }
                } catch (Throwable th) {
                    Object obj = g7.a;
                    g7.a(6, String.valueOf("Share-panel binder hook failed"), th);
                }
            }
            try {
                Class adapter = com.windukk.mod.m0.c.a();
                Method bind = com.windukk.mod.m0.a.a(adapter, new Class[]{List.class});
                Field configField = com.windukk.mod.m0.b.a(adapter);
                Field optionalField = null;
                try {
                    optionalField = com.windukk.mod.m0.d.a(adapter);
                } catch (Throwable th) {
                }
                HookBridge.hookMethod(bind, new com.windukk.mod.hooks.h(optionalClass, optionalField, configField, action, keyMethod, optionalMethod));
            } catch (Throwable th) {
                Object obj = g7.a;
                g7.a(6, String.valueOf("Share-panel action adapter hook failed"), th);
            }
            try {
                Class adapter = com.windukk.mod.e1.a.a();
                Method bind = com.windukk.mod.e1.b.a(adapter, new Class[]{List.class});
                Field optionalField = null;
                try {
                    optionalField = com.windukk.mod.e1.c.a(adapter);
                } catch (Throwable th) {
                }
                HookBridge.hookMethod(bind, new com.windukk.mod.hooks.i(optionalField, source, secondary, action, keyMethod, optionalMethod));
            } catch (Throwable th) {
                Object obj = g7.a;
                g7.a(6, String.valueOf("Share-panel vertical action adapter hook failed"), th);
            }
            try {
                v9 createMethod = com.windukk.mod.c1.a;
                HookBridge.deoptimizeMethod(createMethod.a(Class.forName(createMethod.a.b), new Class[]{Bundle.class}));
            } catch (Throwable th) {
            }
        } catch (Throwable th) {
            Object obj = g7.a;
            g7.a(6, String.valueOf("Share-panel download order hook failed"), th);
        }
    }

    public static void b() {
        try {
            HookBridge.hookAllMethods(FeedItemList.class, "getAwemeList", new d5());
            HookBridge.hookAllMethods(FeedItemList.class, "setItems", new e5());
            HookBridge.hookAllMethods(FeedItemList.class, "getItems", new f5());
            HookBridge.hookAllMethods(FeedItemList.class, "setPreloadAds", new g5());
            HookBridge.hookAllMethods(FeedItemList.class, "getPreloadAds", new h5());
            HookBridge.hookAllMethods(FeedItemList.class, "setHasAd", new i5());
            HookBridge.hookAllMethods(FeedItemList.class, "isHasAd", new j5());
            HookBridge.hookAllMethods(AwemeRawAd.class, "getRollType", new k5());
            FlagSecureHooks l5Var = new FlagSecureHooks();
            x4 x4Var = new x4();
            HookBridge.hookAllMethods(AwemeCommerceStruct.class, "getMidRollType", l5Var);
            HookBridge.hookAllMethods(AwemeCommerceStruct.class, "isEnableMidRoll", x4Var);
            String[] strArr = {"getAdInfo", "getAdExtInfo", "getCommercialInfo"};
            for (int i = 0; i < 3; i++) {
                try {
                    HookBridge.hookAllMethods(Aweme.class, strArr[i], new y4());
                } catch (Throwable th) {
                }
            }
            HookBridge.hookMethod(ACLCommonShare.class.getMethod("getCode", null), new z4());
            HookBridge.hookMethod(ACLCommonShare.class.getMethod("getShowType", null), new FeedHooks());
            HookBridge.hookMethod(ACLCommonShare.class.getMethod("getTranscode", null), new b5());
            a();
            FontHooks.a();
        } catch (Exception e2) {
            String decrypt = "Exception during init";
            Object obj = g7.a;
            g7.a(6, String.valueOf(decrypt), e2);
        }
    }

    public static void a(Object config, Field itemsField, Field secondaryField, Field layoutField, Field sourceField, Class cls, Method method, Method method2) {
        if (config == null || itemsField == null) {
            return;
        }
        try {
            Object value = itemsField.get(config);
            if (!(value instanceof List) || ((List) value).isEmpty()) {
                return;
            }
            List items = (List) value;
            Object layout = layoutField != null ? layoutField.get(config) : null;
            Object source = sourceField != null ? sourceField.get(config) : null;
            Object secondaryValue = secondaryField != null ? secondaryField.get(config) : null;
            List secondary = secondaryValue instanceof List ? (List) secondaryValue : null;
            boolean vertical = false;
            if (layout instanceof Enum) {
                String name = ((Enum) layout).name();
                vertical = "VERTICAL".equals(name) || "VERTICAL_WITH_FILLMODE".equals(name);
            }
            List updated = a(items, secondary, config, secondaryField, cls, method, method2, source, vertical || a(source));
            if (updated != items) {
                itemsField.set(config, updated);
            }
        } catch (Throwable th) {
            Object obj = g7.a;
            g7.a(6, String.valueOf("Share-panel config normalize failed"), th);
        }
    }

    /**
     * Puts the save actions right after the leading (pinned) ones and adds the mod's own actions to the list.
     * {@code positions} holds the page starts of the panel; they are shifted by the same amount.
     */
    public static List a(List items, List positions, Object config, Field positionsField, Class action, Method keyMethod, Method flagMethod, Object source, boolean vertical) {
        if (items == null || items.isEmpty()) {
            return items;
        }
        int leading = 0;
        if (flagMethod != null) {
            for (Object item : items) {
                if (item == null || !action.isInstance(item)) {
                    break;
                }
                int flag = 0;
                try {
                    Object value = flagMethod.invoke(item, (Object[]) null);
                    if (value instanceof Number) {
                        flag = ((Number) value).intValue();
                    }
                } catch (Throwable th) {
                }
                if (flag == 0) {
                    break;
                }
                leading++;
            }
        }
        ArrayList moved = new ArrayList();
        ArrayList head = new ArrayList(leading);
        ArrayList saves = new ArrayList();
        ArrayList rest = new ArrayList();
        ArrayList saveIndexes = new ArrayList();
        for (int i = 0; i < items.size(); i++) {
            Object item = items.get(i);
            if (i < leading) {
                head.add(item);
                continue;
            }
            if (action.isInstance(item)) {
                Object key = null;
                try {
                    key = keyMethod.invoke(item, (Object[]) null);
                } catch (Throwable th) {
                }
                if (b.contains(key)) {
                    saves.add(item);
                    saveIndexes.add(Integer.valueOf(i));
                    continue;
                }
            }
            rest.add(item);
        }
        if (!saves.isEmpty()) {
            ArrayList ordered = new ArrayList(items.size());
            ordered.addAll(head);
            ordered.addAll(saves);
            ordered.addAll(rest);
            if (!ordered.equals(items)) {
                moved.addAll(saveIndexes);
                try {
                    for (int i = 0; i < ordered.size(); i++) {
                        items.set(i, ordered.get(i));
                    }
                } catch (UnsupportedOperationException e2) {
                    items = ordered;
                }
            }
        }
        int sizeBefore = items.size();
        int insertedAt = -1;
        try {
            boolean inLeadingRun = true;
            int afterKnown = -1;
            int afterLeading = 0;
            boolean hasInfo = false;
            boolean hasAudioBanner = false;
            Aweme aweme = null;
            Object awemeAction = null;
            Object plainAction = null;
            int next = 0;
            for (Object item : items) {
                next++;
                if (item == null || !action.isInstance(item)) {
                    continue;
                }
                Object key;
                try {
                    Result.Companion companion = Result.Companion;
                    key = ResultCompat.constructor(keyMethod.invoke(item, (Object[]) null));
                } catch (Throwable th) {
                    Result.Companion companion2 = Result.Companion;
                    key = ResultCompat.constructor(ResultKt.createFailure(th));
                }
                if (ResultCompat.isFailure(key)) {
                    key = null;
                }
                if (Intrinsics.areEqual(key, "ttmod_aweme_info")) {
                    hasInfo = true;
                }
                if (Intrinsics.areEqual(key, "ttmod_audio_banner")) {
                    hasAudioBanner = true;
                }
                pg.a.getClass();
                int flag = 0;
                if (flagMethod != null) {
                    Object value;
                    try {
                        Result.Companion companion3 = Result.Companion;
                        value = ResultCompat.constructor(flagMethod.invoke(item, (Object[]) null));
                    } catch (Throwable th) {
                        Result.Companion companion4 = Result.Companion;
                        value = ResultCompat.constructor(ResultKt.createFailure(th));
                    }
                    if (ResultCompat.isFailure(value)) {
                        value = null;
                    }
                    flag = value instanceof Number ? ((Number) value).intValue() : 0;
                }
                if (inLeadingRun) {
                    if (flag != 0) {
                        afterLeading = next;
                    } else {
                        inLeadingRun = false;
                    }
                }
                if (key instanceof String && pg.i.contains(key)) {
                    afterKnown = next;
                }
                if (flag == 0 && plainAction == null) {
                    plainAction = item;
                }
                if (aweme == null) {
                    Aweme found = pg.a(item, action, 0);
                    if (found != null) {
                        if (flag == 0) {
                            awemeAction = item;
                        }
                        aweme = found;
                    }
                }
            }
            if (aweme == null) {
                aweme = pg.a(source);
            }
            Object template = awemeAction != null ? awemeAction : plainAction;
            if (aweme != null && template != null) {
                ArrayList additions = new ArrayList(2);
                if (!hasInfo) {
                    additions.add(pg.a(action, template, aweme, vertical, false));
                }
                if (!hasAudioBanner && RemoteConfig.isFeatureEnabled("audio_banner_skip")) {
                    Video video = aweme.getVideo();
                    if ((video != null ? video.getDuration() : 0) > 0) {
                        additions.add(pg.a(action, template, aweme, vertical, true));
                    }
                }
                if (!additions.isEmpty()) {
                    int position = RangesKt.coerceIn(afterKnown >= 0 ? afterKnown : afterLeading, 0, items.size());
                    List updated;
                    try {
                        items.addAll(position, additions);
                        updated = items;
                    } catch (UnsupportedOperationException e2) {
                        updated = new ArrayList(items);
                        updated.addAll(position, additions);
                    }
                    insertedAt = position;
                    items = updated;
                }
            }
        } catch (Throwable th) {
            g7.a(6, g7.a("Aweme info action inject failed", new Object[0]), th);
        }
        int added = items.size() - sizeBefore;
        if (positions == null || positions.size() <= 1 || (moved.isEmpty() && (insertedAt < 0 || added <= 0))) {
            return items;
        }
        int size = items.size();
        ArrayList shifted = new ArrayList(positions);
        for (int i = 0; i < moved.size(); i++) {
            int from = ((Integer) moved.get(i)).intValue();
            int to = leading + i;
            if (from <= to) {
                continue;
            }
            for (int j = 0; j < shifted.size(); j++) {
                Integer start = (Integer) shifted.get(j);
                if (start != null && start.intValue() > 0 && to < start.intValue() && start.intValue() <= from) {
                    shifted.set(j, Integer.valueOf(start.intValue() + 1));
                }
            }
        }
        if (insertedAt >= 0 && added > 0) {
            boolean inclusive = insertedAt > leading;
            for (int i = 0; i < shifted.size(); i++) {
                Integer start = (Integer) shifted.get(i);
                if (start == null || start.intValue() <= 0) {
                    continue;
                }
                if (inclusive ? start.intValue() >= insertedAt : start.intValue() > insertedAt) {
                    shifted.set(i, Integer.valueOf(start.intValue() + added));
                }
            }
        }
        ArrayList valid = new ArrayList(shifted.size());
        int last = -1;
        for (Object item : shifted) {
            Integer start = (Integer) item;
            if (start == null || start.intValue() < 0 || start.intValue() >= size || start.intValue() <= last) {
                continue;
            }
            valid.add(start);
            last = start.intValue();
        }
        if (valid.isEmpty()) {
            valid.add(Integer.valueOf(0));
        }
        try {
            positions.clear();
            positions.addAll(valid);
        } catch (UnsupportedOperationException e2) {
            if (config != null && positionsField != null) {
                try {
                    positionsField.set(config, valid);
                } catch (Throwable th) {
                }
            }
        }
        return items;
    }

    public static boolean a(Object obj) {
        if (obj == null) {
            return false;
        }
        try {
            Field a2 = a((Class) obj.getClass());
            if (a2 == null) {
                return false;
            }
            Object obj2 = a2.get(obj);
            if (!(obj2 instanceof Bundle)) {
                return false;
            }
            Bundle bundle = (Bundle) obj2;
            if ("long_press".equals(bundle.getString("panel_source"))) {
                return true;
            }
            return "long_press".equals(bundle.getString("style_control_entrance"));
        } catch (Throwable th) {
            return false;
        }
    }

    public static Field a(Class<?> cls) {
        if (e) {
            return d;
        }
        while (cls != null && cls != Object.class) {
            try {
                Field declaredField = cls.getDeclaredField("extras");
                if (Bundle.class.isAssignableFrom(declaredField.getType())) {
                    declaredField.setAccessible(true);
                    d = declaredField;
                    e = true;
                    return declaredField;
                }
            } catch (NoSuchFieldException e2) {
            }
            cls = cls.getSuperclass();
        }
        return null;
    }

    public static boolean a(Aweme aweme, boolean filterContent) {
        if (aweme == null) {
            return false;
        }
        ac.a();
        if (Z.a.a(aweme) && ac.i()) {
            return true;
        }
        if (!filterContent) {
            return false;
        }
        try {
            int type = aweme.getAwemeType();
            if (type == 104 || type == 105) {
                return true;
            }
        } catch (Throwable th) {
        }
        boolean live;
        try {
            live = aweme.getLiveId() != 0 || aweme.newLiveRoomData != null || aweme.getRoomFeedCellStruct() != null || (aweme.getAuthorLive() != null && aweme.getAuthorLive().booleanValue()) || aweme.isLiveReplay() || aweme.getLiveExtraInfoStruct() != null;
        } catch (Throwable th) {
            live = false;
        }
        boolean photo;
        try {
            photo = aweme.getPhotoModeImageInfo() != null;
        } catch (Throwable th) {
            photo = false;
        }
        boolean story;
        try {
            story = aweme.getIsTikTokStory() || aweme.getUserStory() != null || aweme.getStory() != null;
        } catch (Throwable th) {
            story = false;
        }
        if (live && ac.e().c) {
            return true;
        }
        if (photo && ac.e().e) {
            return true;
        }
        if (story && ac.e().j) {
            return true;
        }
        if (ac.e().R) {
            try {
                if (aweme.getAwemeType() == 110) {
                    return true;
                }
            } catch (Throwable th) {
            }
            try {
                CardInsertInfo cardInsertInfo = aweme.getCardInsertInfo();
                if (cardInsertInfo != null && cardInsertInfo.getCardType() == 92) {
                    return true;
                }
            } catch (Throwable th) {
            }
            try {
                if (aweme.isPaidContent()) {
                    return true;
                }
            } catch (Throwable th) {
            }
            try {
                if (a(aweme.getMPaidContentInfo())) {
                    return true;
                }
            } catch (Throwable th) {
            }
            try {
                List banners = aweme.getBanners();
                if (banners != null) {
                    for (int i = 0; i < banners.size(); i++) {
                        BannerCommonStruct banner = (BannerCommonStruct) banners.get(i);
                        if (banner != null && banner.bannerKey != null && "bottom_banner_series_mini_drama".equals(banner.bannerKey.componentKey)) {
                            return true;
                        }
                    }
                }
            } catch (Throwable th) {
            }
            try {
                List anchors = aweme.getAnchors();
                if (anchors != null) {
                    for (int i = 0; i < anchors.size(); i++) {
                        AnchorCommonStruct anchor = (AnchorCommonStruct) anchors.get(i);
                        if (anchor != null) {
                            int type = anchor.getType();
                            if (type == 55 || type == 117 || type == 126 || type == 136 || type == 138) {
                                return true;
                            }
                        }
                    }
                }
            } catch (Throwable th) {
            }
        }
        long minLikes = ac.e().B;
        long minPlays = ac.e().C;
        long minCreateTime = ac.e().D;
        bc settings = ac.e();
        if (settings.T == null) {
            settings.T = new LinkedHashSet();
        }
        LinkedHashSet filterWords = settings.T;
        AwemeStatistics statistics = aweme.getStatistics();
        User author = aweme.getAuthor();
        if (author != null) {
            if (author.getFollowStatus() != 0) {
                return false;
            }
            String authorUid = author.getUid();
            if (!TextUtils.isEmpty(authorUid)) {
                String currentUid = a;
                if (TextUtils.isEmpty(currentUid)) {
                    currentUid = null;
                    try {
                        e9 e9Var = l9.a;
                        Class<?> accountClass = Class.forName("X.09UP");
                        v9 getter = l9.b;
                        Method instanceGetter = getter.a(accountClass, new Class[0]);
                        Object account;
                        boolean resolved = true;
                        if (Modifier.isStatic(instanceGetter.getModifiers())) {
                            account = instanceGetter.invoke(null, (Object[]) null);
                        } else {
                            Object holder = l9.a.a(accountClass).get(null);
                            if (holder == null) {
                                a = null;
                                account = null;
                                resolved = false;
                            } else {
                                account = getter.a(holder.getClass(), new Class[0]).invoke(holder, (Object[]) null);
                            }
                        }
                        if (resolved) {
                            if (account == null) {
                                a = null;
                            } else if (!Boolean.TRUE.equals(se.a(account.getClass(), "isLogin", new Class[0]).invoke(account, (Object[]) null))) {
                                a = null;
                            } else {
                                Object id = se.a(account.getClass(), "getCurUserId", new Class[0]).invoke(account, (Object[]) null);
                                if (id instanceof String && !((String) id).trim().isEmpty()) {
                                    currentUid = ((String) id).trim();
                                    a = currentUid;
                                } else {
                                    a = null;
                                }
                            }
                        }
                    } catch (Throwable th) {
                        Object obj = g7.a;
                        g7.a(6, String.valueOf("Failed to resolve current user uid"), th);
                    }
                }
                if (!TextUtils.isEmpty(currentUid) && TextUtils.equals(authorUid, currentUid)) {
                    return false;
                }
            }
        }
        if (statistics != null) {
            if (minLikes != 0 && minLikes > statistics.getDiggCount()) {
                return true;
            }
            if (minPlays != 0 && minPlays > statistics.getPlayCount()) {
                return true;
            }
            if (settings.maxLikes != 0 && statistics.getDiggCount() > settings.maxLikes) {
                return true;
            }
            if (settings.maxViews != 0 && statistics.getPlayCount() > settings.maxViews) {
                return true;
            }
        }
        if (minCreateTime != 0 && minCreateTime > aweme.getCreateTime()) {
            return true;
        }
        List patterns;
        if (filterWords == null || filterWords.isEmpty()) {
            f = null;
            c = Collections.EMPTY_LIST;
            patterns = c;
        } else if (f != null && f.equals(filterWords)) {
            patterns = c;
        } else {
            ArrayList compiled = new ArrayList(filterWords.size());
            for (Object wordObject : filterWords) {
                String word = (String) wordObject;
                if (word == null || word.isEmpty()) {
                    continue;
                }
                try {
                    compiled.add(Pattern.compile(word, 66));
                } catch (PatternSyntaxException e) {
                    compiled.add(Pattern.compile(Pattern.quote(word), 66));
                }
            }
            c = compiled;
            f = new HashSet(filterWords);
            patterns = compiled;
        }
        if (patterns.isEmpty()) {
            return false;
        }
        String desc;
        try {
            desc = aweme.getDesc();
        } catch (Throwable th) {
            desc = null;
        }
        String title = null;
        try {
            title = aweme.getTitle();
        } catch (Throwable th) {
        }
        if ((desc == null || desc.isEmpty()) && (title == null || title.isEmpty())) {
            return false;
        }
        for (int i = 0; i < patterns.size(); i++) {
            Pattern pattern = (Pattern) patterns.get(i);
            if (desc != null && !desc.isEmpty() && pattern.matcher(desc).find()) {
                return true;
            }
            if (title != null && !title.isEmpty() && pattern.matcher(title).find()) {
                return true;
            }
        }
        return false;
    }

    public static boolean a(PaidContentInfo paidContentInfo) {
        String episodeNumber;
        if (paidContentInfo == null) {
            return false;
        }
        if (paidContentInfo.getPaidCollectionId() > 0 || paidContentInfo.getCategory() == 1) {
            return true;
        }
        String miniDramaInfo = paidContentInfo.getMiniDramaInfo();
        if ((miniDramaInfo != null && !miniDramaInfo.isEmpty()) || paidContentInfo.getPaidContentMiniDramaInfo() != null || paidContentInfo.getMiniDramaCardInfo() != null || paidContentInfo.isLimitedFreeShortDrama() || paidContentInfo.isPaidCollectionIntro() || paidContentInfo.getShowSeriesPurchaseLabel() || Boolean.TRUE.equals(paidContentInfo.getShouldShowBottomButton())) {
            return true;
        }
        String collectionName = paidContentInfo.getCollectionName();
        return ((collectionName == null || collectionName.isEmpty()) && ((episodeNumber = paidContentInfo.getEpisodeNumber()) == null || episodeNumber.isEmpty())) ? false : true;
    }

    public static List a(List list, boolean z) {
        if (list != null && !list.isEmpty()) {
            int size = list.size();
            ArrayList arrayList = null;
            for (int i = 0; i < size; i++) {
                Aweme aweme = (Aweme) list.get(i);
                if (a(aweme, z)) {
                    if (arrayList == null) {
                        arrayList = new ArrayList(Math.max(0, size - 1));
                        for (int i2 = 0; i2 < i; i2++) {
                            arrayList.add((Aweme) list.get(i2));
                        }
                    }
                } else if (arrayList != null) {
                    arrayList.add(aweme);
                }
            }
            if (arrayList != null) {
                return arrayList;
            }
        }
        return list;
    }
}
