package tv.gl0rg.kick.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.gl0rg.kick.kick.LoginPhase
import tv.gl0rg.kick.ui.components.DestinationScaffold
import tv.gl0rg.kick.ui.components.StatusMessage
import tv.gl0rg.kick.ui.components.TvActionButton

@Composable
fun LoginScreen(
    localLoginUrl: String?,
    statusMessage: String?,
    phase: LoginPhase,
    onBack: () -> Unit,
    onRestartServer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Gl0rg.colors
    DestinationScaffold("Link Kick Session", onBack, modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            localLoginUrl?.let { QrCode(it) }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(phase.label, color = phase.color(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("1. Connect your phone or computer to the same Wi-Fi as this TV.", color = colors.text)
                Text("2. Scan the QR code or open this local address:", color = colors.text)
                Text(localLoginUrl ?: "Starting login link...", color = colors.accent)
                Text("3. Use the helper's Login to Kick link. It opens the real kick.com sign-in page.", color = colors.text)
                Text("4. After signing in, open browser developer tools, choose Network, refresh Kick, select a kick.com request, and copy the Cookie request header.", color = colors.text)
                Text("5. Paste that Cookie value into the helper and submit it. The page closes after the TV validates the session.", color = colors.text)
                TvActionButton("New Login Link", onClick = onRestartServer)
                StatusMessage(statusMessage)
                Text("Kick keeps the session active until its cookie expires or you sign out.", color = colors.muted, fontSize = 13.sp)
            }
        }
    }
}

private val LoginPhase.label: String
    get() = when (this) {
        LoginPhase.Waiting -> "Waiting for login"
        LoginPhase.InvalidCookie -> "Cookie not recognized. Try again."
        LoginPhase.Linked -> "Session linked"
    }

@Composable
private fun LoginPhase.color() = when (this) {
    LoginPhase.Waiting, LoginPhase.Linked -> Gl0rg.colors.accent
    LoginPhase.InvalidCookie -> Gl0rg.colors.live
}
