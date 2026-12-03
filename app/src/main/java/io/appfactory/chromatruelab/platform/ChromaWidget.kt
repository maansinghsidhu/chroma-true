package io.appfactory.chromatruelab.platform

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteException
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.appfactory.chromatruelab.MainActivity
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.data.local.ChromaDatabase
import io.appfactory.chromatruelab.data.local.SwatchEntity
import io.appfactory.chromatruelab.data.preferences.ChromaPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Resizable Jetpack Glance widget showing pinned ChromaTrue swatches,
 * room white-balance calibration state, and 1-tap camera launch.
 */
class ChromaWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val locCtx = AppLocaleManager.wrapContext(context)
        val (swatches, calLabel) =
            withContext(Dispatchers.IO) {
                try {
                    val dao = ChromaDatabase.getInstance(context).swatchDao()
                    val prefs = ChromaPreferencesRepository(context).getSettingsSync()
                    val cal = prefs.calibration
                    val label =
                        if (cal.isCalibrated) {
                            locCtx.getString(R.string.cal_d65_format, cal.estimatedCctKelvin)
                        } else {
                            locCtx.getString(R.string.cal_auto_awb)
                        }
                    dao.getPinnedSwatchesSync(4) to label
                } catch (e: CancellationException) {
                    throw e
                } catch (_: SQLiteException) {
                    emptyList<SwatchEntity>() to locCtx.getString(R.string.cal_auto_awb)
                } catch (_: IOException) {
                    emptyList<SwatchEntity>() to locCtx.getString(R.string.cal_auto_awb)
                } catch (_: IllegalStateException) {
                    emptyList<SwatchEntity>() to locCtx.getString(R.string.cal_auto_awb)
                }
            }
        val launchIntent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_LAUNCH_MODE, MainActivity.MODE_LOUPE)
            }
        provideContent {
            GlanceTheme {
                WidgetBody(
                    appTitle = locCtx.getString(R.string.app_name),
                    identifyLabel = locCtx.getString(R.string.widget_identify_color),
                    emptyHint = locCtx.getString(R.string.widget_empty_hint),
                    swatches = swatches,
                    calibrationLabel = calLabel,
                    launchIntent = launchIntent,
                )
            }
        }
    }
}

@Composable
private fun WidgetBody(
    appTitle: String,
    identifyLabel: String,
    emptyHint: String,
    swatches: List<SwatchEntity>,
    calibrationLabel: String,
    launchIntent: Intent,
) {
    val bg = ColorProvider(Color(0xFF1E1E20))
    val cardBg = ColorProvider(Color(0xFF2B2B30))
    val ink = ColorProvider(Color(0xFFF4F4F2))
    val muted = ColorProvider(Color(0xFFC2C2C8))
    val accent = ColorProvider(Color(0xFF78A9FF))

    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(bg)
            .cornerRadius(18.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(launchIntent)),
        verticalAlignment = Alignment.Top,
    ) {
        WidgetHeader(
            appTitle = appTitle,
            calibrationLabel = calibrationLabel,
            ink = ink,
            cardBg = cardBg,
            accent = accent,
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        if (swatches.isEmpty()) {
            WidgetEmptyCard(emptyHint = emptyHint, cardBg = cardBg, muted = muted)
        } else {
            WidgetSwatchesRow(swatches = swatches, cardBg = cardBg, ink = ink, muted = muted)
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = GlanceModifier.size(8.dp).background(accent).cornerRadius(4.dp)) {}
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = identifyLabel,
                style = TextStyle(color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun WidgetHeader(
    appTitle: String,
    calibrationLabel: String,
    ink: ColorProvider,
    cardBg: ColorProvider,
    accent: ColorProvider,
) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = appTitle,
            style = TextStyle(color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold),
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        Box(
            modifier = GlanceModifier.background(cardBg).cornerRadius(8.dp).padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(
                text = calibrationLabel,
                style = TextStyle(color = accent, fontSize = 10.sp, fontWeight = FontWeight.Medium),
            )
        }
    }
}

@Composable
private fun WidgetEmptyCard(
    emptyHint: String,
    cardBg: ColorProvider,
    muted: ColorProvider,
) {
    Box(
        modifier =
        GlanceModifier
            .fillMaxWidth()
            .background(cardBg)
            .cornerRadius(12.dp)
            .padding(10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = emptyHint,
            style = TextStyle(color = muted, fontSize = 12.sp),
        )
    }
}

@Composable
private fun WidgetSwatchesRow(
    swatches: List<SwatchEntity>,
    cardBg: ColorProvider,
    ink: ColorProvider,
    muted: ColorProvider,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        swatches.take(4).forEachIndexed { idx, swatch ->
            if (idx > 0) Spacer(modifier = GlanceModifier.width(6.dp))
            Column(
                modifier = GlanceModifier.defaultWeight().background(cardBg).cornerRadius(10.dp).padding(6.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Box(
                    modifier =
                    GlanceModifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .background(ColorProvider(Color(swatch.calibratedArgb)))
                        .cornerRadius(6.dp),
                ) {}
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = swatch.hex,
                    style = TextStyle(color = ink, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                Text(
                    text = swatch.plainName,
                    style = TextStyle(color = muted, fontSize = 9.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

class ChromaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ChromaWidget()
}

object ChromaWidgetUpdater {
    suspend fun refreshAll(context: Context) {
        withContext(Dispatchers.IO) {
            try {
                ChromaWidget().updateAll(context.applicationContext)
            } catch (e: CancellationException) {
                throw e
            } catch (_: IllegalStateException) {
                // Safe no-op in headless/test hosts
            } catch (_: SQLiteException) {
                // Non-fatal database refresh guard
            } catch (_: IOException) {
                // Non-fatal storage refresh guard
            } catch (_: SecurityException) {
                // Non-fatal provider guard
            }
        }
    }
}
