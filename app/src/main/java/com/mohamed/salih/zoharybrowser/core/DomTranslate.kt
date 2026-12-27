package com.mohamed.salih.zoharybrowser.core

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Translates a page in place: JavaScript collects the text nodes, the app sends them to Google's
 * public translate endpoint (no key, no CORS involved because the request comes from the app),
 * then JavaScript writes the result back into the same nodes. Layout and direction never change.
 *
 * Only the page's own text is sent, and nothing else.
 */
object DomTranslate {

    /** Desktop Chrome UA: Google's translate endpoints reject empty or odd user agents. */
    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"

    /** Free, key-less fallback. Short texts only; the free quota is small. */
    private const val MYMEMORY = "https://api.mymemory.translated.net/get"

    private var altChars = 0
    private const val ALT_LIMIT = 4500

    private fun endpoints(target: String) = listOf(
        "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$target&dt=t&q=",
        "https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=auto&tl=$target&q=",
        "http://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$target&dt=t&q="
    )

    /** Walks the page and returns a JSON array of text-node strings. */
    const val COLLECT = "(function(){try{" +
        "var skip={SCRIPT:1,STYLE:1,CODE:1,PRE:1,NOSCRIPT:1,TEXTAREA:1,CANVAS:1,SVG:1};" +
        "var nodes=[];var w=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT,null);" +
        "var n;while((n=w.nextNode())){" +
        "var p=n.parentNode;if(!p)continue;if(skip[p.nodeName])continue;" +
        "var t=n.nodeValue;if(!t)continue;if(!t.trim())continue;if(t.trim().length<2)continue;" +
        "nodes.push(n);if(nodes.length>=500)break;}" +
        "window.__zoharyNodes=nodes;var out=[];" +
        "for(var i=0;i<nodes.length;i++){out.push(nodes[i].nodeValue);}" +
        "return JSON.stringify(out);}catch(e){return 'ERR';}})()"

    fun parseCollected(raw: String?): List<String> {
        if (raw.isNullOrBlank() || raw == "ERR") return emptyList()
        return runCatching {
            val inner = JSONTokener(raw).nextValue()
            val array = when (inner) {
                is String -> JSONArray(inner)
                is JSONArray -> inner
                else -> JSONArray()
            }
            (0 until array.length()).map { array.optString(it) }
        }.getOrDefault(emptyList())
    }

    fun apply(texts: List<String>): String {
        val array = JSONArray()
        texts.forEach { array.put(it) }
        return "(function(list){var n=window.__zoharyNodes||[];" +
            "for(var i=0;i<list.length&&i<n.length;i++){if(list[i])n[i].nodeValue=list[i];}" +
            "return 'ok';})(" + array.toString() + ")"
    }

    class Result(
        val texts: List<String>,
        val error: String?,
        val nothingToDo: Boolean = false,
        val log: String = "",
        val alternative: Boolean = false
    )

    fun translateAll(list: List<String>, target: String = "ar"): Result {
        val out = list.toMutableList()
        val need = list.indices.filter { i ->
            val t = list[i]
            t.length in 2..400 && t.any { it in 'A'..'Z' || it in 'a'..'z' }
        }
        if (need.isEmpty()) {
            // nothing Latin to translate: an Arabic page stays exactly as it is
            return Result(out, null, nothingToDo = true, log = "مفيش نص لاتيني في الصفحة")
        }

        val log = StringBuilder()
        var usedAlternative = false
        var i = 0
        while (i < need.size) {
            val chunk = mutableListOf<Int>()
            var chars = 0
            while (i < need.size && chunk.size < 30 && chars < 1200) {
                chunk.add(need[i])
                chars += list[need[i]].length + 1
                i++
            }
            val joined = chunk.joinToString("\n") { list[it] }
            val answer = request(joined, log, target)
            if (answer != null) {
                val lines = answer.split("\n")
                if (lines.size == chunk.size) {
                    chunk.forEachIndexed { k, idx -> if (lines[k].isNotBlank()) out[idx] = lines[k] }
                } else {
                    for (idx in chunk) {
                        val one = requestOne(list[idx], log, target) ?: return Result(
                            out, lastError, log = log.toString().trim(), alternative = usedAlternative
                        )
                        if (one.second) usedAlternative = true
                        if (one.first.isNotBlank()) out[idx] = one.first
                    }
                }
            } else {
                // the batch endpoint is refusing: go one text at a time, Google first then the fallback
                for (idx in chunk) {
                    val one = requestOne(list[idx], log, target) ?: return Result(
                        out, lastError, log = log.toString().trim(), alternative = usedAlternative
                    )
                    if (one.second) usedAlternative = true
                    if (one.first.isNotBlank()) out[idx] = one.first
                }
            }
        }
        return Result(out, null, log = log.toString().trim(), alternative = usedAlternative)
    }

    @Volatile
    private var lastError: String = "مفيش اتصال"

    /** One text: Google first, then the free fallback. Second value is true when the fallback ran. */
    private fun requestOne(text: String, log: StringBuilder, target: String = "ar"): Pair<String, Boolean>? {
        request(text, log, target)?.let { return it to false }
        val alt = myMemory(text, target)
        if (alt != null) {
            log.append("M:ok ")
            return alt to true
        }
        log.append("M:").append(lastError).append(' ')
        return null
    }

    private fun myMemory(text: String, target: String = "ar"): String? {
        if (text.length > 500) {
            lastError = "النص أطول من حد المصدر البديل (٥٠٠ حرف)"
            return null
        }
        if (altChars + text.length > ALT_LIMIT) {
            lastError = "الحد اليومي للمصدر البديل خلص — جرّب بكرة أو صفحة أقصر"
            return null
        }
        return try {
            // the source used to be pinned to English here, so the fallback could never read an
            // Arabic page: the source is now whatever the text actually is
            val from = if (text.any { it in '\u0600'..'\u06FF' }) "ar" else "en"
            val url = URL(MYMEMORY + "?q=" + URLEncoder.encode(text, "UTF-8") + "&langpair=" + from + "%7C" + target)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", UA)
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code != 200) {
                conn.disconnect()
                lastError = "البديل رفض (كود " + code + ")"
                null
            } else {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val obj = JSONObject(body)
                val status = obj.optInt("responseStatus", 200)
                val data = obj.optJSONObject("responseData")
                val translated = data?.optString("translatedText").orEmpty()
                if (status != 200 || translated.isBlank() || translated.contains("MYMEMORY WARNING")) {
                    lastError = "البديل رفض (كود " + status + ")"
                    null
                } else {
                    altChars += text.length
                    translated
                }
            }
        } catch (e: Exception) {
            lastError = e.javaClass.simpleName
            null
        }
    }

    private fun request(text: String, log: StringBuilder, target: String = "ar"): String? {
        val q = URLEncoder.encode(text, "UTF-8")
        var sawCode: String? = null
        log.append("tl=").append(target).append(' ')
        for ((index, base) in endpoints(target).withIndex()) {
            repeat(2) { attempt ->
                val name = when (index) {
                    0 -> "A"
                    1 -> "B"
                    else -> "C"
                }
                val outcome = fetch(base + q)
                if (outcome.text != null) {
                    log.append(name).append(":ok ")
                    return outcome.text
                }
                val posted = fetchPost(base, text)
                if (posted.text != null) {
                    log.append(name).append("p:ok ")
                    return posted.text
                }
                log.append(name).append(':').append(outcome.reason).append('/').append(posted.reason).append(' ')
                sawCode = posted.reason
                if (attempt == 0) Thread.sleep(300)
            }
        }
        lastError = when {
            sawCode == null -> "مفيش اتصال"
            sawCode == "no-connection" -> "مفيش اتصال بالإنترنت"
            sawCode.startsWith("HTTP 429") -> "الخدمة رفضت الطلب (كود 429 — محاولات كتير)"
            sawCode.startsWith("HTTP") -> "الخدمة رفضت (كود " + sawCode.removePrefix("HTTP ").trim() + ")"
            else -> "فشل الطلب (" + sawCode + ")"
        }
        return null
    }

    private class Outcome(val text: String?, val reason: String)

    /**
     * The same request as a form POST. Google throttles the GET form long before the POST form,
     * and a POST has no URL length limit, so this is tried before giving up on a text.
     */
    private fun fetchPost(base: String, text: String): Outcome = try {
        val conn = (URL(base).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = "POST"
            doOutput = true
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "*/*")
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8")
            setRequestProperty("Accept-Language", "ar,en;q=0.8")
        }
        val body = ("q=" + URLEncoder.encode(text, "UTF-8")).toByteArray(Charsets.UTF_8)
        conn.setFixedLengthStreamingMode(body.size)
        conn.outputStream.use { it.write(body) }
        val code = conn.responseCode
        if (code != 200) {
            runCatching { conn.errorStream?.close() }
            conn.disconnect()
            Outcome(null, "HTTP $code")
        } else {
            val text2 = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val parsed = parseBody(text2)
            if (parsed.isNullOrBlank()) Outcome(null, "empty") else Outcome(parsed, "ok")
        }
    } catch (e: java.net.UnknownHostException) {
        Outcome(null, "no-connection")
    } catch (e: java.net.SocketTimeoutException) {
        Outcome(null, "timeout")
    } catch (e: Exception) {
        Outcome(null, e.javaClass.simpleName)
    }

    private fun fetch(url: String): Outcome = try {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "*/*")
            setRequestProperty("Accept-Language", "ar,en;q=0.8")
            // no Referer on purpose: the endpoint rejects a foreign origin
        }
        val code = conn.responseCode
        if (code != 200) {
            runCatching { conn.errorStream?.close() }
            conn.disconnect()
            Outcome(null, "HTTP $code")
        } else {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val text = parseBody(body)
            if (text.isNullOrBlank()) Outcome(null, "empty") else Outcome(text, "ok")
        }
    } catch (e: java.net.UnknownHostException) {
        Outcome(null, "no-connection")
    } catch (e: java.net.SocketTimeoutException) {
        Outcome(null, "timeout")
    } catch (e: Exception) {
        Outcome(null, e.javaClass.simpleName)
    }

    /** Handles both response shapes: translate_a/single segments, and dict-chrome-ex rows. */
    class Plain(val text: String, val error: String?, val alternative: Boolean)

    /** Translates a block of typed or photographed text; long text is split on line boundaries. */
    fun translatePlain(input: String, target: String): Plain {
        val log = StringBuilder()
        val out = StringBuilder()
        var alternative = false
        val lines = input.split("\n")
        var buf = StringBuilder()
        fun flush(): Boolean {
            if (buf.isEmpty()) return true
            val chunk = buf.toString()
            buf = StringBuilder()
            val one = requestOne(chunk, log, target)
            if (one == null) return false
            if (one.second) alternative = true
            out.append(one.first)
            return true
        }
        for (line in lines) {
            if (buf.length + line.length > 450) {
                if (!flush()) return Plain("", lastError, alternative)
            }
            if (buf.isNotEmpty()) buf.append("\n")
            buf.append(line)
        }
        if (!flush()) return Plain("", lastError, alternative)
        return Plain(out.toString(), null, alternative)
    }

    private fun parseBody(body: String): String? = runCatching {
        val root = JSONTokener(body).nextValue()
        if (root is JSONArray) {
            val first = root.optJSONArray(0) ?: return null
            val firstFirst = first.opt(0)
            if (firstFirst is String) {
                // dict-chrome-ex: [[ "translated text with \n" , "en" ]]
                return first.optString(0)
            }
            val sb = StringBuilder()
            for (s in 0 until first.length()) {
                val seg = first.optJSONArray(s) ?: continue
                if (seg.length() > 0) sb.append(seg.optString(0))
            }
            sb.toString()
        } else {
            null
        }
    }.getOrNull()
}
