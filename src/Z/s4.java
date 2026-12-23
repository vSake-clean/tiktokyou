package Z;
import ni.shikatu.kotlin.enums.EnumEntriesKt;

public enum s4 {
    OFFICIAL_SELECTED,
    NO_WATERMARK_ADDRESS,
    DOWNLOAD_ADDRESS,
    NEW_DOWNLOAD_ADDRESS,
    MISC_SCENE,
    PROGRESSIVE_BITRATE,
    WEB_PROGRESSIVE,
    PLAYBACK,
    DASH,
    AUDIO;

    public static final s4 a = OFFICIAL_SELECTED;
    public static final s4 b = NO_WATERMARK_ADDRESS;
    public static final s4 c = DOWNLOAD_ADDRESS;
    public static final s4 d = NEW_DOWNLOAD_ADDRESS;
    public static final s4 e = MISC_SCENE;
    public static final s4 f = PROGRESSIVE_BITRATE;
    public static final s4 g = WEB_PROGRESSIVE;
    public static final s4 h = PLAYBACK;
    public static final s4 i = DASH;
    public static final s4 j = AUDIO;
    public static final s4[] k = values();

    static {
        EnumEntriesKt.enumEntries(k);
    }
}
