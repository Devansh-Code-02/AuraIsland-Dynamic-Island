package com.auraisland.dynamic.service

import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.auraisland.dynamic.data.IslandEventBus

/**
 * Executes real Android PendingIntent actions exposed by active call and messaging notifications.
 * Falls back gracefully when an app does not expose direct Answer/Decline/Reply actions.
 */
object CallActionHandler {

    fun answerCall(context: Context, notificationKey: String?): Boolean {
        val action = notificationKey?.let { IslandEventBus.notificationActions[it]?.answerAction }
        if (action?.actionIntent != null) {
            return sendIntent(action.actionIntent)
        }
        return openContentIntent(notificationKey) || openDialer(context)
    }

    fun declineCall(context: Context, notificationKey: String?): Boolean {
        val action = notificationKey?.let { IslandEventBus.notificationActions[it]?.declineAction }
        if (action?.actionIntent != null) {
            return sendIntent(action.actionIntent)
        }
        return openContentIntent(notificationKey)
    }

    fun sendQuickReply(context: Context, notificationKey: String, replyText: String): Boolean {
        val action = IslandEventBus.notificationActions[notificationKey]?.replyAction ?: return false
        val remoteInputs = action.remoteInputs ?: return false
        val intent = Intent()
        val bundle = Bundle()
        remoteInputs.forEach { input ->
            bundle.putCharSequence(input.resultKey, replyText)
        }
        RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
        return try {
            action.actionIntent.send(context, 0, intent)
            true
        } catch (_: PendingIntent.CanceledException) {
            false
        }
    }

    fun openContentIntent(notificationKey: String?): Boolean {
        val pi = notificationKey?.let { IslandEventBus.notificationActions[it]?.contentIntent }
            ?: return false
        return sendIntent(pi)
    }

    fun openPackage(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun openDialer(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun sendIntent(pendingIntent: PendingIntent): Boolean {
        return try {
            pendingIntent.send()
            true
        } catch (_: PendingIntent.CanceledException) {
            false
        }
    }
}
