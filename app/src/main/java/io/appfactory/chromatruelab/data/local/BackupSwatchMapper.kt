package io.appfactory.chromatruelab.data.local

import io.appfactory.chromatruelab.domain.color.ColorCatalogRepository
import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.export.ExportSwatchItem
import io.appfactory.chromatruelab.domain.model.LabColor

/**
 * Shared validation and sanitization mapper for JSON backups and cloud sync snapshots.
 */
object BackupSwatchMapper {
    private val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")

    fun toExportItems(swatches: List<SwatchEntity>): List<ExportSwatchItem> = swatches.map { sw ->
        ExportSwatchItem(
            name = sw.label,
            hex = sw.hex,
            argb = sw.calibratedArgb,
            ralCode = sw.ralCode,
            ralName = sw.ralName,
            deltaE = sw.deltaE,
            lab = LabColor(sw.labL, sw.labA, sw.labB),
            lightingTag = sw.lightingTag,
        )
    }

    fun toEntities(
        items: List<ExportSwatchItem>,
        baseEpochMs: Long = System.currentTimeMillis(),
    ): List<SwatchEntity> = items.mapIndexed { idx, item ->
        val safeName = item.name.trim().take(64).ifBlank { "Imported Swatch" }
        val opaqueArgb = normalizeArgb(item.argb, item.hex)
        val analyzed = ColorCatalogRepository.analyzeColor(opaqueArgb)
        val safeHex =
            if (hexRegex.matches(item.hex.trim())) {
                item.hex.trim().uppercase()
            } else {
                ColorScience.formatHex(opaqueArgb)
            }
        SwatchEntity(
            label = safeName,
            plainName = analyzed.plainEnglishName,
            calibratedArgb = opaqueArgb,
            rawArgb = opaqueArgb,
            hex = safeHex,
            labL = finiteInRange(item.lab.l, analyzed.lab.l, 0.0, 100.0),
            labA = finiteInRange(item.lab.a, analyzed.lab.a, -128.0, 127.0),
            labB = finiteInRange(item.lab.b, analyzed.lab.b, -128.0, 127.0),
            ralCode =
            item.ralCode
                .trim()
                .take(32)
                .ifBlank { analyzed.bestMatch?.entry?.code.orEmpty() },
            ralName =
            item.ralName
                .trim()
                .take(64)
                .ifBlank { analyzed.bestMatch?.entry?.name.orEmpty() },
            deltaE = finiteInRange(item.deltaE, 0.0, 0.0, 200.0),
            cctKelvin = 6500,
            isCalibrated = false,
            lightingTag = item.lightingTag.trim().take(24).ifBlank { "D65" },
            createdAtMs = (baseEpochMs - idx).coerceAtLeast(0L),
        )
    }

    private fun normalizeArgb(
        rawArgb: Int,
        hex: String,
    ): Int {
        val alpha = (rawArgb ushr 24) and 0xFF
        val trimmedHex = hex.trim()
        val parsed =
            if (alpha == 0 && hexRegex.matches(trimmedHex)) {
                val rgb = trimmedHex.removePrefix("#").toIntOrNull(16) ?: 0
                rgb or (0xFF shl 24)
            } else {
                0
            }
        return when {
            parsed != 0 -> parsed
            alpha == 0 -> (rawArgb and 0x00FFFFFF) or (0xFF shl 24)
            else -> rawArgb
        }
    }

    private fun finiteInRange(
        raw: Double,
        fallback: Double,
        min: Double,
        max: Double,
    ): Double = if (raw.isFinite()) raw.coerceIn(min, max) else fallback
}
