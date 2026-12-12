package org.cygnusx1.openbu.data

class DryingPreset(
    private val idleTemp: Int,
    private val idleHours: Int,
    private val printTemp: Int,
    private val printHours: Int,
    // The AMS cools down to this before it reports a cycle done.
    val softeningTemp: Int,
    // Above this, the filament end sitting in the AMS inlet can deform and jam.
    val heatDistortionTemp: Int,
) {
    fun temp(printing: Boolean) = if (printing) minOf(printTemp, softeningTemp, heatDistortionTemp) else idleTemp
    fun hours(printing: Boolean) = if (printing) printHours else idleHours
}

/** Bambu's drying recommendations per filament family, from the BambuStudio filament profiles. */
object AmsDryingPresets {
    // temps and hours: AMS 2 Pro idle, AMS HT idle, AMS 2 Pro while printing, AMS HT while printing
    private class Family(
        val prefix: String,
        val temps: List<Int>,
        val hours: List<Int>,
        val softening: Int,
        val heatDistortion: Int,
    )

    // Matched by prefix of the tray type ("PA6-CF" -> PA), so longer names come first.
    private val families = listOf(
        Family("PCTG", listOf(65, 65, 55, 55), listOf(12, 12, 12, 12), 60, 75),
        Family("PET", listOf(65, 65, 55, 55), listOf(12, 12, 12, 12), 60, 75),
        Family("PPA", listOf(65, 85, 65, 85), listOf(12, 12, 12, 12), 150, 165),
        Family("PPS", listOf(65, 85, 65, 85), listOf(12, 12, 12, 12), 150, 165),
        Family("PLA", listOf(45, 45, 45, 45), listOf(12, 12, 12, 12), 50, 45),
        Family("ABS", listOf(65, 80, 65, 75), listOf(12, 8, 12, 8), 80, 90),
        Family("ASA", listOf(65, 80, 65, 80), listOf(12, 8, 12, 8), 85, 100),
        Family("TPU", listOf(65, 75, 45, 45), listOf(12, 18, 12, 18), 50, 45),
        Family("PA", listOf(65, 85, 65, 85), listOf(12, 12, 12, 12), 150, 165),
        Family("PC", listOf(65, 80, 65, 80), listOf(12, 8, 12, 8), 90, 105),
        Family("PVA", listOf(65, 85, 65, 70), listOf(12, 18, 12, 18), 75, 75),
        Family("HIPS", listOf(65, 80, 65, 75), listOf(12, 12, 12, 12), 80, 90),
        Family("PP", listOf(60, 60, 50, 50), listOf(12, 12, 12, 12), 55, 60),
        Family("BVOH", listOf(60, 60, 45, 45), listOf(12, 12, 12, 12), 50, 65),
        Family("EVA", listOf(45, 45, 45, 45), listOf(12, 12, 12, 12), 50, 45),
        Family("PE", listOf(45, 45, 45, 45), listOf(12, 12, 12, 12), 50, 50),
    )

    /** Unknown materials get the PLA values, the gentlest ones, as in BambuStudio. */
    fun forMaterial(trayType: String, ht: Boolean): DryingPreset {
        val family = families.firstOrNull { trayType.uppercase().startsWith(it.prefix) }
            ?: families.first { it.prefix == "PLA" }
        val i = if (ht) 1 else 0
        return DryingPreset(
            idleTemp = family.temps[i],
            idleHours = family.hours[i],
            printTemp = family.temps[i + 2],
            printHours = family.hours[i + 2],
            softeningTemp = family.softening,
            heatDistortionTemp = family.heatDistortion,
        )
    }

    /** Filament name for the drying command; support materials have names of their own. */
    fun commandName(trayType: String, trayInfoIdx: String): String = when {
        trayInfoIdx.startsWith("GFS02") -> "Support for PLA"
        trayInfoIdx.startsWith("GFS03") -> "Support for PA/PET"
        trayInfoIdx.startsWith("GFS05") -> "Support for PLA/PETG"
        trayInfoIdx.startsWith("GFS06") -> "Support for ABS"
        else -> trayType
    }
}
