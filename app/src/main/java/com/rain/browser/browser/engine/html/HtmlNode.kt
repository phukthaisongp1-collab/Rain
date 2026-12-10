package com.rain.browser.browser.engine.html

/**
 * Small, mutable DOM model for the E0 parser proof of concept.
 *
 * It is deliberately not a complete WHATWG DOM implementation.
 */
sealed class HtmlNode {
    private val mutableChildren = mutableListOf<HtmlNode>()

    var parent: HtmlNode? = null
        private set

    val children: List<HtmlNode>
        get() = mutableChildren.toList()

    open val canHaveChildren: Boolean = false

    open var textContent: String
        get() = mutableChildren.joinToString(separator = "") { it.textContent }
        set(value) {
            if (!canHaveChildren) return
            while (mutableChildren.isNotEmpty()) {
                removeChild(mutableChildren.last())
            }
            appendChild(HtmlText(value))
        }

    fun appendChild(child: HtmlNode): HtmlNode {
        require(canHaveChildren) { "This node cannot contain children." }
        require(child !== this) { "A node cannot contain itself." }
        require(child !is HtmlDocument) { "A document cannot be inserted as a child." }

        var ancestor: HtmlNode? = this
        while (ancestor != null) {
            require(ancestor !== child) { "Appending this node would create a cycle." }
            ancestor = ancestor.parent
        }

        if (this is HtmlDocument && child is HtmlElement) {
            require(mutableChildren.none { it is HtmlElement }) {
                "A document can contain only one document element."
            }
        }

        child.parent?.removeChild(child)
        mutableChildren.add(child)
        child.parent = this
        return child
    }

    fun removeChild(child: HtmlNode): HtmlNode {
        require(mutableChildren.remove(child)) { "The node is not a child of this parent." }
        child.parent = null
        return child
    }

    internal fun insertChildBefore(child: HtmlNode, reference: HtmlNode?) {
        require(canHaveChildren) { "This node cannot contain children." }
        require(child !== this) { "A node cannot contain itself." }
        require(child !is HtmlDocument) { "A document cannot be inserted as a child." }
        var ancestor: HtmlNode? = this
        while (ancestor != null) {
            require(ancestor !== child) { "Appending this node would create a cycle." }
            ancestor = ancestor.parent
        }
        require(reference == null || mutableChildren.contains(reference)) {
            "Reference node is not a child."
        }
        if (reference === child) return

        if (this is HtmlDocument && child is HtmlElement) {
            require(mutableChildren.none { it is HtmlElement && it !== child }) {
                "A document can contain only one document element."
            }
        }

        child.parent?.removeChild(child)
        val index = if (reference == null) -1 else mutableChildren.indexOf(reference)
        require(reference == null || index >= 0) { "Reference node is not a child after detaching the child." }
        if (index < 0) mutableChildren.add(child) else mutableChildren.add(index, child)
        child.parent = this
    }
}

class HtmlDocument : HtmlNode() {
    override val canHaveChildren: Boolean = true

    val documentElement: HtmlElement?
        get() = children.filterIsInstance<HtmlElement>().firstOrNull()

    fun getElementById(id: String): HtmlElement? {
        if (id.isEmpty()) return null
        fun find(node: HtmlNode): HtmlElement? {
            if (node is HtmlElement && node.getAttribute("id") == id) return node
            for (child in node.children) {
                val found = find(child)
                if (found != null) return found
            }
            return null
        }
        return find(this)
    }
}

class HtmlElement(
    val tagName: String,
    attributes: Map<String, String> = emptyMap(),
) : HtmlNode() {
    override val canHaveChildren: Boolean = true

    private val attributes = linkedMapOf<String, String>().apply {
        attributes.forEach { (name, value) -> put(name.lowercase(), value) }
    }

    fun getAttribute(name: String): String? = attributes[name.lowercase()]

    fun hasAttribute(name: String): Boolean = attributes.containsKey(name.lowercase())

    fun setAttribute(name: String, value: String) {
        require(name.isNotBlank()) { "Attribute name cannot be blank." }
        attributes[name.lowercase()] = value
    }

    fun removeAttribute(name: String): String? = attributes.remove(name.lowercase())

    fun attributesSnapshot(): Map<String, String> = attributes.toMap()
}

class HtmlText(
    override var textContent: String,
) : HtmlNode()

class HtmlComment(
    val data: String,
) : HtmlNode()

class HtmlDoctype(
    val name: String,
) : HtmlNode()
