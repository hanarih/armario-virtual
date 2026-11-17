package com.example.armariovirtual.data

import com.example.armariovirtual.model.Look

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Delete

@Dao
interface LookDao {

    @Insert
    suspend fun inserir(look: Look)

    @Query("SELECT * FROM looks ORDER BY id DESC")
    suspend fun listarTodos(): List<Look>

    @Delete
    suspend fun excluir(look: Look)

    @Query("SELECT * FROM looks WHERE id = :id")
    suspend fun buscarPorId(id: Int): Look?

    @androidx.room.Update
    suspend fun atualizar(look: Look)

    @Query("UPDATE looks SET favorito = :favorito WHERE id = :id")
    suspend fun alterarFavorito(id: Int, favorito: Boolean)
}
