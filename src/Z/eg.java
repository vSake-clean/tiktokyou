package Z;
import ni.shikatu.kotlin.enums.EnumEntriesKt;

public enum eg {
    SUCCESS,
    FAILURE,
    CANCEL;

    public static final eg a = SUCCESS;
    public static final eg b = FAILURE;
    public static final eg c = CANCEL;
    public static final eg[] d = values();

    static {
        EnumEntriesKt.enumEntries(d);
    }
}
