package tv.gl0rg.kick.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.gl0rg.kick.ui.Gl0rg

private val TvShape = RoundedCornerShape(6.dp)

@Composable
fun TvIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var focused by remember { mutableStateOf(false) }
    val colors = Gl0rg.colors
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(52.dp)
            .onFocusChanged { focused = it.isFocused }
            .background(if (focused) colors.accent else colors.surface, TvShape)
            .border(2.dp, if (focused) colors.text else colors.outline, TvShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused) colors.accentText else colors.text
        )
    }
}

@Composable
fun TvActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true
) {
    var focused by remember { mutableStateOf(false) }
    val colors = Gl0rg.colors
    val active = focused || selected
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = TvShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (active) colors.accent else colors.surfaceAlt,
            contentColor = if (active) colors.accentText else colors.text,
            disabledContainerColor = colors.surface,
            disabledContentColor = colors.muted
        ),
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                val scale = if (focused) 1.04f else 1f
                scaleX = scale
                scaleY = scale
            }
            .border(2.dp, if (focused) colors.text else colors.outline, TvShape)
            .onFocusChanged { focused = it.isFocused }
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon?.let { Icon(it, contentDescription = null) }
            Text(label, fontSize = 16.sp)
        }
    }
}

@Composable
fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        color = Gl0rg.colors.text,
        fontSize = 22.sp,
        modifier = modifier
    )
}

@Composable
fun StatusMessage(
    message: String?,
    modifier: Modifier = Modifier
) {
    message?.let {
        Text(
            text = it,
            color = Gl0rg.colors.muted,
            fontSize = 15.sp,
            modifier = modifier
        )
    }
}

@Composable
fun DestinationScaffold(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = Gl0rg.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 42.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            onBack?.let {
                TvIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = it
                )
            }
            Text(title, color = colors.text, fontSize = 28.sp)
        }
        content()
    }
}

@Composable
fun EmptyRowState(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    Box(modifier = modifier.height(72.dp), contentAlignment = Alignment.CenterStart) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(message, color = Gl0rg.colors.muted, fontSize = 15.sp)
            onRetry?.let { TvActionButton("Retry", onClick = it) }
        }
    }
}
