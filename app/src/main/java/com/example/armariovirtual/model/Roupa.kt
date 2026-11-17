package com.example.armariovirtual.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(tableName = "roupas")
data class Roupa(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nome: String,
    val cor: String,
    val estilo: String,
    val caminhoImagem: String,
    @ColumnInfo(defaultValue = "''")
    val analise: String = ""
)
