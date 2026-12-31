package androidx.media3.exoplayer;

import androidx.media3.common.PlaybackException;

/**
 * Compatibility shim: recovery from falling behind the live window.
 * The private variant re-syncs to the live edge inside the player;
 * with public media3 the equivalent is seek-to-default-position plus
 * prepare, which restarts at the live edge for live media. Only
 * ERROR_CODE_BEHIND_LIVE_WINDOW is recoverable this way.
 */
public final class LiveWindowRecovery {

    private LiveWindowRecovery() {
    }

    public static boolean maybeRecover(ExoPlayer player, PlaybackException error) {
        if (error == null || error.errorCode != PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
            return false;
        }
        if (!player.isCurrentMediaItemLive()) return false;
        player.seekToDefaultPosition();
        player.prepare();
        return true;
    }
}
