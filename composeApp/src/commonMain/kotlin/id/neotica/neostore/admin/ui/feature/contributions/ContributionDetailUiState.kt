package id.neotica.neostore.admin.ui.feature.contributions

import id.neotica.neostore.admin.domain.model.contributor.PendingContribution
import id.neotica.neostore.admin.domain.model.response.AppDetailResponse

data class ContributionDetailUiState(
    val isLoading: Boolean = false,
    val contribution: PendingContribution? = null,
    val targetApp: AppDetailResponse? = null,
    val targetAppMissing: Boolean = false,
    val isLoadingTarget: Boolean = false,
    val isMigrating: Boolean = false,
    val migratingField: String? = null,
    val isUploadingScreenshots: Boolean = false,
    val isDownloadingScreenshots: Boolean = false,
    val showDeclineDialog: Boolean = false,
    val declineReason: String = "",
    val statusMessage: String = ""
)
