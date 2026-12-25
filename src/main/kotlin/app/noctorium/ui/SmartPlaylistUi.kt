package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import app.noctorium.ui.icons.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.domain.ProviderType
import app.noctorium.playlists.SmartOrder
import app.noctorium.playlists.SmartPlaylists
import app.noctorium.playlists.SmartRule
import app.noctorium.playlists.SmartRuleKind
import app.noctorium.playlists.SmartRules

/** The services a smart playlist's service rule offers, by the code it keeps. */
internal val SMART_SERVICES = listOf(
    ProviderType.YOUTUBE_MUSIC, ProviderType.SOUNDCLOUD, ProviderType.SPOTIFY, ProviderType.BANDCAMP,
    ProviderType.APPLE_MUSIC, ProviderType.DEEZER, ProviderType.TIDAL, ProviderType.LOCAL,
)

/** What a rule's value is: a number, a service, a name, or nothing. */
internal fun SmartRuleKind.value(): String = when (this) {
    SmartRuleKind.LIKED, SmartRuleKind.NOT_LIKED -> "none"
    SmartRuleKind.SERVICE -> "service"
    SmartRuleKind.ARTIST -> "text"
    else -> "number"
}

/** A new rule of [kind], with a sensible value to start from. */
internal fun SmartRuleKind.fresh(): SmartRule = when (this) {
    SmartRuleKind.PLAYED_WITHIN_DAYS, SmartRuleKind.NOT_PLAYED_WITHIN_DAYS -> SmartRule(this, 30)
    SmartRuleKind.NEW_WITHIN_DAYS -> SmartRule(this, 7)
    SmartRuleKind.PLAYED_AT_LEAST -> SmartRule(this, 3)
    SmartRuleKind.SHORTER_THAN_SECONDS -> SmartRule(this, 150)
    SmartRuleKind.LONGER_THAN_SECONDS -> SmartRule(this, 360)
    SmartRuleKind.SERVICE -> SmartRule(this, text = ProviderType.YOUTUBE_MUSIC.name)
    else -> SmartRule(this)
}

/**
 * Makes a smart playlist, or changes one's rules: its name (when making one), the six ready-made ones to start from,
 * every rule or any, each rule with its one value, how many songs at most, and their order.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SmartPlaylistDialog(
    title: String,
    initialName: String,
    initial: SmartRules,
    readyMade: Boolean,
    finish: (String?, SmartRules?) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var rules by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = { finish(null, null) },
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (readyMade) {
                    OutlinedTextField(name, { name = it.take(120) }, label = { Text(t("Playlist name")) }, singleLine = true, modifier = Modifier.fillMaxWidth().tracksTyping())
                    Text(t("Start from"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmartPlaylists.READY_MADE.forEach { (made, madeRules) ->
                            OutlinedButton({ name = made; rules = madeRules }) { Text(made, fontSize = 12.sp) }
                        }
                    }
                }
                ChoiceRow(t("Songs that match"), listOf(true, false), rules.matchAll, { if (it) t("Every rule") else t("Any rule") }) { rules = rules.copy(matchAll = it) }
                rules.rules.forEachIndexed { index, rule ->
                    RuleRow(rule, { changed -> rules = rules.copy(rules = rules.rules.toMutableList().also { it[index] = changed }) }) {
                        rules = rules.copy(rules = rules.rules.filterIndexed { at, _ -> at != index })
                    }
                }
                AddRule { kind -> rules = rules.copy(rules = rules.rules + kind.fresh()) }
                if (rules.rules.isEmpty()) {
                    Text(t("With no rules, every song played here or in your playlists."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
                ChoiceRow(t("At most"), listOf(25, 50, 100, 200, SmartPlaylists.MAX_LIMIT), rules.limit, { t("{0} songs", it) }) { rules = rules.copy(limit = it) }
                ChoiceRow(t("In order"), SmartOrder.entries, rules.order, SmartOrder::label) { rules = rules.copy(order = it) }
                Text(
                    t("Chosen from the songs played on this computer and the songs in your playlists, again each time it is opened."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }
        },
        confirmButton = { Button({ finish(name, rules) }, enabled = name.isNotBlank()) { Text(if (readyMade) t("Create") else t("Save")) } },
        dismissButton = { OutlinedButton({ finish(null, null) }) { Text(t("Cancel")) } },
    )
}

@Composable
private fun RuleRow(rule: SmartRule, change: (SmartRule) -> Unit, remove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(rule.kind.label.replace(" …", "").replace("…", ""), Modifier.width(210.dp), fontSize = 13.sp)
        when (rule.kind.value()) {
            "number" -> OutlinedTextField(
                rule.number.toString(),
                { typed -> change(rule.copy(number = typed.filter(Char::isDigit).take(5).toIntOrNull() ?: 0)) },
                singleLine = true,
                modifier = Modifier.width(110.dp).tracksTyping(),
            )
            "text" -> OutlinedTextField(rule.text, { change(rule.copy(text = it.take(80))) }, singleLine = true, placeholder = { Text(t("Name")) }, modifier = Modifier.width(200.dp).tracksTyping())
            "service" -> ServicePicker(rule.text) { change(rule.copy(text = it)) }
            else -> Spacer(Modifier.width(1.dp))
        }
        Spacer(Modifier.weight(1f))
        IconButton(remove) { Icon(Icons.Default.Close, t("Remove this rule"), Modifier.size(18.dp)) }
    }
}

@Composable
private fun ServicePicker(code: String, choose: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        OutlinedButton({ open = true }) { Text(runCatching { ProviderType.valueOf(code).displayName }.getOrDefault(code)) }
        DropdownMenu(open, { open = false }) {
            SMART_SERVICES.forEach { service ->
                DropdownMenuItem({ Text(service.displayName) }, { open = false; choose(service.name) })
            }
        }
    }
}

@Composable
private fun AddRule(add: (SmartRuleKind) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        TextButton({ open = true }) { Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(t("Add a rule")) }
        DropdownMenu(open, { open = false }) {
            SmartRuleKind.entries.forEach { kind ->
                DropdownMenuItem({ Text(kind.label) }, { open = false; add(kind) })
            }
        }
    }
}
