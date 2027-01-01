package com.example.exspending.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.exspending.data.entity.AppMetaEntity

@Dao
interface AppMetaDao {
    @Query("SELECT * FROM app_meta")
    suspend fun getAll(): List<AppMetaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AppMetaEntity>)

    @Query("DELETE FROM app_meta")
    suspend fun deleteAll()
}
