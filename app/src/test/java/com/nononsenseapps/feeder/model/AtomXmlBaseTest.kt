package com.nononsenseapps.feeder.model

import com.nononsenseapps.feeder.model.gofeed.FeederGoItem
import com.nononsenseapps.feeder.model.gofeed.GoEnclosure
import com.nononsenseapps.feeder.model.gofeed.GoExtension
import com.nononsenseapps.feeder.model.gofeed.GoImage
import com.nononsenseapps.feeder.model.gofeed.makeGoItem
import org.junit.Test
import java.net.URI
import java.net.URL
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AtomXmlBaseTest {
    private val fetchUrl = URL("https://proxy.example.com/feeds/atom.xml")

    @Test
    fun resolvesAbsoluteFeedLevelXmlBase() {
        val xml =
            """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom" xml:base="https://origin.example.org/blog/">
              <title>Origin Blog</title>
              <link rel="self" href="/atom.xml"/>
              <link rel="alternate" href="home.html"/>
              <icon>favicon.png</icon>
              <entry>
                <id>post-1</id>
                <title>First</title>
                <link rel="alternate" href="first.html"/>
              </entry>
            </feed>
            """.trimIndent()

        val ctx = assertNotNull(parseAtomXmlBase(fetchUrl, xml.toByteArray()))
        assertEquals(URL("https://origin.example.org/blog/"), ctx.feedBase)
        assertFalse(ctx.feedBaseIsRelative)
        assertEquals(URL("https://origin.example.org/blog/"), ctx.feedLinkBase)
        assertEquals(URL("https://origin.example.org/blog/"), ctx.feedImageBase)
        assertEquals(1, ctx.entries.size)
        assertEquals(URL("https://origin.example.org/blog/"), ctx.entries[0].entryBase)
        assertFalse(ctx.entries[0].entryBaseIsRelative)
    }

    @Test
    fun resolvesNestedRelativeAndAbsoluteBasesAcrossFeedEntryLinkAndContent() {
        val xml =
            """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom" xml:base="https://origin.example.org/news/">
              <title>Nested</title>
              <link rel="alternate" xml:base="portal/" href="index.html"/>
              <logo xml:base="brand/">logo.png</logo>
              <icon xml:base="icons/">favicon.png</icon>
              <entry xml:base="2026/12/">
                <id xml:base="ids/">entry-1</id>
                <title>Post 1</title>
                <link rel="alternate" xml:base="articles/" href="hello.html"/>
                <link rel="enclosure" xml:base="media/" type="image/jpeg" href="cover.jpg"/>
                <content type="html" xml:base="assets/">&lt;img src="photo.png"/&gt;</content>
              </entry>
              <entry xml:base="https://cdn.example.net/special/">
                <id>entry-2</id>
                <title>Post 2</title>
                <link href="override.html"/>
                <content type="html" xml:base="../shared/">&lt;img src="pic.webp"/&gt;</content>
              </entry>
              <entry>
                <id>entry-3</id>
                <title>Post 3</title>
                <link href="inherits-feed.html"/>
              </entry>
            </feed>
            """.trimIndent()

        val ctx = assertNotNull(parseAtomXmlBase(fetchUrl, xml.toByteArray()))
        assertEquals(URL("https://origin.example.org/news/"), ctx.feedBase)
        assertEquals(URL("https://origin.example.org/news/portal/"), ctx.feedLinkBase)
        // Logo takes precedence over icon in Atom
        assertEquals(URL("https://origin.example.org/news/brand/"), ctx.feedImageBase)

        assertEquals(3, ctx.entries.size)

        val e1 = ctx.entries[0]
        assertEquals(URL("https://origin.example.org/news/2026/12/"), e1.entryBase)
        assertEquals(URL("https://origin.example.org/news/2026/12/ids/"), e1.idBase)
        assertEquals(URL("https://origin.example.org/news/2026/12/articles/"), e1.linkBase)
        assertEquals(URL("https://origin.example.org/news/2026/12/assets/"), e1.contentBase)
        assertEquals(listOf(URL("https://origin.example.org/news/2026/12/media/") to false), e1.enclosureBases)
        assertFalse(e1.entryBaseIsRelative)

        val e2 = ctx.entries[1]
        assertEquals(URL("https://cdn.example.net/special/"), e2.entryBase)
        assertEquals(URL("https://cdn.example.net/special/"), e2.linkBase)
        assertEquals(URL("https://cdn.example.net/shared/"), e2.contentBase)
        assertFalse(e2.entryBaseIsRelative)

        val e3 = ctx.entries[2]
        assertEquals(URL("https://origin.example.org/news/"), e3.entryBase)
        assertEquals(URL("https://origin.example.org/news/"), e3.linkBase)
        assertNull(e3.contentBase)
        assertFalse(e3.entryBaseIsRelative)
    }

    @Test
    fun ignoresNestedSourceElementsWhenRecordingEntryBases() {
        val xml =
            """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom" xml:base="https://origin.example.org/">
              <title>Source Test</title>
              <entry xml:base="posts/">
                <source>
                  <link rel="alternate" xml:base="https://syndicated.example.com/" href="other.html"/>
                  <id xml:base="https://syndicated.example.com/">source-id</id>
                </source>
                <id>real-id</id>
                <link rel="alternate" href="real.html"/>
              </entry>
            </feed>
            """.trimIndent()

        val ctx = assertNotNull(parseAtomXmlBase(fetchUrl, xml.toByteArray()))
        val entry = ctx.entries.single()
        assertEquals(URL("https://origin.example.org/posts/"), entry.entryBase)
        assertEquals(URL("https://origin.example.org/posts/"), entry.linkBase)
        assertEquals(URL("https://origin.example.org/posts/"), entry.idBase)
    }

    @Test
    fun tracksRelativeXmlBaseChainToAvoidDoublePrefixing() {
        val xml =
            """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom" xml:base="blog/">
              <title>Relative</title>
              <entry xml:base="2026/">
                <link href="post.html"/>
                <content type="html" xml:base="img/">&lt;img src="a.png"/&gt;</content>
              </entry>
              <entry xml:base="https://other.example.org/posts/">
                <link href="abs.html"/>
              </entry>
            </feed>
            """.trimIndent()

        val ctx = assertNotNull(parseAtomXmlBase(fetchUrl, xml.toByteArray()))
        assertEquals(URL("https://proxy.example.com/feeds/blog/"), ctx.feedBase)
        assertTrue(ctx.feedBaseIsRelative)

        val e1 = ctx.entries[0]
        assertEquals(URL("https://proxy.example.com/feeds/blog/2026/"), e1.entryBase)
        assertTrue(e1.entryBaseIsRelative)
        assertEquals(URL("https://proxy.example.com/feeds/blog/2026/img/"), e1.contentBase)
        assertTrue(e1.contentBaseIsRelative)

        // When gofeed already prefixed relative xml:base segments onto href, resolving
        // against documentUrl avoids producing /feeds/blog/2026/blog/2026/post.html.
        assertEquals(
            "https://proxy.example.com/feeds/blog/2026/post.html",
            resolveAtomGofeedUrl(
                documentUrl = fetchUrl,
                effectiveBase = e1.linkBase ?: e1.entryBase,
                baseIsRelativeToDocument = e1.linkBaseIsRelative,
                rawUrl = "blog/2026/post.html",
            ),
        )

        val e2 = ctx.entries[1]
        assertEquals(URL("https://other.example.org/posts/"), e2.entryBase)
        assertFalse(e2.entryBaseIsRelative)
        assertEquals(
            "https://other.example.org/posts/abs.html",
            resolveAtomGofeedUrl(
                documentUrl = fetchUrl,
                effectiveBase = e2.linkBase ?: e2.entryBase,
                baseIsRelativeToDocument = e2.linkBaseIsRelative,
                rawUrl = "abs.html",
            ),
        )
    }

    @Test
    fun keepsAbsoluteFlagWhenFeedXmlBaseMatchesDocumentUrl() {
        val xml =
            """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom" xml:base="https://proxy.example.com/feeds/atom.xml">
              <title>Same Base</title>
              <entry xml:base="archive/">
                <link href="post.html"/>
              </entry>
            </feed>
            """.trimIndent()

        val ctx = assertNotNull(parseAtomXmlBase(fetchUrl, xml.toByteArray()))
        assertFalse(ctx.feedBaseIsRelative)
        val entry = ctx.entries.single()
        assertEquals(URL("https://proxy.example.com/feeds/archive/"), entry.entryBase)
        assertFalse(entry.entryBaseIsRelative)
    }

    @Test
    fun handlesIssue883RealWorldFeedStructure() {
        val docUrl = URL("https://proxy.example.com/cached/atom.xml")
        val xml =
            """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom" xml:lang="en" xml:base="https://annaaurora.eu/">
              <id>https://annaaurora.eu/</id>
              <title>Anna Aurora Kitsüne</title>
              <link rel="self" href="/atom.xml" type="application/atom+xml"/>
              <link rel="related" href="/" type="text/html"/>
              <icon>/static/favicon.png</icon>
              <entry xml:base="/blog/fixing-jrc-b008-usb-c-socket-breakout-board/">
                <id>tag:anna@annaaurora.eu,2026-05-13:0</id>
                <title>Fixing JRC-B008</title>
                <link rel="alternate" type="html" href="/"/>
                <content type="html">&lt;img src="./infographic.avif"/&gt;</content>
              </entry>
            </feed>
            """.trimIndent()

        val ctx = assertNotNull(parseAtomXmlBase(docUrl, xml.toByteArray()))
        assertEquals(URL("https://annaaurora.eu/"), ctx.feedBase)
        assertEquals(URL("https://annaaurora.eu/"), ctx.feedImageBase)
        val entry = ctx.entries.single()
        assertEquals(URL("https://annaaurora.eu/blog/fixing-jrc-b008-usb-c-socket-breakout-board/"), entry.entryBase)
        assertEquals(URL("https://annaaurora.eu/blog/fixing-jrc-b008-usb-c-socket-breakout-board/"), entry.linkBase)
        assertEquals(URL("https://annaaurora.eu/blog/fixing-jrc-b008-usb-c-socket-breakout-board/"), entry.contentBase)

        // Per RFC 3986, root-relative "/" resolves against authority root; "./" resolves against entry base.
        assertEquals(
            URI("https://annaaurora.eu/"),
            resolveUriRfc3986(entry.linkBase!!.toURI(), "/"),
        )
        assertEquals(
            URI("https://annaaurora.eu/blog/fixing-jrc-b008-usb-c-socket-breakout-board/infographic.avif"),
            resolveUriRfc3986(entry.contentBase!!.toURI(), "./infographic.avif"),
        )
    }

    @Test
    fun handlesProtocolRelativeEmptyInvalidAndDotSegmentXmlBase() {
        val xml =
            """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom" xml:base="//cdn.example.org/a/b/">
              <title>Edge Cases</title>
              <entry xml:base="../c/">
                <link href="post.html"/>
              </entry>
              <entry xml:base="">
                <link href="empty.html"/>
              </entry>
              <entry xml:base="http://[invalid">
                <link href="bad.html"/>
              </entry>
              <entry xml:base="urn:isbn:0451450523">
                <link href="unsupported-scheme.html"/>
              </entry>
              <entry xml:base="   sub/   ">
                <link href="trimmed.html"/>
              </entry>
            </feed>
            """.trimIndent()

        val ctx = assertNotNull(parseAtomXmlBase(fetchUrl, xml.toByteArray()))
        assertEquals(URL("https://cdn.example.org/a/b/"), ctx.feedBase)
        assertFalse(ctx.feedBaseIsRelative)
        assertEquals(URL("https://cdn.example.org/a/c/"), ctx.entries[0].entryBase)
        assertEquals(URL("https://cdn.example.org/a/b/"), ctx.entries[1].entryBase)
        assertEquals(URL("https://cdn.example.org/a/b/"), ctx.entries[2].entryBase)
        assertEquals(URL("https://cdn.example.org/a/b/"), ctx.entries[3].entryBase)
        assertEquals(URL("https://cdn.example.org/a/b/sub/"), ctx.entries[4].entryBase)
    }

    @Test
    fun resolveUriRfc3986CoversJdkDivergentEdgeCases() {
        // Empty base path + relative ref must insert "/"
        assertEquals(
            URI("https://example.com/post"),
            resolveUriRfc3986(URI("https://example.com"), "post"),
        )
        // Query-only ref must keep last path segment (JDK-4708535)
        assertEquals(
            URI("https://example.com/a/b?page=2"),
            resolveUriRfc3986(URI("https://example.com/a/b"), "?page=2"),
        )
        // Fragment-only ref keeps base path and query, stripped for base URI usage
        assertEquals(
            URI("https://example.com/a/b?q=1"),
            resolveUriRfc3986(URI("https://example.com/a/b?q=1"), "#section"),
        )
        // File-like base path drops last segment per RFC 3986 §5.2.3
        assertEquals(
            URI("https://example.com/a/c"),
            resolveUriRfc3986(URI("https://example.com/a/b"), "c"),
        )
        // Dot segments clamp at root and preserve percent encoding
        assertEquals(
            URI("https://example.com/x"),
            resolveUriRfc3986(URI("https://example.com/a/"), "../../x"),
        )
        assertEquals(
            URI("https://example.com/a/g"),
            resolveUriRfc3986(URI("https://example.com/a/b/c/"), "./../../g"),
        )
        assertEquals(
            URI("https://example.com/my%20blog/old?q=a%20b"),
            resolveUriRfc3986(URI("https://example.com/my%20blog/old?x=1"), "?q=a%20b#frag"),
        )
        assertEquals(
            URI("https://example.com/my%20dir/post"),
            resolveUriRfc3986(URI("https://example.com/my%20dir/sub/"), "../post#frag"),
        )
        // Root-relative ref overrides path
        assertEquals(
            URI("https://example.com/root"),
            resolveUriRfc3986(URI("https://example.com/a/b/"), "/root"),
        )
        // Fragment on absolute base is stripped
        assertEquals(
            URI("https://other.org/dir/"),
            resolveUriRfc3986(URI("https://example.com/"), "https://other.org/dir/#frag"),
        )
        // Unsupported scheme returns null
        assertNull(resolveUriRfc3986(URI("https://example.com/"), "tag:example.org,2026:1"))
    }

    @Test
    fun returnsNullForNonAtomAndMalformedInputs() {
        val rss = """<?xml version="1.0"?><rss version="2.0"><channel><title>RSS</title></channel></rss>"""
        val rdf = """<?xml version="1.0"?><rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#"/>"""
        val json = """{"version": "https://jsonfeed.org/version/1.1", "title": "JSON"}"""
        val broken = """<feed xmlns="http://www.w3.org/2005/Atom" xml:base="https://example.com/"><entry>"""

        assertNull(parseAtomXmlBase(fetchUrl, rss.toByteArray()))
        assertNull(parseAtomXmlBase(fetchUrl, rdf.toByteArray()))
        assertNull(parseAtomXmlBase(fetchUrl, json.toByteArray()))
        assertNull(parseAtomXmlBase(fetchUrl, broken.toByteArray()))
        assertNull(parseAtomXmlBase(fetchUrl, ByteArray(0)))
    }

    @Test
    fun blocksXxeAndEntityExpansionPayloads() {
        val xxe =
            """
            <?xml version="1.0" encoding="utf-8"?>
            <!DOCTYPE feed [
              <!ENTITY secret SYSTEM "file:///etc/passwd">
            ]>
            <feed xmlns="http://www.w3.org/2005/Atom" xml:base="https://example.com/&secret;/">
              <title>XXE</title>
            </feed>
            """.trimIndent()

        val billionLaughs =
            """
            <?xml version="1.0" encoding="utf-8"?>
            <!DOCTYPE feed [
              <!ENTITY lol "lol">
              <!ENTITY lol2 "&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;">
              <!ENTITY lol3 "&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;">
              <!ENTITY lol4 "&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;">
            ]>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <title>&lol4;</title>
            </feed>
            """.trimIndent()

        assertNull(parseAtomXmlBase(fetchUrl, xxe.toByteArray()))
        assertNull(parseAtomXmlBase(fetchUrl, billionLaughs.toByteArray()))
    }

    @Test
    fun feederGoItemResolvesLinksEnclosuresMediaAndContentUsingXmlBase() {
        val entryBase = URL("https://origin.example.org/blog/2026/")
        val linkBase = URL("https://origin.example.org/blog/2026/articles/")
        val contentBase = URL("https://origin.example.org/blog/2026/assets/")
        val enclosureBase = URL("https://cdn.example.org/media/")

        val item =
            FeederGoItem(
                goItem =
                    makeGoItem(
                        guid = "entry-1",
                        link = "post.html",
                        content = "<p><img src='inline.png' alt='inline'/></p>",
                        image = GoImage(url = "thumb.jpg", title = null),
                        enclosures =
                            listOf(
                                GoEnclosure(
                                    url = "cover.jpg",
                                    length = "100000",
                                    type = "image/jpeg",
                                ),
                            ),
                        extensions =
                            mapOf(
                                "media" to
                                    mapOf(
                                        "content" to
                                            listOf(
                                                GoExtension(
                                                    name = "content",
                                                    value = null,
                                                    attrs = mapOf("url" to "media-thumb.webp", "width" to "800"),
                                                    children = null,
                                                ),
                                            ),
                                    ),
                            ),
                    ),
                feedAuthor = null,
                feedBaseUrl = entryBase,
                documentBaseUrl = fetchUrl,
                linkBaseUrl = linkBase,
                contentBaseUrl = contentBase,
                enclosureBases = listOf(enclosureBase to false),
            )

        assertEquals("https://origin.example.org/blog/2026/articles/post.html", item.link)
        assertEquals("https://origin.example.org/blog/2026/entry-1", item.guid)
        assertEquals("https://cdn.example.org/media/cover.jpg", item.resolvedEnclosures?.single()?.url)
        assertEquals("https://origin.example.org/blog/2026/media-thumb.webp", item.feedThumbnail?.url)
        assertEquals("https://origin.example.org/blog/2026/assets/inline.png", item.bodyThumbnail?.url)
    }

    @Test
    fun feederGoItemAvoidsDoublePrefixingRelativeXmlBaseChain() {
        val entryBase = URL("https://proxy.example.com/feeds/blog/2026/")
        val item =
            FeederGoItem(
                goItem =
                    makeGoItem(
                        guid = "blog/2026/entry-1",
                        link = "blog/2026/post.html",
                        content = "<p><img src='blog/2026/assets/hero.png'/></p>",
                        enclosures =
                            listOf(
                                GoEnclosure(
                                    url = "blog/2026/cover.png",
                                    length = "60000",
                                    type = "image/png",
                                ),
                            ),
                        extensions =
                            mapOf(
                                "media" to
                                    mapOf(
                                        "thumbnail" to
                                            listOf(
                                                GoExtension(
                                                    name = "thumbnail",
                                                    value = null,
                                                    attrs = mapOf("url" to "unprefixed.jpg", "width" to "720"),
                                                    children = null,
                                                ),
                                            ),
                                    ),
                            ),
                    ),
                feedAuthor = null,
                feedBaseUrl = entryBase,
                documentBaseUrl = fetchUrl,
                contentBaseUrl = URL("https://proxy.example.com/feeds/blog/2026/assets/"),
                contentBaseIsRelativeToDocument = true,
                baseIsRelativeToDocument = true,
            )

        assertEquals("https://proxy.example.com/feeds/blog/2026/post.html", item.link)
        assertEquals("https://proxy.example.com/feeds/blog/2026/entry-1", item.guid)
        assertEquals("https://proxy.example.com/feeds/blog/2026/cover.png", item.resolvedEnclosures?.single()?.url)
        assertEquals("https://proxy.example.com/feeds/blog/2026/assets/hero.png", item.bodyThumbnail?.url)
        assertEquals("https://proxy.example.com/feeds/blog/2026/unprefixed.jpg", item.feedThumbnail?.url)
    }
}
