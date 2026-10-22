package org.cygnusx1.openbu.ui

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.text.format.DateFormat
import android.util.Log
import java.util.Calendar
import java.text.SimpleDateFormat
import org.cygnusx1.openbu.data.PrinterSeries
import org.cygnusx1.openbu.data.printerSeriesFromSerial
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import org.cygnusx1.openbu.R
import org.cygnusx1.openbu.data.FilamentProfile
import org.cygnusx1.openbu.data.AmsDryingPresets
import org.cygnusx1.openbu.network.AmsDryer
import org.cygnusx1.openbu.network.AmsTray
import org.cygnusx1.openbu.network.AmsUnit
import org.cygnusx1.openbu.network.FilamentBackupGroup
import org.cygnusx1.openbu.data.HmsLookup
import org.cygnusx1.openbu.data.HmsWikiResult
import org.cygnusx1.openbu.network.PrinterStatus
import org.cygnusx1.openbu.network.SavedPrinter
import androidx.compose.ui.platform.LocalLocale

private val HorizontalCardPadding = 4.dp
private val VerticalCardPadding = 4.dp

@Composable
fun DashboardScreen(
    frame: Bitmap?,
    fps: Float,
    isLightOn: Boolean?,
    isMqttConnected: Boolean,
    printerStatus: PrinterStatus,
    printerName: String,
    serialNumber: String,
    availablePrinters: List<SavedPrinter> = emptyList(),
    onSelectPrinter: (SavedPrinter) -> Unit = {},
    showMainStream: Boolean,
    onShowMainStreamChanged: (Boolean) -> Unit,
    internalRtspPlayer: ExoPlayer?,
    rtspPlayer: ExoPlayer?,
    externalVlcContent: (@Composable (Modifier) -> Unit)? = null,
    isReconnecting: Boolean = false,
    mjpegCameraFailed: Boolean = false,
    noRouteToHost: String? = null,
    onToggleLight: (Boolean) -> Unit,
    onOpenFullscreen: () -> Unit,
    onOpenInternalRtspFullscreen: () -> Unit,
    onOpenRtspFullscreen: () -> Unit,
    onDisconnect: () -> Unit,
    onReconnect: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPrinterSettings: () -> Unit,
    onOpenFileManager: () -> Unit,
    onOpenTimelapse: () -> Unit,
    onOpenSkipObjects: () -> Unit,
    onSetSpeedLevel: (Int) -> Unit,
    onSetNozzleTemperature: (Int) -> Unit,
    onSetNozzleTemperatureForTool: (Int, Int) -> Unit,
    onSetBedTemperature: (Int) -> Unit,
    onSetChamberTemperature: (Int) -> Unit,
    chamberSetError: Int? = null,
    onDismissChamberSetError: () -> Unit = {},
    onSetFanSpeed: (Int, Int) -> Unit,
    onStartAmsDrying: (amsId: Int, filament: String, temp: Int, hours: Int, coolingTemp: Int) -> Unit,
    onStopAmsDrying: (amsId: Int) -> Unit,
    onPrinterActionCommand: (String) -> Unit,
    filaments: List<FilamentProfile> = emptyList(),
    onSetFilament: (Int, Int, FilamentProfile, String, Int?) -> Unit = { _, _, _, _, _ -> },
    relayEnabled: Boolean = false,
    onRelayEnabledChanged: (Boolean) -> Unit = {},
    isRelayed: Boolean = false,
    onEnterPip: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val series = printerSeriesFromSerial(serialNumber)
    val isEnclosed = series.isEnclosed
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showHmsDialog by remember { mutableStateOf(false) }
    var showNozzleDialog by remember { mutableStateOf(false) }
    var nozzleDialogTool by remember { mutableStateOf<Int?>(null) }
    var showBedDialog by remember { mutableStateOf(false) }
    var showChamberDialog by remember { mutableStateOf(false) }
    var chamberHeatingConfirmTemp by remember { mutableStateOf<Int?>(null) }
    var showPartFanDialog by remember { mutableStateOf(false) }
    var showAuxFanDialog by remember { mutableStateOf(false) }
    var showChamberFanDialog by remember { mutableStateOf(false) }
    var dryingDialogAmsId by remember { mutableStateOf<String?>(null) }
    var filamentEditTarget by remember { mutableStateOf<FilamentEditTarget?>(null) }
    val dashboardPrefs = remember { context.getSharedPreferences("dashboard_prefs", Context.MODE_PRIVATE) }
    var splitFraction by remember {
        mutableFloatStateOf(dashboardPrefs.getFloat("landscape_split_ratio", 0.62f).coerceIn(0.20f, 0.85f))
    }
    var isDraggingSplitter by remember { mutableStateOf(false) }

    filamentEditTarget?.let { target ->
        FilamentEditDialog(
            currentType = target.type,
            currentColor = target.color,
            currentTrayInfoIdx = target.trayInfoIdx,
            filaments = filaments,
            onConfirm = { profile, colorHex ->
                onSetFilament(target.amsId, target.trayId, profile, colorHex, target.extSpoolId)
                filamentEditTarget = null
            },
            onDismiss = { filamentEditTarget = null },
        )
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    if (showNozzleDialog) {
        TemperatureDialog(
            title = stringResource(R.string.nozzle_temperature),
            presetKey = "nozzle_presets",
            currentTemp = printerStatus.nozzleTargetTemper.toInt(),
            maxTemp = series.maxNozzleTemp,
            onDismiss = { showNozzleDialog = false },
            onConfirm = { temp ->
                onSetNozzleTemperature(temp)
                showNozzleDialog = false
            },
        )
    }

    nozzleDialogTool?.let { tool ->
        val sortedNozzles = printerStatus.nozzles.sortedByDescending { it.id }
        val nzIndex = sortedNozzles.indexOfFirst { it.id == tool }
        val nz = sortedNozzles.getOrNull(nzIndex)
        TemperatureDialog(
            title = when (tool) {
                0 -> stringResource(R.string.right_nozzle_temperature)
                1 -> stringResource(R.string.left_nozzle_temperature)
                else -> stringResource(R.string.nozzle_n_temperature, nzIndex + 1)
            },
            presetKey = "nozzle_presets",
            currentTemp = (nz?.targetTemper ?: nz?.temper ?: 0f).toInt(),
            maxTemp = series.maxNozzleTemp,
            onDismiss = { nozzleDialogTool = null },
            onConfirm = { temp ->
                onSetNozzleTemperatureForTool(tool, temp)
                nozzleDialogTool = null
            },
        )
    }

    if (showBedDialog) {
        TemperatureDialog(
            title = stringResource(R.string.bed_temperature),
            presetKey = "bed_presets",
            currentTemp = printerStatus.bedTargetTemper.toInt(),
            maxTemp = series.maxBedTemp,
            onDismiss = { showBedDialog = false },
            onConfirm = { temp ->
                onSetBedTemperature(temp)
                showBedDialog = false
            },
        )
    }

    // Same rules as BambuStudio: no change in cooling mode during a print, and a target
    // at or above the heating threshold needs a confirmation unless already heating.
    val maxChamberTemp = series.maxChamberTemp
    if (showChamberDialog && maxChamberTemp != null) {
        if (printerStatus.airDuctMode == 0 && printerStatus.gcodeState in setOf("RUNNING", "PAUSE", "PREPARE", "SLICING")) {
            AlertDialog(
                onDismissRequest = { showChamberDialog = false },
                title = { Text(stringResource(R.string.chamber_temperature)) },
                text = { Text(stringResource(R.string.chamber_cooling_mode_blocked)) },
                confirmButton = {
                    TextButton(onClick = { showChamberDialog = false }) { Text(stringResource(R.string.ok)) }
                },
            )
        } else {
            TemperatureDialog(
                title = stringResource(R.string.chamber_temperature),
                presetKey = "chamber_presets",
                currentTemp = printerStatus.chamberTargetTemper.toInt(),
                maxTemp = maxChamberTemp,
                minTemp = 40,
                onDismiss = { showChamberDialog = false },
                onConfirm = { temp ->
                    val heatingModeTemp = series.chamberHeatingModeTemp
                    if (heatingModeTemp != null && temp >= heatingModeTemp && printerStatus.airDuctMode != 1) {
                        chamberHeatingConfirmTemp = temp
                    } else {
                        onSetChamberTemperature(temp)
                    }
                    showChamberDialog = false
                },
            )
        }
    }

    chamberHeatingConfirmTemp?.let { temp ->
        AlertDialog(
            onDismissRequest = { chamberHeatingConfirmTemp = null },
            title = { Text(stringResource(R.string.chamber_heating_mode_title)) },
            text = { Text(stringResource(R.string.chamber_heating_mode_message, series.chamberHeatingModeTemp ?: 0)) },
            confirmButton = {
                TextButton(onClick = {
                    onSetChamberTemperature(temp)
                    chamberHeatingConfirmTemp = null
                }) { Text(stringResource(R.string.set)) }
            },
            dismissButton = {
                TextButton(onClick = { chamberHeatingConfirmTemp = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (chamberSetError == -2) {
        AlertDialog(
            onDismissRequest = onDismissChamberSetError,
            title = { Text(stringResource(R.string.chamber_temperature)) },
            text = { Text(stringResource(R.string.chamber_low_temp_filament_blocked)) },
            confirmButton = {
                TextButton(onClick = onDismissChamberSetError) { Text(stringResource(R.string.ok)) }
            },
        )
    }

    if (showPartFanDialog) {
        Log.d("FanControl", "Part fan dialog opened: currentPwm=${printerStatus.coolingFanSpeed} (${kotlin.math.round(printerStatus.coolingFanSpeed * 100f / 255f).toInt()}%)")
        FanSpeedDialog(
            title = stringResource(R.string.part_fan_speed),
            presetKey = "part_fan_presets",
            currentSpeedPwm = printerStatus.coolingFanSpeed,
            onDismiss = { showPartFanDialog = false },
            onConfirm = { percent ->
                val pwm = kotlin.math.round(percent * 255f / 100f).toInt()
                Log.d("FanControl", "Part fan confirm: percent=$percent -> pwm=$pwm (fan=1)")
                onSetFanSpeed(1, pwm)
                showPartFanDialog = false
            },
        )
    }

    if (showAuxFanDialog) {
        Log.d("FanControl", "Aux fan dialog opened: currentPwm=${printerStatus.bigFan1Speed} (${kotlin.math.round(printerStatus.bigFan1Speed * 100f / 255f).toInt()}%)")
        FanSpeedDialog(
            title = stringResource(R.string.aux_fan_speed),
            presetKey = "aux_fan_presets",
            currentSpeedPwm = printerStatus.bigFan1Speed,
            onDismiss = { showAuxFanDialog = false },
            onConfirm = { percent ->
                val pwm = kotlin.math.round(percent * 255f / 100f).toInt()
                Log.d("FanControl", "Aux fan confirm: percent=$percent -> pwm=$pwm (fan=2)")
                onSetFanSpeed(2, pwm)
                showAuxFanDialog = false
            },
        )
    }

    if (showChamberFanDialog) {
        Log.d("FanControl", "Chamber fan dialog opened: currentPwm=${printerStatus.bigFan2Speed} (${kotlin.math.round(printerStatus.bigFan2Speed * 100f / 255f).toInt()}%)")
        FanSpeedDialog(
            title = stringResource(R.string.chamber_fan_speed),
            presetKey = "chamber_fan_presets",
            currentSpeedPwm = printerStatus.bigFan2Speed,
            onDismiss = { showChamberFanDialog = false },
            onConfirm = { percent ->
                val pwm = kotlin.math.round(percent * 255f / 100f).toInt()
                Log.d("FanControl", "Chamber fan confirm: percent=$percent -> pwm=$pwm (fan=3)")
                onSetFanSpeed(3, pwm)
                showChamberFanDialog = false
            },
        )
    }

    dryingDialogAmsId?.let { amsId ->
        val unit = printerStatus.amsUnits.firstOrNull { it.id == amsId }
        val dryer = unit?.dryer
        if (unit != null && dryer != null) {
            AmsDryingDialog(
                unit = unit,
                dryer = dryer,
                printing = printerStatus.gcodeState in setOf("RUNNING", "PAUSE", "PREPARE", "SLICING"),
                onStart = { filament, temp, hours, coolingTemp ->
                    onStartAmsDrying(amsId.toInt(), filament, temp, hours, coolingTemp)
                    dryingDialogAmsId = null
                },
                onStop = {
                    onStopAmsDrying(amsId.toInt())
                    dryingDialogAmsId = null
                },
                onDismiss = { dryingDialogAmsId = null },
            )
        }
    }

    if (showHmsDialog) {
        AlertDialog(
            onDismissRequest = { showHmsDialog = false },
            title = { Text(stringResource(R.string.hms_errors)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    printerStatus.hmsErrors.forEach { err ->
                        val result = HmsLookup.resolve(context, err.hmsCode, series)
                        val description = HmsLookup.description(context, serialNumber, err.hmsCode)
                        // Written with dashes, the way Bambu's wiki and forum write the codes.
                        val code = err.hmsCode.replace('_', '-')
                        Column {
                            SelectionContainer {
                                Column {
                                    if (description != null) {
                                        Text(
                                            text = description,
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = code,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                        if (result is HmsWikiResult.NoMatch && result.availablePaths.isNotEmpty()) {
                                            Text(
                                                text = stringResource(R.string.available_paths, result.availablePaths.joinToString(", ")),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                if (result is HmsWikiResult.Match) {
                                    TextButton(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_VIEW,
                                                Uri.parse(result.url))
                                            context.startActivity(intent)
                                        },
                                        contentPadding = PaddingValues(0.dp),
                                    ) {
                                        Text(stringResource(R.string.view_on_bambu_wiki))
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        context.startActivity(Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://www.google.com/search?q=" + Uri.encode("Bambu Lab HMS $code")),
                                        ))
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                ) {
                                    Text(stringResource(R.string.search_the_web))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHmsDialog = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }

    if (showSpeedDialog) {
        SpeedLevelDialog(
            currentLevel = printerStatus.spdLvl,
            onDismiss = { showSpeedDialog = false },
            onConfirm = { level ->
                onSetSpeedLevel(level)
                showSpeedDialog = false
            },
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
                Spacer(modifier = Modifier.height(VerticalCardPadding))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                if (availablePrinters.size > 1) {
                    // More than one known printer (saved or in-memory mock) — let the
                    // name double as a picker to switch without leaving the dashboard.
                    var printerMenuExpanded by remember { mutableStateOf(false) }
                    Box {
                        Row(
                            modifier = Modifier
                                .clickable { printerMenuExpanded = true }
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = printerName.ifBlank { serialNumber },
                                // No explicit style: inherit the same ambient text style the
                                // NavigationDrawerItem labels below use, so the picker matches them
                                // exactly and scales with the system font/display size.
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = stringResource(R.string.select_printer),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = printerMenuExpanded,
                            onDismissRequest = { printerMenuExpanded = false },
                        ) {
                            availablePrinters.forEach { printer ->
                                val isCurrent = printer.serialNumber == serialNumber
                                DropdownMenuItem(
                                    text = { Text(printer.deviceName.ifBlank { printer.serialNumber }) },
                                    onClick = {
                                        printerMenuExpanded = false
                                        if (!isCurrent) {
                                            scope.launch { drawerState.close() }
                                            onSelectPrinter(printer)
                                        }
                                    },
                                    trailingIcon = if (isCurrent) {
                                        { Icon(Icons.Filled.Check, contentDescription = null) }
                                    } else null,
                                )
                            }
                        }
                    }
                } else if (printerName.isNotBlank()) {
                    Text(
                        text = printerName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.back_to_connections)) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onDisconnect()
                    },
                    icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.reconnect)) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onReconnect()
                    },
                    icon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.printer_settings)) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onOpenPrinterSettings()
                    },
                    icon = { Icon(Icons.Filled.Print, contentDescription = null) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.file_manager)) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onOpenFileManager()
                    },
                    icon = { Icon(Icons.Filled.Folder, contentDescription = null) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.timelapses)) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onOpenTimelapse()
                    },
                    icon = { Icon(Icons.Filled.Videocam, contentDescription = null) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.skip_objects)) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onOpenSkipObjects()
                    },
                    icon = { Icon(Icons.Filled.Close, contentDescription = null) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.settings)) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onOpenSettings()
                    },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.remote_relay),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = relayEnabled,
                        onCheckedChange = onRelayEnabledChanged,
                    )
                }
            }
        },
    ) {
    Scaffold { innerPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(innerPadding)
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = stringResource(R.string.cd_menu),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (printerName.isNotBlank()) {
                        Text(
                            text = " • $printerName",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isReconnecting) {
                        Spacer(modifier = Modifier.width(8.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                    if (printerStatus.hmsErrors.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = { showHmsDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.hms_error_label),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
                IconButton(onClick = { showSpeedDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = stringResource(R.string.print_speed),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
            if (noRouteToHost != null || mjpegCameraFailed) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (noRouteToHost != null) {
                        Text(
                            text = noRouteToHost,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        if (!isReconnecting) {
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(onClick = onReconnect) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                    if (mjpegCameraFailed) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.camera_two_connection_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            // Two-pane landscape layout with adjustable divider: Video on left, Assets on right
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val totalWidthPx = constraints.maxWidth.toFloat()
                val totalWidthDp = maxWidth
                val dividerTouchWidth = 24.dp
                val availableContentWidth = (totalWidthDp - dividerTouchWidth).coerceAtLeast(0.dp)
                val leftWidthDp = availableContentWidth * splitFraction
                val rightWidthDp = availableContentWidth * (1f - splitFraction)

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.Top,
                ) {
                    // Left pane: Video feed and Chamber light
                    Column(
                        modifier = Modifier
                            .width(leftWidthDp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        DashboardMediaSection(
                            showMainStream = showMainStream,
                            internalRtspPlayer = internalRtspPlayer,
                            frame = frame,
                            fps = fps,
                            isRelayed = isRelayed,
                            rtspPlayer = rtspPlayer,
                            externalVlcContent = externalVlcContent,
                            isLightOn = isLightOn,
                            isMqttConnected = isMqttConnected,
                            onOpenFullscreen = onOpenFullscreen,
                            onOpenInternalRtspFullscreen = onOpenInternalRtspFullscreen,
                            onOpenRtspFullscreen = onOpenRtspFullscreen,
                            onEnterPip = onEnterPip,
                            onToggleLight = onToggleLight,
                            onShowMainStreamChanged = onShowMainStreamChanged,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Draggable vertical divider with touch handle and visual affordance
                    Box(
                        modifier = Modifier
                            .width(dividerTouchWidth)
                            .fillMaxHeight()
                            .pointerInput(totalWidthPx) {
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        isDraggingSplitter = true
                                    },
                                    onDragEnd = {
                                        isDraggingSplitter = false
                                        dashboardPrefs.edit().putFloat("landscape_split_ratio", splitFraction).apply()
                                    },
                                    onDragCancel = {
                                        isDraggingSplitter = false
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        if (totalWidthPx > 0f) {
                                            val delta = dragAmount / totalWidthPx
                                            splitFraction = (splitFraction + delta).coerceIn(0.20f, 0.85f)
                                        }
                                    }
                                )
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        splitFraction = 0.62f
                                        dashboardPrefs.edit().putFloat("landscape_split_ratio", 0.62f).apply()
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        // Vertical guide line
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(
                                    if (isDraggingSplitter) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                        )

                        // Centered grab handle pill
                        Surface(
                            modifier = Modifier
                                .width(if (isDraggingSplitter) 8.dp else 6.dp)
                                .height(64.dp),
                            shape = RoundedCornerShape(4.dp),
                            color = if (isDraggingSplitter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            tonalElevation = if (isDraggingSplitter) 6.dp else 2.dp,
                            shadowElevation = if (isDraggingSplitter) 4.dp else 1.dp,
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                repeat(3) { index ->
                                    Box(
                                        modifier = Modifier
                                            .size(width = 3.dp, height = 3.dp)
                                            .background(
                                                color = if (isDraggingSplitter) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.surface,
                                                shape = CircleShape
                                            )
                                    )
                                    if (index < 2) Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                        }

                        // Percentage badge tooltip when actively dragging
                        if (isDraggingSplitter) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.inverseSurface,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${(splitFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.inverseOnSurface,
                                )
                            }
                        }
                    }

                    // Right pane: Assets (Print status, temps & fans, AMS, external spool)
                    Column(
                        modifier = Modifier
                            .width(rightWidthDp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        DashboardAssetsSection(
                            printerStatus = printerStatus,
                            series = series,
                            isEnclosed = isEnclosed,
                            isLandscape = true,
                            paneWidthDp = rightWidthDp,
                            onPrinterActionCommand = onPrinterActionCommand,
                            onShowNozzleDialog = { showNozzleDialog = true },
                            onShowNozzleToolDialog = { nozzleDialogTool = it },
                            onShowBedDialog = { showBedDialog = true },
                            onShowChamberDialog = { showChamberDialog = true },
                            onShowPartFanDialog = { showPartFanDialog = true },
                            onShowAuxFanDialog = { showAuxFanDialog = true },
                            onShowChamberFanDialog = { showChamberFanDialog = true },
                            onShowDryingDialog = { dryingDialogAmsId = it },
                            onEditFilament = { filamentEditTarget = it },
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        } else {
            // Portrait top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { scope.launch { drawerState.open() } },
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = stringResource(R.string.cd_menu),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (isReconnecting) {
                            Spacer(modifier = Modifier.width(8.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                    if (printerName.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = printerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (noRouteToHost != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = noRouteToHost,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        // We only make a single connection attempt, so surface a Retry button right
                        // here once it fails rather than leaving it buried in the navigation drawer.
                        if (!isReconnecting) {
                            Spacer(modifier = Modifier.height(8.dp))
                            FilledTonalButton(onClick = onReconnect) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                    if (mjpegCameraFailed) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.camera_two_connection_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                IconButton(onClick = { showSpeedDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = stringResource(R.string.print_speed),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            // HMS errors sit on their own line below the title bar so the long
            // (debug) app name stays centered without the button overlapping it.
            if (printerStatus.hmsErrors.isNotEmpty()) {
                TextButton(onClick = { showHmsDialog = true }) {
                    Text(
                        text = stringResource(R.string.hms_error_label),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DashboardMediaSection(
                    showMainStream = showMainStream,
                    internalRtspPlayer = internalRtspPlayer,
                    frame = frame,
                    fps = fps,
                    isRelayed = isRelayed,
                    rtspPlayer = rtspPlayer,
                    externalVlcContent = externalVlcContent,
                    isLightOn = isLightOn,
                    isMqttConnected = isMqttConnected,
                    onOpenFullscreen = onOpenFullscreen,
                    onOpenInternalRtspFullscreen = onOpenInternalRtspFullscreen,
                    onOpenRtspFullscreen = onOpenRtspFullscreen,
                    onEnterPip = onEnterPip,
                    onToggleLight = onToggleLight,
                    onShowMainStreamChanged = onShowMainStreamChanged,
                )
                Spacer(modifier = Modifier.height(VerticalCardPadding))
                DashboardAssetsSection(
                    printerStatus = printerStatus,
                    series = series,
                    isEnclosed = isEnclosed,
                    isLandscape = false,
                    onPrinterActionCommand = onPrinterActionCommand,
                    onShowNozzleDialog = { showNozzleDialog = true },
                    onShowNozzleToolDialog = { nozzleDialogTool = it },
                    onShowBedDialog = { showBedDialog = true },
                    onShowChamberDialog = { showChamberDialog = true },
                    onShowPartFanDialog = { showPartFanDialog = true },
                    onShowAuxFanDialog = { showAuxFanDialog = true },
                    onShowChamberFanDialog = { showChamberFanDialog = true },
                    onShowDryingDialog = { dryingDialogAmsId = it },
                    onEditFilament = { filamentEditTarget = it },
                )
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
    } // Scaffold
    } // ModalNavigationDrawer
}

@Composable
private fun DashboardMediaSection(
    showMainStream: Boolean,
    internalRtspPlayer: ExoPlayer?,
    frame: Bitmap?,
    fps: Float,
    isRelayed: Boolean,
    rtspPlayer: ExoPlayer?,
    externalVlcContent: (@Composable (Modifier) -> Unit)?,
    isLightOn: Boolean?,
    isMqttConnected: Boolean,
    onOpenFullscreen: () -> Unit,
    onOpenInternalRtspFullscreen: () -> Unit,
    onOpenRtspFullscreen: () -> Unit,
    onEnterPip: (() -> Unit)?,
    onToggleLight: (Boolean) -> Unit,
    onShowMainStreamChanged: (Boolean) -> Unit,
) {
    val context = LocalContext.current

    // Mini video preview
    if (showMainStream && internalRtspPlayer == null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
                    .clickable { onOpenFullscreen() },
                contentAlignment = Alignment.Center,
            ) {
                if (frame != null) {
                    Image(
                        bitmap = frame.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_camera_preview),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                }

                // FPS badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.fps, fps),
                        color = Color.White,
                        fontSize = 12.sp,
                    )
                }

                // Relayed badge and PiP button
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isRelayed) {
                        Box(
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.relayed),
                                color = Color.White,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    if (onEnterPip != null) {
                        IconButton(
                            onClick = onEnterPip,
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color.Black.copy(alpha = 0.5f), CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = stringResource(R.string.cd_pip),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (frame != null) {
                    ScreenshotButton(
                        onClick = { shareScreenshot(context, frame) },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(VerticalCardPadding))
    }

    // Internal RTSP stream (non-P1 printer built-in camera) — always ExoPlayer
    if (showMainStream && internalRtspPlayer != null) {
        RtspStreamCard(player = internalRtspPlayer, onClick = onOpenInternalRtspFullscreen, isRelayed = isRelayed, onEnterPip = onEnterPip)
        Spacer(modifier = Modifier.height(VerticalCardPadding))
    }

    // External RTSP stream
    if (rtspPlayer != null) {
        RtspStreamCard(player = rtspPlayer, onClick = onOpenRtspFullscreen, isRelayed = isRelayed, onEnterPip = onEnterPip)
        Spacer(modifier = Modifier.height(VerticalCardPadding))
    } else if (externalVlcContent != null) {
        VlcRtspStreamCard(vlcContent = externalVlcContent, onClick = onOpenRtspFullscreen, onEnterPip = onEnterPip)
        Spacer(modifier = Modifier.height(VerticalCardPadding))
    }

    // Chamber light and camera stream switches
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HorizontalCardPadding, vertical = VerticalCardPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.chamber_light),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (isMqttConnected && isLightOn == null) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Switch(
                        checked = isLightOn == true,
                        onCheckedChange = { onToggleLight(it) },
                        enabled = isMqttConnected && isLightOn != null,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.camera),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = showMainStream,
                    onCheckedChange = onShowMainStreamChanged,
                )
            }
        }
    }
}

@Composable
private fun DashboardAssetsSection(
    printerStatus: PrinterStatus,
    series: PrinterSeries,
    isEnclosed: Boolean,
    isLandscape: Boolean,
    paneWidthDp: Dp? = null,
    onPrinterActionCommand: (String) -> Unit,
    onShowNozzleDialog: () -> Unit,
    onShowNozzleToolDialog: (Int) -> Unit,
    onShowBedDialog: () -> Unit,
    onShowChamberDialog: () -> Unit,
    onShowPartFanDialog: () -> Unit,
    onShowAuxFanDialog: () -> Unit,
    onShowChamberFanDialog: () -> Unit,
    onShowDryingDialog: (String) -> Unit,
    onEditFilament: (FilamentEditTarget) -> Unit,
) {
    // Status
    PrintStatusCard(
        printerStatus = printerStatus,
        onPrinterActionCommand = onPrinterActionCommand,
    )

    Spacer(modifier = Modifier.height(VerticalCardPadding))

    // Nozzle, Bed, Chamber & Fan speeds. Collected into a list and laid out in
    // rows of up to three so the cards stay readable on low-res displays
    // instead of crowding a single six-wide row.
    val nozzleCards = mutableListOf<StatusCardSpec>()
    val statusCards = mutableListOf<StatusCardSpec>()
    if (printerStatus.nozzles.size >= 2) {
        // Dual-nozzle printers (X2D/H2D): one card per nozzle, Left (id 1) before Right (id 0)
        printerStatus.nozzles.sortedByDescending { it.id }.forEachIndexed { index, nz ->
            val title = when (nz.id) {
                0 -> stringResource(R.string.right_nozzle)
                1 -> stringResource(R.string.left_nozzle)
                else -> stringResource(R.string.nozzle_n, index + 1)
            }
            val temps = if (nz.temper != null && nz.targetTemper != null) {
                stringResource(R.string.temp_current_target, nz.temper, nz.targetTemper)
            } else {
                stringResource(R.string.temp_unknown)
            }
            val details = listOfNotNull(
                nz.diameter.takeIf { it > 0f }?.let { stringResource(R.string.nozzle_diameter_mm, it) },
                nz.wear.takeIf { it > 0 }?.let { stringResource(R.string.nozzle_wear, it) },
            ).joinToString(" ")
            nozzleCards += StatusCardSpec(
                title = title,
                iconRes = R.drawable.ic_nozzle,
                value = listOf(temps, nozzleTypeLabel(nz.type), details).filter { it.isNotEmpty() }.joinToString("\n"),
                onClick = { onShowNozzleToolDialog(nz.id) },
                active = nz.active,
            )
        }
    } else {
        statusCards += StatusCardSpec(
            title = stringResource(R.string.nozzle),
            iconRes = R.drawable.ic_nozzle,
            value = stringResource(R.string.temp_current_target, printerStatus.nozzleTemper, printerStatus.nozzleTargetTemper),
            onClick = onShowNozzleDialog,
        )
    }
    statusCards += StatusCardSpec(
        title = stringResource(R.string.bed),
        iconRes = R.drawable.ic_bed,
        value = stringResource(R.string.temp_current_target, printerStatus.bedTemper, printerStatus.bedTargetTemper),
        onClick = onShowBedDialog,
    )
    if (series.hasChamberTemp) {
        statusCards += StatusCardSpec(
            title = stringResource(R.string.chamber),
            iconRes = R.drawable.ic_chamber_temp,
            value = if (series.maxChamberTemp != null) {
                stringResource(R.string.temp_current_target, printerStatus.chamberTemper, printerStatus.chamberTargetTemper)
            } else {
                stringResource(R.string.temp_celsius, printerStatus.chamberTemper.toInt())
            },
            onClick = if (series.maxChamberTemp != null) onShowChamberDialog else null,
        )
    }
    statusCards += StatusCardSpec(
        title = stringResource(R.string.part_fan),
        iconRes = R.drawable.ic_part_fan,
        value = stringResource(R.string.percent, fanSpeedPercent(printerStatus.coolingFanSpeed)),
        onClick = onShowPartFanDialog,
    )
    if (isEnclosed) {
        statusCards += StatusCardSpec(
            title = stringResource(R.string.aux_fan),
            iconRes = R.drawable.ic_aux_fan,
            value = stringResource(R.string.percent, fanSpeedPercent(printerStatus.bigFan1Speed)),
            onClick = onShowAuxFanDialog,
        )
        statusCards += StatusCardSpec(
            title = stringResource(R.string.chamber_fan),
            iconRes = R.drawable.ic_chamber_fan,
            value = stringResource(R.string.percent, fanSpeedPercent(printerStatus.bigFan2Speed)),
            onClick = onShowChamberFanDialog,
        )
    }
    if (printerStatus.remoteDrySupported) {
        val dryers = printerStatus.amsUnits.mapNotNull { unit -> unit.dryer?.let { unit to it } }
        dryers.forEach { (unit, dryer) ->
            val amsId = unit.id.toIntOrNull() ?: 0
            statusCards += StatusCardSpec(
                title = if (dryers.size == 1) {
                    stringResource(R.string.ams_drying)
                } else {
                    // Unit names as on the printer: A-D, HT-A for an AMS HT.
                    stringResource(R.string.ams_drying_unit, if (amsId >= 128) "HT-${'A' + (amsId - 128)}" else "${'A' + amsId}")
                },
                iconRes = R.drawable.ic_ams_dry,
                value = if (dryer.status == 2) {
                    stringResource(R.string.ams_dry_card_drying, dryer.targetTemp, dryer.minutesLeft / 60, dryer.minutesLeft % 60)
                } else {
                    dryStatusLabel(dryer.status)
                },
                onClick = { onShowDryingDialog(unit.id) },
                active = !dryer.idle,
            )
        }
    }
    // The two nozzle cards get a row of their own, left nozzle on the left, wide enough
    // for the nozzle material line.
    if (nozzleCards.isNotEmpty()) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            nozzleCards.forEach { card ->
                IconStatusCard(
                    title = card.title,
                    iconRes = card.iconRes,
                    value = card.value,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = card.onClick,
                    active = card.active,
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
    // In landscape, dynamically choose cards per row based on the adjustable pane width
    val cardsPerRow = if (isLandscape) {
        when {
            paneWidthDp != null && paneWidthDp < 260.dp -> 1
            paneWidthDp != null && paneWidthDp < 460.dp -> 2
            paneWidthDp != null && paneWidthDp >= 750.dp -> if (statusCards.size > 5) 6 else statusCards.size
            else -> 3
        }
    } else if (nozzleCards.size + statusCards.size > 5) 3 else statusCards.size
    statusCards.chunked(cardsPerRow).forEachIndexed { rowIndex, rowCards ->
        if (rowIndex > 0) Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            rowCards.forEach { card ->
                IconStatusCard(
                    title = card.title,
                    iconRes = card.iconRes,
                    value = card.value,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = card.onClick,
                    active = card.active,
                )
            }
            // Pad short final rows so cards keep a consistent width across rows.
            repeat(cardsPerRow - rowCards.size) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }

    Spacer(modifier = Modifier.height(VerticalCardPadding))

    // AMS cards — full-width AMS, half-width AMS-HT + External Spool
    val fullWidthAms = printerStatus.amsUnits.filter { it.model.isEmpty() || it.model.equals("AMS", ignoreCase = true) }
    val halfWidthAms = printerStatus.amsUnits.filter { it.model.isNotEmpty() && !it.model.equals("AMS", ignoreCase = true) }

    // Dual-nozzle printers (two external spool holders): tag each AMS with the nozzle it
    // feeds (0 = right, 1 = left), and hide the external spool of a nozzle fed by an AMS.
    val dualNozzle = printerStatus.extSpools.size >= 2
    val leftLabel = stringResource(R.string.nozzle_side_left)
    val rightLabel = stringResource(R.string.nozzle_side_right)
    fun amsNozzleLabel(unit: AmsUnit): String? = if (!dualNozzle) null else when (unit.nozzleId) {
        0 -> rightLabel
        1 -> leftLabel
        else -> null
    }
    val amsNozzles = printerStatus.amsUnits.mapNotNull { it.nozzleId }.toSet()

    for (amsUnit in fullWidthAms) {
        AmsCard(amsUnit, trayNow = printerStatus.trayNow, nozzleLabel = amsNozzleLabel(amsUnit)) { tray ->
            onEditFilament(
                FilamentEditTarget(
                    amsId = amsUnit.id.toIntOrNull() ?: 0,
                    trayId = tray.id.toIntOrNull() ?: 0,
                    type = tray.trayType,
                    color = tray.trayColor,
                    trayInfoIdx = tray.trayInfoIdx,
                )
            )
        }
        Spacer(modifier = Modifier.height(VerticalCardPadding))
    }

    // External spools: one per nozzle on dual-nozzle printers (X2D/H2D, vir_slot ids
    // 254 = left, 255 = right — Left first to match the nozzle cards), otherwise the
    // single vt_tray / vir_slot spool. A holder whose nozzle has an AMS attached is hidden,
    // unless it is the one currently loaded.
    val extSpoolItems: List<ExtSpoolItem> = if (dualNozzle) {
        printerStatus.extSpools.sortedBy { it.id }.filter { spool ->
            val nozzle = when (spool.id) {
                "254" -> 1
                "255" -> 0
                else -> null
            }
            val inUse = printerStatus.trayNow == "254" && printerStatus.activeExtSpoolId == spool.id
            nozzle == null || nozzle !in amsNozzles || inUse
        }.map { spool ->
            ExtSpoolItem(
                tray = spool.tray,
                title = when (spool.id) {
                    "254" -> stringResource(R.string.external_spool_left)
                    "255" -> stringResource(R.string.external_spool_right)
                    else -> stringResource(R.string.external_spool)
                },
                isActive = printerStatus.trayNow == "254" && printerStatus.activeExtSpoolId == spool.id,
                nozzle = when (spool.id) {
                    "254" -> 1
                    "255" -> 0
                    else -> null
                },
                target = FilamentEditTarget(
                    amsId = 255,
                    trayId = 254,
                    type = spool.tray?.trayType ?: "",
                    color = spool.tray?.trayColor ?: "",
                    trayInfoIdx = spool.tray?.trayInfoIdx ?: "",
                    extSpoolId = spool.id.toIntOrNull(),
                ),
            )
        }
    } else {
        listOf(
            ExtSpoolItem(
                tray = printerStatus.vtTray,
                title = stringResource(R.string.external_spool),
                isActive = printerStatus.trayNow == "254",
                target = FilamentEditTarget(
                    amsId = 255,
                    trayId = 254,
                    type = printerStatus.vtTray?.trayType ?: "",
                    color = printerStatus.vtTray?.trayColor ?: "",
                    trayInfoIdx = printerStatus.vtTray?.trayInfoIdx ?: "",
                ),
            )
        )
    }

    fun halfAmsCard(unit: AmsUnit): @Composable (Modifier) -> Unit = { mod ->
        AmsCard(unit, modifier = mod, trayNow = printerStatus.trayNow, nozzleLabel = amsNozzleLabel(unit)) { tray ->
            onEditFilament(
                FilamentEditTarget(
                    amsId = unit.id.toIntOrNull() ?: 0,
                    trayId = tray.id.toIntOrNull() ?: 0,
                    type = tray.trayType,
                    color = tray.trayColor,
                    trayInfoIdx = tray.trayInfoIdx,
                )
            )
        }
    }
    fun extCard(item: ExtSpoolItem): @Composable (Modifier) -> Unit = { mod ->
        ExternalSpoolCard(item.tray, title = item.title, modifier = mod, isActive = item.isActive) {
            onEditFilament(item.target)
        }
    }

    // Half-width items: AMS-HT units + External Spool(s), paired into rows. A single
    // external spool pairs with an odd last AMS-HT (or goes full-width); two external
    // spools always share their own row; none (AMS on both nozzles) adds nothing.
    val amsHalfCards = halfWidthAms.map { it.nozzleId to halfAmsCard(it) }
    val extHalfCards = extSpoolItems.map { it.nozzle to extCard(it) }
    val halfRows = if (extHalfCards.size == 1) {
        (amsHalfCards + extHalfCards).chunked(2)
    } else {
        amsHalfCards.chunked(2) + extHalfCards.chunked(2)
    }.map { row ->
        // Whatever feeds the left nozzle (id 1) sits on the left, like the nozzle cards.
        if (dualNozzle) row.sortedBy { (nozzle, _) -> if (nozzle == 1) 0 else 1 } else row
    }
    for (rowCards in halfRows) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(HorizontalCardPadding),
        ) {
            rowCards.forEach { (_, card) -> card(Modifier.weight(1f).fillMaxHeight()) }
        }
        Spacer(modifier = Modifier.height(VerticalCardPadding))
    }

    val filamentBackupEnabled = printerStatus.filamentBackupEnabled
    if (filamentBackupEnabled != null && printerStatus.amsUnits.isNotEmpty()) {
        FilamentBackupCard(
            enabled = filamentBackupEnabled,
            groups = printerStatus.filamentBackupGroups.sortedByDescending { it.nozzleId },
            amsUnits = printerStatus.amsUnits,
            trayNow = printerStatus.trayNow,
            nozzleLabel = { nozzleId ->
                if (!dualNozzle) null else if (nozzleId == 1) leftLabel else rightLabel
            },
        )
        Spacer(modifier = Modifier.height(VerticalCardPadding))
    }
}

@Composable
private fun PrintStatusCard(
    printerStatus: PrinterStatus,
    onPrinterActionCommand: (String) -> Unit,
) {
    val stateLabel = when (printerStatus.gcodeState) {
        "RUNNING" -> "Printing"
        "PAUSE" -> "Paused"
        "FINISH" -> "Finished"
        "FAILED" -> "Failed"
        "IDLE" -> "Idle"
        "PREPARE" -> "Preparing"
        else -> printerStatus.gcodeState
    }

    val remainingMin = printerStatus.mcRemainingTime
    val percent = printerStatus.mcPercent
    val totalMin = if (percent > 0) {
        (remainingMin / (1f - percent / 100f)).toInt()
    } else 0

    fun formatTime(minutes: Int): String = when {
        minutes >= 60 -> "%dh %dm".format(minutes / 60, minutes % 60)
        minutes > 0 -> "%dm".format(minutes)
        else -> ""
    }

    val showEta = printerStatus.gcodeState != "FAILED"

    val etaText = if (showEta && remainingMin > 0) {
        val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, remainingMin) }
        val pat = if (DateFormat.is24HourFormat(LocalContext.current)) "H:mm" else "h:mma"
        val fmt = SimpleDateFormat(pat, LocalLocale.current.platformLocale)
        "(ETA ${fmt.format(cal.time).lowercase()})"
    } else ""

    val timeText = when {
        showEta && remainingMin > 0 && totalMin > 0 -> "${formatTime(remainingMin)} / ${formatTime(totalMin)} $etaText"
        showEta && remainingMin > 0 -> "${formatTime(remainingMin)} $etaText"
        else -> ""
    }

    val fileName = printerStatus.gcodeFile.substringAfterLast("/")

    // Pause / resume / stop act on the running job, so a stray tap must not send them.
    var pendingAction by remember { mutableStateOf<String?>(null) }
    pendingAction?.let { action ->
        val (titleRes, messageRes, confirmRes) = when (action) {
            "pause" -> Triple(R.string.confirm_pause_title, R.string.confirm_pause_message, R.string.pause)
            "resume" -> Triple(R.string.confirm_resume_title, R.string.confirm_resume_message, R.string.resume)
            else -> Triple(R.string.confirm_stop_title, R.string.confirm_stop_message, R.string.stop)
        }
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text(stringResource(titleRes)) },
            text = { Text(stringResource(messageRes)) },
            confirmButton = {
                TextButton(onClick = {
                    onPrinterActionCommand(action)
                    pendingAction = null
                }) { Text(stringResource(confirmRes)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingAction = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = HorizontalCardPadding, vertical = VerticalCardPadding),
        ) {
            // State + remaining time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stateLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (timeText.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Filename
            if (fileName.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                LowDpiScaledContent {
                    Text(
                        text = fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            // Progress bar with percentage and layer info
            if (printerStatus.gcodeState == "RUNNING" || printerStatus.gcodeState == "PAUSE" || printerStatus.gcodeState == "FINISH") {
                Spacer(modifier = Modifier.height(10.dp))
                val progressFraction = (percent / 100f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                ) {
                    // Filled portion
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    // Labels on top
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.percent, percent),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            text = stringResource(R.string.layer_progress, printerStatus.layerNum, printerStatus.totalLayerNum),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Pause / Resume / Stop buttons
                if (printerStatus.gcodeState != "FINISH") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (printerStatus.gcodeState == "RUNNING") {
                            FilledTonalButton(
                                onClick = { pendingAction = "pause" },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Pause,
                                    contentDescription = stringResource(R.string.pause),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.pause), maxLines = 1)
                            }
                        } else {
                            FilledTonalButton(
                                onClick = { pendingAction = "resume" },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(R.string.resume),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.resume), maxLines = 1)
                            }
                        }
                        FilledTonalButton(
                            onClick = { pendingAction = "stop" },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = stringResource(R.string.stop),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.stop), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

// Nozzle type codes are "H" + flow letter + material id, e.g. "HS05" = standard-flow
// tungsten carbide (table from BambuStudio's DevNozzleSystem). Unknown codes are shown as-is.
@Composable
private fun nozzleTypeLabel(type: String): String {
    val material = if (type.length >= 4 && type[0] == 'H') {
        when (type.substring(2, 4)) {
            "00" -> R.string.nozzle_material_stainless_steel
            "01" -> R.string.nozzle_material_hardened_steel
            "05" -> R.string.nozzle_material_tungsten_carbide
            else -> null
        }
    } else null
    return if (material != null) {
        stringResource(R.string.nozzle_material_flow, stringResource(material), type[1].toString())
    } else type
}

private class StatusCardSpec(
    val title: String,
    val iconRes: Int,
    val value: String,
    val onClick: (() -> Unit)? = null,
    val active: Boolean = false,
)

@Composable
private fun IconStatusCard(
    title: String,
    iconRes: Int,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    active: Boolean = false,
) {
    val accent = MaterialTheme.colorScheme.primary
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(12.dp),
        border = if (active) BorderStroke(2.dp, accent) else null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HorizontalCardPadding, vertical = VerticalCardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else null,
                color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = title,
                modifier = Modifier.size(28.dp),
                tint = if (active) accent else MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AmsCard(
    amsUnit: AmsUnit,
    modifier: Modifier = Modifier,
    trayNow: String = "255",
    nozzleLabel: String? = null,
    onTrayClick: (AmsTray) -> Unit,
) {
    val amsLabel = amsUnit.model.ifEmpty { "AMS" }.let { name ->
        if (nozzleLabel != null) stringResource(R.string.ams_nozzle_label, name, nozzleLabel) else name
    }
    val unitId = amsUnit.id.toIntOrNull() ?: 0
    val activeTrayNow = trayNow.toIntOrNull()
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.ams_temp_humidity, amsLabel, amsUnit.temp, amsUnit.humidity),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (amsUnit.trays.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    for (tray in amsUnit.trays) {
                        val globalIdx = unitId * 4 + (tray.id.toIntOrNull() ?: 0)
                        FilamentSlot(
                            tray,
                            isActive = activeTrayNow != null && activeTrayNow == globalIdx,
                            onClick = { onTrayClick(tray) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LowDpiScaledContent(content: @Composable () -> Unit) {
    val current = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(current.density, current.fontScale * 0.75f)
    ) { content() }
}

@Composable
private fun FilamentSlot(tray: AmsTray, isActive: Boolean = false, onClick: () -> Unit = {}) {
    val isEmpty = tray.trayType.isEmpty()
    LowDpiScaledContent {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.clickable { onClick() },
        ) {
            if (isEmpty) {
                ActiveSlotRing(isActive = isActive) {
                    Box(
                        modifier = Modifier.size(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.empty),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Visible,
                        )
                    }
                }
            } else {
                val bgColor = parseHexColor(tray.trayColor)
                val grams = tray.remainGrams
                ActiveSlotRing(isActive = isActive) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(bgColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (grams != null) {
                            Text(
                                text = stringResource(R.string.grams_value, grams),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = contrastTextColor(bgColor),
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tray.trayType,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Wraps a 32.dp filament swatch with a glowing ring when the slot holds the
 * filament currently loaded into the toolhead (issue #45). The wrapper always
 * reserves the same footprint whether or not the ring is shown, so the swatch
 * size and the label below it stay aligned across every slot.
 */
@Composable
private fun ActiveSlotRing(isActive: Boolean, content: @Composable () -> Unit) {
    val ringColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(42.dp)
            .drawBehind {
                if (isActive) {
                    val outerWidth = 4.dp.toPx()
                    val innerWidth = 2.dp.toPx()
                    // Inset of the solid inner ring from the box edge — reproduces the 2.dp
                    // padding that used to sit between the two borders, so the solid ring is
                    // drawn over the inner half of the faint outer ring.
                    val innerInset = 2.dp.toPx()
                    val radius = size.minDimension / 2f
                    drawCircle(
                        color = ringColor.copy(alpha = 0.25f),
                        radius = radius - outerWidth / 2f,
                        style = Stroke(width = outerWidth),
                    )
                    drawCircle(
                        color = ringColor,
                        radius = radius - innerInset - innerWidth / 2f,
                        style = Stroke(width = innerWidth),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun ExternalSpoolCard(
    vtTray: AmsTray?,
    title: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                if (vtTray != null) {
                    FilamentSlot(vtTray, isActive = isActive, onClick = onClick)
                } else {
                    LowDpiScaledContent {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onClick() },
                        ) {
                            ActiveSlotRing(isActive = isActive) {
                                Box(
                                    modifier = Modifier.size(32.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.empty),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Visible,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilamentBackupCard(
    enabled: Boolean,
    groups: List<FilamentBackupGroup>,
    amsUnits: List<AmsUnit>,
    trayNow: String,
    nozzleLabel: (Int) -> String?,
) {
    val activeTrayNow = trayNow.toIntOrNull()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.filament_backup),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(if (enabled) R.string.filament_backup_on else R.string.filament_backup_off),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (enabled && groups.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.filament_backup_no_groups),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (enabled) {
                for (group in groups) {
                    val trays = group.slots.map { (amsId, slot) ->
                        amsUnits.firstOrNull { it.id.toIntOrNull() == amsId }
                            ?.trays?.firstOrNull { it.id.toIntOrNull() == slot }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = listOfNotNull(
                            nozzleLabel(group.nozzleId),
                            trays.firstNotNullOfOrNull { tray -> tray?.trayType?.ifEmpty { null } },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        group.slots.forEachIndexed { i, (amsId, slot) ->
                            val inUse = activeTrayNow == amsId * 4 + slot
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(trays[i]?.let { parseHexColor(it.trayColor) } ?: Color.Transparent)
                                        .border(
                                            width = if (inUse) 2.dp else 1.dp,
                                            color = if (inUse) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape,
                                        ),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    // Slot names as on the printer: A1-D4, HT-A for an AMS HT.
                                    text = if (amsId >= 128) "HT-${'A' + (amsId - 128)}" else "${'A' + amsId}${slot + 1}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (inUse) FontWeight.Bold else FontWeight.Normal,
                                    color = if (inUse) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RtspStreamCard(
    player: ExoPlayer,
    onClick: () -> Unit,
    isRelayed: Boolean = false,
    onEnterPip: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var playerView by remember { mutableStateOf<PlayerView?>(null) }
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
    ) {
        Box {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = false
                        playerView = this
                    }
                },
                update = { view -> view.player = player },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
            )

            RtspStallIndicator(player)

            if (isRelayed || onEnterPip != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isRelayed) {
                        Box(
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.relayed),
                                color = Color.White,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    if (onEnterPip != null) {
                        IconButton(
                            onClick = onEnterPip,
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color.Black.copy(alpha = 0.5f), CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = stringResource(R.string.cd_pip),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            ScreenshotButton(
                onClick = { playerView?.let { sharePlayerScreenshot(context, it) } },
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
            )
        }
    }
}

private val FilamentPresetColors = listOf(
    "White" to Color(0xFFFFFFFF),
    "Black" to Color(0xFF000000),
    "Red" to Color(0xFFF44336),
    "Orange" to Color(0xFFFF9800),
    "Yellow" to Color(0xFFFFEB3B),
    "Green" to Color(0xFF4CAF50),
    "Blue" to Color(0xFF2196F3),
    "Purple" to Color(0xFF9C27B0),
    "Pink" to Color(0xFFE91E63),
    "Brown" to Color(0xFF795548),
    "Grey" to Color(0xFF9E9E9E),
    "Cyan" to Color(0xFF00BCD4),
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun FilamentEditDialog(
    currentType: String,
    currentColor: String,
    currentTrayInfoIdx: String,
    filaments: List<FilamentProfile>,
    onConfirm: (FilamentProfile, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val types = remember(filaments) { filaments.map { it.type }.distinct().sorted() }
    val initialProfile = remember { filaments.find { it.filamentId == currentTrayInfoIdx } }
    var selectedType by remember {
        mutableStateOf(initialProfile?.type ?: currentType.ifEmpty { types.firstOrNull() ?: "" })
    }
    var selectedProfile by remember { mutableStateOf(initialProfile) }
    var selectedColorArgb by remember {
        mutableStateOf(
            if (currentColor.length >= 6) {
                try {
                    val r = currentColor.substring(0, 2).toInt(16)
                    val g = currentColor.substring(2, 4).toInt(16)
                    val b = currentColor.substring(4, 6).toInt(16)
                    Color(android.graphics.Color.argb(255, r, g, b)).toArgb()
                } catch (_: Exception) { Color.Gray.toArgb() }
            } else Color.Gray.toArgb()
        )
    }
    // Clear spools report alpha 00. Empty slots report 00000000 too, so only a loaded slot counts.
    var transparent by remember {
        mutableStateOf(currentType.isNotEmpty() && currentColor.length >= 8 && currentColor.substring(6, 8) == "00")
    }
    // Bambu's translucent filaments report alpha 80; any alpha between 00 and FF counts.
    var translucent by remember {
        mutableStateOf(
            currentType.isNotEmpty() && currentColor.length >= 8 &&
                currentColor.substring(6, 8).uppercase() !in setOf("00", "FF")
        )
    }
    var hexInput by remember {
        mutableStateOf(
            if (currentColor.length >= 6 && !transparent) "#${currentColor.take(6)}" else ""
        )
    }

    val filtered = remember(filaments, selectedType) {
        filaments.filter { it.type == selectedType }.sortedBy { it.name }
    }

    // Auto-select first profile when type changes (but not on initial load if we matched by trayInfoIdx)
    if (selectedProfile == null || selectedProfile!!.type != selectedType) {
        selectedProfile = filtered.firstOrNull()
    }

    var typeExpanded by remember { mutableStateOf(false) }
    var profileExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.set_filament)) },
        text = {
            Column {
                // Type dropdown
                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.type)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false },
                    ) {
                        for (type in types) {
                            DropdownMenuItem(
                                text = { Text(type) },
                                onClick = {
                                    selectedType = type
                                    typeExpanded = false
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Filament dropdown
                ExposedDropdownMenuBox(
                    expanded = profileExpanded,
                    onExpandedChange = { profileExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedProfile?.let {
                            "${it.name} (${it.nozzleTempMin}-${it.nozzleTempMax}\u00B0C)"
                        } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.filament)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = profileExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = profileExpanded,
                        onDismissRequest = { profileExpanded = false },
                    ) {
                        for (profile in filtered) {
                            DropdownMenuItem(
                                text = {
                                    Text(stringResource(R.string.filament_profile_label, profile.name, profile.nozzleTempMin, profile.nozzleTempMax))
                                },
                                onClick = {
                                    selectedProfile = profile
                                    profileExpanded = false
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(stringResource(R.string.color), style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))

                // Color presets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilamentPresetColors.forEach { (_, color) ->
                        val argb = color.toArgb()
                        val isSelected = !transparent && selectedColorArgb == argb
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    transparent = false
                                    selectedColorArgb = argb
                                    hexInput = String.format("#%06X", 0xFFFFFF and argb)
                                },
                        )
                    }
                    val transparentLabel = stringResource(R.string.color_transparent)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .drawBehind {
                                val cell = size.minDimension / 4f
                                drawRect(Color.White)
                                for (row in 0 until 4) {
                                    for (col in 0 until 4) {
                                        if ((row + col) % 2 == 1) {
                                            drawRect(
                                                color = Color(0xFFBDBDBD),
                                                topLeft = Offset(col * cell, row * cell),
                                                size = Size(cell, cell),
                                            )
                                        }
                                    }
                                }
                            }
                            .border(
                                width = if (transparent) 3.dp else 1.dp,
                                color = if (transparent) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                shape = CircleShape,
                            )
                            .semantics { contentDescription = transparentLabel }
                            .clickable {
                                transparent = true
                                hexInput = ""
                            },
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { input ->
                        hexInput = input
                        val hex = input.trim().removePrefix("#")
                        if (hex.length == 6) {
                            try {
                                selectedColorArgb = (0xFF000000 or hex.toLong(16)).toInt()
                                transparent = false
                            } catch (_: NumberFormatException) {}
                        }
                    },
                    label = { Text(stringResource(R.string.hex_color)) },
                    placeholder = { Text(stringResource(R.string.hint_color_deep_orange)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !transparent) { translucent = !translucent },
                ) {
                    Checkbox(
                        checked = translucent && !transparent,
                        onCheckedChange = { translucent = it },
                        enabled = !transparent,
                    )
                    Text(stringResource(R.string.color_translucent))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    selectedProfile?.let { profile ->
                        val r = (selectedColorArgb shr 16) and 0xFF
                        val g = (selectedColorArgb shr 8) and 0xFF
                        val b = selectedColorArgb and 0xFF
                        val colorHex = when {
                            transparent -> "00000000"
                            translucent -> String.format("%02X%02X%02X80", r, g, b)
                            else -> String.format("%02X%02X%02XFF", r, g, b)
                        }
                        onConfirm(profile, colorHex)
                    }
                },
                enabled = selectedProfile != null,
            ) {
                Text(stringResource(R.string.set))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private fun fanSpeedPercent(value: Int): Int {
    // Fan speeds are 0-255 PWM values, convert to 0-100% matching BambuStudio's display
    // BambuStudio rounds to nearest 10%: round(value / 25.5) * 10
    return (kotlin.math.round(value / 25.5f) * 10).toInt()
}

@Composable
private fun RepeatingIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    var pressed by remember { mutableStateOf(false) }

    LaunchedEffect(pressed) {
        if (!pressed) return@LaunchedEffect
        // Fire once immediately on press
        currentOnClick()
        // Start repeating after hold delay
        delay(400)
        var interval = 150L
        while (pressed) {
            currentOnClick()
            delay(interval)
            interval = (interval - 10).coerceAtLeast(30)
        }
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TemperatureDialog(
    title: String,
    presetKey: String,
    currentTemp: Int,
    maxTemp: Int,
    // Lowest target above 0 the printer accepts; the steppers jump between 0 and this.
    minTemp: Int = 0,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val horizontalPadding = (LocalConfiguration.current.screenWidthDp * 0.12f).dp
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("temp_presets", android.content.Context.MODE_PRIVATE) }
    var targetTemp by remember { mutableIntStateOf(currentTemp) }

    fun loadPresets(): List<Int> {
        val csv = prefs.getString(presetKey, "") ?: ""
        return csv.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it == 0 || it >= minTemp }
    }

    val presets = remember { loadPresets().toMutableStateList() }

    fun savePresets() {
        prefs.edit().putString(presetKey, presets.joinToString(",")).apply()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RepeatingIconButton(onClick = { targetTemp = if (targetTemp <= minTemp) 0 else targetTemp - 1 }) {
                        Text("−", style = MaterialTheme.typography.headlineMedium)
                    }
                    Text(
                        text = stringResource(R.string.temp_celsius, targetTemp),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                    )
                    RepeatingIconButton(onClick = { targetTemp = if (targetTemp < minTemp) minTemp else (targetTemp + 1).coerceAtMost(maxTemp) }) {
                        Text("+", style = MaterialTheme.typography.headlineMedium)
                    }
                }
                if (presets.isNotEmpty() || presets.size < 5) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = targetTemp == preset,
                                onClick = { targetTemp = preset.coerceAtMost(maxTemp) },
                                label = { Text(stringResource(R.string.temperature_celsius, preset)) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_remove_preset),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                presets.remove(preset)
                                                savePresets()
                                            },
                                    )
                                },
                            )
                        }
                        if (presets.size < 5 && targetTemp !in presets) {
                            AssistChip(
                                onClick = {
                                    presets.add(targetTemp)
                                    presets.sort()
                                    savePresets()
                                },
                                label = { Text(stringResource(R.string.save_temperature_celsius, targetTemp)) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = stringResource(R.string.cd_save_preset),
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(targetTemp) }) {
                Text(stringResource(R.string.set))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun dryStatusLabel(status: Int): String = stringResource(
    when (status) {
        0 -> R.string.ams_dry_off
        1 -> R.string.ams_dry_checking
        2 -> R.string.ams_dry_drying
        3 -> R.string.ams_dry_cooling
        4 -> R.string.ams_dry_stopping
        6 -> R.string.ams_dry_cannot_stop
        else -> R.string.ams_dry_error
    }
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AmsDryingDialog(
    unit: AmsUnit,
    dryer: AmsDryer,
    printing: Boolean,
    onStart: (filament: String, temp: Int, hours: Int, coolingTemp: Int) -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    // One entry per loaded material: the name the drying command carries and its preset.
    val materials = unit.trays.filter { it.trayType.isNotEmpty() }
        .map { AmsDryingPresets.commandName(it.trayType, it.trayInfoIdx) to AmsDryingPresets.forMaterial(it.trayType, dryer.ht) }
        .distinctBy { it.first }
        .ifEmpty { listOf("PLA" to AmsDryingPresets.forMaterial("PLA", dryer.ht)) }
    // During a print, as in BambuStudio, drying may not go above what the most
    // heat-sensitive loaded material takes while it is being fed.
    val maxTemp = if (printing) minOf(dryer.maxTemp, materials.minOf { it.second.temp(true) }) else dryer.maxTemp
    val gentlest = materials.minBy { it.second.temp(printing) }
    var selectedName by remember { mutableStateOf(gentlest.first) }
    var temp by remember { mutableIntStateOf(gentlest.second.temp(printing).coerceIn(45, maxTemp)) }
    var hours by remember { mutableIntStateOf(gentlest.second.hours(printing)) }
    val selected = materials.firstOrNull { it.first == selectedName } ?: gentlest
    val tooHotFor = materials.filter { it.second.heatDistortionTemp < temp }.map { it.first }
    // Reason 6 (a task is running) is reported during any print and does not stop a cycle.
    val blockedReasons = dryer.blockedReasons.filter { it != 6 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ams_drying)) },
        text = {
            Column {
                Text(
                    text = unit.model,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (!dryer.idle) {
                    Text(
                        text = listOfNotNull(
                            dryStatusLabel(dryer.status),
                            when (dryer.subStatus.takeIf { dryer.status == 2 }) {
                                1 -> stringResource(R.string.ams_dry_heating)
                                2 -> stringResource(R.string.ams_dry_dehumidifying)
                                else -> null
                            },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(stringResource(R.string.ams_dry_settings, dryer.filament, dryer.targetTemp, dryer.hours))
                    Text(stringResource(R.string.ams_dry_time_left, dryer.minutesLeft / 60, dryer.minutesLeft % 60))
                    Text(stringResource(R.string.ams_dry_now, unit.temp, unit.humidity))
                } else if (blockedReasons.isNotEmpty()) {
                    Text(stringResource(R.string.ams_dry_blocked))
                    blockedReasons.forEach { reason ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(
                                when (reason) {
                                    1 -> R.string.ams_dry_reason_power
                                    2 -> R.string.ams_dry_reason_busy
                                    3 -> R.string.ams_dry_reason_outlet
                                    4 -> R.string.ams_dry_reason_starting
                                    5 -> R.string.ams_dry_reason_2d
                                    7 -> R.string.ams_dry_reason_upgrading
                                    8 -> R.string.ams_dry_reason_plug_power
                                    9 -> R.string.ams_dry_reason_closing
                                    10 -> R.string.ams_dry_reason_outlet_manual
                                    else -> R.string.ams_dry_reason_system_busy
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        materials.forEach { (name, preset) ->
                            FilterChip(
                                selected = name == selected.first,
                                onClick = {
                                    selectedName = name
                                    temp = preset.temp(printing).coerceIn(45, maxTemp)
                                    hours = preset.hours(printing)
                                },
                                label = { Text(name) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RepeatingIconButton(onClick = { temp = (temp - 5).coerceAtLeast(45) }) {
                            Text("−", style = MaterialTheme.typography.headlineMedium)
                        }
                        Text(stringResource(R.string.temp_celsius, temp), style = MaterialTheme.typography.headlineMedium)
                        RepeatingIconButton(onClick = { temp = (temp + 5).coerceAtMost(maxTemp) }) {
                            Text("+", style = MaterialTheme.typography.headlineMedium)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RepeatingIconButton(onClick = { hours = (hours - 1).coerceAtLeast(1) }) {
                            Text("−", style = MaterialTheme.typography.headlineMedium)
                        }
                        Text(stringResource(R.string.ams_dry_hours, hours), style = MaterialTheme.typography.headlineMedium)
                        RepeatingIconButton(onClick = { hours = (hours + 1).coerceAtMost(72) }) {
                            Text("+", style = MaterialTheme.typography.headlineMedium)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    // One slot of fixed height for hint and warning, so the dialog does not
                    // resize and move the buttons while the temperature is being changed.
                    Text(
                        text = if (tooHotFor.isNotEmpty()) {
                            stringResource(R.string.ams_dry_too_hot, temp, tooHotFor.joinToString(", "))
                        } else if (printing) {
                            stringResource(R.string.ams_dry_print_limit, maxTemp)
                        } else {
                            stringResource(R.string.ams_dry_range, maxTemp)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (tooHotFor.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        minLines = 3,
                    )
                }
            }
        },
        confirmButton = {
            if (!dryer.idle) {
                TextButton(onClick = onStop) {
                    Text(stringResource(R.string.ams_dry_stop), color = MaterialTheme.colorScheme.error)
                }
            } else if (blockedReasons.isEmpty()) {
                TextButton(
                    onClick = { onStart(selected.first, temp, hours, selected.second.softeningTemp) },
                    enabled = tooHotFor.isEmpty(),
                ) {
                    Text(stringResource(R.string.ams_dry_start))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(if (dryer.idle && blockedReasons.isEmpty()) R.string.cancel else R.string.close))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FanSpeedDialog(
    title: String,
    presetKey: String,
    currentSpeedPwm: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val horizontalPadding = (LocalConfiguration.current.screenWidthDp * 0.12f).dp
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("temp_presets", android.content.Context.MODE_PRIVATE) }
    val initialPercent = kotlin.math.round(currentSpeedPwm * 100f / 255f).toInt()
    var targetSpeed by remember { mutableIntStateOf(initialPercent) }

    fun loadPresets(): List<Int> {
        val csv = prefs.getString(presetKey, "") ?: ""
        return csv.split(",").mapNotNull { it.trim().toIntOrNull() }
    }

    val presets = remember { loadPresets().toMutableStateList() }

    fun savePresets() {
        prefs.edit().putString(presetKey, presets.joinToString(",")).apply()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RepeatingIconButton(onClick = { targetSpeed = (targetSpeed - 10).coerceAtLeast(0) }) {
                        Text("−", style = MaterialTheme.typography.headlineMedium)
                    }
                    Text(
                        text = stringResource(R.string.percent, targetSpeed),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                    )
                    RepeatingIconButton(onClick = { targetSpeed = (targetSpeed + 10).coerceAtMost(100) }) {
                        Text("+", style = MaterialTheme.typography.headlineMedium)
                    }
                }
                if (presets.isNotEmpty() || presets.size < 5) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = targetSpeed == preset,
                                onClick = { targetSpeed = preset },
                                label = { Text(stringResource(R.string.percent, preset)) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_remove_preset),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                presets.remove(preset)
                                                savePresets()
                                            },
                                    )
                                },
                            )
                        }
                        if (presets.size < 5 && targetSpeed !in presets) {
                            AssistChip(
                                onClick = {
                                    presets.add(targetSpeed)
                                    presets.sort()
                                    savePresets()
                                },
                                label = { Text(stringResource(R.string.save_percent, targetSpeed)) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = stringResource(R.string.cd_save_preset),
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(targetSpeed) }) {
                Text(stringResource(R.string.set))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun SpeedLevelDialog(
    currentLevel: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var selectedLevel by remember { mutableIntStateOf(currentLevel) }

    val speedOptions = listOf(
        1 to "Silent (50%)",
        2 to "Normal (100%)",
        3 to "Sport (124%)",
        4 to "Ludicrous (166%)",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.print_speed)) },
        text = {
            Column {
                for ((level, label) in speedOptions) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedLevel = level }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedLevel == level,
                            onClick = { selectedLevel = level },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedLevel) }) {
                Text(stringResource(R.string.set))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private data class FilamentEditTarget(
    val amsId: Int,
    val trayId: Int,
    val type: String,
    val color: String,
    val trayInfoIdx: String,
    // vir_slot id (254/255) when editing one of two external spools on a dual-nozzle printer
    val extSpoolId: Int? = null,
)

private class ExtSpoolItem(
    val tray: AmsTray?,
    val title: String,
    val isActive: Boolean,
    val target: FilamentEditTarget,
    // Extruder this holder feeds (0 = right, 1 = left) on dual-nozzle printers.
    val nozzle: Int? = null,
)

private fun parseHexColor(hex: String): Color {
    if (hex.length < 6) return Color.Gray
    return try {
        val r = hex.substring(0, 2).toInt(16)
        val g = hex.substring(2, 4).toInt(16)
        val b = hex.substring(4, 6).toInt(16)
        val a = if (hex.length >= 8) hex.substring(6, 8).toInt(16) else 255
        Color(android.graphics.Color.argb(a, r, g, b))
    } catch (_: Exception) {
        Color.Gray
    }
}

private fun contrastTextColor(bg: Color): Color {
    val luminance = 0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue
    return if (luminance > 0.55f) Color.Black else Color.White
}
