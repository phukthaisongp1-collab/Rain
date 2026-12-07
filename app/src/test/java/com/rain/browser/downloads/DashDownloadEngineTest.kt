package com.rain.browser.downloads

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.rain.browser.data.SqliteStorage
import com.rain.browser.data.VideoRepository
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DashDownloadEngineTest {
    @Test
    fun generatedOfflineManifestPreservesSegmentTimelineAndLocalReferences() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DATABASE_NAME)
        val storage = SqliteStorage(context)
        val root = kotlin.io.path.createTempDirectory("rain-dash-engine").toFile()
        try {
            val repository = VideoRepository(storage, root)
            val engine = DashDownloadEngine(repository, root)
            val manifest = DashManifestParser().parse(
                """
                    <MPD type="static" mediaPresentationDuration="PT4S">
                      <Period duration="PT4S">
                        <AdaptationSet contentType="video" mimeType="video/mp4" codecs="avc1.64001f">
                          <SegmentTemplate timescale="1" initialization="v-init.mp4" media="v-${'">
                            <SegmentTimeline><S t="0" d="1"/><S d="3"/></SegmentTimeline>
                          </SegmentTemplate>
                          <Representation id="v1" bandwidth="500000" width="640" height="360"/>
                        </AdaptationSet>
                        <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
                          <SegmentTemplate timescale="1" duration="4" initialization="a-init.mp4" media="a-${'"/>
                          <Representation id="a1" bandwidth="64000"/>
                        </AdaptationSet>
                      </Period>
                    </MPD>
                """.trimIndent().toByteArray(),
                "https://media.example/manifest.mpd"
            )
            val video = manifest.videoRepresentations.single()
            val audio = manifest.audioRepresentations.single()
            val videoFiles = listOf(
                File(root, "video-init.mp4").apply { writeBytes(byteArrayOf(1)) },
                File(root, "video-segment-1.m4s").apply { writeBytes(byteArrayOf(2)) },
                File(root, "video-segment-2.m4s").apply { writeBytes(byteArrayOf(3)) }
            )
            val audioFiles = listOf(
                File(root, "audio-init.mp4").apply { writeBytes(byteArrayOf(4)) },
                File(root, "audio-segment-1.m4s").apply { writeBytes(byteArrayOf(5)) }
            )

            val localManifest = engine.buildLocalManifest(manifest, video, audio, videoFiles, audioFiles)

            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="1"/><S t="1" d="3"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="4"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentURL media="video/video-segment-1.m4s"/>"""))
            assertTrue(!localManifest.contains("https://"))
            val reparsed = DashManifestParser().parse(
                localManifest.toByteArray(),
                "https://offline.example/manifest.mpd"
            )
            assertEquals(1L, reparsed.videoRepresentations.single().segments[0].duration)
            assertEquals(3L, reparsed.videoRepresentations.single().segments[1].duration)
        } finally {
            storage.close()
            root.deleteRecursively()
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
}Number${'">
                            <SegmentTimeline><S t="0" d="1"/><S d="3"/></SegmentTimeline>
                          </SegmentTemplate>
                          <Representation id="v1" bandwidth="500000" width="640" height="360"/>
                        </AdaptationSet>
                        <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
                          <SegmentTemplate timescale="1" duration="4" initialization="a-init.mp4" media="a-$Number$.m4s"/>
                          <Representation id="a1" bandwidth="64000"/>
                        </AdaptationSet>
                      </Period>
                    </MPD>
                """.trimIndent().toByteArray(),
                "https://media.example/manifest.mpd"
            )
            val video = manifest.videoRepresentations.single()
            val audio = manifest.audioRepresentations.single()
            val videoFiles = listOf(
                File(root, "video-init.mp4").apply { writeBytes(byteArrayOf(1)) },
                File(root, "video-segment-1.m4s").apply { writeBytes(byteArrayOf(2)) },
                File(root, "video-segment-2.m4s").apply { writeBytes(byteArrayOf(3)) }
            )
            val audioFiles = listOf(
                File(root, "audio-init.mp4").apply { writeBytes(byteArrayOf(4)) },
                File(root, "audio-segment-1.m4s").apply { writeBytes(byteArrayOf(5)) }
            )

            val localManifest = engine.buildLocalManifest(manifest, video, audio, videoFiles, audioFiles)

            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="1"/><S t="1" d="3"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="4"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentURL media="video/video-segment-1.m4s"/>"""))
            assertTrue(!localManifest.contains("https://"))
            val reparsed = DashManifestParser().parse(
                localManifest.toByteArray(),
                "https://offline.example/manifest.mpd"
            )
            assertEquals(1L, reparsed.videoRepresentations.single().segments[0].duration)
            assertEquals(3L, reparsed.videoRepresentations.single().segments[1].duration)
        } finally {
            storage.close()
            root.deleteRecursively()
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
}.m4s">
                            <SegmentTimeline><S t="0" d="1"/><S d="3"/></SegmentTimeline>
                          </SegmentTemplate>
                          <Representation id="v1" bandwidth="500000" width="640" height="360"/>
                        </AdaptationSet>
                        <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
                          <SegmentTemplate timescale="1" duration="4" initialization="a-init.mp4" media="a-$Number$.m4s"/>
                          <Representation id="a1" bandwidth="64000"/>
                        </AdaptationSet>
                      </Period>
                    </MPD>
                """.trimIndent().toByteArray(),
                "https://media.example/manifest.mpd"
            )
            val video = manifest.videoRepresentations.single()
            val audio = manifest.audioRepresentations.single()
            val videoFiles = listOf(
                File(root, "video-init.mp4").apply { writeBytes(byteArrayOf(1)) },
                File(root, "video-segment-1.m4s").apply { writeBytes(byteArrayOf(2)) },
                File(root, "video-segment-2.m4s").apply { writeBytes(byteArrayOf(3)) }
            )
            val audioFiles = listOf(
                File(root, "audio-init.mp4").apply { writeBytes(byteArrayOf(4)) },
                File(root, "audio-segment-1.m4s").apply { writeBytes(byteArrayOf(5)) }
            )

            val localManifest = engine.buildLocalManifest(manifest, video, audio, videoFiles, audioFiles)

            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="1"/><S t="1" d="3"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="4"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentURL media="video/video-segment-1.m4s"/>"""))
            assertTrue(!localManifest.contains("https://"))
            val reparsed = DashManifestParser().parse(
                localManifest.toByteArray(),
                "https://offline.example/manifest.mpd"
            )
            assertEquals(1L, reparsed.videoRepresentations.single().segments[0].duration)
            assertEquals(3L, reparsed.videoRepresentations.single().segments[1].duration)
        } finally {
            storage.close()
            root.deleteRecursively()
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
}Number${'"/>
                          <Representation id="a1" bandwidth="64000"/>
                        </AdaptationSet>
                      </Period>
                    </MPD>
                """.trimIndent().toByteArray(),
                "https://media.example/manifest.mpd"
            )
            val video = manifest.videoRepresentations.single()
            val audio = manifest.audioRepresentations.single()
            val videoFiles = listOf(
                File(root, "video-init.mp4").apply { writeBytes(byteArrayOf(1)) },
                File(root, "video-segment-1.m4s").apply { writeBytes(byteArrayOf(2)) },
                File(root, "video-segment-2.m4s").apply { writeBytes(byteArrayOf(3)) }
            )
            val audioFiles = listOf(
                File(root, "audio-init.mp4").apply { writeBytes(byteArrayOf(4)) },
                File(root, "audio-segment-1.m4s").apply { writeBytes(byteArrayOf(5)) }
            )

            val localManifest = engine.buildLocalManifest(manifest, video, audio, videoFiles, audioFiles)

            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="1"/><S t="1" d="3"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="4"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentURL media="video/video-segment-1.m4s"/>"""))
            assertTrue(!localManifest.contains("https://"))
            val reparsed = DashManifestParser().parse(
                localManifest.toByteArray(),
                "https://offline.example/manifest.mpd"
            )
            assertEquals(1L, reparsed.videoRepresentations.single().segments[0].duration)
            assertEquals(3L, reparsed.videoRepresentations.single().segments[1].duration)
        } finally {
            storage.close()
            root.deleteRecursively()
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
}Number${'">
                            <SegmentTimeline><S t="0" d="1"/><S d="3"/></SegmentTimeline>
                          </SegmentTemplate>
                          <Representation id="v1" bandwidth="500000" width="640" height="360"/>
                        </AdaptationSet>
                        <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
                          <SegmentTemplate timescale="1" duration="4" initialization="a-init.mp4" media="a-$Number$.m4s"/>
                          <Representation id="a1" bandwidth="64000"/>
                        </AdaptationSet>
                      </Period>
                    </MPD>
                """.trimIndent().toByteArray(),
                "https://media.example/manifest.mpd"
            )
            val video = manifest.videoRepresentations.single()
            val audio = manifest.audioRepresentations.single()
            val videoFiles = listOf(
                File(root, "video-init.mp4").apply { writeBytes(byteArrayOf(1)) },
                File(root, "video-segment-1.m4s").apply { writeBytes(byteArrayOf(2)) },
                File(root, "video-segment-2.m4s").apply { writeBytes(byteArrayOf(3)) }
            )
            val audioFiles = listOf(
                File(root, "audio-init.mp4").apply { writeBytes(byteArrayOf(4)) },
                File(root, "audio-segment-1.m4s").apply { writeBytes(byteArrayOf(5)) }
            )

            val localManifest = engine.buildLocalManifest(manifest, video, audio, videoFiles, audioFiles)

            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="1"/><S t="1" d="3"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="4"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentURL media="video/video-segment-1.m4s"/>"""))
            assertTrue(!localManifest.contains("https://"))
            val reparsed = DashManifestParser().parse(
                localManifest.toByteArray(),
                "https://offline.example/manifest.mpd"
            )
            assertEquals(1L, reparsed.videoRepresentations.single().segments[0].duration)
            assertEquals(3L, reparsed.videoRepresentations.single().segments[1].duration)
        } finally {
            storage.close()
            root.deleteRecursively()
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
}.m4s">
                            <SegmentTimeline><S t="0" d="1"/><S d="3"/></SegmentTimeline>
                          </SegmentTemplate>
                          <Representation id="v1" bandwidth="500000" width="640" height="360"/>
                        </AdaptationSet>
                        <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
                          <SegmentTemplate timescale="1" duration="4" initialization="a-init.mp4" media="a-$Number$.m4s"/>
                          <Representation id="a1" bandwidth="64000"/>
                        </AdaptationSet>
                      </Period>
                    </MPD>
                """.trimIndent().toByteArray(),
                "https://media.example/manifest.mpd"
            )
            val video = manifest.videoRepresentations.single()
            val audio = manifest.audioRepresentations.single()
            val videoFiles = listOf(
                File(root, "video-init.mp4").apply { writeBytes(byteArrayOf(1)) },
                File(root, "video-segment-1.m4s").apply { writeBytes(byteArrayOf(2)) },
                File(root, "video-segment-2.m4s").apply { writeBytes(byteArrayOf(3)) }
            )
            val audioFiles = listOf(
                File(root, "audio-init.mp4").apply { writeBytes(byteArrayOf(4)) },
                File(root, "audio-segment-1.m4s").apply { writeBytes(byteArrayOf(5)) }
            )

            val localManifest = engine.buildLocalManifest(manifest, video, audio, videoFiles, audioFiles)

            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="1"/><S t="1" d="3"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="4"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentURL media="video/video-segment-1.m4s"/>"""))
            assertTrue(!localManifest.contains("https://"))
            val reparsed = DashManifestParser().parse(
                localManifest.toByteArray(),
                "https://offline.example/manifest.mpd"
            )
            assertEquals(1L, reparsed.videoRepresentations.single().segments[0].duration)
            assertEquals(3L, reparsed.videoRepresentations.single().segments[1].duration)
        } finally {
            storage.close()
            root.deleteRecursively()
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
}.m4s"/>
                          <Representation id="a1" bandwidth="64000"/>
                        </AdaptationSet>
                      </Period>
                    </MPD>
                """.trimIndent().toByteArray(),
                "https://media.example/manifest.mpd"
            )
            val video = manifest.videoRepresentations.single()
            val audio = manifest.audioRepresentations.single()
            val videoFiles = listOf(
                File(root, "video-init.mp4").apply { writeBytes(byteArrayOf(1)) },
                File(root, "video-segment-1.m4s").apply { writeBytes(byteArrayOf(2)) },
                File(root, "video-segment-2.m4s").apply { writeBytes(byteArrayOf(3)) }
            )
            val audioFiles = listOf(
                File(root, "audio-init.mp4").apply { writeBytes(byteArrayOf(4)) },
                File(root, "audio-segment-1.m4s").apply { writeBytes(byteArrayOf(5)) }
            )

            val localManifest = engine.buildLocalManifest(manifest, video, audio, videoFiles, audioFiles)

            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="1"/><S t="1" d="3"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="4"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentURL media="video/video-segment-1.m4s"/>"""))
            assertTrue(!localManifest.contains("https://"))
            val reparsed = DashManifestParser().parse(
                localManifest.toByteArray(),
                "https://offline.example/manifest.mpd"
            )
            assertEquals(1L, reparsed.videoRepresentations.single().segments[0].duration)
            assertEquals(3L, reparsed.videoRepresentations.single().segments[1].duration)
        } finally {
            storage.close()
            root.deleteRecursively()
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
}Number${'">
                            <SegmentTimeline><S t="0" d="1"/><S d="3"/></SegmentTimeline>
                          </SegmentTemplate>
                          <Representation id="v1" bandwidth="500000" width="640" height="360"/>
                        </AdaptationSet>
                        <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
                          <SegmentTemplate timescale="1" duration="4" initialization="a-init.mp4" media="a-$Number$.m4s"/>
                          <Representation id="a1" bandwidth="64000"/>
                        </AdaptationSet>
                      </Period>
                    </MPD>
                """.trimIndent().toByteArray(),
                "https://media.example/manifest.mpd"
            )
            val video = manifest.videoRepresentations.single()
            val audio = manifest.audioRepresentations.single()
            val videoFiles = listOf(
                File(root, "video-init.mp4").apply { writeBytes(byteArrayOf(1)) },
                File(root, "video-segment-1.m4s").apply { writeBytes(byteArrayOf(2)) },
                File(root, "video-segment-2.m4s").apply { writeBytes(byteArrayOf(3)) }
            )
            val audioFiles = listOf(
                File(root, "audio-init.mp4").apply { writeBytes(byteArrayOf(4)) },
                File(root, "audio-segment-1.m4s").apply { writeBytes(byteArrayOf(5)) }
            )

            val localManifest = engine.buildLocalManifest(manifest, video, audio, videoFiles, audioFiles)

            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="1"/><S t="1" d="3"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="4"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentURL media="video/video-segment-1.m4s"/>"""))
            assertTrue(!localManifest.contains("https://"))
            val reparsed = DashManifestParser().parse(
                localManifest.toByteArray(),
                "https://offline.example/manifest.mpd"
            )
            assertEquals(1L, reparsed.videoRepresentations.single().segments[0].duration)
            assertEquals(3L, reparsed.videoRepresentations.single().segments[1].duration)
        } finally {
            storage.close()
            root.deleteRecursively()
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
}.m4s">
                            <SegmentTimeline><S t="0" d="1"/><S d="3"/></SegmentTimeline>
                          </SegmentTemplate>
                          <Representation id="v1" bandwidth="500000" width="640" height="360"/>
                        </AdaptationSet>
                        <AdaptationSet contentType="audio" mimeType="audio/mp4" codecs="mp4a.40.2">
                          <SegmentTemplate timescale="1" duration="4" initialization="a-init.mp4" media="a-$Number$.m4s"/>
                          <Representation id="a1" bandwidth="64000"/>
                        </AdaptationSet>
                      </Period>
                    </MPD>
                """.trimIndent().toByteArray(),
                "https://media.example/manifest.mpd"
            )
            val video = manifest.videoRepresentations.single()
            val audio = manifest.audioRepresentations.single()
            val videoFiles = listOf(
                File(root, "video-init.mp4").apply { writeBytes(byteArrayOf(1)) },
                File(root, "video-segment-1.m4s").apply { writeBytes(byteArrayOf(2)) },
                File(root, "video-segment-2.m4s").apply { writeBytes(byteArrayOf(3)) }
            )
            val audioFiles = listOf(
                File(root, "audio-init.mp4").apply { writeBytes(byteArrayOf(4)) },
                File(root, "audio-segment-1.m4s").apply { writeBytes(byteArrayOf(5)) }
            )

            val localManifest = engine.buildLocalManifest(manifest, video, audio, videoFiles, audioFiles)

            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="1"/><S t="1" d="3"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentTimeline><S t="0" d="4"/></SegmentTimeline>"""))
            assertTrue(localManifest.contains("""<SegmentURL media="video/video-segment-1.m4s"/>"""))
            assertTrue(!localManifest.contains("https://"))
            val reparsed = DashManifestParser().parse(
                localManifest.toByteArray(),
                "https://offline.example/manifest.mpd"
            )
            assertEquals(1L, reparsed.videoRepresentations.single().segments[0].duration)
            assertEquals(3L, reparsed.videoRepresentations.single().segments[1].duration)
        } finally {
            storage.close()
            root.deleteRecursively()
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    private companion object {
        const val DATABASE_NAME = "rain_browser.db"
    }
}
