package com.rain.browser.downloads

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.net.URI
import java.nio.charset.StandardCharsets

data class DashByteRange(val start: Long, val endInclusive: Long) {
    init { require(start >= 0L && endInclusive >= start) }
}
data class DashSegment(val url: String, val range: DashByteRange?, val number: Long, val time: Long, val duration: Long)
data class DashRepresentation(
    val id: String, val contentType: String, val mimeType: String, val codecs: String,
    val bandwidth: Long, val width: Int, val height: Int, val language: String,
    val initializationUrl: String, val initializationRange: DashByteRange?,
    val segments: List<DashSegment>, val baseUrl: String, val timescale: Long
) {
    val safeLabel: String get() = listOfNotNull(
        if (width > 0 && height > 0) width.toString() + "x" + height else null,
        if (bandwidth > 0L) (bandwidth / 1000L).toString() + " kbps" else null,
        codecs.takeIf { it.isNotBlank() }, language.takeIf { it.isNotBlank() },
        runCatching { URI(baseUrl).host }.getOrNull()
    ).joinToString(" · ")
}
data class DashManifest(
    val sourceUrl: String, val durationMs: Long,
    val videoRepresentations: List<DashRepresentation>,
    val audioRepresentations: List<DashRepresentation>
)

class DashManifestParser(
    private val maxManifestBytes: Int = MAX_MANIFEST_BYTES,
    private val maxElements: Int = MAX_ELEMENTS,
    private val maxSegmentsPerRepresentation: Int = MAX_SEGMENTS
) {
    private data class Node(
        val name: String, val attributes: Map<String, String>,
        val children: MutableList<Node> = mutableListOf(), var text: String = ""
    ) {
        fun children(name: String) = children.filter { it.name == name }
    }
    private data class SegmentSpec(
        val template: Map<String, String>?, val timeline: List<Map<String, String>>,
        val list: Node?, val initialization: Pair<String, DashByteRange?>?,
        val periodDurationMs: Long, val timescale: Long, val duration: Long?
    )

    fun parse(bytes: ByteArray, manifestUrl: String): DashManifest {
        require(bytes.isNotEmpty() && bytes.size <= maxManifestBytes) { "DASH manifest size is invalid." }
        val source = validateHttpUrl(manifestUrl)
        val root = parseXml(bytes)
        require(root.name == "MPD") { "DASH root element is invalid." }
        rejectProtectedFeatures(root)
        require(root.attributes["type"] == "static") { "Only static DASH VOD is supported." }
        require(root.attributes["availabilityStartTime"].isNullOrBlank() &&
            root.attributes["timeShiftBufferDepth"].isNullOrBlank()) { "Live DASH is not supported." }
        val periods = root.children("Period")
        require(periods.size == 1) { "Only one DASH Period is supported." }
        val mpdDuration = parseDuration(root.attributes["mediaPresentationDuration"])
        val period = periods.single()
        val periodDuration = parseDuration(period.attributes["duration"]) ?: mpdDuration
            ?: throw IllegalArgumentException("DASH Period duration must be finite.")
        require(periodDuration > 0L && (mpdDuration == null || mpdDuration == periodDuration)) {
            "DASH MPD and Period durations are inconsistent."
        }
        val mpdBase = resolveBase(source, root)
        val periodBase = resolveBase(mpdBase, period)
        val videos = mutableListOf<DashRepresentation>()
        val audios = mutableListOf<DashRepresentation>()
        val representationIds = mutableSetOf<String>()
        var videoAdaptationSets = 0
        var audioAdaptationSets = 0
        period.children("AdaptationSet").forEach { adaptation ->
            val adaptationBase = resolveBase(periodBase, adaptation)
            val adaptationMime = adaptation.attributes["mimeType"].orEmpty()
            val adaptationContent = adaptation.attributes["contentType"].orEmpty().ifBlank {
                adaptationMime.substringBefore('/').takeIf { '/' in adaptationMime }.orEmpty()
            }
            val adaptationCodecs = adaptation.attributes["codecs"].orEmpty()
            val adaptationLanguage = adaptation.attributes["lang"].orEmpty()
            if (adaptationContent.equals("video", true)) videoAdaptationSets++
            if (adaptationContent.equals("audio", true)) audioAdaptationSets++
            require(!adaptationContent.equals("text", true) &&
                !adaptationContent.equals("subtitle", true) &&
                !adaptationMime.startsWith("text/", true)
            ) { "DASH text and subtitle AdaptationSets are not supported." }
            val representations = adaptation.children("Representation")
            require(representations.isNotEmpty()) { "DASH AdaptationSet has no Representations." }
            representations.forEach { representation ->
                val representationBase = resolveBase(adaptationBase, representation)
                val mime = representation.attributes["mimeType"].orEmpty().ifBlank { adaptationMime }
                val content = representation.attributes["contentType"].orEmpty().ifBlank {
                    adaptationContent.ifBlank { mime.substringBefore('/').takeIf { '/' in mime }.orEmpty() }
                }
                val codecs = representation.attributes["codecs"].orEmpty().ifBlank { adaptationCodecs }
                val id = representation.attributes["id"].orEmpty()
                require(id.matches(REPRESENTATION_ID_PATTERN) && id != "." && id != ".." && representationIds.add(id)) {
                    "DASH Representation ID is invalid or duplicated."
                }
                val bandwidth = representation.attributes["bandwidth"]?.toLongOrNull() ?: 0L
                val width = representation.attributes["width"]?.toIntOrNull() ?: 0
                val height = representation.attributes["height"]?.toIntOrNull() ?: 0
                require(bandwidth >= 0L && width >= 0 && height >= 0) { "DASH Representation metadata is invalid." }
                val spec = resolveSegmentSpec(
                    listOf(root, period, adaptation, representation), periodDuration,
                    id, bandwidth
                )
                val segments = buildSegments(spec, representationBase, id, bandwidth)
                val init = spec.initialization ?: throw IllegalArgumentException("DASH initialization segment is missing.")
                val item = DashRepresentation(
                    id, content, mime, codecs, bandwidth, width, height,
                    representation.attributes["lang"].orEmpty().ifBlank { adaptationLanguage },
                    resolveHttp(
                        representationBase,
                        substituteTemplate(init.first, 1L, 0L, id, bandwidth)
                    ),
                    init.second, segments, representationBase, spec.timescale
                )
                when {
                    content.equals("video", true) && isSupportedVideo(item) -> videos += item
                    content.equals("audio", true) && isSupportedAudio(item) -> audios += item
                    content.equals("video", true) || content.equals("audio", true) ->
                        throw IllegalArgumentException("DASH codec or container is outside the supported profile.")
                }
            }
        }
        require(videoAdaptationSets == 1 && audioAdaptationSets == 1 &&
            videos.isNotEmpty() && audios.isNotEmpty()
        ) { "DASH manifest must contain exactly one supported video and one audio AdaptationSet." }
        require(videos.size <= MAX_REPRESENTATIONS && audios.size <= MAX_REPRESENTATIONS) {
            "DASH manifest contains too many Representations."
        }
        return DashManifest(source, periodDuration, videos, audios)
    }

    private fun resolveSegmentSpec(levels: List<Node>, periodDurationMs: Long, representationId: String, bandwidth: Long): SegmentSpec {
        var template = emptyMap<String, String>()
        var timeline = emptyList<Map<String, String>>()
        var list: Node? = null
        var initialization: Pair<String, DashByteRange?>? = null
        levels.forEach { node ->
            val templates = node.children("SegmentTemplate")
            val lists = node.children("SegmentList")
            require(templates.size <= 1 && lists.size <= 1 && !(templates.isNotEmpty() && lists.isNotEmpty())) {
                "DASH segment addressing is ambiguous."
            }
            templates.singleOrNull()?.let { value ->
                require(value.children.all { it.name in setOf("SegmentTimeline", "Initialization") } &&
                    value.children("SegmentTimeline").size <= 1 &&
                    value.children("Initialization").size <= 1
                ) { "DASH SegmentTemplate contains unsupported or duplicate children." }
                template = template + value.attributes
                value.children("SegmentTimeline").singleOrNull()?.let { timelineNode ->
                    require(timelineNode.attributes.isEmpty())
                    timeline = timelineNode.children("S").map { segment ->
                        require(segment.attributes.keys.all { it in setOf("t", "d", "r") } && segment.children.isEmpty())
                        segment.attributes
                    }
                    require(timeline.isNotEmpty()) { "DASH SegmentTimeline is empty." }
                }
                value.children("Initialization").singleOrNull()?.let { init ->
                    require(init.attributes.keys.all { it in setOf("sourceURL", "range") })
                    init.attributes["sourceURL"]?.takeIf { it.isNotBlank() }?.let {
                        initialization = it to parseRange(init.attributes["range"])
                    }
                }
            }
            lists.singleOrNull()?.let { value ->
                require(value.children.all { it.name in setOf("Initialization", "SegmentURL", "SegmentTimeline") } &&
                    value.children("Initialization").size <= 1 &&
                    value.children("SegmentTimeline").size <= 1
                ) { "DASH SegmentList contains unsupported or duplicate children." }
                list = value
                value.children("SegmentTimeline").singleOrNull()?.let { timelineNode ->
                    require(timelineNode.attributes.isEmpty())
                    timeline = timelineNode.children("S").map { segment ->
                        require(segment.attributes.keys.all { it in setOf("t", "d", "r") } && segment.children.isEmpty())
                        segment.attributes
                    }
                    require(timeline.isNotEmpty()) { "DASH SegmentTimeline is empty." }
                }
                value.children("Initialization").singleOrNull()?.let { init ->
                    require(init.attributes.keys.all { it in setOf("sourceURL", "range") })
                    init.attributes["sourceURL"]?.takeIf { it.isNotBlank() }?.let {
                        initialization = it to parseRange(init.attributes["range"])
                    }
                }
            }
        }
        if (list != null) {
            require(template.isEmpty()) { "DASH cannot mix SegmentTemplate and SegmentList inheritance." }
            val segmentList = list!!
            require(segmentList.attributes.keys.all { it in setOf("timescale", "duration") }) {
                "DASH SegmentList attributes are not supported in this profile."
            }
            val urls = segmentList.children("SegmentURL")
            require(urls.isNotEmpty() && urls.size <= maxSegmentsPerRepresentation)
            require(initialization != null) { "DASH SegmentList initialization is missing." }
            val timescale = segmentList.attributes["timescale"]?.toLongOrNull() ?: 1L
            val duration = segmentList.attributes["duration"]?.toLongOrNull()
            require(timescale > 0L)
            require((timeline.isNotEmpty() && duration == null) || (timeline.isEmpty() && duration != null && duration > 0L)) {
                "DASH SegmentList must define either a finite SegmentTimeline or a positive duration."
            }
            val timing = if (timeline.isNotEmpty()) {
                expandTimeline(timeline, periodDurationMs, timescale)
            } else {
                durationEntries(periodDurationMs, timescale, duration!!)
            }
            require(timing.size == urls.size) {
                "DASH SegmentList timing does not match its finite SegmentURL list."
            }
            return SegmentSpec(null, timeline, segmentList, initialization, periodDurationMs, timescale, duration)
        }
        require(template.isNotEmpty()) { "DASH SegmentTemplate or SegmentList is required." }
        val init = template["initialization"] ?: throw IllegalArgumentException("DASH initialization template is missing.")
        require(template.keys.all {
            it in setOf("initialization", "media", "startNumber", "timescale", "duration")
        } && template["media"] != null) { "DASH SegmentTemplate contains unsupported attributes." }
        val startNumber = template["startNumber"]?.toLongOrNull() ?: 1L
        val timescale = template["timescale"]?.toLongOrNull() ?: 1L
        require(startNumber > 0L && timescale > 0L)
        initialization = init to null
        val duration = template["duration"]?.toLongOrNull()
        require((timeline.isNotEmpty() && duration == null) || (timeline.isEmpty() && duration != null && duration > 0L)) {
            "DASH SegmentTemplate must define either a finite SegmentTimeline or a positive duration."
        }
        val timing = if (timeline.isNotEmpty()) expandTimeline(timeline, periodDurationMs, timescale)
            else durationEntries(periodDurationMs, timescale, duration!!)
        require(timing.isNotEmpty() && timing.size <= maxSegmentsPerRepresentation)
        template = template + mapOf("_representationId" to representationId, "_bandwidth" to bandwidth.toString())
        return SegmentSpec(template, timeline, null, initialization, periodDurationMs, timescale, duration)
    }

    private fun expandTimeline(
        timeline: List<Map<String, String>>,
        periodDurationMs: Long,
        timescale: Long
    ): List<Pair<Long, Long>> {
        val periodUnits = Math.multiplyExact(periodDurationMs, timescale) / 1000L
        val result = mutableListOf<Pair<Long, Long>>()
        var nextTime = 0L
        timeline.forEach { entry ->
            val time = entry["t"]?.toLongOrNull() ?: nextTime
            val duration = entry["d"]?.toLongOrNull() ?: 0L
            val repeat = entry["r"]?.toLongOrNull() ?: 0L
            require(time >= 0L && duration > 0L && repeat >= 0L)
            var index = 0L
            while (index <= repeat) {
                val segmentTime = Math.addExact(time, Math.multiplyExact(index, duration))
                require(Math.addExact(segmentTime, duration) <= periodUnits) {
                    "DASH SegmentTimeline exceeds the finite Period duration."
                }
                result += segmentTime to duration
                require(result.size <= maxSegmentsPerRepresentation)
                index++
            }
            nextTime = Math.addExact(time, Math.multiplyExact(repeat + 1L, duration))
        }
        require(result.isNotEmpty() && Math.addExact(result.last().first, result.last().second) == periodUnits) {
            "DASH SegmentTimeline does not cover the finite Period duration."
        }
        return result
    }

    private fun durationEntries(
        periodDurationMs: Long,
        timescale: Long,
        segmentDuration: Long
    ): List<Pair<Long, Long>> {
        require(timescale > 0L && segmentDuration > 0L)
        val periodUnits = Math.multiplyExact(periodDurationMs, timescale) / 1000L
        require(periodUnits > 0L)
        val count = ((periodUnits - 1L) / segmentDuration) + 1L
        require(count in 1..maxSegmentsPerRepresentation.toLong())
        return List(count.toInt()) { index ->
            val time = Math.multiplyExact(index.toLong(), segmentDuration)
            time to minOf(segmentDuration, periodUnits - time)
        }
    }

    private fun buildSegments(spec: SegmentSpec, baseUrl: String, representationId: String, bandwidth: Long): List<DashSegment> {
        val list = spec.list
        if (list != null) {
            val urls = list.children("SegmentURL")
            val timing = if (spec.timeline.isNotEmpty()) {
                expandTimeline(spec.timeline, spec.periodDurationMs, spec.timescale)
            } else {
                durationEntries(spec.periodDurationMs, spec.timescale, spec.duration!!)
            }
            require(urls.size == timing.size)
            return urls.zip(timing).mapIndexed { index, (item, segmentTiming) ->
                require(item.attributes.keys.all { it in setOf("media", "mediaRange") }) {
                    "DASH SegmentURL contains unsupported attributes."
                }
                val media = item.attributes["media"].orEmpty()
                require(media.isNotBlank())
                DashSegment(
                    resolveHttp(baseUrl, media), parseRange(item.attributes["mediaRange"]),
                    index + 1L, segmentTiming.first, segmentTiming.second
                )
            }
        }
        val template = spec.template ?: throw IllegalArgumentException("DASH segment template is missing.")
        val startNumber = template["startNumber"]?.toLongOrNull() ?: 1L
        val timing = if (spec.timeline.isNotEmpty()) {
            expandTimeline(spec.timeline, spec.periodDurationMs, spec.timescale)
        } else {
            durationEntries(spec.periodDurationMs, spec.timescale, spec.duration!!)
        }
        require(timing.isNotEmpty() && timing.size <= maxSegmentsPerRepresentation)
        return timing.mapIndexed { index, (time, duration) ->
            val number = startNumber + index
            val resolved = substituteTemplate(template["media"].orEmpty(), number, time, representationId, bandwidth)
            DashSegment(resolveHttp(baseUrl, resolved), null, number, time, duration)
        }
    }

    private fun substituteTemplate(value: String, number: Long, time: Long, representationId: String, bandwidth: Long): String {
        val tokens = Regex("\\$([^$]+)\\$")
        var result = value
        tokens.findAll(value).forEach { match ->
            val raw = match.groupValues[1]
            val token = raw.substringBefore('%')
            val replacement = when (token) {
                "RepresentationID" -> representationId
                "Number" -> number.toString()
                "Time" -> time.toString()
                "Bandwidth" -> bandwidth.toString()
                else -> throw IllegalArgumentException("DASH URL template contains an unsupported token.")
            }
            if ('%' in raw) {
                require(token == "Number" || token == "Time" || token == "Bandwidth")
                val width = Regex("0([1-9][0-9]?)d").matchEntire(raw.substringAfter('%'))?.groupValues?.get(1)?.toIntOrNull()
                    ?: throw IllegalArgumentException("DASH URL template format modifier is invalid.")
                result = result.replace(match.value, replacement.padStart(width, '0'))
            } else result = result.replace(match.value, replacement)
        }
        require(!result.contains('$')) { "DASH URL template contains unresolved tokens." }
        return result
    }

    private fun parseXml(bytes: ByteArray): Node {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val parser = factory.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
        runCatching { parser.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { parser.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        parser.setInput(ByteArrayInputStream(bytes), StandardCharsets.UTF_8.name())
        val stack = ArrayDeque<Node>()
        var root: Node? = null
        var count = 0
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.DOCDECL -> throw IllegalArgumentException("DASH XML document types are not supported.")
                XmlPullParser.START_TAG -> {
                    require(stack.size < MAX_DEPTH && ++count <= maxElements)
                    val attrs = linkedMapOf<String, String>()
                    for (i in 0 until parser.attributeCount) {
                        val name = parser.getAttributeName(i)
                        val value = parser.getAttributeValue(i).orEmpty()
                        require(name.length <= MAX_ATTRIBUTE_LENGTH && value.length <= MAX_ATTRIBUTE_LENGTH)
                        attrs[name] = value
                    }
                    val node = Node(parser.name, attrs)
                    if (stack.isEmpty()) {
                        require(root == null)
                        root = node
                    } else stack.last().children += node
                    stack.addLast(node)
                }
                XmlPullParser.END_TAG -> {
                    require(stack.isNotEmpty())
                    stack.removeLast()
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> if (stack.isNotEmpty()) {
                    require(stack.last().text.length + parser.text.length <= MAX_TEXT_LENGTH)
                    stack.last().text += parser.text
                }
            }
            parser.next()
        }
        require(stack.isEmpty())
        return root ?: throw IllegalArgumentException("DASH XML document is empty.")
    }

    private fun rejectProtectedFeatures(node: Node) {
        require(node.name != "ContentProtection" && node.name != "SegmentBase") {
            "Protected content or SegmentBase addressing is not supported."
        }
        require(node.name.substringAfter(':', node.name) != "pssh" &&
            node.attributes.keys.none { it.startsWith("xlink:", true) || (it.startsWith("xmlns:", true) && it.contains("xlink", true)) }
        ) { "DASH XLink and DRM metadata are not supported." }
        require(node.name != "BaseURL" || node.children.isEmpty()) { "Nested DASH BaseURL is invalid." }
        node.children.forEach(::rejectProtectedFeatures)
    }

    private fun resolveBase(parent: String, node: Node): String {
        val bases = node.children("BaseURL")
        require(bases.size <= 1) { "Multiple DASH BaseURL alternatives are not supported." }
        if (bases.isEmpty()) return parent
        require(bases.single().attributes.isEmpty()) { "DASH BaseURL attributes are not supported." }
        return resolveHttp(parent, bases.single().text.trim())
    }

    private fun resolveHttp(base: String, reference: String): String {
        require(reference.isNotBlank() && reference.length <= MAX_URL_LENGTH)
        val resolved = URI(base).resolve(reference).normalize()
        require((resolved.scheme.equals("https", true) || resolved.scheme.equals("http", true)) &&
            !resolved.host.isNullOrBlank() && resolved.rawUserInfo == null && resolved.rawFragment == null)
        require(resolved.toASCIIString().length <= MAX_URL_LENGTH)
        return resolved.toASCIIString()
    }

    private fun validateHttpUrl(value: String): String {
        val uri = URI(value.trim())
        require((uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null && uri.rawFragment == null)
        return uri.toASCIIString()
    }

    private fun parseRange(value: String?): DashByteRange? {
        if (value.isNullOrBlank()) return null
        val match = Regex("([0-9]+)-([0-9]+)").matchEntire(value)
            ?: throw IllegalArgumentException("DASH byte range is invalid.")
        return DashByteRange(match.groupValues[1].toLong(), match.groupValues[2].toLong())
    }

    private fun parseDuration(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        val match = Regex("P(?:(\\d+)D)?(?:T(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+(?:\\.\\d+)?)S)?)?").matchEntire(value)
            ?: throw IllegalArgumentException("DASH duration is invalid.")
        val days = match.groupValues[1].toLongOrNull() ?: 0L
        val hours = match.groupValues[2].toLongOrNull() ?: 0L
        val minutes = match.groupValues[3].toLongOrNull() ?: 0L
        val seconds = match.groupValues[4].toDoubleOrNull() ?: 0.0
        val millis = (((days * 24L + hours) * 60L + minutes) * 60_000.0 + seconds * 1000.0)
        require(millis.isFinite() && millis > 0.0 && millis <= Long.MAX_VALUE.toDouble())
        return millis.toLong()
    }

    private fun isSupportedVideo(item: DashRepresentation) =
        item.mimeType.equals("video/mp4", true) &&
            item.codecs.split(',').any { it.trim().startsWith("avc1", true) } &&
            item.width > 0 && item.height > 0 && item.bandwidth > 0L

    private fun isSupportedAudio(item: DashRepresentation) =
        item.mimeType.equals("audio/mp4", true) &&
            item.codecs.split(',').any { it.trim().startsWith("mp4a.40.2", true) } &&
            item.bandwidth > 0L

    companion object {
        const val MAX_MANIFEST_BYTES = 2 * 1024 * 1024
        const val MAX_ELEMENTS = 5000
        const val MAX_SEGMENTS = 10000
        const val MAX_REPRESENTATIONS = 64
        const val MAX_DEPTH = 32
        const val MAX_ID_LENGTH = 256
        const val MAX_ATTRIBUTE_LENGTH = 2048
        const val MAX_TEXT_LENGTH = 4096
        const val MAX_URL_LENGTH = 8192
        val REPRESENTATION_ID_PATTERN = Regex("[A-Za-z0-9_-][A-Za-z0-9._-]{0,255}")
    }
}
