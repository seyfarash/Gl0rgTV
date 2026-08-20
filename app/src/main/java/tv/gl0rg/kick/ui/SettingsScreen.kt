package tv.gl0rg.kick.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.gl0rg.kick.BuildConfig
import tv.gl0rg.kick.ui.components.DestinationScaffold
import tv.gl0rg.kick.ui.components.SectionHeading
import tv.gl0rg.kick.ui.components.StatusMessage
import tv.gl0rg.kick.ui.components.TvActionButton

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
    val colors = Gl0rg.colors
    DestinationScaffold("Settings", onBack, modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            SectionHeading("Kick Session")
            Text(if (isLoggedIn) "Session linked" else "Not logged in", color = colors.muted)
            FixedActionRow {
                TvActionButton(
                    "Login / Refresh",
                    onClick = onRefreshLogin,
                    icon = Icons.Default.AccountCircle,
                    modifier = Modifier.width(190.dp)
                )
                TvActionButton("Sign Out", onClick = onSignOut, enabled = isLoggedIn, modifier = Modifier.width(190.dp))
            }

            SectionHeading("Appearance")
            FixedActionRow {
                ThemeOption.entries.forEach { option ->
                    TvActionButton(
                        option.displayName,
                        onClick = { onThemeChange(option) },
                        selected = option == themeOption,
                        modifier = Modifier.width(190.dp)
                    )
                }
            }

            SectionHeading("Playback")
            Text("Auto quality with selectable 1080p, 720p, and 480p in the player.", color = colors.muted, fontSize = 14.sp)

            SectionHeading("Updates")
            FixedActionRow {
                TvActionButton("Check Update", onClick = onCheckUpdate, modifier = Modifier.width(190.dp))
                TvActionButton(
                    "Install Update",
                    onClick = onInstallUpdate,
                    enabled = updateAvailable,
                    modifier = Modifier.width(190.dp)
                )
            }
            StatusMessage(updateStatus)

            SectionHeading("About")
            Text("Gl0rgTV ${BuildConfig.VERSION_NAME}", color = colors.muted, fontSize = 14.sp)
        }
    }
}

@Composable
private fun FixedActionRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) { content() }
}
