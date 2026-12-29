/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.chooseaccount

import com.nextcloud.talk.data.user.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountSwitcherTest {

    private val users = listOf(User(id = 7), User(id = 2), User(id = 4))

    @Test
    fun `the next account is the one added after the current one`() {
        assertEquals(4L, neighbourOf(users, 2, AccountSwitchDirection.NEXT)?.id)
        assertEquals(7L, neighbourOf(users, 4, AccountSwitchDirection.NEXT)?.id)
    }

    @Test
    fun `the previous account is the one added before the current one`() {
        assertEquals(4L, neighbourOf(users, 7, AccountSwitchDirection.PREVIOUS)?.id)
    }

    @Test
    fun `the order starts over at both ends`() {
        assertEquals(2L, neighbourOf(users, 7, AccountSwitchDirection.NEXT)?.id)
        assertEquals(7L, neighbourOf(users, 2, AccountSwitchDirection.PREVIOUS)?.id)
    }

    @Test
    fun `there is no neighbour without another account or for an unknown one`() {
        assertNull(neighbourOf(listOf(User(id = 2)), 2, AccountSwitchDirection.NEXT))
        assertNull(neighbourOf(users, 3, AccountSwitchDirection.NEXT))
    }
}
