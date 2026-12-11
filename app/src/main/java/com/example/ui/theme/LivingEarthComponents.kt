package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LivingEarthShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun rememberLivingEarthAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }
}

@Composable
fun rememberLivingEarthPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f
): Float {
    val animationsEnabled = rememberLivingEarthAnimationsEnabled()
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animationsEnabled) pressedScale else 1f,
        animationSpec = tween(durationMillis = if (animationsEnabled) 150 else 0),
        label = "living_earth_press_scale"
    )
    return scale
}

@Composable
fun LivingEarthCard(
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = false,
    useSoftMint: Boolean = false,
    goldAccentBorder: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val containerColor = when {
        isDarkTheme -> RoyalGreenCardBg
        useSoftMint -> LivingEarthSoftMint
        else -> LivingEarthWarmIvory
    }
    val borderColor = when {
        goldAccentBorder -> LivingEarthChampagneGold.copy(alpha = 0.85f)
        isDarkTheme -> RoyalBorder
        else -> LivingEarthWarmBorder
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun LivingEarthSectionHeader(
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    modifier: Modifier = Modifier,
    isDarkSurface: Boolean = true,
    isGoldBadge: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                lineHeight = 23.sp,
                color = if (isDarkSurface) LivingEarthWarmIvory else LivingEarthDarkText
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = if (isDarkSurface) LivingEarthSoftMint.copy(alpha = 0.86f) else LivingEarthMutedInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!badgeText.isNullOrBlank()) {
            Surface(
                color = if (isGoldBadge) LivingEarthChampagneGold.copy(alpha = 0.18f) else LivingEarthForestGreen,
                border = BorderStroke(
                    1.dp,
                    if (isGoldBadge) LivingEarthChampagneGold else LivingEarthLeafGreen.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = badgeText,
                    color = if (isGoldBadge) LivingEarthChampagneGold else LivingEarthSoftMint,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

fun Modifier.applyPressScale(scale: Float): Modifier = this.scale(scale)
