package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.OrbCharacter
import com.example.core.OrbMood

/**
 * Lightweight cyber-visor avatar badge replacing the deleted Floating Orb avatar.
 * Renders crisp OLED visor eyes and mouth with optional low-RAM static rendering.
 */
@Composable
fun MiniCyberVisorBadge(
    character: OrbCharacter,
    mood: OrbMood,
    isListening: Boolean = false,
    isSpeaking: Boolean = false,
    voiceRms: Float = 0f,
    size: Dp = 56.dp,
    lowRamMode: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val pulse = if (lowRamMode) {
        0.5f
    } else {
        val infinite = rememberInfiniteTransition(label = "mini_visor_pulse")
        val value by infinite.animateFloat(
            initialValue = 0.2f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "visor_glow"
        )
        value
    }

    val accentTop = when (mood) {
        OrbMood.ERROR -> Color(0xFFFB7185)
        OrbMood.ALERT -> Color(0xFFFBBF24)
        else -> character.primaryColor
    }
    val accentBottom = when (mood) {
        OrbMood.ERROR -> Color(0xFFE11D48)
        OrbMood.ALERT -> Color(0xFFF59E0B)
        else -> character.glowColor
    }

    val shape = RoundedCornerShape(percent = 28)
    val baseModifier = modifier
        .size(size)
        .let { m -> if (onClick != null) m.minimumInteractiveComponentSize() else m }
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(Color(0xFF0A0D16), Color(0xFF000000))
            )
        )
        .border(
            width = 1.5.dp,
            color = accentTop.copy(alpha = 0.55f + pulse * 0.25f),
            shape = shape
        )
        .semantics {
            contentDescription = "Visor A.S.U (${mood.label})"
        }
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Box(modifier = baseModifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            if (w <= 2f || h <= 2f) return@Canvas

            val eyeWidth = w * 0.20f
            val baseEyeHeight = when (mood) {
                OrbMood.SLEEPY, OrbMood.BLINK -> h * 0.08f
                OrbMood.HAPPY, OrbMood.EXCITED, OrbMood.SUCCESS, OrbMood.PROUD -> h * 0.16f
                else -> h * 0.26f
            }
            val eyeY = h * 0.34f
            val leftX = w * 0.21f
            val rightX = w * 0.59f
            val eyeBrush = Brush.verticalGradient(listOf(accentTop, accentBottom))

            drawRoundRect(
                brush = eyeBrush,
                topLeft = Offset(leftX, eyeY),
                size = Size(eyeWidth, baseEyeHeight),
                cornerRadius = CornerRadius(eyeWidth * 0.35f, eyeWidth * 0.35f)
            )
            drawRoundRect(
                brush = eyeBrush,
                topLeft = Offset(rightX, eyeY),
                size = Size(eyeWidth, baseEyeHeight),
                cornerRadius = CornerRadius(eyeWidth * 0.35f, eyeWidth * 0.35f)
            )

            // Mouth / equalizer bar
            val rmsBoost = if (isSpeaking || isListening) (voiceRms.coerceIn(0f, 1f) * 0.12f) else 0f
            val mouthW = w * (0.34f + rmsBoost * 0.5f)
            val mouthH = (h * (0.08f + rmsBoost)).coerceAtLeast(2f)
            drawRoundRect(
                color = accentBottom.copy(alpha = 0.9f),
                topLeft = Offset((w - mouthW) * 0.5f, h * 0.72f - mouthH * 0.5f),
                size = Size(mouthW, mouthH),
                cornerRadius = CornerRadius(mouthH * 0.5f, mouthH * 0.5f)
            )
        }
    }
}
