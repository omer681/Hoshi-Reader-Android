package moe.antimony.hoshi.features.reader

import moe.antimony.hoshi.epub.HighlightColor

internal sealed interface ReaderSelectionCommand {
    val source: String

    data class SelectText(
        val x: Float,
        val y: Float,
        val maxLength: Int,
    ) : ReaderSelectionCommand {
        override val source: String =
            "(window.hoshiParagraph?.enabled ? window.hoshiParagraph : window.hoshiSelection).selectText($x, $y, $maxLength)"
    }

    /** Asks what [SelectText] would select, without selecting it. Paragraph mode gives taps another meaning. */
    data class PrepareText(
        val x: Float,
        val y: Float,
        val maxLength: Int,
        val token: Int,
    ) : ReaderSelectionCommand {
        override val source: String =
            "if(!window.hoshiParagraph?.enabled){window.hoshiSelection?.prepareText?.($x, $y, $maxLength, $token);}"
    }

    /** Selects the sentence ([level] 2) or the paragraph (3) around a point, as a native selection. */
    data class SelectAround(
        val x: Float,
        val y: Float,
        val level: Int,
    ) : ReaderSelectionCommand {
        override val source: String =
            "window.hoshiSelection.selectAround($x, $y, $level)"
    }

    data class HighlightSelection(
        val count: Int,
    ) : ReaderSelectionCommand {
        override val source: String =
            "window.hoshiSelection.highlightSelection($count)"
    }

    data class NativeMenuRect(val request: Int) : ReaderSelectionCommand {
        override val source = "window.hoshiSelection.nativeSelectionMenuRect($request)"
    }

    data class TakeMenuRecovery(val request: Int, val generation: Int) : ReaderSelectionCommand {
        override val source = "window.hoshiSelection.takeNativeMenuRecovery($request, $generation)"
    }

    data class CancelMenuRecovery(val request: Int, val documentToken: String) : ReaderSelectionCommand {
        override val source = "window.hoshiSelection.cancelNativeMenuRecoveryReplay($request, ${documentToken.javaScriptDoubleQuotedString()})"
    }

    data object NativeContext : ReaderSelectionCommand {
        override val source = "window.hoshiSelection.nativeSelectionContext()"
    }

    data object ClearSelection : ReaderSelectionCommand {
        override val source: String =
            "window.hoshiSelection.clearSelection()"
    }
}

internal sealed interface ReaderHighlightCommand {
    val source: String

    data object PrepareSelection : ReaderHighlightCommand {
        override val source: String =
            "window.hoshiHighlights.prepareHighlightSelection()"
    }

    data class Create(
        val color: HighlightColor,
        val id: String,
    ) : ReaderHighlightCommand {
        override val source: String =
            "window.hoshiHighlights.createHighlight('${color.rawValue}', '${id.javaScriptSingleQuotedString()}')"
    }

    data class Remove(
        val id: String,
    ) : ReaderHighlightCommand {
        override val source: String =
            "window.hoshiHighlights.removeHighlight(${id.javaScriptDoubleQuotedString()})"
    }
}

internal data class ReaderSelectionResult(
    val selectedNothing: Boolean,
    val isImageTap: Boolean = false,
    val isLinkTap: Boolean = false,
    val isTextTap: Boolean = false,
) {
    companion object {
        fun fromWebViewResult(result: String?): ReaderSelectionResult {
            val value = result?.trim()
            val token = value?.removeSurrounding("\"")
            return ReaderSelectionResult(
                selectedNothing = value == null || value == "null" || value == "undefined",
                isImageTap = token == "image",
                isLinkTap = token == "link",
                isTextTap = token == "text",
            )
        }
    }
}

private fun String.javaScriptSingleQuotedString(): String =
    replace("\\", "\\\\").replace("'", "\\'")

private fun String.javaScriptDoubleQuotedString(): String =
    buildString(length + 2) {
        append('"')
        this@javaScriptDoubleQuotedString.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
        append('"')
    }
