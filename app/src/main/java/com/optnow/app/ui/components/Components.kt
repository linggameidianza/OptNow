package com.optnow.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.optnow.app.data.FileCategory
import com.optnow.app.data.JunkType
import com.optnow.app.ui.theme.BrandGradient

fun FileCategory.icon(): ImageVector = when (this) {
    FileCategory.DOCUMENT -> Icons.Rounded.Description
    FileCategory.IMAGE -> Icons.Rounded.Image
    FileCategory.VIDEO -> Icons.Rounded.Movie
    FileCategory.MUSIC -> Icons.Rounded.MusicNote
    FileCategory.ARCHIVE -> Icons.Rounded.Archive
    FileCategory.OTHER -> Icons.Rounded.Memory
}

val FileCategory.uiColor: Color get() = Color(color)

fun JunkType.icon(): ImageVector = when (this) {
    JunkType.APP_CACHE -> Icons.Rounded.Cached
    JunkType.THUMBNAILS -> Icons.Rounded.Photo
    JunkType.TEMP_LOGS -> Icons.Rounded.Schedule
    JunkType.RESIDUAL -> Icons.Rounded.Inventory2
    JunkType.EMPTY_FOLDERS -> Icons.Rounded.FolderOpen
    JunkType.OBSOLETE_APK -> Icons.Rounded.Android
    JunkType.TRASH -> Icons.Rounded.Delete
}

val JunkType.uiColor: Color
    get() = when (this) {
        JunkType.APP_CACHE -> Color(0xFF4F7CFF)
        JunkType.THUMBNAILS -> Color(0xFFFF9F43)
        JunkType.TEMP_LOGS -> Color(0xFF8E7CFF)
        JunkType.RESIDUAL -> Color(0xFFFF5C7A)
        JunkType.EMPTY_FOLDERS -> Color(0xFF8A94A6)
        JunkType.OBSOLETE_APK -> Color(0xFF1FBF9F)
        JunkType.TRASH -> Color(0xFFE0693A)
    }

/** Icon in a softly tinted rounded box. */
@Composable
fun IconBadge(icon: ImageVector, tint: Color, size: Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(tint.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

/** Gradient header with rounded bottom corners. */
@Composable
fun GradientHeader(
    modifier: Modifier = Modifier,
    brush: Brush = BrandGradient,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(brush)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        content = content,
    )
}

/** Ring showing the share of storage used. */
@Composable
fun StorageRing(
    fraction: Float,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    stroke: Dp = 14.dp,
    trackColor: Color = Color.White.copy(alpha = 0.22f),
    progressColor: Color = Color.White,
    center: @Composable () -> Unit = {},
) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(900), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val s = stroke.toPx()
            val arcSize = Size(this.size.width - s, this.size.height - s)
            val topLeft = Offset(s / 2, s / 2)
            drawArc(trackColor, -90f, 360f, false, topLeft, arcSize, style = Stroke(s, cap = StrokeCap.Round))
            drawArc(progressColor, -90f, 360f * animated, false, topLeft, arcSize, style = Stroke(s, cap = StrokeCap.Round))
        }
        center()
    }
}

/** Segmented bar showing category proportions. */
@Composable
fun SegmentedBar(segments: List<Pair<Float, Color>>, modifier: Modifier = Modifier, height: Dp = 14.dp) {
    val total = segments.sumOf { it.first.toDouble() }.toFloat()
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (total > 0f) {
            segments.filter { it.first > 0f }.forEach { (value, color) ->
                Box(
                    Modifier
                        .weight(value / total)
                        .height(height)
                        .background(color)
                )
            }
        }
    }
}

/** Thin horizontal bar (e.g. relative file size). */
@Composable
fun ThinBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0.01f, 1f))
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    trailing?.invoke()
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

@Composable
fun LegendDot(color: Color) {
    Box(
        Modifier
            .size(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(color)
    )
    Spacer(Modifier.width(8.dp))
}
