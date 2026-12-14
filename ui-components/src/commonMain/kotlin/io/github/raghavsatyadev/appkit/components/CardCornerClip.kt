package io.github.raghavsatyadev.appkit.components

/**
 * Whether [clipCardCornersFallback] must clip by path: true before Android 13 (API 33), where a
 * RenderNode cannot clip to a non-uniform rounded outline.
 */
internal expect val needsCardCornerClipFallback: Boolean
