package tv.gl0rg.kick.ui.navigation

import androidx.compose.ui.input.key.Key

enum class HomeRowKey {
    SEARCH,
    FOLLOWED_LIVE,
    FOLLOWED_CHANNELS,
    CATEGORIES,
    CATEGORY_STREAMS,
    TOP_STREAMERS,
    SETTINGS
}

data class HomeFocusTarget(
    val row: HomeRowKey,
    val itemKey: String
)

class HomeFocusState {
    private val rowItems = mutableMapOf<HomeRowKey, String>()
    private var target: HomeFocusTarget? = null

    fun record(row: HomeRowKey, itemKey: String) {
        rowItems[row] = itemKey
        target = HomeFocusTarget(row, itemKey)
    }

    fun lastItem(row: HomeRowKey): String? = rowItems[row]

    fun lastTarget(): HomeFocusTarget? = target

    fun clear() {
        rowItems.clear()
        target = null
    }
}

object HomeNavigationPolicy {
    fun opensRail(itemIndex: Int, key: Key): Boolean =
        itemIndex == 0 && key == Key.DirectionLeft
}
