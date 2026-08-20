package tv.gl0rg.kick.ui.home

data class HomeSectionState<T>(
    val data: T,
    val loading: Boolean = false,
    val error: String? = null
)
