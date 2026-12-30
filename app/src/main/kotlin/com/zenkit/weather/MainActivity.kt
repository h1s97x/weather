package com.zenkit.weather

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zenkit.common.designsystem.ZenKitTheme
import com.zenkit.weather.data.notification.WeatherAlertUpdater
import com.zenkit.weather.data.notification.WeatherNotifier
import com.zenkit.weather.data.widget.WeatherWidgetUpdater
import com.zenkit.weather.text.AndroidWeatherTexts
import com.zenkit.weather.ui.ProvideWeatherTheme
import com.zenkit.weather.ui.WeatherViewModel
import com.zenkit.weather.ui.screen.CityManagerScreen
import com.zenkit.weather.ui.screen.DailyDetailScreen
import com.zenkit.weather.ui.screen.SettingsScreen
import com.zenkit.weather.ui.screen.WeatherScreen
import com.zenkit.weather.ui.weatherColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class Screen {
    MAIN,
    CITIES,
    SETTINGS,
    DAILY,
}

private enum class NotificationPermissionAction {
    NONE,
    ONGOING,
    ALERTS,
    GUIDE,
}

private fun Context.hasNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as WeatherApplication).container
        setContent {
            val dark = isSystemInDarkTheme()
            ZenKitTheme(darkTheme = dark) {
                ProvideWeatherTheme(darkTheme = dark) {
                    WeatherApp(container, dark)
                }
            }
        }
    }
}

@Composable
private fun WeatherApp(container: AppContainer, dark: Boolean) {
    val viewModel: WeatherViewModel = viewModel(
        factory = WeatherViewModel.factory(
            repository = container.weatherRepository,
            cityPreferences = container.cityPreferences,
            settingsPreferences = container.settingsPreferences,
            geocodingApi = container.geocodingApi,
            locationProvider = container.locationProvider,
            texts = AndroidWeatherTexts(LocalContext.current.applicationContext),
        ),
    )
    val state by viewModel.uiState.collectAsState()
    var screen by rememberSaveable { mutableStateOf(Screen.MAIN) }
    // 从首页菜单“关于天气”进入设置时直接定位到“关于”分组
    var focusSettingsAbout by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.any { it }) {
            viewModel.fetchCurrentLocation()
        } else {
            viewModel.onLocationPermissionDenied()
        }
    }
    val requestLocation: () -> Unit = {
        val granted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.fetchCurrentLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    fun closeCities() {
        screen = Screen.MAIN
    }

    // 通知权限状态（Android 13+）：从系统设置返回时在 ON_RESUME 刷新
    var notificationsGranted by remember { mutableStateOf(context.hasNotificationPermission()) }
    var pendingNotificationAction by remember { mutableStateOf(NotificationPermissionAction.NONE) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = context.hasNotificationPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 常驻通知 / 天气提醒开关：Android 13+ 需先申请通知权限，授权后自动打开对应开关，拒绝则保持关闭
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsGranted = granted || context.hasNotificationPermission()
        val action = pendingNotificationAction
        pendingNotificationAction = NotificationPermissionAction.NONE
        when (action) {
            NotificationPermissionAction.ONGOING -> if (granted) viewModel.setOngoingNotification(true)
            NotificationPermissionAction.ALERTS -> if (granted) viewModel.setWeatherAlertsEnabled(true)
            NotificationPermissionAction.NONE, NotificationPermissionAction.GUIDE -> Unit
        }
    }
    val onOngoingNotificationChange: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            viewModel.setOngoingNotification(false)
        } else if (!context.hasNotificationPermission()) {
            pendingNotificationAction = NotificationPermissionAction.ONGOING
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setOngoingNotification(true)
        }
    }
    val onWeatherAlertsChange: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            viewModel.setWeatherAlertsEnabled(false)
        } else if (!context.hasNotificationPermission()) {
            pendingNotificationAction = NotificationPermissionAction.ALERTS
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setWeatherAlertsEnabled(true)
        }
    }
    val onRequestNotificationPermission: () -> Unit = {
        if (context.hasNotificationPermission()) {
            notificationsGranted = true
        } else {
            pendingNotificationAction = NotificationPermissionAction.GUIDE
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val onOpenNotificationSettings: () -> Unit = {
        val opened = runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }.isSuccess
        if (!opened) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}"),
                    ),
                )
            }
        }
    }

    // 本地阈值提醒：设置加载完成后，随开关、已添加城市与快照刷新在 IO 线程评估并同步通知
    LaunchedEffect(
        state.settingsLoaded,
        state.settings.weatherAlertsEnabled,
        state.selectedCity?.id,
        state.savedCities.map { it.id },
        state.snapshot?.fetchedAtMillis,
    ) {
        if (!state.settingsLoaded) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            WeatherAlertUpdater.sync(context, container)
        }
    }

    // 常驻通知内容随当前城市快照、开关与温度单位同步；关闭开关后立即移除
    LaunchedEffect(
        state.settings.ongoingNotification,
        state.settings.temperatureUnit,
        state.selectedCity?.id,
        state.snapshot?.fetchedAtMillis,
    ) {
        if (!state.settings.ongoingNotification) {
            WeatherNotifier.cancel(context)
        } else {
            val city = state.selectedCity
            val snapshot = state.snapshot
            if (city != null && snapshot != null) {
                WeatherNotifier.show(context, city.name, snapshot, state.settings)
            }
        }
    }

    // 桌面小组件跟随当前城市快照与温度单位更新；未放置小组件时 updateAll 直接返回
    LaunchedEffect(state.selectedCity?.id, state.snapshot?.fetchedAtMillis, state.settings.temperatureUnit) {
        val city = state.selectedCity ?: return@LaunchedEffect
        val snapshot = state.snapshot ?: return@LaunchedEffect
        val settings = state.settings
        withContext(Dispatchers.IO) {
            WeatherWidgetUpdater.updateAll(context, city.name, snapshot, settings)
        }
    }

    // 城市管理页退出动画结束后再清空搜索，避免列表内容在退场时闪变
    LaunchedEffect(screen) {
        if (screen != Screen.CITIES) {
            delay(380)
            viewModel.clearSearch()
        }
    }

    // 状态栏图标：主页是深色天空用浅色图标；子页面跟随页面背景
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = if (screen == Screen.MAIN) false else !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(weatherColors(dark).pageBackground),
    ) {
        // 主页始终保留在栈底：打开子页面时轻微缩小并变暗，形成层叠转场
        val mainScale by animateFloatAsState(
            targetValue = if (screen == Screen.MAIN) 1f else 0.94f,
            animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
            label = "mainScale",
        )
        val mainAlpha by animateFloatAsState(
            targetValue = if (screen == Screen.MAIN) 1f else 0.6f,
            animationSpec = tween(durationMillis = 300),
            label = "mainAlpha",
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = mainScale
                    scaleY = mainScale
                    alpha = mainAlpha
                }
                // 子页面打开时主页仍在栈底，对读屏隐藏其内容，避免焦点落到不可见页面
                .then(if (screen != Screen.MAIN) Modifier.clearAndSetSemantics {} else Modifier),
        ) {
            WeatherScreen(
                state = state,
                onRefresh = viewModel::refresh,
                onOpenCityManager = { screen = Screen.CITIES },
                onOpenSettings = {
                    focusSettingsAbout = false
                    screen = Screen.SETTINGS
                },
                onOpenAbout = {
                    focusSettingsAbout = true
                    screen = Screen.SETTINGS
                },
                onOpenDailyDetail = { screen = Screen.DAILY },
            )
        }

        val enter = slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(240))
        val exit = slideOutHorizontally(tween(300, easing = LinearOutSlowInEasing)) { it / 3 } + fadeOut(tween(200))
        // 子页面整屏消费空白处点按，避免点穿透到栈底仍在组合中的主页按钮
        val subpageModifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { } }

        AnimatedVisibility(
            visible = screen == Screen.CITIES,
            enter = enter,
            exit = exit,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = subpageModifier) {
                CityManagerScreen(
                    state = state,
                    onSelect = { cityId ->
                        viewModel.selectCity(cityId)
                        closeCities()
                    },
                    onAddAndSelect = { city ->
                        viewModel.addAndSelectCity(city)
                        closeCities()
                    },
                    onRemove = viewModel::removeCity,
                    onPin = viewModel::pinCity,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onClearSearch = viewModel::clearSearch,
                    onBack = { closeCities() },
                )
            }
        }

        AnimatedVisibility(
            visible = screen == Screen.SETTINGS,
            enter = enter,
            exit = exit,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = subpageModifier) {
                SettingsScreen(
                    state = state,
                    onTemperatureUnitChange = viewModel::setTemperatureUnit,
                    onWindUnitChange = viewModel::setWindUnit,
                    onVisibilityUnitChange = viewModel::setVisibilityUnit,
                    onUseCurrentLocation = requestLocation,
                    onOngoingNotificationChange = onOngoingNotificationChange,
                    onBack = { screen = Screen.MAIN },
                    focusAbout = focusSettingsAbout,
                    onFocusAboutHandled = { focusSettingsAbout = false },
                    notificationsPermissionGranted = notificationsGranted,
                    onWeatherAlertsChange = onWeatherAlertsChange,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                )
            }
        }

        AnimatedVisibility(
            visible = screen == Screen.DAILY,
            enter = enter,
            exit = exit,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = subpageModifier) {
                DailyDetailScreen(
                    snapshot = state.snapshot,
                    settings = state.settings,
                    onBack = { screen = Screen.MAIN },
                )
            }
        }
    }

    when (screen) {
        Screen.CITIES -> BackHandler { closeCities() }
        Screen.SETTINGS, Screen.DAILY -> BackHandler { screen = Screen.MAIN }
        Screen.MAIN -> Unit
    }
}
