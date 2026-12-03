package me.weishu.kernelsu.ui.component.bottombar

import android.app.AlarmManager
import android.content.Context
import android.os.BatteryManager
import android.os.Build
import android.text.format.DateFormat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import me.weishu.kernelsu.ui.component.passthrough.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import me.weishu.kernelsu.ui.component.passthrough.MaterialIcon as Icon
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.LocalContentColor
import me.weishu.kernelsu.ui.component.passthrough.MaterialText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import me.weishu.kernelsu.ui.component.rain.rainNavigationIndicator
import me.weishu.kernelsu.ui.component.rain.RainChromeArea
import me.weishu.kernelsu.ui.component.rain.rainChromeDecoration
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.LocalMainPagerState
import me.weishu.kernelsu.ui.theme.isInDarkTheme
import me.weishu.kernelsu.ui.component.rememberSystemAnimationsEnabled
import me.weishu.kernelsu.ui.component.rememberCustomImageBitmap
import me.weishu.kernelsu.ui.component.rebootlistpopup.SidebarRebootPopup
import me.weishu.kernelsu.ui.navigation3.LocalNavigator
import me.weishu.kernelsu.ui.navigation3.Route
import me.weishu.kernelsu.ui.util.LocalCustomNavigationIcons
import me.weishu.kernelsu.ui.util.SIDEBAR_NAV_HOME
import me.weishu.kernelsu.ui.util.SIDEBAR_NAV_KPM
import me.weishu.kernelsu.ui.util.SIDEBAR_NAV_MODULE
import me.weishu.kernelsu.ui.util.SIDEBAR_NAV_SETTINGS
import me.weishu.kernelsu.ui.util.SIDEBAR_NAV_SUPERUSER
import me.weishu.kernelsu.ui.util.SidebarClockStyle
import me.weishu.kernelsu.ui.util.SidebarImageShape
import me.weishu.kernelsu.ui.util.SidebarNavigationPosition
import me.weishu.kernelsu.ui.util.SidebarSide
import me.weishu.kernelsu.ui.util.SidebarMaterial
import me.weishu.kernelsu.ui.util.SidebarWidgetConfig
import me.weishu.kernelsu.ui.util.SidebarWidgetType
import me.weishu.kernelsu.ui.util.normalizeSidebarNavigationOrder
import me.weishu.kernelsu.ui.util.rememberSidebarWidgetConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class SidebarAppearance(
    val colors: SidebarColors = sidebarColors(dark = false),
    val animations: Boolean = false,
    val material: SidebarMaterial = SidebarMaterial.Flat,
)

private val LocalSidebarAppearance = staticCompositionLocalOf { SidebarAppearance() }
private val LocalSidebarCompactNavigation = staticCompositionLocalOf { false }

@Composable
fun SidebarWidgetRail(
    navigationBadge: NavigationBadgeState,
    destinations: List<MainDestination>,
    modifier: Modifier = Modifier,
    selectedDestination: MainDestination? = null,
    onDestinationSelected: ((MainDestination) -> Unit)? = null,
) {
    val configuration = LocalConfiguration.current
    val tablet = configuration.smallestScreenWidthDp >= 600
    val dark = isInDarkTheme()
    val rain = me.weishu.kernelsu.ui.component.rain.LocalRainSettings.current
    val mainPagerState = LocalMainPagerState.current
    val customIcons = LocalCustomNavigationIcons.current
    val config = rememberSidebarWidgetConfig()
    val navigator = LocalNavigator.current
    val moduleInstallAction = mainPagerState.moduleInstallAction
    val activeDestination = selectedDestination ?: mainPagerState.destinationForPage()
    val isModulePage = shouldShowSidebarModuleInstall(
        activeDestination, navigator.backStack.lastOrNull() as? Route,
    )
    val showModuleInstall = moduleInstallAction != null && mainPagerState.fullFeatured &&
        !mainPagerState.stealthModeEnabled && isModulePage
    val orderedDestinations = remember(config.navigationOrder, destinations) {
        orderSidebarDestinations(config.navigationOrder, destinations)
    }
    SidebarRailLayout(
        config = config,
        navigationCount = orderedDestinations.size,
        tablet = tablet,
        modifier = modifier,
        onAvatarClick = { navigator.push(Route.SidebarWidgetSettings) },
        footer = {
            if (isModulePage) {
                if (showModuleInstall) {
                    IconButton(
                        onClick = { mainPagerState.moduleInstallAction?.invoke() },
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.module_install),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            } else {
                SidebarRebootPopup()
            }
        },
        windowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(
            (if (config.side == SidebarSide.Left) WindowInsetsSides.Left else WindowInsetsSides.Right) +
                WindowInsetsSides.Vertical
        ),
    ) {
        orderedDestinations.forEach { destination ->
            val selected = activeDestination == destination
            val label = customIcons.labelFor(destination, stringResource(destination.label))
            val badge = badgeFor(destination, navigationBadge)
            val contentColor = LocalContentColor.current
            SidebarRailItem(
                selected = selected,
                label = label,
                iconOnly = config.iconOnlyNavigation,
                badgeCount = badge?.count,
                onClick = {
                    if (onDestinationSelected == null) mainPagerState.animateTo(destination)
                    else onDestinationSelected(destination)
                },
            ) {
                BadgedBox(badge = {
                    if (badge != null) {
                        Badge(
                            containerColor = contentColor,
                            contentColor = if (rain.active) me.weishu.kernelsu.ui.component.rain.rainPalette(rain, dark).surfaceTop
                                else sidebarColors(config.palettes.palette(config.material, dark)).background,
                        ) {
                            Text(badge.count.toString())
                        }
                    }
                }) {
                    NavigationDestinationIcon(
                        destination = destination,
                        state = customIcons.stateFor(destination),
                        contentDescription = null,
                        tint = contentColor,
                    )
                }
            }
        }
    }
}

internal fun shouldShowSidebarModuleInstall(destination: MainDestination, route: Route?): Boolean =
    destination == MainDestination.Module && when (route) {
        Route.Main, Route.Home, Route.SuperUser, Route.Module, Route.Settings -> true
        else -> false
    }

/** Shared by the live rail and its settings preview. */
@Composable
internal fun SidebarRailLayout(
    config: SidebarWidgetConfig,
    navigationCount: Int,
    modifier: Modifier = Modifier,
    tablet: Boolean = false,
    windowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    onAvatarClick: (() -> Unit)? = null,
    dark: Boolean = isInDarkTheme(),
    showWidgets: Boolean = true,
    footer: @Composable () -> Unit = {
        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = stringResource(R.string.reboot), modifier = Modifier.size(30.dp))
    },
    navigation: @Composable ColumnScope.() -> Unit,
) {
    val rain = me.weishu.kernelsu.ui.component.rain.LocalRainSettings.current
    val rainPalette = me.weishu.kernelsu.ui.component.rain.rainPalette(rain, dark)
    val colors = if (rain.active) SidebarColors(
        background = rainPalette.surfaceTop, backgroundEnd = rainPalette.surfaceBottom,
        selection = rainPalette.outline.copy(alpha = 0.15f), content = rainPalette.content,
        divider = rainPalette.outline.copy(alpha = 0.25f),
    ) else sidebarColors(config.palettes.palette(config.material, dark))
    val showDividers = if (rain.active) rain.sidebarDivider else config.showDividers
    val material = if (rain.active) SidebarMaterial.Flat else config.material
    val backdrop = LocalSidebarGlassBackdrop.current
    val mode = sidebarGlassMode(
        material, Build.VERSION.SDK_INT,
        LocalView.current.isHardwareAccelerated && !LocalInspectionMode.current, backdrop != null,
    )
    val contentColor = colors.content
    val animations = rememberSystemAnimationsEnabled() && !LocalInspectionMode.current
    val appearance = remember(colors, animations, material) {
        SidebarAppearance(colors, animations, material)
    }
    val railWidth = (if (tablet) 96.dp else 72.dp) * LocalDensity.current.fontScale.coerceIn(1f, 1.2f)
    CompositionLocalProvider(
        LocalContentColor provides contentColor,
        LocalSidebarAppearance provides appearance,
    ) {
        Column(
            modifier = modifier
                .clip(SidebarPaneShape)
                .sidebarMaterialSurface(
                    colors, material, mode, backdrop,
                    edgeOnRight = config.side == SidebarSide.Left,
                    opacity = if (rain.active) rain.backgroundSurfaceOpacity(rain.sidebarOpacity) else config.backgroundOpacity,
                    showDividers = showDividers,
                )
                .rainChromeDecoration(RainChromeArea.Sidebar, edgeOnRight = config.side == SidebarSide.Left)
                .windowInsetsPadding(windowInsets)
                .padding(vertical = 12.dp)
                .width(railWidth)
                .fillMaxHeight(),
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val minimumWidgetHeight = if (showWidgets) sidebarMinimumWidgetHeight(
                    config.widgetType, tablet, LocalDensity.current.fontScale,
                ) else 0.dp
                val compactNavigation = sidebarUseCompactNavigation(
                    maxHeight, minimumWidgetHeight, navigationCount, LocalDensity.current.fontScale,
                )
                val (contentHeight, widgetHeight) = sidebarRailSizing(
                    maxHeight, minimumWidgetHeight, navigationCount, config.navigationPosition,
                    fontScale = LocalDensity.current.fontScale,
                )
                if (compactNavigation) {
                    // On short windows, the optional header cannot precede the navigation.
                    CompositionLocalProvider(LocalSidebarCompactNavigation provides true) {
                        SidebarNavigationGroup(
                            colors = colors,
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).selectableGroup(),
                            content = navigation,
                        )
                    }
                } else {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Column(
                            modifier = Modifier.fillMaxWidth().height(contentHeight),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (showWidgets) Column(
                                Modifier.fillMaxWidth().height(widgetHeight).padding(top = 16.dp, bottom = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                SidebarAvatar(config, compact = !tablet, onClick = onAvatarClick)
                                Spacer(Modifier.height(12.dp))
                                SidebarHeaderWidget(config, modifier = Modifier.weight(1f).padding(horizontal = 6.dp), compact = !tablet)
                            }
                            if (showDividers) HorizontalDivider(thickness = 0.5.dp, color = contentColor.copy(alpha = 0.22f))
                            SidebarNavigationGroup(
                                colors = colors,
                                modifier = Modifier.weight(1f).fillMaxWidth().selectableGroup(),
                                arrangement = when (config.navigationPosition) {
                                    SidebarNavigationPosition.Top -> Arrangement.Top
                                    SidebarNavigationPosition.Center -> Arrangement.SpaceEvenly
                                    SidebarNavigationPosition.Bottom -> Arrangement.Bottom
                                },
                                content = navigation,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            if (showDividers) HorizontalDivider(thickness = 0.5.dp, color = contentColor.copy(alpha = 0.22f))
            Box(
                modifier = Modifier.fillMaxWidth().height(76.dp),
                contentAlignment = Alignment.Center,
            ) { footer() }
        }
    }
}

@Composable
internal fun SidebarRailItem(
    selected: Boolean,
    label: String,
    iconOnly: Boolean = false,
    badgeCount: Int? = null,
    onClick: (() -> Unit)? = null,
    role: Role = Role.Tab,
    content: @Composable () -> Unit,
) {
    val appearance = LocalSidebarAppearance.current
    val compactNavigation = LocalSidebarCompactNavigation.current
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(selected, compactNavigation) {
        if (selected && compactNavigation) bringIntoViewRequester.bringIntoView()
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val sharedSelection = LocalSidebarSelection.current != null
    val motion = me.weishu.kernelsu.ui.component.motion.LocalMotionSettings.current
    val selection by animateFloatAsState(
        targetValue = when {
            pressed -> 1f
            selected && !sharedSelection -> 0.85f
            focused -> 0.7f
            hovered -> 0.45f
            else -> 0f
        },
        animationSpec = tween(motion.duration(if (appearance.animations) 180 else 0), easing = FastOutSlowInEasing),
        label = "sidebarSelection",
    )
    Box(
        modifier = Modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .fillMaxWidth()
            .height(sidebarNavigationItemHeight(LocalDensity.current.fontScale) - 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = if (badgeCount != null) "$label, $badgeCount" else label
            }
            .then(
                when {
                    onClick == null -> Modifier
                    role == Role.Button -> Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                    else -> Modifier.selectable(
                        selected = selected,
                        interactionSource = interaction,
                        indication = null,
                        role = role,
                        onClick = onClick,
                    )
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp).clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Box(Modifier.size(42.dp).sidebarSelectionTarget(selected), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .matchParentSize()
                        .clip(CircleShape)
                        .sidebarSelectionSurface(appearance.colors, appearance.material, selection)
                        .rainNavigationIndicator(CircleShape, paintBackground = false, interactionKey = label, selected = selected)
                        .then(
                            if (focused) Modifier.border(1.5.dp, appearance.colors.content, CircleShape)
                            else Modifier
                        ),
                )
                content()
            }
            if (!iconOnly) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
internal fun SidebarHeaderWidget(
    config: SidebarWidgetConfig,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val now by produceState(initialValue = System.currentTimeMillis(), config.widgetType, lifecycleOwner) {
        if (config.widgetType == SidebarWidgetType.Clock || config.widgetType == SidebarWidgetType.Alarm) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    value = System.currentTimeMillis()
                    delay(60_000L - value % 60_000L)
                }
            }
        }
    }
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (config.widgetType) {
            SidebarWidgetType.Clock -> SidebarClockWidget(config, now, compact)
            SidebarWidgetType.Weather -> SidebarWeatherWidget(config, compact)
            SidebarWidgetType.Alarm -> SidebarAlarmWidget(context, now, compact)
        }
    }
}

@Composable
private fun SidebarClockWidget(config: SidebarWidgetConfig, now: Long, compact: Boolean) {
    val context = LocalContext.current
    val locale = Locale.getDefault()
    val ink = LocalContentColor.current
    val colors = LocalSidebarAppearance.current.colors
    val fontScale = LocalDensity.current.fontScale
    val numberBrush = remember(config.clockStyle, colors) {
        Brush.linearGradient(sidebarClockGradientStops(config.clockStyle, colors))
    }
    val use24HourTime = DateFormat.is24HourFormat(context)
    val clockTime = remember(now / 1_000L, locale, use24HourTime) {
        sidebarTimeText(now, locale, use24HourTime)
    }
    val time = clockTime.time
    val date = remember(now / 60_000L, locale) {
        SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale).format(Date(now))
    }
    val shortDate = remember(now / 60_000L, locale) {
        SimpleDateFormat("M/d", locale).format(Date(now))
    }
    val weekday = remember(now / 60_000L, locale) {
        SimpleDateFormat("EEE", locale).format(Date(now))
    }
    val month = remember(now / 60_000L, locale) {
        SimpleDateFormat("MMM", locale).format(Date(now))
    }
    val day = remember(now / 60_000L, locale) {
        SimpleDateFormat("d", locale).format(Date(now))
    }
    val battery = remember(now / 60_000L, context) {
        context.getSystemService(BatteryManager::class.java)
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when (config.clockStyle) {
            SidebarClockStyle.Stacked -> {
                val parts = time.split(':', limit = 2)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(parts.firstOrNull().orEmpty(), fontSize = if (compact) 30.sp else 36.sp, lineHeight = if (compact) 34.sp else 40.sp, fontWeight = FontWeight.SemiBold)
                    Text(parts.getOrNull(1).orEmpty(), fontSize = if (compact) 30.sp else 36.sp, lineHeight = if (compact) 34.sp else 40.sp, fontWeight = FontWeight.SemiBold)
                    listOf(date, weekday).forEach { label ->
                        Text(
                            text = label,
                            fontSize = if (compact) 10.sp else 12.sp,
                            lineHeight = if (compact) 14.sp else 16.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            SidebarClockStyle.Compact -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = time,
                    fontSize = if (compact) 18.sp else 22.sp,
                    lineHeight = if (compact) 22.sp else 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(date, fontSize = if (compact) 11.sp else 13.sp, lineHeight = 16.sp)
                Text(weekday, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 16.sp)
            }

            SidebarClockStyle.DateFirst -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(weekday, fontSize = if (compact) 11.sp else 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(shortDate, fontSize = if (compact) 22.sp else 28.sp, lineHeight = if (compact) 26.sp else 32.sp, fontWeight = FontWeight.Bold)
                Text(time, fontSize = if (compact) 14.sp else 17.sp, lineHeight = if (compact) 18.sp else 21.sp)
            }

            SidebarClockStyle.Minimal -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    time,
                    fontSize = if (compact) 19.sp else 24.sp,
                    lineHeight = if (compact) 23.sp else 28.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                HorizontalDivider(
                    modifier = Modifier.width(if (compact) 34.dp else 44.dp).padding(vertical = 5.dp),
                    color = ink.copy(alpha = 0.45f),
                )
                Text(shortDate, fontSize = if (compact) 11.sp else 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
            }

            SidebarClockStyle.Calendar -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    modifier = Modifier.background(ink.copy(alpha = 0.09f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(month, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(day, fontSize = if (compact) 29.sp else 34.sp, lineHeight = if (compact) 32.sp else 38.sp, fontWeight = FontWeight.Bold)
                    Text(weekday, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(time, fontSize = if (compact) 14.sp else 17.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            SidebarClockStyle.Dial -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(if (compact) 60.dp else 72.dp)
                        .border(1.dp, ink.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(time, fontSize = if (compact) 14.sp else 17.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(shortDate, fontSize = if (compact) 10.sp else 11.sp, lineHeight = 13.sp, maxLines = 1)
                    }
                }
                Text(weekday, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            SidebarClockStyle.AuroraDigits -> {
                val parts = time.split(':', limit = 2)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    GradientClockDigits(parts.firstOrNull().orEmpty(), numberBrush, if (compact) 30 else 36, if (compact) 34 else 40)
                    Box(Modifier.width(if (compact) 28.dp else 36.dp).height(2.dp).background(numberBrush, RoundedCornerShape(2.dp)))
                    GradientClockDigits(parts.getOrNull(1).orEmpty(), numberBrush, if (compact) 30 else 36, if (compact) 34 else 40)
                    Text(shortDate, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
                    Text(weekday, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            SidebarClockStyle.SunsetDigits -> {
                val parts = time.split(':', limit = 2)
                Column(
                    modifier = Modifier.background(ink.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 3.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (fontScale <= 1.4f) {
                        GradientClockDigits(time, numberBrush, if (compact) 16 else 18, if (compact) 21 else 24)
                    } else {
                        GradientClockDigits(parts.firstOrNull().orEmpty(), numberBrush, if (compact) 22 else 26, if (compact) 26 else 30)
                        GradientClockDigits(parts.getOrNull(1).orEmpty(), numberBrush, if (compact) 22 else 26, if (compact) 26 else 30)
                    }
                    Text(weekday, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(shortDate, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 14.sp, maxLines = 1)
                }
            }

            SidebarClockStyle.DualTiles -> {
                val parts = time.split(':', limit = 2)
                val stacked = fontScale > 1.4f
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (stacked) {
                        GradientClockTile(parts.firstOrNull().orEmpty(), numberBrush, ink, compact, fontScale, true)
                        GradientClockTile(parts.getOrNull(1).orEmpty(), numberBrush, ink, compact, fontScale, true)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            GradientClockTile(parts.firstOrNull().orEmpty(), numberBrush, ink, compact, fontScale, false)
                            Text(":", fontSize = if (compact) 12.sp else 14.sp, fontWeight = FontWeight.Bold)
                            GradientClockTile(parts.getOrNull(1).orEmpty(), numberBrush, ink, compact, fontScale, false)
                        }
                    }
                    Text(shortDate, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
                    Text(weekday, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        clockTime.period?.let { period ->
            Text(period, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
        }
        if (config.clockWeatherEnabled) SidebarWeatherSummary(config, compact)
        if (battery != null) Text("$battery%", fontSize = if (compact) 11.sp else 12.sp, lineHeight = if (compact) 14.sp else 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun GradientClockDigits(value: String, brush: Brush, fontSize: Int, lineHeight: Int) {
    Text(
        text = value,
        style = TextStyle(
            brush = brush,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize.sp,
            lineHeight = lineHeight.sp,
            letterSpacing = (-0.5).sp,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun GradientClockTile(
    value: String,
    brush: Brush,
    ink: Color,
    compact: Boolean,
    fontScale: Float,
    stacked: Boolean,
) {
    val width = (if (stacked) { if (compact) 52.dp else 66.dp } else { if (compact) 27.dp else 34.dp }) * fontScale.coerceIn(1f, 1.2f)
    val height = (if (compact) 32.dp else 38.dp) * fontScale.coerceIn(1f, 1.6f)
    Box(
        modifier = Modifier.width(width).height(height).background(ink.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        GradientClockDigits(value, brush, if (compact) 18 else 21, if (compact) 23 else 26)
    }
}

internal fun sidebarClockGradientStops(style: SidebarClockStyle, colors: SidebarColors): List<Color> {
    val lightInk = colors.content.luminance() > 0.5f
    val desired = when (style) {
        SidebarClockStyle.AuroraDigits -> if (lightInk) listOf(Color(0xFF78D9FF), Color(0xFFD3A7FF))
            else listOf(Color(0xFF075D78), Color(0xFF643595))
        SidebarClockStyle.SunsetDigits -> if (lightInk) listOf(Color(0xFFFFA3C5), Color(0xFFFFD28D))
            else listOf(Color(0xFF91254D), Color(0xFF95420E))
        SidebarClockStyle.DualTiles -> if (lightInk) listOf(Color(0xFF78E7C5), Color(0xFF8CCFFF))
            else listOf(Color(0xFF11634E), Color(0xFF165A8D))
        else -> listOf(colors.content, colors.content)
    }
    return desired.map { stop ->
        if (sidebarContrast(stop, colors.background) >= 4.5f && sidebarContrast(stop, colors.backgroundEnd) >= 4.5f) stop
        else colors.content
    }
}

@Composable
private fun SidebarAlarmWidget(context: Context, now: Long, compact: Boolean) {
    val nextAlarm = remember(now / 60_000L) {
        context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime
    }
    val locale = Locale.getDefault()
    val use24HourTime = DateFormat.is24HourFormat(context)
    val alarmTime = remember(nextAlarm, locale, use24HourTime) {
        nextAlarm?.let { sidebarTimeText(it, locale, use24HourTime) }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(if (compact) 26.dp else 32.dp))
        Text(
            text = alarmTime?.time ?: "--:--",
            fontSize = if (compact) 19.sp else 24.sp,
            lineHeight = if (compact) 24.sp else 28.sp,
            fontWeight = FontWeight.SemiBold,
        )
        alarmTime?.period?.let { period ->
            Text(period, fontSize = if (compact) 10.sp else 12.sp, lineHeight = 14.sp)
        }
        Text(
            text = stringResource(
                if (nextAlarm == null) R.string.sidebar_widget_alarm_none
                else R.string.sidebar_widget_alarm_next
            ),
            fontSize = if (compact) 9.sp else 11.sp,
            lineHeight = if (compact) 12.sp else 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

internal data class SidebarTimeText(val time: String, val period: String?)

internal fun sidebarTimeText(
    timestamp: Long,
    locale: Locale,
    use24HourTime: Boolean,
    timeZone: TimeZone = TimeZone.getDefault(),
): SidebarTimeText {
    val date = Date(timestamp)
    fun format(pattern: String) = SimpleDateFormat(pattern, locale).apply { this.timeZone = timeZone }.format(date)
    return SidebarTimeText(
        time = format(if (use24HourTime) "HH:mm" else "h:mm"),
        period = if (use24HourTime) null else format("a"),
    )
}

@Composable
internal fun SidebarAvatar(
    config: SidebarWidgetConfig,
    compact: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val bitmap = rememberCustomImageBitmap(config.imageUriString, maxSide = 512)
    val size = if (compact) 60.dp else 76.dp
    val shape = remember(config.imageShape) { sidebarImageShape(config.imageShape) }
    val label = stringResource(R.string.sidebar_avatar_title)
    val contentColor = LocalContentColor.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(LocalSidebarAppearance.current.colors.selection)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap == null) {
            Icon(Icons.Rounded.Person, contentDescription = null, tint = contentColor, modifier = Modifier.size(size * 0.48f))
        } else {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

internal fun orderSidebarDestinations(
    requested: List<String>,
    destinations: List<MainDestination>,
): List<MainDestination> {
    val destinationsById = destinations.associateBy(::sidebarNavigationId)
    val orderedIds = normalizeSidebarNavigationOrder(requested, destinationsById.keys.toList())
    return orderedIds.mapNotNull(destinationsById::get)
}

internal fun sidebarNavigationId(destination: MainDestination): String = when (destination) {
    MainDestination.Home -> SIDEBAR_NAV_HOME
    MainDestination.Kpm -> SIDEBAR_NAV_KPM
    MainDestination.SuperUser -> SIDEBAR_NAV_SUPERUSER
    MainDestination.Module -> SIDEBAR_NAV_MODULE
    MainDestination.Settings -> SIDEBAR_NAV_SETTINGS
}

private fun sidebarImageShape(shape: SidebarImageShape): Shape = when (shape) {
    SidebarImageShape.Circle -> androidx.compose.foundation.shape.CircleShape
    SidebarImageShape.Square -> RectangleShape
    SidebarImageShape.Diamond -> PolygonShape(listOf(0.5f to 0f, 1f to 0.5f, 0.5f to 1f, 0f to 0.5f))
    SidebarImageShape.Triangle -> PolygonShape(listOf(0.5f to 0f, 1f to 1f, 0f to 1f))
}

private class PolygonShape(private val points: List<Pair<Float, Float>>) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        points.forEachIndexed { index, (x, y) ->
            val offset = Offset(size.width * x, size.height * y)
            if (index == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
        }
        path.close()
        return Outline.Generic(path)
    }
}
