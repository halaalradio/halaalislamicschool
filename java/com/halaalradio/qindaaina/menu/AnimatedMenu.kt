package com.halaalradio.app.qindaaina.menu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun <T> AnimatedMenu(
    open: Boolean,
    items: List<T>,
    openDuration: Int = 300,
    itemsDuration: Int = 150,
    itemsAnimDelay: Long = (openDuration - 100).coerceAtLeast(0).toLong(),
    itemSize: Int = 30,
    parentSize: Int = itemSize + 20,
    menuEnterAnim: EnterTransition = scaleIn(tween(openDuration)),
    menuExitAnim: ExitTransition = scaleOut(tween(openDuration)),
    backgroundColor: Color = MaterialTheme.colors.onBackground.copy(alpha = 0.8f),
    direction: MenuDirection = MenuDirection.Horizontal,
    itemBuilder: @Composable (Int, T, Modifier) -> Unit
) {
    if (items.isEmpty()) return

    val totalSpan = (items.size * (itemSize + 16)).dp
    val parentModifier = Modifier
        .clip(CircleShape)
        .background(backgroundColor)
        .size(
            height = if (direction == MenuDirection.Horizontal) parentSize.dp else totalSpan,
            width = if (direction == MenuDirection.Horizontal) totalSpan else parentSize.dp
        )

    AnimatedVisibility(visible = open, enter = menuEnterAnim, exit = menuExitAnim) {
        if (direction == MenuDirection.Horizontal) {
            Row(
                modifier = parentModifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                items.forEachIndexed { index, item ->
                    AnimatedMenuItem(
                        index = index,
                        totalCount = items.size,
                        item = item,
                        open = open,
                        itemsDuration = itemsDuration,
                        itemsAnimDelay = itemsAnimDelay,
                        itemSize = itemSize,
                        itemBuilder = itemBuilder
                    )
                    if (index < items.lastIndex) {
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                }
            }
        } else {
            Column(
                modifier = parentModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                items.forEachIndexed { index, item ->
                    AnimatedMenuItem(
                        index = index,
                        totalCount = items.size,
                        item = item,
                        open = open,
                        itemsDuration = itemsDuration,
                        itemsAnimDelay = itemsAnimDelay,
                        itemSize = itemSize,
                        itemBuilder = itemBuilder
                    )
                    if (index < items.lastIndex) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> AnimatedMenuItem(
    index: Int,
    totalCount: Int,
    item: T,
    open: Boolean,
    itemsDuration: Int,
    itemsAnimDelay: Long,
    itemSize: Int,
    itemBuilder: @Composable (Int, T, Modifier) -> Unit
) {
    var targetSize by remember { mutableStateOf(0.dp) }
    val animDuration = ((totalCount - index) * itemsDuration).coerceAtLeast(itemsDuration)
    val animatedSize by animateDpAsState(
        targetValue = targetSize,
        animationSpec = tween(durationMillis = animDuration),
        label = "menuItemSize"
    )

    LaunchedEffect(open) {
        if (open) {
            delay(itemsAnimDelay)
            targetSize = itemSize.dp
        } else {
            targetSize = 0.dp
        }
    }

    itemBuilder(index, item, Modifier.size(animatedSize))
}

enum class MenuDirection { Vertical, Horizontal }
