package dev.legendtuner.app.ui

import dev.legendtuner.app.data.Control

/**
 * The logical stored value when it belongs to none of the catalogue's [Control.choices].
 *
 * Feral games write values the app's menu does not offer: Alien: Isolation stores
 * `MaxFramesPerSecond=33` against a 30/60/120 ladder, Tomb Raider stores
 * `OptimisationResolutionMultiplier=75` against the shipped six. Without this the
 * choice sheet renders an option set with nothing selected and only the raw
 * `Stored value:` footer to explain it, which reads as a broken control.
 *
 * Returns the post-[Control.effectiveToken] token (so inverted `Disable*` keys are
 * compared and described in the space the user sees) when nothing matches, and
 * null when the value is absent or does match a shipped choice.
 */
internal fun offListCurrent(control: Control, current: String?): String? {
    if (current == null) return null
    if (control.choices.isEmpty()) return null
    val effective = control.effectiveToken(current) ?: return null
    return effective.takeIf { token ->
        control.choices.none { it.token.equals(token, ignoreCase = true) }
    }
}
