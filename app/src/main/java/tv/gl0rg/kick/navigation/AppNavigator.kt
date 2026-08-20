package tv.gl0rg.kick.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import tv.gl0rg.kick.AppRoute

class AppNavigator(start: AppRoute = AppRoute.Home) {
    private val history = ArrayDeque<AppRoute>()

    var current by mutableStateOf(start)
        private set

    fun navigate(route: AppRoute) {
        history.addLast(current)
        current = route
    }

    fun back(): Boolean {
        if (history.isEmpty()) return false
        current = history.removeLast()
        return true
    }

    fun reset(route: AppRoute) {
        history.clear()
        current = route
    }
}
