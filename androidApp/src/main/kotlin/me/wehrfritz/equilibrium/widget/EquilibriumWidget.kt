package me.wehrfritz.equilibrium.widget

import android.content.Context
import android.appwidget.AppWidgetManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.datastore.preferences.core.Preferences
import androidx.glance.action.ActionParameters
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import me.wehrfritz.equilibrium.R
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider

import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode

import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.layout.height
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.compose.ui.unit.sp
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.Slot

import me.wehrfritz.equilibrium.widget.WidgetSize


private val CELL = 40.dp
private val GAP = 6.dp
private val HEADER = 24.dp
private val PAD = 8.dp

/** The widget sizes the launcher can pick from; the largest one that fits decides the grid. */
private val SIZES = mapOf(
    DpSize(100.dp, 110.dp) to WidgetSize.Small,
    DpSize(240.dp, 110.dp) to WidgetSize.Medium,
    DpSize(240.dp, 250.dp) to WidgetSize.Large,
    DpSize(480.dp, 250.dp) to WidgetSize.ExtraLarge,
)

class EquilibriumWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(SIZES.keys)

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            // Reloaded whenever refreshWidgets bumps the version; a plain value would be kept across updates.
            val version = currentState<Preferences>()[VersionKey]
            val loaded by produceState<WidgetData?>(null, version) { value = WidgetDataLoader.load(context, widgetId) }
            val data = loaded
            GlanceTheme {
                val size = SIZES[androidx.glance.LocalSize.current.let { current ->
                    SIZES.keys.filter { it.width <= current.width && it.height <= current.height }
                        .maxByOrNull { it.width.value * it.height.value } ?: SIZES.keys.first()
                }] ?: WidgetSize.Small
                if (data == null) Message("Loading…") else Content(data, size, widgetId)
            }
        }
    }
}

class EquilibriumWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = EquilibriumWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetConfigStore(context).remove(it) }
        super.onDeleted(context, appWidgetIds)
    }
}

@Composable
private fun Content(data: WidgetData, size: WidgetSize, widgetId: Int) {
    Box(
        GlanceModifier.fillMaxSize().background(GlanceTheme.colors.widgetBackground).padding(PAD),
    ) {
        when (data) {
            WidgetData.NoHub -> Message(
                "Tap to set up this widget.",
                GlanceModifier.clickable(
                    actionStartActivity<WidgetConfigActivity>(
                        actionParametersOf(ActionParameters.Key<Int>(AppWidgetManager.EXTRA_APPWIDGET_ID) to widgetId),
                    ),
                ),
            )
            is WidgetData.Failed -> Column(GlanceModifier.fillMaxSize()) {
                Header(data.hubName, null)
                Message("Can't reach the hub.")
            }
            is WidgetData.Idle -> IdleContent(data)
            is WidgetData.Active -> ActiveContent(data, size)
        }
    }
}

@Composable
private fun Message(text: String, modifier: GlanceModifier = GlanceModifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp))
    }
}

@Composable
private fun Header(title: String, stopSceneId: Int?) {
    Row(GlanceModifier.fillMaxWidth().height(HEADER), verticalAlignment = Alignment.CenterVertically) {
        if (stopSceneId != null) {
            Box(
                GlanceModifier.size(HEADER).clickable(actionRunCallback<StopSceneAction>()),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    ImageProvider(R.drawable.ic_widget_power),
                    "Stop scene",
                    GlanceModifier.size(16.dp),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.error),
                )
            }
            Spacer(GlanceModifier.width(4.dp))
        }
        Text(
            title,
            GlanceModifier.defaultWeight(),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
        Box(
            GlanceModifier.size(HEADER).clickable(actionRunCallback<RefreshAction>()),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                ImageProvider(R.drawable.ic_widget_refresh),
                "Refresh",
                GlanceModifier.size(16.dp),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
            )
        }
    }
}

@Composable
private fun IdleContent(data: WidgetData.Idle) {
    Column(GlanceModifier.fillMaxSize()) {
        Header(data.hubName, null)
        LazyColumn(GlanceModifier.fillMaxSize()) {
            items(data.scenes.filter { it.id != null }) { scene -> SceneRow(scene) }
        }
    }
}

@Composable
private fun SceneRow(scene: Scene) {
    Row(
        GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            GlanceModifier.fillMaxWidth().height(32.dp)
                .background(GlanceTheme.colors.secondaryContainer).cornerRadius(10.dp)
                .padding(horizontal = 10.dp)
                .clickable(actionRunCallback<StartSceneAction>(actionParametersOf(SceneIdKey to scene.id!!))),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                scene.name ?: "Scene",
                style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 13.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ActiveContent(data: WidgetData.Active, size: WidgetSize) {
    val layout = data.layouts[size]
    Column(GlanceModifier.fillMaxSize()) {
        Header(data.scene.name ?: data.hubName, data.scene.id)
        if (layout == null) {
            Message("No buttons yet. Open this scene in Equilibrium and choose Edit widget layout.")
        } else {
            Column(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                repeat(size.rows) { y ->
                    Row(GlanceModifier.padding(top = if (y == 0) 0.dp else GAP)) {
                        repeat(size.columns) { x ->
                            Box(GlanceModifier.padding(start = if (x == 0) 0.dp else GAP)) {
                                layout.slotAt(x, y)?.let { SlotButton(it, data) } ?: Spacer(GlanceModifier.size(CELL))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotButton(slot: Slot, data: WidgetData.Active) {
    val image = slot.iconId?.let(data.images::get) ?: slot.symbol?.let(data.symbols::get)
    val commandId = slot.commandId
    val modifier = GlanceModifier.size(CELL).background(GlanceTheme.colors.secondaryContainer).cornerRadius(10.dp)
        .let { if (commandId != null) it.clickable(actionRunCallback<SendCommandAction>(actionParametersOf(CommandIdKey to commandId))) else it }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (image != null) {
            Image(
                ImageProvider(image),
                slot.label,
                GlanceModifier.size(22.dp),
                colorFilter = if (slot.iconId == null) ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer) else null,
            )
        } else {
            Text(
                slot.label ?: "•",
                style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 11.sp),
                maxLines = 2,
            )
        }
    }
}
