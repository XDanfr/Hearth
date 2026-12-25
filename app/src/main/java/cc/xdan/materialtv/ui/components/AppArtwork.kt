package cc.xdan.materialtv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.flex

@Composable
fun rememberAppIcon(repo: AppRepository, app: AppItem): ImageBitmap? {
    val cached = repo.peekIcon(app)
    val bmp by produceState(initialValue = cached, key1 = app.packageName) {
        if (value == null) value = repo.loadIcon(app)
    }
    return cached ?: bmp
}

@Composable
fun rememberAppBanner(repo: AppRepository, app: AppItem, load: Boolean = true): ImageBitmap? {
    val cached = if (load && app.hasBanner) repo.peekBanner(app) else null
    val bmp by produceState(initialValue = cached, key1 = app.packageName, key2 = load) {
        if (load && app.hasBanner && value == null) {
            value = repo.loadBanner(app)
        }
    }
    return cached ?: bmp
}

@Composable
fun rememberAppBackdrop(repo: AppRepository, app: AppItem): ImageBitmap? {
    val bmp by produceState<ImageBitmap?>(initialValue = null, key1 = app.packageName) {
        value = if (app.hasBanner) repo.loadBackdrop(app) else null
    }
    return bmp
}

fun tonalBackdropColors(seedInt: Int?, surface: Color, fallback: Color): List<Color> {
    val seed = seedInt?.let { Color(it) } ?: fallback
    val deep = lerp(surface, seed, 0.28f)
    val rich = lerp(surface, seed, 0.52f)
    val bright = lerp(seed, Color.Black, 0.25f)
    return listOf(bright, rich, deep)
}

/** Synthesized 16:9 gradient poster for Watch Next items that don't expose a remote URI (or sample items). */
@Composable
fun WatchNextArtworkPlaceholder(
    item: WatchNextItem,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val seed = item.dominantColor?.let { Color(it) } ?: cs.primary
    val top = lerp(seed, Color(0xFF0A0D10), 0.35f)
    val mid = lerp(seed, Color(0xFF14181E), 0.62f)
    val bottom = lerp(Color(0xFF090B0E), seed, 0.14f)
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(top, mid, bottom))),
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = item.appName,
                style = MaterialTheme.typography.labelSmall.flex(Axes(wght = 680f, wdth = 96f, rond = 100f)),
                color = Color.White.copy(alpha = 0.92f),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.flex(Axes(wght = 740f, wdth = 102f, rond = 100f)),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            item.episodeTitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
