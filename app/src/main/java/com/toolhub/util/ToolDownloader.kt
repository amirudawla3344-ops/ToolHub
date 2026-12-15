package com.toolhub.util

import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

object ToolDownloader {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun downloadRepo(owner: String, repo: String, destDir: File): String = withContext(Dispatchers.IO) {
        val url = "https://api.github.com/repos/$owner/$repo/zipball"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ToolHub-Android")
            .header("Accept", "application/vnd.github+json")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                return@withContext "Download failed (HTTP ${response.code})"
            }
            val body = response.body
                ?: return@withContext "Download failed: empty body"
            if (destDir.exists()) destDir.deleteRecursively()
            destDir.mkdirs()
            val canonicalDest = destDir.canonicalPath
            var files = 0
            ZipInputStream(body.byteStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    val slash = name.indexOf('/')
                    val rel = if (slash >= 0) name.substring(slash + 1) else ""
                    if (rel.isNotBlank()) {
                        val outFile = File(destDir, rel)
                        val canonicalOut = outFile.canonicalPath
                        if (canonicalOut == canonicalDest || canonicalOut.startsWith(canonicalDest + File.separator)) {
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                                files++
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            "Downloaded $owner/$repo ($files files)"
        }
    }
}
