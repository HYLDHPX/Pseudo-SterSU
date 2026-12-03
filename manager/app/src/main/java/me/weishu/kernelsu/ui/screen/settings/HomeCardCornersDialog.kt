package me.weishu.kernelsu.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.StyledSwitch
import me.weishu.kernelsu.ui.component.bottombar.LocalSidebarGlassBackdrop
import me.weishu.kernelsu.ui.component.passthrough.MaterialText as Text
import me.weishu.kernelsu.ui.screen.home.SidebarHomeCardSurface
import me.weishu.kernelsu.ui.theme.isInDarkTheme
import me.weishu.kernelsu.ui.util.HomeCardCorners
import me.weishu.kernelsu.ui.util.MAX_HOME_CARD_CORNER_DP
import me.weishu.kernelsu.ui.util.SidebarHomeCardId
import me.weishu.kernelsu.ui.util.SidebarHomeLayout
import me.weishu.kernelsu.ui.util.adaptiveDialogContentMaxHeight
import me.weishu.kernelsu.ui.util.readSidebarWidgetConfig
import me.weishu.kernelsu.ui.util.rememberSidebarWidgetConfig
import me.weishu.kernelsu.ui.util.sidebarHomeCardIds
import me.weishu.kernelsu.ui.util.writeSidebarWidgetConfig
import kotlin.math.roundToInt

@Composable
internal fun HomeCardCornersDialog(
    onDismissRequest: () -> Unit,
    initialCard: SidebarHomeCardId? = null,
    initialDark: Boolean = isInDarkTheme(),
    initialLayout: SidebarHomeLayout? = null,
) {
    val context = LocalContext.current
    val config = rememberSidebarWidgetConfig()
    val ids = sidebarHomeCardIds(initialLayout ?: config.homeLayout)
    var selectedName by rememberSaveable { mutableStateOf(initialCard?.value ?: ids.first().value) }
    var editingDark by rememberSaveable { mutableStateOf(initialDark) }
    val selected = SidebarHomeCardId.entries.firstOrNull { it.value == selectedName } ?: ids.first()
    val selectableIds = if (selected in ids) ids else listOf(selected) + ids
    val style = config.homeCards.style(selected, editingDark)
    var draft by remember(selected, editingDark, style.corners) { mutableStateOf(style.corners) }

    fun save(corners: HomeCardCorners?) {
        draft = corners
        // Read at commit time so slider edits cannot overwrite a wallpaper import.
        val latest = readSidebarWidgetConfig(context)
        val previous = latest.homeCards.style(selected, editingDark)
        writeSidebarWidgetConfig(context, latest.copy(homeCards = latest.homeCards.withStyle(
            selected, editingDark, previous.copy(corners = corners),
        )))
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.home_card_corners_title)) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = adaptiveDialogContentMaxHeight())
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.home_card_corners_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                SidebarDesignChoice(
                    title = stringResource(R.string.sidebar_home_cards_edit_card),
                    options = selectableIds.map { stringResource(it.cardLabel()) },
                    selectedIndex = selectableIds.indexOf(selected),
                    onSelected = { selectedName = selectableIds[it].value },
                )
                SidebarDesignChoice(
                    title = stringResource(R.string.sidebar_palette_mode),
                    options = listOf(stringResource(R.string.sidebar_palette_light), stringResource(R.string.sidebar_palette_dark)),
                    selectedIndex = if (editingDark) 1 else 0,
                    onSelected = { editingDark = it == 1 },
                )
                CompositionLocalProvider(LocalSidebarGlassBackdrop provides null) {
                    MaterialTheme(colorScheme = if (editingDark) darkColorScheme() else lightColorScheme()) {
                        SidebarHomeCardSurface(
                            id = selected,
                            styleOverride = style.copy(corners = draft),
                            modifier = Modifier.fillMaxWidth(),
                        ) { ink, _ ->
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(selected.cardLabel()), color = ink, style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.home_card_corners_preview), color = ink,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                key(selected, editingDark) {
                    HomeCardCornerControls(draft, onChange = { draft = it }, onCommit = ::save)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { save(draft); onDismissRequest() }) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = { save(null) }) { Text(stringResource(R.string.home_card_corners_reset)) }
        },
    )
}

@Composable
private fun HomeCardCornerControls(
    corners: HomeCardCorners?,
    onChange: (HomeCardCorners?) -> Unit,
    onCommit: (HomeCardCorners?) -> Unit,
) {
    var linked by rememberSaveable { mutableStateOf(corners?.uniform != false) }
    CornerToggleRow(
        title = stringResource(R.string.home_card_corners_custom),
        checked = corners != null,
        onCheckedChange = { onCommit(if (it) HomeCardCorners() else null) },
    )
    if (corners == null) {
        Text(stringResource(R.string.home_card_corners_default), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    CornerToggleRow(
        title = stringResource(R.string.home_card_corners_link),
        checked = linked,
        onCheckedChange = {
            linked = it
            if (it) onCommit(corners.withAll(corners.topLeft))
        },
    )
    if (linked) {
        CornerRadiusSlider(stringResource(R.string.home_card_corners_all), corners.topLeft,
            onChange = { onChange(corners.withAll(it)) }, onCommit = { onCommit(corners.withAll(it)) })
    } else {
        CornerRadiusSlider(stringResource(R.string.home_card_corners_top_left), corners.topLeft,
            onChange = { onChange(corners.copy(topLeft = it)) }, onCommit = { onCommit(corners.copy(topLeft = it)) })
        CornerRadiusSlider(stringResource(R.string.home_card_corners_top_right), corners.topRight,
            onChange = { onChange(corners.copy(topRight = it)) }, onCommit = { onCommit(corners.copy(topRight = it)) })
        CornerRadiusSlider(stringResource(R.string.home_card_corners_bottom_left), corners.bottomLeft,
            onChange = { onChange(corners.copy(bottomLeft = it)) }, onCommit = { onCommit(corners.copy(bottomLeft = it)) })
        CornerRadiusSlider(stringResource(R.string.home_card_corners_bottom_right), corners.bottomRight,
            onChange = { onChange(corners.copy(bottomRight = it)) }, onCommit = { onCommit(corners.copy(bottomRight = it)) })
    }
}

@Composable
private fun CornerToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        StyledSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun CornerRadiusSlider(label: String, value: Int, onChange: (Int) -> Unit, onCommit: (Int) -> Unit) {
    var pending by remember(value) { mutableIntStateOf(value) }
    val state = remember { SliderState(value.toFloat(), steps = MAX_HOME_CARD_CORNER_DP - 1,
        trackRange = 0f..MAX_HOME_CARD_CORNER_DP.toFloat()) }
    state.value = value.toFloat()
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.home_card_corners_value, value), style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            state = state,
            onValueChange = { pending = it.roundToInt(); onChange(pending) },
            onValueChangeFinished = { onCommit(pending) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = label },
        )
    }
}
