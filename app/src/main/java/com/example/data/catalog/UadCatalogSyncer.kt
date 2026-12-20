package com.example.data.catalog

import com.example.data.local.UadCatalogEntryEntity
import com.example.data.script.AdbScriptGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

object UadCatalogSyncer {

    const val UPSTREAM_UAD_URL =
        "https://raw.githubusercontent.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/main/resources/assets/uad_lists.json"

    private const val MAX_RESPONSE_BYTES = 15 * 1024 * 1024 // 15 MB safety ceiling

    suspend fun fetchFromUpstream(): Result<List<UadCatalogEntryEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(UPSTREAM_UAD_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "PurgeOS/3.0 (https://github.com/Konstrukturmx)")
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("GitHub returned HTTP $code")
                }
                val raw = readCappedUtf8(connection.inputStream, MAX_RESPONSE_BYTES)
                val parsed = parseUadListsJson(raw, sourceTag = "UAD-ng Live")
                if (parsed.isEmpty()) {
                    throw IllegalStateException("Parsed zero valid package entries from upstream JSON.")
                }
                parsed
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun readCappedUtf8(input: java.io.InputStream, maxBytes: Int): String {
        return input.use { stream ->
            val buffer = ByteArray(8192)
            val output = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    throw IllegalStateException("Upstream response exceeded ${maxBytes / (1024 * 1024)} MB safety limit.")
                }
                output.write(buffer, 0, read)
            }
            output.toString(Charsets.UTF_8.name())
        }
    }

    fun parseUadListsJson(
        rawJson: String,
        sourceTag: String = "UAD-ng Imported"
    ): List<UadCatalogEntryEntity> {
        val entries = mutableListOf<UadCatalogEntryEntity>()
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) return emptyList()

        val root = try {
            JSONObject(trimmed)
        } catch (_: Exception) {
            return emptyList()
        }
        val keys = root.keys()
        while (keys.hasNext()) {
            val pkgName = AdbScriptGenerator.sanitizePackageName(keys.next())
            if (pkgName.isEmpty()) continue
            val obj = root.optJSONObject(pkgName) ?: continue

            val listCategory = obj.optString("list", "Misc").trim().ifBlank { "Misc" }
            val removalTier = obj.optString("removal", "Expert").trim().ifBlank { "Expert" }
            val description = obj.optString("description", "").trim()
            val deps = jsonArrayToCsv(obj.optJSONArray("dependencies"))
            val neededBy = jsonArrayToCsv(obj.optJSONArray("neededBy"))

            entries += UadCatalogEntryEntity(
                packageName = pkgName,
                listCategory = listCategory,
                removalTier = removalTier,
                description = description.ifBlank { "Community catalog entry ($listCategory)." },
                dependenciesCsv = deps,
                neededByCsv = neededBy,
                sourceTag = sourceTag
            )
        }
        return entries
    }

    private fun jsonArrayToCsv(array: JSONArray?): String {
        if (array == null || array.length() == 0) return ""
        val out = mutableListOf<String>()
        for (i in 0 until array.length()) {
            val value = array.optString(i).replace(",", " ").trim()
            if (value.isNotBlank()) out += value
        }
        return out.distinct().joinToString(",")
    }
}
