/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.conversationlist.data

import android.os.SystemClock
import android.util.Log
import androidx.annotation.VisibleForTesting
import com.nextcloud.talk.data.database.dao.ConversationsDao
import com.nextcloud.talk.data.user.model.User
import com.nextcloud.talk.users.UserManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Counts the conversations with unread messages of all accounts, also of those that are not shown. */
@Singleton
class AccountsUnreadCounter @Inject constructor(
    private val conversationsDao: ConversationsDao,
    private val conversationsRepository: OfflineConversationsRepository,
    private val userManager: UserManager
) {

    @VisibleForTesting
    internal var elapsedMillis: () -> Long = SystemClock::elapsedRealtime

    private val lastSyncs = ConcurrentHashMap<Long, Long>()

    /** The number of conversations with unread messages by the internal id of the account, if there are any. */
    val counts: Flow<Map<Long, Int>> =
        conversationsDao.getUnreadConversationCounts()
            .map { counts -> counts.associate { it.accountId to it.conversations } }
            .distinctUntilChanged()

    /** The number of conversations with unread messages of the account [accountId] other than the open one. */
    fun countBesides(accountId: Long, openToken: String): Flow<Int> =
        conversationsDao.getOtherUnreadConversationCount(accountId, openToken).distinctUntilChanged()

    /**
     * Syncs the conversations of all accounts but [shownAccountId], whose list syncs itself. The periodic background
     * sync is skipped while the app is in the foreground, so their counts would be outdated otherwise. An account is
     * synced at most once per [MIN_SYNC_INTERVAL_MILLIS] and independently of the others, so a server that doesn't
     * answer holds up only its own account.
     */
    suspend fun syncOtherAccounts(shownAccountId: Long) = syncAccounts { it.id != shownAccountId }

    /** Syncs the conversations of the account [accountId] while its list isn't shown, like [syncOtherAccounts]. */
    suspend fun syncAccount(accountId: Long) = syncAccounts { it.id == accountId }

    private suspend fun syncAccounts(isWanted: (User) -> Boolean) {
        runCatching {
            userManager.getUsersNotScheduledForDeletion()
                .filter { isWanted(it) && isSyncDue(it.id!!) }
                .filter { conversationsRepository.isPeriodicSyncDue(it) }
                .forEach { user ->
                    lastSyncs[user.id!!] = elapsedMillis()
                    conversationsRepository.getRooms(user)
                }
        }.onFailure { throwable ->
            if (throwable is CancellationException) throw throwable
            Log.w(TAG, "Could not sync the conversations to count the unread ones", throwable)
        }
    }

    private fun isSyncDue(accountId: Long): Boolean =
        lastSyncs[accountId]?.let { elapsedMillis() - it >= MIN_SYNC_INTERVAL_MILLIS } ?: true

    companion object {
        private val TAG = AccountsUnreadCounter::class.java.simpleName
        val MIN_SYNC_INTERVAL_MILLIS = TimeUnit.MINUTES.toMillis(1)
    }
}
