package com.fongmi.android.tv.player.mpv;

import androidx.media3.common.Format;
import androidx.media3.common.audio.AudioEffectParameters;
import androidx.media3.mpvplayer.MpvPlayer;
import androidx.media3.mpvplayer.audio.MpvAudioFilter;
import androidx.media3.mpvplayer.video.MpvVideoEqualizer;

import com.fongmi.android.tv.R;
import com.fongmi.android.tv.player.effect.PlayerEffect;
import com.fongmi.android.tv.player.effect.audio.AudioEffectBands;
import com.fongmi.android.tv.player.effect.audio.AudioEffectConfig;
import com.fongmi.android.tv.player.effect.video.VideoEffectProfile;
import com.fongmi.android.tv.setting.VideoSetting;

public final class MpvPlayerEffect implements PlayerEffect {

    private final MpvPlayer player;
    private boolean audioEffectError;

    private boolean previewVideoEffect;
    private boolean previewAudioEffect;

    public MpvPlayerEffect(MpvPlayer player) {
        this.player = player;
    }

    @Override
    public boolean supportsVideoEffect() {
        return player.getVideoEffectsSupport() == MpvPlayer.VIDEO_EFFECTS_SUPPORTED;
    }

    @Override
    public int getVideoEffectError() {
        return switch (player.getVideoEffectsSupport()) {
            case MpvPlayer.VIDEO_EFFECTS_SUPPORTED -> 0;
            case MpvPlayer.VIDEO_EFFECTS_UNSUPPORTED_DIRECT_DOLBY_VISION_OUTPUT -> R.string.error_video_effect_mpv_direct_output;
            default -> R.string.error_video_effect_unsupported;
        };
    }

    @Override
    public boolean supportsVideoSharpness() {
        return player.isVideoSharpnessSupported();
    }

    @Override
    public void applyVideoEffect() {
        if (supportsVideoEffect() && (previewVideoEffect || VideoSetting.isEnabled())) {
            VideoEffectProfile profile = getVideoProfile();
            player.setVideoEqualizer(MpvVideoEqualizer.create(profile.getBrightness(), profile.getContrast(), profile.getSaturation(), profile.getGamma(), profile.getHue(), profile.getSharpness()));
        } else {
            player.setVideoEqualizer(MpvVideoEqualizer.DEFAULT);
        }
    }

    @Override
    public void previewVideoEffect(boolean original) {
        if (previewVideoEffect == original) return;
        previewVideoEffect = original;
        applyVideoEffect();
    }

    @Override
    public boolean supportsAudioEffect() {
        return player.getAudioEffectsSupport() == MpvPlayer.AUDIO_EFFECTS_SUPPORTED && !audioEffectError;
    }

    @Override
    public AudioEffectBands getAudioEffectBands() {
        return AudioEffectBands.STANDARD;
    }

    @Override
    public int getAudioEffectError() {
        return switch (player.getAudioEffectsSupport()) {
            case MpvPlayer.AUDIO_EFFECTS_UNAVAILABLE -> 0;
            case MpvPlayer.AUDIO_EFFECTS_SUPPORTED -> audioEffectError ? R.string.error_audio_effect_apply : 0;
            case MpvPlayer.AUDIO_EFFECTS_UNSUPPORTED_PASSTHROUGH -> R.string.error_audio_effect_passthrough;
            default -> R.string.error_audio_effect_unsupported;
        };
    }

    @Override
    public void applyAudioEffect() {
        boolean support = player.getAudioEffectsSupport() == MpvPlayer.AUDIO_EFFECTS_SUPPORTED;
        if (support) applyAudioConfig(player.getAudioChannelCount());
        else clearAudioEffect();
    }

    public void clearAudioEffect() {
        audioEffectError = !player.setAudioFilter(MpvAudioFilter.EMPTY);
    }

    @Override
    public void previewAudioEffect(boolean original) {
        if (previewAudioEffect == original) return;
        previewAudioEffect = original;
        applyAudioEffect();
    }

    private VideoEffectProfile getVideoProfile() {
        return previewVideoEffect ? VideoEffectProfile.off() : VideoSetting.getAppliedProfile();
    }

    private AudioEffectParameters getAudioConfig(int channelCount) {
        return previewAudioEffect ? AudioEffectParameters.DEFAULT : AudioEffectConfig.from(getAudioEffectBands(), channelCount);
    }

    private void applyAudioConfig(int channelCount) {
        if (channelCount == Format.NO_VALUE) return;
        AudioEffectParameters config = getAudioConfig(channelCount);
        audioEffectError = !player.setAudioFilter(toMpvAudioFilter(config));
    }

    /**
     * Bundled mpv AAR takes an ffmpeg-style audio filter graph instead
     * of AudioEffectParameters. Equalizer bands and preamp/boost gain
     * map directly; stability/loudness/balance/channel-mode have no
     * verified mapping here and degrade to no-op in this build.
     */
    private static MpvAudioFilter toMpvAudioFilter(AudioEffectParameters config) {
        if (config.equals(AudioEffectParameters.DEFAULT)) return MpvAudioFilter.EMPTY;
        MpvAudioFilter.Builder builder = new MpvAudioFilter.Builder();
        int bands = Math.min(config.equalizerFrequencies.length, config.equalizerLevels.length);
        for (int i = 0; i < bands; i++) {
            double gainDb = config.equalizerLevels[i] / 100.0;
            if (gainDb != 0) builder.addEqualizer("equalizer", config.equalizerFrequencies[i], gainDb);
        }
        double volumeDb = (config.preampMillibels + config.boostMillibels) / 100.0;
        if (volumeDb != 0) builder.addVolume("volume", volumeDb);
        return builder.build();
    }
}
