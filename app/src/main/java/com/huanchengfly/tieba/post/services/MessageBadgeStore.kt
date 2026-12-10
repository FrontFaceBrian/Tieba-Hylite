package com.huanchengfly.tieba.post.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.Intent.ACTION_VIEW
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.MessageListBean
import com.huanchengfly.tieba.post.pendingIntentFlagImmutable
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Phase 204: one persisted home for everything that feeds
 * the messages-tab dot and the like / private-message
 * notifications.
 *
 * The server only hands out reply and @ counts (the legacy
 * /c/s/msg poll in [NotifyJobService]); likes and private
 * messages have no server-side unread counter in the APIs
 * this app speaks, so both are tracked locally:
 *
 * - Likes: the poll fetches page 1 of the agree list and
 *   counts the items newer than the newest item the user
 *   has actually seen (the marker moves when the agree
 *   list is opened, and only then).
 * - Private messages: the IM realtime push bumps a
 *   per-conversation counter; opening that chat clears it.
 *   Pushes that arrive while the process is dead cannot be
 *   counted -- there is no server-side PM unread source.
 */
object MessageBadgeStore {
    private const val PREFS = "message_badge"
    private const val KEY_LIKE_MARKER = "like_marker"
    private const val KEY_LIKE_NOTIFIED = "like_notified_marker"
    private const val KEY_LIKE_NEW = "like_new"
    private const val KEY_REPLY_AT = "reply_at"
    private const val PM_PREFIX = "pm_unread_"

    /** Group id of the chat currently on screen, if any. */
    @Volatile
    var activeChatGroupId: Long = 0L

    private val prefs by lazy {
        App.INSTANCE.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    private val _totalFlow = MutableStateFlow(0)
    val totalFlow: StateFlow<Int> = _totalFlow

    init {
        _totalFlow.value = computeTotal()
    }

    private fun computeTotal(): Int =
        prefs.getInt(KEY_REPLY_AT, 0) +
            prefs.getInt(KEY_LIKE_NEW, 0) +
            pmUnreadTotal()

    /** Recompute and publish the dot total. Returns it. */
    fun total(): Int {
        val value = computeTotal()
        _totalFlow.value = value
        return value
    }

    fun setReplyAt(count: Int) {
        prefs.edit().putInt(KEY_REPLY_AT, count).apply()
        total()
    }

    // ---- likes ----

    private fun agreeKey(item: MessageListBean.AgreeInfoBean): String =
        "${item.time}|${item.threadId}|${item.postId}|${item.agreeer?.id}"

    /**
     * The poll saw page 1 of the agree list. Returns how
     * many items are newer than the seen marker. The first
     * ever poll only seeds the marker, so an old account
     * does not light up with its whole history.
     */
    fun onAgreePolled(list: List<MessageListBean.AgreeInfoBean>): Int {
        if (list.isEmpty()) {
            prefs.edit().putInt(KEY_LIKE_NEW, 0).apply()
            total()
            return 0
        }
        val marker = prefs.getString(KEY_LIKE_MARKER, null)
        val newest = agreeKey(list.first())
        val count = when {
            marker == null -> {
                prefs.edit().putString(KEY_LIKE_MARKER, newest).apply()
                0
            }
            marker == newest -> 0
            else -> {
                var n = 0
                for (item in list) {
                    if (agreeKey(item) == marker) break
                    n++
                }
                n
            }
        }
        prefs.edit().putInt(KEY_LIKE_NEW, count).apply()
        total()
        return count
    }

    /** The user opened the agree list: everything is seen. */
    fun onAgreeListSeen(list: List<MessageListBean.AgreeInfoBean>) {
        val newest = list.firstOrNull()?.let { agreeKey(it) }
        prefs.edit()
            .putString(KEY_LIKE_MARKER, newest ?: prefs.getString(KEY_LIKE_MARKER, null))
            .putInt(KEY_LIKE_NEW, 0)
            .apply()
        total()
    }

    /** True once per batch of new likes. */
    fun shouldNotifyLike(list: List<MessageListBean.AgreeInfoBean>): Boolean {
        val newest = list.firstOrNull()?.let { agreeKey(it) } ?: return false
        return prefs.getInt(KEY_LIKE_NEW, 0) > 0 &&
            prefs.getString(KEY_LIKE_NOTIFIED, null) != newest
    }

    fun markLikeNotified(list: List<MessageListBean.AgreeInfoBean>) {
        val newest = list.firstOrNull()?.let { agreeKey(it) } ?: return
        prefs.edit().putString(KEY_LIKE_NOTIFIED, newest).apply()
    }

    // ---- private messages ----

    fun pmUnreadTotal(): Int =
        prefs.all.entries
            .filter { it.key.startsWith(PM_PREFIX) }
            .sumOf { (it.value as? Int) ?: 0 }

    fun bumpPmUnread(groupId: Long) {
        if (groupId == 0L) return
        val key = PM_PREFIX + groupId
        prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply()
        total()
    }

    fun clearPmUnread(groupId: Long) {
        if (groupId == 0L) return
        prefs.edit().remove(PM_PREFIX + groupId).apply()
        total()
    }
}

/** Phase 204: posting for the two new notification kinds. */
object MessageNotifier {
    const val CHANNEL_LIKE = "4"
    const val CHANNEL_LIKE_NAME = "赞我的"
    const val CHANNEL_PM = "5"
    const val CHANNEL_PM_NAME = "私信"
    const val ID_LIKE = 22
    private const val ID_PM_BASE = 1000

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
        listOf(
            CHANNEL_LIKE to CHANNEL_LIKE_NAME,
            CHANNEL_PM to CHANNEL_PM_NAME,
        ).forEach { (id, name) ->
            val channel = NotificationChannel(
                id,
                name,
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            channel.group = NotifyJobService.CHANNEL_GROUP
            channel.setShowBadge(true)
            manager.createNotificationChannel(channel)
        }
    }

    fun postLike(context: Context, count: Int) {
        ensureChannels(context)
        post(
            context = context,
            id = ID_LIKE,
            channel = CHANNEL_LIKE,
            channelName = CHANNEL_LIKE_NAME,
            title = context.getString(R.string.tips_message_like, count.toString()),
            targetTab = 2,
        )
    }

    fun postPm(context: Context, groupId: Long, peerName: String?) {
        ensureChannels(context)
        post(
            context = context,
            id = ID_PM_BASE + (groupId % 10000).toInt(),
            channel = CHANNEL_PM,
            channelName = CHANNEL_PM_NAME,
            title = peerName?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.title_private_messages),
            text = context.getString(R.string.tips_message_pm),
            targetTab = 3,
        )
    }

    private fun post(
        context: Context,
        id: Int,
        channel: String,
        channelName: String,
        title: String,
        targetTab: Int,
        text: String = context.getString(R.string.tip_touch_to_view),
    ) {
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
        val intent = Intent(ACTION_VIEW, Uri.parse("tblite://notifications/$targetTab"))
        val notification = NotificationCompat.Builder(context, channel)
            .setSubText(channelName)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_round_drafts)
            .setWhen(System.currentTimeMillis())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    id,
                    intent,
                    pendingIntentFlagImmutable(),
                )
            )
            .setColor(ThemeUtils.getColorByAttr(context, R.attr.colorPrimary))
            .build()
        manager.notify(id, notification)
    }
}
