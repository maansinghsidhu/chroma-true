package io.appfactory.chromatruelab.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SwatchDao {
    @Query("SELECT * FROM swatches ORDER BY createdAtMs DESC")
    fun observeSwatches(): Flow<List<SwatchEntity>>

    @Query(
        """
        SELECT * FROM swatches
        WHERE label LIKE '%' || :query || '%'
           OR plainName LIKE '%' || :query || '%'
           OR hex LIKE '%' || :query || '%'
           OR ralCode LIKE '%' || :query || '%'
           OR ralName LIKE '%' || :query || '%'
        ORDER BY createdAtMs DESC
        """,
    )
    fun searchSwatches(query: String): Flow<List<SwatchEntity>>

    @Query("SELECT * FROM swatches WHERE pinnedOnWidget = 1 ORDER BY createdAtMs DESC LIMIT :limit")
    suspend fun getPinnedSwatchesSync(limit: Int = 4): List<SwatchEntity>

    @Query("SELECT * FROM swatches WHERE boardId = :boardId ORDER BY createdAtMs DESC")
    suspend fun getSwatchesForBoardSync(boardId: Long): List<SwatchEntity>

    @Query("SELECT * FROM swatches WHERE boardId IS NULL ORDER BY createdAtMs DESC")
    suspend fun getUnboardedSwatchesSync(): List<SwatchEntity>

    @Query("SELECT * FROM swatches ORDER BY createdAtMs DESC")
    suspend fun getAllSwatchesSync(): List<SwatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSwatch(swatch: SwatchEntity): Long

    @Update
    suspend fun updateSwatch(swatch: SwatchEntity)

    @Query("DELETE FROM swatches WHERE id = :id")
    suspend fun deleteSwatchById(id: Long)

    @Query("UPDATE swatches SET pinnedOnWidget = :pinned WHERE id = :id")
    suspend fun setSwatchPinned(
        id: Long,
        pinned: Boolean,
    )
}

@Dao
interface BoardDao {
    @Query("SELECT * FROM project_boards ORDER BY createdAtMs DESC")
    fun observeBoards(): Flow<List<ProjectBoardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBoard(board: ProjectBoardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSwatches(swatches: List<SwatchEntity>)

    @Query("DELETE FROM project_boards WHERE id = :id")
    suspend fun deleteBoardById(id: Long)
}

@Dao
interface ComparisonDao {
    @Query("SELECT * FROM multi_light_pairs ORDER BY createdAtMs DESC")
    fun observeComparisons(): Flow<List<MultiLightComparisonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComparison(comparison: MultiLightComparisonEntity): Long

    @Query("DELETE FROM multi_light_pairs WHERE id = :id")
    suspend fun deleteComparisonById(id: Long)
}
