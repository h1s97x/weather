# 天气（ZenKit Weather）

ZenKit 套件中的 Android 原生天气 App：全中文界面、无 GMS / Google 服务 / Firebase / 广告 / 统计 / 账号，不依赖付费数据源。界面布局对标 OPPO ColorOS 17 系统「天气」，当前版本 v0.2.0（v2）。

## 功能

### 主页

- **天空渐变背景**：按天气状况与昼夜切换配色（晴 / 多云 / 阴 / 雨 / 雪 / 夜间）；左上城市名与省份，右上「⋯」菜单（城市管理、设置、刷新、关于天气）。
- **当前天气**：超大温度数字 + 天气图标，下方一行概览（例如「晴 -5° / 3° 空气轻度污染 102」），再下方显示更新时间；使用缓存时标注「缓存数据」。
- **生活建议卡**（横向滑动）：本地规则计算 7 项生活指数——穿衣（含衣服插画）、防晒、感冒、洗车、运动、钓鱼、过敏，每项含短结论与文案。
- **逐小时预报条**：现在 + 未来 23 小时（天气图标 + 温度 + 降水概率），在对应时刻插入**日出 / 日落**标记。
- **多日预报卡**（8 天，含昨天）：默认「折线」视图——最高 / 最低温双折线 + 天气图标 + 温度数字，**昨天的线段以虚线淡化显示**；可切换「列表」视图；「查看详情 ›」进入多日详情页（每天含天气、降水概率、温度区间条、最大风速、紫外线、日出日落）。
- **空气质量卡**：AQI 数值 + 等级（优 / 良 / 轻度污染 / 中度污染 / 重度污染 / 严重污染）+ 首要污染物 + 建议文案 + 彩色分段进度条 + 6 项污染物浓度（PM2.5、PM10、O₃、NO₂、SO₂、CO）。AQI 依据中国 HJ 633-2012 的 IAQI 分段线性公式由污染物浓度本地计算，缺浓度时回退到 Open-Meteo 的 `us_aqi` / `european_aqi`。
- **详细指标网格**：紫外线、体感温度、湿度、风向风力、气压、能见度、降水量、降水概率。
- **日出日落卡**：日出 / 日落时间、昼长、白天进度条（日出前为 0、日落后为满）。
- **下拉刷新** 与底部更新时间、数据署名。

### 城市管理页

- 城市卡片使用该城市当前天气对应的渐变底色：城市名、关注 / 定位标记、当前温度大字、天气状况、副信息（有 AQI 显示「空气X N」，否则显示感冒指数）。
- 顶部搜索框 + 右上「编辑 / 完成」入口 + 右下「+」按钮（清空搜索并聚焦搜索框）。
- 搜索：保留 **100 个内置中国城市** 与中文名 / 全拼 / 首字母 / 省份检索；同时调用 **Open-Meteo Geocoding API** 在线中文搜索（带 500ms 防抖，结果自动去重已在内置结果中的城市），可直接添加并切换到新城市。
- 编辑模式：删除（至少保留一个城市）、置顶 / 关注（移到列表首位）。
- 每个城市的天气快照在 Room 中独立缓存；切换城市后主页随之更新。

### 设置页

- **单位**（全局生效并持久化到 DataStore）：温度 ℃ / ℉、风力蒲福风级 / km/h、能见度 km / mile；气压固定 hPa。
- **定位城市**（可选功能，已实现）：通过系统 `LocationManager` 获取当前位置（无 GMS 依赖），点击「使用当前位置」时才申请定位权限；成功后以「当前位置」城市添加并显示「靠近 XX」的最近城市；也可直接解析为城市。可在设置页一键定位并添加。
- **关于天气**：应用名称、版本、数据来源（Open-Meteo 天气预报 / 空气质量 / 地理编码）、免责声明（天气数据来自 Open-Meteo，仅供参考）。
- **隐私说明**：无账号、无广告、无统计；仅在点击「使用当前位置」时申请定位权限；所有城市与设置仅保存在本机。
- 不包含 OPPO 合规类页面（如「用户体验改进计划」「第三方信息共享清单」）。

### 明确未做（v2 范围之外）

- 天气地图（雷达降水、台风路径、晚霞、潮汐图）；其中**潮汐**因无合适的免费数据源未实现。
- 央视天气预报视频、语音播报、天气预警推送、城市提醒通知。

## 数据来源与合规

- **天气预报**：[Open-Meteo Forecast API](https://open-meteo.com/en/docs) `GET https://api.open-meteo.com/v1/forecast`，无需 API key。
  - `current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m,wind_direction_10m,surface_pressure,visibility`
  - `hourly=temperature_2m,weather_code,precipitation_probability,is_day`
  - `daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max,sunrise,sunset,uv_index_max`
  - `past_days=1`（用于多日折线图的「昨天」虚线）、`timezone=auto`、`forecast_days=7`、`temperature_unit=celsius`、`wind_speed_unit=kmh`、`precipitation_unit=mm`、`timeformat=iso8601`。
- **空气质量**：[Open-Meteo Air Quality API](https://open-meteo.com/en/docs/air-quality-api) `GET https://air-quality-api.open-meteo.com/v1/air-quality`，`current=pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone,us_aqi,european_aqi&timezone=auto`。空气质量请求失败不影响天气预报，刷新时若空气质量失败则沿用缓存中的旧 AQI。
- **城市搜索**：[Open-Meteo Geocoding API](https://open-meteo.com/en/docs/geocoding-api) `GET https://geocoding-api.open-meteo.com/v1/search?name=…&count=10&language=zh&format=json`。
- 以上接口字段均于 2026-12 实测确认（见 `data/remote/OpenMeteo*.kt`）。所有请求设置连接 / 读取超时（`HttpTransport`）。
- **免责声明**：天气数据由 Open-Meteo 提供，**仅供参考**，不构成任何决策依据。
- 遵守 Open-Meteo 非商业使用条款：仅非商业用途、不绕过限流（每天 < 10,000 次、每小时 < 5,000 次、每分钟 < 600 次）。App 内页脚与关于页保留 CC BY 4.0 署名：「天气数据由 Open-Meteo 提供，仅供参考」「非商业使用 · CC BY 4.0」。
- 生活指数、中国 AQI、日出日落进度、蒲福风级等均为本地规则计算（`domain/life/LifeIndex.kt`、`domain/mapping/ChinaAqi.kt`、`domain/weather/SunCycle.kt`），不额外请求付费接口。
- 如后续商业化或需要更高额度，应改用 Open-Meteo 付费订阅或替换为其他数据源——代码已通过 `WeatherApi` / `AirQualityApi` / `GeocodingApi` / `WeatherRepository` 接口解耦。

## 权限

- `INTERNET`：请求天气、空气质量、城市搜索。
- `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION`：仅当用户在设置页主动点击「使用当前位置」时申请并使用（系统 `LocationManager`），拒绝后不影响其他功能，设置页仍可隐藏/不使用定位。

## 缓存与刷新策略

- 每个城市一份缓存（Room `weather_cache` 表，内容为 `WeatherSnapshotJson` 编码的快照，含能见度与空气质量；兼容 v1 旧缓存）。
- 默认缓存有效期为 **30 分钟**：有效期内打开 App 直接读缓存，不发网络请求。
- 下拉刷新 / 菜单「刷新」强制请求；预报与空气质量均失败但有旧缓存时回退旧缓存并横幅提示原因；无缓存时显示错误页与「重试」。
- DataStore Preferences：`weather_cities`（已选城市 id 顺序、当前选中城市、在线/定位添加的自定义城市 JSON）、`weather_settings`（单位偏好）。

## 工程结构

```text
app/src/main/kotlin/com/zenkit/weather/
  WeatherApplication.kt                     手动依赖注入（Room、DataStore、API、定位、仓库）
  MainActivity.kt                           单 Activity + Compose，rememberSaveable 页面切换
  domain/
    model/        City、WeatherModels（当前/逐小时/逐日/空气质量快照）、WeatherSettings（单位枚举）
    city/         CityCatalog（内置 100 城）、CitySearch、CitySelection、NearestCity、CityRegistry
    mapping/      WeatherCodeMapper、WindFormatter、TemperatureFormatter、UnitFormatter、TimeLabels、ChinaAqi
    weather/      WeatherSlices、HourlyStrip、SunCycle
    life/         LifeIndex（生活指数规则）
  data/
    remote/       WeatherApi/OpenMeteoApi、AirQualityApi/OpenMeteoAirQualityApi、GeocodingApi/OpenMeteoGeocodingApi、OpenMeteoParser、HttpTransport
    location/     LocationProvider、AndroidLocationProvider（系统 LocationManager）
    local/        Room 缓存、WeatherSnapshotJson、CityJson、CityPreferences、SettingsPreferences
    WeatherRepository.kt / OpenMeteoWeatherRepository.kt / WeatherErrors.kt
  ui/
    WeatherViewModel.kt / WeatherUiState.kt / SkyTheme.kt
    component/    WeatherIcons、LifeIllustrations、AqiBar、DailyLineChart（均为 Compose Canvas 绘制）
    screen/       WeatherScreen（主页）、DailyDetailScreen、CityManagerScreen、SettingsScreen
app/src/test/java/com/zenkit/weather/       纯 Kotlin 单元测试（126 个用例）
```

## 构建与测试

环境：JDK 17+、Android SDK（compileSdk / targetSdk 36、minSdk 26）、Kotlin 2.4.21、Compose、AGP 9.4.1、Gradle 9.8.2。

```bash
# 单元测试
./gradlew :app:testDebugUnitTest -PzenkitCommonPath=F:/code/h1s97x/zenkit-common

# 构建 Debug APK
./gradlew :app:assembleDebug -PzenkitCommonPath=F:/code/h1s97x/zenkit-common
```

`-PzenkitCommonPath` 指向本地 `zenkit-common` 仓库，通过 Gradle `includeBuild` 组合构建（不修改共享库）。

## 单元测试覆盖（126 个）

- `WeatherCodeMapperTest`：WMO 天气码 → 中文文案与图标，未知码兜底。
- `WindFormatterTest` / `UnitFormatterTest`：风向、蒲福风级边界；℃/℉、风力、能见度 km/mile、气压、降水量格式化。
- `ChinaAqiTest`：AQI 等级阈值、PM2.5/CO 等 IAQI 分段计算与封顶、首要污染物选取、us_aqi / european_aqi 回退。
- `TemperatureFormatterTest` / `TimeLabelsTest`：紫外线等级、今天/昨天/明天/周X、现在/N时。
- `WeatherSlicesTest` / `HourlyStripTest` / `SunCycleTest`：未来 24 小时截取、日出日落插入位置、昼长与白天进度（含跨午夜）。
- `LifeIndexCalculatorTest`：7 项生活指数顺序与规则分支（严寒/炎热/雷雨/缺 UV）。
- `CityCatalogTest` / `CitySearchTest` / `CitySelectionTest` / `CityRegistryTest` / `NearestCityTest`：内置城市完整性、中文/拼音/首字母/省份检索、添加/切换/删除/置顶规则、自定义城市注册表、最近城市与球面距离。
- `OpenMeteoParserTest` / `OpenMeteoApiTest` / `OpenMeteoAirQualityApiTest` / `OpenMeteoGeocodingApiTest`：真实结构响应解析、可空字段、错误响应、请求 URL 参数与中文编码。
- `CityJsonTest` / `WeatherSnapshotJsonTest`：自定义城市与缓存 JSON 编解码往返、v1 旧缓存兼容。
- `OpenMeteoWeatherRepositoryTest` / `WeatherErrorsTest`：缓存命中、过期刷新、强制刷新、空气质量合并与失败回退（沿用缓存旧 AQI）、失败回退旧缓存、无缓存失败、异常中文提示。

## 尚未实现 / 后续计划

- 潮汐指数（需要潮汐站数据，暂无免费数据源）。
- 天气预警、分钟级降水、天气地图（雷达 / 台风 / 晚霞）——本轮明确不做。
- 桌面小组件、常驻通知、定时后台刷新（WorkManager）。
- 数据源限流/重试退避与多数据源切换。
- 英文及其他语言资源（当前 `values/strings.xml` 为简体中文）。

## 相关仓库

- 共享设计库：`zenkit-common`（`com.zenkit:common`，本次未修改）
- 工程模板参考：`clock`（ZenKit Clock）
