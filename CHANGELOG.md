# Changelog

All notable changes to Weather will be documented in this file.

The format is based on Keep a Changelog.

## [0.0.6] - 2027-01-01

### Added

- CI pipeline and coverage gate: `.cnb.yml` adds a `main.pull_request` pipeline `pull-request-check` that runs unit tests, the debug build, ktlint and the Kover report / threshold check on PR create, reopen or source branch push without referencing secrets or syncing GitHub; the `main.push` `build-and-test` job also runs the Kover report and threshold tasks, while `sync-to-github` still runs only on `main.push`.
- Kover line coverage threshold: `app/build.gradle.kts` adds a `debug` variant verify rule requiring at least 28% line coverage (current baseline 32.09%, 2056 / 6407 lines); `koverVerifyDebug` fails below the threshold.

### Changed

- README gains a "CI 与覆盖率" section and `docs/ENGINEERING.md` / `TODO.md` are updated with the CI commands, coverage threshold and baseline data (43 test classes / 289 unit tests); no business behavior change, no new runtime dependency.
- 版本号步进至 `0.0.6`（`VERSION_NAME=0.0.6`，`VERSION_CODE=6`）。

## [0.0.5] - 2026-12-31

### Added

- Detailed metrics: `CurrentWeather` gains nullable `windGustKmh`, `dewPointC` and `cloudCoverPercent`; the Open-Meteo forecast request adds `wind_gusts_10m`, `dew_point_2m` and `cloud_cover`, parsing and snapshot cache JSON follow (old caches decode with nulls), and the metrics card adds dew point, wind gust (Beaufort or km/h, following the wind unit) and cloud cover tiles.
- Precipitation nowcast: the forecast request adds `minutely_15=precipitation,precipitation_probability`; `WeatherSnapshot.minutely` (parsed `MinutelyPoint` list, at most 8 future 15-minute steps) is cached optionally, and the new `PrecipNowcastCalculator` (0.1 mm threshold, peak-normalized bar levels) drives a "next 2 hours" card with an eight-bar chart and a trend summary (dry / starting in about N min / easing in about N min / likely continuing).
- Air quality forecast: the air quality request adds `hourly` (six pollutants, `forecast_days=3`); `AirQualityData.hourly` (`AirQualityHourlyPoint` list, cached optionally) feeds the new `AqiForecastCalculator`, which reports the next 24-hour China AQI peak with its clock time and the tomorrow calendar-day peak; the air quality card shows both lines when hourly data is available.
- New strings for all nine locales (3 metric labels, 4 nowcast summary keys, 1 nowcast card title, 2 AQI forecast patterns).
- Tests: new `PrecipNowcastTest` and `AqiForecastTest`, plus parser / cache / formatter cases; 289 unit tests in total, all passing.

### Changed

- 版本号步进至 `0.0.5`（`VERSION_NAME=0.0.5`，`VERSION_CODE=5`）。

## [0.0.4] - 2026-12-31

### Added

- Domain-layer text provider: `WeatherTextKey` enum (enum name equals the string resource name, with a Simplified Chinese fallback), the `WeatherTexts` interface, `DefaultWeatherTexts` (pure JVM Chinese fallback), `AndroidWeatherTexts` (resolves the current language) and `rememberWeatherTexts()`; the new `WeatherTextKeyTest` checks enum / resource name parity, the Chinese fallback and placeholder parity across locales.
- Domain texts are now string resources for all nine locales (154 new keys, default strings 152 -> 306): weather condition names, AQI level names and advice, life index titles / conclusions / suggestions (7 kinds), time labels and weekdays, wind direction and Beaufort scale, UV level and day length, error and location messages, ongoing notification and home screen widget lines, plus the Beaufort option in settings.
- `TimeLabels.isCurrentHour` replaces the comparison against the "现在" literal, and location failures now carry a `WeatherTextKey` reason instead of a hardcoded message.

### Changed

- Domain calculators, formatters and the view model take an optional trailing `texts: WeatherTexts = DefaultWeatherTexts`, so the 262 existing Chinese unit-test assertions stay unchanged; 265 unit tests in total, all passing.
- 版本号步进至 `0.0.4`（`VERSION_NAME=0.0.4`，`VERSION_CODE=4`）。

## [0.0.3] - 2026-12-31

### Added

- Moon phase, moonrise and moonset: `DailyPoint` gains nullable `moonrise` / `moonset` / `moonPhase`, the Open-Meteo daily request adds `moonrise,moonset,moon_phase`, and parsing plus cached snapshot JSON follow (old caches without the fields still decode, out-of-range phase fractions are normalized to 0..1). New `MoonPhaseCalculator` (eight phase kinds, illuminated fraction, waxing / waning flag, `HH:mm` extraction), Canvas `MoonGlyph` and localized `moonPhaseName`; the sunrise / sunset card title now covers the moon as well and the card adds a moon row (phase icon, phase name, illuminated percentage, moonrise / moonset with `--` fallback), and the daily detail screen shows moonrise / moonset and the phase when available. Moon strings added for all nine locales.
- Per-pollutant sub-indexes: `ChinaAqi.readings()` returns each pollutant's IAQI, level name and level color in a fixed order, and the overall AQI now reuses that list (highest sub-index wins); the air quality card shows `IAQI <value>` under every pollutant, darkened on light cards for readability. `aqi_subindex` added for all nine locales.
- Tests: new `MoonPhaseTest` (phase kinds, boundaries, normalization, invalid input, clock extraction) plus parser / cache / AQI cases; 262 unit tests in total, all passing.

### Changed

- 版本号步进至 `0.0.3`（`VERSION_NAME=0.0.3`，`VERSION_CODE=3`）。

## [0.0.2] - 2026-12-30

### Added

- Design tokens and theme layer: `WeatherTheme.kt` (`WeatherColors`, `WeatherRadii`, `ProvideWeatherTheme`) with light and dark palettes, dark sky palettes in `SkyThemes`, night window background / theme resources (`values-night`), and `SkyBackdrop` animated drifting sky gradient.
- Motion toolkit `Motion.kt`: press-scale bounce (`bouncyClickable` / `rememberPressScale`), staggered card entrance (`RevealOnEnter`), rolling number text (`AnimatedValueText`), skeleton shimmer.
- Unified page chrome `ScreenChrome.kt` (glass back top bar, weather cards, section labels) and `ColorContrast.kt` WCAG luminance / contrast helpers.
- Page transitions between home and city manager / settings / daily detail (home scales down and dims behind sliding subpages), system bar icon appearance adapted per page and dark mode, edge-to-edge layout.
- `ColorContrastTest` covering WCAG luminance / contrast, channel darkening and automatic foreground selection for all six AQI level colors.
- HTTP retry with exponential backoff (`RetryingHttpTransport`): retries 429 / 5xx responses and IO failures, honors the `Retry-After` header (capped), fails fast on other 4xx responses, and is wired into the shared transport in `AppContainer`; unit tests cover backoff delays, rate limiting, non-retryable errors and cancellation.
- Periodic background cache refresh built on system `JobScheduler` (no extra dependency): `WeatherRefreshJobService`, `WeatherRefreshScheduler` and the testable `WeatherBackgroundRefresh` logic force-refresh every saved city's cached weather (including pinned / followed cities) in order about once an hour when a network is available and the battery is not low, continuing past per-city failures or stale-cache fallbacks, survive reboots (`RECEIVE_BOOT_COMPLETED`, `setPersisted(true)`) and skip when no city is saved; the scheduler replaces an outdated pending job whose constraints do not match the current ones, and after each run the home screen widget and ongoing notification are re-synced with the refreshed cache. Unit tests cover multi-city refresh order, partial failures, unexpected exceptions, duplicate ids, selected-city fallback, empty state, preference read failures and cancellation propagation.
- Optional ongoing weather notification (off by default): a new settings switch requests `POST_NOTIFICATIONS` on Android 13+, and `WeatherNotifier` keeps a low-importance status notification with the current city temperature, condition, today's high / low and feels-like temperature (formatted by the testable `WeatherNotificationFormatter` with the selected temperature unit); it updates with in-app weather refreshes and is removed immediately when the switch is turned off.
- Home screen app widget: `WeatherWidgetProvider` (with `goAsync()` and a 9-second timeout) and `WeatherWidgetUpdater` render the selected city temperature, condition, today's high / low and feels-like temperature into a resizable RemoteViews card (`widget_weather.xml`, `weather_widget_info.xml`) that opens the app on tap; it updates with in-app refreshes, JobScheduler background refreshes and the system ~30-minute AppWidget period, with plain text formatted by the testable `WeatherWidgetFormatter`.
- `TODO.md` with the verified / unverified checklist and backlog.
- `docs/manual-verification.md` with numbered on-device / emulator acceptance steps for the ongoing notification, home screen widget, background refresh and boot restore, error and stale-cache states, location permission, online search, light / dark visual review, motion and haptics, and accessibility.
- Preference-store unit tests: `CityPreferencesTest` and `SettingsPreferencesTest` drive the DataStore-backed city selection and settings flows through in-memory fakes, covering defaults, add / select / remove / pin, custom and location city replacement, normalization of corrupted stored ids, dropping custom cities that reuse builtin ids, unknown enum names, and IO-failure fallback.
- Localization: added string resources for Traditional Chinese, English, Japanese, Korean, Spanish, French, German and Russian (`values-zh-rTW`, `values-en`, `values-ja`, `values-ko`, `values-es`, `values-fr`, `values-de`, `values-ru`), each covering all 123 keys of the default Simplified Chinese `values/strings.xml` with identical format placeholders; added `res/xml/locales_config.xml` and `android:localeConfig` for per-app language selection on Android 13+, and a unit test (`StringResourcesLocalizationTest`) guarding key parity, placeholder parity and locale-config coverage. Domain-layer generated text (weather conditions, AQI levels and advice, life index advice, error messages and the "当前位置" city name) remains Simplified Chinese for now.
- Dynamic weather home screen: `SkyBackdrop` now renders mood-aware animated layers for clear day / clear night / partly cloudy / overcast / rain / snow / thunder / fog (rotating sun rays, twinkling stars, drifting cloud bands, rain streaks, snow flakes, lightning flash, fog bands), and `WeatherGlyph` gains optional animated drawing for the hero icon and forecast glyphs (ray sway, moon bob, cloud drift, falling drops / flakes, lightning flicker) while keeping the static draw path for other call sites.
- Hourly temperature / precipitation curve: `HourlyChart` (pure domain data: labels, temperature range, precipitation clamped to 0..100, interpolated "now" fraction and aligned tick indices) and `HourlyCurveChart` (Canvas smooth temperature line with gradient fill, precipitation bars, grid lines, six-hourly time ticks, dashed "now" line and current-temperature marker, reveal animation) shown above the hourly strip.
- 7-day temperature range bars: `DailyLineChart` now draws a per-day range bar (gradient from low to high color on a rounded track, normalized to the whole forecast range) alongside the existing high / low curves, with a `rangeTrackColor` parameter for theme integration.
- Local threshold weather alerts (off by default): pure Kotlin `WeatherAlertEvaluator` (rain: currently raining or precipitation probability ≥ 50% within the next 12 hours; heat: today's high ≥ 35°C; cold: today's low ≤ 0°C; air quality: China AQI > 100), `WeatherAlertPlanner` (per-city / per-kind cooldown 3 h rain, 12 h temperature, 6 h air quality, cancels alerts whose condition disappeared while keeping cooldown timestamps, preserves other cities), `AlertStateCodec`, `WeatherAlertStore`, `WeatherAlertNotifier` (separate `weather_alerts` channel, stable IDs per city and kind), and `WeatherAlertUpdater` (synchronizes saved cities, skips and clears when disabled or without notification permission). Wired into the existing hourly `JobScheduler` refresh and app foreground refreshes. Settings adds a "天气提醒" switch plus an Android 13+ notification permission hint with "授权通知" and "系统设置" actions, refreshing permission state on resume. Added alert and curve unit tests (`WeatherAlertEvaluatorTest`, `WeatherAlertPlannerTest`, `AlertStateCodecTest`, `HourlyChartTest`) and extended `SettingsPreferencesTest`.

### Changed

- 版本号步进至 `0.0.2`（`VERSION_NAME=0.0.2`，`VERSION_CODE=2`）。
- Home hero block reworked: large animated condition glyph beside the oversized current temperature, condition and high / low plus AQI pill, and a glass metrics card with feels-like temperature, humidity and wind (unit-aware) separated by dividers; sky background now receives the current weather mood and animated glyphs are used on the home hero.
- Notification settings now share one permission flow for ongoing notification and weather alerts: granting permission turns on the requested switch, denying keeps it off, and Android 13+ permission guidance stays visible until granted.
- Home screen visual polish: large temperature typography with glass card hierarchy, animated sky gradient transitions between cities / weather / day-night, smooth temperature rolling, spring-animated line/list toggle, line chart draw-in, AQI scale marker animation, press feedback and haptics on card buttons, pull-to-refresh haptic, skeleton loading and offline error state.
- City manager, settings and daily detail share the same palette, radii, typography, spacing and empty states; city cards animate on edit mode.
- Accessibility: 48dp touch targets for top-bar back, header overflow, daily line/list toggle and settings segmented options; `selectableGroup` with `Role.Tab` / `Role.RadioButton` semantics; content descriptions for overflow, search clear and FAB; home screen semantics hidden from screen readers while a subpage is open.
- Life index illustrations use a dimmed backdrop in dark mode.

### Fixed

- Open-Meteo parsing now tolerates `null` entries: hourly / daily rows missing a required field are skipped instead of failing the whole snapshot, and `null` optional fields in `current` fall back to safe defaults (apparent temperature falls back to temperature).
- `Retry-After` delay calculation no longer overflows for huge values (for example `Long.MAX_VALUE`): it caps at the configured max delay instead of wrapping negative and sleeping 0 ms; zero or negative values sleep nothing.
- Footer text on night-blue light sky palettes and every dark sky palette now uses higher opacity, keeping the attribution footer readable against the bottom gradient; theme unit tests guard sky and card text contrast in both modes.
- City selection normalization no longer throws when the set of valid city ids is empty; the existing selection is returned unchanged instead of crashing on an empty list.
- Ongoing notification and home screen widget now pick today's high / low by matching the current date instead of always using the first daily entry, which can be yesterday because the forecast request includes `past_days=1`; when the current date is absent they still fall back to the first entry.
- Wind formatting returns `--` for non-finite speed values instead of rendering `NaN km/h` or an overflowing km/h number, matching how the other unit formatters treat invalid input.
- City search with a zero or negative limit now returns an empty list instead of throwing `IllegalArgumentException` from `take`.
- Nearest-city lookup returns `null` for non-finite coordinates instead of picking an arbitrary city, and the UV level label returns `--` for non-finite index values instead of "极高".
- The "当前位置" city created from the device location now shows `靠近<nearest city name>` (for example `靠近杭州`) as its province instead of the raw `City` data-class string (`靠近City(id=..., name=..., ...)`), so city cards and settings stay readable; the construction moved into the testable `CurrentLocationCity` helper with unit tests.
- Ongoing notification now refreshes immediately when the temperature unit changes (it previously waited for the next weather refresh, unlike the home screen widget) and is re-synced by the hourly background refresh job through `WeatherNotificationUpdater`; when the switch is off or no snapshot is available the stale notification is removed. The on-device checklist was updated accordingly.
- Non-finite numbers (for example `1e400` parsing to infinity) from the forecast, air-quality or geocoding APIs are now treated as missing instead of leaking into snapshots and city lists: affected hourly / daily rows are skipped, optional current fields and pollutant values become `null`, an invalid current temperature is rejected as a data error, and geocoding or cached custom cities with non-finite coordinates are ignored; cached snapshot JSON also decodes non-finite numbers as `null`.
- Hourly "现在" tile now uses the live current condition glyph and day/night flag, no longer showing a night icon before sunrise when the current condition is daytime.
- AQI number color on light cards is darkened by luminance via `ColorContrast`, and the level badge automatically picks dark or white text.
- City card gradient ends in a deeper blend of the palette mid tone with a bottom scrim, keeping white info text readable on light daytime palettes.
- "关于天气" in the home overflow menu now opens settings scrolled directly to the About section instead of the top of the page.
- Taps on blank areas of a subpage (city manager / settings / daily detail) no longer pass through to buttons on the home screen kept behind the stacked transition.

## [0.0.1] - 2026-12-29

### 变更

- 套件统一发布：版本号统一为 `0.0.1`（`VERSION_NAME=0.0.1`，`VERSION_CODE=1`），与 ZenKit 其余 App 对齐。
- 包名 / `applicationId` 未改动，功能与代码逻辑无变更。

## [0.2.0] - 2026-12-28

### Added

- v2 home screen aligned with OPPO ColorOS 17 Weather: sky gradient background by weather and day/night, top-left city name, top-right overflow menu.
- Huge current temperature with summary line (condition, low / high, AQI level), update time and cache marker.
- Life advice carousel computed by local rules: dressing (with illustration), sunscreen, cold risk, car wash, sport, fishing, allergy.
- Hourly strip with weather icons, temperatures, precipitation probability and sunrise / sunset markers at their times.
- Multi-day forecast card with dual-line chart (yesterday dashed), list toggle and a full daily detail screen.
- Air quality card (China AQI computed locally from Open-Meteo pollutants, level, advice, segmented bar, pollutant grid) backed by the Open-Meteo Air Quality API.
- Metrics grid (UV, apparent temperature, humidity, wind, pressure, visibility, precipitation, precipitation probability) and sunrise/sunset card with day-length progress bar.
- Pull-to-refresh, attribution footer and v1-compatible cache JSON with visibility and air quality.
- City manager v2: weather-gradient city cards with temperature, condition and AQI / cold-index sub info; edit mode with pin (关注/置顶) and delete; FAB focusing search.
- Online Chinese city search via Open-Meteo Geocoding API (debounced), merged with the existing 100 built-in cities and pinyin search; custom cities persist in DataStore.
- Settings screen: global persisted units (℃/℉, Beaufort / km/h, km / mile, pressure hPa), optional current-location city via system `LocationManager` (no GMS) with nearest-city naming, About and Privacy pages stating Open-Meteo as the data source.
- Location permission in manifest (requested only on user action).
- Unified ZenKit v1 launcher icon: adaptive foreground / background layers from `zenkit-app-icons` (`mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`), density-bucketed PNG layers and legacy `ic_launcher` / `ic_launcher_round` fallbacks.
- Unit tests for unit formatting, China AQI, sun cycle, hourly strip, life index rules, air quality and geocoding APIs, custom city JSON, repository air-quality merge / fallback and pin operation (126 tests total).

## [0.1.0] - MVP

### Added

- Android-native weather MVP scaffold (Kotlin 2.4.21, Compose, Material3, AGP 9.4.1, Gradle 9.8.2, Room, DataStore).
- Open-Meteo forecast integration behind `WeatherApi` / `WeatherRepository` interfaces.
- Built-in Chinese city catalog with search by Chinese name, pinyin, initials and province.
- Current weather, 24-hour and 7-day forecast screens in Simplified Chinese, Canvas-drawn weather icons.
- Room weather cache and DataStore city preferences with stale-cache fallback.
- Pure Kotlin unit tests for mappings, city search/selection, JSON parsing and repository cache policy.
