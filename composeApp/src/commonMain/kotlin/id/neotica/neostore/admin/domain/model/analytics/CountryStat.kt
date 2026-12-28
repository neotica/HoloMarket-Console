package id.neotica.neostore.admin.domain.model.analytics

data class IpCountry(
    val code: String,
    val name: String
)

data class CountryStat(
    val code: String,
    val name: String,
    val eventCount: Int,
    val uniqueUsers: Int,
    val uniqueIps: Int,
    val share: Float
)
