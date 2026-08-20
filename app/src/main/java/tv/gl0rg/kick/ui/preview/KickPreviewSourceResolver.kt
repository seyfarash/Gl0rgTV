package tv.gl0rg.kick.ui.preview

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import tv.gl0rg.kick.kick.KickClient
import tv.gl0rg.kick.kick.KickResult

class KickPreviewSourceResolver(
    private val kickClient: KickClient,
    private val maxCacheEntries: Int = 24
) : PreviewSourceResolver {
    private val cache = object : LinkedHashMap<String, String>(maxCacheEntries, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>): Boolean =
            size > maxCacheEntries
    }

    override suspend fun resolve(request: PreviewRequest): String? {
        request.hlsUrl?.takeIf(::isSignedHlsUrl)?.let { return it }
        cache[request.slug]?.let { return it }

        val resolved = when (val result = kickClient.getChannel(request.slug)) {
            is KickResult.Success -> result.value.stream?.hlsUrl?.takeIf(::isHlsUrl)
            is KickResult.Failure -> null
        }
        if (resolved != null) cache[request.slug] = resolved
        return resolved
    }

    private fun isHlsUrl(value: String): Boolean =
        value.toHttpUrlOrNull()?.encodedPath?.endsWith(".m3u8", ignoreCase = true) == true

    private fun isSignedHlsUrl(value: String): Boolean {
        val url = value.toHttpUrlOrNull() ?: return false
        return isHlsUrl(value) && !url.queryParameter("token").isNullOrBlank()
    }
}
