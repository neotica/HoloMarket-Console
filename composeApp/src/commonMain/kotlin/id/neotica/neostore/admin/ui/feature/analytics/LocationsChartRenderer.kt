package id.neotica.neostore.admin.ui.feature.analytics

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import id.neotica.neostore.admin.domain.model.analytics.CountryStat
import id.neotica.neostore.admin.ui.components.DarkBackground
import id.neotica.neostore.admin.ui.components.DarkPrimary
import id.neotica.neostore.admin.ui.components.DarkPrimaryCard
import id.neotica.neostore.admin.ui.components.TransparentText40
import kotlin.math.roundToInt

private const val CHART_WIDTH = 1080
private const val CHART_PADDING = 48f
private const val CHART_TITLE_HEIGHT = 58f
private const val CHART_SUBTITLE_HEIGHT = 54f
private const val CHART_ROW_HEIGHT = 76f
private const val CHART_FOOTER_HEIGHT = 44f
private const val CHART_MAX_ROWS = 12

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
        uniqueIps = tail.sumOf { it.uniqueIps },
        share = tail.sumOf { it.share.toDouble() }.toFloat()
    )
}

internal fun renderLocationsChart(
    stats: List<CountryStat>,
    totalEvents: Int,
    rangeLabel: String,
    textMeasurer: TextMeasurer,
    layoutDirection: LayoutDirection = LayoutDirection.Ltr
): ImageBitmap? {
    val rows = compactStatsForChart(stats)
    if (rows.isEmpty()) return null

    val height = (
        CHART_PADDING +
            CHART_TITLE_HEIGHT +
            CHART_SUBTITLE_HEIGHT +
            rows.size * CHART_ROW_HEIGHT +
            CHART_FOOTER_HEIGHT +
            CHART_PADDING
        ).toInt()

    val image = ImageBitmap(CHART_WIDTH, height)
    val canvas = Canvas(image)
    val density = Density(1f)

    CanvasDrawScope().draw(density, layoutDirection, canvas, Size(CHART_WIDTH.toFloat(), height.toFloat())) {
        drawRect(color = DarkBackground)

        val titleStyle = TextStyle(color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        val subtitleStyle = TextStyle(color = TransparentText40, fontSize = 20.sp)
        val nameStyle = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        val valueStyle = TextStyle(color = DarkPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        val footerStyle = TextStyle(color = TransparentText40, fontSize = 16.sp)

        var y = CHART_PADDING
        drawText(textMeasurer, "User Locations", topLeft = Offset(CHART_PADDING, y), style = titleStyle)
        y += CHART_TITLE_HEIGHT
        drawText(
            textMeasurer,
            "$totalEvents events \u00B7 $rangeLabel",
            topLeft = Offset(CHART_PADDING, y),
            style = subtitleStyle
        )
        y += CHART_SUBTITLE_HEIGHT

        val trackWidth = CHART_WIDTH - CHART_PADDING * 2
        val maxCount = rows.maxOf { it.eventCount }.coerceAtLeast(1)

        rows.forEach { row ->
            val nameLayout = textMeasurer.measure(row.name, style = nameStyle)
            drawText(nameLayout, topLeft = Offset(CHART_PADDING, y))

            val valueText = "${row.eventCount} events \u00B7 ${formatShare(row.share)}"
            val valueLayout = textMeasurer.measure(valueText, style = valueStyle)
            drawText(valueLayout, topLeft = Offset(CHART_WIDTH - CHART_PADDING - valueLayout.size.width, y))

            val barY = y + 34f
            val barHeight = 14f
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

        drawText(
            textMeasurer,
            "Location data via GeoJS",
            topLeft = Offset(CHART_PADDING, y + 8f),
            style = footerStyle
        )
    }

    return image
}

internal fun formatShare(share: Float): String {
    val tenths = (share * 1000f).roundToInt()
    return "${tenths / 10}.${tenths % 10}%"
}
