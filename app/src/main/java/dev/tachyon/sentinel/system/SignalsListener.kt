package dev.tachyon.sentinel.system

import dev.tachyon.sentinel.data.upNext
import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import dev.tachyon.sentinel.data.MediaAction
import dev.tachyon.sentinel.data.Track
import dev.tachyon.sentinel.data.appName
import android.os.UserManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.tachyon.sentinel.data.Signal
import dev.tachyon.sentinel.data.messageCount
import dev.tachyon.sentinel.data.loginCode
import dev.tachyon.sentinel.data.isMissedCall
import dev.tachyon.sentinel.data.parcelStep
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Mirrors the phone's notifications into [signals] while notification access is on. */
class SignalsListener : NotificationListenerService() {
    companion object {
        private val _signals = MutableStateFlow<List<Signal>>(emptyList())
        val signals: StateFlow<List<Signal>> = _signals
        private var instance: SignalsListener? = null

        fun dismiss(key: String) = runCatching { instance?.cancelNotification(key) }
        fun dismissAll() = runCatching { instance?.cancelAllNotifications() }
        fun find(key: String): StatusBarNotification? = runCatching { instance?.activeNotifications?.firstOrNull { it.key == key } }.getOrNull()
        fun intentFor(key: String): PendingIntent? = find(key)?.notification?.contentIntent

        /** Sends [text] through the notification's own reply action; false when there is none or it failed. */
        fun reply(key: String, text: String): Boolean {
            val ctx = instance ?: return false
            val action = find(key)?.replyAction() ?: return false
            val input = action.remoteInputs.first { it.allowFreeFormInput }
            val intent = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            RemoteInput.addResultsToIntent(arrayOf(input), intent, Bundle().apply { putCharSequence(input.resultKey, text) })
            return runCatching { action.actionIntent.send(ctx, 0, intent); true }.getOrDefault(false)
        }

        /** Presses the app's own MARK READ; false when it has none. */
        fun markRead(key: String): Boolean {
            val ctx = instance ?: return false
            val action = find(key)?.markReadAction() ?: return false
            return runCatching { action.actionIntent.send(ctx, 0, null); true }.getOrDefault(false)
        }

        private val callWords = Regex("call|ligar|retornar|llamar", RegexOption.IGNORE_CASE)

        /** Presses the missed call's own CALL BACK action; false when it has none. */
        fun callBack(key: String): Boolean {
            val ctx = instance ?: return false
            val action = find(key)?.notification?.actions?.firstOrNull { it.remoteInputs.isNullOrEmpty() && callWords.containsMatchIn(it.title ?: "") } ?: return false
            return runCatching { action.actionIntent.send(ctx, 0, null); true }.getOrDefault(false)
        }

        private val _track = MutableStateFlow<Track?>(null)
        /** What is playing right now, from any player that shows a media notification. */
        val track: StateFlow<Track?> = _track

        fun media(action: MediaAction) = instance?.player?.transportControls?.run {
            when (action) {
                MediaAction.PREV -> skipToPrevious()
                MediaAction.TOGGLE -> if (_track.value?.playing == true) pause() else play()
                MediaAction.NEXT -> skipToNext()
                MediaAction.STOP -> stop()
            }
        }
        fun seek(ms: Long) = instance?.player?.transportControls?.seekTo(ms)
        fun pause() = instance?.player?.transportControls?.pause()
        fun playerIntent(): PendingIntent? = instance?.player?.sessionActivity
    }

    private val main = Handler(Looper.getMainLooper())
    private val names = HashMap<String, String>()
    private var player: MediaController? = null
    private val sessions get() = getSystemService(MediaSessionManager::class.java)
    private val component get() = ComponentName(this, SignalsListener::class.java)
    private val onSessions = MediaSessionManager.OnActiveSessionsChangedListener { watch() }
    private val onPlayer = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = watch()
        override fun onPlaybackStateChanged(state: PlaybackState?) = watch()
        override fun onSessionDestroyed() = watch()
    }

    override fun onListenerConnected() {
        instance = this; publish()
        runCatching { sessions.addOnActiveSessionsChangedListener(onSessions, component, main) }
        watch()
    }

    override fun onListenerDisconnected() {
        runCatching { sessions.removeOnActiveSessionsChangedListener(onSessions) }
        player?.unregisterCallback(onPlayer); player = null
        instance = null; _signals.value = emptyList(); _track.value = null
    }

    /** Follows the player that is playing, or else the most recent one. */
    private fun watch() {
        val all = runCatching { sessions.getActiveSessions(component) }.getOrDefault(emptyList())
        val next = all.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: all.firstOrNull()
        if (next?.sessionToken != player?.sessionToken) {
            player?.unregisterCallback(onPlayer)
            player = next?.also { it.registerCallback(onPlayer, main) }
        }
        val m = player?.metadata; val state = player?.playbackState; val pkg = player?.packageName.orEmpty()
        _track.value = if (player == null || m == null) null else Track(
            m.getString(MediaMetadata.METADATA_KEY_TITLE) ?: m.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty(),
            m.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: m.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty(),
            m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: m.getBitmap(MediaMetadata.METADATA_KEY_ART) ?: m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
            state?.state == PlaybackState.STATE_PLAYING,
            nameOf(pkg), pkg,
            duration = m.getLong(MediaMetadata.METADATA_KEY_DURATION),
            position = state?.position ?: 0, updatedAt = state?.lastPositionUpdateTime ?: 0,
            speed = state?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
            next = upNext(player?.queue.orEmpty().map { it.queueId to it.description.title?.toString().orEmpty() }, state?.activeQueueItemId ?: -1),
        )
    }

    private fun nameOf(pkg: String) = names.getOrPut(pkg) {
        appName(pkg, runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrNull())
    }
    override fun onNotificationPosted(sbn: StatusBarNotification) = publish()
    override fun onNotificationRemoved(sbn: StatusBarNotification) = publish()

    private fun publish() {
        val users = getSystemService(UserManager::class.java)
        _signals.value = runCatching { activeNotifications.orEmpty().filter { it.packageName != packageName }.map { it.toSignal(users) } }.getOrDefault(emptyList())
    }

    private fun StatusBarNotification.toSignal(users: UserManager): Signal {
        val extras = notification.extras
        val flags = notification.flags
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        // shops often keep the delivery's step in the expanded text, not the one line
        val more = listOf(Notification.EXTRA_BIG_TEXT, Notification.EXTRA_SUB_TEXT, Notification.EXTRA_SUMMARY_TEXT).mapNotNull { extras.getCharSequence(it)?.toString() }.joinToString(" ")
        // players post a media notification; Samsung's system UI posts its own copy of it
        val media = extras.containsKey(Notification.EXTRA_MEDIA_SESSION) || notification.category == Notification.CATEGORY_TRANSPORT ||
            (packageName == "com.android.systemui" && "media" in (title + text).lowercase())
        return Signal(
            key, packageName, users.getSerialNumberForUser(user).toInt(),
            title, text, postTime,
            ongoing = flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE) != 0,
            summary = flags and Notification.FLAG_GROUP_SUMMARY != 0,
            media = media, app = nameOf(packageName),
            // five messages from one person are one notification: count the messages, not the notification
            count = messageCount(notification.number, @Suppress("DEPRECATION") extras.getParcelableArray(Notification.EXTRA_MESSAGES)?.size ?: 0),
            code = loginCode(title, text),
            missed = isMissedCall(notification.category, title, text),
            markRead = markReadAction() != null,
            parcel = parcelStep(packageName, title, "$text $more"),
            replies = replyAction()?.let { a -> (a.remoteInputs.flatMap { it.choices.orEmpty().map(CharSequence::toString) } + smartReplies(key)).distinct().take(3) },
        )
    }

    private val ranking = NotificationListenerService.Ranking()

    /** The replies Android suggests for a notification, if any. */
    private fun smartReplies(key: String): List<String> = runCatching {
        if (currentRanking.getRanking(key, ranking)) ranking.smartReplies.map(CharSequence::toString) else emptyList()
    }.getOrDefault(emptyList())
}

private val readWords = Regex("mark as read|marcar como lid", RegexOption.IGNORE_CASE)

/** The app's own MARK READ action, by its meaning or its words. */
private fun StatusBarNotification.markReadAction(): Notification.Action? = notification.actions?.firstOrNull {
    it.semanticAction == Notification.Action.SEMANTIC_ACTION_MARK_AS_READ || readWords.containsMatchIn(it.title ?: "")
}

/** The action that takes a typed reply, like a chat app's REPLY. */
private fun StatusBarNotification.replyAction(): Notification.Action? = notification.actions?.firstOrNull { a -> a.remoteInputs?.any { it.allowFreeFormInput } == true }
