# Changelog

All notable changes to ZenKit Weather will be documented in this file.

The format is based on Keep a Changelog.

## [Unreleased]

### Added

- Android-native weather MVP scaffold (Kotlin 2.4.21, Compose, Material3, AGP 9.4.1, Gradle 9.8.2, Room, DataStore).
- Open-Meteo forecast integration behind `WeatherApi` / `WeatherRepository` interfaces.
- Built-in Chinese city catalog with search by Chinese name, pinyin, initials and province.
- Current weather, 24-hour and 7-day forecast screens in Simplified Chinese, Canvas-drawn weather icons.
- Room weather cache and DataStore city preferences with stale-cache fallback.
- Pure Kotlin unit tests for mappings, city search/selection, JSON parsing and repository cache policy.
