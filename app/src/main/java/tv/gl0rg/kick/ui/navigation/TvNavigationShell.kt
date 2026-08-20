package tv.gl0rg.kick.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.gl0rg.kick.ui.Gl0rg

data class TvNavDestination(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit
)

@Composable
fun TvNavigationShell(
    railOpen: Boolean,
    destinations: List<TvNavDestination>,
    restoreTarget: HomeFocusTarget?,
    onRailOpenChange: (Boolean) -> Unit,
    onRestoreFocus: (HomeFocusTarget) -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val firstItemFocusRequester = remember { FocusRequester() }

    Box(Modifier.fillMaxSize()) {
        content()
        AnimatedVisibility(
            visible = railOpen,
            enter = slideInHorizontally { -it },
            exit = slideOutHorizontally { -it },
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Column(
                modifier = Modifier
                    .testTag("nav-rail")
                    .fillMaxHeight()
                    .width(260.dp)
                    .background(Color(0xF7060807))
                    .padding(horizontal = 20.dp, vertical = 42.dp)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight) {
                            onRailOpenChange(false)
                            restoreTarget?.let(onRestoreFocus)
                            true
                        } else {
                            false
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                destinations.forEachIndexed { index, destination ->
                    TvNavigationItem(
                        destination = destination,
                        modifier = if (index == 0) {
                            Modifier.focusRequester(firstItemFocusRequester)
                        } else {
                            Modifier
                        }
                    )
                }
            }
        }
    }

    LaunchedEffect(railOpen) {
        if (railOpen) {
            withFrameNanos { }
            runCatching { firstItemFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = railOpen) {
        onRailOpenChange(false)
        restoreTarget?.let(onRestoreFocus)
    }
}

@Composable
private fun TvNavigationItem(
    destination: TvNavDestination,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val colors = Gl0rg.colors
    Row(
        modifier = modifier
            .testTag("nav-${destination.key}")
            .width(220.dp)
            .background(
                color = when {
                    focused -> colors.accent
                    destination.selected -> colors.surfaceFocus
                    else -> Color.Transparent
                },
                shape = RoundedCornerShape(6.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = destination.onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val contentColor = if (focused) colors.accentText else colors.text
        Icon(destination.icon, contentDescription = null, tint = contentColor)
        Text(destination.label, color = contentColor, fontSize = 18.sp)
    }
}
