package dev.legendtuner.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Material 3 shape scale, mapped to the Config Tuner brand radii.
 *
 * Before this existed the UI inlined ~20 ad-hoc radii (7/8/9/11/12/13/14/18 dp)
 * across the screens, so no two panels agreed on a corner. Everything that had a
 * hand-picked radius should now use `MaterialTheme.shapes.<role>`:
 *
 *  - extraSmall (4dp)  - chips, small tags, indicators
 *  - small (8dp)       - buttons, text fields, menu items
 *  - medium (12dp)     - cards, list panels, sheets at compact width
 *  - large (16dp)      - large panels, docked inspector
 *  - extraLarge (28dp) - modal sheets and dialogs
 *
 * M3 assigns these roles per component; components pick the tone themselves, so
 * overriding a role here changes every component that uses it consistently.
 */
val LegendShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp)
)
