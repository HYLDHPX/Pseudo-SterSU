package me.weishu.kernelsu.ui.screen.flash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pending
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.motion.MotionContent
import me.weishu.kernelsu.ui.component.passthrough.MaterialText as Text

/** Only daemon-confirmed completion advances this indicator. Logs stay outside the animation. */
@Composable
internal fun FlashProgressHeader(status: FlashingStatus) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MotionContent(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) { value ->
            val failed = value == FlashingStatus.FAILED
            val color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(when (value) {
                    FlashingStatus.FLASHING -> Icons.Rounded.Pending
                    FlashingStatus.SUCCESS -> Icons.Rounded.CheckCircle
                    FlashingStatus.FAILED -> Icons.Rounded.ErrorOutline
                }, null, Modifier.size(22.dp), tint = color)
                Text(stringResource(when (value) {
                    FlashingStatus.FLASHING -> R.string.flashing
                    FlashingStatus.SUCCESS -> R.string.flash_success
                    FlashingStatus.FAILED -> R.string.flash_failed
                }), style = MaterialTheme.typography.labelLarge, color = color)
            }
        }
        if (status == FlashingStatus.FLASHING) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}
