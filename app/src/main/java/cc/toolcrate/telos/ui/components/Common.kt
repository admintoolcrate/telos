package cc.toolcrate.telos.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cc.toolcrate.telos.ui.theme.LocalPaper
import cc.toolcrate.telos.ui.theme.LocalReduceMotion
import cc.toolcrate.telos.ui.theme.ScreenTitle
import cc.toolcrate.telos.ui.theme.capped
import kotlin.math.roundToInt

/** A screen's title, marked as a heading. No rule under it: its size and weight carry it. */
@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)) {
        Text(text, style = ScreenTitle.capped(), color = LocalPaper.current.ink, modifier = Modifier.semantics { heading() })
        subtitle?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = LocalPaper.current.muted)
        }
    }
}

/** A group heading inside a list ("Earlier", "Today", a section name), in ink, with no rule above it. */
@Composable
fun GroupHeader(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            color = LocalPaper.current.ink,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke()
    }
}

/**
 * Progress as tally ticks (docs/family-look.md, "Tally ticks"): [count] segments, 3 dp apart, 10 dp
 * tall, 1 dp corners; filled ones in the accent, the rest `off`. New ticks fill once, left to right.
 */
@Composable
fun TickBar(fraction: Float, modifier: Modifier = Modifier, count: Int = 25) {
    val target = (fraction.coerceIn(0f, 1f) * count).roundToInt()
    val reduce = LocalReduceMotion.current
    val filled by animateFloatAsState(
        target.toFloat(),
        animationSpec = if (reduce) snap() else tween(300, easing = FastOutSlowInEasing),
        label = "ticks",
    )
    val on = LocalPaper.current.accent
    val off = LocalPaper.current.off
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        val gap = 3.dp.toPx()
        val w = (size.width - gap * (count - 1)) / count
        val r = CornerRadius(1.dp.toPx())
        for (i in 0 until count) {
            drawRoundRect(
                if (i < filled.roundToInt()) on else off,
                topLeft = Offset(i * (w + gap), 0f),
                size = Size(w, size.height),
                cornerRadius = r,
            )
        }
    }
}

/** A passage (a quotation, a goal's reason) with a 2 dp accent line down its left side, 14 dp from the text. */
@Composable
fun PassageLine(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Row(modifier.height(IntrinsicSize.Min)) {
        Box(Modifier.width(2.dp).fillMaxHeight().background(LocalPaper.current.accent))
        Spacer(Modifier.width(14.dp))
        content()
    }
}

/** A quiet empty state: one muted line, no illustrations, no pressure. */
@Composable
fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = LocalPaper.current.muted, textAlign = TextAlign.Center,
        )
    }
}
