package com.trackit.app.core.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.glance.unit.dp

abstract class TrackitWidget(
    private val title: String,
    private val body: String
) : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { WidgetCard(title, body) }
    }
}

@Composable
private fun WidgetCard(title: String, body: String) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(android.graphics.Color.rgb(79, 70, 229)))
            .padding(16.dp)
    ) {
        Text(title, style = TextStyle(color = ColorProvider(android.graphics.Color.WHITE), fontWeight = FontWeight.Bold))
        Text(body, style = TextStyle(color = ColorProvider(android.graphics.Color.WHITE)))
    }
}

class QuickAddWidget : TrackitWidget("Quick add", "Tap Trackit to log a focused session.")
class TodaySummaryWidget : TrackitWidget("Today", "Minutes, entries, and progress at a glance.")
class StreakWidget : TrackitWidget("Streak", "Keep your current rhythm visible.")
class RecentActivityWidget : TrackitWidget("Recent", "A compact trail of your latest activity.")

class QuickAddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAddWidget()
}

class TodaySummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodaySummaryWidget()
}

class StreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StreakWidget()
}

class RecentActivityWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RecentActivityWidget()
}
