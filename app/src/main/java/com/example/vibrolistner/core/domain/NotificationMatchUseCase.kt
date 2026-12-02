package com.example.vibrolistner.core.domain

import android.app.Notification
import android.os.Bundle
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class NotificationMatchUseCase @Inject constructor() {

    /**
     * Filters out ongoing events (e.g., voice message players, active calls),
     * group summaries, and media/call transport notifications.
     */
    fun isEligibleForAlert(sbn: StatusBarNotification): Boolean {
        val notification = sbn.notification
        val flags = notification.flags
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return false
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return false

        return when (notification.category) {
            Notification.CATEGORY_CALL,
            Notification.CATEGORY_TRANSPORT -> false
            else -> true
        }
    }

    /**
     * Checks if the given notification's text fields match any of the provided keywords.
     * Executes on Dispatchers.Default to ensure heavy string manipulation does not block the UI thread.
     */
    suspend operator fun invoke(sbn: StatusBarNotification, keywords: List<String>): Boolean {
        if (keywords.isEmpty()) return false

        return withContext(Dispatchers.Default) {
            val matchText = buildNotificationSearchText(sbn)
            matchesText(matchText, keywords)
        }
    }

    internal fun matchesText(searchText: String, keywords: List<String>): Boolean {
        if (keywords.isEmpty() || searchText.isBlank()) return false
        return keywords.any { keyword ->
            searchText.contains(keyword, ignoreCase = true)
        }
    }

    private fun buildNotificationSearchText(sbn: StatusBarNotification): String {
        val notification = sbn.notification
        val extras = notification.extras

        return buildString {
            append(sbn.packageName)
            append(' ')
            extras.getCharSequence(Notification.EXTRA_TITLE)?.let { append(it).append(' ') }
            extras.getCharSequence(Notification.EXTRA_TEXT)?.let { append(it).append(' ') }
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.let { append(it).append(' ') }
            extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.let { append(it).append(' ') }
            extras.getParcelableArray(Notification.EXTRA_MESSAGES, Bundle::class.java)
                ?.forEach { bundle ->
                    bundle.getCharSequence("text")?.let { append(it).append(' ') }
                }
            notification.tickerText?.let { append(it).append(' ') }
        }
    }
}
