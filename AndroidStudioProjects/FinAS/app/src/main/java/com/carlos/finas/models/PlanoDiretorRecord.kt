package com.carlos.finas.models

data class PlanoDiretorRecord(
    val anoReferencia: Int,
    val mes: Int,
    val classificacao: String,
    val conta: String,
    val valorPlanejado: Double,
    val inflacaoPremissa: Double
)