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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

private val MonochromeColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToSaturation(0.08f) }
)

@Composable
fun AppIconImage(
    packageName: String,
    label: String,
    loadIcon: (String) -> ImageBitmap?,
    themedIcons: Boolean,
    iconPackKey: String = "",
    getCachedIcon: ((String) -> ImageBitmap?)? = null,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    // Immediate synchronous memory cache hit avoids placeholder flicker & extra recompositions during scroll
    val cachedInitial = remember(packageName, iconPackKey) {
        getCachedIcon?.invoke(packageName)
    }
    var icon by remember(packageName, iconPackKey) {
        mutableStateOf(cachedInitial)
    }

    if (icon == null) {
        LaunchedEffect(packageName, iconPackKey) {
            val loaded = withContext(Dispatchers.IO) { loadIcon(packageName) }
            if (loaded != null) {
                icon = loaded
            }
        }
    }

    val shape = remember(themedIcons, size) {
        if (themedIcons) CircleShape else RoundedCornerShape(size * 0.28f)
    }

    val currentIcon = icon
    if (currentIcon != null && !themedIcons) {
        Image(
            bitmap = currentIcon,
            contentDescription = label,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape)
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(
                    if (themedIcons) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (currentIcon != null) {
                Image(
                    bitmap = currentIcon,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    colorFilter = MonochromeColorFilter,
                    modifier = Modifier.size(size * 0.72f)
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
}
