package cc.toolcrate.telos.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cc.toolcrate.telos.ui.theme.HeaderName
import cc.toolcrate.telos.ui.theme.Meta
import cc.toolcrate.telos.ui.theme.TelosTypography
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The top of the first page and the opening cover (docs/family-look.md, "The header and the opening").
 * There is no cloth or cover colour any more: the header is the mark and name in ink, and the cover is
 * true black with the mark and name in white.
 */

/** Who the app is. [markSpan] is how much of the 108-unit launcher drawing the mark itself fills. */
class Identity(
    val name: String,
    val tagline: String,
    @DrawableRes val mark: Int,
    val markSpan: Float,
)

/** The app's mark, [size] across, in [color]. */
@Composable
fun Mark(identity: Identity, size: Dp, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Image(
            painterResource(identity.mark),
            contentDescription = null,
            colorFilter = ColorFilter.tint(color),
            modifier = Modifier.requiredSize(size * (108f / identity.markSpan)),
        )
    }
}

/**
 * The header row of the first page: the mark at 18 dp in ink and the name in Geist 600 15 sp, with a
 * mono [meta] (a state) and the page's [actions] on the right.
 */
@Composable
fun AppHeader(
    identity: Identity,
    modifier: Modifier = Modifier,
    meta: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val nameWidth = with(density) { measurer.measure(identity.name, HeaderName).size.width.toDp() }
    val metaWidth = with(density) { meta?.let { measurer.measure(it, Meta).size.width.toDp() } ?: 0.dp }
    Column(modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp)) {
        // At large text sizes, give metadata its own line instead of splitting the brand.
        // Reserve room for two standard header actions, the mark, and spacing.
        val available = LocalConfiguration.current.screenWidthDp.dp - 28.dp
        val stacked = meta != null && (density.fontScale > 1.3f || nameWidth + metaWidth + 18.dp + 10.dp + 112.dp > available)
        Column {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = identity.name },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Mark(identity, 18.dp, ink)
                    Spacer(Modifier.width(10.dp))
                    Text(identity.name, style = HeaderName, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!stacked && meta != null) {
                    Text(meta, style = Meta, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 4.dp))
                }
                CompositionLocalProvider(LocalContentColor provides ink) { actions() }
            }
            if (stacked && meta != null) {
                Text(meta, style = Meta, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
            }
        }
    }
}

private val CoverInk = Color(0xFFFFFFFF)
private val CoverMuted = Color(0xFF8A8A8A)

/** The opening cover, filling the screen: true black, the mark and name in white, the tagline, "ToolCrate". */
@Composable
fun CoverPage(identity: Identity, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(Color.Black)) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 32.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(16.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Mark(identity, 72.dp, CoverInk)
                Spacer(Modifier.height(24.dp))
                Text(identity.name, style = TelosTypography.displaySmall, color = CoverInk)
                Spacer(Modifier.height(12.dp))
                Text(
                    identity.tagline,
                    textAlign = TextAlign.Center,
                    style = TelosTypography.bodyLarge,
                    color = CoverMuted,
                )
            }
            Text("ToolCrate", style = Meta, color = CoverMuted)
        }
    }
}

/**
 * Shows [CoverPage] over [content] for a moment when the app is opened from the launcher, if [wanted]
 * (the "Cover on opening" setting; null while it is still being read, when only the page colour shows).
 * A tap lifts it at once. It never comes back on rotation or on returning to the app.
 */
@Composable
fun CoverGate(identity: Identity, launched: Boolean, wanted: Boolean?, page: Color, content: @Composable () -> Unit) {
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
                    val lift: () -> Unit = { scope.launch { if (!reduce) fade.animateTo(0f, tween(150)); done = true } }
                    LaunchedEffect(Unit) {
                        delay(COVER_MILLIS)
                        if (!reduce) fade.animateTo(0f, tween(200))
                        done = true
                    }
                    CoverPage(
                        identity,
                        Modifier
                            .alpha(fade.value)
                            .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Open") { lift() }
                            .semantics { contentDescription = "${identity.name}. ${identity.tagline}"; onClick("Open") { lift(); true } },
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

/** Telos: its mark, in ink. */
val TelosIdentity = Identity(
    name = "Telos",
    tagline = "The to-do list that remembers why.",
    mark = cc.toolcrate.telos.R.drawable.ic_launcher_foreground,
    markSpan = 48f,
)
