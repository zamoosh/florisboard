/*
 * Copyright (C) 2026 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.patrickgold.florisboard.ime.keyboard3.interaction

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs

/**
 * An ongoing cursor control gesture: the space bar finger moves the cursor, a second finger extends the selection.
 *
 * @property stepSize The distance in px a finger has to travel to move the cursor by one character / one line.
 */
class CursorDrag(
    val spacePointerId: PointerId,
    private var lastPosition: Offset,
    private val stepSize: Size,
) {
    private var selectPointerId: PointerId? = null
    private var hasSelected = false
    private var pending = Offset.Zero

    val isSelecting: Boolean
        get() = selectPointerId != null

    /** Returns true if the pointer was accepted as the selection finger. */
    fun startSelecting(id: PointerId, position: Offset): Boolean {
        if (selectPointerId != null) return false
        selectPointerId = id
        hasSelected = true
        lastPosition = position
        pending = Offset.Zero
        return true
    }

    fun stopSelecting(id: PointerId) {
        if (selectPointerId == id) selectPointerId = null
    }

    fun stopSelectingIfNotIn(ids: List<PointerId>) {
        if (selectPointerId !in ids) selectPointerId = null
    }

    /** Returns the number of characters (x) and lines (y) the cursor must move by. */
    fun move(id: PointerId, position: Offset): IntOffset {
        // Once text has been selected the space bar finger is inert, else its jitter would drop the selection.
        val activeId = selectPointerId ?: spacePointerId.takeIf { !hasSelected }
        if (id != activeId) return IntOffset.Zero
        val delta = position - lastPosition
        lastPosition = position
        // Only the dominant axis counts, so that a slightly slanted horizontal drag does not switch lines.
        pending += if (abs(delta.x) >= abs(delta.y)) Offset(delta.x, 0f) else Offset(0f, delta.y)
        val steps = IntOffset((pending.x / stepSize.width).toInt(), (pending.y / stepSize.height).toInt())
        pending -= Offset(steps.x * stepSize.width, steps.y * stepSize.height)
        return steps
    }
}
