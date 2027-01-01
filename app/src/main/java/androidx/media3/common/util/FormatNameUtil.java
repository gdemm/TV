package androidx.media3.common.util;

import androidx.annotation.Nullable;
import androidx.media3.common.Format;
import androidx.media3.common.MimeTypes;

/**
 * Compatibility shim: friendly codec display name from the private
 * media3 variant, reimplemented over the public {@link Format} fields.
 */
@UnstableApi
public final class FormatNameUtil {

    private FormatNameUtil() {
    }

    public static String getSampleMimeTypeDisplayName(@Nullable Format format) {
        if (format == null) return "";
        String mime = format.sampleMimeType;
        if (mime == null) return format.codecs == null ? "" : format.codecs;
        return switch (mime) {
            case MimeTypes.VIDEO_H264 -> "H.264";
            case MimeTypes.VIDEO_H265 -> "H.265";
            case MimeTypes.VIDEO_VP8 -> "VP8";
            case MimeTypes.VIDEO_VP9 -> "VP9";
            case MimeTypes.VIDEO_AV1 -> "AV1";
            case MimeTypes.VIDEO_MP4V -> "MPEG-4";
            case MimeTypes.VIDEO_MPEG2 -> "MPEG-2";
            case MimeTypes.VIDEO_H263 -> "H.263";
            case MimeTypes.AUDIO_AAC -> "AAC";
            case MimeTypes.AUDIO_MPEG -> "MP3";
            case MimeTypes.AUDIO_OPUS -> "Opus";
            case MimeTypes.AUDIO_VORBIS -> "Vorbis";
            case MimeTypes.AUDIO_FLAC -> "FLAC";
            case MimeTypes.AUDIO_AC3 -> "AC-3";
            case MimeTypes.AUDIO_E_AC3 -> "E-AC-3";
            case MimeTypes.AUDIO_DTS -> "DTS";
            case MimeTypes.AUDIO_TRUEHD -> "TrueHD";
            case MimeTypes.AUDIO_RAW -> "PCM";
            default -> mime;
        };
    }
}
