package com.snsnursery.landscapein.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.snsnursery.landscapein.data.local.entity.CatalogCacheEntity
import com.snsnursery.landscapein.data.local.entity.ChatTurnEntity
import com.snsnursery.landscapein.data.local.entity.DesignElementEntity
import com.snsnursery.landscapein.data.local.entity.ProjectEntity
import com.snsnursery.landscapein.data.local.entity.QuotationSnapshotEntity
import com.snsnursery.landscapein.data.local.entity.SourcingRequestEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    fun observeProject(projectId: String): Flow<ProjectEntity?>

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Update
    suspend fun update(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteById(projectId: String)
}

@Dao
interface DesignElementDao {
    @Query("SELECT * FROM design_elements WHERE projectId = :projectId ORDER BY zIndex ASC")
    fun observeByProject(projectId: String): Flow<List<DesignElementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(elements: List<DesignElementEntity>)

    @Query("DELETE FROM design_elements WHERE projectId = :projectId")
    suspend fun deleteByProject(projectId: String)

    @Query("DELETE FROM design_elements WHERE id = :elementId")
    suspend fun deleteById(elementId: String)
}

@Dao
interface QuotationSnapshotDao {
    @Query("SELECT * FROM quotation_snapshots WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeByProject(projectId: String): Flow<List<QuotationSnapshotEntity>>

    @Query("SELECT * FROM quotation_snapshots WHERE projectId = :projectId ORDER BY createdAt DESC LIMIT 1")
    fun observeLatest(projectId: String): Flow<QuotationSnapshotEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: QuotationSnapshotEntity)
}

@Dao
interface SourcingRequestDao {
    @Query("SELECT * FROM sourcing_requests ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SourcingRequestEntity>>

    @Query("SELECT COUNT(*) FROM sourcing_requests")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(request: SourcingRequestEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(requests: List<SourcingRequestEntity>)

    @Query("UPDATE sourcing_requests SET status = :newStatus, quotedPriceIdr = :quotedPrice, updatedAt = :updatedAt WHERE id = :requestId")
    suspend fun updateStatus(requestId: String, newStatus: String, quotedPrice: Long, updatedAt: Long)
}

@Dao
interface CatalogCacheDao {
    @Query("SELECT * FROM catalog_cache ORDER BY plantId ASC")
    fun observeAll(): Flow<List<CatalogCacheEntity>>

    @Query("SELECT * FROM catalog_cache WHERE plantId = :plantId")
    suspend fun getById(plantId: String): CatalogCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<CatalogCacheEntity>)
}

/** Folder proyek — riwayat percakapan per sesi, cabang via parentTurnId. */
@Dao
interface ChatTurnDao {
    @Query("SELECT * FROM chat_turns WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun observeBySession(sessionId: String): Flow<List<ChatTurnEntity>>

    @Query("SELECT * FROM chat_turns WHERE parentTurnId = :turnId ORDER BY timestamp ASC")
    fun anakDari(turnId: String): Flow<List<ChatTurnEntity>>

    @Query("SELECT * FROM chat_turns WHERE projectId = :projectId ORDER BY timestamp DESC LIMIT 1")
    suspend fun terakhirProyek(projectId: String): ChatTurnEntity?

    @Query("SELECT COUNT(*) FROM chat_turns WHERE sessionId = :sessionId")
    suspend fun hitungSesi(sessionId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(turn: ChatTurnEntity)

    @Query("DELETE FROM chat_turns WHERE sessionId = :sessionId")
    suspend fun hapusSesi(sessionId: String)
}
