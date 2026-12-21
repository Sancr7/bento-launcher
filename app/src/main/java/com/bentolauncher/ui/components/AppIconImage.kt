package com.bentolauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppIconImage(
    packageName: String,
    label: String,
    loadIcon: (String) -> ImageBitmap?,
    themedIcons: Boolean,
    iconPackKey: String = "",
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val iconState = produceState<ImageBitmap?>(
        initialValue = null,
        key1 = packageName,
        key2 = iconPackKey
    ) {
        value = withContext(Dispatchers.IO) { loadIcon(packageName) }
    }

    val icon = iconState.value
    val monochromeFilter = if (themedIcons) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.08f) })
    } else {
        null
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(if (themedIcons) CircleShape else RoundedCornerShape(size * 0.28f))
            .background(
                if (themedIcons) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                colorFilter = monochromeFilter,
                modifier = Modifier.size(if (themedIcons) size * 0.72f else size)
            )
        } else {
            Text(
                text = label.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
