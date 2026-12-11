package com.rain.core.contracts

data class ModuleDescriptor(
    val id: ModuleId,
    val version: String,
    val dependencies: Set<ModuleId> = emptySet()
) {
    init {
        require(version.isNotBlank()) { "Module version must not be blank." }
        require(id !in dependencies) { "A module cannot depend on itself." }
    }
}
