package Z;
import ni.shikatu.kotlin.enums.EnumEntries;
import ni.shikatu.kotlin.enums.EnumEntriesKt;

public enum ym {
    POSTS("profile_tab_public_post", "profile_cleanup_posts", "profile_cleanup_delete"),
    LIKES("profile_tab_like", "profile_cleanup_likes", "profile_cleanup_unlike"),
    REPOSTS("profile_tab_repost", "profile_cleanup_reposts", "profile_cleanup_unrepost"),
    FAVORITES("profile_tab_favorite", "profile_cleanup_favorites", "profile_cleanup_unfavorite");

    public static final ym d = POSTS;
    public static final ym e = FAVORITES;
    public static final ym[] f = values();
    public static final EnumEntries g = EnumEntriesKt.enumEntries(f);
    public final String a;
    public final String b;
    public final String c;

    ym(String str2, String str3, String str4) {
        this.a = str2;
        this.b = str3;
        this.c = str4;
    }
}
