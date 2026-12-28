package id.neotica.neostore.admin.ui.feature.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import id.neotica.neostore.admin.domain.analytics.CountryStatsAggregator
import id.neotica.neostore.admin.domain.model.analytics.AnalyticsEvent
import id.neotica.neostore.admin.domain.model.analytics.CountryStat
import id.neotica.neostore.admin.domain.model.analytics.CountsResponse
import id.neotica.neostore.admin.domain.model.analytics.DailyCount
import id.neotica.neostore.admin.domain.model.analytics.TrendingItem
import id.neotica.neostore.admin.platform.copyToClipboard
import id.neotica.neostore.admin.platform.encodeImageBitmapToPng
import id.neotica.neostore.admin.platform.exportFileToDownloads
import id.neotica.neostore.admin.platform.exportIconToDownloads
import id.neotica.neostore.admin.ui.components.DarkBackground
import id.neotica.neostore.admin.ui.components.DarkPrimary
import id.neotica.neostore.admin.ui.components.DarkPrimaryCard
import id.neotica.neostore.admin.ui.components.DarkPrimaryTransparent40
import id.neotica.neostore.admin.ui.components.NegativePrimary
import id.neotica.neostore.admin.ui.components.TransparentText40
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import neostoreadmin.composeapp.generated.resources.Res
import neostoreadmin.composeapp.generated.resources.holomarket_logo
import neostoreadmin.composeapp.generated.resources.neotica_logo
import org.jetbrains.compose.resources.imageResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AnalyticsView(
    viewModel: AnalyticsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    AnalyticsViewContent(
        state = uiState,
        onRefresh = viewModel::refresh,
        onDateSelected = viewModel::selectDate,
        onBack = viewModel::backToDashboard,
        onLoadNextPage = viewModel::loadNextPage,
        onEventSelected = viewModel::selectEvent,
        onBackFromEvent = viewModel::clearEventDetail,
        onOpenLocations = viewModel::openLocations,
        onCloseLocations = viewModel::closeLocations,
        onRetryLocations = viewModel::retryLocations,
        onLocationsPresetSelected = viewModel::setLocationsPreset,
        onLocationsCustomFromChange = viewModel::setLocationsCustomFrom,
        onLocationsCustomToChange = viewModel::setLocationsCustomTo,
        onApplyLocationsCustomRange = viewModel::applyLocationsCustomRange
    )
}

@Composable
private fun AnalyticsViewContent(
    state: AnalyticsUiState,
    onRefresh: () -> Unit,
    onDateSelected: (String) -> Unit,
    onBack: () -> Unit,
    onLoadNextPage: () -> Unit,
    onEventSelected: (String) -> Unit,
    onBackFromEvent: () -> Unit,
    onOpenLocations: () -> Unit,
    onCloseLocations: () -> Unit,
    onRetryLocations: () -> Unit,
    onLocationsPresetSelected: (LocationsRangePreset) -> Unit = {},
    onLocationsCustomFromChange: (String) -> Unit = {},
    onLocationsCustomToChange: (String) -> Unit = {},
    onApplyLocationsCustomRange: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp)
    ) {
        if (state.accessGranted == false) {
            AccessDeniedView(message = state.errorMessage ?: "Access denied.")
            return@Column
        }

        if (state.isLoading && state.counts == null) {
            LoadingView()
            return@Column
        }

        if (state.errorMessage != null && state.counts == null && !state.isShowingDetail) {
            ErrorView(message = state.errorMessage)
            return@Column
        }

        if (state.isShowingLocations) {
            LocationsContent(
                state = state,
                onBack = onCloseLocations,
                onRetry = onRetryLocations,
                onPresetSelected = onLocationsPresetSelected,
                onCustomFromChange = onLocationsCustomFromChange,
                onCustomToChange = onLocationsCustomToChange,
                onApplyCustomRange = onApplyLocationsCustomRange
            )
        } else if (state.isShowingEventDetail) {
            EventFullDetailContent(state = state, onBack = onBackFromEvent)
        } else if (state.isShowingDetail) {
            EventDetailContent(
                state = state,
                onBack = onBack,
                onLoadNextPage = onLoadNextPage,
                onEventSelected = onEventSelected
            )
        } else {
            DashboardContent(
                state = state,
                onDateSelected = onDateSelected,
                onOpenLocations = onOpenLocations
            )
        }
    }
}

@Composable
private fun DashboardContent(
    state: AnalyticsUiState,
    onDateSelected: (String) -> Unit,
    onOpenLocations: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Analytics Dashboard",
                color = DarkPrimary,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        item {
            TotalEventsCard(total = state.counts?.total ?: 0)
        }

        item {
            UserLocationsButton(onClick = onOpenLocations)
        }

        item {
            Text(
                text = "Daily Breakdown",
                color = TransparentText40,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        val daily = state.counts?.daily ?: emptyList()
        items(daily, key = { it.date }) { day ->
            DailyCountCard(
                day = day,
                maxCount = daily.maxOfOrNull { it.count } ?: 1,
                onClick = { onDateSelected(day.date) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Trending Events",
                color = TransparentText40,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        items(state.trending, key = { it.event_name }) { item ->
            TrendingCard(item = item)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun EventDetailContent(
    state: AnalyticsUiState,
    onBack: () -> Unit,
    onLoadNextPage: () -> Unit,
    onEventSelected: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DarkPrimaryCard)
                .clickable { onBack() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "\u2190 Back to Dashboard",
                color = DarkPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Events for ${state.selectedDate}",
            color = DarkPrimary,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        if (state.errorEvents != null && state.events.isEmpty()) {
            ErrorView(message = state.errorEvents)
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.events, key = { it.id }) { event ->
                EventCard(event = event, onClick = { onEventSelected(event.id) })
            }

            if (state.isLoadingEvents) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Loading more events...",
                            color = TransparentText40,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            if (state.eventsPage < state.eventsTotalPages && !state.isLoadingEvents) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkPrimaryCard)
                            .clickable { onLoadNextPage() }
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Load More",
                            color = DarkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun EventFullDetailContent(state: AnalyticsUiState, onBack: () -> Unit) {
    val event = state.selectedEvent ?: return

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DarkPrimaryCard)
                .clickable { onBack() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "\u2190 Back to Events",
                color = DarkPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Event Detail",
            color = DarkPrimary,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        if (state.isLoadingEventDetail) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading event detail...", color = TransparentText40)
            }
            return@Column
        }

        if (state.eventDetailError != null) {
            ErrorView(message = state.eventDetailError)
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DetailRow("ID", event.id)
            DetailRow("Event Name", event.eventName)
            DetailRow("Event Type", event.eventType)
            DetailRow("Source Service", event.sourceService)
            DetailRow("User ID", event.userId ?: "-")
            DetailRow("IP Address", event.ipAddress ?: "-")
            DetailRow("User Agent", event.userAgent ?: "-")
            DetailRow("Created At", event.createdAt)

            if (event.properties.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Properties",
                    color = DarkPrimary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                event.properties.forEach { (key, value) ->
                    DetailRow(key, value)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1200)
            copied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DarkPrimaryCard)
            .clickable {
                copyToClipboard(value)
                copied = true
            }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = TransparentText40,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (copied) "Copied" else "Tap to copy",
                color = if (copied) Color(0xFF4CAF50) else TransparentText40.copy(alpha = 0.6f),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun EventCard(event: AnalyticsEvent, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkPrimaryCard)
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = event.eventName,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = event.eventType,
                color = DarkPrimary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = event.sourceService,
                color = TransparentText40,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = formatTime(event.createdAt),
                color = TransparentText40,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun AccessDeniedView(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = message, color = NegativePrimary)
    }
}

@Composable
private fun LoadingView() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "Loading analytics...", color = TransparentText40)
    }
}

@Composable
private fun ErrorView(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = message, color = NegativePrimary)
    }
}

@Composable
private fun TotalEventsCard(total: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkPrimaryTransparent40)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Total Events",
            color = TransparentText40,
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = total.toString(),
            color = DarkPrimary,
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun UserLocationsButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkPrimaryCard)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "\uD83C\uDF0D  View User Locations \u2192",
            color = DarkPrimary,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun LocationsContent(
    state: AnalyticsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPresetSelected: (LocationsRangePreset) -> Unit,
    onCustomFromChange: (String) -> Unit,
    onCustomToChange: (String) -> Unit,
    onApplyCustomRange: () -> Unit
) {
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val chartTextMeasurer = remember(fontFamilyResolver) {
        TextMeasurer(
            defaultFontFamilyResolver = fontFamilyResolver,
            defaultDensity = Density(1f),
            defaultLayoutDirection = LayoutDirection.Ltr,
            cacheSize = 8
        )
    }
    val holoMarketLogo = imageResource(Res.drawable.holomarket_logo)
    val neoticaLogo = imageResource(Res.drawable.neotica_logo)
    val scope = rememberCoroutineScope()
    var isExportingChart by remember { mutableStateOf(false) }
    var isExportingCsv by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var exportFailed by remember { mutableStateOf(false) }

    val isExporting = isExportingChart || isExportingCsv
    val canExport = !state.isLoadingLocations && state.locationsError == null && state.countryStats.isNotEmpty()

    fun buildExportData(): LocationsChartData = LocationsChartData(
        stats = state.countryStats,
        totalEvents = state.locationsTotalEvents,
        uniqueUsers = state.locationsUniqueUsers,
        uniqueIps = state.locationsUniqueIps,
        countryCount = state.countryStats.count {
            it.code != CountryStatsAggregator.UNKNOWN_CODE && it.code != CountryStatsAggregator.LOCAL_CODE
        },
        rangeLabel = locationsRangeLabel(state),
        unknownEvents = state.locationsUnknownEvents,
        localEvents = state.locationsLocalEvents
    )

    fun startChartExport() {
        if (!canExport || isExporting) return
        val chartData = buildExportData()
        val fileName = "${locationsExportBaseName(state)}.png"
        isExportingChart = true
        exportMessage = null
        scope.launch {
            val bitmap = renderLocationsChart(
                data = chartData,
                textMeasurer = chartTextMeasurer,
                holoMarketLogo = holoMarketLogo,
                neoticaLogo = neoticaLogo
            )
            val bytes = if (bitmap != null) {
                withContext(Dispatchers.Default) { encodeImageBitmapToPng(bitmap) }
            } else {
                null
            }
            if (bytes == null) {
                isExportingChart = false
                exportFailed = true
                exportMessage = "Export failed: could not render chart."
            } else {
                try {
                    withContext(Dispatchers.IO) { exportIconToDownloads(bytes, fileName) }
                    isExportingChart = false
                    exportFailed = false
                    exportMessage = "Saved $fileName to Downloads."
                } catch (e: Exception) {
                    isExportingChart = false
                    exportFailed = true
                    exportMessage = "Export failed: ${e.message ?: "unknown error"}"
                }
            }
        }
    }

    fun startCsvExport() {
        if (!canExport || isExporting) return
        val data = buildExportData()
        val fileName = "${locationsExportBaseName(state)}.csv"
        isExportingCsv = true
        exportMessage = null
        scope.launch {
            try {
                val csv = withContext(Dispatchers.Default) { buildLocationsCsv(data) }
                val bytes = "\uFEFF$csv".encodeToByteArray()
                withContext(Dispatchers.IO) { exportFileToDownloads(bytes, fileName, "text/csv") }
                isExportingCsv = false
                exportFailed = false
                exportMessage = "Saved $fileName to Downloads."
            } catch (e: Exception) {
                isExportingCsv = false
                exportFailed = true
                exportMessage = "Export failed: ${e.message ?: "unknown error"}"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DarkPrimaryCard)
                .clickable { onBack() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "\u2190 Back to Dashboard",
                color = DarkPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompact = maxWidth < 600.dp
            if (isCompact) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LocationsTitle()
                    Spacer(modifier = Modifier.height(4.dp))
                    LocationsExportButtons(
                        canExport = canExport,
                        isExporting = isExporting,
                        isExportingChart = isExportingChart,
                        isExportingCsv = isExportingCsv,
                        onExportCsv = { startCsvExport() },
                        onExportChart = { startChartExport() }
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LocationsTitle()
                    LocationsExportButtons(
                        canExport = canExport,
                        isExporting = isExporting,
                        isExportingChart = isExportingChart,
                        isExportingCsv = isExportingCsv,
                        onExportCsv = { startCsvExport() },
                        onExportChart = { startChartExport() }
                    )
                }
            }
        }

        Text(
            text = locationsRangeSubtitle(state),
            color = TransparentText40,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LocationsFilterRow(
            state = state,
            onPresetSelected = onPresetSelected,
            onCustomFromChange = onCustomFromChange,
            onCustomToChange = onCustomToChange,
            onApplyCustomRange = onApplyCustomRange
        )

        if (exportMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = exportMessage ?: "",
                color = if (exportFailed) NegativePrimary else Color(0xFF4CAF50),
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            state.isLoadingLocations -> LocationsLoadingCard(state = state)

            state.locationsError != null -> LocationsErrorCard(message = state.locationsError, onRetry = onRetry)

            state.countryStats.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "No events found for this range.", color = TransparentText40)
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { LocationsSummaryCard(state = state) }

                    val countryCount = state.countryStats.count {
                        it.code != CountryStatsAggregator.UNKNOWN_CODE && it.code != CountryStatsAggregator.LOCAL_CODE
                    }
                    val maxCount = state.countryStats.maxOfOrNull { it.eventCount }?.coerceAtLeast(1) ?: 1

                    items(state.countryStats, key = { it.code }) { stat ->
                        CountryStatCard(stat = stat, maxCount = maxCount)
                    }

                    item {
                        Text(
                            text = "Location data via GeoJS from event IP addresses ($countryCount ${if (countryCount == 1) "country" else "countries"}).",
                            color = TransparentText40,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun LocationsFilterRow(
    state: AnalyticsUiState,
    onPresetSelected: (LocationsRangePreset) -> Unit,
    onCustomFromChange: (String) -> Unit,
    onCustomToChange: (String) -> Unit,
    onApplyCustomRange: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LocationsRangePreset.entries.forEach { preset ->
                RangePresetChip(
                    label = preset.label,
                    selected = state.locationsPreset == preset,
                    onClick = { onPresetSelected(preset) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompact = maxWidth < 600.dp
            if (isCompact) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LocationsDateField(
                        value = state.locationsCustomFrom,
                        onValueChange = onCustomFromChange,
                        label = "From (YYYY-MM-DD)",
                        modifier = Modifier.fillMaxWidth()
                    )
                    LocationsDateField(
                        value = state.locationsCustomTo,
                        onValueChange = onCustomToChange,
                        label = "To (YYYY-MM-DD)",
                        modifier = Modifier.fillMaxWidth()
                    )
                    LocationsActionButton(
                        text = "Apply",
                        enabled = true,
                        onClick = onApplyCustomRange
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LocationsDateField(
                        value = state.locationsCustomFrom,
                        onValueChange = onCustomFromChange,
                        label = "From (YYYY-MM-DD)",
                        modifier = Modifier.weight(1f)
                    )
                    LocationsDateField(
                        value = state.locationsCustomTo,
                        onValueChange = onCustomToChange,
                        label = "To (YYYY-MM-DD)",
                        modifier = Modifier.weight(1f)
                    )
                    LocationsActionButton(
                        text = "Apply",
                        enabled = true,
                        onClick = onApplyCustomRange
                    )
                }
            }
        }

        if (state.locationsCustomError != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.locationsCustomError,
                color = NegativePrimary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun RangePresetChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (selected) Color.White else TransparentText40,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) DarkPrimary else DarkPrimaryCard)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun LocationsDateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = modifier
    )
}

@Composable
private fun LocationsTitle() {
    Text(
        text = "User Locations",
        color = DarkPrimary,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
private fun LocationsExportButtons(
    canExport: Boolean,
    isExporting: Boolean,
    isExportingChart: Boolean,
    isExportingCsv: Boolean,
    onExportCsv: () -> Unit,
    onExportChart: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LocationsActionButton(
            text = if (isExportingCsv) "Exporting\u2026" else "Export CSV",
            enabled = canExport && !isExporting,
            onClick = onExportCsv
        )
        LocationsActionButton(
            text = if (isExportingChart) "Exporting\u2026" else "Export Chart",
            enabled = canExport && !isExporting,
            onClick = onExportChart
        )
    }
}

@Composable
private fun LocationsActionButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        color = if (enabled) Color.White else TransparentText40,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) DarkPrimary else DarkPrimaryCard)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    )
}

private fun locationsRangeLabel(state: AnalyticsUiState): String {
    val from = state.locationsFrom
    val to = state.locationsTo
    return when {
        from != null && to != null -> "$from \u2192 $to"
        from != null -> "Since $from"
        to != null -> "Until $to"
        else -> "All time"
    }
}

private fun locationsRangeSubtitle(state: AnalyticsUiState): String {
    val from = state.locationsFrom
    val to = state.locationsTo
    return when {
        from != null && to != null -> "Events from $from to $to grouped by country, resolved from IP addresses"
        from != null -> "Events since $from grouped by country, resolved from IP addresses"
        to != null -> "Events up to $to grouped by country, resolved from IP addresses"
        else -> "All-time events grouped by country, resolved from IP addresses"
    }
}

private fun locationsExportBaseName(state: AnalyticsUiState): String {
    val from = state.locationsFrom
    val to = state.locationsTo
    val range = when {
        from != null && to != null -> "$from-to-$to"
        from != null -> "since-$from"
        to != null -> "until-$to"
        else -> "all-time"
    }
    return "user-locations-$range"
}

@Composable
private fun LocationsLoadingCard(state: AnalyticsUiState) {
    val resolving = state.locationsIpsTotal > 0
    val label = when {
        resolving -> "Resolving IP locations\u2026 ${state.locationsIpsResolved}/${state.locationsIpsTotal}"
        state.locationsEventsTotal > 0 -> "Fetching events\u2026 ${state.locationsEventsLoaded}/${state.locationsEventsTotal}"
        else -> "Fetching events\u2026"
    }
    val progress = when {
        resolving -> state.locationsIpsResolved.toFloat() / state.locationsIpsTotal
        state.locationsEventsTotal > 0 -> state.locationsEventsLoaded.toFloat() / state.locationsEventsTotal
        else -> null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkPrimaryCard)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, color = Color.White, fontWeight = FontWeight.Medium)
        if (progress != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(DarkBackground)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = progress.coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(DarkPrimary)
                )
            }
        }
    }
}

@Composable
private fun LocationsErrorCard(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkPrimaryCard)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = message, color = NegativePrimary)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Retry",
            color = DarkPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(DarkBackground)
                .clickable { onRetry() }
                .padding(horizontal = 24.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun LocationsSummaryCard(state: AnalyticsUiState) {
    val countryCount = state.countryStats.count {
        it.code != CountryStatsAggregator.UNKNOWN_CODE && it.code != CountryStatsAggregator.LOCAL_CODE
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkPrimaryTransparent40)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatBlock(label = "Total Events", value = state.locationsTotalEvents.toString())
            StatBlock(label = "Unique IPs", value = state.locationsUniqueIps.toString())
            StatBlock(label = "Countries", value = countryCount.toString())
        }
        if (state.locationsUnknownEvents > 0 || state.locationsLocalEvents > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = buildString {
                    if (state.locationsUnknownEvents > 0) append("Unknown: ${state.locationsUnknownEvents} events")
                    if (state.locationsUnknownEvents > 0 && state.locationsLocalEvents > 0) append("  \u00B7  ")
                    if (state.locationsLocalEvents > 0) append("Local / Private: ${state.locationsLocalEvents} events")
                },
                color = TransparentText40,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = DarkPrimary,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = TransparentText40,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun CountryStatCard(stat: CountryStat, maxCount: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkPrimaryCard)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = countryFlagEmoji(stat.code),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = stat.name,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "${stat.uniqueIps} unique IP${if (stat.uniqueIps == 1) "" else "s"}",
                        color = TransparentText40,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Text(
                text = "${stat.eventCount} \u00B7 ${formatShare(stat.share)}",
                color = DarkPrimary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(DarkBackground)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (stat.eventCount.toFloat() / maxCount).coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(DarkPrimary)
            )
        }
    }
}

private fun countryFlagEmoji(code: String): String {
    val upper = code.uppercase()
    if (upper.length == 2 && upper.all { it in 'A'..'Z' }) {
        val builder = StringBuilder()
        upper.forEach { char ->
            builder.append(0xD83C.toChar())
            builder.append((0xDDE6 + (char - 'A')).toChar())
        }
        return builder.toString()
    }
    return when (code) {
        CountryStatsAggregator.LOCAL_CODE -> "\uD83C\uDFE0"
        CountryStatsAggregator.UNKNOWN_CODE -> "\uD83C\uDF10"
        else -> "\uD83C\uDF10"
    }
}

@Composable
private fun DailyCountCard(day: DailyCount, maxCount: Int, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkPrimaryCard)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = day.date,
                color = Color.White,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${day.count} events",
                color = DarkPrimary,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(DarkBackground)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (day.count.toFloat() / maxCount).coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(DarkPrimary)
            )
        }
    }
}

@Composable
private fun TrendingCard(item: TrendingItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkPrimaryCard)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = item.event_name,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${item.count}",
            color = DarkPrimary,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

private fun formatTime(isoTimestamp: String): String {
    return try {
        val instant = java.time.LocalDateTime.parse(
            isoTimestamp.substringBefore("Z").take(19),
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
        ).toInstant(java.time.ZoneOffset.UTC)
        java.time.ZonedDateTime.ofInstant(instant, java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"))
    } catch (_: Exception) {
        val afterT = isoTimestamp.substringAfter("T", "")
        afterT.substringBefore(".").takeIf { it.isNotEmpty() } ?: isoTimestamp
    }
}

@Preview
@Composable
private fun AnalyticsViewSuccessPreview() {
    MaterialTheme {
        AnalyticsViewContent(
            state = AnalyticsUiState(
                isLoading = false,
                accessGranted = true,
                counts = CountsResponse(
                    total = 142,
                    daily = listOf(
                        DailyCount("2026-06-25", 40),
                        DailyCount("2026-06-26", 55),
                        DailyCount("2026-06-27", 47)
                    )
                ),
                trending = listOf(
                    TrendingItem("app_downloaded", 89),
                    TrendingItem("product_purchased", 42),
                    TrendingItem("playlist_created", 31)
                )
            ),
            onRefresh = {},
            onDateSelected = {},
            onBack = {},
            onLoadNextPage = {},
            onEventSelected = {},
            onBackFromEvent = {},
            onOpenLocations = {},
            onCloseLocations = {},
            onRetryLocations = {}
        )
    }
}

@Preview
@Composable
private fun AnalyticsViewLoadingPreview() {
    MaterialTheme {
        AnalyticsViewContent(
            state = AnalyticsUiState(isLoading = true, accessGranted = true),
            onRefresh = {},
            onDateSelected = {},
            onBack = {},
            onLoadNextPage = {},
            onEventSelected = {},
            onBackFromEvent = {},
            onOpenLocations = {},
            onCloseLocations = {},
            onRetryLocations = {}
        )
    }
}

@Preview
@Composable
private fun AnalyticsViewAccessDeniedPreview() {
    MaterialTheme {
        AnalyticsViewContent(
            state = AnalyticsUiState(
                isLoading = false,
                accessGranted = false,
                errorMessage = "Access denied. User 'somebody' is not authorized."
            ),
            onRefresh = {},
            onDateSelected = {},
            onBack = {},
            onLoadNextPage = {},
            onEventSelected = {},
            onBackFromEvent = {},
            onOpenLocations = {},
            onCloseLocations = {},
            onRetryLocations = {}
        )
    }
}

@Preview
@Composable
private fun AnalyticsViewDetailPreview() {
    MaterialTheme {
        AnalyticsViewContent(
            state = AnalyticsUiState(
                isLoading = false,
                accessGranted = true,
                selectedDate = "2026-06-26",
                events = listOf(
                    AnalyticsEvent("1", eventType = "click", eventName = "download_apk", sourceService = "neostore", createdAt = "2026-06-26T10:00:00Z"),
                    AnalyticsEvent("2", eventType = "view", eventName = "app_detail", sourceService = "neostore", createdAt = "2026-06-26T09:30:00Z")
                ),
                eventsPage = 1,
                eventsTotalPages = 2
            ),
            onRefresh = {},
            onDateSelected = {},
            onBack = {},
            onLoadNextPage = {},
            onEventSelected = {},
            onBackFromEvent = {},
            onOpenLocations = {},
            onCloseLocations = {},
            onRetryLocations = {}
        )
    }
}

@Preview
@Composable
private fun AnalyticsViewEventDetailPreview() {
    MaterialTheme {
        AnalyticsViewContent(
            state = AnalyticsUiState(
                isLoading = false,
                accessGranted = true,
                selectedEvent = AnalyticsEvent(
                    id = "abc-123",
                    eventType = "click",
                    eventName = "download_apk",
                    sourceService = "neostore",
                    userId = "user-uuid",
                    ipAddress = "192.168.1.1",
                    userAgent = "Mozilla/5.0",
                    properties = mapOf("version" to "1.8.0", "platform" to "android"),
                    createdAt = "2026-06-26T10:00:00Z"
                )
            ),
            onRefresh = {},
            onDateSelected = {},
            onBack = {},
            onLoadNextPage = {},
            onEventSelected = {},
            onBackFromEvent = {},
            onOpenLocations = {},
            onCloseLocations = {},
            onRetryLocations = {}
        )
    }
}

@Preview
@Composable
private fun AnalyticsViewLocationsPreview() {
    MaterialTheme {
        AnalyticsViewContent(
            state = AnalyticsUiState(
                isLoading = false,
                accessGranted = true,
                isShowingLocations = true,
                locationsTotalEvents = 142,
                locationsUniqueUsers = 64,
                locationsUniqueIps = 87,
                locationsUnknownEvents = 5,
                locationsLocalEvents = 3,
                countryStats = listOf(
                    CountryStat("US", "United States", 70, 41, 32, 0.493f),
                    CountryStat("ID", "Indonesia", 48, 30, 27, 0.338f),
                    CountryStat("SG", "Singapore", 16, 11, 8, 0.113f),
                    CountryStat("UNKNOWN", "Unknown", 5, 3, 4, 0.035f),
                    CountryStat("LOCAL", "Local / Private", 3, 2, 2, 0.021f)
                )
            ),
            onRefresh = {},
            onDateSelected = {},
            onBack = {},
            onLoadNextPage = {},
            onEventSelected = {},
            onBackFromEvent = {},
            onOpenLocations = {},
            onCloseLocations = {},
            onRetryLocations = {}
        )
    }
}
