package com.zenkit.weather.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenkit.common.designsystem.ZenKitShapes
import com.zenkit.weather.R
import com.zenkit.weather.domain.city.CityCatalog
import com.zenkit.weather.domain.city.CitySearch
import com.zenkit.weather.domain.model.City

@Composable
fun CityManagerScreen(
    savedCities: List<City>,
    selectedCityId: String?,
    onSelect: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val savedIds = remember(savedCities) { savedCities.map { it.id }.toSet() }
    val results = remember(query) {
        if (query.isBlank()) emptyList() else CitySearch.search(query, CityCatalog.cities)
    }
    val muted = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) {
                    Text(stringResource(R.string.action_back))
                }
                Text(
                    text = stringResource(R.string.cities_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item {
                    SectionLabel(stringResource(R.string.cities_saved))
                }
                items(savedCities, key = { "saved_${it.id}" }) { city ->
                    SavedCityRow(
                        city = city,
                        isSelected = city.id == selectedCityId,
                        canRemove = savedCities.size > 1,
                        onSelect = { onSelect(city.id) },
                        onRemove = { onRemove(city.id) },
                    )
                }
                if (savedCities.size <= 1) {
                    item {
                        Text(
                            text = stringResource(R.string.cities_remove_last_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = muted,
                        )
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    SectionLabel(stringResource(R.string.cities_add_title))
                }
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.cities_search_placeholder)) },
                        singleLine = true,
                        shape = ZenKitShapes.Card,
                    )
                }

                if (query.isBlank()) {
                    item {
                        Text(
                            text = stringResource(R.string.cities_search_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = muted,
                        )
                    }
                } else if (results.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.cities_search_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = muted,
                        )
                    }
                } else {
                    items(results, key = { "result_${it.id}" }) { city ->
                        SearchResultRow(
                            city = city,
                            alreadySaved = city.id in savedIds,
                            onClick = { onAdd(city.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
    )
}

@Composable
private fun SavedCityRow(
    city: City,
    isSelected: Boolean,
    canRemove: Boolean,
    onSelect: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZenKitShapes.Card,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelect)
                .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = city.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (isSelected) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = ZenKitShapes.Pill,
                        ) {
                            Text(
                                text = stringResource(R.string.cities_current),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
                Text(
                    text = city.province,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                )
            }
            TextButton(onClick = onRemove, enabled = canRemove) {
                Text(stringResource(R.string.action_delete))
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    city: City,
    alreadySaved: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZenKitShapes.Card,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = city.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = city.province,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                )
            }
            Text(
                text = stringResource(if (alreadySaved) R.string.action_added else R.string.action_add),
                style = MaterialTheme.typography.labelLarge,
                color = if (alreadySaved) {
                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
        }
    }
}
