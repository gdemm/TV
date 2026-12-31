package androidx.media3.exoplayer.source;

/**
 * Compatibility shim replacing the private variant's
 * MediaSource.SideloadedSubtitleSupport (public MediaSource has no
 * such nested type). Constant names are exactly what PlayerManager
 * switches on. This build reports MEDIA_ITEM_CONFIGURATION: adding a
 * subtitle restarts the current item with the subtitle in its
 * MediaItem configuration, which public media3 supports; dynamic
 * track addition (and translated-subtitle publication that requires
 * it) is unavailable.
 */
public enum SideloadedSubtitleSupport {
    UNAVAILABLE,
    MEDIA_ITEM_CONFIGURATION,
    DYNAMIC_ADDITION
}
