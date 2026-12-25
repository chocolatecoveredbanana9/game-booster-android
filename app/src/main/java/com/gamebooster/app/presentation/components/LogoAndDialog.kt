package com.gamebooster.app.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gamebooster.app.R
import com.gamebooster.app.presentation.theme.DarkCard
import com.gamebooster.app.presentation.theme.NeonGreen
import com.gamebooster.app.presentation.theme.PureWhite
import com.gamebooster.app.presentation.theme.SecondaryText

@Composable
fun AnimatedGameBoosterLogo(
    size: Dp = 112.dp,
    pulse: Boolean = true
) {
    val scale = if (pulse) {
        val transition = rememberInfiniteTransition(label = "logo_pulse")
        val value by transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scale"
        )
        value
    } else 1f

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size * 1.25f)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(NeonGreen.copy(alpha = 0.22f), NeonGreen.copy(alpha = 0f))
                ),
                shape = CircleShape
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_game_booster_logo),
            contentDescription = "GAME BOOSTER Logo",
            modifier = Modifier
                .size(size)
                .scale(scale)
        )
    }
}

@Composable
fun PermissionRationaleDialog(
    title: String,
    message: String,
    confirmText: String = "Open Settings",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkCard,
        titleContentColor = PureWhite,
        textContentColor = SecondaryText,
        title = {
            Text(text = title, fontWeight = FontWeight.Bold)
        },
        text = {
            Text(text = message)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText.uppercase(), color = NeonGreen, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not Now", color = SecondaryText)
            }
        }
    )
}
