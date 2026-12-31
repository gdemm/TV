package androidx.media3.exoplayer.text;

import androidx.annotation.Nullable;
import androidx.media3.common.MediaItem;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.exoplayer.source.SideloadedSubtitleSupport;

import java.util.function.Consumer;

/**
 * Compatibility shim: player that can add a sideloaded subtitle track
 * dynamically. No player in this build implements it (public ExoPlayer
 * and the bundled mpv AAR cannot), so PlayerEngine's default support
 * answer governs; the interface stays for signature compatibility.
 */
public interface SideloadedSubtitlePlayer {

    SideloadedSubtitleSupport getSubtitleAdditionSupport(boolean select);

    boolean addSubtitleTrack(MediaItem.SubtitleConfiguration subtitle, boolean select,
                             Consumer<@org.jspecify.annotations.Nullable TrackSelectionOverride> onCompleted);
}
