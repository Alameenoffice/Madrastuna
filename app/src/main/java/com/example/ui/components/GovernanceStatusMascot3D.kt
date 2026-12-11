package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class GovernanceMascotState {
    MAINTENANCE,
    SUSPENDED
}

/**
 * Reuses the authentic 3D Pixar-style LoginWelcomeMascot3D character with dedicated
 * Engineer Maintenance (hard hat + reflective vest + wrench) or Security Suspended attire.
 */
@Composable
fun GovernanceStatusMascot3D(
    state: GovernanceMascotState,
    isChecking: Boolean,
    reactionNonce: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 186.dp
) {
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val outfit = if (state == GovernanceMascotState.MAINTENANCE) {
        LoginMascotOutfit.ENGINEER_MAINTENANCE
    } else {
        LoginMascotOutfit.SECURITY_SUSPENDED
    }
    val mood = when {
        isChecking -> LoginMascotMood.CHECKING
        state == GovernanceMascotState.MAINTENANCE ->
            if (reactionNonce > 0 && reactionNonce % 2 == 1) LoginMascotMood.SUCCESS else LoginMascotMood.IDLE
        else -> LoginMascotMood.ERROR_SAD
    }

    LoginWelcomeMascot3D(
        mood = mood,
        schoolCodeLength = if (isChecking) 8 else 0,
        reactionNonce = reactionNonce,
        isDarkTheme = isDarkTheme,
        outfit = outfit,
        size = size,
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onTap
        )
    )
}
