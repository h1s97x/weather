package com.zenkit.weather.data.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.zenkit.weather.AppContainer
import com.zenkit.weather.MainActivity
import com.zenkit.weather.R
import com.zenkit.weather.data.WeatherResult
import com.zenkit.weather.domain.model.WeatherSettings
import com.zenkit.weather.domain.model.WeatherSnapshot
import com.zenkit.weather.text.AndroidWeatherTexts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.firstOrNull

/**
 * 桌面小组件的视图刷新：把 [WeatherWidgetFormatter] 生成的文案写入 RemoteViews，并绑定点击回到首页。
 * 没有放置小组件时所有入口都会直接返回，避免无谓的数据读取与刷新。
 */
object WeatherWidgetUpdater {

    /** 应用内已拿到当前城市快照时调用，同步所有已放置的小组件。 */
    fun updateAll(
        context: Context,
        cityName: String,
        snapshot: WeatherSnapshot,
        settings: WeatherSettings,
    ) {
        val appContext = context.applicationContext
        val target = resolveTarget(appContext) ?: return
        val content = WeatherWidgetFormatter.build(cityName, snapshot, settings, AndroidWeatherTexts(appContext))
        updateIds(target.first, target.second, buildViews(appContext, content))
    }

    /** 显示占位文案（正在加载 / 暂无数据 / 未选择城市）。 */
    fun showMessage(context: Context, message: String) {
        val appContext = context.applicationContext
        val target = resolveTarget(appContext) ?: return
        updateIds(
            target.first,
            target.second,
            buildViews(appContext, WeatherWidgetFormatter.placeholder(null, message)),
        )
    }

    /**
     * 小组件自行取数：读取当前选中城市，按仓库缓存策略取天气（缓存有效直接命中，过期或缺失才联网），
     * 再把结果写入所有已放置的小组件；设置读取或取数失败时显示占位文案而不是抛异常。
     */
    suspend fun refreshWidgets(context: Context, container: AppContainer) {
        val appContext = context.applicationContext
        val target = resolveTarget(appContext) ?: return
        val city = try {
            container.cityPreferences.state.firstOrNull()?.selectedCity
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        if (city == null) {
            updateIds(
                target.first,
                target.second,
                buildViews(appContext, WeatherWidgetFormatter.placeholder(null, appContext.getString(R.string.widget_empty_city))),
            )
            return
        }
        val settings = try {
            container.settingsPreferences.settings.firstOrNull()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        } ?: WeatherSettings()
        val result = try {
            container.weatherRepository.getWeather(city, forceRefresh = false)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
        val content = when (result) {
            is WeatherResult.Success -> WeatherWidgetFormatter.build(city.name, result.snapshot, settings, AndroidWeatherTexts(appContext))
            else -> WeatherWidgetFormatter.placeholder(city.name, appContext.getString(R.string.widget_unavailable))
        }
        updateIds(target.first, target.second, buildViews(appContext, content))
    }

    private fun resolveTarget(appContext: Context): Pair<AppWidgetManager, IntArray>? {
        val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return null
        val ids = runCatching {
            manager.getAppWidgetIds(ComponentName(appContext, WeatherWidgetProvider::class.java))
        }.getOrNull() ?: return null
        if (ids.isEmpty()) return null
        return manager to ids
    }

    private fun updateIds(manager: AppWidgetManager, ids: IntArray, views: RemoteViews) {
        runCatching { manager.updateAppWidget(ids, views) }
    }

    private fun buildViews(context: Context, content: WeatherWidgetContent): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_weather)
        views.setTextViewText(R.id.widget_city, content.cityName)
        views.setTextViewText(R.id.widget_temp, content.temperature)
        views.setTextViewText(R.id.widget_condition, content.condition)
        views.setTextViewText(R.id.widget_range, content.range)
        views.setTextViewText(R.id.widget_detail, content.detail)
        views.setViewVisibility(R.id.widget_detail, if (content.detail.isEmpty()) View.GONE else View.VISIBLE)
        views.setOnClickPendingIntent(R.id.widget_root, launchPendingIntent(context))
        return views
    }

    private fun launchPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
