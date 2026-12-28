package id.neotica.neostore.admin.ui.feature.analytics

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import id.neotica.neostore.admin.domain.model.analytics.CountryStat
import id.neotica.neostore.admin.ui.components.DarkBackground
import id.neotica.neostore.admin.ui.components.DarkPrimary
import id.neotica.neostore.admin.ui.components.DarkPrimaryCard
import id.neotica.neostore.admin.ui.components.TransparentText20
import id.neotica.neostore.admin.ui.components.TransparentText40
import kotlin.math.roundToInt

private const val CHART_WIDTH = 1080
private const val CHART_PADDING = 48f
private const val CHART_LOGO_SIZE = 104f
private const val CHART_HEADER_HEIGHT = 104f
private const val CHART_HEADER_GAP = 28f
private const val CHART_SUMMARY_HEIGHT = 132f
private const val CHART_SUMMARY_GAP = 28f
private const val CHART_ROW_HEIGHT = 110f
private const val CHART_FOOTER_LINE_HEIGHT = 34f
private const val CHART_BRANDING_LOGO_SIZE = 40f
private const val CHART_BRANDING_HEIGHT = 48f
private const val CHART_MAX_ROWS = 12

data class LocationsChartData(
    val stats: List<CountryStat>,
    val totalEvents: Int,
    val uniqueUsers: Int,
    val uniqueIps: Int,
    val countryCount: Int,
    val rangeLabel: String,
    val unknownEvents: Int,
    val localEvents: Int
)

internal fun compactStatsForChart(
    stats: List<CountryStat>,
    limit: Int = CHART_MAX_ROWS
): List<CountryStat> {
    if (stats.size <= limit) return stats
    val head = stats.take(limit - 1)
    val tail = stats.drop(limit - 1)
    return head + CountryStat(
        code = "OTHER",
        name = "Other",
        eventCount = tail.sumOf { it.eventCount },
        uniqueUsers = tail.sumOf { it.uniqueUsers },
        uniqueIps = tail.sumOf { it.uniqueIps },
        share = tail.sumOf { it.share.toDouble() }.toFloat()
    )
}

internal fun renderLocationsChart(
    data: LocationsChartData,
    textMeasurer: TextMeasurer,
    holoMarketLogo: ImageBitmap? = null,
    neoticaLogo: ImageBitmap? = null,
    layoutDirection: LayoutDirection = LayoutDirection.Ltr
): ImageBitmap? {
    val rows = compactStatsForChart(data.stats)
    if (rows.isEmpty()) return null

    val hasSpecialBuckets = data.unknownEvents > 0 || data.localEvents > 0
    val footerLineCount = if (hasSpecialBuckets) 2 else 1

    val height = (
        CHART_PADDING +
            CHART_HEADER_HEIGHT +
            CHART_HEADER_GAP +
            CHART_SUMMARY_HEIGHT +
            CHART_SUMMARY_GAP +
            rows.size * CHART_ROW_HEIGHT +
            footerLineCount * CHART_FOOTER_LINE_HEIGHT +
            CHART_BRANDING_HEIGHT +
            CHART_PADDING
        ).toInt()

    val image = ImageBitmap(CHART_WIDTH, height)
    val canvas = Canvas(image)
    val density = Density(1f)

    CanvasDrawScope().draw(density, layoutDirection, canvas, Size(CHART_WIDTH.toFloat(), height.toFloat())) {
        drawRect(color = DarkBackground)

        val titleStyle = TextStyle(color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
        val subtitleStyle = TextStyle(color = TransparentText40, fontSize = 24.sp)
        val summaryLabelStyle = TextStyle(color = TransparentText40, fontSize = 20.sp)
        val summaryValueStyle = TextStyle(color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold)
        val nameStyle = TextStyle(color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Medium)
        val metaStyle = TextStyle(color = TransparentText40, fontSize = 20.sp)
        val valueStyle = TextStyle(color = DarkPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        val footerStyle = TextStyle(color = TransparentText40, fontSize = 20.sp)
        val brandingStyle = TextStyle(color = TransparentText20, fontSize = 22.sp, fontWeight = FontWeight.Medium)

        var y = CHART_PADDING
        var textX = CHART_PADDING
        if (holoMarketLogo != null) {
            drawLogo(holoMarketLogo, CHART_PADDING, y, CHART_LOGO_SIZE)
            textX = CHART_PADDING + CHART_LOGO_SIZE + 24f
        }
        drawText(textMeasurer, "HoloMarket Infographic", topLeft = Offset(textX, y + 2f), style = titleStyle)
        drawText(
            textMeasurer,
            "User Locations \u00B7 Period: ${data.rangeLabel}",
            topLeft = Offset(textX, y + 56f),
            style = subtitleStyle
        )
        y += CHART_HEADER_HEIGHT + CHART_HEADER_GAP

        val summaryWidth = CHART_WIDTH - CHART_PADDING * 2
        drawRoundRect(
            color = DarkPrimaryCard,
            topLeft = Offset(CHART_PADDING, y),
            size = Size(summaryWidth, CHART_SUMMARY_HEIGHT),
            cornerRadius = CornerRadius(18f)
        )
        val summaryItems = listOf(
            "Total Events" to data.totalEvents.toString(),
            "Unique Users" to data.uniqueUsers.toString(),
            "Signal Orbs" to data.uniqueIps.toString(),
            "Countries" to data.countryCount.toString()
        )
        val columnWidth = summaryWidth / summaryItems.size
        val summaryValueY = y + 22f
        val summaryLabelY = y + 80f
        summaryItems.forEachIndexed { index, (label, value) ->
            val centerX = CHART_PADDING + columnWidth * index + columnWidth / 2f
            val valueLayout = textMeasurer.measure(value, style = summaryValueStyle)
            drawText(valueLayout, topLeft = Offset(centerX - valueLayout.size.width / 2f, summaryValueY))
            val labelLayout = textMeasurer.measure(label, style = summaryLabelStyle)
            drawText(labelLayout, topLeft = Offset(centerX - labelLayout.size.width / 2f, summaryLabelY))
        }
        y += CHART_SUMMARY_HEIGHT + CHART_SUMMARY_GAP

        val trackWidth = CHART_WIDTH - CHART_PADDING * 2
        val maxCount = rows.maxOf { it.eventCount }.coerceAtLeast(1)

        rows.forEach { row ->
            val nameLayout = textMeasurer.measure(row.name, style = nameStyle)
            drawText(nameLayout, topLeft = Offset(CHART_PADDING, y))

            val valueText = "${row.eventCount} events \u00B7 ${formatShare(row.share)}"
            val valueLayout = textMeasurer.measure(valueText, style = valueStyle)
            drawText(valueLayout, topLeft = Offset(CHART_WIDTH - CHART_PADDING - valueLayout.size.width, y + 3f))

            val metaText =
                "${row.uniqueUsers} user${if (row.uniqueUsers == 1) "" else "s"} \u00B7 " +
                    "${row.uniqueIps} orb${if (row.uniqueIps == 1) "" else "s"}"
            drawText(textMeasurer, metaText, topLeft = Offset(CHART_PADDING, y + 42f), style = metaStyle)

            val barY = y + 76f
            val barHeight = 16f
            val radius = CornerRadius(barHeight / 2f)
            drawRoundRect(
                color = DarkPrimaryCard,
                topLeft = Offset(CHART_PADDING, barY),
                size = Size(trackWidth, barHeight),
                cornerRadius = radius
            )
            val fraction = (row.eventCount.toFloat() / maxCount).coerceIn(0f, 1f)
            drawRoundRect(
                color = DarkPrimary,
                topLeft = Offset(CHART_PADDING, barY),
                size = Size(trackWidth * fraction, barHeight),
                cornerRadius = radius
            )
            y += CHART_ROW_HEIGHT
        }

        var footerY = y + 6f
        if (hasSpecialBuckets) {
            val parts = buildList {
                if (data.unknownEvents > 0) add("Unknown: ${data.unknownEvents} events")
                if (data.localEvents > 0) add("Local / Private: ${data.localEvents} events")
            }
            drawText(
                textMeasurer,
                parts.joinToString("  \u00B7  "),
                topLeft = Offset(CHART_PADDING, footerY),
                style = footerStyle
            )
            footerY += CHART_FOOTER_LINE_HEIGHT
        }
        drawText(
            textMeasurer,
            "Unique users = distinct user IDs \u00B7 Location data via GeoJS",
            topLeft = Offset(CHART_PADDING, footerY),
            style = footerStyle
        )
        footerY += CHART_FOOTER_LINE_HEIGHT

        val brandingText = "Powered and generated by Neotica"
        val brandingLayout = textMeasurer.measure(brandingText, style = brandingStyle)
        var brandingTextX = CHART_PADDING
        if (neoticaLogo != null) {
            drawLogo(neoticaLogo, CHART_PADDING, footerY, CHART_BRANDING_LOGO_SIZE)
            brandingTextX = CHART_PADDING + CHART_BRANDING_LOGO_SIZE + 12f
        }
        val brandingTextY = if (neoticaLogo != null) {
            footerY + (CHART_BRANDING_LOGO_SIZE - brandingLayout.size.height) / 2f
        } else {
            footerY
        }
        drawText(brandingLayout, topLeft = Offset(brandingTextX, brandingTextY))
    }

    return image
}

private fun DrawScope.drawLogo(image: ImageBitmap, x: Float, y: Float, boxSize: Float) {
    val scale = boxSize / maxOf(image.width, image.height).toFloat()
    val width = (image.width * scale).roundToInt().coerceAtLeast(1)
    val height = (image.height * scale).roundToInt().coerceAtLeast(1)
    drawImage(
        image = image,
        dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
        dstSize = IntSize(width, height),
        filterQuality = FilterQuality.High
    )
}

internal fun formatShare(share: Float): String {
    val tenths = (share * 1000f).roundToInt()
    return "${tenths / 10}.${tenths % 10}%"
}
