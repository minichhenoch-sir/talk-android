/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.conversationlist.data

import com.nextcloud.talk.data.database.dao.ConversationsDao
import com.nextcloud.talk.data.database.model.UnreadConversationCount
import com.nextcloud.talk.data.user.model.User
import com.nextcloud.talk.users.UserManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify

class AccountsUnreadCounterTest {

    private val shown = User(id = 1)
    private val other = User(id = 2)
    private val notDue = User(id = 3)

    private val dao: ConversationsDao = mock {
        on { getUnreadConversationCounts(any()) } doReturn flowOf(listOf(UnreadConversationCount(2, 4)))
    }
    private val repository: OfflineConversationsRepository = mock {
        onBlocking { isPeriodicSyncDue(shown) } doReturn true
        onBlocking { isPeriodicSyncDue(other) } doReturn true
        onBlocking { isPeriodicSyncDue(notDue) } doReturn false
    }
    private val userManager: UserManager = mock {
        onBlocking { getUsersNotScheduledForDeletion() } doReturn listOf(shown, other, notDue)
    }
    private var now = 0L
    private val counter = AccountsUnreadCounter(dao, repository, userManager).apply { elapsedMillis = { now } }

    @Test
    fun `the counts are given by account`() =
        runBlocking {
            assertEquals(mapOf(2L to 4), counter.counts.first())
        }

    @Test
    fun `only the other accounts whose sync is due are synced`() =
        runBlocking {
            counter.syncOtherAccounts(1)

            verify(repository).getRooms(eq(other), eq(false))
            verify(repository, never()).getRooms(eq(shown), any())
            verify(repository, never()).getRooms(eq(notDue), any())
            Unit
        }

    @Test
    fun `a single account can be synced`() =
        runBlocking {
            counter.syncAccount(1)

            verify(repository).getRooms(eq(shown), eq(false))
            verify(repository, never()).getRooms(eq(other), any())
            Unit
        }

    @Test
    fun `an account is not synced again before the interval has passed`() =
        runBlocking {
            counter.syncOtherAccounts(1)
            now = AccountsUnreadCounter.MIN_SYNC_INTERVAL_MILLIS - 1
            counter.syncOtherAccounts(1)
            verify(repository, times(1)).getRooms(eq(other), eq(false))

            now = AccountsUnreadCounter.MIN_SYNC_INTERVAL_MILLIS
            counter.syncOtherAccounts(1)
            verify(repository, times(2)).getRooms(eq(other), eq(false))
            Unit
        }
}
