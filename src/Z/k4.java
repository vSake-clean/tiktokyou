package Z;
import ni.shikatu.kotlin.enums.EnumEntriesKt;

public enum k4 {
    SHOWN,
    SCHEDULED,
    UNAVAILABLE;

    public static final k4 a = SHOWN;
    public static final k4 b = SCHEDULED;
    public static final k4 c = UNAVAILABLE;
    public static final k4[] d = values();

    static {
        EnumEntriesKt.enumEntries(d);
    }
}
