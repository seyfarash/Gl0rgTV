package tv.gl0rg.kick.navigation

class LatestRequestGate {
    private var generation = 0L

    fun next(): Long = ++generation

    fun isCurrent(request: Long): Boolean = request == generation
}
