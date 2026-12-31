package com.fongmi.android.tv.player;

import android.animation.ValueAnimator;
import android.graphics.RectF;
import android.view.View;

import androidx.media3.common.VideoTransform;
import androidx.media3.ui.PlayerView;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Pinch-zoom video transform on public media3: the private variant
 * exposes get/setVideoTransform on PlayerView; here the transform is
 * kept per PlayerView and applied to the video surface view's scale
 * and translation. panX/panY are normalized offsets (fraction of the
 * scaled content size), matching VideoTransform's contract.
 */
public final class VideoViewTransforms {

    private static final Map<PlayerView, VideoTransform> TRANSFORMS = new WeakHashMap<>();
    private static final Map<PlayerView, Float> ASPECT_OVERRIDES = new WeakHashMap<>();
    private static final Map<PlayerView, ValueAnimator> ANIMATORS = new WeakHashMap<>();

    private VideoViewTransforms() {
    }

    public static VideoTransform get(PlayerView playerView) {
        VideoTransform transform = TRANSFORMS.get(playerView);
        return transform == null ? VideoTransform.DEFAULT : transform;
    }

    public static void set(PlayerView playerView, VideoTransform transform) {
        TRANSFORMS.put(playerView, transform);
        apply(playerView, transform);
    }

    public static void animate(PlayerView playerView, VideoTransform target, int durationMs) {
        finishAnimation(playerView);
        VideoTransform start = get(playerView);
        if (start.equals(target) || durationMs <= 0) {
            set(playerView, target);
            return;
        }
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(durationMs);
        animator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            VideoTransform current = new VideoTransform(
                    start.scaleX + (target.scaleX - start.scaleX) * fraction,
                    start.scaleY + (target.scaleY - start.scaleY) * fraction,
                    start.panX + (target.panX - start.panX) * fraction,
                    start.panY + (target.panY - start.panY) * fraction);
            TRANSFORMS.put(playerView, current);
            apply(playerView, current);
        });
        ANIMATORS.put(playerView, animator);
        animator.start();
    }

    public static void finishAnimation(PlayerView playerView) {
        ValueAnimator animator = ANIMATORS.remove(playerView);
        if (animator != null && animator.isRunning()) {
            animator.end();
            animator.cancel();
        }
    }

    public static RectF getVideoBounds(PlayerView playerView) {
        View surface = playerView.getVideoSurfaceView();
        if (surface == null || surface.getWidth() == 0 || surface.getHeight() == 0) {
            return new RectF(0, 0, playerView.getWidth(), playerView.getHeight());
        }
        return new RectF(surface.getLeft(), surface.getTop(),
                surface.getLeft() + surface.getWidth(),
                surface.getTop() + surface.getHeight());
    }

    public static float getAspectRatioOverride(PlayerView playerView) {
        Float override = ASPECT_OVERRIDES.get(playerView);
        return override == null ? 0f : override;
    }

    public static void setAspectRatioOverride(PlayerView playerView, float aspectRatio) {
        // Stored for command round-tripping; public PlayerView cannot
        // override the video aspect ratio, so rendering is unchanged.
        if (aspectRatio <= 0f) ASPECT_OVERRIDES.remove(playerView);
        else ASPECT_OVERRIDES.put(playerView, aspectRatio);
    }

    private static void apply(PlayerView playerView, VideoTransform transform) {
        View surface = playerView.getVideoSurfaceView();
        if (surface == null) return;
        RectF bounds = getVideoBounds(playerView);
        surface.setPivotX(bounds.width() / 2f);
        surface.setPivotY(bounds.height() / 2f);
        surface.setScaleX(transform.scaleX);
        surface.setScaleY(transform.scaleY);
        surface.setTranslationX(transform.panX * bounds.width() * transform.scaleX);
        surface.setTranslationY(transform.panY * bounds.height() * transform.scaleY);
    }
}
