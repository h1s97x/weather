package com.zenkit.weather.domain.city

/**
 * 用户的城市选择：已添加城市 id 列表（保持添加顺序）+ 当前选中城市 id。
 */
data class CitySelection(
    val savedCityIds: List<String>,
    val selectedCityId: String,
) {
    companion object {
        val DEFAULT_SAVED: List<String> = listOf("beijing", "shanghai", "guangzhou")
        val DEFAULT: CitySelection = CitySelection(DEFAULT_SAVED, DEFAULT_SAVED.first())
    }
}

/**
 * 城市选择的纯函数操作，便于单元测试，也与 DataStore 存储格式解耦。
 */
object CitySelectionOps {

    /** 过滤掉已不在内置列表中的城市，并保证至少有一个城市且选中项合法；没有任何可用城市时原样返回。 */
    fun normalize(selection: CitySelection, validIds: Set<String>): CitySelection {
        if (validIds.isEmpty()) return selection
        val ids = selection.savedCityIds
            .filter { it in validIds }
            .distinct()
            .ifEmpty { CitySelection.DEFAULT_SAVED.filter { it in validIds } }
            .ifEmpty { validIds.sorted().take(1) }
        val selected = selection.selectedCityId.takeIf { it in ids } ?: ids.first()
        return CitySelection(ids, selected)
    }

    /** 添加城市到末尾；已存在则原样返回。 */
    fun add(selection: CitySelection, cityId: String): CitySelection =
        if (cityId in selection.savedCityIds) selection
        else selection.copy(savedCityIds = selection.savedCityIds + cityId)

    /** 只有当城市已在列表中时才切换选中项。 */
    fun select(selection: CitySelection, cityId: String): CitySelection =
        if (cityId in selection.savedCityIds) selection.copy(selectedCityId = cityId)
        else selection

    /** 添加并立即选中。 */
    fun addAndSelect(selection: CitySelection, cityId: String): CitySelection =
        select(add(selection, cityId), cityId)

    /** 删除城市；至少保留一个。若删掉的是当前城市，则选中剩余列表中的第一个。 */
    fun remove(selection: CitySelection, cityId: String): CitySelection {
        if (cityId !in selection.savedCityIds) return selection
        val remaining = selection.savedCityIds - cityId
        if (remaining.isEmpty()) return selection
        val selected = if (selection.selectedCityId == cityId) remaining.first() else selection.selectedCityId
        return CitySelection(remaining, selected)
    }

    /** 置顶 / 关注：把城市移到列表首位（不改当前选中项）。 */
    fun pin(selection: CitySelection, cityId: String): CitySelection {
        if (cityId !in selection.savedCityIds) return selection
        return selection.copy(savedCityIds = listOf(cityId) + (selection.savedCityIds - cityId))
    }
}

/**
 * DataStore 中存的是逗号分隔的城市 id 字符串。
 */
object CitySelectionCodec {

    fun encodeIds(ids: List<String>): String = ids.joinToString(",")

    fun decodeIds(raw: String?): List<String> =
        raw.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    fun decode(rawIds: String?, rawSelected: String?): CitySelection {
        val ids = decodeIds(rawIds)
        if (ids.isEmpty()) return CitySelection.DEFAULT
        val selected = rawSelected?.trim().orEmpty().ifEmpty { ids.first() }
        return CitySelection(ids, if (selected in ids) selected else ids.first())
    }
}
