package com.nononsenseapps.feeder.model

import com.nononsenseapps.feeder.util.relativeLinkIntoAbsolute
import org.xml.sax.Attributes
import org.xml.sax.EntityResolver
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.StringReader
import java.net.MalformedURLException
import java.net.URI
import java.net.URISyntaxException
import java.net.URL
import java.util.ArrayDeque
import javax.xml.XMLConstants
import javax.xml.parsers.SAXParserFactory

private const val ATOM_10_NS = "http://www.w3.org/2005/Atom"
private const val ATOM_03_NS = "http://purl.org/atom/ns#"
private const val XML_BASE_ATTR = "base"
private const val XML_BASE_QNAME = "xml:base"

private val SUPPORTED_ATOM_NAMESPACES = setOf("", ATOM_10_NS, ATOM_03_NS)
private val SUPPORTED_SCHEMES = setOf("http", "https")

/**
 * Resolved `xml:base` URI context extracted from an Atom feed document.
 *
 * Each [URL] is resolved against the feed fetch URL and any enclosing `xml:base`
 * attributes according to W3C XML Base (Second Edition) and RFC 3986 §5.2.
 *
 * The `*IsRelative` flags record whether the active `xml:base` chain came only from
 * relative references (no absolute scheme/authority declared in XML). Because gofeed
 * parses the XML without the HTTP fetch URL, it already prepends relative `xml:base`
 * paths onto Atom `href`, `src`, `id`, `icon`, and `logo` values; Feeder must resolve
 * those values against [documentUrl] to avoid double-prefixing the relative path.
 * Attributes that gofeed does not rewrite (such as Media RSS `url`) are resolved
 * directly against the effective `xml:base`.
 */
internal data class AtomXmlBaseContext(
    val documentUrl: URL,
    val feedBase: URL,
    val feedBaseIsRelative: Boolean,
    val feedLinkBase: URL? = null,
    val feedLinkBaseIsRelative: Boolean = feedBaseIsRelative,
    val feedImageBase: URL? = null,
    val feedImageBaseIsRelative: Boolean = feedBaseIsRelative,
    val entries: List<AtomEntryXmlBase> = emptyList(),
)

internal data class AtomEntryXmlBase(
    val entryBase: URL,
    val entryBaseIsRelative: Boolean,
    val linkBase: URL? = null,
    val linkBaseIsRelative: Boolean = entryBaseIsRelative,
    val contentBase: URL? = null,
    val contentBaseIsRelative: Boolean = entryBaseIsRelative,
    val idBase: URL? = null,
    val idBaseIsRelative: Boolean = entryBaseIsRelative,
    val enclosureBases: List<Pair<URL, Boolean>> = emptyList(),
)

/**
 * Parses `xml:base` attributes from raw Atom feed bytes using a hardened SAX parser.
 *
 * Returns `null` for non-Atom inputs (JSON Feed, RSS/RDF), malformed XML, or parse failures
 * so callers fall back cleanly to the HTTP fetch URL.
 */
internal fun parseAtomXmlBase(
    documentUrl: URL,
    body: ByteArray,
): AtomXmlBaseContext? {
    if (body.isEmpty() || looksLikeJson(body)) {
        return null
    }

    val documentUri =
        try {
            documentUrl.toURI().withoutFragment()
        } catch (_: URISyntaxException) {
            return null
        }

    return try {
        val factory = createHardenedSaxFactory()
        val reader = factory.newSAXParser().xmlReader
        reader.entityResolver = EntityResolver { _, _ -> InputSource(StringReader("")) }
        val handler = AtomXmlBaseHandler(documentUrl, documentUri)
        reader.contentHandler = handler
        reader.errorHandler = handler
        ByteArrayInputStream(body).use { input ->
            reader.parse(InputSource(input))
        }
        handler.buildContext()
    } catch (_: NotAtomDocumentException) {
        null
    } catch (_: Exception) {
        null
    }
}

/**
 * Resolves a URL value emitted by gofeed against the effective Atom `xml:base`.
 *
 * If [baseIsRelativeToDocument] is `true`, gofeed already resolved the attribute or
 * element text against the relative `xml:base` chain without knowing [documentUrl],
 * so resolving against [documentUrl] yields the final RFC 3986 URI without repeating
 * the relative base path segments.
 */
internal fun resolveAtomGofeedUrl(
    documentUrl: URL,
    effectiveBase: URL,
    baseIsRelativeToDocument: Boolean,
    rawUrl: String,
): String {
    val targetBase = if (baseIsRelativeToDocument) documentUrl else effectiveBase
    return relativeLinkIntoAbsolute(targetBase, rawUrl)
}

/**
 * Resolves [reference] against [base] per RFC 3986 §5.2, handling edge cases where
 * `java.net.URI.resolve` diverges from the specification (empty base path with a
 * relative reference, query-only references, and fragment-only references).
 *
 * Returns `null` if [reference] is not a valid URI or uses an unsupported scheme.
 */
internal fun resolveUriRfc3986(
    base: URI,
    reference: String,
): URI? {
    val trimmed = reference.trim()
    if (trimmed.isEmpty()) {
        return base.withoutFragment()
    }

    val refUri =
        try {
            URI(trimmed)
        } catch (_: URISyntaxException) {
            return null
        }

    if (refUri.isAbsolute) {
        return if (refUri.scheme.lowercase() in SUPPORTED_SCHEMES) {
            refUri.withoutFragment()
        } else {
            null
        }
    }

    val resolved =
        when {
            // Protocol-relative reference: inherit base scheme without double-encoding
            refUri.rawAuthority != null -> {
                try {
                    URI("${base.scheme}:$trimmed")
                } catch (_: URISyntaxException) {
                    return null
                }
            }

            // Query-only reference: JDK's URI.resolve drops the last path segment (JDK-4708535)
            refUri.rawPath.isNullOrEmpty() && refUri.rawQuery != null -> {
                buildUri(
                    scheme = base.scheme,
                    rawAuthority = base.rawAuthority,
                    rawPath = base.rawPath.orEmpty(),
                    rawQuery = refUri.rawQuery,
                )
            }

            // Fragment-only reference: preserve base path and query
            refUri.rawPath.isNullOrEmpty() && refUri.rawQuery == null && refUri.rawFragment != null -> {
                base.withoutFragment()
            }

            else -> {
                val normalizedBase =
                    if (base.rawAuthority != null && base.rawPath.isNullOrEmpty()) {
                        buildUri(base.scheme, base.rawAuthority, "/", base.rawQuery) ?: base
                    } else {
                        base.withoutFragment()
                    }
                try {
                    val rawResolved = normalizedBase.resolve(refUri)
                    val cleanedPath = removeDotSegments(rawResolved.rawPath.orEmpty())
                    if (cleanedPath == rawResolved.rawPath.orEmpty()) {
                        rawResolved
                    } else {
                        buildUri(
                            scheme = rawResolved.scheme,
                            rawAuthority = rawResolved.rawAuthority,
                            rawPath = cleanedPath,
                            rawQuery = rawResolved.rawQuery,
                        )
                    }
                } catch (_: IllegalArgumentException) {
                    return null
                }
            }
        }

    return resolved
        ?.withoutFragment()
        ?.takeIf { it.scheme?.lowercase() in SUPPORTED_SCHEMES && it.toSafeUrl() != null }
}

/**
 * Implements RFC 3986 §5.2.4 `remove_dot_segments` because `java.net.URI` follows
 * RFC 2396 and leaves leading `..` segments in absolute paths (e.g. `/../x`).
 */
private fun removeDotSegments(path: String): String {
    if (!path.contains('.')) return path
    val input = StringBuilder(path)
    val output = StringBuilder()

    while (input.isNotEmpty()) {
        val current = input.toString()
        when {
            current.startsWith("../") -> input.delete(0, 3)
            current.startsWith("./") -> input.delete(0, 2)
            current.startsWith("/./") -> input.replace(0, 3, "/")
            current == "/." -> input.replace(0, 2, "/")
            current.startsWith("/../") -> {
                input.replace(0, 4, "/")
                val lastSlash = output.lastIndexOf("/")
                if (lastSlash >= 0) output.setLength(lastSlash) else output.setLength(0)
            }

            current == "/.." -> {
                input.replace(0, 3, "/")
                val lastSlash = output.lastIndexOf("/")
                if (lastSlash >= 0) output.setLength(lastSlash) else output.setLength(0)
            }

            current == "." || current == ".." -> input.setLength(0)
            else -> {
                val startIndex = if (current.startsWith("/")) 1 else 0
                val nextSlash = current.indexOf('/', startIndex)
                val endIndex = if (nextSlash >= 0) nextSlash else current.length
                output.append(input, 0, endIndex)
                input.delete(0, endIndex)
            }
        }
    }

    return output.toString()
}

private fun buildUri(
    scheme: String?,
    rawAuthority: String?,
    rawPath: String,
    rawQuery: String?,
): URI? =
    try {
        URI(
            buildString {
                scheme?.let { append(it).append(':') }
                rawAuthority?.let { append("//").append(it) }
                append(rawPath)
                rawQuery?.let { append('?').append(it) }
            },
        )
    } catch (_: URISyntaxException) {
        null
    }

private fun URI.withoutFragment(): URI =
    if (rawFragment == null) {
        this
    } else {
        buildUri(scheme, rawAuthority, rawPath.orEmpty(), rawQuery) ?: this
    }

private fun URI.toSafeUrl(): URL? =
    try {
        toURL()
    } catch (_: MalformedURLException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

private fun looksLikeJson(body: ByteArray): Boolean {
    for (byte in body) {
        val ch = byte.toInt().toChar()
        if (ch == ' ' || ch == '\t' || ch == '\r' || ch == '\n') continue
        return ch == '{' || ch == '['
    }
    return false
}

private fun createHardenedSaxFactory(): SAXParserFactory {
    val factory = SAXParserFactory.newInstance()
    factory.isNamespaceAware = true
    factory.isValidating = false
    runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
    runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
    runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
    runCatching { factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
    runCatching { factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
    return factory
}

private class NotAtomDocumentException : SAXException()

private class AtomXmlBaseHandler(
    private val documentUrl: URL,
    documentUri: URI,
) : DefaultHandler() {
    private data class BaseFrame(
        val uri: URI,
        val url: URL,
        val hasDeclaredAbsoluteBase: Boolean,
        val isRelativeToDocument: Boolean,
        val localName: String,
    )

    private class EntryBuilder(
        val entryBase: URL,
        val entryBaseIsRelative: Boolean,
    ) {
        var linkBase: URL? = null
        var linkBaseIsRelative: Boolean = entryBaseIsRelative
        var contentBase: URL? = null
        var contentBaseIsRelative: Boolean = entryBaseIsRelative
        var idBase: URL? = null
        var idBaseIsRelative: Boolean = entryBaseIsRelative
        val enclosureBases: MutableList<Pair<URL, Boolean>> = mutableListOf()

        fun build() =
            AtomEntryXmlBase(
                entryBase = entryBase,
                entryBaseIsRelative = entryBaseIsRelative,
                linkBase = linkBase,
                linkBaseIsRelative = linkBaseIsRelative,
                contentBase = contentBase,
                contentBaseIsRelative = contentBaseIsRelative,
                idBase = idBase,
                idBaseIsRelative = idBaseIsRelative,
                enclosureBases = enclosureBases,
            )
    }

    private val stack = ArrayDeque<BaseFrame>()
    private var sawRoot = false
    private var feedBase: URL = documentUrl
    private var feedBaseIsRelative: Boolean = false
    private var feedLinkBase: URL? = null
    private var feedLinkBaseIsRelative: Boolean = false
    private var feedLogoBase: URL? = null
    private var feedLogoBaseIsRelative: Boolean = false
    private var feedIconBase: URL? = null
    private var feedIconBaseIsRelative: Boolean = false
    private var currentEntry: EntryBuilder? = null
    private val entries = mutableListOf<AtomEntryXmlBase>()

    init {
        stack.addLast(
            BaseFrame(
                uri = documentUri,
                url = documentUrl,
                hasDeclaredAbsoluteBase = false,
                isRelativeToDocument = false,
                localName = "",
            ),
        )
    }

    override fun startElement(
        uri: String,
        localName: String,
        qName: String,
        attributes: Attributes,
    ) {
        val normalizedLocal = localName.ifEmpty { qName.substringAfter(':') }.lowercase()

        if (!sawRoot) {
            sawRoot = true
            if (normalizedLocal != "feed" || uri !in SUPPORTED_ATOM_NAMESPACES) {
                throw NotAtomDocumentException()
            }
        }

        val parent = stack.last()
        val xmlBaseRaw = findXmlBaseAttribute(attributes)
        val frame = computeFrame(parent, xmlBaseRaw, normalizedLocal)
        stack.addLast(frame)

        // Depth 2 = <feed> (including initial document frame at depth 1)
        when (stack.size) {
            2 -> {
                feedBase = frame.url
                feedBaseIsRelative = frame.isRelativeToDocument
            }

            3 -> {
                when (normalizedLocal) {
                    "link" -> {
                        val rel =
                            attributes
                                .getValue("rel")
                                ?.trim()
                                ?.lowercase()
                                .orEmpty()
                                .ifEmpty { "alternate" }
                        if (rel == "alternate" && feedLinkBase == null) {
                            feedLinkBase = frame.url
                            feedLinkBaseIsRelative = frame.isRelativeToDocument
                        }
                    }

                    "logo" -> {
                        if (feedLogoBase == null) {
                            feedLogoBase = frame.url
                            feedLogoBaseIsRelative = frame.isRelativeToDocument
                        }
                    }

                    "icon" -> {
                        if (feedIconBase == null) {
                            feedIconBase = frame.url
                            feedIconBaseIsRelative = frame.isRelativeToDocument
                        }
                    }

                    "entry" -> {
                        currentEntry = EntryBuilder(frame.url, frame.isRelativeToDocument)
                    }
                }
            }

            4 -> {
                val entry = currentEntry ?: return
                when (normalizedLocal) {
                    "link" -> {
                        val rel =
                            attributes
                                .getValue("rel")
                                ?.trim()
                                ?.lowercase()
                                .orEmpty()
                                .ifEmpty { "alternate" }
                        when (rel) {
                            "alternate" -> {
                                if (entry.linkBase == null) {
                                    entry.linkBase = frame.url
                                    entry.linkBaseIsRelative = frame.isRelativeToDocument
                                }
                            }

                            "enclosure" -> {
                                entry.enclosureBases.add(frame.url to frame.isRelativeToDocument)
                            }
                        }
                    }

                    "content" -> {
                        if (entry.contentBase == null) {
                            entry.contentBase = frame.url
                            entry.contentBaseIsRelative = frame.isRelativeToDocument
                        }
                    }

                    "id" -> {
                        if (entry.idBase == null) {
                            entry.idBase = frame.url
                            entry.idBaseIsRelative = frame.isRelativeToDocument
                        }
                    }
                }
            }
        }
    }

    override fun endElement(
        uri: String,
        localName: String,
        qName: String,
    ) {
        if (stack.size == 3 && currentEntry != null) {
            entries.add(currentEntry!!.build())
            currentEntry = null
        }
        if (stack.size > 1) {
            stack.removeLast()
        }
    }

    fun buildContext(): AtomXmlBaseContext? {
        if (!sawRoot) return null
        val imageBase = feedLogoBase ?: feedIconBase
        val imageBaseIsRelative =
            when {
                feedLogoBase != null -> feedLogoBaseIsRelative
                feedIconBase != null -> feedIconBaseIsRelative
                else -> feedBaseIsRelative
            }
        return AtomXmlBaseContext(
            documentUrl = documentUrl,
            feedBase = feedBase,
            feedBaseIsRelative = feedBaseIsRelative,
            feedLinkBase = feedLinkBase,
            feedLinkBaseIsRelative = feedLinkBaseIsRelative,
            feedImageBase = imageBase,
            feedImageBaseIsRelative = imageBaseIsRelative,
            entries = entries,
        )
    }

    private fun findXmlBaseAttribute(attributes: Attributes): String? {
        for (i in 0 until attributes.length) {
            val attrUri = attributes.getURI(i)
            val attrLocal = attributes.getLocalName(i)
            val attrQName = attributes.getQName(i)
            if ((attrUri == XMLConstants.XML_NS_URI && attrLocal == XML_BASE_ATTR) ||
                attrQName == XML_BASE_QNAME
            ) {
                return attributes.getValue(i)
            }
        }
        return null
    }

    private fun computeFrame(
        parent: BaseFrame,
        xmlBaseRaw: String?,
        localName: String,
    ): BaseFrame {
        val trimmed = xmlBaseRaw?.trim()
        if (trimmed.isNullOrEmpty()) {
            return BaseFrame(
                uri = parent.uri,
                url = parent.url,
                hasDeclaredAbsoluteBase = parent.hasDeclaredAbsoluteBase,
                isRelativeToDocument = parent.isRelativeToDocument,
                localName = localName,
            )
        }

        val resolvedUri =
            resolveUriRfc3986(parent.uri, trimmed)
                ?: return BaseFrame(
                    uri = parent.uri,
                    url = parent.url,
                    hasDeclaredAbsoluteBase = parent.hasDeclaredAbsoluteBase,
                    isRelativeToDocument = parent.isRelativeToDocument,
                    localName = localName,
                )
        val resolvedUrl =
            resolvedUri.toSafeUrl()
                ?: return BaseFrame(
                    uri = parent.uri,
                    url = parent.url,
                    hasDeclaredAbsoluteBase = parent.hasDeclaredAbsoluteBase,
                    isRelativeToDocument = parent.isRelativeToDocument,
                    localName = localName,
                )

        val refDeclaresAuthority =
            runCatching { URI(trimmed) }.getOrNull()?.let { it.isAbsolute || it.rawAuthority != null } == true
        val hasDeclaredAbsoluteBase = refDeclaresAuthority || parent.hasDeclaredAbsoluteBase
        val isRelativeToDocument = !hasDeclaredAbsoluteBase

        return BaseFrame(
            uri = resolvedUri,
            url = resolvedUrl,
            hasDeclaredAbsoluteBase = hasDeclaredAbsoluteBase,
            isRelativeToDocument = isRelativeToDocument,
            localName = localName,
        )
    }
}
