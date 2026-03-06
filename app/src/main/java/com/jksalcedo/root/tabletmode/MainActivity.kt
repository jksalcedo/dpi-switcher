package com.jksalcedo.root.tabletmode

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jksalcedo.root.tabletmode.ui.theme.TabletModeTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val deviceDpi = getDeviceDpi()
        val physicalWidthPx = getPhysicalWidthPx()

        setContent {
            TabletModeTheme {
                val prefs = remember { DpiPreferences(this@MainActivity) }
                MainScreen(prefs, deviceDpi, physicalWidthPx)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun getDeviceDpi(): Int {
        val metrics = DisplayMetrics()
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        return metrics.densityDpi
    }

    @Suppress("DEPRECATION")
    private fun getPhysicalWidthPx(): Int {
        val metrics = DisplayMetrics()
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        return minOf(metrics.widthPixels, metrics.heightPixels)
    }
}

fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val serviceName = "${context.packageName}/${DpiSwitcherService::class.java.canonicalName}"
    return enabledServices.contains(serviceName)
}

fun checkRootAccess(): Boolean {
    return try {
        val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
        process.waitFor() == 0
    } catch (_: Exception) {
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(prefs: DpiPreferences, deviceDpi: Int, physicalWidthPx: Int) {
    val context = LocalContext.current
    var serviceEnabled by remember { mutableStateOf(isAccessibilityServiceEnabled(context)) }
    var hasRoot by remember { mutableStateOf<Boolean?>(null) }

    var targetSwDp by remember { mutableStateOf(prefs.targetSmallestWidthDp.toString()) }
    var phoneDensity by remember { mutableStateOf(prefs.targetPhoneDensity.toString()) }
    var targetPackages by remember { mutableStateOf(prefs.targetPackages) }
    var useDeviceDefault by remember { mutableStateOf(false) }

    val calculatedDensity = targetSwDp.toIntOrNull()?.let { sw ->
        if (sw > 0) physicalWidthPx * 160 / sw else null
    }

    val calculatedPhoneDensity = phoneDensity.toIntOrNull()?.let { pd ->
        if (pd > 0) physicalWidthPx * 160 / pd else null
    }

    LaunchedEffect(Unit) {
        hasRoot = checkRootAccess()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                serviceEnabled = isAccessibilityServiceEnabled(context)
                targetPackages = prefs.targetPackages
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("DPI Switcher") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Root warning
            if (hasRoot == false) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Root Access Required",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Grant root (su) permission via Magisk, KernelSU, etc.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // Service status
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (serviceEnabled)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            if (serviceEnabled) "Service Active" else "Service Inactive",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Device: ${physicalWidthPx}px wide · ${deviceDpi}dpi",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    FilledTonalButton(onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }) {
                        Text("Settings")
                    }
                }
            }

            // Tablet metrics
            Text("Tablet Metrics", style = MaterialTheme.typography.titleSmall)

            OutlinedTextField(
                value = targetSwDp,
                onValueChange = { targetSwDp = it },
                label = { Text("Smallest Width (dp)") },
                supportingText = {
                    if (calculatedDensity != null) {
                        Text("Will set density to $calculatedDensity (from ${physicalWidthPx}px)")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Phone metrics
            Text("Phone Metrics", style = MaterialTheme.typography.titleSmall)

            OutlinedTextField(
                value = phoneDensity,
                onValueChange = { phoneDensity = it },
                label = { Text("Smallest Width (dp)") },
                supportingText = {
                    if (calculatedPhoneDensity != null) {
                        Text("Will set density to $calculatedPhoneDensity (from ${physicalWidthPx}px)")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                enabled = !useDeviceDefault,
                modifier = Modifier.fillMaxWidth()
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = useDeviceDefault,
                    onCheckedChange = {
                        useDeviceDefault = it
                        if (it) phoneDensity = deviceDpi.toString()
                    }
                )
                Text("Use device default")
            }

            // Apply button
            Button(
                onClick = {
                    targetSwDp.toIntOrNull()?.let { prefs.targetSmallestWidthDp = it }
                    phoneDensity.toIntOrNull()?.let { pd ->
                        prefs.targetPhoneDensity = pd
                        val density = physicalWidthPx * 160 / pd
                        try {
                            Runtime.getRuntime().exec(arrayOf("su", "-c", "wm density $density"))
                        } catch (_: Exception) { }
                    }
                    Toast.makeText(context, "Settings applied", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Apply")
            }

            HorizontalDivider()

            // Target apps
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Target Apps", style = MaterialTheme.typography.titleSmall)
                FilledTonalButton(onClick = {
                    context.startActivity(Intent(context, AppSelectionActivity::class.java))
                }) {
                    Text("Select")
                }
            }

            if (targetPackages.isEmpty()) {
                Text(
                    "No apps selected",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                targetPackages.sorted().forEach { pkg ->
                    val pm = context.packageManager
                    val label = try {
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                    } catch (_: Exception) {
                        pkg
                    }
                    Text(
                        "$label\n$pkg",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}