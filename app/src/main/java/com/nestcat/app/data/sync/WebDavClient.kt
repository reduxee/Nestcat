package com.nestcat.app.data.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.net.URLDecoder
import java.nio.charset.Charset
import java.util.concurrent.TimeUnit

/** PROPFIND 列出来的一个远端条目 */
data class DavResource(
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val etag: String?
)

/** 轻量 WebDAV 客户端:覆盖同步需要的 MKCOL / PROPFIND / GET / PUT / DELETE */
class WebDavClient(
    serverUrl: String,
    private val user: String,
    private val password: String
) {
    private val baseUrl = serverUrl.trim().let {
        if (!it.endsWith("/")) "$it/" else it
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun authHeader(): String =
        Credentials.basic(user, password, Charset.forName("ISO-8859-1"))

    private fun url(path: String): String =
        baseUrl + path.split("/").filter { it.isNotEmpty() }
            .joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8") }

    private fun newRequestBuilder(path: String, method: String): Request.Builder =
        Request.Builder()
            .url(url(path))
            .method(
                method,
                if (method == "PROPFIND") PROPFIND_BODY.toRequestBody("application/xml".toMediaType()) else null
            )
            .header("Authorization", authHeader())

    /** 逐级建目录(坚果云要求父目录先存在);405 = 已存在,视为成功 */
    suspend fun ensureDirs(vararg dirPaths: String): Boolean = withContext(Dispatchers.IO) {
        for (dir in dirPaths) {
            val resp = client.newCall(
                newRequestBuilder(dir, "MKCOL").build()
            ).execute()
            val code = resp.code
            resp.body?.close()
            if (code !in 200..299 && code != 405) {
                throw SyncException("建目录失败 $dir (HTTP $code)")
            }
        }
        true
    }

    /** 列目录(Depth 1),不含自身 */
    suspend fun list(path: String): List<DavResource> = withContext(Dispatchers.IO) {
        val request = newRequestBuilder(path, "PROPFIND")
            .header("Depth", "1")
            .build()
        val resp = client.newCall(request).execute()
        resp.use {
            when {
                it.code == 404 -> emptyList()
                it.code !in 200..299 -> throw SyncException("列目录失败 $path (HTTP ${it.code})")
                else -> parseMultistatus(it.body?.string() ?: "", excludeSelf = path)
            }
        }
    }

    suspend fun getText(path: String): String? = withContext(Dispatchers.IO) {
        val resp = client.newCall(newRequestBuilder(path, "GET").build()).execute()
        resp.use {
            when {
                it.code == 404 -> null
                it.code !in 200..299 -> throw SyncException("下载失败 $path (HTTP ${it.code})")
                else -> it.body?.string()
            }
        }
    }

    suspend fun getBytes(path: String): ByteArray? = withContext(Dispatchers.IO) {
        val resp = client.newCall(newRequestBuilder(path, "GET").build()).execute()
        resp.use {
            when {
                it.code == 404 -> null
                it.code !in 200..299 -> throw SyncException("下载失败 $path (HTTP ${it.code})")
                else -> it.body?.bytes()
            }
        }
    }

    suspend fun putText(path: String, content: String): Boolean =
        putBytes(path, content.toByteArray(Charsets.UTF_8))

    suspend fun putBytes(path: String, bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val request = newRequestBuilder(path, "PUT")
            .header("Content-Type", "application/octet-stream")
            .put(bytes.toRequestBody("application/octet-stream".toMediaType()))
            .build()
        val resp = client.newCall(request).execute()
        resp.use { resp2 ->
            val code = resp2.code
            if (code in 200..299) true
            else throw SyncException("上传失败 $path (HTTP $code)")
        }
    }

    suspend fun delete(path: String): Boolean = withContext(Dispatchers.IO) {
        val resp = client.newCall(newRequestBuilder(path, "DELETE").build()).execute()
        resp.use { it.code in 200..299 || it.code == 404 }
    }

    /** 测试连接:PROPFIND 根目录 */
    suspend fun testConnection(): Boolean = withContext(Dispatchers.IO) {
        val request = newRequestBuilder("", "PROPFIND")
            .header("Depth", "0")
            .build()
        val resp = client.newCall(request).execute()
        resp.use { it.code in 200..299 }
    }

    // ---------- 解析 PROPFIND 的 multistatus XML ----------

    private val PROPFIND_BODY =
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
            "<d:propfind xmlns:d=\"DAV:\"><d:prop>" +
            "<d:resourcetype/><d:getcontentlength/><d:getlastmodified/><d:getetag/>" +
            "</d:prop></d:propfind>"

    /** 把 href 归一化成服务器路径(去掉 scheme://host) */
    private fun hrefToPath(href: String): String {
        val decoded = URLDecoder.decode(href.substringBeforeLast("?"))
        return if (decoded.contains("://")) {
            decoded.substringAfter("://").substringAfter('/')
        } else {
            decoded.trimStart('/')
        }
    }

    private fun parseMultistatus(xml: String, excludeSelf: String): List<DavResource> {
        val selfNorm = excludeSelf.trimEnd('/').ifEmpty { "/" }
        val parser = XmlPullParserFactory.newInstance().newPullParser().apply {
            setInput(xml.reader())
        }
        val resources = mutableListOf<DavResource>()
        var inResponse = false
        var href: String? = null
        var etag: String? = null
        var lastModified: Long = 0
        var size: Long = 0
        var isDir = false
        var text = StringBuilder()

        fun flushResource() {
            val h = href ?: return
            val path = hrefToPath(h)
            // 跳过集合自身(Depth 1 会把自身也列出来)
            if (path.trimEnd('/') == selfNorm) return
            var name = path.trimEnd('/').substringAfterLast('/')
            if (name.isEmpty()) name = path.trimEnd('/')
            resources.add(DavResource(name, isDir, size, lastModified, etag))
        }

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val local = parser.name?.lowercase() ?: ""
                    when (local) {
                        "response" -> {
                            inResponse = true
                            href = null; etag = null; lastModified = 0; size = 0; isDir = false
                        }
                        "collection" -> isDir = true
                        "getetag", "getlastmodified", "getcontentlength", "href" -> text = StringBuilder()
                    }
                }

                XmlPullParser.TEXT -> text.append(parser.text)

                XmlPullParser.END_TAG -> {
                    val local = parser.name?.lowercase() ?: ""
                    when (local) {
                        "response" -> {
                            flushResource()
                            inResponse = false
                            href = null
                        }
                        "href" -> if (inResponse) href = text.toString().trim()
                        "getetag" -> if (inResponse) etag = text.toString().trim().removePrefix("W/\"").removeSuffix("\"")
                        "getcontentlength" -> if (inResponse) size = text.toString().trim().toLongOrNull() ?: 0
                        "getlastmodified" -> if (inResponse) {
                            lastModified = parseHttpDate(text.toString().trim())
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return resources
    }

    private fun parseHttpDate(value: String): Long = runCatching {
        val fmt = java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", java.util.Locale.US)
        fmt.parse(value)?.time ?: 0L
    }.getOrDefault(0L)
}

class SyncException(message: String) : Exception(message)
