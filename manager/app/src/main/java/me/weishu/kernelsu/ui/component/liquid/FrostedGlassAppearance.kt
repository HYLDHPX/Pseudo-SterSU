package me.weishu.kernelsu.ui.component.liquid

enum class FrostedGlassRole(val blurScale: Float, val minimumTint: Float, val edgeScale: Float) {
    Card(1f, 0f, 1f), Chrome(1.15f, 0.82f, 0.8f), Menu(1.35f, 0.88f, 0.7f),
}

/** The protected global UI capture stays disabled; this separate path sees wallpaper only. */
internal fun canCaptureFrostedWallpaper(active: Boolean, videoUri: String?, pagerHasVideo: Boolean): Boolean =
    active && videoUri.isNullOrBlank() && !pagerHasVideo

internal fun frostedMaterialAlpha(requested: Float, minimum: Float, override: Float?): Float =
    if (override != null && override.isFinite()) override.coerceIn(0f, 1f)
    else maxOf(requested, minimum).coerceIn(0f, 1f)

// Keep the no-blur fallback legible instead of revealing unfiltered content.
internal fun frostedSurfaceAlpha(requested: Float, hasBlurredBackdrop: Boolean): Float =
    if (hasBlurredBackdrop) requested.coerceIn(0f, 1f) else 1f

internal fun frostedStrokeAlpha(requested: Float, darkMode: Boolean): Float =
    requested.coerceIn(0f, 1f) * if (darkMode) 0.38f else 0.48f

internal fun frostedBlurDp(requestedDp: Float, intensity: Float): Float =
    (requestedDp.coerceIn(0f, 48f) * intensity.coerceAtLeast(0f)).coerceIn(0f, 48f)
