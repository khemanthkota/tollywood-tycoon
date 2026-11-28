package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun StudioInboxDialog(
    inbox: NoticeInbox,
    day: Int,
    availableLakh: Long,
    error: String,
    onRespond: (StudioNotice, NoticeAction) -> Unit,
    onDismiss: () -> Unit
) {
    val recentBirthdays = inbox.notices.asReversed()
        .filter { it.day <= day && it.kind == StudioNoticeKind.BIRTHDAY }
        .take(20)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Studio inbox") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                if (recentBirthdays.isEmpty()) Text("No notifications yet.")
                recentBirthdays.forEach { notice ->
                    val name = Talent.entries.firstOrNull { it.name == notice.personId }?.displayName ?: notice.personId
                    Column {
                        Text("$name’s birthday", style = MaterialTheme.typography.titleMedium)
                        val date = "Year ${2026 + notice.day / 365}, day ${notice.day % 365 + 1}"
                        Text(date)
                        if (notice.actionable(day)) {
                            notice.actions.forEach { action ->
                                val label = when (action.id) {
                                    BirthdayNotices.gift.id -> "Send birthday gift • ₹${action.costLakh}L"
                                    BirthdayNotices.wish.id -> "Send birthday wishes"
                                    else -> "Dismiss birthday notice"
                                }
                                TextButton(
                                    enabled = action.costLakh <= availableLakh,
                                    onClick = { onRespond(notice, action) }
                                ) { Text(label) }
                            }
                        } else Text(when (notice.responseId) {
                            BirthdayNotices.gift.id -> "Birthday gift sent"
                            BirthdayNotices.wish.id -> "Birthday wishes sent"
                            BirthdayNotices.dismiss.id -> "Dismissed"
                            else -> "Birthday has passed"
                        })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close inbox") } }
    )
}
