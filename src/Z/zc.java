package Z;
import ni.shikatu.kotlin.enums.EnumEntriesKt;

public enum zc {
    VERIFIED_ORIGINAL,
    SERVER_DOWNLOAD,
    TRANSCODED_PLAYBACK,
    UNKNOWN;

    public static final zc a = VERIFIED_ORIGINAL;
    public static final zc b = SERVER_DOWNLOAD;
    public static final zc c = TRANSCODED_PLAYBACK;
    public static final zc d = UNKNOWN;
    public static final zc[] e = values();

    static {
        EnumEntriesKt.enumEntries(e);
    }
}
