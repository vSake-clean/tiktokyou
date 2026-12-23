package Z;
import ni.shikatu.kotlin.enums.EnumEntriesKt;

public enum ci {
    MUXED,
    VIDEO_ONLY,
    AUDIO_ONLY,
    DASH_VIDEO_AUDIO;

    public static final ci a = MUXED;
    public static final ci b = AUDIO_ONLY;
    public static final ci c = DASH_VIDEO_AUDIO;
    public static final ci[] d = values();

    static {
        EnumEntriesKt.enumEntries(d);
    }
}
