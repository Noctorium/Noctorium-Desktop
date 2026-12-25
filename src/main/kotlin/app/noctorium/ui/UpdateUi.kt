package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import app.noctorium.ui.skins.scrollingPage
import app.noctorium.ui.skins.AlertDialog
import app.noctorium.ui.skins.Button
import app.noctorium.ui.skins.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import app.noctorium.ui.skins.OutlinedButton
import app.noctorium.ui.skins.Switch
import app.noctorium.ui.skins.Text
import app.noctorium.ui.skins.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState

/**
 * Updating, from the desktop.
 *
 * Deliberately not a thing that happens on its own. Noctorium looks once at launch and says so if there is
 * something newer; replacing the application underneath somebody who is listening to music is not an
 * improvement, and a download of a quarter of a gigabyte is not something to start without being asked.
 */
@Composable
internal fun UpdatePanel(state: AppState) {
    val updates by state.updates.collectAsState()
    val settings by state.settings.collectAsState()
    val available = updates.available
    // Bound here because a property from another module cannot be smart cast, and the two branches below
    // both need to know it is really there.
    val file = available?.file

    Column(Modifier.scrollingPage().padding(bottom = chromeBottom())) {
        SettingsPanelCard {
            Text(
                if (available != null) t("Noctorium {0} is out", available.version) else t("Noctorium is up to date"),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                if (updates.currentVersion.isBlank()) {
                    t("This build does not say which version it is, so it cannot tell.")
                } else {
                    t("You have {0}.", updates.currentVersion)
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )

            if (available != null) {
                Spacer(Modifier.height(12.dp))
                when {
                    // Nothing this copy can install: an unzipped folder, or a release with no file for
                    // this platform. Saying so beats a button that cannot work.
                    !updates.canInstall || file == null -> Text(
                        t("This copy was not installed by an installer, so it cannot replace itself. The release page has the download."),
                        Modifier.widthIn(max = 520.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                    available.sha256 == null -> Text(
                        t("This release did not publish a checksum, so Noctorium will not run its installer. The release page has the download."),
                        Modifier.widthIn(max = 520.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                    else -> Text(
                        "${file?.name} · ${megabytes(file?.bytes ?: 0)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            }

            updates.downloading?.let { fraction ->
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator({ fraction }, Modifier.fillMaxWidth().widthIn(max = 520.dp))
                Text(
                    t("Downloading… {0}%", (fraction * 100).toInt()),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                if (available != null && updates.canInstall && file != null && available.sha256 != null) {
                    Button({ state.installUpdate() }, enabled = !updates.busy) {
                        Text(if (updates.downloading != null) t("Downloading…") else t("Download and install"))
                    }
                }
                if (available != null) {
                    OutlinedButton({ state.openReleasePage() }) { Text(t("What's new")) }
                }
                OutlinedButton({ state.checkForUpdates() }, enabled = !updates.busy) {
                    Text(if (updates.checking) t("Checking…") else t("Check now"))
                }
            }

            updates.message?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, Modifier.widthIn(max = 520.dp), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
            }

            Spacer(Modifier.height(16.dp))
            SettingAnchor(t("Look for updates automatically")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(settings.preferences.updates.checkOnLaunch, state::setUpdateCheckOnLaunch)
                    Spacer(Modifier.padding(horizontal = 6.dp))
                    Column {
                        Text(t("Look for updates automatically"), fontSize = 13.sp)
                        Text(
                            t("At start and every six hours. Nothing is downloaded without asking."),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }

        if (available != null && updates.canInstall) {
            Spacer(Modifier.height(14.dp))
            SettingsPanelCard {
                Text(t("What happens"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                AccountFact(t("The download is checked against the checksum published with the release."))
                AccountFact(t("The installer opens and asks, the same as if you had downloaded it yourself."))
                AccountFact(t("Noctorium closes so the installer can replace its files."))
                AccountFact(t("Your settings, sign-ins and downloads are kept: they live elsewhere."))
            }
        }
    }
}

private fun megabytes(bytes: Long): String =
    if (bytes <= 0) t("size unknown") else t("{0} MB", (bytes / 1_048_576.0).let { "%.0f".format(it) })

/**
 * The one time updating interrupts: the launch check found something and nobody has been told.
 *
 * Until now the answer only ever appeared on the settings screen, which means it only reached people
 * who already suspected there was something to find. A release can sit unnoticed for weeks that way.
 *
 * A question with two answers and no third state. Nothing counts down, nothing installs if the dialog
 * is ignored, and closing it by clicking away is the same as saying no. No is remembered, so this asks
 * once per version rather than once per launch -- and everything it offers stays in settings for
 * anybody who shuts it and then changes their mind.
 */
@Composable
internal fun UpdatePrompt(state: AppState) {
    val updates by state.updates.collectAsState()
    val offer = updates.prompt ?: return
    // Whether Noctorium can do it, or can only point: an unzipped copy has no installer to re-run, and a
    // release with no checksum is one this refuses to run unseen.
    val itself = updates.canInstall && offer.file != null && offer.sha256 != null
    AlertDialog(
        onDismissRequest = state::dismissUpdate,
        // Opaque even under glass. A pane of glass in the middle of the page is the effect; a modal you
        // can read the album titles through is a modal competing with what it is covering.
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f),
        title = { Text(t("Noctorium {0} is out", offer.version)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (updates.currentVersion.isBlank()) {
                        t("Do you want to update?")
                    } else {
                        t("You have {0}. Do you want to update?", updates.currentVersion)
                    },
                    fontSize = 13.sp,
                )
                Text(
                    if (itself) {
                        t("Noctorium downloads it and hands it to the installer, which asks again before anything is replaced. Close Noctorium when it says so.")
                    } else {
                        t("This copy cannot replace itself, so this opens the release page instead.")
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
        },
        confirmButton = {
            Button(state::acceptUpdate) { Text(if (itself) t("Update") else t("Open the release page")) }
        },
        dismissButton = { TextButton(state::dismissUpdate) { Text(t("Not now")) } },
    )
}
