package com.example.armariovirtual

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Delete

@Dao
interface RoupaDao {

    @Insert
    suspend fun inserir(roupa: Roupa)

    @Query("SELECT * FROM roupas")
    suspend fun listarTodas(): List<Roupa>

    @Delete
    suspend fun excluir(roupa: Roupa)
}
