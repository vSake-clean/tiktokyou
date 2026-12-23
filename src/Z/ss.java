package Z;
import ni.shikatu.kotlin.enums.EnumEntries;
import ni.shikatu.kotlin.enums.EnumEntriesKt;

public enum ss {
    HOOKS("hooks", "remote_all_hooks"),
    REGION("region_spoof", "region_spoof"),
    FEED("feed", "remote_feed"),
    CAPTIONS("caption_ad_skip", "remote_captions"),
    AUDIO("audio_banner_skip", "remote_audio"),
    ADS("hide_ads", "hide_ads"),
    SEARCH("search_cleanup", "remote_search"),
    DOWNLOADS("downloads", "remote_downloads"),
    PHOTOS("save_photo", "remote_photos"),
    STICKERS("comment_sticker_download", "remote_stickers"),
    HIDE_UI("ui_hide", "ui_hide_section"),
    STREAK("auto_streak", "settings_streak"),
    GHOST("ghost_mode", "ghost_mode"),
    DELETED("unsent_messages", "deleted_messages"),
    DM_FEED("dm_feed", "dm_feed_tab"),
    PROFILE("profile_cleanup", "remote_profile"),
    BLOCK("profile_block_bypass", "remote_profile_block"),
    BADGES("badges", "remote_badges"),
    CONFIG("config_hooks", "remote_config_hooks");

    public static final ss d = HOOKS;
    public static final ss e = REGION;
    public static final ss f = FEED;
    public static final ss g = CAPTIONS;
    public static final ss h = AUDIO;
    public static final ss i = DOWNLOADS;
    public static final ss j = HIDE_UI;
    public static final ss k = STREAK;
    public static final ss l = GHOST;
    public static final ss m = DELETED;
    public static final ss p = DM_FEED;
    public static final ss[] n = values();
    public static final EnumEntries o = EnumEntriesKt.enumEntries(n);
    public static final rs c;
    public final String a;
    public final String b;

    static {
        c = new rs();
    }

    ss(String str2, String str3) {
        this.a = str2;
        this.b = str3;
    }
}
