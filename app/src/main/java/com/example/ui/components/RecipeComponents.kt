package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.RecipeCategory
import com.example.viewmodel.KitchenTimerState
import java.io.File
import java.util.Locale

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Keeps the device display awake and prevents the lock screen from turning on for as long as
 * the Composable stays in composition and `enabled == true`. Clears the flag cleanly on dispose.
 */
@Composable
fun KeepScreenOnEffect(enabled: Boolean) {
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(enabled, view, context) {
        val window = context.findActivity()?.window
        if (enabled) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            view.keepScreenOn = true
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            view.keepScreenOn = false
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            view.keepScreenOn = false
        }
    }
}

@Composable
fun ScreenAwakePill(
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "awake_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "awake_fg",
    )

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = if (enabled) 2.dp else 0.dp,
        modifier = modifier.testTag("screen_awake_toggle"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (enabled) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.outline,
                    ),
            )
            Icon(
                imageVector = if (enabled) Icons.Outlined.WbSunny else Icons.Outlined.Bedtime,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = if (enabled) "Schermo acceso" else "Schermo auto",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun RecipeImage(
    imageUri: String,
    category: RecipeCategory,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 44.dp,
) {
    val bundledRes = when (imageUri) {
        "res://img_sample_pasta" -> R.drawable.img_sample_pasta
        "res://img_sample_focaccia" -> R.drawable.img_sample_focaccia
        else -> null
    }

    when {
        bundledRes != null -> {
            Image(
                painter = painterResource(id = bundledRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier,
            )
        }
        imageUri.isNotBlank() && File(imageUri).exists() -> {
            AsyncImage(
                model = File(imageUri),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier,
            )
        }
        else -> {
            CategoryPlaceholderArt(
                category = category,
                iconSize = iconSize,
                modifier = modifier,
            )
        }
    }
}

@Composable
fun CategoryPlaceholderArt(
    category: RecipeCategory,
    iconSize: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val base = category.color
    val lightTint = base.copy(alpha = 0.78f)
    val deepTint = base.copy(alpha = 1f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(deepTint, lightTint),
                start = Offset.Zero,
                end = Offset(700f, 500f),
            )
        ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.85f, size.height * 0.18f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.minDimension * 0.35f,
                center = Offset(size.width * 0.14f, size.height * 0.88f),
            )
        }
        Icon(
            imageVector = category.icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun KitchenTimerBanner(
    timer: KitchenTimerState,
    onTogglePause: () -> Unit,
    onAddMinute: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = timer.active,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier,
    ) {
        val bg = if (timer.finished) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        }
        val fg = if (timer.finished) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onTertiaryContainer
        }
        val progress = if (timer.totalSeconds > 0) {
            (timer.totalSeconds - timer.remainingSeconds).toFloat() / timer.totalSeconds.toFloat()
        } else 0f

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = bg,
            contentColor = fg,
            shadowElevation = 6.dp,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("kitchen_timer_banner"),
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
                ) {
                    Icon(
                        imageVector = if (timer.finished) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Outlined.Timer
                        },
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (timer.finished) "Tempo scaduto!" else timer.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatCountdown(timer.remainingSeconds),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                    TextButton(
                        onClick = onAddMinute,
                        modifier = Modifier.testTag("timer_add_minute"),
                    ) {
                        Text(
                            text = "+1 min",
                            color = fg,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    if (!timer.finished) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier.testTag("timer_pause_toggle"),
                        ) {
                            Icon(
                                imageVector = if (timer.running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (timer.running) "Pausa timer" else "Riprendi timer",
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("timer_dismiss"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Chiudi timer",
                        )
                    }
                }
                if (!timer.finished) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        color = fg,
                        trackColor = fg.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                }
            }
        }
    }
}

fun formatCountdown(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) {
        String.format(Locale.ITALY, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.ITALY, "%02d:%02d", m, s)
    }
}

fun triggerTimerAlert(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 260, 140, 260, 140, 320), -1)
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(longArrayOf(0, 260, 140, 260), -1)
        }
    } catch (_: Exception) {
    }
    try {
        val notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val ringtone = RingtoneManager.getRingtone(context, notification)
        ringtone?.play()
    } catch (_: Exception) {
    }
}
