package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.nitinjugal.sutraveda.engine.GeocodingClient
import com.nitinjugal.sutraveda.model.CityOption
import kotlin.math.cos
import kotlin.math.pow

/**
 * Interactive Global City & Geographic Map Pin Picker.
 * Combines instant search across 120+ bundled Indian & world cities with live
 * OpenStreetMap Nominatim + Android Geocoder lookup and live OSM slippy map tile preview.
 * Zero Google Maps API key required; gracefully falls back to offline coordinate grid when offline.
 */
@Composable
fun CityMapPickerDialog(
    initialCity: String,
    initialLat: Double,
    initialLon: Double,
    initialTz: Double,
    cityResults: List<CityOption>,
    isSearching: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectLocation: (CityOption) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedName by remember { mutableStateOf(initialCity.ifBlank { "New Delhi" }) }
    var selectedCountry by remember { mutableStateOf("Selected Pin") }
    var pinLat by remember { mutableDoubleStateOf(initialLat.coerceIn(-66.0, 66.0)) }
    var pinLon by remember { mutableDoubleStateOf(initialLon.coerceIn(-180.0, 180.0)) }
    var pinTz by remember { mutableDoubleStateOf(initialTz.coerceIn(-12.0, 14.0)) }
    var zoom by remember { mutableIntStateOf(9) }

    val tileUrl = remember(pinLat, pinLon, zoom) {
        GeocodingClient.osmTileUrl(pinLat, pinLon, zoom)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Birth City & Map Pin", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "120+ offline cities • Live global search & map tile",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close city picker")
                    }
                }

                // Live Search Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        onSearchQueryChange(it)
                    },
                    placeholder = { Text("Search any city, town, or district...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (isSearching) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                onSearchQueryChange("")
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_search_input")
                )

                // Interactive OSM Map Tile Preview + Pin + Zoom
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .pointerInput(zoom, pinLat, pinLon) {
                            detectTapGestures { offset ->
                                val dx = (offset.x / size.width) - 0.5f
                                val dy = (offset.y / size.height) - 0.5f
                                val degSpanLon = 360.0 / 2.0.pow(zoom.toDouble())
                                val degSpanLat = degSpanLon * cos(Math.toRadians(pinLat)).coerceAtLeast(0.25)
                                pinLon = (pinLon + dx * degSpanLon).coerceIn(-180.0, 180.0)
                                pinLat = (pinLat - dy * degSpanLat).coerceIn(-66.0, 66.0)
                                pinTz = GeocodingClient.estimateTimezoneOffset(pinLat, pinLon, selectedCountry)
                            }
                        }
                ) {
                    val gridColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(tileUrl)
                            .addHeader("User-Agent", "SutraVeda-Android/1.0")
                            .crossfade(true)
                            .build(),
                        contentDescription = "Geographic map tile around $selectedName",
                        contentScale = ContentScale.Crop,
                        loading = {
                            OfflineCoordinateGrid(pinLat, pinLon, zoom, gridColor)
                        },
                        error = {
                            OfflineCoordinateGrid(pinLat, pinLon, zoom, gridColor)
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Subtle dark scrim for crisp pin & label contrast
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.22f))
                    )

                    // Center Crosshair Pin
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = "Selected birth pin",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(34.dp)
                    )

                    // Coordinate badge
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "$selectedName • ${String.format(java.util.Locale.US, "%.4f", pinLat)}, ${String.format(java.util.Locale.US, "%.4f", pinLon)} • UTC${if (pinTz >= 0) "+" else ""}$pinTz",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Zoom Controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                            shape = CircleShape
                        ) {
                            IconButton(
                                onClick = { zoom = (zoom + 1).coerceAtMost(14) },
                                modifier = Modifier.testTag("map_zoom_in")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Zoom in map", modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                            shape = CircleShape
                        ) {
                            IconButton(
                                onClick = { zoom = (zoom - 1).coerceAtLeast(3) },
                                modifier = Modifier.testTag("map_zoom_out")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Zoom out map", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // City Result List
                Text(
                    text = "${cityResults.size} matching locations (tap to pin • tap map to fine-tune)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items(cityResults, key = { "${it.name}_${it.latitude}_${it.longitude}" }) { city ->
                        val isPicked = city.name == selectedName && kotlin.math.abs(city.latitude - pinLat) < 0.05
                        Surface(
                            color = if (isPicked) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedName = city.name
                                    selectedCountry = city.country
                                    pinLat = city.latitude
                                    pinLon = city.longitude
                                    pinTz = city.timezoneOffsetHours
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${city.name}, ${city.country}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${String.format(java.util.Locale.US, "%.4f", city.latitude)}°, ${String.format(java.util.Locale.US, "%.4f", city.longitude)}°",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "UTC${if (city.timezoneOffsetHours >= 0) "+" else ""}${city.timezoneOffsetHours}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSelectLocation(
                                CityOption(
                                    name = selectedName,
                                    country = selectedCountry,
                                    latitude = pinLat,
                                    longitude = pinLon,
                                    timezoneOffsetHours = pinTz
                                )
                            )
                        },
                        modifier = Modifier.testTag("confirm_city_pin_button")
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Use This Location")
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineCoordinateGrid(
    lat: Double,
    lon: Double,
    zoom: Int,
    gridColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val steps = 6
            for (i in 1 until steps) {
                val x = size.width * i / steps
                val y = size.height * i / steps
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            drawLine(gridColor.copy(alpha = 0.65f), Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 2f)
            drawLine(gridColor.copy(alpha = 0.65f), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 2f)
        }
        Text(
            text = "Offline Map Grid • Z$zoom (${String.format(java.util.Locale.US, "%.2f", lat)}°, ${String.format(java.util.Locale.US, "%.2f", lon)}°)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        )
    }
}
