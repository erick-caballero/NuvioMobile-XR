package com.nuvio.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.xr.LocalXrSpaceController
import com.nuvio.app.core.xr.PlatformOrbiter
import com.nuvio.app.core.xr.XrGlass
import com.nuvio.app.core.xr.XrGlassPanel
import com.nuvio.app.core.xr.XrOrbiterEdge
import com.nuvio.app.features.profiles.ActiveProfileMiniAvatar
import com.nuvio.app.features.profiles.AvatarRepository
import com.nuvio.app.features.profiles.ProfileRepository
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.action_back
import nuvio.composeapp.generated.resources.compose_nav_home
import nuvio.composeapp.generated.resources.compose_nav_library
import nuvio.composeapp.generated.resources.compose_nav_profile
import nuvio.composeapp.generated.resources.compose_nav_search
import nuvio.composeapp.generated.resources.sidebar_library
import nuvio.composeapp.generated.resources.sidebar_search
import nuvio.composeapp.generated.resources.xr_multitask
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The way around the app in Full Space. It stays below every screen except the player, which has its own.
 *
 * @param canGoBack false on the home screen. The button only fades then, so the others keep their place.
 */
@Composable
internal fun XrNavigationOrbiter(
    selectedTab: AppScreenTab,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onTabSelected: (AppScreenTab) -> Unit,
) {
    val spaceController = LocalXrSpaceController.current
    PlatformOrbiter(edge = XrOrbiterEdge.BottomCenter, cornerRadius = XrGlass.PanelRadius) {
        XrNavigationBar(
            selectedTab = selectedTab,
            canGoBack = canGoBack,
            onBack = onBack,
            onTabSelected = onTabSelected,
            onHomeSpace = spaceController?.let { controller -> { controller.requestHomeSpace() } },
        )
    }
}

@Composable
internal fun XrNavigationBar(
    selectedTab: AppScreenTab,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onTabSelected: (AppScreenTab) -> Unit,
    onHomeSpace: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    XrGlassPanel(modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(XrGlass.TargetGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarItem(
                label = stringResource(Res.string.action_back),
                icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.ArrowBack),
                enabled = canGoBack,
                onClick = onBack,
            )
            BarDivider()
            BarItem(
                label = stringResource(Res.string.compose_nav_home),
                icon = rememberVectorPainter(Icons.Filled.Home),
                selected = selectedTab == AppScreenTab.Home,
                onClick = { onTabSelected(AppScreenTab.Home) },
            )
            BarItem(
                label = stringResource(Res.string.compose_nav_search),
                icon = painterResource(Res.drawable.sidebar_search),
                selected = selectedTab == AppScreenTab.Search,
                onClick = { onTabSelected(AppScreenTab.Search) },
            )
            BarItem(
                label = stringResource(Res.string.compose_nav_library),
                icon = painterResource(Res.drawable.sidebar_library),
                selected = selectedTab == AppScreenTab.Library,
                onClick = { onTabSelected(AppScreenTab.Library) },
            )
            BarItem(
                label = stringResource(Res.string.compose_nav_profile),
                selected = selectedTab == AppScreenTab.Settings,
                onClick = { onTabSelected(AppScreenTab.Settings) },
            ) {
                BarAvatar(selected = selectedTab == AppScreenTab.Settings)
            }
            if (onHomeSpace != null) {
                BarDivider()
                BarItem(
                    label = stringResource(Res.string.xr_multitask),
                    icon = rememberVectorPainter(Icons.Rounded.CloseFullscreen),
                    onClick = onHomeSpace,
                )
            }
        }
    }
}

@Composable
private fun BarAvatar(selected: Boolean) {
    val profiles by ProfileRepository.state.collectAsStateWithLifecycle()
    val avatars by AvatarRepository.avatars.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { AvatarRepository.refreshAvatars() }
    ActiveProfileMiniAvatar(profile = profiles.activeProfile, avatars = avatars, selected = selected, size = 26)
}

@Composable
private fun BarDivider() {
    Box(Modifier.width(1.dp).height(32.dp).background(XrGlass.RimBottom))
}

@Composable
private fun BarItem(
    label: String,
    icon: Painter,
    onClick: () -> Unit,
    selected: Boolean = false,
    enabled: Boolean = true,
) = BarItem(label = label, onClick = onClick, selected = selected, enabled = enabled) {
    Icon(painter = icon, contentDescription = null, modifier = Modifier.size(26.dp))
}

@Composable
private fun BarItem(
    label: String,
    onClick: () -> Unit,
    selected: Boolean = false,
    enabled: Boolean = true,
    icon: @Composable () -> Unit,
) {
    val colors = MaterialTheme.nuvio.colors
    val content = if (selected) colors.onAccent else XrGlass.ContentColor
    Row(
        modifier = Modifier
            .heightIn(min = XrGlass.MinTarget)
            .widthIn(min = 72.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(XrGlass.MinTarget / 2))
            .then(if (selected) Modifier.background(colors.accent) else Modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = content),
                enabled = enabled,
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics { this.selected = selected }
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides content, content = icon)
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
