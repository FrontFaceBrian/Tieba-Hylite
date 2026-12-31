package com.huanchengfly.tieba.post.ui.common

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Phase 778: run [onPress] when a finger lands on this
 * element, without consuming anything -- click, long
 * click, Tilt press feedback and the navTransitionSource
 * capture all keep working exactly as before. The
 * expansion animation (~300ms) used to be pure waiting;
 * prefetching on press lets the destination page join
 * the already-running request (phases 776/778 merging).
 *
 * Initial pass + no consumption, same observation style
 * as the nav source binding. A scroll that starts on a
 * card also fires this once; the repositories deduplicate
 * by key and the result goes stale in 30-60s, so a
 * mis-touch costs at most one bounded request.
 */
fun Modifier.onPressPrefetch(onPress: () -> Unit): Modifier =
    composed {
        val currentOnPress = rememberUpdatedState(onPress)
        pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press) {
                        currentOnPress.value()
                    }
                }
            }
        }
    }
