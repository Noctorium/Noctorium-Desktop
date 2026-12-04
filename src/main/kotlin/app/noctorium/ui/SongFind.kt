package app.noctorium.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
import app.noctorium.domain.ProviderType
import app.noctorium.songfind.FoundSong
import app.noctorium.songfind.ListeningSource
import app.noctorium.songfind.Shazam
import app.noctorium.songfind.ShazamSignature
import app.noctorium.songfind.SongFindException
import app.noctorium.ui.icons.Icon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.TargetDataLine

/** The computer's default microphone, at the 16 kHz mono 16-bit Shazam's fingerprint is made from. */
internal class MicrophoneSource : ListeningSource {
    private val format = AudioFormat(ShazamSignature.SAMPLE_RATE.toFloat(), 16, 1, true, false)
    private val line: TargetDataLine = AudioSystem.getTargetDataLine(format).apply {
        open(format)
        start()
    }
    private var bytes = ByteArray(0)

    override suspend fun read(into: ShortArray, offset: Int, count: Int): Int = withContext(Dispatchers.IO) {
        val want = minOf(count, 1_600) * 2
        if (bytes.size < want) bytes = ByteArray(want)
        val got = line.read(bytes, 0, want)
        if (got <= 0) return@withContext -1
        for (i in 0 until got / 2) into[offset + i] = ((bytes[i * 2].toInt() and 0xff) or (bytes[i * 2 + 1].toInt() shl 8)).toShort()
        got / 2
    }

    override fun close() {
        line.stop()
        line.close()
    }
}

private sealed interface Finding {
    data class Listening(val heard: Float) : Finding
    data class Found(val song: FoundSong) : Finding
    data object NotFound : Finding
    data class Failed(val message: String) : Finding
}

/** Song Find's button, for the Search page's corner: listens, then plays the song here. */
@Composable
internal fun SongFindButton(state: AppState, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }, modifier = modifier) {
        Icon(Icons.Default.GraphicEq, contentDescription = "Song Find: which song is playing?")
    }
    if (open) SongFindDialog(state) { open = false }
}

@Composable
private fun SongFindDialog(state: AppState, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var finding by remember { mutableStateOf<Finding>(Finding.Listening(0f)) }
    var attempt by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(attempt) {
        finding = Finding.Listening(0f)
        finding = try {
            Shazam().listen(MicrophoneSource()) { finding = Finding.Listening(it) }?.let { Finding.Found(it) } ?: Finding.NotFound
        } catch (error: SongFindException) {
            Finding.Failed(error.message ?: "Shazam could not be asked")
        } catch (error: LineUnavailableException) {
            Finding.Failed("No microphone could be opened: ${error.message}")
        } catch (error: IllegalArgumentException) {
            Finding.Failed("This computer has no microphone that records at 16 kHz.")
        }
    }

    fun play(add: Boolean) {
        val song = (finding as? Finding.Found)?.song ?: return
        busy = true
        scope.launch {
            val track = state.playableFound(song)
            busy = false
            when {
                track == null -> finding = Finding.Failed("\"${song.title}\" was not found to play here")
                add -> { state.addToQueue(track); onClose() }
                else -> { state.playFromSearch(track); onClose() }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Song Find") },
        text = {
            Column(Modifier.widthIn(min = 360.dp)) {
                when (val now = finding) {
                    is Finding.Listening -> {
                        Text("Listening… play the song near the microphone.")
                        Spacer(Modifier.height(14.dp))
                        LinearProgressIndicator(progress = { now.heard }, modifier = Modifier.fillMaxWidth())
                    }
                    is Finding.Found -> Row(verticalAlignment = Alignment.CenterVertically) {
                        RemoteArtwork(now.song.cover, ProviderType.YOUTUBE_MUSIC, Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(now.song.title, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(now.song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            listOfNotNull(now.song.album, now.song.year).joinToString(" · ").takeIf(String::isNotEmpty)?.let {
                                Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Finding.NotFound -> Text("No song was recognised. Try it louder, or nearer the microphone.")
                    is Finding.Failed -> Text(now.message)
                }
            }
        },
        confirmButton = {
            when (finding) {
                is Finding.Found -> Row {
                    OutlinedButton({ play(add = true) }, enabled = !busy) { Text("Add to queue") }
                    Spacer(Modifier.width(8.dp))
                    Button({ play(add = false) }, enabled = !busy) { Text("Play") }
                }
                is Finding.Listening -> TextButton(onClose) { Text("Stop") }
                else -> Button({ attempt++ }) { Text("Try again") }
            }
        },
        dismissButton = { if (finding !is Finding.Listening) TextButton(onClose) { Text("Close") } },
    )
}

/**
 * What a TikTok link in Search is doing: reading it, finding its song (TikTok's name for the sound, then Shazam on
 * the sound itself), and the song in "From TikTok" -- or, when nobody knows the sound, a name asked for it.
 */
@Composable
internal fun TikTokCard(state: AppState, query: String) {
    val finding by state.tikTok.collectAsState()
    Column(
        Modifier.widthIn(max = 860.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).padding(20.dp),
    ) {
        Text("TikTok", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(10.dp))
        when (val now = finding) {
            app.noctorium.social.TikTokFinding.Idle -> {
                Text("Its song is found and put in “${app.noctorium.core.FROM_TIKTOK}”. Enter, or:")
                Spacer(Modifier.height(12.dp))
                Button({ state.openTikTok(query) }) { Text("Find its song") }
            }
            is app.noctorium.social.TikTokFinding.Working -> {
                Text(now.doing)
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            is app.noctorium.social.TikTokFinding.Naming -> {
                var name by remember(now) { mutableStateOf(now.sound.caption.substringBefore('#').trim().take(60)) }
                Text("Nobody knows this sound, so it was kept as it is. What should it be called?")
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.OutlinedTextField(name, { name = it.take(120) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Row {
                    TextButton({ state.clearTikTok() }) { Text("Throw away") }
                    Spacer(Modifier.width(8.dp))
                    Button({ state.keepTikTokSound(name) }) { Text("Keep it") }
                }
            }
            is app.noctorium.social.TikTokFinding.Done -> {
                Text(now.message)
                Spacer(Modifier.height(12.dp))
                Row {
                    OutlinedButton({ state.addToQueue(now.track) }) { Text("Add to queue") }
                    Spacer(Modifier.width(8.dp))
                    Button({ state.playFromSearch(now.track) }) { Text("Play") }
                }
            }
            is app.noctorium.social.TikTokFinding.Failed -> {
                Text(now.message)
                Spacer(Modifier.height(12.dp))
                Button({ state.openTikTok(query) }) { Text("Try again") }
            }
        }
    }
}