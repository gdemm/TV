package androidx.media3.common;

/**
 * Compatibility shim: chapter navigation over the private variant's
 * Player chapter list. Public media3 Player exposes no chapters, so
 * every operation reports unavailable and callers (ExoCommand "chapter")
 * surface UNAVAILABLE instead of seeking. Chapter dialog stays empty
 * (PlayerManager returns no chapters in this build).
 */
public final class ChapterNavigation {

    private ChapterNavigation() {
    }

    public static int getSelectedIndex(Player player) {
        return C.INDEX_UNSET;
    }

    public static boolean step(Player player, boolean forward, long restartThresholdMs) {
        return false;
    }

    public static boolean selectIndex(Player player, int index) {
        return false;
    }
}
