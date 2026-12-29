/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.data.database.model

/** The number of conversations with unread messages of the account with the internal id [accountId]. */
data class UnreadConversationCount(val accountId: Long, val conversations: Int)
