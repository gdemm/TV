package androidx.media3.common.util;

import androidx.annotation.Nullable;
import androidx.media3.common.MediaItem;

/**
 * Compatibility shim: HLS SAMPLE-AES key/IV carrier from the private
 * media3 variant. Public media3 cannot decrypt SAMPLE-AES segments
 * with an out-of-band key, so {@link #withKeyAndIv} drops the config
 * and such streams play (or fail) exactly as they did before the
 * upstream feature landed; the key/IV are still parsed and carried
 * through the app so a future native batch can wire them up.
 */
@UnstableApi
public final class HlsSampleAesConfig {

    @Nullable private final byte[] key;
    @Nullable private final byte[] iv;

    public HlsSampleAesConfig(@Nullable byte[] key, @Nullable byte[] iv) {
        this.key = key;
        this.iv = iv;
    }

    @Nullable
    public byte[] getKey() {
        return key;
    }

    @Nullable
    public byte[] getIv() {
        return iv;
    }

    public static MediaItem.RequestMetadata withKeyAndIv(
            MediaItem.RequestMetadata metadata, @Nullable byte[] key, @Nullable byte[] iv) {
        return metadata;
    }
}
