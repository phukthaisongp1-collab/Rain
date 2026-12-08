package com.rain.core.contracts

data class ModuleId(val value: String) {
    init {
        require(value.matches(Regex("[a-z][a-z0-9-]*"))) {
            "Module ID must start with a lowercase letter and contain only lowercase letters, digits, or hyphens."
        }
    }

    override fun toString(): String = value
}
