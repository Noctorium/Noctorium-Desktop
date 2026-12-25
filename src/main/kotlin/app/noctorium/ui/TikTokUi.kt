package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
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
                Text(t("Its song is found and put in “{0}”. Enter, or:", app.noctorium.core.FROM_TIKTOK))
                Spacer(Modifier.height(12.dp))
                Button({ state.openTikTok(query) }) { Text(t("Find its song")) }
            }
            is app.noctorium.social.TikTokFinding.Working -> {
                Text(now.doing)
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            is app.noctorium.social.TikTokFinding.Naming -> {
                var name by remember(now) { mutableStateOf(now.sound.caption.substringBefore('#').trim().take(60)) }
                Text(t("Nobody knows this sound, so it was kept as it is. What should it be called?"))
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.OutlinedTextField(name, { name = it.take(120) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Row {
                    TextButton({ state.clearTikTok() }) { Text(t("Throw away")) }
                    Spacer(Modifier.width(8.dp))
                    Button({ state.keepTikTokSound(name) }) { Text(t("Keep it")) }
                }
            }
            is app.noctorium.social.TikTokFinding.Done -> {
                Text(now.message)
                Spacer(Modifier.height(12.dp))
                Row {
                    OutlinedButton({ state.addToQueue(now.track) }) { Text(t("Add to queue")) }
                    Spacer(Modifier.width(8.dp))
                    Button({ state.playFromSearch(now.track) }) { Text(t("Play")) }
                }
            }
            is app.noctorium.social.TikTokFinding.Failed -> {
                Text(now.message)
                Spacer(Modifier.height(12.dp))
                Button({ state.openTikTok(query) }) { Text(t("Try again")) }
            }
        }
    }
}
