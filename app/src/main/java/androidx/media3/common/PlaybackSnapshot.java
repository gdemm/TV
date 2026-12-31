package androidx.media3.common;

import androidx.annotation.Nullable;
import androidx.media3.common.text.SubtitleOffsets;

import java.util.function.Consumer;

/**
 * Compatibility shim replacing the private variant's
 * PlayerTransferState.PlaybackSnapshot (public PlayerTransferState has
 * no such nested type). Captures the playback settings PlayerManager
 * carries across an engine rebuild / source restart using only public
 * Player APIs: playWhenReady is handled by the caller, here we keep
 * repeat/shuffle/speed/volume/track-selection parameters and subtitle
 * offsets. ISO edition selection is not available in the public build,
 * so {@link #getEditionForRestart} always returns null (the BD-J/ISO
 * navigation stack is already degraded elsewhere).
 */
public final class PlaybackSnapshot {

    public final long sourcePositionMs;
    private final boolean live;
    private final int repeatMode;
    private final boolean shuffleModeEnabled;
    private final PlaybackParameters playbackParameters;
    private final float volume;
    private final TrackSelectionParameters trackSelectionParameters;
    @Nullable
    private final SubtitleOffsets subtitleOffsets;

    private PlaybackSnapshot(long sourcePositionMs, boolean live, int repeatMode,
                             boolean shuffleModeEnabled, PlaybackParameters playbackParameters,
                             float volume, TrackSelectionParameters trackSelectionParameters,
                             @Nullable SubtitleOffsets subtitleOffsets) {
        this.sourcePositionMs = sourcePositionMs;
        this.live = live;
        this.repeatMode = repeatMode;
        this.shuffleModeEnabled = shuffleModeEnabled;
        this.playbackParameters = playbackParameters;
        this.volume = volume;
        this.trackSelectionParameters = trackSelectionParameters;
        this.subtitleOffsets = subtitleOffsets;
    }

    public static PlaybackSnapshot fromPlayer(Player player, long positionMs,
                                              @Nullable SubtitleOffsets subtitleOffsets) {
        return new PlaybackSnapshot(
                positionMs,
                player.isCurrentMediaItemLive(),
                player.getRepeatMode(),
                player.getShuffleModeEnabled(),
                player.getPlaybackParameters(),
                player.isCommandAvailable(Player.COMMAND_GET_VOLUME) ? player.getVolume() : 1f,
                player.getTrackSelectionParameters(),
                subtitleOffsets);
    }

    /**
     * Resume position for a source restart. For live media when the
     * caller allows the live default, returns {@link C#TIME_UNSET} so
     * the new source starts at the live edge instead of a stale offset.
     */
    public long getResumePositionMs(boolean useLiveDefaultPosition) {
        if (useLiveDefaultPosition && live) return C.TIME_UNSET;
        return Math.max(0, sourcePositionMs);
    }

    @Nullable
    public MediaEdition getEditionForRestart(boolean engineChanged) {
        return null;
    }

    public void applySettingsTo(Player player,
                                @Nullable Consumer<SubtitleOffsets> subtitleOffsetsApplier) {
        if (player.isCommandAvailable(Player.COMMAND_SET_REPEAT_MODE)) {
            player.setRepeatMode(repeatMode);
        }
        if (player.isCommandAvailable(Player.COMMAND_SET_SHUFFLE_MODE)) {
            player.setShuffleModeEnabled(shuffleModeEnabled);
        }
        if (player.isCommandAvailable(Player.COMMAND_SET_SPEED_AND_PITCH)) {
            player.setPlaybackParameters(playbackParameters);
        }
        if (player.isCommandAvailable(Player.COMMAND_SET_VOLUME)) {
            player.setVolume(volume);
        }
        if (player.isCommandAvailable(Player.COMMAND_SET_TRACK_SELECTION_PARAMETERS)) {
            player.setTrackSelectionParameters(trackSelectionParameters);
        }
        if (subtitleOffsets != null && subtitleOffsetsApplier != null) {
            subtitleOffsetsApplier.accept(subtitleOffsets);
        }
    }
}
