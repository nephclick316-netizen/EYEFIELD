package com.nephclick.eyefield.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

/**
 * Modern avatar component that displays:
 * 1. A built-in illustrated preset avatar when avatarUrl starts with "preset://" OR when no photo is set.
 * 2. The user's uploaded remote profile photo when a valid http(s) URL is present.
 */
@Composable
fun UserAvatar(
    avatarUrl: String?,
    name: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    shape: Shape = CircleShape,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null
) {
    val isRemotePhoto = remember(avatarUrl) {
        !avatarUrl.isNullOrBlank() &&
            !avatarUrl.startsWith("preset://") &&
            !avatarUrl.contains("dicebear.com")
    }
    val preset = remember(avatarUrl, name) {
        if (!isRemotePhoto) resolveAvatarPreset(avatarUrl, name) else null
    }

    val boxModifier = modifier
        .size(size)
        .then(if (border != null) Modifier.border(border, shape) else Modifier)
        .clip(shape)
        .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)

    if (isRemotePhoto) {
        Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = name ?: "User Avatar",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    } else {
        Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
            PresetAvatarGraphic(
                preset = preset ?: BuiltInAvatarPresets.first(),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
