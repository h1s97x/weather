# TODO

本文件记录 ZenKit Weather 的验证清单（已验证 / 未验证）与后续计划。每次迭代结束前同步更新。

## 验证环境

- 模拟器：`CnbPocket_API36`（`emulator-5554`，1080×2400 / density 420，Android API 36）
- 构建：`./gradlew :app:testDebugUnitTest :app:assembleDebug -PzenkitCommonPath=F:/code/h1s97x/zenkit-common`（不加 `--offline`，以免共享库或新依赖无法解析）
- 真机 / 模拟器验收步骤：见 [docs/manual-verification.md](docs/manual-verification.md)（常驻通知、桌面小组件、后台刷新与开机恢复、错误态与缓存回退、定位授权、在线搜索、深浅色视觉复核、动效与触感、适配与无障碍、ColorOS 17 真机）

## 未验清单（截至 2026-12-31）

> 以下「需人工 / 真机」项与通知 / 小组件 / 后台刷新等上机项已按操作顺序整理到 [docs/manual-verification.md](docs/manual-verification.md)，逐条照做并勾选即可。
>
> 2026-12-29 复核在共享主模拟器上进行到一半时，前台被其他会话切到相册并出现输入分发超时 ANR，之后未能继续，故浅色主页已复核，深色与子页面复核仍未完成。

### 界面截图（静态帧，浅色模式）

- [x] 主页顶部（城市名、温度、概览、生活指数）——本轮复核通过
- [x] 主页中段（逐小时、多日折线图、AQI 卡）——本轮复核通过
- [x] 主页底部（指标网格、日出日落、页脚）——本轮复核通过
- [x] 右上「⋯」菜单
- [x] 城市管理：列表、编辑模式、搜索结果（`shang`）
- [x] 设置页：单位分组、定位分组、关于 / 隐私分组
- [x] 多日预报切换「列表」视图

### 界面截图（静态帧，深色模式）

- [ ] 主页（上 / 中 / 下）
- [ ] 城市管理（含编辑模式）
- [ ] 设置页
- [ ] 多日详情页

### 本轮修复点复核

- [x] 「现在」小时格图标与当前实时天气 / 昼夜一致（主页顶部「现在」为太阳图标，与实时「晴」及昼间一致）
- [ ] 「关于天气」菜单直接定位到设置页「关于」分组
- [ ] 城市卡片底部白色信息文字在浅色天空色板下清晰
- [ ] 深色模式生活指数插画底板不再刺眼

### 无法仅靠截图验证（需人工 / 真机）

- [ ] 下拉刷新手势与指示器动画（截图只能采静态帧）
- [ ] 页面转场动画逐帧观感（主页缩小变暗 + 子页面滑入）
- [ ] 按压回弹、卡片入场错峰、开关滑块弹簧、折线图 / AQI 绘入动画
- [ ] 触感反馈（按压、分段切换、下拉刷新）
- [ ] 错误态：断网且无缓存时的错误页与「重试」；旧缓存横幅提示
- [ ] 定位授权流程：首次点击「使用当前位置」弹权限框、允许 / 拒绝后的提示
- [ ] 在线搜索真实网络结果与失败提示（离线构建仅验证过内置结果）
- [ ] 系统字体放大 / 小屏 / 横屏 / 折叠屏布局
- [ ] TalkBack 实际朗读（本轮只补齐了语义标注与代码检查）
- [ ] 真机 ColorOS 17 上的字体、动效与整机观感
- [ ] 常驻通知：Android 13+ 权限允许 / 拒绝流程、℉ 切换后刷新、关闭开关即移除（见 `docs/manual-verification.md` 第 1 节）
- [ ] 桌面小组件：添加 / 空态占位 / 点按回首页 / 缩放 / 随刷新更新（见第 2 节）
- [ ] 后台刷新与开机恢复：`dumpsys jobscheduler` 中存在 job `32327`（要求联网 `NETWORK_TYPE_ANY` 且 `batteryNotLow`）、添加多个城市后手动触发能刷新全部已添加城市缓存并同步常驻通知 / 桌面小组件、低电量或省电模式下延后执行、重启恢复、无城市跳过（见 `docs/manual-verification.md` 第 3 节）
- [ ] 深浅色视觉复核中夜间 / 深色模式页脚可读性（见第 7 节第 5 步）
- [ ] 多语言界面：切换系统语言为繁体中文 / 英语 / 日语 / 韩语 / 西班牙语 / 法语 / 德语 / 俄语（Android 13+ 也可用应用语言单独切换）后，检查首页、城市管理、设置、多日详情、桌面小组件与常驻通知的文案排版、截断与占位符显示；确认本地生成的文案已随语言切换（见 `docs/manual-verification.md` 第 11、16 节）
- [ ] 领域层文案资源化：切换语言后逐项核对天气状况、空气质量等级与建议、生活指数 7 项、时间标签、风向风级、紫外线等级、昼长、错误提示、定位提示、常驻通知与桌面小组件文案；确认「当前位置」名称需重新定位才更新、内置城市名与在线搜索结果仍为中文（见 `docs/manual-verification.md` 第 16 节）
- [ ] 动态天气首屏：晴昼 / 晴夜 / 多云 / 阴 / 雨 / 雪 / 雷 / 雾背景动效切换与图标动效、主信息卡（大字温度 + 玻璃指标卡）排版与深浅色可读性（见 `docs/manual-verification.md` 第 12 节）
- [ ] 逐小时曲线与 7 日气温范围条：24 小时温度曲线 / 降水柱、每 6 小时刻度、「现在」虚线与当前温度标记、数据与逐小时条一致；7 日范围条位置与高低温对应、昨天淡化与列表切换（见 `docs/manual-verification.md` 第 13 节）
- [ ] 天气提醒与通知权限引导：Android 13+ 开关 / 授权弹窗允许与拒绝、权限提示与「授权通知」「系统设置」入口、从系统设置返回刷新状态、降雨 / 高温 / 低温 / AQI 阈值触发、冷却期不重复、条件消失取消、关闭开关清除、后台任务触发检查、多语言通知文案（见 `docs/manual-verification.md` 第 14 节）
- [ ] 月相与污染物分指数：日出日落卡片的月相图标 / 名称 / 照亮比例 / 月出月落时刻、月出月落缺失时显示 `--`、逐日详情月相行、AQI 卡片各污染物 IAQI 数值与配色（见 `docs/manual-verification.md` 第 15 节）
- [ ] 详细指标新增项：阵风随风力单位切换蒲福风级 / km/h、露点随温度单位显示、云量百分比、缺测或旧缓存显示 `--`、多语言标签（见 `docs/manual-verification.md` 第 17 节）
- [ ] 未来 2 小时降水临近预报：卡片出现条件与顺序、8 根柱条高度归一化与摘要一致、「现在」与每隔一根的时刻标签、旧缓存或无 15 分钟数据时隐藏、多语言（见 `docs/manual-verification.md` 第 18 节）
- [ ] 空气质量预报：24 小时峰值与出现时刻、明日峰值、仅明日无数据时只显示一行、旧缓存无逐小时数据时隐藏、多语言（见 `docs/manual-verification.md` 第 19 节）

### 待排查问题

- [ ] 共享模拟器高负载时（load average 2.2–3.2，冷启动 7.5–10.9 s）出现 2 次「输入分发超时」ANR（等待 `FocusEvent(hasFocus=true)` 超过 5 s），同期前台被其他会话切到相册；需在低负载环境和真机上复核是否与 App 冷启动 / 恢复时主线程耗时有关。

## 工程化与 CI

- [x] CNB 流水线补齐：`main.push` 的 `build-and-test` 与新增的 `main.pull_request` 的 `pull-request-check` 均运行 `:app:testDebugUnitTest`、`:app:assembleDebug`、`:app:ktlintCheck`、`:app:koverXmlReportDebug`、`:app:koverVerifyDebug`；PR 作业不引用密钥、不同步 GitHub，`sync-to-github` 仍只在 `main.push` 执行。
- [x] Kover 行覆盖率门槛：`app/build.gradle.kts` 为 debug 变体配置 `minBound(28)`（基线 32.09%，2056 / 6407 行，留约 4.1 个百分点余量），`:app:koverVerifyDebug` 纳入 CI。
- [x] README 新增「CI 与覆盖率」章节，`docs/ENGINEERING.md` 同步 CI 命令、覆盖率门槛与基线数据。
- [ ] 在 CNB 服务端实际触发验证：下一次推送 `main` 的 `build-and-test`（含 Kover 报告与门槛）与 `sync-to-github`，以及向 `main` 提 PR 时的 `pull-request-check`（确认不引用密钥、不同步 GitHub，且 Docker 镜像内能正常解析并运行 Kover 0.9.11 与覆盖率门槛）。

## 后续计划

- 官方天气预警、天气地图（雷达 / 台风 / 晚霞）：未做。v2 范围之外；天气预警指官方预警推送（本地阈值提醒已在上方完成），预警推送与雷达 / 台风瓦片需要商用或付费数据源，现有 Open-Meteo 免费接口不提供预警与雷达 / 台风瓦片，缺可用免费数据源与地图 UI。更正：此前将「分钟级降水」列为需付费数据源有误，2026-12-31 实测 Open-Meteo 免费接口的 `minutely_15` 可用，已实现未来 2 小时 15 分钟降水临近预报（数值预报插值，非雷达回波外推），分钟级雷达降水回波仍未提供。
- 潮汐指数：未做。需要潮汐站数据，暂无免费无 Key 数据源，生活指数规则无法本地推算。
- 多数据源切换：未做。目前只有 Open-Meteo 一个免 Key 数据源；2026-12-29 实测其 `models` 参数可免 Key 取数，但单一模型字段不全（`ecmwf_ifs025` 缺能见度与紫外线，`cma_grapes_global` 只有逐小时、无逐日与降水概率），接入第二家（如 met.no）需新增整套解析与缺项降级策略，并与现有缓存 / 空气质量合并逻辑耦合，暂缓。
- 领域层文案资源化与更多语种：领域层文案已全部资源化（`WeatherTextKey` + `WeatherTexts` 提供者，默认字符串由 152 个增至 306 个并覆盖 9 个语种，单测仍以中文兜底断言）；剩余未本地化项：内置城市名（`CityCatalog`）与在线搜索结果（城市搜索接口固定 `language=zh`）、解析 / 缓存损坏等诊断类异常消息、「当前位置」城市名在定位时固化。继续扩展更多语种需先补齐上述数据来源的本地化。

## 已完成的纯代码待办（2026-12-29）

- [x] 数据源限流 / 重试退避：`RetryingHttpTransport` 对 429、5xx 与 IO 异常按指数退避重试，解析并封顶 `Retry-After`，其余 4xx 立即失败（`RetryingHttpTransportTest`）。
- [x] 定时后台刷新：系统 `JobScheduler` 约每小时刷新当前选中城市缓存，有网才执行、重启后恢复、无城市时跳过（因离线 Gradle 缓存无 WorkManager，未引入新依赖；`WeatherBackgroundRefreshTest`）。
- [x] 常驻通知：设置页新增「通知」分组开关（默认关闭），Android 13+ 开关时申请 `POST_NOTIFICATIONS`，通知栏低优先级常驻显示当前城市温度 / 天气 / 今日高低温 / 体感，随应用内刷新更新、关闭即移除；文案由 `WeatherNotificationFormatter` 生成并有单测覆盖。
- [x] 桌面小组件：`WeatherWidgetProvider` + `WeatherWidgetUpdater` 把当前选中城市的温度 / 天气 / 今日高低温 / 体感写入 RemoteViews（`res/layout/widget_weather.xml`、`res/xml/weather_widget_info.xml`），支持缩放、点按回首页，随应用内刷新、JobScheduler 后台刷新与系统约 30 分钟周期更新；文案由 `WeatherWidgetFormatter` 生成并有单测覆盖。
- 说明：以上策略性逻辑已由单测覆盖，但常驻通知的权限弹窗、通知栏展示与点击回首页，桌面小组件的桌面宿主渲染 / 缩放 / 点击跳转，以及真实排期触发与开机恢复仍需上机验证。

## 已完成的纯代码待办（2026-12-30 夜间轮次）

- [x] 天气解析容忍空值条目：Open-Meteo 逐小时 / 逐日条目缺必填字段或为 `null` 时跳过该条而不是整份解析失败，`current` 可选字段为 `null` 时回退默认值（`239d8f4`，`OpenMeteoParsersTest` / `WeatherSnapshotJsonTest` 覆盖）。
- [x] `Retry-After` 极大值溢出修复：超大数值（如 `Long.MAX_VALUE`）封顶到最大退避而不回绕成负数，零或负值不等待（`82f02da`，`RetryingHttpTransportTest` 覆盖）。
- [x] 夜间浅色天空色板与全部深色天空色板提高页脚不透明度，保证渐变末端「数据来源」可读；新增 `SkyThemeTest`、`WeatherThemeTest` 守护天空与卡片文字对比度（`cae90f7`）。
- [x] 城市选择归一化空集合保护：`CitySelectionOps.normalize` 在可用城市集合为空时原样返回，默认城市不可用时回退到排序后的首个有效城市（`78c7186`，`CitySelectionTest` 覆盖）。
- [x] 通知与小组件按「今天」取高低温：接口带 `past_days=1`，`daily` 第一条可能是昨天，原先通知正文与小组件今日高低温直接取第一条会显示昨天的数据；改为按 `current.time` 日期用 `WeatherSlices.today` 匹配，缺失时仍回退第一条（`WeatherNotificationFormatterTest` / `WeatherWidgetFormatterTest` 各补 2 项用例）。
- [x] 风速格式化非法值兜底：`UnitFormatter.formatWind` 对 `NaN` / 无穷大返回 `--`，不再输出 `NaN km/h` 或溢出的 km/h 数值（`UnitFormatterTest` 覆盖）。
- [x] 城市搜索与最近城市边界：`CitySearch.search` 在 `limit <= 0` 时返回空列表而不是让 `take` 抛 `IllegalArgumentException`；`NearestCity.find` 对 `NaN` / 无穷大坐标返回 `null` 而不是任取一个城市；`TemperatureFormatter.uvLevel` 对非法紫外线值返回 `--` 而不是「极高」（分别补单测）。
- [x] 偏好存储单测：新增 `CityPreferencesTest`（10 项，内存版 DataStore 假实现）覆盖默认选择、添加 / 切换 / 删除 / 置顶、自定义与定位城市替换、损坏存储 id 归一化、与内置 id 重名的自定义城市被丢弃、IO 失败回退默认值；`SettingsPreferencesTest`（4 项）覆盖默认单位、各项写入持久化、未知枚举名回退与 IO 失败回退。
- [x] 单测体检：新增 `RoomWeatherCacheStoreTest`（6 项：空缓存、往返与覆盖、按城市删除、损坏 JSON 视为无缓存、DAO 异常与取消透传），补齐 JSON 畸形条目、非对象空气质量与生活指数阈值边界用例；单测总数 210，全部通过。
- [x] 定位城市省份显示最近城市名：「当前位置」城市的省份原先拼成了整个 `City` 对象字符串（`靠近City(id=..., name=...)`），改为「靠近 + 最近城市名」（如「靠近杭州」），构造逻辑抽到 `CurrentLocationCity` 并补 2 项单测（有 / 无最近城市）；单测总数 212，全部通过。
- [x] 常驻通知与设置 / 后台刷新同步：切换温度单位时通知立即刷新（此前要等下一次天气刷新，与小组件不一致）；后台刷新任务完成后经 `WeatherNotificationUpdater` 同步通知，开关关闭或无可用快照时移除过期通知。验收步骤同步到 `docs/manual-verification.md` 第 1 节第 3、6 步。
- [x] 非有限数值过滤：预报 / 空气质量 / 地理编码解析与缓存解码统一把 `NaN` / 无穷大（如 `1e400`）视为缺失——逐小时 / 逐日条目跳过、可选字段与污染物置 `null`、当前温度非法直接报数据错误、坐标非有限的在线城市与缓存自定义城市被丢弃；补 4 项单测并扩展 2 项既有用例，单测总数 216，全部通过。

## 已完成的纯代码待办（2026-12-30 多语言与后台刷新轮次）

- [x] 多语言界面：按 `values/strings.xml` 补齐 8 个语种（`values-en`、`values-zh-rTW`、`values-ja`、`values-ko`、`values-es`、`values-fr`、`values-de`、`values-ru`），各 123 个 key 与默认语言一致；新增 `res/xml/locales_config.xml` 与 `android:localeConfig` 支持 Android 13+ 应用内语言选择；新增 `StringResourcesLocalizationTest` 校验 key、占位符与语言列表对齐。领域层文案仍为简体中文。
- [x] 后台定时刷新全部已关注 / 已添加城市：沿用现有 `JobScheduler` 方案（未引入 WorkManager），`WeatherBackgroundRefresh.refreshSavedCities()` 按已添加顺序逐个强制走网络刷新并写入缓存，单个城市失败或回退旧缓存不会中断其余城市，去重并回退到当前选中城市；`WeatherRefreshScheduler` 增加 `setRequiresBatteryNotLow(true)` 省电约束，检测到旧版本排期约束不一致时取消并重新排期；刷新完成后同步桌面小组件与常驻通知。新增 8 项多城市 / 取消透传 / 边界单测。
- 说明：后台刷新约束与多城市缓存更新、小组件 / 通知同步的真实排期表现仍需真机验证（见上方未验清单与 `docs/manual-verification.md` 第 3 节）。

## 已完成的纯代码待办（2026-12-30 动态首屏与本地提醒轮次）

- [x] 动态天气首屏：`SkyBackdrop` 按天气心情（晴昼 / 晴夜 / 多云 / 阴 / 雨 / 雪 / 雷 / 雾）绘制多层动画（旋转阳光、闪烁星星、云带、雨丝、雪花、闪电、雾带），`WeatherGlyph` 新增可选动效（阳光摆动、月亮浮动、云漂移、雨滴 / 雪花下落、闪电闪烁），首页主信息区重排为 86dp 动效图标 + 大字温度 + 天气状况 / 高低温 / AQI 胶囊，体感 / 湿度 / 风玻璃指标卡三栏展示。
- [x] 逐小时曲线与 7 日气温范围条：新增纯逻辑 `HourlyChart`（24 小时标签、温度范围、降水概率 0..100 裁剪、「现在」插值位置与对齐刻度）与 `HourlyCurveChart`（Canvas 温度平滑曲线 + 渐变填充、降水柱、每 6 小时刻度、当前时间虚线与温度标记、绘入动画）；`DailyLineChart` 增加每日气温范围条与轨道。
- [x] 本地阈值提醒：新增纯逻辑 `WeatherAlertEvaluator`（降雨、35°C 高温、0°C 低温、AQI > 100）、`WeatherAlertPlanner`（按城市 + 类型冷却：降雨 3 小时、高低温 12 小时、空气质量 6 小时；条件消失取消通知并保留冷却时间戳；保留其他城市状态）、`AlertStateCodec`、`WeatherAlertStore`、`WeatherAlertNotifier`（独立 `weather_alerts` 渠道与稳定通知 id）与 `WeatherAlertUpdater`（逐城市评估同步，关闭开关或无权限时清理）。接入现有 `JobScheduler` 后台刷新与前台刷新；设置页新增「天气提醒」开关与 Android 13+ 通知权限提示、「授权通知」「系统设置」按钮，返回前台自动刷新授权状态。
- [x] 补齐测试：新增 `WeatherAlertEvaluatorTest`（10 项）、`WeatherAlertPlannerTest`（6 项）、`AlertStateCodecTest`（4 项）、`HourlyChartTest`（6 项），扩展 `SettingsPreferencesTest` 覆盖天气提醒开关；单测总数 253，全部通过；`assembleDebug` 与 `ktlintCheck` 通过。
- [x] 多语言：新增天气提醒 / 权限引导 16 个字符串 key，默认简体中文与其余 8 个语种目录同步补齐并通过 `StringResourcesLocalizationTest`。下拉刷新与 8 语种界面已在上一轮完成，本轮复核保留。
- 说明：动态背景与图标动效的实际观感、逐小时曲线 / 范围条在真机上的绘制与排版、通知权限弹窗 / 系统设置跳转、提醒触发与冷却 / 取消 / 后台检查仍需上机验证（见 `docs/manual-verification.md` 第 12–14 节）。

## 已完成的纯代码待办（2026-12-31 竞品对标第二轮）

- [x] 日出日落与月相：接入 Open-Meteo `moonrise` / `moonset` / `moon_phase`（实测 0 新月、0.25 上弦、0.5 满月、0.75 下弦，月出月落可能为 `null`），数据层、缓存与界面全链路打通；首屏日出日落卡片与逐日详情展示月相、照亮比例与月出月落（`da4c976`、`0e4979e`）。
- [x] 空气质量详情：新增 `ChinaAqi.readings()` 分指数列表，卡片逐污染物显示 IAQI 与等级色，整体 AQI 复用同一计算（`3441ac6`）。
- [x] 补齐测试：新增 `MoonPhaseTest`，扩展解析 / 缓存 / AQI 用例；单测总数 262，全部通过；`assembleDebug` 与 `ktlintCheck` 通过。
- 说明：月相图标绘制、分指数配色与九种语言文案的真实观感仍需上机验证（见 `docs/manual-verification.md` 第 15 节）；领域层文案资源化、多数据源、官方预警 / 分钟级降水 / 雷达 / 台风、潮汐指数仍按上方后续计划暂缓。

## 已完成的文档待办

- [x] 真机 / 模拟器验收步骤：新增 [docs/manual-verification.md](docs/manual-verification.md)，按操作顺序覆盖常驻通知、桌面小组件、后台刷新与开机恢复、错误态与缓存回退、定位授权、在线搜索、深浅色视觉复核、动效与触感、适配与无障碍、ColorOS 17 真机与已知 ANR 复核。

## 已完成的纯代码待办（2026-12-31，第三轮竞品对标）

- [x] 领域层文案提供者：`WeatherTextKey` 枚举（枚举名 = 资源名，带简体中文兜底）+ `WeatherTexts` 接口 + `DefaultWeatherTexts`（纯 JVM 中文兜底）+ `AndroidWeatherTexts`（按当前语言读资源）+ `rememberWeatherTexts()`；`WeatherTextKeyTest` 校验枚举名 / 资源名 / 中文兜底 / 各语种占位符一致（`22e4be2`）。
- [x] 天气状况文案资源化：29 个天气现象键 × 9 语种，`WeatherCodeMapper` 及通知 / 小组件 / 首页 / 多日详情 / 城市卡片 / 折线图改用当前语言（`1784fed`）。
- [x] 空气质量文案资源化：6 个等级 + 6 条建议 + 城市卡片空气模板共 13 键 × 9 语种，`ChinaAqi.info / readings / compute` 接受 `texts`（`041ce30`）。
- [x] 时间、风向风级、紫外线与昼长资源化：19 键 × 9 语种；`TimeLabels.isCurrentHour` 取代与「现在」字面量的比较（`077ab68`）。
- [x] 错误提示、定位文案、通知与小组件资源化：20 键 × 9 语种，另加设置页蒲福风级选项；定位失败原因改用 `WeatherTextKey`（`8dd5c0d`）。
- [x] 生活指数文案资源化：7 项标题 + 结论 + 建议共 72 键 × 9 语种，`LifeIndexKind.titleKey`（`1678ddc`）。
- 说明：以上均为纯代码 + 单测验证（265 个单测全绿，`:app:ktlintCheck` 与 `:app:assembleDebug` 通过）；多语言界面与领域层文案的实机排版仍需按 `docs/manual-verification.md` 第 11、16 节上机复核。

## 已完成的纯代码待办（2026-12-31，第四轮竞品对标）

- [x] 详细指标扩展：当前天气新增阵风（`wind_gusts_10m`）、露点（`dew_point_2m`）与云量（`cloud_cover`），解析、缓存与指标卡全链路打通，阵风随风力单位切换蒲福风级 / km/h（`31c4078`）。
- [x] 15 分钟降水临近预报：接入 Open-Meteo `minutely_15`（`precipitation`、`precipitation_probability`），`PrecipNowcastCalculator` 计算未来 2 小时 8 个时次的柱高与趋势摘要，首页新增「未来 2 小时降水」卡片（`6e31250`）。
- [x] 空气质量预报：空气质量接口新增 `hourly`（6 项污染物、`forecast_days=3`），`AqiForecastCalculator` 输出未来 24 小时峰值（含出现时刻）与明日自然日峰值，空气质量卡片新增两行预报（`5e502ba`）。
- 说明：以上为纯代码 + 单测验证（单测总数与构建结果见 `CHANGELOG.md` 0.0.5 节）；三处新增 / 改版卡片在真机上的排版、柱状图观感与九语种文案仍需上机复核（见 `docs/manual-verification.md` 第 17–19 节）。
