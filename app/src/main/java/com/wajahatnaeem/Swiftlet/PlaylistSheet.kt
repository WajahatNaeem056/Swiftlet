package com.wajahatnaeem.Swiftlet

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox
import com.itos.coui.radiobutton.RadioButton
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val AUDIO = -2      // the same mark as in web.py

/** First choose the videos of a playlist, then the quality for all of them. */
@Composable
internal fun PlaylistSheet(videos: List<JSONObject>, close: () -> Unit, download: (List<String>, Int) -> Unit) =
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var picked by remember(videos) { mutableStateOf(videos.indices.toSet()) }
        var choosing by remember(videos) { mutableStateOf(false) }     // the quality step
        BackHandler { if (choosing) choosing = false else close() }
        val back = CouiTheme.colorScheme.background
        val faint = CouiTheme.colorScheme.onSurfaceVariant
        @Composable
        fun Words(text: String, size: Int = 15, faded: Boolean = false, modifier: Modifier = Modifier) =
            BasicText(text, modifier, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = if (faded) faint else CouiTheme.contentColor, fontSize = size.sp))

        Column(Modifier.fillMaxSize().background(back).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp))
                    .clickable { if (choosing) choosing = false else close() }, contentAlignment = Alignment.Center) {
                    Words("\u2190", 24)
                }
                Words(if (choosing) "${picked.size} items selected" else "Selected", 20, modifier = Modifier.padding(start = 4.dp))
            }
            if (!choosing) {
                LazyColumn(Modifier.weight(1f)) {
                    itemsIndexed(videos) { at, video ->
                        fun flip() { picked = if (at in picked) picked - at else picked + at }
                        Row(Modifier.fillMaxWidth().clickable { flip() }.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Thumb(video.optString("id"), video.optInt("seconds"))
                            Words(video.optString("title").ifEmpty { "Video ${at + 1}" }, modifier = Modifier.weight(1f))
                            // the row takes the tap, so the box only shows the state
                            Box {
                                Checkbox(checked = at in picked)
                                Box(Modifier.matchParentSize().clickable { flip() })
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val all = picked.size == videos.size
                    Row(Modifier.weight(1f).clickable { picked = if (all) emptySet() else videos.indices.toSet() },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Checkbox(checked = all)
                        Words(tr("Select all"))
                    }
                    Words("${picked.size}/${videos.size}", faded = true, modifier = Modifier.padding(end = 14.dp))
                    Button(text = tr("Done"), onClick = { choosing = true }, enabled = picked.isNotEmpty(),
                        style = CouiButtonStyle.Primary)
                }
            } else {
                // only links marked by the playlist reader take a quality
                val marked = videos.all { "#max=" in it.getString("url") }
                var quality by remember { mutableIntStateOf(if (marked) 360 else 0) }
                @Composable
                fun Choice(value: Int, name: String) = Row(Modifier.fillMaxWidth().clickable { quality = value }
                    .padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box {
                        RadioButton(selected = quality == value)
                        Box(Modifier.matchParentSize().clickable { quality = value })
                    }
                    Words(name, 16)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Words(tr("Saved to Download/Swiftlet"), 13, true, Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
                    if (marked) {
                        Words(tr("Music"), 18, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
                        Choice(AUDIO, tr("Audio only (M4A)"))
                        Words(tr("Video"), 18, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
                        for (p in listOf(144, 240, 360, 480, 720, 1080)) Choice(p, "${p}p" + if (p >= 720) " HD" else "")
                    } else Choice(0, tr("Best quality"))
                }
                Button(text = tr("Download"), style = CouiButtonStyle.Primary,
                    modifier = Modifier.fillMaxWidth().padding(16.dp), onClick = {
                        val links = videos.filterIndexed { at, _ -> at in picked }.map { it.getString("url") }
                        download(if (quality > 0) links.map { it.substringBefore("#max=") + "#max=$quality" } else links,
                            if (quality == AUDIO) AUDIO else 0)
                    })
            }
        }
    }

/** YouTube's small preview picture, with the length over its corner. */
@Composable
private fun Thumb(id: String, seconds: Int) {
    val picture by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, id) {
        if (id.length == 11) value = withContext(Dispatchers.IO) {
            runCatching {
                java.net.URL("https://i.ytimg.com/vi/$id/mqdefault.jpg").openStream()
                    .use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(Modifier.size(112.dp, 63.dp).clip(RoundedCornerShape(10.dp))
        .background(CouiTheme.contentColor.copy(alpha = 0.1f)), contentAlignment = Alignment.BottomEnd) {
        picture?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        if (seconds > 0) BasicText("%d:%02d".format(seconds / 60, seconds % 60),
            Modifier.padding(4.dp).background(androidx.compose.ui.graphics.Color(0xB0000000)).padding(horizontal = 4.dp),
            style = TextStyle(color = androidx.compose.ui.graphics.Color.White, fontSize = 11.sp))
    }
}
