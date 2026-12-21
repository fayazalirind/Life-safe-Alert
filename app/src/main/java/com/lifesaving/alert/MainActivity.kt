package com.lifesaving.alert

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LifeSavingAlertApp() }
    }
}

private data class AlertItem(val title: String, val detail: String, val source: String)
private data class LiveData(val alerts: List<AlertItem>, val weather: String)

@Composable
private fun LifeSavingAlertApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    val titles = listOf(
        stringResource(R.string.tab_live), stringResource(R.string.tab_guides),
        stringResource(R.string.tab_sos), stringResource(R.string.tab_settings)
    )
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Color(0xFF006B5F), secondary = Color(0xFF386A61),
            background = Color(0xFFF4FBF8), surface = Color(0xFFFFFFFF)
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
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Life Saving Alert", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("●", color = Color(0xFF16A36A))
                }
                when (selectedTab) {
                    0 -> LiveAlertsScreen()
                    1 -> GuidesScreen()
                    2 -> SosScreen()
                    else -> SettingsScreen()
                }
            }
        }
    }
}

@Composable
private fun LiveAlertsScreen() {
    var refresh by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var liveData by remember { mutableStateOf<LiveData?>(null) }
    var offlineError by remember { mutableStateOf<String?>(null) }
    val offlineTitle = stringResource(R.string.offline_alert_title)
    val offlineDetail = stringResource(R.string.offline_alert_detail)
    val offlineWeather = stringResource(R.string.offline_weather)

    LaunchedEffect(refresh) {
        loading = true
        offlineError = null
        try {
            liveData = withContext(Dispatchers.IO) { fetchLiveData() }
        } catch (error: IOException) {
            liveData = LiveData(listOf(AlertItem(offlineTitle, offlineDetail, "Offline guide")), offlineWeather)
            offlineError = error.localizedMessage ?: "Network unavailable"
        } catch (error: JSONException) {
            liveData = LiveData(listOf(AlertItem(offlineTitle, offlineDetail, "Offline guide")), offlineWeather)
            offlineError = error.localizedMessage ?: "Could not read live alert data"
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.live_heading), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.live_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = { refresh++ }) { Text(stringResource(R.string.refresh)) }
        }
        Spacer(Modifier.height(12.dp))
        if (loading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.loading))
            }
        }
        offlineError?.let {
            Text(stringResource(R.string.offline_notice), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        liveData?.let { data ->
            Card(Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFE5F4F0))) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.weather_title), fontWeight = FontWeight.Bold)
                    Text(data.weather)
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)) {
                if (data.alerts.isEmpty()) {
                    item { InfoCard(stringResource(R.string.no_alerts), stringResource(R.string.no_alerts_detail)) }
                } else {
                    items(data.alerts) { alert -> InfoCard(alert.title, alert.detail, alert.source) }
                }
                item { Text(stringResource(R.string.data_source), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

private fun fetchLiveData(): LiveData {
    val earthquakeJson = getJson("https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/all_day.geojson")
    val featureList = earthquakeJson.optJSONArray("features")
    val quakes = buildList {
        if (featureList != null) {
            for (index in 0 until minOf(featureList.length(), 5)) {
                val feature = featureList.getJSONObject(index)
                val properties = feature.getJSONObject("properties")
                val magnitude = properties.optDouble("mag", 0.0)
                val place = properties.optString("place", "Unknown location")
                val timestamp = properties.optLong("time", 0L)
                add(AlertItem("M${"%.1f".format(magnitude)} earthquake", "$place · ${DateFormat.getDateTimeInstance().format(Date(timestamp))}", "USGS"))
            }
        }
    }

    val weatherJson = getJson("https://api.open-meteo.com/v1/forecast?latitude=24.8607&longitude=67.0011&current=temperature_2m,precipitation,wind_speed_10m,weather_code&timezone=auto")
    val current = weatherJson.getJSONObject("current")
    val temperature = current.optDouble("temperature_2m")
    val precipitation = current.optDouble("precipitation")
    val wind = current.optDouble("wind_speed_10m")
    val code = current.optInt("weather_code")
    val weather = "Karachi · ${temperature.toInt()}°C · ${weatherDescription(code)} · ${wind.toInt()} km/h wind · ${precipitation} mm rain"
    val alerts = quakes.toMutableList()
    when {
        wind >= 60 -> alerts.add(0, AlertItem("High wind advisory", "Wind speed is ${wind.toInt()} km/h. Secure loose objects and avoid exposed areas.", "Open-Meteo"))
        precipitation >= 15 -> alerts.add(0, AlertItem("Heavy rainfall advisory", "${precipitation} mm precipitation reported. Avoid flooded roads and low-lying areas.", "Open-Meteo"))
        temperature >= 40 -> alerts.add(0, AlertItem("Extreme heat advisory", "Temperature is ${temperature.toInt()}°C. Drink water and limit outdoor activity.", "Open-Meteo"))
    }
    return LiveData(alerts, weather)
}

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

@Composable
private fun GuidesScreen() {
    val guides = listOf(
        Guide(R.string.guide_earthquake, R.string.eq_summary, listOf(R.string.eq_step_1, R.string.eq_step_2, R.string.eq_step_3)),
        Guide(R.string.guide_flood, R.string.flood_summary, listOf(R.string.flood_step_1, R.string.flood_step_2, R.string.flood_step_3)),
        Guide(R.string.guide_cyclone, R.string.cyclone_summary, listOf(R.string.cyclone_step_1, R.string.cyclone_step_2, R.string.cyclone_step_3)),
        Guide(R.string.guide_fire, R.string.fire_summary, listOf(R.string.fire_step_1, R.string.fire_step_2, R.string.fire_step_3)),
        Guide(R.string.guide_heatwave, R.string.heat_summary, listOf(R.string.heat_step_1, R.string.heat_step_2, R.string.heat_step_3)),
        Guide(R.string.guide_tsunami, R.string.tsunami_summary, listOf(R.string.tsunami_step_1, R.string.tsunami_step_2, R.string.tsunami_step_3))
    )
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)) {
        item {
            Text(stringResource(R.string.guides_heading), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.guides_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(guides) { guide ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(guide.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(guide.summary), Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    guide.steps.forEach { step -> Text("•  ${stringResource(step)}", Modifier.padding(vertical = 2.dp)) }
                }
            }
        }
        item { InfoCard(stringResource(R.string.checklist_title), stringResource(R.string.checklist_detail)) }
    }
}

private data class Guide(val title: Int, val summary: Int, val steps: List<Int>)

@Composable
private fun SosScreen() {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.sos_heading), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.sos_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
        listOf("112", "911", "1122", "999").forEach { number ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(number, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(when (number) {
                            "112" -> stringResource(R.string.number_112)
                            "911" -> stringResource(R.string.number_911)
                            "1122" -> stringResource(R.string.number_1122)
                            else -> stringResource(R.string.number_999)
                        })
                    }
                    Button(onClick = {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                    }) { Text(stringResource(R.string.call)) }
                }
            }
        }
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val message = context.getString(R.string.sos_share_message)
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
                context.startActivity(Intent.createChooser(share, context.getString(R.string.share_sos)))
            }
        ) { Text(stringResource(R.string.share_sos)) }
        Text(stringResource(R.string.sos_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsScreen() {
    var showPrivacy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.settings_heading), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.language_heading), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        listOf("en" to R.string.language_english, "sd" to R.string.language_sindhi, "ur" to R.string.language_urdu).forEach { (tag, label) ->
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag)) }
            ) { Text(stringResource(label)) }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.privacy_title), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.privacy_summary), Modifier.padding(top = 4.dp))
                TextButton(onClick = { showPrivacy = true }) { Text(stringResource(R.string.read_privacy)) }
            }
        }
        Text(stringResource(R.string.settings_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text(stringResource(R.string.privacy_title)) },
            text = { Text(stringResource(R.string.privacy_policy)) },
            confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text(stringResource(R.string.close)) } }
        )
    }
}

@Composable
private fun InfoCard(title: String, detail: String, source: String? = null) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(detail, Modifier.padding(top = 4.dp))
            source?.let { Text(it, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
        }
    }
}
