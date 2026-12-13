package com.example.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Enables mouse-wheel scrolling in desktop/emulator preview windows alongside normal touch-drag.
 */
fun Modifier.mouseWheelScroll(scrollState: ScrollState): Modifier =
  pointerInput(scrollState) {
    awaitPointerEventScope {
      while (true) {
        val event = awaitPointerEvent()
        if (event.type == PointerEventType.Scroll) {
          val deltaY = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
          if (deltaY != 0f) {
            scrollState.dispatchRawDelta(deltaY * 56f)
          }
        }
      }
    }
  }
