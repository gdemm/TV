package androidx.media3.mpvplayer;

import com.google.common.util.concurrent.ListenableFuture;

/**
 * Compatibility shim replacing the private variant's
 * MpvPlayer.AudioPassthroughChange. The bundled mpv AAR applies
 * passthrough only from its build-time config, so no pending change
 * is ever reported in this build (PlayerManager returns null); the
 * type keeps the panel code's shape.
 */
public final class AudioPassthroughChange {

    public final boolean enabled;
    public final ListenableFuture<Void> result;

    public AudioPassthroughChange(boolean enabled, ListenableFuture<Void> result) {
        this.enabled = enabled;
        this.result = result;
    }
}
