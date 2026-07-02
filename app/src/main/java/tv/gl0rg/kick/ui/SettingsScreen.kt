package tv.gl0rg.kick.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    themeOption: ThemeOption,
    onThemeChange: (ThemeOption) -> Unit,
    onSignOut: () -> Unit,
    isLoggedIn: Boolean,
    onRefreshLogin: () -> Unit,
    updateStatus: String?,
    updateAvailable: Boolean,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    TvShell(
        modifier = modifier,
        navActions = listOf(
            TvNavAction("Back", onClick = onBack),
            TvNavAction("Settings", selected = true) {}
        )
    ) {
        S0undLikeCanvas {
            ScreenTitle(
                title = "Settings",
                subtitle = "Appearance, playback, and account."
            )
            Column {
                SectionHeader("Theme")
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ThemeOption.entries.forEach { option ->
                        CategoryChip(
                            label = option.displayName,
                            onClick = { onThemeChange(option) },
                            selected = option == themeOption
                        )
                    }
                }
            }
            Column {
                SectionHeader("Account")
                Spacer(Modifier.height(14.dp))
                InfoTile(
                    title = if (isLoggedIn) "Kick session linked" else "Not logged in",
                    body = if (isLoggedIn) {
                        "Use Login / Refresh if Kick asks for a new session."
                    } else {
                        "Login / Refresh opens the phone QR login helper."
                    },
                    modifier = Modifier.fillMaxWidth(0.72f)
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton("Login / Refresh", onClick = onRefreshLogin)
                    TvButton("Sign Out", onClick = onSignOut)
                }
            }
            Column {
                SectionHeader("Playback")
                Spacer(Modifier.height(14.dp))
                InfoTile(
                    title = "Native player first",
                    body = "Streams play natively with quality control (Auto, 1080p, 720p, 480p) behind the ⚙ button. Kick WebView is the fallback. OK shows controls; Back exits.",
                    modifier = Modifier.fillMaxWidth(0.72f)
                )
            }
            Column {
                SectionHeader("Updates")
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton("Check Update", onClick = onCheckUpdate)
                    TvButton("Install Update", onClick = onInstallUpdate, enabled = updateAvailable)
                }
            }
            StatusText(updateStatus)
        }
    }
}
