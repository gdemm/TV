package androidx.media3.mpvplayer;

/**
 * Compatibility shim replacing the private variant's
 * MpvPlayer.VideoOutputOption (the bundled mpv AAR has no such nested
 * type and cannot switch video output at runtime). The options still
 * name the persisted OutputSetting switches; changing one now takes
 * effect on the next mpv engine rebuild, and the settings panel hides
 * the live-switch rows in this build.
 */
public enum VideoOutputOption {
    GPU_NEXT,
    VULKAN,
    DIRECT_MEDIACODEC
}
