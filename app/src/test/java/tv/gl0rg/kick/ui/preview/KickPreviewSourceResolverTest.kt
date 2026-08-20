package tv.gl0rg.kick.ui.preview

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.gl0rg.kick.kick.KickChannel
import tv.gl0rg.kick.kick.KickClient
import tv.gl0rg.kick.kick.KickResult
import tv.gl0rg.kick.kick.KickSearchResults
import tv.gl0rg.kick.kick.KickStream
import tv.gl0rg.kick.kick.KickVideo

class KickPreviewSourceResolverTest {
    @Test
    fun unsignedListUrlIsReplacedBySignedChannelUrl() = runTest {
        val signed = "https://cdn.example/live.m3u8?token=signed"
        val client = RecordingKickClient(
            channelResult = KickResult.Success(
                KickChannel(
                    slug = "alice",
                    displayName = "Alice",
                    avatarUrl = null,
                    bannerUrl = null,
                    stream = KickStream("alice", "Live", null, null, 1, false, signed)
                )
            )
        )
        val resolver = KickPreviewSourceResolver(client)

        val result = resolver.resolve(
            PreviewRequest("alice", "https://cdn.example/live.m3u8")
        )

        assertEquals(signed, result)
        assertEquals(1, client.channelCalls)
    }
    @Test
    fun signedDirectHlsSkipsChannelLookup() = runTest {
        val client = RecordingKickClient()
        val resolver = KickPreviewSourceResolver(client)

        val result = resolver.resolve(PreviewRequest("alice", "https://cdn/direct.m3u8?token=signed"))

        assertEquals("https://cdn/direct.m3u8?token=signed", result)
        assertEquals(0, client.channelCalls)
    }

    @Test
    fun missingHlsResolvesChannelOnceThenUsesCache() = runTest {
        val client = RecordingKickClient(
            channelResult = KickResult.Success(
                KickChannel(
                    slug = "alice",
                    displayName = "Alice",
                    avatarUrl = null,
                    bannerUrl = null,
                    stream = KickStream(
                        slug = "alice",
                        title = "Live",
                        category = "Chat",
                        thumbnailUrl = null,
                        viewerCount = 10,
                        isMature = false,
                        hlsUrl = "https://cdn/resolved.m3u8"
                    )
                )
            )
        )
        val resolver = KickPreviewSourceResolver(client)

        assertEquals("https://cdn/resolved.m3u8", resolver.resolve(PreviewRequest("alice", null)))
        assertEquals("https://cdn/resolved.m3u8", resolver.resolve(PreviewRequest("alice", null)))
        assertEquals(1, client.channelCalls)
    }

    @Test
    fun failedChannelLookupReturnsNoSource() = runTest {
        val resolver = KickPreviewSourceResolver(
            RecordingKickClient(KickResult.Failure("offline"))
        )

        assertNull(resolver.resolve(PreviewRequest("alice", null)))
    }

    private class RecordingKickClient(
        private val channelResult: KickResult<KickChannel> = KickResult.Failure("unused")
    ) : KickClient {
        var channelCalls = 0

        override suspend fun getChannel(slug: String): KickResult<KickChannel> {
            channelCalls++
            return channelResult
        }

        override suspend fun searchChannels(query: String) =
            KickResult.Success(KickSearchResults(emptyList(), emptyList()))

        override suspend fun getLiveStreams() = KickResult.Success(emptyList<KickStream>())

        override suspend fun getCategoryStreams(categorySlug: String) =
            KickResult.Success(emptyList<KickStream>())

        override suspend fun getFollowedChannels() = KickResult.Success(emptyList<KickChannel>())

        override suspend fun getChannelVideos(slug: String) = KickResult.Success(emptyList<KickVideo>())
    }
}
