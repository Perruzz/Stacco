package io.github.perruzz.stacco.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp

/** Every text on screen that is cut, broken in the middle of a word or out of a screen [width] wide. */
fun ComposeTestRule.cutTexts(where: String, width: Dp): List<String> {
    val problems = mutableListOf<String>()
    val screen = with(density) { width.toPx() }
    val nodes = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
    if (nodes.isEmpty()) problems += "$where: no text found"
    for (node in nodes) {
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        val layout = results.firstOrNull() ?: continue
        val value = layout.layoutInput.text.text
        if (value.isBlank()) continue
        // The paragraph is laid out at the width available, the text drawn as wide as its lines:
        // cut is a line wider than the text, or lines taller than it (hasVisualOverflow compares
        // the two widths, so it says "cut" for any line shorter than the room it has).
        val widest = (0 until layout.lineCount).maxOf { layout.getLineRight(it) - layout.getLineLeft(it) }
        val paragraph = layout.multiParagraph
        if (widest > layout.size.width + 1f || paragraph.didExceedMaxLines || paragraph.height > layout.size.height + 1f) {
            problems += "$where: «$value» is cut (drawn ${layout.size}, lines ${widest}x${paragraph.height})"
        }
        for (line in 0 until layout.lineCount) {
            if (layout.isLineEllipsized(line)) problems += "$where: «$value» ends with …"
            if (line < layout.lineCount - 1) {
                val end = layout.getLineEnd(line)
                val before = value.getOrNull(end - 1)
                val after = value.getOrNull(end)
                if (before != null && after != null && before.isLetter() && after.isLetter()) {
                    problems += "$where: «$value» broken inside a word, line ${line + 1}"
                }
            }
        }
        val bounds = node.boundsInRoot
        if (bounds.left < -1f || bounds.right > screen + 1f) problems += "$where: «$value» goes out of the screen ($bounds)"
    }
    return problems
}
