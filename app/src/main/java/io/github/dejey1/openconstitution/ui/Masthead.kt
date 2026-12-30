package io.github.dejey1.openconstitution.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** An original pen-and-ink frontispiece that scales with the page and the paper color. */
@Composable
internal fun Capitol() {
    val ink = colors.primary
    val paper = colors.surface
    val sky = colors.secondaryContainer
    val brass = colors.secondary
    val wash = lerp(paper, ink, .21f)
    Canvas(Modifier.fillMaxWidth().aspectRatio(400f / 152f)) {
        scale(size.width / 400f, pivot = Offset.Zero) {
            fun line(x: Float, y: Float, end: Float, bottom: Float, w: Float = .9f) =
                drawLine(ink, Offset(x, y), Offset(end, bottom), w, StrokeCap.Round)
            fun rule(x: Float, y: Float, width: Float, w: Float = .9f) = line(x, y, x + width, y, w)
            fun block(x: Float, y: Float, width: Float, height: Float) {
                drawRect(paper, Offset(x, y), Size(width, height))
                drawRect(ink, Offset(x, y), Size(width, height), style = Stroke(.95f))
            }
            fun pediment(left: Float, right: Float, top: Float, base: Float) {
                val center = (left + right) / 2
                val roof = Path().apply {
                    moveTo(left, base)
                    lineTo(center, top)
                    lineTo(right, base)
                    close()
                }
                drawPath(roof, paper)
                drawPath(roof, ink, style = Stroke(1.35f))
                line(left + 12, base - 2, center, top + 3)
                line(right - 12, base - 2, center, top + 3)
            }
            fun columns(x: Float, y: Float, width: Float, height: Float, count: Int) {
                block(x, y, width, height)
                val step = width / count
                repeat(count) {
                    val cx = x + step * it
                    drawRect(wash, Offset(cx + 1.7f, y + 1), Size(step - 2, height - 2))
                    line(cx + 1, y + 1, cx + 1, y + height - 1, 1.25f)
                    line(cx + 3, y + 3, cx + 3, y + height - 2, .55f)
                    rule(cx, y + 1.8f, 3.5f)
                    rule(cx, y + height - 1.8f, 3.5f)
                }
                rule(x - 2, y - 2, width + 4, 1.4f)
                rule(x - 2, y + height + 2, width + 4, 1.35f)
            }

            drawCircle(sky, 65f, Offset(200f, 83f))
            for (i in -16..16) {
                val angle = PI * i / 32
                fun end(r: Float) = Offset(200f + sin(angle).toFloat() * r, 83f - cos(angle).toFloat() * r)
                drawLine(brass.copy(alpha = .42f), end(68f), end(if (i % 2 == 0) 78f else 72f), .7f)
            }
            for (i in 0..1) {
                val x = if (i == 0) 36f else 268f
                for (k in 0..2) {
                    val left = x + 7 * k + i * 14
                    drawLine(brass.copy(alpha = .45f), Offset(left, 68f + k * 4),
                        Offset(left + 50f - 13 * k, 68f + k * 4), .8f)
                }
            }
            // The lantern and ribbed dome.
            line(200f, 11f, 200f, 23f, 1.8f)
            drawCircle(ink, 1.6f, Offset(200f, 12f))
            pediment(194f, 206f, 18f, 22f)
            columns(195f, 24f, 10f, 9f, 3)
            val dome = Path().apply {
                moveTo(169f, 65f)
                cubicTo(170f, 48f, 186f, 36f, 200f, 36f)
                cubicTo(214f, 36f, 230f, 48f, 231f, 65f)
                close()
            }
            drawPath(dome, paper)
            drawPath(dome, ink, style = Stroke(1.6f))
            for (i in -4..4) {
                drawPath(Path().apply {
                    moveTo(200f + i * 1.3f, 37f)
                    quadraticTo(200f + i * 6.8f, 46f, 200f + i * 7f, 65f)
                }, ink, style = Stroke(if (i < 0) 1.45f else .8f))
            }
            rule(180f, 45f, 40f)
            rule(172f, 55f, 56f)
            columns(168f, 68f, 64f, 15f, 14)
            block(161f, 86f, 78f, 13f)
            rule(158f, 89f, 84f, 1.5f)

            // Wings, portico, steps and the tree line.
            block(70f, 104f, 260f, 31f)
            repeat(31) {
                val x = 78f + it * 8
                drawRect(ink, Offset(x, 110f), Size(2.6f, 6f))
                drawRect(wash, Offset(x, 124f), Size(3f, 6f))
            }
            rule(66f, 101f, 268f, 1.6f)
            rule(70f, 120f, 260f)
            for (x in listOf(59f, 277f)) {
                columns(x, 99f, 64f, 30f, 8)
                pediment(x - 5f, x + 69f, 86f, 96f)
                block(x - 3, 132f, 70f, 4f)
            }
            columns(153f, 101f, 94f, 29f, 10)
            pediment(143f, 257f, 82f, 98f)
            drawCircle(ink, 2.25f, Offset(200f, 92f))
            repeat(4) { rule(151f - it * 3, 133f + it * 2.8f, 98f + it * 6, 1.05f) }
            for (side in listOf(-1, 1)) {
                for (i in 0..6) {
                    val x = 200f + side * (137f + i * 6f)
                    val y = 130f - listOf(0, 9, 14, 11, 7, 4, 0)[i]
                    drawCircle(ink, 7f, Offset(x, y))
                    drawCircle(ink, 8f, Offset(x, 131f))
                    line(x, y, x, 139f, 1.5f)
                    drawLine(wash, Offset(x - 2, y - 4), Offset(x + 1, y), .65f)
                }
            }
            rule(26f, 137f, 120f, 1.4f)
            rule(254f, 137f, 120f, 1.4f)
            rule(15f, 141f, 370f, 1.1f)
            rule(46f, 145f, 76f, .55f)
            rule(278f, 145f, 76f, .55f)
        }
    }
}
