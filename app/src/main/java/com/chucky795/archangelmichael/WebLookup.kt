package com.chucky795.archangelmichael

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder

data class WebResult(val title: String, val snippet: String, val url: String)

/**
 * Live web access for Voice and Chat: direct URL reading + live web search (DuckDuckGo HTML, Instant Answer fallback).
 * Pure helpers (URL extraction, HTML cleaning, trigger detection, result parsing) are unit-tested.
 */
object WebLookup {
    const val MAX_PAGE_CHARS = 4000
    const val MAX_CONTEXT_CHARS = 9000
    const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
    const val DDG_HTML = "https://html.duckduckgo.com/html/?q="
    const val DDG_IA = "https://api.duckduckgo.com/?format=json&no_html=1&skip_disambig=1&q="

    private val URL_REGEX = Regex("(?i)\\b(?:https?://|www\\.)[^\\s<>\"')\\]]+")

    /** Extract http(s)/www URLs mentioned in a message, normalized to include a scheme. */
    fun extractUrls(text: String): List<String> =
        URL_REGEX.findAll(text).map { m ->
            var u = m.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '"', '\'')
            if (u.startsWith("www.", ignoreCase = true)) u = "https://$u"
            u
        }.filter { it.length > 10 }.distinct().take(3).toList()

    private val ENTITIES = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ",
        "mdash" to "—", "ndash" to "–", "hellip" to "…", "rsquo" to "’", "lsquo" to "‘",
        "rdquo" to "”", "ldquo" to "“", "copy" to "©", "trade" to "™", "deg" to "°",
    )

    fun decodeEntities(s: String): String = Regex("&(#x[0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);").replace(s) { m ->
        val e = m.groupValues[1]
        try {
            when {
                e.startsWith("#x") -> String(Character.toChars(e.substring(2).toInt(16)))
                e.startsWith("#") -> String(Character.toChars(e.substring(1).toInt()))
                else -> ENTITIES[e.lowercase()] ?: m.value
            }
        } catch (ex: Exception) { m.value }
    }

    /** Strip scripts/styles/tags from HTML and return readable plain text, capped at [maxChars]. */
    fun htmlToText(html: String, maxChars: Int = MAX_PAGE_CHARS): String {
        var s = html
        s = s.replace(Regex("(?is)<!--.*?-->"), " ")
        s = s.replace(Regex("(?is)<(script|style|noscript|svg|head|iframe|template)\\b[^>]*>.*?</\\1\\s*>"), " ")
        s = s.replace(Regex("(?is)<(br|/p|/div|/li|/h[1-6]|/tr|/section|/article|/header|/footer|/blockquote)\\b[^>]*>"), "\n")
        s = s.replace(Regex("(?is)<li\\b[^>]*>"), "\n- ")
        s = s.replace(Regex("(?s)<[^>]+>"), " ")
        s = decodeEntities(s)
        s = s.replace('\u00A0', ' ')
        s = s.lines().map { it.replace(Regex("[ \\t\\r\\f]+"), " ").trim() }.filter { it.isNotEmpty() }.joinToString("\n")
        return if (s.length > maxChars) s.take(maxChars).trimEnd() + "…" else s
    }

    fun pageTitle(html: String): String {
        val t = Regex("(?is)<title[^>]*>(.*?)</title>").find(html)?.groupValues?.get(1) ?: return ""
        return decodeEntities(t).replace(Regex("\\s+"), " ").trim()
    }

    private val TRIGGER_PHRASES = listOf(
        "search", "look up", "look it up", "lookup", "google", "on the web", "online", "on the internet", "browse",
        "website", "web site", "web page", "news", "headline", "latest", "current", "currently", "right now",
        "today's", "tonight", "this week", "weather", "forecast", "temperature outside", "price", "prices", "cost of",
        "stock", "score", "scores", "who won", "standings", "release date", "recent", "update on", "updates on",
        "what's happening", "whats happening", "what happened", "trending", "near me", "exchange rate",
    )

    /** Decide whether a message should trigger a live web search. */
    fun shouldSearch(text: String, forceWeb: Boolean = false): Boolean {
        if (forceWeb) return true
        val t = text.lowercase()
        if (t.isBlank()) return false
        return TRIGGER_PHRASES.any { p ->
            if (p.any { !it.isLetter() && it != '\'' }) t.contains(p)
            else Regex("\\b" + Regex.escape(p) + "\\b").containsMatchIn(t)
        }
    }

    /** Clean a user message into a search query. */
    fun searchQuery(text: String): String =
        text.replace(URL_REGEX, " ").replace(Regex("\\s+"), " ").trim().take(300)

    private fun unwrapDdg(href: String): String {
        var h = decodeEntities(href)
        if (h.startsWith("//")) h = "https:$h"
        val idx = h.indexOf("uddg=")
        if (idx >= 0) {
            val enc = h.substring(idx + 5).substringBefore('&')
            h = runCatching { URLDecoder.decode(enc, "UTF-8") }.getOrDefault(enc)
        }
        return h
    }

    /** Parse DuckDuckGo HTML results page. */
    fun parseDdgHtml(html: String, limit: Int = 5): List<WebResult> {
        val out = mutableListOf<WebResult>()
        val linkRe = Regex("(?is)<a\\b([^>]*class=\"[^\"]*result__a[^\"]*\"[^>]*)>(.*?)</a>")
        val matches = linkRe.findAll(html).toList()
        for ((i, m) in matches.withIndex()) {
            val attrs = m.groupValues[1]
            val href = Regex("href=\"([^\"]*)\"").find(attrs)?.groupValues?.get(1) ?: continue
            val url = unwrapDdg(href)
            if (url.contains("duckduckgo.com/y.js")) continue // ads
            val title = htmlToText(m.groupValues[2], 300)
            val end = matches.getOrNull(i + 1)?.range?.first ?: html.length
            val seg = html.substring(m.range.last + 1, end)
            val snip = Regex("(?is)<(?:a|div|span)\\b[^>]*class=\"[^\"]*result__snippet[^\"]*\"[^>]*>(.*?)</(?:a|div|span)>")
                .find(seg)?.groupValues?.get(1)?.let { htmlToText(it, 500) } ?: ""
            if (title.isNotBlank() && url.startsWith("http")) out.add(WebResult(title, snip, url))
            if (out.size >= limit) break
        }
        return out
    }


    const val BING = "https://www.bing.com/search?setlang=en&q="

    /** Parse Bing search results page (fallback when DuckDuckGo serves a bot challenge). */
    fun parseBingHtml(html: String, limit: Int = 5): List<WebResult> {
        val out = mutableListOf<WebResult>()
        val blocks = html.split(Regex("(?i)<li[^>]*class=\"[^\"]*b_algo")).drop(1)
        for (b0 in blocks) {
            val b = b0.substringBefore("</li>")
            val header = Regex("(?is)<div[^>]*class=\"[^\"]*b_algoheader[^\"]*\"[^>]*>(.*?)</div>").find(b)?.groupValues?.get(1)
                ?: Regex("(?is)<h2[^>]*>(.*?)</h2>").find(b)?.groupValues?.get(1) ?: continue
            val href = Regex("(?is)<a[^>]*href=\"([^\"]+)\"").find(header)?.groupValues?.get(1)
                ?: Regex("(?is)<a[^>]*href=\"([^\"]+)\"").find(b)?.groupValues?.get(1) ?: ""
            val url = decodeEntities(href)
            val title = htmlToText(header, 300)
            val snip = Regex("(?is)<div[^>]*class=\"[^\"]*b_caption[^\"]*\"[^>]*>(.*?)</div>").find(b)?.groupValues?.get(1)
                ?.let { htmlToText(it, 500) }
                ?: Regex("(?is)<p[^>]*>(.*?)</p>").find(b)?.groupValues?.get(1)?.let { htmlToText(it, 500) } ?: ""
            if (title.isNotBlank() && url.startsWith("http")) out.add(WebResult(title, snip, url))
            if (out.size >= limit) break
        }
        return out
    }

    /** Parse DuckDuckGo Instant Answer JSON. */
    fun parseInstantAnswer(json: String, limit: Int = 5): List<WebResult> {
        val out = mutableListOf<WebResult>()
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return out
        val abs = root.optString("AbstractText").trim()
        if (abs.isNotEmpty()) out.add(WebResult(root.optString("Heading").ifBlank { "Instant answer" }, abs, root.optString("AbstractURL")))
        val ans = root.optString("Answer").trim()
        if (ans.isNotEmpty()) out.add(WebResult("Answer", htmlToText(ans, 500), ""))
        fun walk(arr: org.json.JSONArray?) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.has("Topics")) { walk(o.optJSONArray("Topics")); continue }
                val text = o.optString("Text").trim()
                if (text.isNotEmpty()) out.add(WebResult(text.substringBefore(" - ").take(120), text, o.optString("FirstURL")))
            }
        }
        walk(root.optJSONArray("Results"))
        walk(root.optJSONArray("RelatedTopics"))
        return out.distinctBy { it.snippet }.take(limit)
    }

    fun formatResults(query: String, results: List<WebResult>, source: String): String {
        if (results.isEmpty()) return ""
        val sb = StringBuilder("LIVE WEB SEARCH RESULTS for \"$query\" (via $source):\n")
        results.forEachIndexed { i, r ->
            sb.append("${i + 1}. ${r.title}")
            if (r.snippet.isNotBlank() && r.snippet != r.title) sb.append(" — ${r.snippet}")
            if (r.url.isNotBlank()) sb.append(" [${r.url}]")
            sb.append("\n")
        }
        return sb.toString().trim()
    }

    private fun httpGet(url: String, maxBytes: Int = 1_500_000): Pair<Int, String> {
        var current = url
        repeat(5) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "text/html,application/xhtml+xml,application/json;q=0.9,*/*;q=0.8")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return code to ""
                    current = URL(URL(current), loc).toString()
                    if (!current.startsWith("http")) return code to ""
                    return@repeat
                }
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val bytes = stream?.use { input ->
                    val buf = ByteArray(16 * 1024)
                    val out = java.io.ByteArrayOutputStream()
                    while (out.size() < maxBytes) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                    }
                    out.toByteArray()
                } ?: ByteArray(0)
                val charset = conn.contentType?.let { Regex("charset=([\\w-]+)", RegexOption.IGNORE_CASE).find(it)?.groupValues?.get(1) }
                    ?.let { runCatching { charset(it) }.getOrNull() } ?: Charsets.UTF_8
                return code to String(bytes, charset)
            } finally {
                conn.disconnect()
            }
        }
        return 310 to ""
    }

    fun readPage(url: String): String {
        return try {
            val (code, body) = httpGet(url)
            if (code !in 200..299 || body.isBlank()) "WEBSITE CONTENT from $url: (could not read the page, HTTP $code)."
            else {
                val title = pageTitle(body)
                val text = htmlToText(body, MAX_PAGE_CHARS)
                "WEBSITE CONTENT from $url" + (if (title.isNotBlank()) " (\"$title\")" else "") + ":\n" +
                    text.ifBlank { "(no readable text found on the page)" }
            }
        } catch (e: Exception) {
            "WEBSITE CONTENT from $url: (could not read the page: ${e.message ?: e.javaClass.simpleName})."
        }
    }

    fun search(query: String): String {
        val q = searchQuery(query)
        if (q.isBlank()) return ""
        val enc = URLEncoder.encode(q, "UTF-8")
        fun get(url: String): String = runCatching { httpGet(url).let { if (it.first in 200..299) it.second else "" } }.getOrDefault("")
        val ddg = parseDdgHtml(get(DDG_HTML + enc))
        if (ddg.isNotEmpty()) return formatResults(q, ddg, "DuckDuckGo")
        val bing = parseBingHtml(get(BING + enc))
        if (bing.isNotEmpty()) return formatResults(q, bing, "Bing")
        val ia = parseInstantAnswer(get(DDG_IA + enc))
        if (ia.isNotEmpty()) return formatResults(q, ia, "DuckDuckGo Instant Answer")
        return "LIVE WEB SEARCH for \"$q\": no results could be retrieved right now. Say honestly that the live web lookup failed if the answer depends on it."
    }

    /**
     * Gather web context for one turn (blocking; call off the main thread).
     * Returns "" when Web Access is off or nothing web-related applies.
     */
    fun gatherContext(userText: String, webEnabled: Boolean, forceWeb: Boolean): Pair<String, Boolean> {
        if (!webEnabled) return "" to false
        val parts = mutableListOf<String>()
        val urls = extractUrls(userText)
        urls.forEach { parts.add(readPage(it)) }
        val doSearch = shouldSearch(userText, forceWeb) && (urls.isEmpty() || forceWeb || shouldSearch(userText.replace(URL_REGEX, " ")))
        if (doSearch) parts.add(search(userText))
        if (parts.isEmpty()) return "" to false
        val ctx = ("LIVE WEB ACCESS (retrieved just now from the internet; use it to answer accurately, mention sources naturally when helpful, and do not invent facts beyond it):\n" +
            parts.joinToString("\n\n")).take(MAX_CONTEXT_CHARS)
        return ctx to doSearch
    }
}
