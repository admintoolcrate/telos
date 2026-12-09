package cc.toolcrate.telos.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The app's cover (docs/family-look.md, "The cover"): where the app is drawn in full colour. Its cloth
 * with a fine weave, the mark stamped in foil and the name in a pale ink: as a slim band at the top of
 * the first page ([CoverBand]) and, if chosen, filling the screen for a moment on opening ([CoverGate]).
 * This file is the same in Stagira, Lyceum, Telos, Kairos and Galene apart from its package and [TelosCover].
 */

/** What the cover shows. [markSpan] is how much of the 108-unit launcher drawing the mark itself fills. */
class CoverSpec(
    val cloth: Color,
    val foil: Color,
    val name: String,
    val line: String,
    val label: String,
    @DrawableRes val mark: Int,
    val markSpan: Float,
    val serif: FontFamily,
    val sans: FontFamily,
) {
    /** The cover's pale ink: white, warmed with a little foil. */
    val ink: Color = lerp(foil, Color(0xFFF4F1EC), 0.82f)
    val muted: Color = lerp(cloth, foil, 0.62f)
    val frame: Color = foil.copy(alpha = 0.38f)
}

/** The cloth with its weave: fine threads one way catching the light, the other way in shadow. */
fun Modifier.cloth(spec: CoverSpec): Modifier = drawWithCache {
    val step = 4.dp.toPx()
    val up = Path()
    val down = Path()
    var x = -size.height
    while (x < size.width) {
        up.moveTo(x, size.height); up.lineTo(x + size.height, 0f)
        down.moveTo(x, 0f); down.lineTo(x + size.height, size.height)
        x += step
    }
    val thread = Stroke(width = 1f)
    onDrawBehind {
        drawRect(spec.cloth)
        drawPath(up, Color.White.copy(alpha = 0.025f), style = thread)
        drawPath(down, Color.Black.copy(alpha = 0.09f), style = thread)
    }
}

/** The app's mark, stamped in foil, [size] across. */
@Composable
fun CoverMark(spec: CoverSpec, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Image(
            painterResource(spec.mark),
            contentDescription = null,
            colorFilter = ColorFilter.tint(spec.foil),
            modifier = Modifier.requiredSize(size * (108f / spec.markSpan)),
        )
    }
}

@Composable
private fun FoilRule(spec: CoverSpec, width: Dp = 28.dp) =
    Box(Modifier.width(width).height(1.5.dp).background(spec.foil))

/**
 * The top of the app's first page: a slim band of the cloth, edge to edge, with the mark and the name
 * in foil and pale ink, and room on the right for the page's actions (drawn in [CoverSpec.muted]).
 * With [underStatusBar] it reaches up behind the status bar, as the website's top bar does.
 */
@Composable
fun CoverBand(
    spec: CoverSpec,
    modifier: Modifier = Modifier,
    underStatusBar: Boolean = true,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    Box(modifier.fillMaxWidth().cloth(spec)) {
        Row(
            Modifier
                .then(if (underStatusBar) Modifier.statusBarsPadding() else Modifier)
                .fillMaxWidth()
                .height(64.dp)
                .padding(start = 24.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = spec.name },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverMark(spec, 24.dp)
                Spacer(Modifier.width(12.dp))
                Text(spec.name, style = TextStyle(fontFamily = spec.serif, fontSize = 26.sp, lineHeight = 28.sp, color = spec.ink))
            }
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides spec.muted) {
                actions()
            }
        }
    }
}

/** The whole cover, filling the screen: what the app opens on, for a moment, when that's switched on. */
@Composable
fun CoverPage(spec: CoverSpec, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().cloth(spec)) {
        Box(
            Modifier.fillMaxSize().systemBarsPadding().padding(14.dp)
                .border(1.dp, spec.frame, RoundedCornerShape(10.dp))
                .padding(horizontal = 24.dp, vertical = 36.dp),
        ) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(spec.label, style = TextStyle(fontFamily = spec.sans, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = spec.muted))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CoverMark(spec, 92.dp)
                    Spacer(Modifier.height(28.dp))
                    Text(spec.name, style = TextStyle(fontFamily = spec.serif, fontSize = 56.sp, lineHeight = 58.sp, color = spec.ink))
                    Spacer(Modifier.height(22.dp))
                    FoilRule(spec, 32.dp)
                    Spacer(Modifier.height(22.dp))
                    Text(
                        spec.line,
                        textAlign = TextAlign.Center,
                        style = TextStyle(fontFamily = spec.serif, fontStyle = FontStyle.Italic, fontSize = 21.sp, lineHeight = 28.sp, color = spec.muted),
                    )
                }
                Text("ToolCrate", style = TextStyle(fontFamily = spec.sans, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = spec.foil))
            }
        }
    }
}

/**
 * Shows [CoverPage] over [content] for a moment when the app is opened from the launcher, if [wanted]
 * (the "Cover on opening" setting; null while it is still being read, when only the page colour shows).
 * A tap lifts it at once. It never comes back on rotation or on returning to the app.
 */
@Composable
fun CoverGate(spec: CoverSpec, launched: Boolean, wanted: Boolean?, page: Color, content: @Composable () -> Unit) {
    var done by rememberSaveable { mutableStateOf(!launched) }
    Box(Modifier.fillMaxSize()) {
        content()
        if (!done) {
            when (wanted) {
                null -> Box(Modifier.fillMaxSize().background(page))
                false -> LaunchedEffect(Unit) { done = true }
                true -> {
                    val fade = remember { Animatable(1f) }
                    val scope = rememberCoroutineScope()
                    // With reduced motion the cover simply goes, without fading.
                    val reduce = cc.toolcrate.telos.ui.theme.LocalReduceMotion.current
                    val lift: () -> Unit = { scope.launch { if (!reduce) fade.animateTo(0f, tween(180)); done = true } }
                    LaunchedEffect(Unit) {
                        delay(COVER_MILLIS)
                        if (!reduce) fade.animateTo(0f, tween(450))
                        done = true
                    }
                    CoverPage(
                        spec,
                        Modifier
                            .alpha(fade.value)
                            .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Open") { lift() }
                            .semantics { contentDescription = "${spec.name}. ${spec.line}"; onClick("Open") { lift(); true } },
                    )
                }
            }
        }
    }
}

/** How long the cover stays before it lifts by itself. */
const val COVER_MILLIS = 1400L

/** True when this start came from the launcher (not a widget, shortcut, notification or rotation). */
fun isLauncherStart(intent: android.content.Intent?, savedInstanceState: android.os.Bundle?): Boolean =
    savedInstanceState == null && intent?.action == android.content.Intent.ACTION_MAIN &&
        intent.hasCategory(android.content.Intent.CATEGORY_LAUNCHER)


/** Telos's cover: moss cloth, lime foil. */
val TelosCover = CoverSpec(
    cloth = Color(0xFF1D2414),
    foil = Color(0xFFC9D88A),
    name = "Telos",
    line = "Tasks with a reason.",
    label = "Tasks and goals",
    mark = cc.toolcrate.telos.R.drawable.ic_launcher_foreground,
    markSpan = 48f,
    serif = cc.toolcrate.telos.ui.theme.Garamond,
    sans = cc.toolcrate.telos.ui.theme.Inter,
)
