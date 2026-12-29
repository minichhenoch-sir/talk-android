/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.data.database.dao

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nextcloud.talk.data.database.mappers.asEntity
import com.nextcloud.talk.data.database.model.ConversationEntity
import com.nextcloud.talk.data.source.local.TalkDatabase
import com.nextcloud.talk.data.user.model.UserEntity
import com.nextcloud.talk.models.json.conversations.ConversationDto
import com.nextcloud.talk.models.json.conversations.ConversationEnums.NotificationLevel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [33])
class ConversationsDaoUnreadCountTest {

    private lateinit var db: TalkDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TalkDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun saveAccount(id: Long, vararg rooms: ConversationEntity, isDeleted: Boolean = false) {
        db.usersDao().saveUser(
            UserEntity(id = id, userId = "user$id", username = "user$id", baseUrl = "https://server.example.com")
                .apply { scheduledForDeletion = isDeleted }
        )
        db.conversationsDao().upsertConversations(id, rooms.toList())
    }

    private fun room(accountId: Long, token: String, unread: Int) =
        ConversationDto(token = token).asEntity(accountId).copy(unreadMessages = unread)

    private suspend fun counts() =
        db.conversationsDao().getUnreadConversationCounts().first().associate { it.accountId to it.conversations }

    @Test
    fun `the conversations with unread messages are counted for each account`() =
        runBlocking {
            saveAccount(1, room(1, "a", unread = 5), room(1, "b", unread = 1), room(1, "c", unread = 0))
            saveAccount(2, room(2, "a", unread = 3))
            saveAccount(3, room(3, "a", unread = 0))

            assertEquals(mapOf(1L to 2, 2L to 1), counts())
        }

    @Test
    fun `archived and muted conversations are not counted`() =
        runBlocking {
            saveAccount(
                1,
                room(1, "a", unread = 1).copy(hasArchived = true),
                room(1, "b", unread = 1).copy(notificationLevel = NotificationLevel.NEVER),
                room(1, "c", unread = 1).copy(notificationLevel = NotificationLevel.MENTION)
            )

            assertEquals(mapOf(1L to 1), counts())
        }

    @Test
    fun `the open conversation and other accounts are left out of the count shown in a chat`() =
        runBlocking {
            saveAccount(
                1,
                room(1, "open", unread = 4),
                room(1, "a", unread = 1),
                room(1, "b", unread = 1).copy(hasArchived = true),
                room(1, "c", unread = 1).copy(notificationLevel = NotificationLevel.NEVER),
                room(1, "d", unread = 0)
            )
            saveAccount(2, room(2, "a", unread = 1))

            assertEquals(1, db.conversationsDao().getOtherUnreadConversationCount(1, "open").first())
        }

    @Test
    fun `an account that is being removed is not counted`() =
        runBlocking {
            saveAccount(1, room(1, "a", unread = 1), isDeleted = true)

            assertEquals(emptyMap<Long, Int>(), counts())
        }
}
