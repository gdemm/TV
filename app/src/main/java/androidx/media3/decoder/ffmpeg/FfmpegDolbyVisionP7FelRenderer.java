package androidx.media3.decoder.ffmpeg;

import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;

/**
 * Compatibility shim: private-variant Dolby Vision P7 FEL renderer.
 * Without the native renderer there is no in-place Vulkan switch, so
 * {@link #maybeSetVulkanEnabled} always declines and the caller falls
 * back to restarting playback with the new setting.
 */
@UnstableApi
public final class FfmpegDolbyVisionP7FelRenderer {

    private FfmpegDolbyVisionP7FelRenderer() {
    }

    public static boolean maybeSetVulkanEnabled(ExoPlayer player, boolean enabled) {
        return false;
    }
}
