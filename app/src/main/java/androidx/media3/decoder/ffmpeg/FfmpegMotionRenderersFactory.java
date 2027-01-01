package androidx.media3.decoder.ffmpeg;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.exoplayer.DecoderManager;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.audio.AudioSink;
import androidx.media3.exoplayer.audio.DefaultAudioSink;
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector;
import androidx.media3.exoplayer.text.TextOutput;

/**
 * Compatibility shim: renderers factory that adds the ffmpeg motion
 * interpolation renderer in the private media3 variant.
 *
 * <p>Degraded: without the native libffmpeg renderer this is a plain public
 * {@link DefaultRenderersFactory}; the motion parameters are recorded but
 * interpolation does not take effect (see
 * {@link FfmpegMotionInterpolationController}). The private-variant setters
 * the app calls ({@link #setDecoderManager}, {@link #setEnableRuntimeUpdates},
 * {@link #setEnableSurfaceControlFrameRetention},
 * {@link #setAudioPassthroughEnabled}, {@link #setDolbyVisionOutputPolicy})
 * are accepted and stored so call sites compile and keep their intent for a
 * future batch; decoder-mode switching, runtime renderer updates, surface
 * frame retention, audio passthrough and Dolby Vision policy through this
 * factory are no-ops until the exoplayer batch wires them to public APIs.
 *
 * <p>待 Actions 驗證: that none of those setters already exist as final
 * methods on the public {@link DefaultRenderersFactory} (which would make
 * these definitions illegal overrides), and that
 * {@code experimentalSetEnableMediaCodecVideoRendererPrewarming(boolean)}
 * is inherited from it as the call site expects.
 */
@UnstableApi
public class FfmpegMotionRenderersFactory extends DefaultRenderersFactory {

    private final int motionFps;
    private final int motionHeightLimit;
    private final boolean motionEnabled;

    @Nullable
    private DecoderManager decoderManager;
    private boolean enableRuntimeUpdates;
    private boolean enableSurfaceControlFrameRetention;
    private boolean audioPassthroughEnabled;
    private int dolbyVisionOutputPolicy;

    public FfmpegMotionRenderersFactory(Context context, int motionFps, int motionHeightLimit, boolean motionEnabled) {
        super(context);
        this.motionFps = motionFps;
        this.motionHeightLimit = motionHeightLimit;
        this.motionEnabled = motionEnabled;
    }

    public int getMotionFps() {
        return motionFps;
    }

    public int getMotionHeightLimit() {
        return motionHeightLimit;
    }

    public boolean isMotionEnabled() {
        return motionEnabled;
    }

    public void setDecoderManager(@Nullable DecoderManager decoderManager) {
        this.decoderManager = decoderManager;
        // Wire the manager's hardware/software codec filter into the public
        // renderers factory so decoder-mode switching takes effect for
        // subsequently created MediaCodec renderers. 待 Actions 驗證:
        // setMediaCodecSelector signature on public DefaultRenderersFactory.
        setMediaCodecSelector(decoderManager != null
                ? decoderManager.createMediaCodecSelector()
                : MediaCodecSelector.DEFAULT);
    }

    @Nullable
    public DecoderManager getDecoderManager() {
        return decoderManager;
    }

    public FfmpegMotionRenderersFactory setEnableRuntimeUpdates(boolean enableRuntimeUpdates) {
        this.enableRuntimeUpdates = enableRuntimeUpdates;
        return this;
    }

    public boolean isEnableRuntimeUpdates() {
        return enableRuntimeUpdates;
    }

    public void setEnableSurfaceControlFrameRetention(boolean enableSurfaceControlFrameRetention) {
        this.enableSurfaceControlFrameRetention = enableSurfaceControlFrameRetention;
    }

    public boolean isEnableSurfaceControlFrameRetention() {
        return enableSurfaceControlFrameRetention;
    }

    public void setAudioPassthroughEnabled(boolean audioPassthroughEnabled) {
        this.audioPassthroughEnabled = audioPassthroughEnabled;
    }

    public boolean isAudioPassthroughEnabled() {
        return audioPassthroughEnabled;
    }

    public void setDolbyVisionOutputPolicy(int dolbyVisionOutputPolicy) {
        this.dolbyVisionOutputPolicy = dolbyVisionOutputPolicy;
    }

    public int getDolbyVisionOutputPolicy() {
        return dolbyVisionOutputPolicy;
    }

    @Nullable private AudioProcessor[] audioProcessors;
    @Nullable private TextOutput secondaryTextOutput;
    private boolean enableAudioDecoderFallback;
    private boolean dolbyVisionHdr10PlusConversion;
    private boolean dolbyVisionP7Fel;

    public FfmpegMotionRenderersFactory setSecondaryTextOutput(
            @Nullable TextOutput secondaryTextOutput) {
        this.secondaryTextOutput = secondaryTextOutput;
        return this;
    }

    @Nullable
    public TextOutput getSecondaryTextOutput() {
        return secondaryTextOutput;
    }

    public FfmpegMotionRenderersFactory setAudioProcessors(AudioProcessor... processors) {
        this.audioProcessors = processors;
        return this;
    }

    @Override
    protected AudioSink buildAudioSink(Context context, boolean enableFloatOutput,
                                       boolean enableAudioTrackPlaybackParams) {
        if (audioProcessors == null || audioProcessors.length == 0) {
            return super.buildAudioSink(context, enableFloatOutput,
                    enableAudioTrackPlaybackParams);
        }
        return new DefaultAudioSink.Builder(context)
                .setAudioProcessors(audioProcessors)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .build();
    }

    public void setEnableAudioDecoderFallback(boolean enabled) {
        this.enableAudioDecoderFallback = enabled;
    }

    public boolean isEnableAudioDecoderFallback() {
        return enableAudioDecoderFallback;
    }

    public void experimentalSetEnableDolbyVisionHdr10PlusConversion(boolean enabled) {
        this.dolbyVisionHdr10PlusConversion = enabled;
    }

    public void experimentalSetEnableDolbyVisionP7Fel(boolean enabled) {
        this.dolbyVisionP7Fel = enabled;
    }

    private boolean vulkanEnabled;
    private boolean enableOpenGlSdrOutput;

    /** Stored only: public renderers have no Vulkan/OpenGL-SDR switch. */
    public void setVulkanEnabled(boolean vulkanEnabled) {
        this.vulkanEnabled = vulkanEnabled;
    }

    public boolean isVulkanEnabled() {
        return vulkanEnabled;
    }

    public void setEnableOpenGlSdrOutput(boolean enableOpenGlSdrOutput) {
        this.enableOpenGlSdrOutput = enableOpenGlSdrOutput;
    }

    public boolean isEnableOpenGlSdrOutput() {
        return enableOpenGlSdrOutput;
    }
}
