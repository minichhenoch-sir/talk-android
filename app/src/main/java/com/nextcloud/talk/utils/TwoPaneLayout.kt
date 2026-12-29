/*
 * Nextcloud Talk - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.nextcloud.talk.utils

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import androidx.window.embedding.ActivityEmbeddingController
import androidx.window.embedding.ActivityFilter
import androidx.window.embedding.ActivityRule
import androidx.window.embedding.EmbeddingRule
import androidx.window.embedding.RuleController
import androidx.window.embedding.SplitAttributes
import androidx.window.embedding.SplitPairFilter
import androidx.window.embedding.SplitPairRule
import androidx.window.embedding.SplitRule
import com.nextcloud.talk.account.AccountVerificationActivity
import com.nextcloud.talk.account.BrowserLoginActivity
import com.nextcloud.talk.account.ServerSelectionActivity
import com.nextcloud.talk.account.SwitchAccountActivity
import com.nextcloud.talk.application.NextcloudTalkApplication
import com.nextcloud.talk.chat.ChatActivity
import com.nextcloud.talk.contacts.ContactsActivity
import com.nextcloud.talk.conversationcreation.ConversationCreationActivity
import com.nextcloud.talk.conversationlist.ConversationsListActivity
import com.nextcloud.talk.fullscreenfile.FullScreenTextViewerActivity
import com.nextcloud.talk.invitation.InvitationsActivity
import com.nextcloud.talk.lock.LockedActivity
import com.nextcloud.talk.mediaviewer.activities.MediaViewerActivity
import com.nextcloud.talk.openconversations.ListOpenConversationsActivity
import com.nextcloud.talk.profile.ProfileActivity
import com.nextcloud.talk.settings.SettingsActivity
import com.nextcloud.talk.threadsoverview.ThreadsOverviewActivity

/**
 * Shows the conversation list and the open chat side by side in a wide window, e.g. on a tablet in landscape. Android
 * splits the window between the two activities, where the device supports it, so neither has a layout of its own.
 */
object TwoPaneLayout {

    internal const val MIN_WIDTH_DP = 840
    private const val LIST_RATIO = 0.35f

    private val fullWindowScreens = listOf(
        AccountVerificationActivity::class.java,
        BrowserLoginActivity::class.java,
        ContactsActivity::class.java,
        ConversationCreationActivity::class.java,
        FullScreenTextViewerActivity::class.java,
        InvitationsActivity::class.java,
        ListOpenConversationsActivity::class.java,
        LockedActivity::class.java,
        MediaViewerActivity::class.java,
        ProfileActivity::class.java,
        ServerSelectionActivity::class.java,
        SettingsActivity::class.java,
        SwitchAccountActivity::class.java,
        ThreadsOverviewActivity::class.java
    )

    fun register(context: Context) = RuleController.getInstance(context).setRules(createRules(context))

    /** Whether [activity] shares the window with the other pane. */
    fun isShown(activity: Activity): Boolean =
        ActivityEmbeddingController.getInstance(activity).isActivityEmbedded(activity)

    /** Finishes [list], and with it the chat next to it, which belongs to the same account. */
    fun finishWithChat(list: ConversationsListActivity) {
        if (isShown(list)) {
            NextcloudTalkApplication.sharedApplication!!.liveActivities.finishInTask(list.taskId)
        } else {
            list.finish()
        }
    }

    internal fun createRules(context: Context): Set<EmbeddingRule> = setOf(listAndChat(context), fullWindow(context))

    private fun listAndChat(context: Context): SplitPairRule {
        val chat = ComponentName(context, ChatActivity::class.java)
        // an activity started through an alias has the name of the alias
        val listNames = setOf(
            ConversationsListActivity::class.java.name,
            InternalEntryPoint.nameOf(ConversationsListActivity::class.java),
            AppTasks.LAUNCHER_ACTIVITY
        )
        val filters = listNames.map { SplitPairFilter(ComponentName(context, it), chat, null) }.toSet()
        return SplitPairRule.Builder(filters)
            .setMinWidthDp(MIN_WIDTH_DP)
            .setDefaultSplitAttributes(
                SplitAttributes.Builder().setSplitType(SplitAttributes.SplitType.ratio(LIST_RATIO)).build()
            )
            .setFinishPrimaryWithSecondary(SplitRule.FinishBehavior.NEVER)
            .setFinishSecondaryWithPrimary(SplitRule.FinishBehavior.ALWAYS)
            // a chat replaces the one open before
            .setClearTop(true)
            .build()
    }

    /** The screens that cover both panes instead of the one they are opened from. */
    private fun fullWindow(context: Context): ActivityRule =
        ActivityRule.Builder(fullWindowScreens.map { ActivityFilter(ComponentName(context, it), null) }.toSet())
            .setAlwaysExpand(true)
            .build()
}
