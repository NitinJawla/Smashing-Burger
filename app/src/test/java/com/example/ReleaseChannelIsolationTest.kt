package com.example

import com.example.data.remote.ReleaseVersionHelper
import com.example.data.remote.UpdateChannel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseChannelIsolationTest {

    @Test
    fun liveChannel_rejectsAllTestingAndPrereleaseTags() {
        assertFalse(ReleaseVersionHelper.matchesChannel(true, "v1.0.1", UpdateChannel.LIVE))
        assertFalse(ReleaseVersionHelper.matchesChannel(false, "testing-build-4", UpdateChannel.LIVE))
        assertFalse(ReleaseVersionHelper.matchesChannel(false, "1.0.0-test.2", UpdateChannel.LIVE))
        assertFalse(ReleaseVersionHelper.matchesChannel(false, "v1.0.1-beta.1", UpdateChannel.LIVE))
        assertFalse(ReleaseVersionHelper.matchesChannel(false, "v1.0.1-alpha", UpdateChannel.LIVE))
        assertFalse(ReleaseVersionHelper.matchesChannel(false, "v1.0.1-staging", UpdateChannel.LIVE))
        assertFalse(ReleaseVersionHelper.matchesChannel(false, "v1.0.1-pre", UpdateChannel.LIVE))
    }

    @Test
    fun liveChannel_acceptsOnlyPromotedLiveReleases() {
        assertTrue(ReleaseVersionHelper.matchesChannel(false, "v1.0.0", UpdateChannel.LIVE))
        assertTrue(ReleaseVersionHelper.matchesChannel(false, "v1.0.1", UpdateChannel.LIVE))
        assertTrue(ReleaseVersionHelper.matchesChannel(false, "v1.2.0", UpdateChannel.LIVE))
    }

    @Test
    fun testingChannel_acceptsPrereleaseAndTestingTagsOnly() {
        assertTrue(ReleaseVersionHelper.matchesChannel(true, "testing-build-1", UpdateChannel.TESTING))
        assertTrue(ReleaseVersionHelper.matchesChannel(false, "1.0.0-test.1", UpdateChannel.TESTING))
        assertTrue(ReleaseVersionHelper.matchesChannel(true, "v1.0.2", UpdateChannel.TESTING))
        assertFalse(ReleaseVersionHelper.matchesChannel(false, "v1.0.0", UpdateChannel.TESTING))
        assertFalse(ReleaseVersionHelper.matchesChannel(false, "v1.0.1", UpdateChannel.TESTING))
    }

    @Test
    fun isRemoteLiveNewer_comparesSemverProperly() {
        assertTrue(ReleaseVersionHelper.isRemoteLiveNewer("v1.0.1", "v1.0.0"))
        assertTrue(ReleaseVersionHelper.isRemoteLiveNewer("v1.1.0", "v1.0.9"))
        assertFalse(ReleaseVersionHelper.isRemoteLiveNewer("v1.0.0", "v1.0.0"))
        assertFalse(ReleaseVersionHelper.isRemoteLiveNewer("v1.0.0", "v1.0.2"))
    }
}
