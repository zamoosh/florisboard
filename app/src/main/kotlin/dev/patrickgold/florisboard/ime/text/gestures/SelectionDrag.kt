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

package dev.patrickgold.florisboard.ime.text.gestures

import kotlin.math.abs

/**
 * Text selection with a second finger while the space bar is held. Converts the finger movement to a number of
 * characters and lines.
 *
 * @property stepX The distance in px to travel for one character.
 * @property stepY The distance in px to travel for one line.
 */
class SelectionDrag(private val stepX: Float, private val stepY: Float) {
    private var pointerId = -1
    private var lastX = 0f
    private var lastY = 0f
    private var pendingX = 0f
    private var pendingY = 0f

    /** Returns true if the finger now controls the selection, false if another finger already does. */
    fun start(id: Int, x: Float, y: Float): Boolean {
        if (pointerId != -1) return false
        pointerId = id
        lastX = x
        lastY = y
        pendingX = 0f
        pendingY = 0f
        return true
    }

    fun stop(id: Int) {
        if (pointerId == id) pointerId = -1
    }

    /** Returns the number of characters and lines to extend the selection by. */
    fun move(id: Int, x: Float, y: Float): Pair<Int, Int> {
        if (id != pointerId) return 0 to 0
        val dx = x - lastX
        val dy = y - lastY
        lastX = x
        lastY = y
        // Only the dominant axis counts, so that a slightly slanted horizontal drag does not switch lines.
        if (abs(dx) >= abs(dy)) pendingX += dx else pendingY += dy
        val chars = (pendingX / stepX).toInt()
        val lines = (pendingY / stepY).toInt()
        pendingX -= chars * stepX
        pendingY -= lines * stepY
        return chars to lines
    }
}
