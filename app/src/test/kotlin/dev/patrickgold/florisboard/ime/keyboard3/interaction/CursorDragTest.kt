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
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class CursorDragTest : FunSpec({
    val space = PointerId(1)
    val second = PointerId(2)
    val third = PointerId(3)

    fun drag() = CursorDrag(space, Offset.Zero, Size(10f, 30f))

    test("small moves accumulate and direction can be reversed") {
        val drag = drag()
        drag.move(space, Offset(6f, 0f)) shouldBe IntOffset.Zero
        drag.move(space, Offset(12f, 0f)) shouldBe IntOffset(1, 0)
        drag.move(space, Offset(35f, 0f)) shouldBe IntOffset(2, 0)
        drag.move(space, Offset(0f, 0f)) shouldBe IntOffset(-3, 0)
    }

    test("slanted horizontal drag does not change lines") {
        val drag = drag()
        val steps = (1..20).map { drag.move(space, Offset(it * 10f, it * 4f)) }
        steps.sumOf { it.x } shouldBe 20
        steps.sumOf { it.y } shouldBe 0
    }

    test("vertical drag changes lines") {
        drag().move(space, Offset(2f, -65f)) shouldBe IntOffset(0, -2)
    }

    test("only the second finger controls the selection") {
        val drag = drag()
        drag.startSelecting(second, Offset(100f, 100f)) shouldBe true
        drag.startSelecting(third, Offset.Zero) shouldBe false
        drag.move(space, Offset(50f, 0f)) shouldBe IntOffset.Zero
        drag.move(third, Offset(50f, 0f)) shouldBe IntOffset.Zero
        drag.move(second, Offset(120f, 100f)) shouldBe IntOffset(2, 0)
    }

    test("selection survives lifting the second finger and can be continued") {
        val drag = drag()
        drag.startSelecting(second, Offset.Zero)
        drag.stopSelecting(second)
        drag.isSelecting shouldBe false
        drag.move(space, Offset(50f, 0f)) shouldBe IntOffset.Zero
        drag.startSelecting(third, Offset(100f, 0f)) shouldBe true
        drag.move(third, Offset(80f, 0f)) shouldBe IntOffset(-2, 0)
    }
})

package dev.patrickgold.florisboard.ime.keyboard3.interaction

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.unit.IntOffset
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class CursorDragTest : FunSpec({
    val space = PointerId(1)
    val second = PointerId(2)
    val third = PointerId(3)

    fun drag() = CursorDrag(space, Offset.Zero, Size(10f, 30f))

    test("small moves accumulate and direction can be reversed") {
        val drag = drag()
        drag.move(space, Offset(6f, 0f)) shouldBe IntOffset.Zero
        drag.move(space, Offset(12f, 0f)) shouldBe IntOffset(1, 0)
        drag.move(space, Offset(35f, 0f)) shouldBe IntOffset(2, 0)
        drag.move(space, Offset(0f, 0f)) shouldBe IntOffset(-3, 0)
    }

    test("slanted horizontal drag does not change lines") {
        val drag = drag()
        val steps = (1..20).map { drag.move(space, Offset(it * 10f, it * 4f)) }
        steps.sumOf { it.x } shouldBe 20
        steps.sumOf { it.y } shouldBe 0
    }

    test("vertical drag changes lines") {
        drag().move(space, Offset(2f, -65f)) shouldBe IntOffset(0, -2)
    }

    test("only the second finger controls the selection") {
        val drag = drag()
        drag.startSelecting(second, Offset(100f, 100f)) shouldBe true
        drag.startSelecting(third, Offset.Zero) shouldBe false
        drag.move(space, Offset(50f, 0f)) shouldBe IntOffset.Zero
        drag.move(third, Offset(50f, 0f)) shouldBe IntOffset.Zero
        drag.move(second, Offset(120f, 100f)) shouldBe IntOffset(2, 0)
    }

    test("selection survives lifting the second finger and can be continued") {
        val drag = drag()
        drag.startSelecting(second, Offset.Zero)
        drag.stopSelecting(second)
        drag.isSelecting shouldBe false
        drag.move(space, Offset(50f, 0f)) shouldBe IntOffset.Zero
        drag.startSelecting(third, Offset(100f, 0f)) shouldBe true
        drag.move(third, Offset(80f, 0f)) shouldBe IntOffset(-2, 0)
    }
})
