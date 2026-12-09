package com.cet6.worddaily.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyRecordDao {

    /** 全部记录；Room 会自动在数据变化时重新发射。 */
    @Query("SELECT * FROM study_records ORDER BY date DESC, wordId DESC")
    fun observeAll(): Flow<List<StudyRecord>>

    @Query("SELECT * FROM study_records WHERE bank = :bank AND wordId = :wordId LIMIT 1")
    suspend fun findByWordId(bank: String, wordId: Int): StudyRecord?

    @Upsert
    suspend fun upsert(record: StudyRecord)

    @Query("DELETE FROM study_records WHERE bank = :bank AND wordId = :wordId")
    suspend fun deleteByWordId(bank: String, wordId: Int)

    /** 清空全部标记，仅用于调度规则变更时的版本迁移。 */
    @Query("DELETE FROM study_records")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM study_records WHERE bank = :bank AND status = :status")
    fun countByStatus(bank: String, status: Int): Flow<Int>
}
