package id.neotica.neostore.admin.ui.feature.analytics

import id.neotica.neostore.admin.domain.model.analytics.AnalyticsEvent
import id.neotica.neostore.admin.domain.model.analytics.CountryStat
import id.neotica.neostore.admin.domain.model.analytics.CountsResponse
import id.neotica.neostore.admin.domain.model.analytics.TrendingItem

data class AnalyticsUiState(
    val isLoading: Boolean = true,
    val accessGranted: Boolean? = null,
    val counts: CountsResponse? = null,
    val trending: List<TrendingItem> = emptyList(),
    val errorMessage: String? = null,
    val selectedDate: String? = null,
    val events: List<AnalyticsEvent> = emptyList(),
    val isLoadingEvents: Boolean = false,
    val errorEvents: String? = null,
    val eventsPage: Int = 1,
    val eventsTotalPages: Int = 1,
    val selectedEvent: AnalyticsEvent? = null,
    val isLoadingEventDetail: Boolean = false,
    val eventDetailError: String? = null,
    val isShowingLocations: Boolean = false,
    val isLoadingLocations: Boolean = false,
    val locationsError: String? = null,
    val locationsEventsLoaded: Int = 0,
    val locationsEventsTotal: Int = 0,
    val locationsIpsResolved: Int = 0,
    val locationsIpsTotal: Int = 0,
    val locationsTotalEvents: Int = 0,
    val locationsUnknownEvents: Int = 0,
    val locationsLocalEvents: Int = 0,
    val locationsUniqueUsers: Int = 0,
    val locationsUniqueIps: Int = 0,
    val countryStats: List<CountryStat> = emptyList(),
    val locationsPreset: LocationsRangePreset = LocationsRangePreset.ALL_TIME,
    val locationsFrom: String? = null,
    val locationsTo: String? = null,
    val locationsCustomFrom: String = "",
    val locationsCustomTo: String = "",
    val locationsCustomError: String? = null
) {
    val isShowingDetail: Boolean get() = selectedDate != null
    val isShowingEventDetail: Boolean get() = selectedEvent != null
}
