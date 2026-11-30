package com.rain.browser.data

import java.util.UUID

data class TabGroup(
    val id: String,
    val name: String,
    val createdAt: Long
)

/** Stores named tab groups. Tab membership is persisted with the corresponding tab session entries. */
class TabGroupRepository(private val storage: Storage) {

    fun list(): List<TabGroup> = storage.query(TABLE, orderBy = "created_at ASC")
        .mapNotNull { row ->
            runCatching {
                TabGroup(
                    id = row.getValue("id"),
                    name = row.getValue("name"),
                    createdAt = row.getValue("created_at").toLong()
                )
            }.getOrNull()
        }

    fun create(name: String, createdAt: Long = System.currentTimeMillis()): TabGroup {
        val safeName = validateName(name)
        require(list().none { it.name.equals(safeName, ignoreCase = true) }) {
            "A tab group with this name already exists"
        }
        val group = TabGroup(UUID.randomUUID().toString(), safeName, createdAt)
        storage.set(TABLE, group.id, mapOf(
            "name" to group.name,
            "created_at" to group.createdAt.toString()
        ))
        return group
    }

    fun rename(id: String, name: String): Boolean {
        val safeName = validateName(name)
        require(list().none { it.id != id && it.name.equals(safeName, ignoreCase = true) }) {
            "A tab group with this name already exists"
        }
        val existing = storage.get(TABLE, id) ?: return false
        storage.set(TABLE, id, mapOf(
            "name" to safeName,
            "created_at" to existing["created_at"].orEmpty()
        ))
        return true
    }

    fun delete(id: String): Boolean = storage.delete(TABLE, id) > 0

    fun prune(activeGroupIds: Set<String>): Int =
        list().filterNot { it.id in activeGroupIds }.sumOf { storage.delete(TABLE, it.id) }

    private fun validateName(value: String): String {
        val safeName = value.trim()
        require(safeName.isNotEmpty()) { "Tab group name cannot be empty" }
        require(safeName.length <= MAX_NAME_LENGTH) { "Tab group name is too long" }
        return safeName
    }

    private companion object {
        const val TABLE = "tab_groups"
        const val MAX_NAME_LENGTH = 40
    }
}
