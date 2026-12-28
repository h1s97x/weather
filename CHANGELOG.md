# Changelog

All notable changes to ZenKit Weather will be documented in this file.

The format is based on Keep a Changelog.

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
