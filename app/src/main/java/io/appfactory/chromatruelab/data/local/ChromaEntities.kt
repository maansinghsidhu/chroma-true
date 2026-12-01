package io.appfactory.chromatruelab.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "swatches",
    foreignKeys = [
        ForeignKey(
            entity = ProjectBoardEntity::class,
            parentColumns = ["id"],
            childColumns = ["boardId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["boardId"]),
        Index(value = ["pinnedOnWidget"]),
    ],
)
data class SwatchEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val label: String,
    val plainName: String,
    val calibratedArgb: Int,
    val rawArgb: Int,
    val hex: String,
    val labL: Double,
    val labA: Double,
    val labB: Double,
    val ralCode: String,
    val ralName: String,
    val deltaE: Double,
    val cctKelvin: Int,
    val isCalibrated: Boolean,
    val boardId: Long? = null,
    val pinnedOnWidget: Boolean = false,
    val lightingTag: String = "Daylight",
    val notes: String = "",
    val createdAtMs: Long,
)

@Entity(tableName = "project_boards")
data class ProjectBoardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String,
    val paletteHexesCsv: String,
    val createdAtMs: Long,
)

@Entity(tableName = "multi_light_pairs")
data class MultiLightComparisonEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val lightALabel: String,
    val lightAArgb: Int,
    val lightACct: Int,
    val lightBLabel: String,
    val lightBArgb: Int,
    val lightBCct: Int,
    val deltaE2000: Double,
    val createdAtMs: Long,
)
