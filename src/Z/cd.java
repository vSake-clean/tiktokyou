package Z;
import ni.shikatu.kotlin.enums.EnumEntriesKt;

public enum cd {
    UP_TO_DATE,
    OTA_AVAILABLE,
    OTA_INSTALLED,
    APK_AVAILABLE,
    FAILED;

    public static final cd a = UP_TO_DATE;
    public static final cd f = OTA_AVAILABLE;
    public static final cd b = OTA_INSTALLED;
    public static final cd c = APK_AVAILABLE;
    public static final cd d = FAILED;
    public static final cd[] e = values();

    static {
        EnumEntriesKt.enumEntries(e);
    }
}
