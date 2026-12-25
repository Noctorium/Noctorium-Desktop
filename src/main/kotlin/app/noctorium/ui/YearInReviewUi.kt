package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.account.YearInReview
import app.noctorium.core.AppState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Whether Home's top bar offers the year in review: through December, as the year ends. */
/** A front-end asked for the year in review: Home opens it. */
internal val yearInReviewAsked = kotlinx.coroutines.flow.MutableStateFlow(false)

internal fun yearInReviewSeason(): Boolean = java.time.LocalDate.now().monthValue == 12

/** One page of the year in review: a big line and what it is about. */
private data class ReviewPage(val big: String, val about: String, val list: List<String> = emptyList())

private fun pages(review: YearInReview): List<ReviewPage> = listOfNotNull(
    ReviewPage(t("{0} hours", review.hours), t("{0}: {1} plays of {2} songs.", review.span, review.streams, review.songs)),
    review.topTracks.takeIf { it.isNotEmpty() }?.let { tracks ->
        ReviewPage(t("Your top songs"), t("Played most"), tracks.mapIndexed { i, t -> t("{0}. {1} — {2} · {3} plays", i + 1, t.title, t.artist, t.streams) })
    },
    review.topArtists.takeIf { it.isNotEmpty() }?.let { artists ->
        ReviewPage(t("Your top artists"), t("Heard most"), artists.mapIndexed { i, a -> t("{0}. {1} · {2} plays", i + 1, a.artist, a.streams) })
    },
    review.topService?.let { (name, share) -> ReviewPage(name, t("{0}% of your plays were on {1}.", share, name)) },
    ReviewPage(t("{0} days", review.longestStreak), t("Your longest streak: days in a row with something playing.")),
    review.busiestHour?.let { hour ->
        ReviewPage(YearInReview.hourName(hour), t("Your busiest hour{0}", (review.busiestDay?.let { t(", and {0} your busiest day.", YearInReview.dayName(it)) } ?: ".")))
    },
)

/** The year in review, page by page, ending on a card to save as a picture. Made from the account's stats. */
@Composable
internal fun YearInReviewDialog(state: AppState, close: () -> Unit) {
    var review by remember { mutableStateOf<YearInReview?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(0) }
    var said by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val card = rememberGraphicsLayer()
    LaunchedEffect(Unit) {
        review = state.yearInReview()
        if (review == null) problem = state.yearInReviewProblem()
    }
    val all = review?.let(::pages).orEmpty()
    val last = page >= all.size
    AlertDialog(
        onDismissRequest = close,
        title = { Text(review?.span ?: t("Your year")) },
        text = {
            Box(Modifier.width(420.dp).height(300.dp), contentAlignment = Alignment.Center) {
                when {
                    problem != null -> Text(problem!!, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    review == null -> CircularProgressIndicator()
                    else -> Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .drawWithContent { card.record { this@drawWithContent.drawContent() }; drawLayer(card) }
                            .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface)))
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (last) {
                            val r = review!!
                            Text(t("{0} in Noctorium", r.span), fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(t("{0} hours · {1} plays", r.hours, r.streams), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            r.topTracks.firstOrNull()?.let { Text(t("Top song: {0} — {1}", it.title, it.artist)) }
                            r.topArtists.firstOrNull()?.let { Text(t("Top artist: {0}", it.artist)) }
                            r.topService?.let { Text(t("Mostly on {0}", it.first)) }
                            Text(t("Longest streak: {0} days", r.longestStreak))
                        } else {
                            val p = all[page]
                            Text(p.big, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(p.about)
                            p.list.forEach { Text(it, fontSize = 13.sp) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                said?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp)) }
                if (review != null && page > 0) TextButton({ page-- }) { Text(t("Back")) }
                if (review != null && !last) TextButton({ page++ }) { Text(if (page == all.size - 1) t("Your card") else t("Next")) }
                if (review != null && last) TextButton({
                    scope.launch {
                        val png = org.jetbrains.skia.Image.makeFromBitmap(card.toImageBitmap().asSkiaBitmap())
                            .encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)?.bytes ?: return@launch
                        said = withContext(Dispatchers.IO) { savePicture(png) }
                    }
                }) { Text(t("Save picture")) }
                TextButton(close) { Text(t("Close")) }
            }
        },
    )
}

/** Writes [png] where the listener says; what to tell them, or null when they closed the dialog. */
private fun savePicture(png: ByteArray): String? {
    val dialog = java.awt.FileDialog(null as java.awt.Frame?, t("Save your year"), java.awt.FileDialog.SAVE)
    dialog.file = "noctorium-year.png"
    dialog.isVisible = true
    val folder = dialog.directory ?: return null
    val file = dialog.file ?: return null
    return runCatching { File(folder, file).writeBytes(png); t("Saved as {0}.", file) }.getOrElse { t("It could not be saved: {0}", it.message) }
}
