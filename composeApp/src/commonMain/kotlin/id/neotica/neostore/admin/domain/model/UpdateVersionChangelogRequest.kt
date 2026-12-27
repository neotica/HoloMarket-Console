package id.neotica.neostore.admin.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class UpdateVersionChangelogRequest(
    val changelog: String
)
