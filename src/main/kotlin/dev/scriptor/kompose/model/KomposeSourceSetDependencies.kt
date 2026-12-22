package dev.scriptor.kompose.model

import kotlinx.serialization.Serializable

@Serializable
data class KomposeSourceSetDependencies(
    val common: KomposeDependencies,
    val compile: KomposeDependencies,
    val runtime: KomposeDependencies,
)
