package com.folio.vault.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

object FolioMotion {
    const val NAV_TRANSITION_MS = 320
    val hairlineThickness: Dp = 0.5.dp

    fun <T> standardSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> snappySpring(): SpringSpec<T> = spring(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * Gentle Apple-style tinted press overlay instead of harsh Material ripples.
 */
class TintedPressIndication(
    private val highlightColor: Color
) : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode {
        return TintedPressNode(interactionSource, highlightColor)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is TintedPressIndication && highlightColor == other.highlightColor
    }

    override fun hashCode(): Int = highlightColor.hashCode()

    private class TintedPressNode(
        private val interactionSource: InteractionSource,
        private val highlightColor: Color
    ) : Modifier.Node(), DrawModifierNode {
        private var isPressed = false

        override fun onAttach() {
            coroutineScope.launch {
                interactionSource.interactions.collectLatest { interaction ->
                    val next = when (interaction) {
                        is PressInteraction.Press -> true
                        is PressInteraction.Release, is PressInteraction.Cancel -> false
                        else -> isPressed
                    }
                    if (next != isPressed) {
                        isPressed = next
                        invalidateDraw()
                    }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            if (isPressed) {
                drawRect(color = highlightColor)
            }
        }
    }
}

fun Modifier.springPressScale(
    pressedScale: Float = 0.96f,
    interactionSource: MutableInteractionSource? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = FolioMotion.standardSpring(),
        label = "springPressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = source,
            indication = TintedPressIndication(FolioTheme.colors.pressHighlight),
            enabled = enabled,
            onClick = onClick
        )
}
