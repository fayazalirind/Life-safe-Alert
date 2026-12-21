package com.lifesaving.alert

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LifeSavingAlertApp() }
    }
}

private data class Region(val name: String, val latitude: Double, val longitude: Double)

private val regions = listOf(
    Region("Global", 0.0, 0.0),
    Region("Asia", 34.0, 100.0),
    Region("Pakistan / Sindh", 26.0, 68.0),
    Region("Middle East", 25.0, 45.0),
    Region("Europe", 50.0, 10.0),
    Region("Americas", 39.0, -98.0),
    Region("Africa", 0.0, 20.0),
    Region("Oceania", -25.0, 135.0)
)

private enum class AlertKind { EARTHQUAKE, WEATHER, FIRE, AIR }

private enum class Severity(val label: String, val foreground: Color, val tint: Color) {
    CRITICAL("CRITICAL", Color(0xFFB71C1C), Color(0xFFFFEBEE)),
    HIGH("HIGH", Color(0xFFE65100), Color(0xFFFFF3E0)),
    MEDIUM("MEDIUM", Color(0xFFF57F17), Color(0xFFFFF8E1)),
    LOW("LOW", Color(0xFF2E7D32), Color(0xFFE8F5E9))
}

private data class AlertItem(
    val title: String,
    val location: String,
    val severity: Severity,
    val metric: String,
    val time: String,
    val advice: String,
    val kind: AlertKind,
    val source: String
)

private data class LiveData(
    val alerts: List<AlertItem>,
    val temperature: Double,
    val wind: Double,
    val rain: Double,
    val aqi: Int?,
    val pm25: Double?,
    val description: String
)

@Composable
private fun LifeSavingAlertApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedRegion by remember { mutableStateOf(regions[0]) }
    var minimumMagnitude by remember { mutableFloatStateOf(2.5f) }
    var darkTheme by remember { mutableStateOf(false) }
    var criticalNotifications by remember { mutableStateOf(true) }
    val titles = listOf(
        stringResource(R.string.tab_live), stringResource(R.string.tab_guides),
        stringResource(R.string.tab_sos), stringResource(R.string.tab_settings)
    )
    MaterialTheme(
        colorScheme = if (darkTheme) androidx.compose.material3.darkColorScheme(
            primary = Color(0xFF80CBC4), secondary = Color(0xFF80CBC4)
        ) else androidx.compose.material3.lightColorScheme(
            primary = Color(0xFF0D47A1), secondary = Color(0xFF00897B),
            background = Color(0xFFF4F7FC), surface = Color.White
        )
    ) {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    val icons = listOf("◉", "▤", "＋", "⚙")
                    titles.forEachIndexed { index, title ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Text(icons[index], style = MaterialTheme.typography.titleMedium) },
                            label = { Text(title) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                AppHeader()
                when (selectedTab) {
                    0 -> LiveAlertsScreen(
                        region = selectedRegion,
                        onRegionChange = { selectedRegion = it },
                        minimumMagnitude = minimumMagnitude,
                        onOpenGuides = { selectedTab = 1 }
                    )
                    1 -> GuidesScreen()
                    2 -> SosScreen()
                    else -> SettingsScreen(
                        minimumMagnitude = minimumMagnitude,
                        onMagnitudeChange = { minimumMagnitude = it },
                        darkTheme = darkTheme,
                        onDarkThemeChange = { darkTheme = it },
                        criticalNotifications = criticalNotifications,
                        onCriticalNotificationsChange = { criticalNotifications = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppHeader() {
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth().background(
            Brush.horizontalGradient(listOf(Color(0xFF0D47A1), Color(0xFF00897B)))
        ).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Life Saving Alert", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Global All-Hazard Early Warning • Whole World", color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelSmall)
        }
        Text("●", color = Color(0xFF69F0AE), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(10.dp))
        TextButton(onClick = {
            val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
            val next = if (current.startsWith("sd")) "ur" else if (current.startsWith("ur")) "en" else "sd"
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(next))
        }) { Text("A/ع", color = Color.White) }
    }
}

@Composable
private fun LiveAlertsScreen(
    region: Region,
    onRegionChange: (Region) -> Unit,
    minimumMagnitude: Float,
    onOpenGuides: () -> Unit
) {
    var refresh by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var liveData by remember { mutableStateOf<LiveData?>(null) }
    var offlineError by remember { mutableStateOf<String?>(null) }
    var selectedFilter by remember { mutableStateOf("All") }

    LaunchedEffect(region, minimumMagnitude, refresh) {
        loading = true
        offlineError = null
        try {
            liveData = withContext(Dispatchers.IO) { fetchLiveData(region, minimumMagnitude) }
        } catch (error: IOException) {
            offlineError = error.localizedMessage ?: "Network unavailable"
        } catch (error: JSONException) {
            offlineError = error.localizedMessage ?: "Could not read live alert data"
        } finally {
            loading = false
        }
    }

    val filters = listOf("All", "Earthquake", "Weather / Flood", "Fire / Heat", "Air / Health")
    val visibleAlerts = liveData?.alerts.orEmpty().filter {
        when (selectedFilter) {
            "Earthquake" -> it.kind == AlertKind.EARTHQUAKE
            "Weather / Flood" -> it.kind == AlertKind.WEATHER
            "Fire / Heat" -> it.kind == AlertKind.FIRE
            "Air / Health" -> it.kind == AlertKind.AIR
            else -> true
        }
    }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.live_heading), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Live weather, air quality and significant global earthquakes", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = { refresh++ }) { Text(stringResource(R.string.refresh)) }
            }
        }
        item { RegionSelector(region = region, onRegionChange = onRegionChange) }
        if (loading) {
            item {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.loading))
                }
            }
        }
        offlineError?.let {
            item {
                InfoCard("Offline mode", "Live feeds could not be refreshed. Check official local alerts and use the offline guides below.")
            }
        }
        liveData?.let { data ->
            item { SafetyStatusCard(region, data, offlineError == null) }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    filters.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter) },
                            leadingIcon = { Text(filterIcon(filter)) }
                        )
                    }
                }
            }
            if (visibleAlerts.isEmpty()) {
                item { InfoCard("No significant active advisories", "No earthquake above M${"%.1f".format(Locale.US, minimumMagnitude)} or weather threshold advisory was reported for this feed. Check official local sources.") }
            } else {
                items(visibleAlerts) { alert ->
                    AlertCard(alert, onOpenGuides)
                }
            }
            item {
                Text(
                    "Sources: USGS earthquake GeoJSON · Open-Meteo weather and air quality. Weather advisories are threshold-based, not official emergency warnings.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RegionSelector(region: Region, onRegionChange: (Region) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text("🌍  ${region.name}  ▾")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            regions.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.name) },
                    onClick = { onRegionChange(option); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun SafetyStatusCard(region: Region, data: LiveData, online: Boolean) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF1565C0), Color(0xFF00897B))))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${region.name} safety status", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${data.description}  ${data.temperature.toInt()}°C · Wind ${data.wind.toInt()} km/h", color = Color.White)
                }
                Text(if (online) "● ONLINE" else "● OFFLINE", color = if (online) Color(0xFFB9F6CA) else Color(0xFFFFCDD2), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill("AQI ${data.aqi?.toString() ?: "—"}")
                StatusPill("${data.alerts.size} advisories")
                data.pm25?.let { StatusPill("PM2.5 ${"%.1f".format(Locale.US, it)}") }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String) {
    Text(text, Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).padding(horizontal = 10.dp, vertical = 6.dp), color = Color.White, style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun AlertCard(alert: AlertItem, onOpenGuides: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = alert.severity.tint)
    ) {
        Column(Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(kindIcon(alert.kind), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(alert.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF20252B))
                    Text(alert.location, style = MaterialTheme.typography.bodySmall, color = Color(0xFF42484F))
                }
                Text(
                    "${severityIcon(alert.severity)} ${alert.severity.label}",
                    Modifier.clip(CircleShape).background(alert.severity.foreground).padding(horizontal = 9.dp, vertical = 6.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text("${alert.metric}  ·  ${alert.time}", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = Color(0xFF42484F))
            Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.75f)).padding(11.dp)) {
                Text("Immediate Action / فوري هدايت", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = alert.severity.foreground)
                Text(alert.advice, style = MaterialTheme.typography.bodySmall, color = Color(0xFF20252B))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onOpenGuides) { Text("View Survival Guide") }
            }
        }
    }
}

private fun filterIcon(filter: String) = when (filter) {
    "Earthquake" -> "🌍"
    "Weather / Flood" -> "🌧"
    "Fire / Heat" -> "🔥"
    "Air / Health" -> "🌬"
    else -> "⚠"
}

private fun kindIcon(kind: AlertKind) = when (kind) {
    AlertKind.EARTHQUAKE -> "🌍"
    AlertKind.WEATHER -> "🌧"
    AlertKind.FIRE -> "🔥"
    AlertKind.AIR -> "🌬"
}

private fun severityIcon(severity: Severity) = when (severity) {
    Severity.CRITICAL -> "🔴"
    Severity.HIGH -> "🟠"
    Severity.MEDIUM -> "🟡"
    Severity.LOW -> "🟢"
}

private fun fetchLiveData(region: Region, minimumMagnitude: Float): LiveData {
    val feed = if (minimumMagnitude >= 4.5f) "4.5_week" else "2.5_day"
    val earthquakeJson = getJson("https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/$feed.geojson")
    val featureList = earthquakeJson.optJSONArray("features")
    val quakes = buildList {
        if (featureList != null) {
            for (index in 0 until featureList.length()) {
                val feature = featureList.getJSONObject(index)
                val properties = feature.getJSONObject("properties")
                val magnitude = properties.optDouble("mag", Double.NaN)
                if (!magnitude.isFinite() || magnitude < minimumMagnitude) continue
                val place = properties.optString("place", "Unknown location")
                val timestamp = properties.optLong("time", 0L)
                val severity = when {
                    magnitude >= 6.0 -> Severity.CRITICAL
                    magnitude >= 5.0 -> Severity.HIGH
                    magnitude >= 4.0 -> Severity.MEDIUM
                    else -> Severity.LOW
                }
                add(
                    AlertItem(
                        "M${"%.1f".format(Locale.US, magnitude)} earthquake",
                        place,
                        severity,
                        "Magnitude ${"%.1f".format(Locale.US, magnitude)}",
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(timestamp)),
                        "Move away from damaged structures. If shaking starts, drop, cover and hold on; follow local emergency instructions.",
                        AlertKind.EARTHQUAKE,
                        "USGS"
                    )
                )
            }
        }
    }.sortedByDescending { it.metric.substringAfter("Magnitude ").toDoubleOrNull() ?: 0.0 }.take(30)

    val weatherUrl = "https://api.open-meteo.com/v1/forecast?latitude=${region.latitude}&longitude=${region.longitude}&current=temperature_2m,precipitation,wind_speed_10m,weather_code&timezone=auto"
    val weatherJson = getJson(weatherUrl)
    val current = weatherJson.getJSONObject("current")
    val temperature = current.optDouble("temperature_2m", 0.0)
    val precipitation = current.optDouble("precipitation", 0.0)
    val wind = current.optDouble("wind_speed_10m", 0.0)
    val code = current.optInt("weather_code")
    var aqi: Int? = null
    var pm25: Double? = null
    try {
        val air = getJson("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${region.latitude}&longitude=${region.longitude}&current=us_aqi,pm2_5&timezone=auto")
            .optJSONObject("current")
        if (air != null) {
            aqi = air.optDouble("us_aqi").takeIf { it.isFinite() }?.toInt()
            pm25 = air.optDouble("pm2_5").takeIf { it.isFinite() }
        }
    } catch (_: IOException) {
        // Keep weather and earthquake results available if the separate air-quality service is down.
    } catch (_: JSONException) {
        // Air quality is optional; the dashboard marks missing measurements with a dash.
    }

    val alerts = quakes.toMutableList()
    if (precipitation >= 15) alerts += advisory(
        "Heavy rain / flood risk", "Rainfall is ${precipitation.toInt()} mm. Avoid floodwater and move to higher ground if local authorities advise.",
        Severity.HIGH, "${precipitation.toInt()} mm precipitation", AlertKind.WEATHER
    )
    if (wind >= 60) alerts += advisory(
        "High wind / storm advisory", "Wind is ${wind.toInt()} km/h. Secure loose items and stay away from exposed coastlines and trees.",
        Severity.HIGH, "${wind.toInt()} km/h wind", AlertKind.WEATHER
    )
    if (temperature >= 40) alerts += advisory(
        "Extreme heat / heatwave", "Temperature is ${temperature.toInt()}°C. Drink water, reduce outdoor activity and check on vulnerable people.",
        Severity.HIGH, "${temperature.toInt()}°C", AlertKind.FIRE
    )
    if (temperature <= -10) alerts += advisory(
        "Extreme cold advisory", "Temperature is ${temperature.toInt()}°C. Use layered clothing and check on people at risk of cold exposure.",
        Severity.HIGH, "${temperature.toInt()}°C", AlertKind.WEATHER
    )
    if (aqi != null && aqi >= 151) alerts += advisory(
        "Unhealthy air quality", "US AQI is $aqi${pm25?.let { " · PM2.5 ${"%.1f".format(Locale.US, it)} µg/m³" } ?: ""}. Limit outdoor exertion and follow local health advice.",
        if (aqi >= 201) Severity.HIGH else Severity.MEDIUM, "US AQI $aqi", AlertKind.AIR
    )
    val sorted = alerts.sortedWith(compareBy<AlertItem> { it.severity.ordinal }.thenByDescending {
        it.metric.substringAfter("Magnitude ").toDoubleOrNull() ?: 0.0
    })
    return LiveData(sorted, temperature, wind, precipitation, aqi, pm25, weatherDescription(code))
}

private fun advisory(title: String, advice: String, severity: Severity, metric: String, kind: AlertKind) =
    AlertItem(title, "Regional weather advisory", severity, metric, "Current conditions", advice, kind, "Open-Meteo")

private fun getJson(address: String): JSONObject {
    val connection = URL(address).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("Accept", "application/json")
        if (connection.responseCode !in 200..299) throw IOException("Live service returned HTTP ${connection.responseCode}")
        return JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
    } finally {
        connection.disconnect()
    }
}

private fun weatherDescription(code: Int): String = when (code) {
    0 -> "Clear"
    1, 2 -> "Partly cloudy"
    3 -> "Overcast"
    in 45..48 -> "Fog"
    in 51..67 -> "Rain"
    in 71..77 -> "Snow"
    in 80..82 -> "Rain showers"
    in 95..99 -> "Thunderstorm"
    else -> "Current conditions"
}

private data class Guide(
    val title: String,
    val summary: String,
    val before: String,
    val during: String,
    val after: String,
    val firstAid: String,
    val icon: String,
    val tint: Color
)

private val guides = listOf(
    Guide("Earthquake", "Protect yourself during shaking, then check for hazards.", "Secure heavy furniture and identify a safe cover spot.", "Drop, cover, and hold on; stay away from windows.", "Expect aftershocks; leave damaged buildings and follow authorities.", "Treat bleeding with direct pressure; seek medical help for serious injury.", "🌍", Color(0xFFE3F2FD)),
    Guide("Flood", "Move early to higher ground and avoid moving water.", "Know evacuation routes and prepare essential medicines.", "Move to high ground. Never walk or drive through floodwater.", "Return only when authorities say it is safe; avoid downed wires.", "For drowning, call emergency services and start CPR only if trained.", "🌊", Color(0xFFE0F7FA)),
    Guide("Cyclone", "Shelter indoors and follow official storm updates.", "Secure loose outdoor items and prepare water, radio, and medicines.", "Stay in an interior room away from glass; do not go outside during a lull.", "Avoid floodwater and damaged buildings until cleared.", "Treat injuries and seek urgent care for breathing difficulty or severe bleeding.", "🌀", Color(0xFFEDE7F6)),
    Guide("Wildfire", "Leave early when ordered; smoke can be dangerous far from flames.", "Prepare an evacuation bag and know more than one exit route.", "Evacuate as directed; if trapped, call emergency services and reduce smoke entry.", "Avoid hot ash, damaged power lines, and re-entry before clearance.", "Move a smoke-exposed person to fresh air and seek urgent help for breathing problems.", "🔥", Color(0xFFFFE0B2)),
    Guide("Tsunami", "After strong coastal shaking, move inland or uphill immediately.", "Learn local evacuation routes and designated high ground.", "Go inland or uphill as soon as shaking stops; do not wait for an official alert.", "Stay away from the coast until authorities give the all-clear.", "Treat injuries once on safe ground; do not re-enter for belongings.", "🌊", Color(0xFFE1F5FE)),
    Guide("Heatwave", "Reduce heat exposure and watch for signs of heat illness.", "Plan cool places, drink water, and check on vulnerable neighbors.", "Rest in shade or air-conditioning; avoid strenuous midday activity.", "Continue rehydrating and follow local heat advisories.", "Confusion or fainting is urgent: cool the person and call emergency services.", "☀️", Color(0xFFFFF3E0)),
    Guide("Landslide", "Move away from slopes when heavy rain, cracks, or rumbling occur.", "Know safe routes away from steep slopes and drainage channels.", "Leave the path of debris immediately; do not cross an active slide.", "Watch for secondary slides and report damaged utilities.", "Do not enter debris; call responders and give first aid only from a safe area.", "⛰️", Color(0xFFEFEBE9)),
    Guide("Air / Health", "Reduce exposure to smoke, dust, and unhealthy air.", "Check local AQI and prepare prescribed medicines and a well-fitting mask.", "Limit outdoor exertion; sensitive people should remain in cleaner indoor air.", "Follow health authority guidance and seek help for severe symptoms.", "For severe breathing difficulty, call emergency services and follow the person's care plan.", "🌬️", Color(0xFFE8F5E9))
)

@Composable
private fun GuidesScreen() {
    var search by remember { mutableStateOf("") }
    val expandedGuides = remember { mutableStateListOf<String>() }
    val kitItems = listOf("Drinking water", "Ready-to-eat food", "First-aid kit", "Essential medicines", "Flashlight and batteries", "Power bank / radio", "Copies of key documents", "Cash, masks and sturdy shoes")
    val checkedItems = remember { mutableStateListOf<String>() }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 20.dp)
    ) {
        item {
            Text(stringResource(R.string.guides_heading), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Preparedness steps available offline · English / سنڌي / اردو", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Search survival guides") }, singleLine = true)
        }
        items(guides.filter { it.title.contains(search, ignoreCase = true) || it.summary.contains(search, ignoreCase = true) }) { guide ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = guide.tint)) {
                Column(Modifier.padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(guide.icon, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(guide.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(guide.summary, style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = {
                            if (expandedGuides.contains(guide.title)) expandedGuides.remove(guide.title) else expandedGuides.add(guide.title)
                        }) { Text(if (expandedGuides.contains(guide.title)) "Hide" else "Details") }
                    }
                    if (expandedGuides.contains(guide.title)) {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        GuideSection("Before", guide.before)
                        GuideSection("During", guide.during)
                        GuideSection("After", guide.after)
                        GuideSection("First Aid", guide.firstAid)
                        Text("Use the selected app language for interface labels; translate instructions with local emergency authorities where needed.", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Emergency Survival Kit Checklist", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    kitItems.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(item in checkedItems, onCheckedChange = {
                                if (it) checkedItems.add(item) else checkedItems.remove(item)
                            })
                            Text(item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideSection(title: String, detail: String) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(detail, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SosScreen() {
    val context = LocalContext.current
    var contactName by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf("") }
    val contacts = remember { mutableStateListOf<Pair<String, String>>() }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val location = if (it.values.any { granted -> granted }) lastKnownLocation(context) else null
        shareEmergencyMessage(context, location)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.background(Brush.horizontalGradient(listOf(Color(0xFFB71C1C), Color(0xFFE65100)))).padding(18.dp)) {
                Text("SOS · Emergency Help", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Tap a number to open your phone dialer. Availability varies by country.", color = Color.White)
            }
        }
        listOf(
            Triple("112", "Global emergency number in many countries", "🌍"),
            Triple("1122 / 15", "Pakistan rescue / police services", "🇵🇰"),
            Triple("911", "USA and Canada", "🇺🇸"),
            Triple("999", "UK and some other regions", "🇬🇧"),
            Triple("108", "India ambulance service in many states", "🇮🇳"),
            Triple("000", "Australia", "🇦🇺")
        ).forEach { (number, description, icon) ->
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(icon, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(number, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(description, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${number.substringBefore(" /")}"))) }) { Text("Call") }
                }
            }
        }
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
            }
        ) { Text("Share My Location & SOS Message") }
        Text("Location is requested only when you tap this button. If unavailable, the share message will ask you to add it manually.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider()
        Text("Personal emergency contacts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(contactName, { contactName = it }, Modifier.fillMaxWidth(), label = { Text("Contact name") }, singleLine = true)
        OutlinedTextField(contactNumber, { contactNumber = it }, Modifier.fillMaxWidth(), label = { Text("Phone number") }, singleLine = true)
        OutlinedButton(
            onClick = {
                if (contactName.isNotBlank() && contactNumber.isNotBlank()) {
                    contacts.add(contactName.trim() to contactNumber.trim())
                    contactName = ""
                    contactNumber = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Add contact") }
        contacts.forEach { (name, number) ->
            OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))) }, modifier = Modifier.fillMaxWidth()) {
                Text("$name · $number")
            }
        }
        Text("Emergency numbers vary by location. This app does not contact responders automatically.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@SuppressLint("MissingPermission")
private fun lastKnownLocation(context: android.content.Context): Location? {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    return try {
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { manager.isProviderEnabled(it) }
            .mapNotNull { manager.getLastKnownLocation(it) }
            .maxByOrNull { it.time }
    } catch (_: SecurityException) {
        null
    }
}

private fun shareEmergencyMessage(context: android.content.Context, location: Location?) {
    val locationText = location?.let {
        "\nMy location: https://maps.google.com/?q=${it.latitude},${it.longitude}"
    } ?: "\nMy location: unavailable; please contact me for directions."
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.sos_share_message) + locationText)
    }
    context.startActivity(Intent.createChooser(share, context.getString(R.string.share_sos)))
}

@Composable
private fun SettingsScreen(
    minimumMagnitude: Float,
    onMagnitudeChange: (Float) -> Unit,
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    criticalNotifications: Boolean,
    onCriticalNotificationsChange: (Boolean) -> Unit
) {
    var showPrivacy by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showDisclaimer by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.settings_heading), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        SettingsCard("Language · ٻولي · زبان") {
            listOf("en" to R.string.language_english, "sd" to R.string.language_sindhi, "ur" to R.string.language_urdu).forEach { (tag, label) ->
                OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag)) }) {
                    Text(stringResource(label))
                }
            }
        }
        SettingsCard("Minimum earthquake magnitude · M${"%.1f".format(Locale.US, minimumMagnitude)}") {
            Slider(value = minimumMagnitude, onValueChange = { onMagnitudeChange((it * 2).toInt() / 2f) }, valueRange = 2.5f..5f, steps = 4)
            Text("USGS alerts below this magnitude are filtered out.", style = MaterialTheme.typography.bodySmall)
        }
        SettingsCard("Appearance") {
            SettingToggle("Dark theme", darkTheme, onDarkThemeChange)
            SettingToggle("Critical alert notifications", criticalNotifications, onCriticalNotificationsChange)
            Text("Critical notifications are a preference placeholder; this version does not post background notifications.", style = MaterialTheme.typography.labelSmall)
        }
        SettingsCard("About") {
            TextButton(onClick = { showAbout = true }) { Text("About Life Saving Alert") }
            TextButton(onClick = { showDisclaimer = true }) { Text("Disclaimer") }
            TextButton(onClick = { showPrivacy = true }) { Text(stringResource(R.string.privacy_title)) }
        }
        Text("Live feeds require internet access. Check official emergency authorities for life-safety decisions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (showPrivacy) InfoDialog(stringResource(R.string.privacy_title), stringResource(R.string.privacy_policy)) { showPrivacy = false }
    if (showAbout) InfoDialog("About", "Life Saving Alert 2.0.0 provides public earthquake, weather, and air-quality information plus offline preparedness guidance. It is not an official emergency alert service.") { showAbout = false }
    if (showDisclaimer) InfoDialog("Disclaimer", "Data can be delayed, incomplete, or unavailable. Weather advisories are generated from regional threshold measurements and are not official warnings. Follow local emergency services and government instructions.") { showDisclaimer = false }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onCheckedChange)
    }
}

@Composable
private fun InfoDialog(title: String, detail: String, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = { Text(detail) },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.close)) } }
    )
}

@Composable
private fun InfoCard(title: String, detail: String, source: String? = null) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(detail, Modifier.padding(top = 4.dp))
            source?.let { Text(it, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
        }
    }
}
