package io.appfactory.chromatruelab.domain.export

import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.model.LabColor
import io.appfactory.chromatruelab.domain.model.SampledColorInfo
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.util.Locale

@Serializable
data class ExportSwatchItem(
    val name: String,
    val hex: String,
    val argb: Int,
    val ralCode: String = "",
    val ralName: String = "",
    val deltaE: Double = 0.0,
    val lab: LabColor,
    val lightingTag: String = "D65",
)

@Serializable
data class ChromaBackupPayload(
    val version: Int = 1,
    val exportedAtEpochMs: Long,
    val swatches: List<ExportSwatchItem>,
    val boardName: String? = null,
)

/**
 * Generates offline studio-grade swatch board exports:
 * SVG card, CSS & Jetpack Compose Color.kt tokens, Adobe Swatch Exchange (.ase), and JSON backup.
 */
object ExportStudioEngine {
    private val jsonFormat =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }

    fun toSvgBoard(
        boardTitle: String,
        swatches: List<ExportSwatchItem>,
    ): String {
        val safeTitle = ExportFormatHelpers.escapeXml(boardTitle.ifBlank { "ChromaTrue Swatch Board" })
        val items = swatches.take(16)
        val cols = items.size.coerceAtLeast(1).coerceAtMost(4)
        val rows = ((items.size + cols - 1) / cols).coerceAtLeast(1)
        val cardW = 220
        val cardH = 190
        val pad = 28
        val width = pad * 2 + cols * cardW + (cols - 1) * 16
        val height = 96 + rows * (cardH + 16) + pad

        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine(
                """<svg xmlns="http://www.w3.org/2000/svg" width="$width" height="$height" """ +
                    """viewBox="0 0 $width $height">""",
            )
            appendLine("""  <rect width="100%" height="100%" fill="#1E1E20"/>""")
            appendLine(
                """  <text x="$pad" y="46" fill="#F4F4F2" font-family="sans-serif" """ +
                    """font-size="24" font-weight="bold">$safeTitle</text>""",
            )
            appendLine(
                """  <text x="$pad" y="70" fill="#C2C2C8" font-family="monospace" font-size="13">""" +
                    """ChromaTrue Calibrated Studio Board • ${items.size} swatches</text>""",
            )
            items.forEachIndexed { idx, item ->
                val x = pad + (idx % cols) * (cardW + 16)
                val y = 92 + (idx / cols) * (cardH + 16)
                val safeHex = ExportFormatHelpers.normalizeHexColor(item.hex, item.argb)
                val safeName = ExportFormatHelpers.escapeXml(item.name.take(24))
                val matchText =
                    if (item.ralCode.isNotBlank()) {
                        "${item.ralCode} • ΔE ${"%.1f".format(Locale.US, item.deltaE)}"
                    } else {
                        item.lightingTag
                    }
                val ralText = ExportFormatHelpers.escapeXml(matchText)
                appendLine("""  <g transform="translate($x, $y)">""")
                appendLine("""    <rect width="$cardW" height="$cardH" rx="12" fill="#242427" stroke="#434349"/>""")
                appendLine("""    <rect x="10" y="10" width="${cardW - 20}" height="106" rx="8" fill="$safeHex"/>""")
                appendLine(
                    """    <text x="14" y="138" fill="#F4F4F2" font-family="sans-serif" """ +
                        """font-size="14" font-weight="bold">$safeName</text>""",
                )
                appendLine(
                    """    <text x="14" y="158" fill="#78A9FF" font-family="monospace" font-size="13">""" +
                        """${ExportFormatHelpers.escapeXml(safeHex)}</text>""",
                )
                appendLine(
                    """    <text x="14" y="176" fill="#C2C2C8" font-family="monospace" font-size="11">""" +
                        """$ralText</text>""",
                )
                appendLine("""  </g>""")
            }
            appendLine("</svg>")
        }
    }

    fun toCssAndComposeTokens(
        boardTitle: String,
        swatches: List<ExportSwatchItem>,
    ): String {
        val safeName = ExportFormatHelpers.sanitizeSlug(boardTitle.ifBlank { "chroma_palette" })
        val safeTitleComment = sanitizeComment(boardTitle)
        val usedCss = mutableMapOf<String, Int>()
        val usedCompose = mutableMapOf<String, Int>()
        return buildString {
            appendLine("/* ChromaTrue — CSS Custom Properties ($safeTitleComment) */")
            appendLine(":root {")
            swatches.forEachIndexed { index, item ->
                val baseSlug = ExportFormatHelpers.sanitizeSlug(item.name).ifBlank { "swatch_${index + 1}" }
                val token = uniqueToken(baseSlug, usedCss, "_")
                val safeHex = ExportFormatHelpers.normalizeHexColor(item.hex, item.argb)
                val safeTag = sanitizeComment(item.ralCode.ifBlank { item.lightingTag })
                appendLine("  --$safeName-$token: $safeHex; /* $safeTag */")
            }
            appendLine("}")
            appendLine()
            appendLine("// ChromaTrue — Jetpack Compose Color.kt Tokens")
            appendLine("import androidx.compose.ui.graphics.Color")
            appendLine()
            swatches.forEachIndexed { index, item ->
                val basePascal = ExportFormatHelpers.toPascalCase(item.name).ifBlank { "Swatch${index + 1}" }
                val pascal = uniqueToken(basePascal, usedCompose, "_")
                val safeHex = ExportFormatHelpers.normalizeHexColor(item.hex, item.argb)
                val hexNoHash = safeHex.removePrefix("#")
                val safeNote = sanitizeComment("${item.name} (${item.ralCode})")
                appendLine("val $pascal = Color(0xFF$hexNoHash) // $safeNote")
            }
        }
    }

    private fun sanitizeComment(raw: String): String {
        val noClose = raw.replace("*/", "* /")
        return noClose.replace("\r", " ").replace("\n", " ").trim()
    }

    private fun uniqueToken(
        base: String,
        seenCounts: MutableMap<String, Int>,
        separator: String,
    ): String {
        val count = (seenCounts[base] ?: 0) + 1
        seenCounts[base] = count
        return if (count == 1) base else "$base$separator$count"
    }

    fun toAdobeAseBytes(swatches: List<ExportSwatchItem>): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf('A'.code.toByte(), 'S'.code.toByte(), 'E'.code.toByte(), 'F'.code.toByte()))
        out.write(ExportFormatHelpers.beInt(0x00010000))
        out.write(ExportFormatHelpers.beInt(swatches.size))

        swatches.forEach { item ->
            val body = ByteArrayOutputStream()
            val nameChars = item.name.take(64) + "\u0000"
            body.write(ExportFormatHelpers.beShort(nameChars.length))
            body.write(nameChars.toByteArray(StandardCharsets.UTF_16BE))
            body.write(byteArrayOf('R'.code.toByte(), 'G'.code.toByte(), 'B'.code.toByte(), ' '.code.toByte()))
            body.write(ExportFormatHelpers.beFloat(ColorScience.red(item.argb) / 255f))
            body.write(ExportFormatHelpers.beFloat(ColorScience.green(item.argb) / 255f))
            body.write(ExportFormatHelpers.beFloat(ColorScience.blue(item.argb) / 255f))
            body.write(ExportFormatHelpers.beShort(2))

            val payload = body.toByteArray()
            out.write(ExportFormatHelpers.beShort(0x0001))
            out.write(ExportFormatHelpers.beInt(payload.size))
            out.write(payload)
        }
        return out.toByteArray()
    }

    fun toBackupJson(
        swatches: List<ExportSwatchItem>,
        boardName: String? = null,
        exportedAtMs: Long = System.currentTimeMillis(),
    ): String = jsonFormat.encodeToString(
        ChromaBackupPayload(
            version = 1,
            exportedAtEpochMs = exportedAtMs,
            swatches = swatches,
            boardName = boardName,
        ),
    )

    private const val MAX_BACKUP_JSON_CHARS = 5 * 1024 * 1024
    private const val MAX_BACKUP_SWATCHES = 2_500

    fun parseBackupJson(rawJson: String): ChromaBackupPayload {
        if (rawJson.length > MAX_BACKUP_JSON_CHARS) {
            throw SerializationException("Backup JSON exceeds maximum allowed size.")
        }
        ExportFormatHelpers.assertBoundedBackupJson(rawJson)
        val payload = jsonFormat.decodeFromString<ChromaBackupPayload>(rawJson)
        if (payload.swatches.size > MAX_BACKUP_SWATCHES) {
            throw SerializationException("Backup JSON exceeds maximum swatch count.")
        }
        return payload
    }

    fun fromSampled(
        info: SampledColorInfo,
        label: String = info.plainEnglishName,
        lightingTag: String = "D65",
    ): ExportSwatchItem = ExportSwatchItem(
        name = label,
        hex = info.hex,
        argb = info.calibratedArgb,
        ralCode = info.bestMatch?.entry?.code.orEmpty(),
        ralName = info.bestMatch?.entry?.name.orEmpty(),
        deltaE = info.bestMatch?.deltaE2000 ?: 0.0,
        lab = info.lab,
        lightingTag = lightingTag,
    )
}

private object ExportFormatHelpers {
    private val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")

    fun normalizeHexColor(
        rawHex: String,
        fallbackArgb: Int,
    ): String {
        val candidate = rawHex.trim().let { if (it.startsWith("#")) it else "#$it" }
        return if (hexRegex.matches(candidate)) {
            candidate.uppercase()
        } else {
            ColorScience.formatHex(fallbackArgb)
        }
    }

    fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    fun sanitizeSlug(input: String): String = input.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

    fun toPascalCase(input: String): String = input.split(Regex("[^A-Za-z0-9]+"))
        .filter { it.isNotBlank() }
        .joinToString("") { part ->
            part.lowercase().replaceFirstChar { it.uppercaseChar() }
        }.let { result ->
            if (result.firstOrNull()?.isDigit() == true) "Color$result" else result
        }

    fun beInt(value: Int): ByteArray = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(value).array()

    fun beShort(value: Int): ByteArray {
        val buf = ByteBuffer.allocate(2).order(ByteOrder.BIG_ENDIAN)
        return buf.putShort(value.toShort()).array()
    }

    fun beFloat(value: Float): ByteArray = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putFloat(value).array()

    fun assertBoundedBackupJson(
        rawJson: String,
        maxDepth: Int = 32,
        maxObjects: Int = 2_500,
    ) {
        var inString = false
        var escaped = false
        var depth = 0
        var objectCount = 0
        for (ch in rawJson) {
            if (inString) {
                inString = !(ch == '"' && !escaped)
                escaped = !escaped && ch == '\\'
                continue
            }
            if (ch == '"') {
                inString = true
            } else {
                val delta = updateJsonBracketDepth(ch, depth, maxDepth, objectCount, maxObjects)
                depth = delta.first
                objectCount = delta.second
            }
        }
    }

    private fun updateJsonBracketDepth(
        ch: Char,
        depth: Int,
        maxDepth: Int,
        objectCount: Int,
        maxObjects: Int,
    ): Pair<Int, Int> {
        var nextDepth = depth
        var nextObjects = objectCount
        when (ch) {
            '{', '[' -> {
                nextDepth++
                if (nextDepth > maxDepth) jsonFail("Backup JSON nesting exceeds safe limit ($maxDepth)")
                if (ch == '{' && ++nextObjects > maxObjects) {
                    jsonFail("Backup JSON exceeds safe object limit ($maxObjects)")
                }
            }
            '}', ']' -> {
                nextDepth--
                if (nextDepth < 0) jsonFail("Malformed JSON bracket structure")
            }
        }
        return nextDepth to nextObjects
    }

    private fun jsonFail(reason: String): Nothing = throw SerializationException(reason)
}
