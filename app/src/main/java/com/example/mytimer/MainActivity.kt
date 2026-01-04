package com.example.mytimer

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mytimer.ui.theme.MytimerTheme
import com.example.mytimer.viewmodel.AnnouncementMode
import com.example.mytimer.viewmodel.TimerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MytimerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    TimerScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun TimerScreen(
    viewModel: TimerViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isRunning by viewModel.isRunning.collectAsState()
    val selectedInterval by viewModel.selectedIntervalMinutes.collectAsState()
    val selectedMode by viewModel.selectedMode.collectAsState()
    val isTtsReady by viewModel.isTtsReady.collectAsState()

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = context.getSystemService(PowerManager::class.java)
            if (!powerManager.isIgnoringBatteryOptimizations(context.packageName)) {
                val intent = Intent().apply {
                    action = Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                    data = Uri.parse("package:${context.packageName}")
                }
                context.startActivity(intent)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(
            text = "定时报时器",
            style = MaterialTheme.typography.headlineMedium
        )

        // Status
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Text(
                text = if (isRunning) "正在运行" else "已停止",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.titleMedium
            )
        }

        HorizontalDivider()

        // Interval Selection
        Text(text = "选择间隔时间 (分钟):", style = MaterialTheme.typography.titleMedium)
        IntervalSelector(
            selectedInterval = selectedInterval,
            onIntervalSelected = { viewModel.setInterval(it) },
            enabled = !isRunning
        )

        HorizontalDivider()

        // Mode Selection
        Text(text = "选择报时模式:", style = MaterialTheme.typography.titleMedium)
        ModeSelector(
            selectedMode = selectedMode,
            onModeSelected = { viewModel.setMode(it) },
            enabled = !isRunning
        )

        Spacer(modifier = Modifier.weight(1f))

        // Test Button
        OutlinedButton(
            onClick = { viewModel.testAnnouncement() },
            enabled = if (selectedMode == AnnouncementMode.TIME) isTtsReady else true,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = if (selectedMode == AnnouncementMode.TIME && !isTtsReady) "语音引擎初始化中..." else "测试当前声音",
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Start/Stop Button
        Button(
            onClick = { viewModel.toggleTimer() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = if (isRunning) "停止" else "开始",
                style = MaterialTheme.typography.titleLarge
            )
        }
    }
}

@Composable
fun IntervalSelector(
    selectedInterval: Int,
    onIntervalSelected: (Int) -> Unit,
    enabled: Boolean
) {
    val intervals = listOf(5, 10, 15, 20, 30, 60)
    
    // Using a FlowRow or simplified Column of Rows if FlowRow is experimental/not available
    // Since we have 5 items, let's just use a simple vertical list of RadioButtons or a custom grid
    // Or just a Dropdown. Let's try a simple wrapped layout logic with rows.
    
    Column(horizontalAlignment = Alignment.Start) {
        intervals.chunked(3).forEach { rowIntervals ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                rowIntervals.forEach { interval ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .selectable(
                                selected = (selectedInterval == interval),
                                onClick = { if (enabled) onIntervalSelected(interval) },
                                role = Role.RadioButton,
                                enabled = enabled
                            )
                            .padding(8.dp)
                    ) {
                        RadioButton(
                            selected = (selectedInterval == interval),
                            onClick = null, // null recommended for accessibility with selectable
                            enabled = enabled
                        )
                        Text(
                            text = "$interval 分",
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModeSelector(
    selectedMode: AnnouncementMode,
    onModeSelected: (AnnouncementMode) -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(
            AnnouncementMode.TIME to "报时",
            AnnouncementMode.SOUND to "音效"
        ).forEach { (mode, text) ->
            Row(
                Modifier
                    .height(56.dp)
                    .selectable(
                        selected = (selectedMode == mode),
                        onClick = { if (enabled) onModeSelected(mode) },
                        role = Role.RadioButton,
                        enabled = enabled
                    )
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = (selectedMode == mode),
                    onClick = null,
                    enabled = enabled
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TimerScreenPreview() {
    MytimerTheme {
        TimerScreen()
    }
}
