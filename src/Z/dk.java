package Z;
import ni.shikatu.kotlin.enums.EnumEntriesKt;

public enum dk {
    CONFIRMED_CLEAN,
    KNOWN_WATERMARKED,
    POST_PROCESS_REQUIRED,
    UNKNOWN;

    public static final dk a = CONFIRMED_CLEAN;
    public static final dk b = KNOWN_WATERMARKED;
    public static final dk c = UNKNOWN;
    public static final dk[] d = values();

    static {
        EnumEntriesKt.enumEntries(d);
    }
}
