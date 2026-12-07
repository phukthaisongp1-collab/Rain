package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DashManifestParserTest {
    private val parser = DashManifestParser()

    @Test
    fun parsesStaticFmp4RepresentationsWithDurationTemplate() {
        val manifest = parser.parse(
            mpd(
                """
                <AdaptationSet contentType="video" mimeType="video/mp4" codecs="avc1.64001f">
                    <SegmentTemplate timescale="1" duration="2" initialization="video/@D@RepresentationID@D@/init.mp4" media="video/@D@RepresentationID@D@/seg-@D@Number@D@.m4s"/>
                    <Representation id="v1" bandwidth="500000" width="1280" height="720"/>
                </AdaptationSet>
                <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
                    <SegmentTemplate timescale="1" duration="2" initialization="audio/@D@RepresentationID@D@/init.mp4" media="audio/@D@RepresentationID@D@/seg-@D@Number@D@.m4s"/>
                    <Representation id="a1" bandwidth="128000"/>
                </AdaptationSet>
                """
            ),
            "https://media.example/path/manifest.mpd"
        )

        assertEquals(4_000L, manifest.durationMs)
        assertEquals(1, manifest.videoRepresentations.size)
        assertEquals(1, manifest.audioRepresentations.size)
        assertEquals("https://media.example/path/video/v1/init.mp4", manifest.videoRepresentations.single().initializationUrl)
        assertEquals("https://media.example/path/video/v1/seg-1.m4s", manifest.videoRepresentations.single().segments.first().url)
        assertEquals(2, manifest.videoRepresentations.single().segments.size)
    }

    @Test
    fun parsesFiniteSegmentTimelineAndBaseUrl() {
        val xml = """
            <MPD type="static" mediaPresentationDuration="PT4S">
              <BaseURL>assets/</BaseURL>
              <Period duration="PT4S">
                <AdaptationSet contentType="video" mimeType="video/mp4" codecs="avc1.64001f">
                  <SegmentTemplate timescale="1" initialization="v-init.mp4" media="v-@D@Time@D@.m4s">
                    <SegmentTimeline><S t="0" d="2"/><S d="2"/></SegmentTimeline>
                  </SegmentTemplate>
                  <Representation id="v" bandwidth="100000" width="640" height="360"/>
                </AdaptationSet>
                <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
                  <SegmentTemplate timescale="1" initialization="a-init.mp4" media="a-@D@Time@D@.m4s">
                    <SegmentTimeline><S t="0" d="2"/><S d="2"/></SegmentTimeline>
                  </SegmentTemplate>
                  <Representation id="a" bandwidth="64000"/>
                </AdaptationSet>
              </Period>
            </MPD>
        """.trimIndent()
        val result = parser.parse(xml.replace("@D@", 36.toChar().toString()).toByteArray(), "https://media.example/root/manifest.mpd")
        assertEquals("https://media.example/root/assets/v-init.mp4", result.videoRepresentations.single().initializationUrl)
        assertEquals("https://media.example/root/assets/v-2.m4s", result.videoRepresentations.single().segments[1].url)
    }

    @Test
    fun rejectsDynamicDrmAndOpenEndedTimeline() {
        val dynamic = mpd(sampleAdaptations(), type = "dynamic")
        assertThrows(IllegalArgumentException::class.java) {
            parser.parse(dynamic, "https://media.example/manifest.mpd")
        }
        val drm = mpd(
            "<ContentProtection schemeIdUri=\"urn:uuid:00000000-0000-0000-0000-000000000000\"/>" + sampleAdaptations()
        )
        assertThrows(IllegalArgumentException::class.java) {
            parser.parse(drm, "https://media.example/manifest.mpd")
        }
        val openTimeline = mpd(
            sampleAdaptations().replace(
                "<SegmentTemplate timescale=\"1\" duration=\"2\" initialization=\"v-init.mp4\" media=\"v-@D@Number@D@.m4s\"/>",
                "<SegmentTemplate timescale=\"1\" initialization=\"v-init.mp4\" media=\"v-@D@Time@D@.m4s\"><SegmentTimeline><S d=\"2\" r=\"-1\"/></SegmentTimeline></SegmentTemplate>"
            )
        )
        assertThrows(IllegalArgumentException::class.java) {
            parser.parse(openTimeline, "https://media.example/manifest.mpd")
        }
    }

    @Test
    fun parsesFiniteSegmentListWithByteRanges() {
        val xml = """
            <MPD type="static" mediaPresentationDuration="PT4S">
              <Period duration="PT4S">
                <AdaptationSet contentType="video" mimeType="video/mp4" codecs="avc1.64001f">
                  <SegmentList timescale="1" duration="2">
                    <Initialization sourceURL="video-init.mp4" range="0-99"/>
                    <SegmentURL media="video.m4s" mediaRange="100-199"/>
                    <SegmentURL media="video.m4s" mediaRange="200-299"/>
                  </SegmentList>
                  <Representation id="v1" bandwidth="500000" width="1280" height="720"/>
                </AdaptationSet>
                <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
                  <SegmentList timescale="1" duration="2">
                    <Initialization sourceURL="audio-init.mp4"/>
                    <SegmentURL media="audio-1.m4s"/>
                    <SegmentURL media="audio-2.m4s"/>
                  </SegmentList>
                  <Representation id="a1" bandwidth="128000"/>
                </AdaptationSet>
              </Period>
            </MPD>
        """.trimIndent()
        val parsed = parser.parse(xml.toByteArray(), "https://media.example/manifest.mpd")
        assertEquals(DashByteRange(0L, 99L), parsed.videoRepresentations.single().initializationRange)
        assertEquals(DashByteRange(100L, 199L), parsed.videoRepresentations.single().segments.first().range)
        assertEquals(2, parsed.audioRepresentations.single().segments.size)
        assertEquals(0L, parsed.videoRepresentations.single().segments[0].time)
        assertEquals(2L, parsed.videoRepresentations.single().segments[0].duration)
        assertEquals(2L, parsed.videoRepresentations.single().segments[1].time)
        assertEquals(2L, parsed.videoRepresentations.single().segments[1].duration)
    }

    @Test
    fun parsesSegmentListTimelineWithVariableDurationsAndRejectsUntimedList() {
        val xml = """
            <MPD type="static" mediaPresentationDuration="PT4S">
              <Period duration="PT4S">
                <AdaptationSet contentType="video" mimeType="video/mp4" codecs="avc1.64001f">
                  <SegmentList timescale="1">
                    <Initialization sourceURL="v-init.mp4"/>
                    <SegmentTimeline><S t="0" d="1"/><S d="3"/></SegmentTimeline>
                    <SegmentURL media="v-1.m4s"/>
                    <SegmentURL media="v-2.m4s"/>
                  </SegmentList>
                  <Representation id="v1" bandwidth="500000" width="640" height="360"/>
                </AdaptationSet>
                <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
                  <SegmentList timescale="1" duration="4">
                    <Initialization sourceURL="a-init.mp4"/>
                    <SegmentURL media="a-1.m4s"/>
                  </SegmentList>
                  <Representation id="a1" bandwidth="64000"/>
                </AdaptationSet>
              </Period>
            </MPD>
        """.trimIndent()
        val parsed = parser.parse(xml.toByteArray(), "https://media.example/manifest.mpd")
        val video = parsed.videoRepresentations.single()
        assertEquals(0L, video.segments[0].time)
        assertEquals(1L, video.segments[0].duration)
        assertEquals(1L, video.segments[1].time)
        assertEquals(3L, video.segments[1].duration)
        assertEquals(1L, video.timescale)

        val untimed = xml.replace(
            """<SegmentList timescale="1">
                    <Initialization sourceURL="v-init.mp4"/>
                    <SegmentTimeline><S t="0" d="1"/><S d="3"/></SegmentTimeline>""",
            """<SegmentList>
                    <Initialization sourceURL="v-init.mp4"/>"""
        )
        assertThrows(IllegalArgumentException::class.java) {
            parser.parse(untimed.toByteArray(), "https://media.example/manifest.mpd")
        }
    }

    @Test
    fun rejectsUnsafeManifestUrlAndMultiplePeriods() {
        assertThrows(IllegalArgumentException::class.java) {
            parser.parse(mpd(sampleAdaptations()), "file:///sdcard/manifest.mpd")
        }
        val twoPeriods = """
            <MPD type="static" mediaPresentationDuration="PT4S">
              <Period duration="PT2S"/>
              <Period duration="PT2S"/>
            </MPD>
        """.trimIndent()
        assertThrows(IllegalArgumentException::class.java) {
            parser.parse(twoPeriods.toByteArray(), "https://media.example/manifest.mpd")
        }
    }

    @Test
    fun resolvesOnlyTheExplicitRepresentationPair() {
        val parsed = parser.parse(mpd(sampleAdaptations()), "https://media.example/manifest.mpd")
        val selected = DashRepresentationSelection("v1", "a1").resolve(parsed)
        assertEquals("v1", selected.first.id)
        assertEquals("a1", selected.second.id)
        assertTrue(runCatching { DashRepresentationSelection("missing", "a1").resolve(parsed) }.isFailure)
    }

    private fun sampleAdaptations() = """
        <AdaptationSet contentType="video" mimeType="video/mp4" codecs="avc1.64001f">
          <SegmentTemplate timescale="1" duration="2" initialization="v-init.mp4" media="v-@D@Number@D@.m4s"/>
          <Representation id="v1" bandwidth="500000" width="1280" height="720"/>
        </AdaptationSet>
        <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
          <SegmentTemplate timescale="1" duration="2" initialization="a-init.mp4" media="a-@D@Number@D@.m4s"/>
          <Representation id="a1" bandwidth="128000"/>
        </AdaptationSet>
    """.trimIndent()

    private fun mpd(adaptations: String, type: String = "static"): ByteArray =
        """
            <MPD type="$type" mediaPresentationDuration="PT4S">
              <Period duration="PT4S">$adaptations</Period>
            </MPD>
        """.trimIndent().replace("@D@", 36.toChar().toString()).toByteArray()
}
