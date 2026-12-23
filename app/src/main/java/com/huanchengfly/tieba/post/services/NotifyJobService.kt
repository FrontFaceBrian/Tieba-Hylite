package com.huanchengfly.tieba.post.services

import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobParameters
import android.app.job.JobService
import android.content.Context
import android.content.Intent
import android.content.Intent.ACTION_VIEW
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.MessageListBean
import com.huanchengfly.tieba.post.api.models.MsgBean
import com.huanchengfly.tieba.post.pendingIntentFlagImmutable
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.utils.AppIconUtil
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class NotifyJobService : JobService() {
    var notificationManager: NotificationManager? = null
    private fun createChannel(id: String, name: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                id,
                name, NotificationManager.IMPORTANCE_DEFAULT
            )
            channel.group = CHANNEL_GROUP
            channel.setShowBadge(true)
            notificationManager!!.createNotificationChannel(channel)
        }
    }

    override fun onStartJob(params: JobParameters): Boolean {
        Log.i(TAG, "onStartJob")
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (notificationManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channelGroup = NotificationChannelGroup(CHANNEL_GROUP, CHANNEL_GROUP_NAME)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    channelGroup.description = "贴吧的各种消息通知"
                }
                notificationManager!!.createNotificationChannelGroup(channelGroup)
                createChannel(CHANNEL_REPLY, CHANNEL_REPLY_NAME)
                createChannel(CHANNEL_AT, CHANNEL_AT_NAME)
                // Phase 204: like + private-message channels.
                MessageNotifier.ensureChannels(this@NotifyJobService)
            }
        }
        TiebaApi.getInstance().msg().enqueue(object : Callback<MsgBean> {
            override fun onFailure(call: Call<MsgBean>, t: Throwable) {
                jobFinished(params, true)
            }

            override fun onResponse(call: Call<MsgBean>, response: Response<MsgBean>) {
                val msgBean = response.body() ?: return
                if (notificationManager != null) {
                    var total = 0
                    if ("0" != msgBean.message?.replyMe) {
                        val replyCount = msgBean.message?.replyMe?.let { Integer.valueOf(it) }
                        if (replyCount != null) {
                            total += replyCount
                        }
                        sendBroadcast(
                            Intent()
                                .setAction(ACTION_NEW_MESSAGE)
                                .putExtra("channel", CHANNEL_REPLY)
                                .putExtra("count", replyCount)
                        )
                        updateNotification(
                            getString(
                                R.string.tips_message_reply,
                                msgBean.message?.replyMe
                            ),
                            ID_REPLY,
                            CHANNEL_REPLY,
                            CHANNEL_REPLY_NAME,
                            Intent(ACTION_VIEW, Uri.parse("tblite://notifications/0"))
                        )
                    }
                    if ("0" != msgBean.message?.atMe) {
                        val atCount = msgBean.message?.atMe?.let { Integer.valueOf(it) }
                        if (atCount != null) {
                            total += atCount
                        }
                        sendBroadcast(
                            Intent()
                                .setAction(ACTION_NEW_MESSAGE)
                                .putExtra("channel", CHANNEL_AT)
                                .putExtra("count", msgBean.message?.atMe)
                        )
                        updateNotification(
                            getString(
                                R.string.tips_message_at,
                                msgBean.message?.atMe
                            ),
                            ID_AT,
                            CHANNEL_AT,
                            CHANNEL_AT_NAME,
                            Intent(ACTION_VIEW, Uri.parse("tblite://notifications/1"))
                        )
                    }
                    // Phase 204: likes have no server count,
                    // so poll page 1 of the agree list and
                    // diff it against the seen marker before
                    // broadcasting the grand total.
                    val replyCount = msgBean.message?.replyMe?.toIntOrNull() ?: 0
                    val atCount = msgBean.message?.atMe?.toIntOrNull() ?: 0
                    TiebaApi.getInstance().agreeMe()
                        .enqueue(object : Callback<MessageListBean> {
                            override fun onFailure(
                                call: Call<MessageListBean>,
                                t: Throwable
                            ) {
                                finishWithTotal(replyCount, atCount, 0, params)
                            }

                            override fun onResponse(
                                call: Call<MessageListBean>,
                                response: Response<MessageListBean>
                            ) {
                                val list = response.body()?.agreeList.orEmpty()
                                val likeNew = MessageBadgeStore.onAgreePolled(list)
                                if (MessageBadgeStore.shouldNotifyLike(list)) {
                                    MessageNotifier.postLike(
                                        this@NotifyJobService,
                                        likeNew
                                    )
                                    MessageBadgeStore.markLikeNotified(list)
                                }
                                finishWithTotal(replyCount, atCount, likeNew, params)
                            }
                        })
                } else {
                    jobFinished(params, false)
                }
            }
        })
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        return true
    }

    /**
     * Phase 204: fold the locally tracked parts (new likes,
     * private-message unread) into the broadcast total the
     * main activity feeds to the bottom-bar dot.
     */
    private fun finishWithTotal(reply: Int, at: Int, likeNew: Int, params: JobParameters) {
        MessageBadgeStore.setReplyAt(reply, at)
        val grand = reply + at + likeNew + MessageBadgeStore.pmUnreadTotal()
        sendBroadcast(
            Intent()
                .setAction(ACTION_NEW_MESSAGE)
                .putExtra("channel", CHANNEL_TOTAL)
                .putExtra("count", grand)
        )
        jobFinished(params, false)
    }

    private fun updateNotification(
        text: String,
        id: Int,
        channel: String,
        channelName: String,
        intent: Intent
    ) {
        // Phase 644: retarget to explicit MainActivityV2
        // with task flags (see MessageBadgeStore); the
        // implicit scheme-only intent could be dropped
        // from the shade. Data URI is preserved.
        intent.component = AppIconUtil.enabledLauncherComponent(this)
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        val notification = NotificationCompat.Builder(this, channel)
            .setSubText(channelName)
            .setContentText(getString(R.string.tip_touch_to_view))
            .setContentTitle(text)
            .setSmallIcon(R.drawable.ic_round_drafts)
            .setWhen(System.currentTimeMillis())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    id,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or pendingIntentFlagImmutable()
                )
            )
            .setColor(ThemeUtils.getColorByAttr(this, R.attr.colorPrimary))
            .build()
        notificationManager!!.notify(id, notification)
    }

    companion object {
        val TAG = NotifyJobService::class.java.simpleName
        const val ACTION_NEW_MESSAGE = "com.huanchengfly.tieba.post.action.NEW_MESSAGE"
        const val CHANNEL_GROUP = "20"
        const val CHANNEL_AT = "3"
        const val CHANNEL_AT_NAME = "提到我的"
        const val CHANNEL_TOTAL = "total"
        const val ID_REPLY = 20
        const val ID_AT = 21
        private const val CHANNEL_GROUP_NAME = "消息通知"
        private const val CHANNEL_REPLY = "2"
        private const val CHANNEL_REPLY_NAME = "回复我的"
    }
}