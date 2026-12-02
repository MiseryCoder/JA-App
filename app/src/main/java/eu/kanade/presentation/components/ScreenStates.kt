package eu.kanade.presentation.components

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.navigator.LocalNavigator
import eu.kanade.tachiyomi.ui.setting.SettingsScreen
import eu.kanade.tachiyomi.util.system.activeNetworkState
import eu.kanade.tachiyomi.util.system.networkStateFlow
import kotlinx.coroutines.flow.map
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.CloudOff
import mihon.icons.materialsymbols.roundedfilled.Warning
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Whether the device can reach the internet right now, kept up to date as the connection changes.
 */
@Composable
fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    val flow = remember(context) { context.networkStateFlow().map { it.isOnline } }
    val initial = remember(context) { context.activeNetworkState().isOnline }
    val online by flow.collectAsStateWithLifecycle(initialValue = initial)
    return online
}

/**
 * The banners every main screen shares: offline, and Google Drive sync needing attention. Each says what still
 * works and, where there is one, what to do about it.
 *
 * @param offlineText what being offline means on this screen.
 */
@Composable
fun ScreenStatusBanners(
    offlineText: String,
    modifier: Modifier = Modifier,
) {
    val online = rememberIsOnline()
    val sync = rememberSyncStatus()
    val navigator = LocalNavigator.current
    Column(modifier = modifier.fillMaxWidth()) {
        AnimatedVisibility(visible = !online) {
            StatusBanner(
                icon = MaterialSymbols.Rounded.CloudOff,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                container = MaterialTheme.colorScheme.surfaceContainerHigh,
                text = offlineText,
            )
        }
        AnimatedVisibility(visible = online && sync.failed) {
            StatusBanner(
                icon = MaterialSymbols.RoundedFilled.Warning,
                iconTint = MaterialTheme.colorScheme.error,
                container = MaterialTheme.colorScheme.errorContainer,
                text = sync.text,
                actionLabel = stringResource(MR.strings.action_open),
                onAction = navigator?.let { nav ->
                    { nav.push(SettingsScreen(SettingsScreen.Destination.DataAndStorage)) }
                },
            )
        }
    }
}

@Composable
fun StatusBanner(
    icon: ImageVector,
    iconTint: Color,
    container: Color,
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(12.dp),
        color = container,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 52.dp)
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) { Text(text = actionLabel) }
            }
        }
    }
}

/**
 * A grey block standing in for content while it loads. It shimmers unless the system has animations turned off.
 */
@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    corner: Dp = 8.dp,
) {
    val context = LocalContext.current
    val animate = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    val brush = if (animate) {
        val transition = rememberInfiniteTransition(label = "skeleton")
        val shift by transition.animateFloat(
            initialValue = -1f,
            targetValue = 2f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 1200, easing = LinearEasing), RepeatMode.Restart),
            label = "skeletonShift",
        )
        Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(shift * 600f, 0f),
            end = Offset(shift * 600f + 600f, 0f),
        )
    } else {
        Brush.linearGradient(listOf(base, base))
    }
    Box(modifier = modifier.background(brush, RoundedCornerShape(corner)))
}

/**
 * Loading rows shaped like the real ones: a cover and two lines of text.
 */
@Composable
fun ListSkeleton(
    modifier: Modifier = Modifier,
    rows: Int = 6,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val description = stringResource(MR.strings.loading)
    Column(
        modifier = modifier
            .padding(contentPadding)
            .semantics { contentDescription = description },
    ) {
        repeat(rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SkeletonBox(modifier = Modifier.size(width = 48.dp, height = 72.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.8f).height(14.dp), corner = 4.dp)
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.45f).height(12.dp), corner = 4.dp)
                }
            }
        }
    }
}

/**
 * Loading covers in the library's grid shape.
 */
@Composable
fun GridSkeleton(
    modifier: Modifier = Modifier,
    columns: Int = 3,
    rows: Int = 3,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val description = stringResource(MR.strings.loading)
    Column(
        modifier = modifier
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(columns) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonBox(modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f))
                        SkeletonBox(modifier = Modifier.fillMaxWidth(0.9f).height(12.dp), corner = 4.dp)
                        SkeletonBox(modifier = Modifier.width(48.dp).height(12.dp), corner = 4.dp)
                    }
                }
            }
        }
    }
}
