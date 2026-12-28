# 天气（ZenKit Weather）

ZenKit 套件中的 Android 原生天气 App：全中文界面、无 GMS / Google 服务 / Firebase / 广告 / 统计，不依赖付费数据源。首版为 MVP，覆盖当前天气、24 小时与 7 天预报、内置中国城市搜索与切换、手动刷新和本地缓存。

## 功能范围（MVP）

- **当前天气**：温度、天气状况、体感温度、湿度、风向风力（中文方位 + 蒲福风级）、降水量、气压、紫外线、日出日落。
- **预报**：未来 24 小时逐小时预报（温度、天气图标、降水概率）；未来 7 天逐日预报（最高/最低温度条、降水概率、天气图标与中文文案）。
- **城市**：内置 100 个中国城市（含直辖市、省会、主要地级市、港澳台），含经纬度与拼音；支持中文名、全拼、拼音首字母、省份检索；城市可添加、切换、删除（至少保留一个）。
- **刷新与缓存**：顶部「刷新」强制拉取最新数据；打开 App 时 30 分钟内直接读缓存。请求失败时回退到该城市的旧缓存并在顶部横幅提示原因；没有缓存时显示错误页与「重试」按钮。
- **数据存储**：Room 缓存每个城市的最近一次天气快照（`weather_cache` 表）；DataStore Preferences 保存已添加城市列表与当前选中城市。
- **界面**：Jetpack Compose + Material3，复用共享库 `com.zenkit:common` 的 `ZenKitTheme`（暖灰 / 橙色）与 Shape；天气图标全部由 Compose Canvas 绘制，不引入图标库或位图资源；跟随系统深色模式。

## 数据来源与合规

- 天气数据来自 [Open-Meteo](https://open-meteo.com/) 免费预报接口：`GET https://api.open-meteo.com/v1/forecast`，无需 API key。
- 2026-12 实测确认参数与响应字段（见 `OpenMeteoApi.kt`、`OpenMeteoParser.kt`）：
  - `current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m,wind_direction_10m,surface_pressure`
  - `hourly=temperature_2m,weather_code,precipitation_probability,is_day`
  - `daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max,sunrise,sunset,uv_index_max`
  - `timezone=auto`、`forecast_days=7`、`temperature_unit=celsius`、`wind_speed_unit=kmh`、`precipitation_unit=mm`、`timeformat=iso8601`
- 遵守 Open-Meteo 非商业使用条款：仅非商业用途、不绕过限流，遵守免费额度的调用频率限制（每天 < 10,000 次、每小时 < 5,000 次、每分钟 < 600 次）。App 内和本 README 均保留 CC BY 4.0 署名：「天气数据由 Open-Meteo 提供（CC BY 4.0，非商业使用）」。
- 如后续商业化或需要更高额度，应改用 Open-Meteo 付费订阅或替换为其他数据源——代码已通过 `WeatherApi` / `WeatherRepository` 接口解耦，替换实现即可。
- 天气码（WMO `weather_code`）到中文文案与图标的映射在 `domain/mapping/WeatherCodeMapper.kt`。

## 工程结构

```text
app/src/main/kotlin/com/zenkit/weather/
  WeatherApplication.kt / AppContainer.kt   手动依赖注入（Room、DataStore、API、仓库）
  MainActivity.kt                           单 Activity + Compose
  domain/
    model/        City、CurrentWeather、HourlyPoint、DailyPoint、WeatherSnapshot
    city/         CityCatalog（内置城市）、CitySearch（检索）、CitySelection（选择状态纯函数）
    mapping/      WeatherCodeMapper、WindFormatter、TemperatureFormatter、TimeLabels
    weather/      WeatherSlices（截取未来 24 小时、今日预报）
  data/
    remote/       WeatherApi 接口、OpenMeteoApi、OpenMeteoParser、HttpTransport（HttpURLConnection）
    local/        Room 实体/DAO/数据库、WeatherSnapshotJson、RoomWeatherCacheStore、CityPreferences（DataStore）
    WeatherRepository.kt / OpenMeteoWeatherRepository.kt / WeatherErrors.kt
  ui/
    WeatherViewModel.kt / WeatherUiState.kt
    component/WeatherIcons.kt（Canvas 天气图标）
    screen/WeatherScreen.kt、CityManagerScreen.kt
app/src/test/java/com/zenkit/weather/       纯 Kotlin 单元测试
```

## 构建与测试

环境：JDK 17+、Android SDK（compileSdk / targetSdk 36、minSdk 26）、Kotlin 2.4.21、AGP 9.4.1、Gradle 9.8.2。

```bash
# 单元测试
./gradlew :app:testDebugUnitTest -PzenkitCommonPath=F:/code/h1s97x/zenkit-common

# 构建 Debug APK
./gradlew :app:assembleDebug -PzenkitCommonPath=F:/code/h1s97x/zenkit-common
```

`-PzenkitCommonPath` 指向本地 `zenkit-common` 仓库，通过 Gradle `includeBuild` 组合构建（不修改共享库）。

## 单元测试覆盖

- `WeatherCodeMapperTest`：WMO 天气码 → 中文文案与图标，未知码兜底。
- `WindFormatterTest`：风向角度 → 中文方位、km/h → 蒲福风级边界。
- `TemperatureFormatterTest`：温度取整显示、一位小数、紫外线等级。
- `TimeLabelsTest`：今天/明天/周X、现在/N时、时间格式化。
- `WeatherSlicesTest`：未来 24 小时截取、今日预报选择。
- `CityCatalogTest` / `CitySearchTest` / `CitySelectionTest`：内置城市完整性、中文/拼音/首字母/省份检索、添加/切换/删除规则、存储编解码。
- `OpenMeteoParserTest` / `OpenMeteoApiTest`：真实结构响应解析、可空字段、错误响应、请求 URL 参数。
- `WeatherSnapshotJsonTest`：缓存 JSON 编解码往返。
- `OpenMeteoWeatherRepositoryTest` / `WeatherErrorsTest`：缓存命中、过期刷新、强制刷新、失败回退旧缓存、无缓存失败、异常中文提示。

## 尚未实现 / 后续计划

- 定位当前城市（需要定位权限；首版坚持零权限，仅用内置城市）。
- 空气质量（AQI）、天气预警、分钟级降水、生活指数。
- 在线城市搜索（Open-Meteo Geocoding 或国内数据源）与行政区划补全。
- 桌面小组件、常驻通知、定时后台刷新（WorkManager）。
- 数据源限流/重试退避与多数据源切换。
- 英文及其他语言资源（当前默认 `values/strings.xml` 为简体中文）。

## 相关仓库

- 共享设计库：`zenkit-common`（`com.zenkit:common`，本次未修改）
- 工程模板参考：`clock`（ZenKit Clock）
