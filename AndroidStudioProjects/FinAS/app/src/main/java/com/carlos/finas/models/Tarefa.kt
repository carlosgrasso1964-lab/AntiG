package com.carlos.finas.models

data class Tarefa(
    val id: Int,
    val data: String,
    val descricao: String,
    val concluida: Boolean
)