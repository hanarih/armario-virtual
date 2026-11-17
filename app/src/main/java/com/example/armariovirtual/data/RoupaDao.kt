package com.example.armariovirtual.data

import com.example.armariovirtual.model.Roupa

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Delete
import androidx.room.Update

@Dao
interface RoupaDao {

    @Insert
    suspend fun inserir(roupa: Roupa)

    @Update
    suspend fun atualizar(roupa: Roupa)

    @Query("SELECT * FROM roupas")
    suspend fun listarTodas(): List<Roupa>

    @Query("SELECT * FROM roupas WHERE id = :id")
    suspend fun buscarPorId(id: Int): Roupa?

    @Delete
    suspend fun excluir(roupa: Roupa)
}
