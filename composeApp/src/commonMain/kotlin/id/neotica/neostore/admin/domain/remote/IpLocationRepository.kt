package id.neotica.neostore.admin.domain.remote

import id.neotica.neostore.admin.domain.model.analytics.IpCountry

interface IpLocationRepository {
    suspend fun resolve(
        ips: List<String>,
        onProgress: (resolved: Int, total: Int) -> Unit = { _, _ -> }
    ): Result<Map<String, IpCountry>>

    fun clearCache()
}
