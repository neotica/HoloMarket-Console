package id.neotica.neostore.admin.ui.feature.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.neotica.neostore.admin.domain.analytics.CountryStatsAggregator
import id.neotica.neostore.admin.domain.analytics.extractPrimaryIp
import id.neotica.neostore.admin.domain.analytics.isLocalOrPrivateIp
import id.neotica.neostore.admin.domain.model.analytics.AnalyticsEvent
import id.neotica.neostore.admin.domain.model.analytics.IpCountry
import id.neotica.neostore.admin.domain.remote.AnalyticsRepository
import id.neotica.neostore.admin.domain.remote.IpLocationRepository
import id.neotica.neostore.admin.utils.Constants.BASE_URL
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class AnalyticsViewModel(
    private val analyticsRepository: AnalyticsRepository,
    private val ipLocationRepository: IpLocationRepository,
    private val httpClient: HttpClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    private var locationsJob: Job? = null

    init {
        verifyAndLoad()
    }

    fun refresh() {
        verifyAndLoad()
    }

    fun selectDate(date: String) {
        _uiState.update { it.copy(selectedDate = date) }
        fetchEventsForDate(date, page = 1)
    }

    fun backToDashboard() {
        _uiState.update {
            it.copy(selectedDate = null, events = emptyList(), isLoadingEvents = false, errorEvents = null, selectedEvent = null)
        }
    }

    fun selectEvent(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEventDetail = true, eventDetailError = null) }
            val result = analyticsRepository.getEventById(id)
            result.onSuccess { event ->
                _uiState.update { it.copy(isLoadingEventDetail = false, selectedEvent = event) }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoadingEventDetail = false, eventDetailError = error.message ?: "Failed to load event.") }
            }
        }
    }

    fun clearEventDetail() {
        _uiState.update { it.copy(selectedEvent = null, isLoadingEventDetail = false, eventDetailError = null) }
    }

    fun openLocations() {
        _uiState.update {
            it.copy(
                isShowingLocations = true,
                selectedDate = null,
                events = emptyList(),
                isLoadingEvents = false,
                errorEvents = null,
                selectedEvent = null,
                isLoadingEventDetail = false,
                eventDetailError = null,
                locationsPreset = LocationsRangePreset.ALL_TIME,
                locationsFrom = null,
                locationsTo = null,
                locationsCustomFrom = "",
                locationsCustomTo = "",
                locationsCustomError = null
            )
        }
        loadLocations(from = null, to = null)
    }

    fun closeLocations() {
        locationsJob?.cancel()
        locationsJob = null
        _uiState.update {
            it.copy(
                isShowingLocations = false,
                isLoadingLocations = false,
                locationsError = null,
                locationsEventsLoaded = 0,
                locationsEventsTotal = 0,
                locationsIpsResolved = 0,
                locationsIpsTotal = 0,
                locationsTotalEvents = 0,
                locationsUnknownEvents = 0,
                locationsLocalEvents = 0,
                locationsUniqueUsers = 0,
                locationsUniqueIps = 0,
                countryStats = emptyList(),
                locationsPreset = LocationsRangePreset.ALL_TIME,
                locationsFrom = null,
                locationsTo = null,
                locationsCustomFrom = "",
                locationsCustomTo = "",
                locationsCustomError = null
            )
        }
    }

    fun retryLocations() {
        if (_uiState.value.isShowingLocations) {
            loadLocations(from = _uiState.value.locationsFrom, to = _uiState.value.locationsTo)
        }
    }

    fun setLocationsPreset(preset: LocationsRangePreset) {
        if (preset == LocationsRangePreset.CUSTOM) {
            _uiState.update { it.copy(locationsPreset = preset, locationsCustomError = null) }
            return
        }
        val (from, to) = preset.resolve(LocalDate.now())
        _uiState.update {
            it.copy(
                locationsPreset = preset,
                locationsFrom = from,
                locationsTo = to,
                locationsCustomFrom = from.orEmpty(),
                locationsCustomTo = to.orEmpty(),
                locationsCustomError = null
            )
        }
        loadLocations(from = from, to = to)
    }

    fun setLocationsCustomFrom(value: String) {
        _uiState.update {
            it.copy(
                locationsPreset = LocationsRangePreset.CUSTOM,
                locationsCustomFrom = value,
                locationsCustomError = null
            )
        }
    }

    fun setLocationsCustomTo(value: String) {
        _uiState.update {
            it.copy(
                locationsPreset = LocationsRangePreset.CUSTOM,
                locationsCustomTo = value,
                locationsCustomError = null
            )
        }
    }

    fun applyLocationsCustomRange() {
        val state = _uiState.value
        val parsed = parseCustomLocationsRange(state.locationsCustomFrom, state.locationsCustomTo)
        if (parsed.isFailure) {
            _uiState.update {
                it.copy(
                    locationsCustomError = parsed.exceptionOrNull()?.message ?: "Invalid date range."
                )
            }
            return
        }
        val (from, to) = parsed.getOrThrow()
        _uiState.update {
            it.copy(
                locationsPreset = LocationsRangePreset.CUSTOM,
                locationsFrom = from,
                locationsTo = to,
                locationsCustomFrom = from.orEmpty(),
                locationsCustomTo = to.orEmpty(),
                locationsCustomError = null
            )
        }
        loadLocations(from = from, to = to)
    }

    private fun loadLocations(from: String?, to: String?) {
        locationsJob?.cancel()
        locationsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingLocations = true,
                    locationsError = null,
                    locationsEventsLoaded = 0,
                    locationsEventsTotal = 0,
                    locationsIpsResolved = 0,
                    locationsIpsTotal = 0,
                    locationsTotalEvents = 0,
                    locationsUnknownEvents = 0,
                    locationsLocalEvents = 0,
                    locationsUniqueUsers = 0,
                    locationsUniqueIps = 0,
                    countryStats = emptyList()
                )
            }

            val allEvents = mutableListOf<AnalyticsEvent>()
            var page = 1
            var totalPages = 1
            while (page <= totalPages) {
                val result = analyticsRepository.getEvents(
                    from = from,
                    to = to,
                    page = page,
                    limit = EVENTS_PAGE_LIMIT
                )
                if (result.isFailure) {
                    if (!isActive) return@launch
                    val error = result.exceptionOrNull()
                    _uiState.update {
                        it.copy(
                            isLoadingLocations = false,
                            locationsError = error?.message ?: "Failed to load events."
                        )
                    }
                    return@launch
                }
                val response = result.getOrThrow()
                allEvents += response.data
                totalPages = response.total_pages
                _uiState.update {
                    it.copy(
                        locationsEventsLoaded = allEvents.size,
                        locationsEventsTotal = response.total_items
                    )
                }
                if (response.data.isEmpty()) break
                page += 1
            }

            val targetIps = allEvents
                .mapNotNull { event -> extractPrimaryIp(event.ipAddress) }
                .distinct()
            val publicIps = targetIps.filter { !isLocalOrPrivateIp(it) }
            val uniqueUsers = allEvents
                .mapNotNull { event -> event.userId?.trim()?.takeIf { it.isNotEmpty() } }
                .distinct()
                .size

            _uiState.update {
                it.copy(
                    locationsTotalEvents = allEvents.size,
                    locationsUniqueUsers = uniqueUsers,
                    locationsUniqueIps = targetIps.size,
                    locationsIpsTotal = publicIps.size,
                    locationsIpsResolved = 0
                )
            }

            val resolvedResult = if (publicIps.isEmpty()) {
                Result.success(emptyMap<String, IpCountry>())
            } else {
                ipLocationRepository.resolve(publicIps) { resolved, total ->
                    _uiState.update { state ->
                        state.copy(locationsIpsResolved = resolved, locationsIpsTotal = total)
                    }
                }
            }
            if (resolvedResult.isFailure) {
                val error = resolvedResult.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        isLoadingLocations = false,
                        locationsError = error?.message ?: "Failed to resolve IP locations."
                    )
                }
                return@launch
            }

            val resolvedIps = resolvedResult.getOrDefault(emptyMap())
            val stats = withContext(Dispatchers.Default) {
                CountryStatsAggregator.build(allEvents, resolvedIps)
            }
            val unknownEvents = stats.firstOrNull { it.code == CountryStatsAggregator.UNKNOWN_CODE }?.eventCount ?: 0
            val localEvents = stats.firstOrNull { it.code == CountryStatsAggregator.LOCAL_CODE }?.eventCount ?: 0

            _uiState.update {
                it.copy(
                    isLoadingLocations = false,
                    locationsError = null,
                    countryStats = stats,
                    locationsTotalEvents = allEvents.size,
                    locationsUnknownEvents = unknownEvents,
                    locationsLocalEvents = localEvents,
                    locationsUniqueUsers = uniqueUsers,
                    locationsUniqueIps = targetIps.size
                )
            }
        }
    }

    fun loadNextPage() {
        val s = _uiState.value
        val date = s.selectedDate ?: return
        if (s.isLoadingEvents || s.eventsPage >= s.eventsTotalPages) return
        fetchEventsForDate(date, page = s.eventsPage + 1, append = true)
    }

    private fun fetchEventsForDate(date: String, page: Int, append: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEvents = true, errorEvents = null) }

            val result = analyticsRepository.getEvents(
                from = date, to = date, page = page, limit = 20
            )

            result.onSuccess { response ->
                _uiState.update {
                    it.copy(
                        isLoadingEvents = false,
                        events = if (append) it.events + response.data else response.data,
                        eventsPage = response.page,
                        eventsTotalPages = response.total_pages
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isLoadingEvents = false, errorEvents = error.message ?: "Failed to load events.")
                }
            }
        }
    }

    private fun verifyAndLoad() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val usernameResult = kotlin.runCatching {
                httpClient.get("$BASE_URL/auth/user/username").body<String>()
            }

            val username = usernameResult.getOrNull()

            if (username != "laetuz") {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        accessGranted = false,
                        errorMessage = "Access denied. User '$username' is not authorized."
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(accessGranted = true) }

            val countsResult = analyticsRepository.getCounts()
            val trendingResult = analyticsRepository.getTrending(limit = 10)

            val counts = countsResult.getOrNull()
            val trending = trendingResult.getOrNull()
            val error = countsResult.exceptionOrNull()?.message
                ?: trendingResult.exceptionOrNull()?.message

            if (error != null && counts == null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = error) }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        counts = counts,
                        trending = trending ?: emptyList()
                    )
                }
            }
        }
    }

    private companion object {
        const val EVENTS_PAGE_LIMIT = 100
    }
}
