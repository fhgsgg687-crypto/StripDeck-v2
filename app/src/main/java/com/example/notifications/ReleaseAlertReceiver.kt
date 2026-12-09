package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReleaseAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val comicId = intent.getStringExtra(ReleaseAlertHelper.EXTRA_COMIC_ID) ?: return
        val title = intent.getStringExtra(ReleaseAlertHelper.EXTRA_TITLE) ?: "Tracked Comic"
        val date = intent.getStringExtra(ReleaseAlertHelper.EXTRA_DATE) ?: "Release Day"
        ReleaseAlertHelper.postSingleIssueNotification(
            context = context,
            comicId = comicId,
            title = title,
            releaseDate = date
        )
    }
}
