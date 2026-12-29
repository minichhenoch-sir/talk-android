/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.chat.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.nextcloud.talk.R

private const val MAX_BADGE_COUNT = 99

/** The icon to leave the chat, with the number of other conversations that have unread messages, if any. */
@Composable
internal fun BackIcon(unreadConversations: Int) {
    BadgedBox(
        badge = {
            if (unreadConversations > 0) {
                val description = pluralStringResource(
                    R.plurals.nc_conversation_tags_unread_conversations,
                    unreadConversations,
                    unreadConversations
                )
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = description }
                ) {
                    Text(if (unreadConversations > MAX_BADGE_COUNT) "$MAX_BADGE_COUNT+" else "$unreadConversations")
                }
            }
        }
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back_button))
    }
}
