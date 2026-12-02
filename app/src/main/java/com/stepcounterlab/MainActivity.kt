package com.stepcounterlab

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

class MainActivity : ComponentActivity(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private var baseSteps by mutableFloatStateOf(-1f)
    private var liveSteps by mutableIntStateOf(0)
    private var sensorAvailable by mutableStateOf(false)
    private var permissionGranted by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissionGranted = it
        if (it) startSensor()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        sensorAvailable = stepSensor != null
        permissionGranted = Build.VERSION.SDK_INT < 29 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        if (permissionGranted) startSensor()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF2563EB), background = Color(0xFFF4F7FB), surface = Color.White
            )) {
                StepDashboard(
                    steps = liveSteps,
                    available = sensorAvailable,
                    permission = permissionGranted,
                    onPermission = {
                        if (Build.VERSION.SDK_INT >= 29) permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        else { permissionGranted = true; startSensor() }
                    }
                )
            }
        }
    }

    private fun startSensor() {
        stepSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_STEP_COUNTER) {
            if (baseSteps < 0f) baseSteps = event.values[0]
            liveSteps = (event.values[0] - baseSteps).roundToInt().coerceAtLeast(0)
        }
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    override fun onPause() { super.onPause(); sensorManager.unregisterListener(this) }
    override fun onResume() { super.onResume(); if (permissionGranted) startSensor() }
}

@Composable
fun StepDashboard(steps: Int, available: Boolean, permission: Boolean, onPermission: () -> Unit) {
    var demoSteps by remember { mutableIntStateOf(0) }
    var demoMode by remember { mutableStateOf(false) }
    val shownSteps = if (demoMode) demoSteps else steps
    val progress = (shownSteps / 10000f).coerceIn(0f, 1f)
    val bg = Color(0xFFF4F7FB)
    Column(Modifier.fillMaxSize().background(bg).padding(22.dp)) {
        Text("StepCounterLab", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172554))
        Text("Your daily movement, made simple", color = Color(0xFF64748B), modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(28.dp))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (demoMode) "DEMO STEPS" else "TODAY'S STEPS", color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
                Spacer(Modifier.height(18.dp))
                Box(Modifier.size(210.dp).background(Color(0xFFE8F0FF), CircleShape), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("%,d".format(shownSteps), fontSize = 42.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                        Text("steps", color = Color(0xFF64748B))
                    }
                }
                Spacer(Modifier.height(18.dp))
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(9.dp), color = Color(0xFF2563EB), trackColor = Color(0xFFE2E8F0))
                Spacer(Modifier.height(8.dp))
                Text("${(progress * 100).roundToInt()}% of 10,000 step goal", color = Color(0xFF64748B))
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Distance", "%.2f km".format(shownSteps * 0.0007), Modifier.weight(1f))
            StatCard("Calories", "${(shownSteps * 0.04).roundToInt()} kcal", Modifier.weight(1f))
        }
        Spacer(Modifier.height(18.dp))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Demo mode", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Switch(checked = demoMode, onCheckedChange = { demoMode = it })
                }
                Text("Simulated steps stay inside this app and are never sent to Google Fit.", fontSize = 12.sp, color = Color(0xFF64748B))
                if (demoMode) {
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { demoSteps = (demoSteps - 500).coerceAtLeast(0) }, modifier = Modifier.weight(1f)) { Text("-500") }
                        Button(onClick = { demoSteps += 500 }, modifier = Modifier.weight(1f)) { Text("+500") }
                        OutlinedButton(onClick = { demoSteps = 0 }, modifier = Modifier.weight(1f)) { Text("Reset") }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (!available) Text("This phone does not expose a step-counter sensor. You can still try Demo mode.", color = Color(0xFFB45309), fontSize = 13.sp)
        else if (!permission) Button(onClick = onPermission, modifier = Modifier.fillMaxWidth()) { Text("Allow activity recognition") }
        else Text("Live count uses your phone's hardware step sensor. Counts may reset when the app is reinstalled.", color = Color(0xFF64748B), fontSize = 12.sp)
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(18.dp)) {
            Text(label, color = Color(0xFF64748B), fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Text(value, color = Color(0xFF172554), fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
    }
}
