/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.chooseaccount

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DragToReorderTest {

    private val registerActivity = object : ExternalResource() {
        override fun before() {
            val application = ApplicationProvider.getApplicationContext<Application>()
            shadowOf(application.packageManager)
                .addActivityIfNotPresent(ComponentName(application.packageName, ComponentActivity::class.java.name))
        }
    }
    private val composeRule = createComposeRule()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(registerActivity).around(composeRule)

    private val rows = mutableStateListOf("a", "b", "c")
    private val clicks = mutableListOf<String>()
    private var drops = 0

    @Before
    fun showRows() {
        composeRule.setContent {
            Column {
                rows.forEachIndexed { index, row ->
                    key(row) {
                        Box(
                            modifier = Modifier
                                .size(width = 200.dp, height = 50.dp)
                                .testTag(row)
                                .clickable { clicks += row }
                                .moveActions(index, rows.size, "Up", "Down", rows::move)
                                .dragToReorder(index, rows.size, rows::move) { drops++ }
                        )
                    }
                }
            }
        }
    }

    private fun dragAfterLongPress(row: String, distance: Int) {
        composeRule.onNodeWithTag(row).performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(LONG_PRESS_MILLIS)
        // one event at a time, with the rows composed in between, as the touched row moves below the finger
        repeat(STEPS) {
            composeRule.onNodeWithTag(row).performTouchInput {
                moveBy(Offset(0f, distance.dp.toPx() / STEPS))
            }
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag(row).performTouchInput { up() }
        composeRule.waitForIdle()
    }

    private fun actionsOf(row: String) =
        composeRule.onNodeWithTag(row).fetchSemanticsNode().config[SemanticsActions.CustomActions]

    @Test
    fun `a row is dragged past the other ones`() {
        dragAfterLongPress("a", 100)

        assertEquals(listOf("b", "c", "a"), rows.toList())
        assertEquals(1, drops)
        assertEquals(emptyList<String>(), clicks)
    }

    @Test
    fun `a row is dragged up`() {
        dragAfterLongPress("c", -60)

        assertEquals(listOf("a", "c", "b"), rows.toList())
    }

    @Test
    fun `a short drag moves nothing`() {
        dragAfterLongPress("b", 20)

        assertEquals(listOf("a", "b", "c"), rows.toList())
    }

    @Test
    fun `a tap still selects the row`() {
        composeRule.onNodeWithTag("b").performTouchInput { click() }

        assertEquals(listOf("b"), clicks)
        assertEquals(0, drops)
    }

    @Test
    fun `screen readers can move a row, unless it is at the end already`() {
        assertEquals(listOf("Down"), actionsOf("a").map { it.label })
        assertEquals(listOf("Up"), actionsOf("c").map { it.label })

        composeRule.runOnIdle { actionsOf("b").first { it.label == "Up" }.action() }

        assertEquals(listOf("b", "a", "c"), rows.toList())
    }

    private companion object {
        private const val STEPS = 20
        private const val LONG_PRESS_MILLIS = 1000L
    }
}
