package androidx.media3.exoplayer.libass;

import androidx.annotation.Nullable;
import androidx.media3.common.Format;
import androidx.media3.common.MediaItem;
import androidx.media3.datasource.DataSource;
import androidx.media3.exoplayer.Renderer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.text.SubtitleTranscript;
import androidx.media3.exoplayer.text.SubtitleTranscriptParserFactory;
import androidx.media3.exoplayer.text.SubtitleTranscriptSession;
import androidx.media3.extractor.ExtractorsFactory;
import androidx.media3.extractor.text.SubtitleParser;

import java.util.function.Function;

/**
 * Compatibility shim: libass playback session without native libass.
 *
 * <p>Downgrade contract: {@link #isAvailable()} always returns false,
 * so the app takes its non-libass branches everywhere it checks —
 * ExoMediaSourceFactory parses sidecar subtitles with
 * {@link SubtitleTranscriptParserFactory} (public SSA parser: ASS text
 * shows, but styled/positioned/karaoke ASS rendering is lost) and
 * ExoUtil does not add a libass clock renderer. Style-related setters
 * (position fraction, font scale) are stored so the ui.libass batch can
 * read them back and apply what plain cue rendering supports, but they
 * do not produce libass bitmap output.
 *
 * <p>{@link #createMediaComponentsForSource} is still implemented
 * faithfully (pass-through extractors factory + transcript parser
 * factory + external-subtitle replacement delegation) so callers that
 * do not gate on {@link #isAvailable()} keep working.
 */
public final class LibassPlaybackSession implements AutoCloseable {

    private final LibassConfiguration configuration;
    @Nullable
    private MediaItem preloadMediaItem;
    private float bottomPositionFraction;
    private float secondaryBottomPositionFraction;
    private float fontScale = 1f;
    private boolean fontScaleForced;
    private boolean closed;

    public LibassPlaybackSession(LibassConfiguration configuration) {
        this.configuration = configuration;
    }

    /** Always false in the hybrid build: no native libass is bundled. */
    public boolean isAvailable() {
        return false;
    }

    public LibassConfiguration getConfiguration() {
        return configuration;
    }

    public synchronized void setPreloadMediaItem(@Nullable MediaItem mediaItem) {
        preloadMediaItem = mediaItem;
    }

    @Nullable
    public synchronized MediaItem getPreloadMediaItem() {
        return preloadMediaItem;
    }

    public void setBottomPositionFraction(float fraction) {
        bottomPositionFraction = fraction;
    }

    public float getBottomPositionFraction() {
        return bottomPositionFraction;
    }

    public void setSecondaryBottomPositionFraction(float fraction) {
        secondaryBottomPositionFraction = fraction;
    }

    public float getSecondaryBottomPositionFraction() {
        return secondaryBottomPositionFraction;
    }

    public void setFontScale(float scale, boolean forced) {
        fontScale = scale;
        fontScaleForced = forced;
    }

    public float getFontScale() {
        return fontScale;
    }

    public boolean isFontScaleForced() {
        return fontScaleForced;
    }

    /**
     * Media components for one source. Without libass the extractors
     * factory passes through unchanged and subtitle parsing is the
     * transcript-capturing public parser factory.
     */
    public MediaComponents createMediaComponentsForSource(ExtractorsFactory extractorsFactory,
                                                          SubtitleTranscript transcript) {
        return new MediaComponents(extractorsFactory,
                new SubtitleTranscriptParserFactory(transcript), transcript);
    }

    /**
     * Factories handed to the caller's source creator. Without libass
     * this is a plain DefaultMediaSourceFactory wired with the
     * transcript-capturing subtitle parser factory, so sidecar
     * subtitles parse with public media3 behavior and cues are still
     * captured for the content panel / translation timing.
     */
    public interface SourceFactory {
        DefaultMediaSourceFactory create(DataSource.Factory dataSourceFactory);
    }

    /**
     * Creates the media source for one item: builds the transcript,
     * lets the caller create the configured source from
     * {@link SourceFactory}, then binds the transcript to the session
     * so subtitle content lookups find it.
     */
    public MediaSource createMediaSource(MediaItem mediaItem,
                                         ExtractorsFactory extractorsFactory,
                                         SubtitleTranscriptSession subtitleTranscriptSession,
                                         Function<SourceFactory, MediaSource> sourceCreator) {
        SubtitleTranscript transcript = new SubtitleTranscript(mediaItem);
        MediaComponents components = createMediaComponentsForSource(extractorsFactory, transcript);
        SourceFactory factories = dataSourceFactory -> new DefaultMediaSourceFactory(
                dataSourceFactory, components.extractorsFactory, components.subtitleParserFactory);
        MediaSource source = sourceCreator.apply(factories);
        return subtitleTranscriptSession == null
                ? source
                : subtitleTranscriptSession.bindToSource(source, transcript);
    }

    /**
     * Clock renderer driving libass frame rendering. Only added by
     * ExoUtil when {@link #isAvailable()} is true, which never happens
     * in this shim, so this returns null.
     */
    @Nullable
    public Renderer createClockRenderer() {
        return null;
    }

    public boolean isClosed() {
        return closed;
    }

    @Override
    public void close() {
        closed = true;
        synchronized (this) {
            preloadMediaItem = null;
        }
    }

    /** Extractors/parser components plus sideloaded-subtitle callbacks. */
    public static final class MediaComponents {

        public final ExtractorsFactory extractorsFactory;
        public final SubtitleParser.Factory subtitleParserFactory;
        @Nullable
        private final SubtitleTranscript transcript;

        public MediaComponents(ExtractorsFactory extractorsFactory,
                               SubtitleParser.Factory subtitleParserFactory,
                               @Nullable SubtitleTranscript transcript) {
            this.extractorsFactory = extractorsFactory;
            this.subtitleParserFactory = subtitleParserFactory;
            this.transcript = transcript;
        }

        public boolean replaceExternalSubtitle(MediaItem.SubtitleConfiguration oldConfig,
                                               MediaItem.SubtitleConfiguration newConfig) {
            return transcript != null && transcript.replaceExternalSubtitle(oldConfig, newConfig);
        }

        public boolean replaceExternalSubtitle(Format format,
                                               MediaItem.SubtitleConfiguration oldConfig,
                                               MediaItem.SubtitleConfiguration newConfig) {
            return transcript != null && transcript.replaceExternalSubtitle(format, oldConfig, newConfig);
        }
    }

    public synchronized void setPreloadMediaItem(
            @Nullable MediaItem mediaItem,
            androidx.media3.exoplayer.text.SubtitleTranscriptSession transcriptSession) {
        setPreloadMediaItem(mediaItem);
        if (transcriptSession != null) transcriptSession.setPreloadMediaItem(mediaItem);
    }

    /** No libass renderer to configure in this build. */
    public void configureRendererFactory(
            androidx.media3.exoplayer.DefaultRenderersFactory factory) {
    }
}
