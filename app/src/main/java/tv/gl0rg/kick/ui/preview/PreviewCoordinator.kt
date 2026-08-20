package tv.gl0rg.kick.ui.preview

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PreviewRequest(
    val slug: String,
    val hlsUrl: String?
)

sealed interface PreviewState {
    data object Idle : PreviewState
    data class Loading(val slug: String) : PreviewState
    data class Playing(val slug: String) : PreviewState
    data class Failed(val slug: String) : PreviewState
}

interface PreviewSourceResolver {
    suspend fun resolve(request: PreviewRequest): String?
}

interface PreviewEngine {
    fun setErrorListener(listener: () -> Unit) = Unit
    fun play(url: String)
    fun stop()
    fun release()
}

class PreviewCoordinator(
    private val scope: CoroutineScope,
    private val resolver: PreviewSourceResolver,
    private val engine: PreviewEngine,
    private val delayMillis: Long = 350L
) {
    private val mutableState = MutableStateFlow<PreviewState>(PreviewState.Idle)
    val state: StateFlow<PreviewState> = mutableState.asStateFlow()

    private var job: Job? = null
    private var requestedSlug: String? = null
    private var closed = false

    init {
        engine.setErrorListener {
            val slug = requestedSlug ?: return@setErrorListener
            job?.cancel()
            job = null
            engine.stop()
            mutableState.value = PreviewState.Failed(slug)
        }
    }

    fun focus(request: PreviewRequest) {
        if (closed) return
        job?.cancel()
        engine.stop()
        requestedSlug = request.slug
        mutableState.value = PreviewState.Loading(request.slug)
        job = scope.launch {
            delay(delayMillis)
            val url = runCatching { resolver.resolve(request) }.getOrNull()
            ensureActive()
            if (requestedSlug != request.slug) return@launch
            if (url == null) {
                mutableState.value = PreviewState.Failed(request.slug)
            } else {
                engine.play(url)
                mutableState.value = PreviewState.Playing(request.slug)
            }
        }
    }

    fun blur(slug: String) {
        if (requestedSlug == slug) clear()
    }

    fun clear() {
        job?.cancel()
        job = null
        requestedSlug = null
        engine.stop()
        mutableState.value = PreviewState.Idle
    }

    fun close() {
        if (closed) return
        clear()
        closed = true
        engine.release()
    }
}
