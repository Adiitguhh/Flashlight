package com.example.senter

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FlashlightStore.init(this)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        val torch = Torch(this)
        val addTile: (() -> Unit)? = if (Build.VERSION.SDK_INT >= 33) ({ requestTile() }) else null

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    FlashlightScreen(torch.hasFlash, torch.supportsBrightness, addTile)
                }
            }
        }
    }

    private fun requestTile() {
        if (Build.VERSION.SDK_INT < 33) return
        getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(this, FlashlightTileService::class.java),
            getString(R.string.tile_label),
            Icon.createWithResource(this, R.drawable.ic_flashlight),
            mainExecutor,
        ) { }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlashlightScreen(
    hasFlash: Boolean,
    supportsBrightness: Boolean,
    onAddTile: (() -> Unit)?,
) {
    val context = LocalContext.current
    val state by FlashlightStore.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text("Senter", style = MaterialTheme.typography.headlineMedium)

        if (!hasFlash) {
            Text("Perangkat ini tidak memiliki lampu flash.", color = MaterialTheme.colorScheme.error)
        }

        // Tombol ON / OFF
        Box(
            modifier = Modifier
                .size(180.dp)
                .clip(CircleShape)
                .background(if (state.isOn) Color(0xFFFFC107) else MaterialTheme.colorScheme.surfaceVariant)
                .clickable(enabled = hasFlash, role = Role.Button) { FlashlightController.toggle(context) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (state.isOn) "ON" else "OFF",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = if (state.isOn) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Kecerahan
        Column(Modifier.fillMaxWidth()) {
            Text("Kecerahan: ${state.brightness}%", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = state.brightness.toFloat(),
                onValueChange = { FlashlightStore.setBrightness(it.roundToInt()) },
                valueRange = 0f..100f,
                enabled = hasFlash && supportsBrightness,
            )
            if (hasFlash && !supportsBrightness) {
                Text(
                    "Pengaturan kecerahan butuh Android 13+ dan HP yang mendukungnya.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        // Kedipan
        Column(Modifier.fillMaxWidth()) {
            Text("Kedipan", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BlinkMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.blink == mode,
                        onClick = { FlashlightStore.setBlink(mode) },
                        label = { Text(mode.label) },
                        enabled = hasFlash,
                    )
                }
            }
        }

        // Quick Settings
        if (onAddTile != null) {
            OutlinedButton(onClick = onAddTile) { Text("Tambah ke Quick Settings") }
        } else {
            Text(
                "Tambah tile: tarik panel Quick Settings, ketuk ikon pensil, lalu seret \"Senter\".",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
