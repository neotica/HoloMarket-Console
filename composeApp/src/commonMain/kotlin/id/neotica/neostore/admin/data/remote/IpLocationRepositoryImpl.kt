package id.neotica.neostore.admin.data.remote

import id.neotica.neostore.admin.data.ktorClient
import id.neotica.neostore.admin.domain.analytics.isLocalOrPrivateIp
import id.neotica.neostore.admin.domain.analytics.isValidIp
import id.neotica.neostore.admin.domain.model.analytics.IpCountry
import id.neotica.neostore.admin.domain.remote.IpLocationRepository
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal data class GeoJsCountryEntry(
    val ip: String?,
    val code: String,
    val name: String
)

private val geoJsJson = Json { ignoreUnknownKeys = true; isLenient = true }

internal fun parseGeoJsCountries(body: String): List<GeoJsCountryEntry> {
    val objects: List<JsonObject> = when (val element = geoJsJson.parseToJsonElement(body)) {
        is JsonArray -> element.mapNotNull { it as? JsonObject }
        is JsonObject -> listOf(element)
        else -> emptyList()
    }
    return objects.mapNotNull { obj ->
        val code = obj.stringOrNull("country").orEmpty()
        if (code.length != 2 || !code.all { it.isLetter() }) return@mapNotNull null
        val name = obj.stringOrNull("name") ?: code.uppercase()
        GeoJsCountryEntry(
            ip = obj.stringOrNull("ip")?.lowercase(),
            code = code.uppercase(),
            name = name
        )
    }
}

private fun JsonObject.stringOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

class IpLocationRepositoryImpl : IpLocationRepository {

    private val cache = mutableMapOf<String, IpCountry?>()

    override suspend fun resolve(
        ips: List<String>,
        onProgress: (resolved: Int, total: Int) -> Unit
    ): Result<Map<String, IpCountry>> = try {
        val targets = ips.map { it.trim().lowercase() }
            .filter { it.isNotEmpty() && isValidIp(it) && !isLocalOrPrivateIp(it) }
            .distinct()

        val pending = targets.filter { !cache.containsKey(it) }
        var resolvedCount = targets.size - pending.size
        onProgress(resolvedCount, targets.size)

        var attemptedChunks = 0
        var failedChunks = 0
        var lastError: Throwable? = null

        for (chunk in pending.chunked(CHUNK_SIZE)) {
            attemptedChunks++
            try {
                val found = fetchChunk(chunk)
                chunk.forEach { ip -> cache[ip] = found[ip] }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failedChunks++
                lastError = e
            }
            resolvedCount += chunk.size
            onProgress(resolvedCount, targets.size)
        }

        if (attemptedChunks > 0 && failedChunks == attemptedChunks) {
            Result.failure(lastError ?: Exception("Failed to resolve IP locations."))
        } else {
            val result = targets.mapNotNull { ip -> cache[ip]?.let { ip to it } }.toMap()
            Result.success(result)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun clearCache() {
        cache.clear()
    }

    private suspend fun fetchChunk(ips: List<String>): Map<String, IpCountry> {
        val url = "$GEOJS_URL?ip=${ips.joinToString(",")}"
        val response = ktorClient.get(url) {
            header(HttpHeaders.UserAgent, USER_AGENT)
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw Exception("GeoJS returned HTTP ${response.status.value}")
        }
        val entries = parseGeoJsCountries(body)
        val found = mutableMapOf<String, IpCountry>()
        entries.forEach { entry ->
            val ip = entry.ip ?: ips.singleOrNull()
            if (ip != null) {
                found[ip] = IpCountry(entry.code, entry.name)
            }
        }
        return found
    }

    private companion object {
        const val GEOJS_URL = "https://get.geojs.io/v1/ip/country.json"
        const val CHUNK_SIZE = 50
        const val USER_AGENT = "HoloMarketConsole/2.5.2"
    }
}
