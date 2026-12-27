package id.neotica.neostore.admin.ui.feature.contributions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.neotica.neostore.admin.domain.model.AppVersionResponse
import id.neotica.neostore.admin.domain.model.UpdateAppRequest
import id.neotica.neostore.admin.domain.model.contributor.PendingContribution
import id.neotica.neostore.admin.domain.model.response.AppDetailResponse
import id.neotica.neostore.admin.domain.remote.ContributorsRepository
import id.neotica.neostore.admin.domain.remote.FileRepository
import id.neotica.neostore.admin.platform.PlatformFile
import id.neotica.neostore.admin.platform.exportIconToDownloads
import id.neotica.neostore.admin.platform.platformFileFromBytes
import id.neotica.neostore.admin.utils.Constants.BASE_URL_BUCKET_PUBLIC
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ContributionDetailViewModel(
    private val repo: ContributorsRepository,
    private val fileRepo: FileRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ContributionDetailUiState())
    val uiState = _uiState.asStateFlow()

    private var contributionId: String = ""

    fun load(id: String) {
        contributionId = id
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = "") }
            repo.getContribution(id)
                .onSuccess { item ->
                    _uiState.update { it.copy(isLoading = false, contribution = item) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Failed to load: ${error.message}") }
                }
        }
    }

    fun reload() {
        val hadTarget = _uiState.value.targetApp != null
        load(contributionId)
        if (hadTarget) loadTargetApp()
    }

    fun loadTargetApp() {
        val packageName = _uiState.value.contribution?.packageName ?: return
        if (packageName.isBlank() || _uiState.value.isLoadingTarget) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTarget = true) }
            fileRepo.getAppDetail(packageName)
                .onSuccess { app ->
                    _uiState.update {
                        it.copy(isLoadingTarget = false, targetApp = app, targetAppMissing = false)
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(isLoadingTarget = false, targetApp = null, targetAppMissing = true)
                    }
                }
        }
    }

    fun addScreenshots(files: List<PlatformFile>) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingScreenshots = true, statusMessage = "Uploading screenshots...") }
            repo.addContributionScreenshots(contributionId, files)
                .onSuccess {
                    _uiState.update { it.copy(isUploadingScreenshots = false, statusMessage = "Screenshots added.") }
                    load(contributionId)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isUploadingScreenshots = false, statusMessage = "Failed: ${error.message}") }
                }
        }
    }

    fun removeScreenshot(index: Int) {
        viewModelScope.launch {
            repo.removeContributionScreenshot(contributionId, index)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Screenshot removed.") }
                    load(contributionId)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(statusMessage = "Failed: ${error.message}") }
                }
        }
    }

    fun approve() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = "Approving...") }
            repo.approveContribution(contributionId)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Approved and published.") }
                    load(contributionId)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Failed: ${error.message}") }
                }
        }
    }

    fun requestDecline() = _uiState.update { it.copy(showDeclineDialog = true) }
    fun cancelDecline() = _uiState.update { it.copy(showDeclineDialog = false, declineReason = "") }
    fun setDeclineReason(reason: String) = _uiState.update { it.copy(declineReason = reason) }

    fun confirmDecline() {
        val reason = _uiState.value.declineReason.ifBlank { null }
        viewModelScope.launch {
            _uiState.update { it.copy(showDeclineDialog = false, isLoading = true, statusMessage = "Declining...") }
            repo.declineContribution(contributionId, reason)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Declined.") }
                    load(contributionId)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Failed: ${error.message}") }
                }
        }
    }

    fun purge() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = "Purging...") }
            repo.purgeContribution(contributionId)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Purged.") }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, statusMessage = "Failed: ${error.message}") }
                }
        }
    }

    fun download() {
        val item = _uiState.value.contribution ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Downloading APK...") }
            repo.downloadContribution(item.id)
                .onSuccess { bytes ->
                    val name = "${item.packageName}-${item.versionName.ifBlank { "apk" }}.apk"
                    withContext(Dispatchers.IO) { exportIconToDownloads(bytes, name) }
                    _uiState.update { it.copy(statusMessage = "Saved $name to Downloads.") }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(statusMessage = "Download failed: ${error.message}") }
                }
        }
    }

    fun downloadAllScreenshots() {
        val item = _uiState.value.contribution ?: return
        if (item.screenshots.isEmpty() || _uiState.value.isDownloadingScreenshots) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingScreenshots = true,
                    statusMessage = "Downloading ${item.screenshots.size} screenshot(s)...",
                )
            }
            val result = try {
                withContext(Dispatchers.IO) {
                    item.screenshots.forEachIndexed { index, url ->
                        val bytes = fileRepo.fetchRemoteBytes(resolveBucketUrl(url)).getOrThrow()
                        exportIconToDownloads(bytes, "${item.packageName}-screenshot-${index + 1}.${extensionOf(url)}")
                    }
                }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isDownloadingScreenshots = false,
                        statusMessage = "Saved ${item.screenshots.size} screenshot(s) to Downloads.",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isDownloadingScreenshots = false, statusMessage = "Screenshot download failed: ${error.message}")
                }
            }
        }
    }

    fun migrateTitle() {
        val item = _uiState.value.contribution ?: return
        if (item.title.isBlank()) return noValue("title")
        migrateField("title") { c, t ->
            fileRepo.updateApp(c.packageName, baseRequest(t).copy(title = c.title)).getOrThrow()
            t.copy(title = c.title)
        }
    }

    fun migrateDescription() {
        val item = _uiState.value.contribution ?: return
        if (item.description.isBlank()) return noValue("description")
        migrateField("description") { c, t ->
            fileRepo.updateApp(c.packageName, baseRequest(t).copy(description = c.description)).getOrThrow()
            t.copy(description = c.description)
        }
    }

    fun migrateDeveloper() {
        val item = _uiState.value.contribution ?: return
        if (item.developer.isBlank()) return noValue("developer")
        migrateField("developer") { c, t ->
            fileRepo.updateApp(c.packageName, baseRequest(t).copy(developer = c.developer)).getOrThrow()
            t.copy(developer = c.developer)
        }
    }

    fun migrateCategory() {
        val item = _uiState.value.contribution ?: return
        if (item.category.isBlank()) return noValue("category")
        migrateField("category") { c, t ->
            fileRepo.updateApp(c.packageName, baseRequest(t).copy(category = c.category)).getOrThrow()
            t.copy(category = c.category)
        }
    }

    fun migrateCategories() {
        val item = _uiState.value.contribution ?: return
        if (item.categories.isEmpty()) return noValue("categories")
        migrateField("categories") { c, t ->
            fileRepo.updateApp(c.packageName, baseRequest(t).copy(categories = c.categories)).getOrThrow()
            t.copy(categories = c.categories)
        }
    }

    fun migrateIcon() {
        val item = _uiState.value.contribution ?: return
        if (item.iconUrl.isBlank()) return noValue("icon")
        migrateField("icon") { c, t ->
            val bytes = fileRepo.fetchRemoteBytes(resolveBucketUrl(c.iconUrl)).getOrThrow()
            fileRepo.uploadIcon(platformFileFromBytes("icon.png", bytes), c.packageName).getOrThrow()
            val iconPath = "/neostore/${c.packageName}/icon.jpg"
            fileRepo.updateApp(c.packageName, baseRequest(t).copy(iconUrl = iconPath)).getOrThrow()
            t.copy(iconUrl = iconPath)
        }
    }

    fun migrateScreenshots() {
        val item = _uiState.value.contribution ?: return
        if (item.screenshots.isEmpty()) return noValue("screenshots")
        migrateField("screenshots") { c, t ->
            val updated = fileRepo.uploadScreenshots(c.packageName, buildScreenshotFiles(c)).getOrThrow()
            t.copy(screenshots = updated)
        }
    }

    fun migrateChangelog() {
        val item = _uiState.value.contribution ?: return
        if (item.changelog.isBlank()) return noValue("changelog")
        migrateField("changelog") { c, t ->
            val version = matchingVersion(c, t) ?: throw Exception("No matching version in the target app.")
            val updated = fileRepo.updateVersionChangelog(c.packageName, version.id, c.changelog).getOrThrow()
            t.copy(versions = t.versions.map { if (it.id == updated.id) updated else it })
        }
    }

    fun migrateAll() {
        val item = _uiState.value.contribution ?: return
        val target = _uiState.value.targetApp ?: return
        if (_uiState.value.isMigrating) return

        viewModelScope.launch {
            _uiState.update { it.copy(isMigrating = true, migratingField = "all", statusMessage = "Migrating all fields...") }
            val updated: AppDetailResponse? = try {
                withContext(Dispatchers.IO) {
                    var iconUrl = target.iconUrl ?: ""
                    if (item.iconUrl.isNotBlank()) {
                        val bytes = fileRepo.fetchRemoteBytes(resolveBucketUrl(item.iconUrl)).getOrThrow()
                        fileRepo.uploadIcon(platformFileFromBytes("icon.png", bytes), item.packageName).getOrThrow()
                        iconUrl = "/neostore/${item.packageName}/icon.jpg"
                    }

                    val title = item.title.ifBlank { target.title }
                    val description = item.description.ifBlank { target.description ?: "" }
                    val category = item.category.ifBlank { target.category }
                    val categories = item.categories.ifEmpty { target.categories }
                    val developer = item.developer.ifBlank { target.developer }

                    val merged = UpdateAppRequest(
                        title = title,
                        description = description,
                        category = category,
                        categories = categories,
                        iconUrl = iconUrl,
                        developer = developer,
                        githubRepo = target.githubRepo,
                    )
                    fileRepo.updateApp(item.packageName, merged).getOrThrow()

                    var updatedTarget = target.copy(
                        title = title,
                        description = description,
                        category = category,
                        categories = categories,
                        developer = developer,
                        iconUrl = iconUrl.ifBlank { target.iconUrl },
                    )

                    if (item.screenshots.isNotEmpty()) {
                        val screenshots = fileRepo.uploadScreenshots(item.packageName, buildScreenshotFiles(item)).getOrThrow()
                        updatedTarget = updatedTarget.copy(screenshots = screenshots)
                    }

                    if (item.changelog.isNotBlank()) {
                        val version = matchingVersion(item, target)
                        if (version != null) {
                            val updatedVersion = fileRepo.updateVersionChangelog(item.packageName, version.id, item.changelog).getOrThrow()
                            updatedTarget = updatedTarget.copy(
                                versions = updatedTarget.versions.map { if (it.id == updatedVersion.id) updatedVersion else it }
                            )
                        }
                    }
                    updatedTarget
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMigrating = false, migratingField = null, statusMessage = "Failed migrating all: ${e.message}")
                }
                null
            }

            if (updated != null) {
                _uiState.update {
                    it.copy(
                        targetApp = updated,
                        isMigrating = false,
                        migratingField = null,
                        statusMessage = "Migrated all available fields.",
                    )
                }
            }
        }
    }

    private fun migrateField(
        field: String,
        action: suspend (PendingContribution, AppDetailResponse) -> AppDetailResponse,
    ) {
        val item = _uiState.value.contribution ?: return
        val target = _uiState.value.targetApp ?: return
        if (_uiState.value.isMigrating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMigrating = true, migratingField = field, statusMessage = "Migrating $field...") }
            val updated: AppDetailResponse? = try {
                withContext(Dispatchers.IO) { action(item, target) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isMigrating = false, migratingField = null, statusMessage = "Failed migrating $field: ${e.message}")
                }
                null
            }
            if (updated != null) {
                _uiState.update {
                    it.copy(
                        targetApp = updated,
                        isMigrating = false,
                        migratingField = null,
                        statusMessage = "Migrated $field.",
                    )
                }
            }
        }
    }

    private fun noValue(field: String) {
        _uiState.update { it.copy(statusMessage = "Nothing to migrate for $field.") }
    }

    private fun baseRequest(target: AppDetailResponse): UpdateAppRequest = UpdateAppRequest(
        title = target.title,
        description = target.description ?: "",
        category = target.category,
        categories = target.categories,
        iconUrl = target.iconUrl ?: "",
        developer = target.developer,
        githubRepo = target.githubRepo,
    )

    private suspend fun buildScreenshotFiles(item: PendingContribution): List<PlatformFile> =
        item.screenshots.mapIndexed { index, url ->
            val bytes = fileRepo.fetchRemoteBytes(resolveBucketUrl(url)).getOrThrow()
            platformFileFromBytes("screenshot-$index.${extensionOf(url)}", bytes)
        }

    private fun matchingVersion(item: PendingContribution, target: AppDetailResponse): AppVersionResponse? =
        target.versions.firstOrNull { it.versionCode == item.versionCode }
            ?: target.versions.firstOrNull { it.versionName == item.versionName }

    private fun extensionOf(url: String): String =
        url.substringAfterLast('.', "png").substringBefore('?')
            .takeIf { it.isNotBlank() && it.length <= 4 } ?: "png"

    private fun resolveBucketUrl(url: String): String =
        if (url.startsWith("http")) url else BASE_URL_BUCKET_PUBLIC + url
}
