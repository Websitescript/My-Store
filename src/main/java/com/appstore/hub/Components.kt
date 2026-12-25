package com.appstore.hub

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val tilePalette = listOf(
    Color(0xFF2DD4BF) to Color(0xFF0F8F80),
    Color(0xFFFF7A6B) to Color(0xFFE0523F),
    Color(0xFFF5C451) to Color(0xFFD08A00),
    Color(0xFF8B9CFF) to Color(0xFF5468E0),
    Color(0xFFC084FC) to Color(0xFF8B45D9),
)

fun paletteFor(key: String): Pair<Color, Color> =
    tilePalette[(key.hashCode() and 0x7fffffff) % tilePalette.size]

fun metaOf(item: AppItem): String {
    val size = "%.1f MB".format(item.app.apk.size / 1048576.0)
    return if (item.app.version.isNotEmpty()) "v${item.app.version} · $size" else size
}

fun dateOf(iso: String): String = iso.take(10)

@Composable
private fun LogoCell(s: Dp, c: Color) {
    Box(Modifier.size(s).clip(RoundedCornerShape(s / 4)).background(c))
}

@Composable
fun LogoMark(size: Dp = 40.dp) {
    val cs = MaterialTheme.colorScheme
    val gap = size / 10
    val cell = (size - gap) / 2
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            LogoCell(cell, cs.primary)
            LogoCell(cell, cs.secondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            LogoCell(cell, cs.tertiary)
            LogoCell(cell, cs.onBackground.copy(alpha = 0.85f))
        }
    }
}

@Composable
fun AppIcon(item: AppItem, size: Dp) {
    val pair = paletteFor(item.app.key)
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(Brush.linearGradient(listOf(pair.first, pair.second))),
        contentAlignment = Alignment.Center,
    ) {
        val icon = item.icon
        if (icon != null) {
            Image(
                bitmap = icon.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(
                item.app.title.take(1).uppercase(),
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

@Composable
fun ActionButton(
    status: Status,
    progress: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
) {
    val cs = MaterialTheme.colorScheme
    val label = if (progress != null) "${(progress * 100).toInt()}%" else status.name
    val pad = PaddingValues(horizontal = 16.dp)
    if (status == Status.Open && progress == null) {
        FilledTonalButton(
            onClick = onClick,
            modifier = modifier.height(height),
            shape = CircleShape,
            contentPadding = pad,
        ) { Text(label, fontWeight = FontWeight.SemiBold) }
    } else {
        val update = status == Status.Update
        val container = if (update) cs.secondary else cs.primary
        val content = if (update) cs.onSecondary else cs.onPrimary
        Button(
            onClick = onClick,
            modifier = modifier.height(height),
            enabled = progress == null,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = container,
                contentColor = content,
                disabledContainerColor = container.copy(alpha = 0.4f),
                disabledContentColor = content,
            ),
            contentPadding = pad,
        ) { Text(label, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier.padding(top = 8.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold)
}

@Composable
fun AppTile(
    item: AppItem,
    status: Status,
    progress: Float?,
    onOpen: () -> Unit,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(cs.surface)
            .clickable(onClick = onOpen)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(item, 76.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            item.app.title,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(metaOf(item), fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 1)
        Spacer(Modifier.height(10.dp))
        ActionButton(status, progress, onAction, Modifier.fillMaxWidth(), 38.dp)
    }
}

@Composable
fun AppRow(
    item: AppItem,
    status: Status,
    progress: Float?,
    onOpen: () -> Unit,
    onAction: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cs.surface)
            .clickable(onClick = onOpen)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(item, 52.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.app.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(metaOf(item), fontSize = 12.sp, color = cs.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        ActionButton(status, progress, onAction, height = 36.dp)
    }
}

@Composable
fun HeroCard(
    item: AppItem,
    status: Status,
    progress: Float?,
    onOpen: () -> Unit,
    onAction: () -> Unit,
) {
    val pair = paletteFor(item.app.key)
    val label = if (progress != null) "${(progress * 100).toInt()}%" else status.name
    val dark = Color(0xFF0B0F12)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(listOf(pair.second, pair.first)))
            .clickable(onClick = onOpen)
            .padding(20.dp),
    ) {
        Text(
            "LATEST",
            fontSize = 11.sp,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(item, 72.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.app.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(metaOf(item), fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
            }
        }
        if (item.desc.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                item.desc,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onAction,
            enabled = progress == null,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = dark,
                disabledContainerColor = Color.White.copy(alpha = 0.6f),
                disabledContentColor = dark,
            ),
        ) { Text(label, fontWeight = FontWeight.Bold) }
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.3f),
            )
        }
    }
}
