package fyi.punkdev.jfc

import android.app.assist.AssistStructure
import android.app.assist.AssistStructure.ViewNode
import android.view.View

private class NodePart(private val node: ViewNode) : ScreenPart {
    override val isVisible get() = node.visibility == View.VISIBLE
    override val text: CharSequence? get() = node.text
    override val parts get() = List(node.childCount) { index -> NodePart(node.getChildAt(index)) }
}

/** The windows of the app being viewed, for [ScreenTexts] to read. */
fun AssistStructure.windowParts(): List<ScreenPart> =
    List(windowNodeCount) { index -> NodePart(getWindowNodeAt(index).rootViewNode) }
