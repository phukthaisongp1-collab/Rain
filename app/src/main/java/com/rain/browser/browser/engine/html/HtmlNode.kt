package com.rain.browser.browser.engine.html

const val HTML_NAMESPACE = "http://www.w3.org/1999/xhtml"
const val SVG_NAMESPACE = "http://www.w3.org/2000/svg"
const val MATHML_NAMESPACE = "http://www.w3.org/1998/Math/MathML"
const val XLINK_NAMESPACE = "http://www.w3.org/1999/xlink"
const val XML_NAMESPACE = "http://www.w3.org/XML/1998/namespace"
const val XMLNS_NAMESPACE = "http://www.w3.org/2000/xmlns/"

/**
 * Small, mutable DOM model for the RAIN HTML parser and renderer prototypes.
 *
 * This is not a complete WHATWG DOM implementation. Namespace and template
 * storage are represented so parser adapters do not silently flatten them.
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
        require(reference == null || index >= 0) {
            "Reference node is not a child after detaching the child."
        }
        if (index < 0) mutableChildren.add(child) else mutableChildren.add(index, child)
        child.parent = this
    }
}

enum class HtmlDocumentMode {
    NO_QUIRKS,
    QUIRKS,
    LIMITED_QUIRKS,
}

data class HtmlAttribute(
    val namespaceUri: String?,
    val qualifiedName: String,
    val localName: String,
    val value: String,
)

class HtmlDocument : HtmlNode() {
    override val canHaveChildren: Boolean = true

    var documentMode: HtmlDocumentMode = HtmlDocumentMode.NO_QUIRKS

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

class HtmlDocumentFragment : HtmlNode() {
    override val canHaveChildren: Boolean = true
}

class HtmlElement(
    val tagName: String,
    attributes: Map<String, String> = emptyMap(),
    val namespaceUri: String = HTML_NAMESPACE,
) : HtmlNode() {
    override val canHaveChildren: Boolean = true

    private val attributes = linkedMapOf<String, HtmlAttribute>()

    /**
     * HTMLTemplateElement stores parsed descendants in a separate fragment.
     * Other elements return null.
     */
    val templateContent: HtmlDocumentFragment? =
        if (namespaceUri == HTML_NAMESPACE && tagName.equals("template", ignoreCase = true)) {
            HtmlDocumentFragment()
        } else {
            null
        }

    init {
        attributes.forEach { (name, value) -> setAttribute(name, value) }
    }

    fun getAttribute(name: String): String? {
        val exact = attributes.values.firstOrNull { it.qualifiedName == name }
        if (exact != null) return exact.value
        val normalized = normalizeName(name)
        return attributes[attributeKey(null, normalized)]?.value
    }

    fun getAttributeNS(namespaceUri: String?, localName: String): String? =
        attributes[attributeKey(namespaceUri, normalizeLocalName(localName, namespaceUri))]?.value

    fun hasAttribute(name: String): Boolean = getAttribute(name) != null

    fun hasAttributeNS(namespaceUri: String?, localName: String): Boolean =
        getAttributeNS(namespaceUri, localName) != null

    fun setAttribute(name: String, value: String) {
        require(name.isNotBlank()) { "Attribute name cannot be blank." }
        val normalized = normalizeName(name)
        setAttributeNS(null, normalized, normalized, value)
    }

    fun setAttributeNS(
        namespaceUri: String?,
        qualifiedName: String,
        localName: String,
        value: String,
    ) {
        require(qualifiedName.isNotBlank()) { "Attribute name cannot be blank." }
        require(localName.isNotBlank()) { "Attribute local name cannot be blank." }
        val normalizedLocalName = normalizeLocalName(localName, namespaceUri)
        val normalizedQualifiedName =
            if (namespaceUri == null && this.namespaceUri == HTML_NAMESPACE) {
                qualifiedName.lowercase()
            } else {
                qualifiedName
            }
        val attribute = HtmlAttribute(
            namespaceUri = namespaceUri,
            qualifiedName = normalizedQualifiedName,
            localName = normalizedLocalName,
            value = value,
        )
        attributes[attributeKey(namespaceUri, normalizedLocalName)] = attribute
    }

    fun removeAttribute(name: String): String? {
        val normalized = normalizeName(name)
        return attributes.remove(attributeKey(null, normalized))?.value
    }

    fun removeAttributeNS(namespaceUri: String?, localName: String): String? {
        val normalized = normalizeLocalName(localName, namespaceUri)
        return attributes.remove(attributeKey(namespaceUri, normalized))?.value
    }

    fun attributesSnapshot(): Map<String, String> =
        attributes.values.associate { it.qualifiedName to it.value }

    fun attributesWithNamespaceSnapshot(): List<HtmlAttribute> = attributes.values.toList()

    private fun normalizeName(name: String): String =
        if (namespaceUri == HTML_NAMESPACE) name.lowercase() else name

    private fun normalizeLocalName(localName: String, attributeNamespace: String?): String =
        if (attributeNamespace == null && namespaceUri == HTML_NAMESPACE) {
            localName.lowercase()
        } else {
            localName
        }

    private fun attributeKey(attributeNamespace: String?, localName: String): String =
        "${attributeNamespace.orEmpty()}\u0000$localName"
}

class HtmlText(
    override var textContent: String,
) : HtmlNode()

class HtmlComment(
    val data: String,
) : HtmlNode()

class HtmlDoctype(
    val name: String,
    val publicIdentifier: String? = null,
    val systemIdentifier: String? = null,
) : HtmlNode()
