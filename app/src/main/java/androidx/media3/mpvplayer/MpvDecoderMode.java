package androidx.media3.mpvplayer;

import androidx.annotation.Nullable;
import androidx.media3.common.C;
import androidx.media3.common.DecoderMode;

import java.util.List;

/**
 * Compatibility shim: mpv-side decoder mode, mirroring
 * {@link DecoderMode}. The bundled mpv AAR predates this type and
 * only exposes a hardware-decode toggle, so supported modes are
 * AUTO/HARDWARE/SOFTWARE (FFMPEG audio decoding is not available
 * through the old AAR); PlayerSetting hides unsupported modes.
 */
public enum MpvDecoderMode {
    AUTO,
    HARDWARE,
    SOFTWARE,
    FFMPEG;

    public static List<DecoderMode> getSupportedModes(@C.TrackType int trackType) {
        return trackType == C.TRACK_TYPE_AUDIO || trackType == C.TRACK_TYPE_VIDEO
                ? List.of(DecoderMode.AUTO, DecoderMode.HARDWARE, DecoderMode.SOFTWARE)
                : List.of();
    }

    public static MpvDecoderMode fromCommonDecoderMode(@Nullable DecoderMode mode) {
        if (mode == null) return AUTO;
        return switch (mode) {
            case AUTO -> AUTO;
            case HARDWARE -> HARDWARE;
            case SOFTWARE -> SOFTWARE;
            case FFMPEG -> FFMPEG;
        };
    }

    public DecoderMode toCommonDecoderMode() {
        return switch (this) {
            case AUTO -> DecoderMode.AUTO;
            case HARDWARE -> DecoderMode.HARDWARE;
            case SOFTWARE -> DecoderMode.SOFTWARE;
            case FFMPEG -> DecoderMode.FFMPEG;
        };
    }
}
