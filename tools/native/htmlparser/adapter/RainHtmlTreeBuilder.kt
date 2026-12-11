package com.rain.browser.browser.engine.html

import nu.validator.htmlparser.common.DocumentMode
import nu.validator.htmlparser.impl.CoalescingTreeBuilder
import nu.validator.htmlparser.impl.HtmlAttributes

/**
 * Test-only adapter from validator/htmlparser's WHATWG tree builder to RAIN's DOM model.
 * This adapter is not wired into production navigation or rendering.
 */
internal class RainHtmlTreeBuilder : CoalescingTreeBuilder<HtmlNode>() {
    val document = HtmlDocument()

    override fun wantsComments(): Boolean = true

    override fun createElement(
        ns: String,
        name: String,
        attributes: HtmlAttributes,
        intendedParent: HtmlNode?,
    ): HtmlNode {
        val element = HtmlElement(name, namespaceUri = ns.ifBlank { HTML_NAMESPACE })
        addAttributesToElement(element, attributes)
        return element
    }

    override fun createHtmlElementSetAsRoot(attributes: HtmlAttributes): HtmlNode {
        val element = HtmlElement("html", namespaceUri = HTML_NAMESPACE)
        addAttributesToElement(element, attributes)
        if (document.documentElement == null) {
            document.appendChild(element)
        }
        return document.documentElement ?: element
    }

    override fun detachFromParent(element: HtmlNode) {
        element.parent?.removeChild(element)
    }

    override fun hasChildren(element: HtmlNode): Boolean =
        childContainer(element).children.isNotEmpty()

    override fun appendElement(child: HtmlNode, newParent: HtmlNode) {
        childContainer(newParent).appendChild(child)
    }

    override fun appendChildrenToNewParent(oldParent: HtmlNode, newParent: HtmlNode) {
        val oldContainer = childContainer(oldParent)
        val newContainer = childContainer(newParent)
        oldContainer.children.forEach { child ->
            oldContainer.removeChild(child)
            newContainer.appendChild(child)
        }
    }

    override fun insertFosterParentedChild(
        child: HtmlNode,
        table: HtmlNode,
        stackParent: HtmlNode,
    ) {
        val tableParent = table.parent
        if (tableParent == null) {
            appendElement(child, stackParent)
        } else {
            tableParent.insertChildBefore(child, table)
        }
    }

    override fun createAndInsertFosterParentedElement(
        ns: String,
        name: String,
        attributes: HtmlAttributes,
        table: HtmlNode,
        stackParent: HtmlNode,
    ): HtmlNode {
        val element = HtmlElement(name, namespaceUri = ns.ifBlank { HTML_NAMESPACE })
        addAttributesToElement(element, attributes)
        insertFosterParentedChild(element, table, stackParent)
        return element
    }

    override fun appendCharacters(parent: HtmlNode, text: String) {
        val target = childContainer(parent)
        val previous = target.children.lastOrNull()
        if (previous is HtmlText) {
            previous.textContent += text
        } else if (text.isNotEmpty()) {
            target.appendChild(HtmlText(text))
        }
    }

    override fun appendComment(parent: HtmlNode, comment: String) {
        childContainer(parent).appendChild(HtmlComment(comment))
    }

    override fun appendCommentToDocument(comment: String) {
        document.appendChild(HtmlComment(comment))
    }

    override fun appendProcessingInstruction(parent: HtmlNode, target: String, data: String) {
        childContainer(parent).appendChild(HtmlComment(target + data))
    }

    override fun appendProcessingInstructionToDocument(target: String, data: String) {
        document.appendChild(HtmlComment(target + data))
    }

    override fun insertFosterParentedCharacters(text: String, table: HtmlNode, stackParent: HtmlNode) {
        val tableParent = table.parent
        if (tableParent == null) {
            appendCharacters(stackParent, text)
            return
        }

        val siblings = tableParent.children
        val tableIndex = siblings.indexOf(table)
        val previous = siblings.getOrNull(tableIndex - 1)
        if (previous is HtmlText) {
            previous.textContent += text
        } else if (text.isNotEmpty()) {
            tableParent.insertChildBefore(HtmlText(text), table)
        }
    }

    override fun addAttributesToElement(element: HtmlNode, attributes: HtmlAttributes) {
        val target = element as? HtmlElement ?: return
        for (index in 0 until attributes.length) {
            val namespaceUri = attributes.getURI(index).takeIf { it.isNotEmpty() }
            val localName = attributes.getLocalName(index)
            val qualifiedName = attributes.getQName(index).ifBlank { localName }
            if (!target.hasAttributeNS(namespaceUri, localName)) {
                target.setAttributeNS(
                    namespaceUri = namespaceUri,
                    qualifiedName = qualifiedName,
                    localName = localName,
                    value = attributes.getValue(index),
                )
            }
        }
    }

    override fun optionElementPopped(option: HtmlNode) {
        var ancestor = option.parent
        var select: HtmlElement? = null
        while (ancestor != null) {
            if (ancestor is HtmlElement &&
                ancestor.namespaceUri == HTML_NAMESPACE &&
                ancestor.tagName.equals("select", ignoreCase = true)
            ) {
                select = ancestor
                break
            }
            ancestor = ancestor.parent
        }

        val selectElement = select ?: return
        if (selectElement.hasAttribute("multiple")) return

        val selectedContent = findSelectedContent(selectElement) ?: return
        val optionElement = option as? HtmlElement ?: return
        if (!optionElement.hasAttribute("selected") && selectedContent.children.isNotEmpty()) {
            return
        }

        while (selectedContent.children.isNotEmpty()) {
            selectedContent.removeChild(selectedContent.children.last())
        }

        val sourceChildren = childContainer(optionElement).children
        sourceChildren.forEach { child ->
            selectedContent.appendChild(cloneNode(child))
        }
    }

    override fun appendDoctypeToDocument(
        name: String,
        publicIdentifier: String?,
        systemIdentifier: String?,
    ) {
        if (document.children.none { it is HtmlDoctype }) {
            document.insertChildBefore(
                HtmlDoctype(name, publicIdentifier, systemIdentifier),
                document.documentElement,
            )
        }
    }

    override fun documentMode(
        mode: DocumentMode,
        publicIdentifier: String?,
        systemIdentifier: String?,
    ) {
        document.documentMode = when (mode) {
            DocumentMode.STANDARDS_MODE -> HtmlDocumentMode.NO_QUIRKS
            DocumentMode.ALMOST_STANDARDS_MODE -> HtmlDocumentMode.LIMITED_QUIRKS
            DocumentMode.QUIRKS_MODE -> HtmlDocumentMode.QUIRKS
        }
    }

    private fun findSelectedContent(root: HtmlNode): HtmlElement? {
        for (child in childContainer(root).children) {
            if (child is HtmlElement &&
                child.namespaceUri == HTML_NAMESPACE &&
                child.tagName.equals("selectedcontent", ignoreCase = true)
            ) {
                return child
            }
            val nested = if (child is HtmlElement || child is HtmlDocumentFragment) {
                findSelectedContent(child)
            } else {
                null
            }
            if (nested != null) return nested
        }
        return null
    }

    private fun cloneNode(source: HtmlNode): HtmlNode =
        when (source) {
            is HtmlDocument -> HtmlDocument().also { target ->
                source.children.forEach { target.appendChild(cloneNode(it)) }
                target.documentMode = source.documentMode
            }
            is HtmlDocumentFragment -> HtmlDocumentFragment().also { target ->
                source.children.forEach { target.appendChild(cloneNode(it)) }
            }
            is HtmlElement -> HtmlElement(
                tagName = source.tagName,
                namespaceUri = source.namespaceUri,
            ).also { target ->
                source.attributesWithNamespaceSnapshot().forEach { attribute ->
                    target.setAttributeNS(
                        namespaceUri = attribute.namespaceUri,
                        qualifiedName = attribute.qualifiedName,
                        localName = attribute.localName,
                        value = attribute.value,
                    )
                }
                val sourceContainer = childContainer(source)
                val targetContainer = childContainer(target)
                sourceContainer.children.forEach { targetContainer.appendChild(cloneNode(it)) }
            }
            is HtmlText -> HtmlText(source.textContent)
            is HtmlComment -> HtmlComment(source.data)
            is HtmlDoctype -> HtmlDoctype(
                source.name,
                source.publicIdentifier,
                source.systemIdentifier,
            )
        }

    private fun childContainer(node: HtmlNode): HtmlNode =
        if (node is HtmlElement && node.templateContent != null) {
            node.templateContent!!
        } else {
            node
        }
}
