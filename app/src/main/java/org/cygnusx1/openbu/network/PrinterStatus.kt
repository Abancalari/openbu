package org.cygnusx1.openbu.network

data class AmsTray(
    val id: String = "",
    val trayType: String = "",
    val trayColor: String = "",
    val trayInfoIdx: String = "",
    val remainPercent: Int = -1,
    val trayWeight: Int = 0,
) {
    val remainGrams: Int?
        get() = if (remainPercent in 0..100 && trayWeight > 0)
            remainPercent * trayWeight / 100
        else null
}

// One external spool holder on a printer that reports several (X2D/H2D "vir_slot" array).
// id is the virtual tray id: "254" = left nozzle, "255" = right nozzle. tray == null = empty.
data class ExtSpool(
    val id: String,
    val tray: AmsTray? = null,
)

// Built-in filament dryer of an AMS 2 Pro or AMS HT.
data class AmsDryer(
    // The AMS HT heats to 85 °C, the AMS 2 Pro to 65 °C.
    val ht: Boolean = false,
    // 0 off, 1 checking, 2 drying, 3 cooling, 4 stopping, 5 error, 6 heater cannot be stopped
    val status: Int = 0,
    // While drying: 1 heating, 2 dehumidifying
    val subStatus: Int = 0,
    val minutesLeft: Int = 0,
    val filament: String = "",
    val targetTemp: Int = 0,
    val hours: Int = 0,
    // Why the printer would refuse to start a cycle (dry_sf_reason codes).
    val blockedReasons: List<Int> = emptyList(),
) {
    val maxTemp: Int get() = if (ht) 85 else 65
    // The printer accepts a new cycle when the dryer is off or cooling down.
    val idle: Boolean get() = status == 0 || status == 3
}

data class AmsUnit(
    val id: String = "",
    val model: String = "",
    val temp: String = "",
    val humidity: String = "",
    val trays: List<AmsTray> = emptyList(),
    // Extruder this AMS feeds (0 = right, 1 = left), from bits 8-11 of ams[].info.
    // Only meaningful on dual-nozzle printers.
    val nozzleId: Int? = null,
    // null on AMS models without a dryer.
    val dryer: AmsDryer? = null,
)

// AMS slots holding the same filament: when one runs out, the printer carries on with
// another slot of the group ("AMS filament backup").
data class FilamentBackupGroup(
    // Extruder the group feeds (0 = right, 1 = left on dual-nozzle printers).
    val nozzleId: Int,
    // (AMS unit id, slot index) of each member.
    val slots: List<Pair<Int, Int>>,
)

data class NozzleInfo(
    val id: Int = 0,
    val temper: Float? = null,
    val targetTemper: Float? = null,
    val type: String = "",
    val diameter: Float = 0f,
    val wear: Int = 0,
    val active: Boolean = false,
)

data class HmsError(val attr: Long, val code: Long) {
    val hmsCode: String get() = "%04X_%04X_%04X_%04X".format(
        attr ushr 16, attr and 0xFFFF,
        code ushr 16, code and 0xFFFF
    )
}

data class PrinterStatus(
    val gcodeState: String = "IDLE",
    val gcodeFile: String = "",
    val subtaskName: String = "",
    val mcPercent: Int = 0,
    val layerNum: Int = 0,
    val totalLayerNum: Int = 0,
    val mcRemainingTime: Int = 0,
    val nozzleTemper: Float = 0f,
    val nozzleTargetTemper: Float = 0f,
    val nozzles: List<NozzleInfo> = emptyList(),
    val bedTemper: Float = 0f,
    val bedTargetTemper: Float = 0f,
    val chamberTemper: Float = 0f,
    val chamberTargetTemper: Float = 0f,
    // device.airduct.modeCur: 0 = cooling, 1 = heating; null when the printer has no air duct.
    val airDuctMode: Int? = null,
    // True when the connected "printer" is an openbu-mock instance (it labels itself
    // via a "mock" field in its status report). Used to skip auto-saving mocks.
    val isMock: Boolean = false,
    val heatbreakFanSpeed: Int = 0,
    val coolingFanSpeed: Int = 0,
    val bigFan1Speed: Int = 0,
    val bigFan2Speed: Int = 0,
    val amsUnits: List<AmsUnit> = emptyList(),
    val vtTray: AmsTray? = null,
    // All external spools when the printer reports more than one (X2D/H2D); empty otherwise,
    // in which case the single vtTray above is used.
    val extSpools: List<ExtSpool> = emptyList(),
    // Id of the external spool feeding the active extruder, when trayNow == "254" on a
    // multi-spool printer.
    val activeExtSpoolId: String? = null,
    // Global index of the tray currently loaded into the toolhead, from ams.tray_now.
    // For AMS slots: amsUnitId * 4 + slotIndex. 254 = external spool, 255 = none loaded.
    val trayNow: String = "255",
    // The printer's "AMS filament backup" setting; null until the printer reports it.
    val filamentBackupEnabled: Boolean? = null,
    val filamentBackupGroups: List<FilamentBackupGroup> = emptyList(),
    // The printer accepts AMS drying commands over MQTT (bit 5 of the hex fun2 word).
    val remoteDrySupported: Boolean = false,
    val spdLvl: Int = 2, // 2 = Normal = 100%
    val skippedObjects: List<Int> = emptyList(), // from s_obj
    val hmsErrors: List<HmsError> = emptyList(),
)

data class SavedPrinter(
    val ip: String,
    val serialNumber: String,
    val accessCode: String,
    val deviceName: String = "",
)

data class FtpFileEntry(
    val name: String,
    val size: Long,
    val lastModified: String,
    val isDirectory: Boolean,
)
