package io.github.dejey1.openconstitution.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal enum class Symbol {
    Book, Search, Bookmark, Saved, Info, Appearance, Next, Back, Arrow, Close, Quote, Check, Share, Copy, More
}

/** Small, original line icons on a shared 24-unit grid. */
@Composable
internal fun Glyph(
    symbol: Symbol,
    description: String? = null,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp,
) {
    val semantics = if (description == null) Modifier else Modifier.semantics {
        contentDescription = description
    }
    Canvas(Modifier.size(size).then(semantics)) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            val stroke = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun line(x: Float, y: Float, x2: Float, y2: Float) =
                drawLine(color, Offset(x, y), Offset(x2, y2), stroke.width, StrokeCap.Round)
            fun path(block: Path.() -> Unit) = drawPath(Path().apply(block), color, style = stroke)
            when (symbol) {
                Symbol.More -> for (y in listOf(5f, 12f, 19f)) {
                    drawCircle(color, 1.9f, Offset(12f, y))
                }
                Symbol.Book -> path {
                    moveTo(12f, 6f)
                    quadraticTo(8f, 3f, 2f, 4.5f)
                    lineTo(2f, 19f)
                    quadraticTo(8f, 17.5f, 12f, 20.5f)
                    quadraticTo(16f, 17.5f, 22f, 19f)
                    lineTo(22f, 4.5f)
                    quadraticTo(16f, 3f, 12f, 6f)
                    lineTo(12f, 20f)
                }
                Symbol.Search -> {
                    drawCircle(color, 7.3f, Offset(10.4f, 10.4f), style = stroke)
                    line(16f, 16f, 21.3f, 21.3f)
                }
                Symbol.Bookmark, Symbol.Saved -> {
                    val shape = Path().apply {
                        moveTo(5.2f, 21f)
                        lineTo(5.2f, 4.5f)
                        quadraticTo(5.2f, 3f, 6.7f, 3f)
                        lineTo(17.3f, 3f)
                        quadraticTo(18.8f, 3f, 18.8f, 4.5f)
                        lineTo(18.8f, 21f)
                        lineTo(12f, 16.6f)
                        close()
                    }
                    if (symbol == Symbol.Saved) drawPath(shape, color)
                    drawPath(shape, color, style = stroke)
                }
                Symbol.Info -> {
                    drawCircle(color, 9.1f, style = stroke, center = Offset(12f, 12f))
                    drawCircle(color, 1.2f, Offset(12f, 7.8f))
                    line(12f, 11.3f, 12f, 16.5f)
                }
                Symbol.Appearance -> {
                    drawCircle(color, 8.8f, style = stroke, center = Offset(12f, 12f))
                    drawPath(Path().apply {
                        moveTo(12f, 3.2f)
                        cubicTo(0.3f, 3.2f, 0.3f, 20.8f, 12f, 20.8f)
                        close()
                    }, color)
                }
                Symbol.Next -> path { moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f) }
                Symbol.Back -> {
                    line(4f, 12f, 20f, 12f)
                    path { moveTo(11f, 5f); lineTo(4f, 12f); lineTo(11f, 19f) }
                }
                Symbol.Arrow -> {
                    line(4f, 12f, 20f, 12f)
                    path { moveTo(13f, 5f); lineTo(20f, 12f); lineTo(13f, 19f) }
                }
                Symbol.Close -> {
                    line(6f, 6f, 18f, 18f)
                    line(6f, 18f, 18f, 6f)
                }
                Symbol.Quote -> for (x in listOf(3f, 13f)) {
                    drawPath(Path().apply {
                        moveTo(x, 12f)
                        quadraticTo(x, 6f, x + 7f, 4.5f)
                        lineTo(x + 7f, 7f)
                        quadraticTo(x + 3f, 8f, x + 3f, 11f)
                        lineTo(x + 7f, 11f)
                        lineTo(x + 7f, 18f)
                        lineTo(x, 18f)
                        close()
                    }, color)
                }
                Symbol.Check -> path { moveTo(4f, 12f); lineTo(9f, 17f); lineTo(20f, 6f) }
                Symbol.Share -> {
                    for (p in listOf(Offset(5f, 12f), Offset(18f, 5f), Offset(18f, 19f))) {
                        drawCircle(color, 2.6f, p, style = stroke)
                    }
                    line(7.5f, 10.8f, 15.5f, 6.3f)
                    line(7.5f, 13.2f, 15.5f, 17.7f)
                }
                Symbol.Copy -> {
                    path { moveTo(8f, 8f); lineTo(20f, 8f); lineTo(20f, 21f); lineTo(8f, 21f); close() }
                    path { moveTo(4f, 16f); lineTo(4f, 3f); lineTo(15f, 3f) }
                }
            }
        }
    }
}
