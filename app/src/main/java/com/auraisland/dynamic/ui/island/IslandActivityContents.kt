package com.auraisland.dynamic.ui.island

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auraisland.dynamic.data.IslandCommand
import com.auraisland.dynamic.model.ExtractedPalette
import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.IslandExpansionState
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.ui.theme.toComposeFontFamily

internal fun formatMillis(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}

@Composable
internal fun CompactIslandContent(
    activity: IslandActivity?,
    palette: ExtractedPalette,
    settings: IslandSettings,
    artwork: Bitmap?,
    activityCount: Int
) {
    val accent = Color(palette.accentArgb)
    val onBg = Color(palette.onBackgroundArgb)
    val iconSize = settings.iconSizeDp.coerceIn(14f, 26f).dp
    val fontFamily = settings.fontFamily.toComposeFontFamily()

    if (settings.isVerticalPillar) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (activity == null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.8f))
                )
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(22.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                )
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1F2E))
                )
                return@Column
            }
            when (activity) {
                is IslandActivity.Music -> {
                    AlbumArtThumbnail(
                        bitmap = artwork,
                        sizeDp = (settings.compactHeightDp - 10f).coerceIn(20f, 32f),
                        accent = accent,
                        isPlaying = activity.isPlaying,
                        animated = settings.animatedArtworkEnabled
                    )
                    AudioEqualizerBars(isPlaying = activity.isPlaying, color = accent, barCount = 3, heightDp = 16f)
                }
                is IslandActivity.Call -> {
                    Icon(
                        imageVector = if (activity.state == IslandActivity.CallState.MISSED) Icons.Rounded.CallMissed else Icons.Rounded.Call,
                        contentDescription = null,
                        tint = if (activity.state == IslandActivity.CallState.MISSED) Color(0xFFFF453A) else Color(0xFF30D158),
                        modifier = Modifier.size(iconSize * 0.85f)
                    )
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(accent))
                }
                is IslandActivity.Navigation -> {
                    Icon(turnIcon(activity.direction), contentDescription = null, tint = accent, modifier = Modifier.size(iconSize * 0.85f))
                    Text(activity.distance.take(4), color = onBg, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                is IslandActivity.Timer -> {
                    Icon(if (activity.kind == IslandActivity.ClockKind.ALARM) Icons.Rounded.Alarm else Icons.Rounded.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(iconSize * 0.8f))
                    Text(activity.displayTime.take(5), color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, maxLines = 1)
                }
                is IslandActivity.Battery -> {
                    Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = accent, modifier = Modifier.size(iconSize * 0.85f))
                    Text("${activity.percent}%", color = accent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
                is IslandActivity.DeviceStatus -> {
                    val icon = when (activity.kind) {
                        IslandActivity.DeviceKind.BLUETOOTH -> Icons.Rounded.Bluetooth
                        IslandActivity.DeviceKind.WIFI -> Icons.Rounded.Wifi
                        IslandActivity.DeviceKind.CAMERA -> Icons.Rounded.Videocam
                    }
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(iconSize * 0.8f))
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (activity.isConnected) Color(0xFF30D158) else Color(0xFFFF453A)))
                }
                is IslandActivity.Download -> {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = accent, modifier = Modifier.size(iconSize * 0.8f))
                    Text("${(activity.fraction * 100f).toInt()}%", color = onBg, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                is IslandActivity.Notification -> {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = accent, modifier = Modifier.size(iconSize * 0.85f))
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(accent))
                }
            }
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (activity == null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.7f))
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1F2E))
            )
            return@Row
        }

        when (activity) {
            is IslandActivity.Music -> {
                AlbumArtThumbnail(
                    bitmap = artwork,
                    sizeDp = (settings.compactHeightDp - 12f).coerceIn(20f, 34f),
                    accent = accent,
                    isPlaying = activity.isPlaying,
                    animated = settings.animatedArtworkEnabled
                )
                Spacer(Modifier.width(6.dp))
                if (settings.soundReactiveEnabled) {
                    AudioEqualizerBars(
                        isPlaying = activity.isPlaying,
                        color = accent,
                        barCount = 4,
                        heightDp = 16f
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(iconSize * 0.8f)
                    )
                }
            }

            is IslandActivity.Call -> {
                val callColor = when (activity.state) {
                    IslandActivity.CallState.MISSED -> Color(0xFFFF453A)
                    else -> Color(0xFF30D158)
                }
                Icon(
                    imageVector = if (activity.state == IslandActivity.CallState.MISSED) {
                        Icons.Rounded.CallMissed
                    } else {
                        Icons.Rounded.Call
                    },
                    contentDescription = null,
                    tint = callColor,
                    modifier = Modifier.size(iconSize * 0.85f)
                )
                Text(
                    text = activity.callerName.take(10),
                    color = onBg,
                    fontSize = (11.5f * settings.textScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            is IslandActivity.Navigation -> {
                Icon(
                    imageVector = turnIcon(activity.direction),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(iconSize * 0.9f)
                )
                Text(
                    text = activity.distance,
                    color = onBg,
                    fontSize = (11.5f * settings.textScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    maxLines = 1
                )
            }

            is IslandActivity.Timer -> {
                Icon(
                    imageVector = if (activity.kind == IslandActivity.ClockKind.ALARM) {
                        Icons.Rounded.Alarm
                    } else {
                        Icons.Rounded.Timer
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(iconSize * 0.85f)
                )
                Text(
                    text = activity.displayTime,
                    color = accent,
                    fontSize = (11.5f * settings.textScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }

            is IslandActivity.Battery -> {
                Icon(
                    imageVector = if (activity.state == IslandActivity.BatteryAlertState.CHARGING ||
                        activity.state == IslandActivity.BatteryAlertState.FULL
                    ) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        Icons.Rounded.BatteryStd
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(iconSize * 0.9f)
                )
                Text(
                    text = "${activity.percent}%",
                    color = accent,
                    fontSize = (12f * settings.textScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
            }

            is IslandActivity.DeviceStatus -> {
                val icon = when (activity.kind) {
                    IslandActivity.DeviceKind.BLUETOOTH -> Icons.Rounded.Bluetooth
                    IslandActivity.DeviceKind.WIFI -> Icons.Rounded.Wifi
                    IslandActivity.DeviceKind.CAMERA -> Icons.Rounded.Videocam
                }
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(iconSize * 0.85f))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (activity.isConnected) Color(0xFF30D158) else Color(0xFFFF453A))
                )
            }

            is IslandActivity.Download -> {
                Icon(
                    Icons.Rounded.Download,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(iconSize * 0.85f)
                )
                val pct = (activity.fraction * 100f).toInt()
                Text(
                    text = if (activity.indeterminate) "…" else "$pct%",
                    color = onBg,
                    fontSize = (11.5f * settings.textScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
            }

            is IslandActivity.Notification -> {
                Icon(
                    Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(iconSize * 0.85f)
                )
                if (activityCount > 1) {
                    Text(
                        text = "+${activityCount - 1}",
                        color = accent,
                        fontSize = (10.5f * settings.textScale).sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ExpandedIslandContent(
    activity: IslandActivity?,
    palette: ExtractedPalette,
    settings: IslandSettings,
    expansionState: IslandExpansionState,
    artwork: Bitmap?,
    activityCount: Int,
    activeIndex: Int,
    onCommand: (IslandCommand) -> Unit
) {
    val accent = Color(palette.accentArgb)
    val onBg = Color(palette.onBackgroundArgb)
    val fontFamily = settings.fontFamily.toComposeFontFamily()
    val isFull = expansionState == IslandExpansionState.FULL

    if (activity == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "AuraIsland Ready",
                    color = onBg,
                    fontSize = (14f * settings.textScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily
                )
                Text(
                    text = "Waiting for live activities, music, or notifications",
                    color = onBg.copy(alpha = 0.65f),
                    fontSize = (11.5f * settings.textScale).sp,
                    fontFamily = fontFamily
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = settings.horizontalPaddingDp.dp,
                vertical = settings.verticalPaddingDp.dp
            ),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        when (activity) {
            is IslandActivity.Music -> MusicExpandedView(
                activity = activity,
                accent = accent,
                onBg = onBg,
                settings = settings,
                isFull = isFull,
                artwork = artwork,
                fontFamily = fontFamily,
                onCommand = onCommand
            )
            is IslandActivity.Call -> CallExpandedView(
                activity = activity,
                accent = accent,
                onBg = onBg,
                settings = settings,
                artwork = artwork,
                fontFamily = fontFamily,
                onCommand = onCommand
            )
            is IslandActivity.Navigation -> NavigationExpandedView(
                activity = activity,
                accent = accent,
                onBg = onBg,
                settings = settings,
                fontFamily = fontFamily
            )
            is IslandActivity.Timer -> TimerExpandedView(
                activity = activity,
                accent = accent,
                onBg = onBg,
                settings = settings,
                fontFamily = fontFamily
            )
            is IslandActivity.Battery -> BatteryExpandedView(
                activity = activity,
                accent = accent,
                onBg = onBg,
                settings = settings,
                fontFamily = fontFamily
            )
            is IslandActivity.DeviceStatus -> DeviceExpandedView(
                activity = activity,
                accent = accent,
                onBg = onBg,
                settings = settings,
                fontFamily = fontFamily
            )
            is IslandActivity.Download -> DownloadExpandedView(
                activity = activity,
                accent = accent,
                onBg = onBg,
                settings = settings,
                fontFamily = fontFamily
            )
            is IslandActivity.Notification -> NotificationExpandedView(
                activity = activity,
                accent = accent,
                onBg = onBg,
                settings = settings,
                isFull = isFull,
                artwork = artwork,
                fontFamily = fontFamily,
                onCommand = onCommand
            )
        }

        if (activityCount > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(activityCount.coerceAtMost(6)) { index ->
                    val active = index == activeIndex
                    val width by animateDpAsState(
                        targetValue = if (active) 14.dp else 5.dp,
                        label = "dotWidth"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .height(4.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(if (active) accent else onBg.copy(alpha = 0.28f))
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicExpandedView(
    activity: IslandActivity.Music,
    accent: Color,
    onBg: Color,
    settings: IslandSettings,
    isFull: Boolean,
    artwork: Bitmap?,
    fontFamily: FontFamily,
    onCommand: (IslandCommand) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isFull) 10.dp else 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArtThumbnail(
                bitmap = artwork,
                sizeDp = if (isFull) (settings.artworkSizeDp * 1.18f) else settings.artworkSizeDp,
                accent = accent,
                isPlaying = activity.isPlaying,
                animated = settings.animatedArtworkEnabled
            )
            Spacer(Modifier.width(settings.itemSpacingDp.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.title,
                    color = onBg,
                    fontSize = ((if (isFull) 15.5f else 14f) * settings.textScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = activity.artist,
                    color = onBg.copy(alpha = 0.72f),
                    fontSize = (12f * settings.textScale).sp,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isFull && activity.album.isNotBlank()) {
                    Text(
                        text = "${activity.appLabel} · ${activity.album}",
                        color = accent.copy(alpha = 0.9f),
                        fontSize = (10.5f * settings.textScale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (settings.soundReactiveEnabled) {
                AudioEqualizerBars(
                    isPlaying = activity.isPlaying,
                    color = accent,
                    barCount = 5,
                    heightDp = 24f
                )
            }
        }

        // Progress bar + timestamps
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = formatMillis(activity.positionMs),
                color = onBg.copy(alpha = 0.65f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
            if (isFull && activity.canSeek && activity.durationMs > 0L) {
                Slider(
                    value = activity.progressFraction,
                    onValueChange = { frac ->
                        onCommand(IslandCommand.MediaSeek((frac * activity.durationMs).toLong()))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(18.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = onBg,
                        activeTrackColor = accent,
                        inactiveTrackColor = onBg.copy(alpha = 0.2f)
                    )
                )
            } else {
                LinearProgressIndicator(
                    progress = { activity.progressFraction },
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape),
                    color = accent,
                    trackColor = onBg.copy(alpha = 0.2f),
                    strokeCap = StrokeCap.Round
                )
            }
            Text(
                text = if (activity.durationMs > 0L) formatMillis(activity.durationMs) else "--:--",
                color = onBg.copy(alpha = 0.65f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        if (isFull) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onCommand(IslandCommand.MediaPrevious) }) {
                    Icon(
                        Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = onBg,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable { onCommand(IslandCommand.MediaPlayPause) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (activity.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (activity.isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = { onCommand(IslandCommand.MediaNext) }) {
                    Icon(
                        Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = onBg,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CallExpandedView(
    activity: IslandActivity.Call,
    accent: Color,
    onBg: Color,
    settings: IslandSettings,
    artwork: Bitmap?,
    fontFamily: FontFamily,
    onCommand: (IslandCommand) -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "callPulse")
    val ringScale by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ringScale"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (activity.state == IslandActivity.CallState.INCOMING) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                        }
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.25f))
                )
            }
            if (artwork != null && !artwork.isRecycled) {
                Image(
                    bitmap = artwork.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (activity.state == IslandActivity.CallState.MISSED) {
                            Icons.Rounded.CallMissed
                        } else {
                            Icons.Rounded.Call
                        },
                        contentDescription = null,
                        tint = accent
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.callerName,
                color = onBg,
                fontSize = (15f * settings.textScale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = activity.subtitle,
                color = accent,
                fontSize = (12f * settings.textScale).sp,
                fontWeight = FontWeight.Medium,
                fontFamily = fontFamily
            )
        }

        if (activity.state != IslandActivity.CallState.MISSED) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF453A))
                        .clickable { onCommand(IslandCommand.DeclineCall(activity.notificationKey)) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "Decline", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                if (activity.state == IslandActivity.CallState.INCOMING) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF30D158))
                            .clickable { onCommand(IslandCommand.AnswerCall(activity.notificationKey)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Answer", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationExpandedView(
    activity: IslandActivity.Navigation,
    accent: Color,
    onBg: Color,
    settings: IslandSettings,
    fontFamily: FontFamily
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = turnIcon(activity.direction),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.distance,
                color = accent,
                fontSize = (16f * settings.textScale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            )
            Text(
                text = activity.nextTurn,
                color = onBg,
                fontSize = (13f * settings.textScale).sp,
                fontWeight = FontWeight.Medium,
                fontFamily = fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = activity.eta,
                color = onBg.copy(alpha = 0.68f),
                fontSize = (11f * settings.textScale).sp,
                fontFamily = fontFamily
            )
        }
    }
}

@Composable
private fun TimerExpandedView(
    activity: IslandActivity.Timer,
    accent: Color,
    onBg: Color,
    settings: IslandSettings,
    fontFamily: FontFamily
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (activity.kind == IslandActivity.ClockKind.ALARM) {
                    Icons.Rounded.Alarm
                } else {
                    Icons.Rounded.Timer
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.label,
                color = onBg.copy(alpha = 0.72f),
                fontSize = (12f * settings.textScale).sp,
                fontFamily = fontFamily
            )
            Text(
                text = activity.appLabel,
                color = onBg.copy(alpha = 0.5f),
                fontSize = 10.5.sp
            )
        }
        Text(
            text = activity.displayTime,
            color = accent,
            fontSize = (24f * settings.textScale).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun BatteryExpandedView(
    activity: IslandActivity.Battery,
    accent: Color,
    onBg: Color,
    settings: IslandSettings,
    fontFamily: FontFamily
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 4.dp.toPx()
                drawArc(
                    color = onBg.copy(alpha = 0.15f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 3.6f * activity.percent.coerceIn(0, 100),
                    useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            Icon(
                Icons.Rounded.BatteryChargingFull,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.statusLabel,
                color = onBg,
                fontSize = (14f * settings.textScale).sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily
            )
            Text(
                text = if (activity.isBatterySaver) "Battery Saver active" else "System battery status",
                color = onBg.copy(alpha = 0.65f),
                fontSize = (11.5f * settings.textScale).sp
            )
        }
        Text(
            text = "${activity.percent}%",
            color = accent,
            fontSize = (22f * settings.textScale).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun DeviceExpandedView(
    activity: IslandActivity.DeviceStatus,
    accent: Color,
    onBg: Color,
    settings: IslandSettings,
    fontFamily: FontFamily
) {
    val icon = when (activity.kind) {
        IslandActivity.DeviceKind.BLUETOOTH -> Icons.Rounded.Bluetooth
        IslandActivity.DeviceKind.WIFI -> Icons.Rounded.Wifi
        IslandActivity.DeviceKind.CAMERA -> Icons.Rounded.Videocam
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.title,
                color = onBg,
                fontSize = (14f * settings.textScale).sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = activity.subtitle,
                color = accent,
                fontSize = (12f * settings.textScale).sp,
                fontFamily = fontFamily
            )
        }
    }
}

@Composable
private fun DownloadExpandedView(
    activity: IslandActivity.Download,
    accent: Color,
    onBg: Color,
    settings: IslandSettings,
    fontFamily: FontFamily
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Download, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.title,
                    color = onBg,
                    fontSize = (13.5f * settings.textScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = activity.subtitle,
                    color = onBg.copy(alpha = 0.7f),
                    fontSize = (11f * settings.textScale).sp
                )
            }
        }
        if (activity.indeterminate) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = accent,
                trackColor = onBg.copy(alpha = 0.18f)
            )
        } else {
            LinearProgressIndicator(
                progress = { activity.fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = accent,
                trackColor = onBg.copy(alpha = 0.18f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun NotificationExpandedView(
    activity: IslandActivity.Notification,
    accent: Color,
    onBg: Color,
    settings: IslandSettings,
    isFull: Boolean,
    artwork: Bitmap?,
    fontFamily: FontFamily,
    onCommand: (IslandCommand) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (artwork != null && !artwork.isRecycled) {
            Image(
                bitmap = artwork.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
        }

        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = activity.title,
                    color = onBg,
                    fontSize = (13.5f * settings.textScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = activity.appLabel,
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (activity.text.isNotBlank()) {
                Text(
                    text = activity.text,
                    color = onBg.copy(alpha = 0.78f),
                    fontSize = (12f * settings.textScale).sp,
                    fontFamily = fontFamily,
                    maxLines = if (isFull) 3 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (activity.canReply && activity.notificationKey != null) {
            IconButton(onClick = { onCommand(IslandCommand.OpenActivity(activity)) }) {
                Icon(Icons.Rounded.Reply, contentDescription = "Open & Reply", tint = accent)
            }
        }
    }
}

@Composable
private fun AlbumArtThumbnail(
    bitmap: Bitmap?,
    sizeDp: Float,
    accent: Color,
    isPlaying: Boolean,
    animated: Boolean
) {
    val transition = rememberInfiniteTransition(label = "artBreath")
    val pulse by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isPlaying && animated) 1.06f else 1.0f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val glowColor by animateColorAsState(
        targetValue = if (isPlaying) accent.copy(alpha = 0.55f) else Color.Transparent,
        label = "artGlow"
    )
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            }
            .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.85f), glowColor.copy(alpha = 0.35f), Color(0xFF141824))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null && !bitmap.isRecycled) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Album artwork",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.52f).dp)
            )
        }
    }
}

@Composable
internal fun AudioEqualizerBars(
    isPlaying: Boolean,
    color: Color,
    barCount: Int = 5,
    heightDp: Float = 20f
) {
    val infinite = rememberInfiniteTransition(label = "eq")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "eqPhase"
    )
    val offsets = remember(barCount) { FloatArray(barCount) { i -> i * 1.15f } }

    Canvas(
        modifier = Modifier
            .width((barCount * 5).dp)
            .height(heightDp.dp)
    ) {
        val barWidth = 2.6.dp.toPx()
        val gap = (size.width - barCount * barWidth) / (barCount - 1).coerceAtLeast(1)
        for (i in 0 until barCount) {
            val fraction = if (isPlaying) {
                (0.28f + 0.72f * ((kotlin.math.sin(phase + offsets[i]).toFloat() + 1f) * 0.5f))
            } else {
                0.24f
            }
            val barH = size.height * fraction
            val top = (size.height - barH) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barWidth + gap), top),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth, barWidth)
            )
        }
    }
}

private fun turnIcon(direction: IslandActivity.TurnDirection): ImageVector = when (direction) {
    IslandActivity.TurnDirection.LEFT -> Icons.Rounded.TurnLeft
    IslandActivity.TurnDirection.RIGHT -> Icons.Rounded.TurnRight
    IslandActivity.TurnDirection.SLIGHT_LEFT -> Icons.Rounded.TurnSlightLeft
    IslandActivity.TurnDirection.SLIGHT_RIGHT -> Icons.Rounded.TurnSlightRight
    IslandActivity.TurnDirection.U_TURN -> Icons.Rounded.UTurnLeft
    IslandActivity.TurnDirection.ARRIVE -> Icons.Rounded.Flag
    IslandActivity.TurnDirection.ROUNDABOUT,
    IslandActivity.TurnDirection.STRAIGHT -> Icons.Rounded.Navigation
}
