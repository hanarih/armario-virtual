package com.example.armariovirtual.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(tableName = "looks")
data class Look(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nome: String,
    val roupas: String,
    val analise: String,
    val dataCriacao: String,

    @ColumnInfo(defaultValue = "0")
    val favorito: Boolean = false

)
