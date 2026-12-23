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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SelectionDragTest {
    private val drag = SelectionDrag(stepX = 10f, stepY = 30f)

    @Test
    fun `small moves accumulate and direction can be reversed`() {
        drag.start(1, 0f, 0f)
        assertEquals(0 to 0, drag.move(1, 6f, 0f))
        assertEquals(1 to 0, drag.move(1, 12f, 0f))
        assertEquals(2 to 0, drag.move(1, 35f, 0f))
        assertEquals(-3 to 0, drag.move(1, 0f, 0f))
    }

    @Test
    fun `slanted horizontal drag does not change lines`() {
        drag.start(1, 0f, 0f)
        val steps = (1..20).map { drag.move(1, it * 10f, it * 4f) }
        assertEquals(20, steps.sumOf { it.first })
        assertEquals(0, steps.sumOf { it.second })
    }

    @Test
    fun `vertical drag changes lines`() {
        drag.start(1, 0f, 0f)
        assertEquals(0 to -2, drag.move(1, 2f, -65f))
    }

    @Test
    fun `only one finger controls the selection until it is lifted`() {
        assertTrue(drag.start(1, 100f, 0f))
        assertFalse(drag.start(2, 0f, 0f))
        assertEquals(0 to 0, drag.move(2, 50f, 0f))
        drag.stop(1)
        assertEquals(0 to 0, drag.move(1, 200f, 0f))
        assertTrue(drag.start(2, 0f, 0f))
        assertEquals(2 to 0, drag.move(2, 20f, 0f))
    }
}
