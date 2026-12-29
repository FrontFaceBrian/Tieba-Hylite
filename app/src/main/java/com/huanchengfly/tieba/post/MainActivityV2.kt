package com.huanchengfly.tieba.post

import com.huanchengfly.tieba.post.api.im.peerIdOf
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.activity.compose.BackHandler
import android.annotation.SuppressLint
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.fetch.newFileUri
import com.stoyanvuchev.systemuibarstweaker.SystemUIBarsTweaker
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.retrofit.exception.isSignedOut
import com.huanchengfly.tieba.post.arch.BaseComposeActivity
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.components.ClipBoardForumLink
import com.huanchengfly.tieba.post.components.ClipBoardLink
import com.huanchengfly.tieba.post.components.ClipBoardLinkDetector
import com.huanchengfly.tieba.post.components.ClipBoardThreadLink
import com.huanchengfly.tieba.post.services.NotifyJobService
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.huanchengfly.tieba.post.ui.page.NavGraphs
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.MainPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumSearchPostPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.FullScreenVideoPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.utils.DevicePosture
import com.huanchengfly.tieba.post.ui.utils.isBookPosture
import com.huanchengfly.tieba.post.ui.utils.isSeparating
import com.huanchengfly.tieba.post.ui.widgets.compose.AlertDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.AutoUpdateCheckOnLaunch
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogPositiveButton
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalTextStyle
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.ClientUtils
import com.huanchengfly.tieba.post.utils.JobServiceUtil
import com.huanchengfly.tieba.post.utils.PermissionUtils
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.QuickPreviewUtil
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.compose.LaunchActivityForResult
import com.huanchengfly.tieba.post.utils.compose.LaunchActivityRequest
import com.huanchengfly.tieba.post.utils.isIgnoringBatteryOptimizations
import com.huanchengfly.tieba.post.utils.newIntentFilter
import com.huanchengfly.tieba.post.utils.registerPickMediasLauncher
import com.huanchengfly.tieba.post.utils.requestIgnoreBatteryOptimizations
import com.huanchengfly.tieba.post.utils.requestPermission
import com.huanchengfly.tieba.post.utils.shouldUsePhotoPicker
import com.ramcosta.composedestinations.DestinationsNavHost
import com.ramcosta.composedestinations.animations.defaults.RootNavGraphDefaultAnimations
import com.ramcosta.composedestinations.animations.rememberAnimatedNavHostEngine
import com.ramcosta.composedestinations.spec.DestinationSpec
import com.ramcosta.composedestinations.spec.Direction
import com.ramcosta.composedestinations.utils.currentDestinationAsState
import com.ramcosta.composedestinations.utils.currentDestinationFlow
import com.ramcosta.composedestinations.utils.toDestinationsNavigator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import com.huanchengfly.tieba.post.utils.AppLog

val LocalNotificationCountFlow =
    staticCompositionLocalOf<Flow<Int>> { throw IllegalStateException("not allowed here!") }
val LocalDevicePosture =
    staticCompositionLocalOf<State<DevicePosture>> { throw IllegalStateException("not allowed here!") }
val LocalNavController =
    staticCompositionLocalOf<NavHostController> { throw IllegalStateException("not allowed here!") }
val LocalDestination = compositionLocalOf<DestinationSpec<*>?> { null }

// Material removal batch 3: the reply destination is a plain
// destination now (see ReplyPage), so material-navigation's
// BottomSheetNavigator + ModalBottomSheetLayout are gone from
// here. In-page sheets use Miuix GlassBottomSheet instead.

@AndroidEntryPoint
class MainActivityV2 : BaseComposeActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val newMessageReceiver: BroadcastReceiver = NewMessageReceiver()

    private val notificationCountFlow: MutableSharedFlow<Int> =
        MutableSharedFlow(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    private val pickMediasLauncher =
        registerPickMediasLauncher {
            emitGlobalEvent(GlobalEvent.SelectedImages(it.id, it.uris))
        }

    private val mLaunchActivityForResultLauncher = registerForActivityResult(
        LaunchActivityForResult()
    ) {
        emitGlobalEvent(GlobalEvent.ActivityResult(it.requesterId, it.resultCode, it.intent))
    }

    private val devicePostureFlow: StateFlow<DevicePosture> by lazy {
        WindowInfoTracker.getOrCreate(this)
            .windowLayoutInfo(this)
            .flowWithLifecycle(lifecycle)
            .map { layoutInfo ->
                val foldingFeature =
                    layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull()
                when {
                    isBookPosture(foldingFeature) ->
                        DevicePosture.BookPosture(foldingFeature.bounds)

                    isSeparating(foldingFeature) ->
                        DevicePosture.Separating(foldingFeature.bounds, foldingFeature.orientation)

                    else -> DevicePosture.NormalPosture
                }
            }
            .stateIn(
                scope = lifecycleScope,
                started = SharingStarted.Eagerly,
                initialValue = DevicePosture.NormalPosture
            )
    }

    // Phase 728: startup credential check found the stored
    // login signed out on the server; Content shows the
    // re-login dialog while this is true.
    private var loginExpired by mutableStateOf(false)

    private var direction: Direction? = null
    private var pendingDeepLinkIntent: Intent? = null
    private var waitingNavCollectorToNavigate = AtomicBoolean(false)
    private var myNavController: NavHostController? = null
        set(value) {
            field = value
            if (value != null && pendingDeepLinkIntent != null) {
                // Phase 644: cold start from a notification
                // (explicit tblite intent): NavHost may not
                // consume the activity intent by itself, so
                // replay it once the controller exists.
                val deepLink = pendingDeepLinkIntent
                pendingDeepLinkIntent = null
                launch {
                    value.currentDestinationFlow.take(1).collect {
                        value.handleDeepLink(deepLink)
                    }
                }
            }
            if (value != null && waitingNavCollectorToNavigate.get() && direction != null) {
                launch {
                    value.currentDestinationFlow
                        .take(1)
                        .collect {
                            val pendingDirection = direction
                            if (waitingNavCollectorToNavigate.get() && pendingDirection != null) {
                                value.toDestinationsNavigator().navigate(pendingDirection)
                                waitingNavCollectorToNavigate.set(false)
                                direction = null
                            }
                        }
                }
            }
        }

    private fun navigate(direction: Direction) {
        if (myNavController == null) {
            waitingNavCollectorToNavigate.set(true)
            this.direction = direction
        } else {
            myNavController?.toDestinationsNavigator()?.navigate(direction)
        }
    }

    private fun checkIntent(intent: Intent): Boolean {
        // Phase 663: notification taps switch the bottom
        // bar to the messages tab instead of pushing a
        // separate notifications destination. Park the
        // sub-tab (MainPage/NotificationsPage consume it)
        // and pop back to the main page if a thread/forum
        // page is on top. Cold start: no controller yet,
        // the parked request alone steers initial pages.
        if (intent.data?.scheme == "tblite" &&
            intent.data?.host == "notifications"
        ) {
            val tab = intent.data?.pathSegments?.firstOrNull()
                ?.toIntOrNull() ?: 0
            com.huanchengfly.tieba.post.ui.page.main.notifications
                .NotificationDeepLinkState.request(tab)
            myNavController?.let { controller ->
                controller.popBackStack(
                    controller.graph.startDestinationId,
                    false,
                )
            }
            return true
        }
        return if (intent.data?.scheme == "com.baidu.tieba" && intent.data?.host == "unidispatch") {
            val uri = intent.data ?: return false
            when (uri.path.orEmpty().lowercase()) {
                "/frs" -> {
                    val forumName = uri.getQueryParameter("kw") ?: return true
                    navigate(ForumPageDestination(forumName))
                }

                "/pb" -> {
                    val threadId = uri.getQueryParameter("tid")?.toLongOrNull() ?: return true
                    navigate(ThreadPageDestination(threadId))
                }
            }
            true
        } else return if (intent.data?.host == "tieba.baidu.com") {
            val uri = intent.data ?: return false
            when {
                uri.path.orEmpty().lowercase() == "/f" -> {
                    val forumName = uri.getQueryParameter("kw") ?: return true
                    navigate(ForumPageDestination(forumName))
                }

                uri.path.orEmpty().lowercase().startsWith("/p/") -> {
                    val threadId = uri.pathSegments.getOrNull(1)?.toLongOrNull() ?: return true
                    navigate(ThreadPageDestination(threadId))
                }
            }
            true
        } else {
            false
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!checkIntent(intent)) {
            myNavController?.handleDeepLink(intent)
        }
    }

    private fun fetchAccount() {
        lifecycleScope.launch(Dispatchers.Main) {
            if (AccountUtil.isLoggedIn()) {
                AccountUtil.fetchAccountFlow()
                    .flowOn(Dispatchers.IO)
                    .catch { e ->
                        AppLog.e("MainActivityV2", e)
                        // Phase 728: only a signed-out login is
                        // the user's to mend, and a raw server
                        // toast gives them nowhere to go (the
                        // messages-page report). Offer re-login;
                        // anything else (network, server hiccup)
                        // is made good by the next launch and
                        // stays silent, as in Oolong.
                        if (e.isSignedOut()) {
                            loginExpired = true
                        }
                    }
                    .collect()
            }
        }
        probeLoginOnMessageStack()
    }

    /**
     * Phase 728: fetchAccountFlow verifies on the old login
     * stack, which half-expired credentials can still pass
     * while the V22 message stack rejects them (the reported
     * case). Probe the message reminder once at startup so
     * that state surfaces here with a re-login offer instead
     * of only on the messages page. The account uid is
     * captured first so a mid-probe account switch cannot
     * blame the new account for the old one's expiry.
     */
    private fun probeLoginOnMessageStack() {
        val uid = AccountUtil.getUid() ?: return
        if (!AccountUtil.isLoggedIn()) return
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                TiebaApi.getInstance().msgFlow().first()
            }.onFailure { e ->
                AppLog.e("MainActivityV2", e)
                if (e.isSignedOut() && AccountUtil.getUid() == uid) {
                    launch(Dispatchers.Main) { loginExpired = true }
                }
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && AccountUtil.isLoggedIn()) {
            requestPermission {
                permissions = listOf(PermissionUtils.POST_NOTIFICATIONS)
                description = getString(R.string.desc_permission_post_notifications)
            }
        }
    }

    private fun initAutoSign() {
        runCatching {
            TiebaUtil.initAutoSign(this)
        }
    }

    override fun onStart() {
        super.onStart()
        // Phase 207: starting the notify service and
        // scheduling its job are binder calls on the
        // startup path; neither is needed for the first
        // frame, so run them once the window is posted.
        window.decorView.post { startNotifyService() }
    }

    private fun startNotifyService() {
        runCatching {
            ContextCompat.registerReceiver(
                this,
                newMessageReceiver,
                newIntentFilter(NotifyJobService.ACTION_NEW_MESSAGE),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            startService(Intent(this, NotifyJobService::class.java))
            val builder = JobInfo.Builder(
                JobServiceUtil.getJobId(this),
                ComponentName(this, NotifyJobService::class.java)
            )
                .setPersisted(true)
                .setPeriodic(30 * 60 * 1000L)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            val jobScheduler = getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            jobScheduler.schedule(builder.build())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.setBackgroundColor(0)
        window.setBackgroundDrawable(ColorDrawable(0))
        launch {
            ClientUtils.setActiveTimestamp()
        }
        intent?.let {
            if (!checkIntent(it) && it.data?.scheme == "tblite") {
                pendingDeepLinkIntent = it
            }
        }
        // Phase 204: badge-store totals feed the same flow
        // the broadcast receiver writes to, and IM pushes
        // bump PM unread (plus a system notification while
        // the app is not in the foreground).
        lifecycleScope.launch {
            com.huanchengfly.tieba.post.services.MessageBadgeStore
                .totalFlow
                .collect { notificationCountFlow.emit(it) }
        }
        lifecycleScope.launch {
            com.huanchengfly.tieba.post.api.im.ImSession.pushes
                .collect { push -> handleImPush(push) }
        }
        launch {
            delay(100)
            requestNotificationPermission()
        }
    }

    /**
     * Phase 484: a CMD 202006 push only says "something
     * new exists" -- it fires for other IM groups, read
     * receipts (type 22), system notices (type 11) and
     * own messages sent from another client, none of which
     * is an unread private message. The old handler bumped
     * a group-keyed counter for every push, and opening a
     * chat only ever cleared the private group's key, so
     * any other push left a dot no chat could clear.
     * Now: non-private groups are dropped outright, and a
     * private-group push is verified by pulling the
     * message -- only a renderable peer-authored message
     * bumps that peer's counter (and not while that peer's
     * chat is on screen).
     */
    private suspend fun handleImPush(
        push: com.huanchengfly.tieba.post.api.im.ImPush,
    ) {
        val badge = com.huanchengfly.tieba.post.services.MessageBadgeStore
        if (push.groupId == 0L || push.msgId <= 0L) return
        if (push.groupType != 0 &&
            push.groupType != com.huanchengfly.tieba.post.api.im.ImClient.GROUP_TYPE_PRIVATE
        ) {
            return
        }
        if (badge.isPmPushAccounted(push.msgId)) return
        val bduss = AccountUtil.getBduss()
        if (bduss.isNullOrEmpty()) return
        val im = runCatching {
            com.huanchengfly.tieba.post.api.im.ImSession.acquire(bduss)
        }.getOrNull() ?: return
        // Phase 687: both id spellings count as self.
        val selfIds = setOfNotNull(
            im.self?.userId?.takeIf { it != 0L },
            AccountUtil.getUid()?.toLongOrNull(),
        )
        suspend fun pull(): com.huanchengfly.tieba.post.api.im.ImMessage? {
            val groups = im.fetchMessages(
                mapOf(push.groupId to maxOf(1L, push.msgId - 1))
            )
            val group = groups.firstOrNull {
                it.groupId == push.groupId
            } ?: return null
            // groupType 0 on the push means "unspecified";
            // the pulled group is the authority.
            if (group.groupType != 0 &&
                group.groupType != com.huanchengfly.tieba.post.api.im.ImClient.GROUP_TYPE_PRIVATE
            ) {
                return null
            }
            return group.messages.firstOrNull { it.msgId == push.msgId }
        }
        var message = runCatching { pull() }
        if (message.isSuccess && message.getOrNull() == null) {
            // The push can land a beat before the message is
            // pullable; one retry before giving up on it.
            delay(1_500)
            message = runCatching { pull() }
        }
        if (message.isFailure) {
            // Pull failed (socket/network): keep the old
            // behaviour for a declared private group rather
            // than lose a genuine unread; the list reconcile
            // prunes it later if it was not real. The peer
            // is unknown, so key it by group under the peer
            // prefix is wrong -- use the negative group id
            // as a placeholder peer that reconcile drops
            // once the list loads.
            if (push.groupType == com.huanchengfly.tieba.post.api.im.ImClient.GROUP_TYPE_PRIVATE &&
                badge.bumpPmUnread(-push.groupId, push.msgId)
            ) {
                notificationCountFlow.emit(badge.total())
            }
            return
        }
        val msg = message.getOrNull()
        val peerIdOfMsg = msg?.peerIdOf(selfIds) ?: 0L
        // Phase 689: peerIdOf attributes own echoes to
        // their recipient now, so the unread gate must
        // check the author explicitly -- our own sent
        // message is never an unread.
        val renderable = msg != null &&
            msg.user.userId !in selfIds &&
            (msg.msgType == com.huanchengfly.tieba.post.api.im.ImClient.MSG_TYPE_TEXT ||
                msg.msgType == com.huanchengfly.tieba.post.api.im.ImClient.MSG_TYPE_IMAGE ||
                msg.msgType == com.huanchengfly.tieba.post.api.im.ImClient.MSG_TYPE_FOLLOW_NOTICE) &&
            peerIdOfMsg != 0L
        if (!renderable) {
            // Own echo / read receipt / system notice /
            // vanished message: account for it so a replay
            // cannot bump later, but never count it.
            badge.accountPmPush(push.msgId)
            return
        }
        val peerId = peerIdOfMsg
        if (peerId == badge.activeChatPeerId) {
            badge.accountPmPush(push.msgId)
            return
        }
        if (!badge.bumpPmUnread(peerId, push.msgId)) return
        notificationCountFlow.emit(badge.total())
        if (!lifecycle.currentState.isAtLeast(
                androidx.lifecycle.Lifecycle.State.STARTED
            )
        ) {
            com.huanchengfly.tieba.post.services.MessageNotifier.postPm(
                this,
                peerId,
                // Phase 689: title is the peer, whether
                // they authored it or are the field-12
                // counterpart of a system notice.
                (if (msg.user.userId == peerId) {
                    msg.user.displayName
                } else {
                    msg.toUser?.displayName.orEmpty()
                }).takeIf { it.isNotEmpty() },
            )
        }
    }

    override fun onCreateContent(systemUiController: SystemUIBarsTweaker) {
        super.onCreateContent(systemUiController)
        fetchAccount()
        initAutoSign()
    }

    private fun openClipBoardLink(link: ClipBoardLink) {
        when (link) {
            is ClipBoardThreadLink -> {
                myNavController?.navigate(Uri.parse("tblite://thread/${link.threadId}"))
            }

            is ClipBoardForumLink -> {
                myNavController?.navigate(Uri.parse("tblite://forum/${link.forumName}"))
            }

            else -> {
//                launchUrl(this, link.url)
            }
        }
    }

    @Composable
    private fun ClipBoardDetectDialog() {
        val previewInfo by ClipBoardLinkDetector.previewInfoStateFlow.collectAsStateWithLifecycle()

        val dialogState = rememberDialogState()

        LaunchedEffect(previewInfo) {
            if (previewInfo != null) {
                dialogState.show()
            }
        }

        Dialog(
            dialogState = dialogState,
            title = {
                Text(text = stringResource(id = R.string.title_dialog_clip_board_tieba_url), style = LocalTextStyle.current)
            },
            buttons = {
                DialogPositiveButton(text = stringResource(id = R.string.button_open)) {
                    previewInfo?.let {
                        openClipBoardLink(it.clipBoardLink)
                    }
                }
                DialogNegativeButton(text = stringResource(id = R.string.btn_close))
            },
        ) {
            previewInfo?.let {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    // Layers by colour, not outline: one container
                    // step above the dialog glass, no divider ring.
                    color = MiuixTheme.colorScheme.surfaceContainerHigh,
                    contentColor = ExtendedTheme.colors.text,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        it.icon?.let { icon ->
                            if (icon.type == QuickPreviewUtil.Icon.TYPE_DRAWABLE_RES) {
                                AvatarIcon(
                                    resId = icon.res,
                                    size = Sizes.Medium,
                                    contentDescription = null
                                )
                            } else {
                                Avatar(
                                    data = icon.url,
                                    size = Sizes.Medium,
                                    contentDescription = null
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            it.title?.let { title ->
                                Text(text = title, style = MiuixTheme.textStyles.headline2, fontWeight = FontWeight.Bold)
                            }
                            it.subtitle?.let { subtitle ->
                                Text(text = subtitle, style = MiuixTheme.textStyles.body2)
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    override fun Content() {
        val okSignAlertDialogState = rememberDialogState()
        // Phase 544: launch-time auto update check
        // (More settings switch, off by default);
        // silent unless a newer release exists.
        AutoUpdateCheckOnLaunch()
        ClipBoardDetectDialog()
        // Phase 728: stored credentials rejected as signed
        // out at startup -- explain and offer re-login
        // instead of leaving the messages page to report it.
        val loginExpiredDialogState = rememberDialogState()
        LaunchedEffect(loginExpired) {
            if (loginExpired) {
                loginExpiredDialogState.show()
            }
        }
        AlertDialog(
            dialogState = loginExpiredDialogState,
            onDismiss = { loginExpired = false },
            title = { Text(text = stringResource(id = R.string.title_dialog_login_expired), style = LocalTextStyle.current) },
            content = { Text(text = stringResource(id = R.string.message_dialog_login_expired), style = LocalTextStyle.current) },
            buttons = {
                DialogPositiveButton(
                    text = stringResource(id = R.string.button_log_in_again),
                    onClick = {
                        loginExpired = false
                        navigate(LoginPageDestination)
                    }
                )
                DialogNegativeButton(
                    text = stringResource(id = R.string.button_cancel),
                    onClick = { loginExpired = false }
                )
            },
        )
        AlertDialog(
            dialogState = okSignAlertDialogState,
            title = { Text(text = stringResource(id = R.string.title_dialog_oksign_battery_optimization), style = LocalTextStyle.current) },
            content = { Text(text = stringResource(id = R.string.message_dialog_oksign_battery_optimization), style = LocalTextStyle.current) },
            buttons = {
                DialogPositiveButton(
                    text = stringResource(id = R.string.button_go_to_ignore_battery_optimization),
                    onClick = {
                        requestIgnoreBatteryOptimizations()
                    }
                )
                DialogNegativeButton(
                    text = stringResource(id = R.string.button_cancel)
                )
                DialogNegativeButton(
                    text = stringResource(id = R.string.button_dont_remind_again),
                    onClick = {
                        appPreferences.ignoreBatteryOptimizationsDialog = true
                    }
                )
            },
        )
        LaunchedEffect(Unit) {
            if (appPreferences.autoSign && !isIgnoringBatteryOptimizations() && !appPreferences.ignoreBatteryOptimizationsDialog) {
                okSignAlertDialogState.show()
            }
            onGlobalEvent<GlobalEvent.StartSelectImages> { event ->
                val request = PickMediasRequest(event.id, event.maxCount, event.mediaType)
                if (shouldUsePhotoPicker()) {
                    pickMediasLauncher.launch(request)
                } else {
                    // Without the system photo picker we fall back to the in-app picker, which queries
                    // MediaStore directly. On Android 9 and below that throws SecurityException
                    // (and crashes the app) when storage permission has not been granted yet.
                    requestPermission {
                        permissions = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                            listOf(
                                PermissionUtils.READ_EXTERNAL_STORAGE,
                                PermissionUtils.WRITE_EXTERNAL_STORAGE
                            )
                        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            listOf(PermissionUtils.READ_EXTERNAL_STORAGE)
                        } else {
                            listOf(PermissionUtils.READ_MEDIA_IMAGES)
                        }
                        description = getString(R.string.tip_permission_storage)
                        onGranted = { pickMediasLauncher.launch(request) }
                        onDenied = { toastShort(R.string.toast_no_permission_insert_photo) }
                    }
                }
            }
            onGlobalEvent<GlobalEvent.StartActivityForResult> {
                mLaunchActivityForResultLauncher.launch(
                    LaunchActivityRequest(
                        it.requesterId,
                        it.intent
                    )
                )
            }
        }
        // Phase 90: TiebaLiteTheme (applied in BaseComposeActivity)
        // already provides the MiuixTheme from the theme engine;
        // this wrapper only re-provides the ambient scheme to the
        // routed subtree, as before.
        MiuixTheme(colors = MiuixTheme.colorScheme) {
        TiebaLiteLocalProvider {
            TranslucentThemeBackground {
                val navController = rememberNavController()
                val engine = TiebaNavHostDefaults.rememberNavHostEngine()
                val currentDestination by navController.currentDestinationAsState()

                CompositionLocalProvider(
                    LocalNavController provides navController,
                    LocalDestination provides currentDestination,
                ) {
                    // Phase 601: pin the nav host to the
                    // full window. Wrap-content bounds let
                    // the AnimatedContent inside animate
                    // its size between destinations, and
                    // with the TopStart content alignment
                    // that growth is anchored at the
                    // top-left corner -- opening the forum
                    // page sometimes expanded from there
                    // instead of sliding in. Every
                    // destination is a full-screen page,
                    // so fixed full-size bounds change
                    // nothing else (dialog destinations
                    // live in their own window).
                    // Phase 693: wide/landscape windows cap
                    // and centre the routed page instead of
                    // stretching it. The main page gets
                    // room for its side rail plus capped
                    // content; secondary pages (forum,
                    // thread, settings...) cap at reading
                    // width. Portrait widths are below both
                    // caps, so geometry is unchanged there.
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        DestinationsNavHost(
                            navController = navController,
                            navGraph = NavGraphs.root,
                            modifier = Modifier
                                .then(
                                    // Phase 717: the
                                    // fullscreen video page
                                    // is exempt from the
                                    // reading-width cap --
                                    // in landscape it must
                                    // cover the whole
                                    // display, not sit in
                                    // an 840dp column.
                                    if (
                                        currentDestination?.baseRoute ==
                                        FullScreenVideoPageDestination.baseRoute
                                    ) {
                                        Modifier
                                    } else {
                                        Modifier.widthIn(
                                            // Phase 694: settings also
                                            // gets the wide cap -- its
                                            // Expanded layout is a
                                            // two-pane hub + detail.
                                            max = if (
                                                currentDestination?.baseRoute ==
                                                MainPageDestination.baseRoute ||
                                                currentDestination?.baseRoute ==
                                                SettingsPageDestination.baseRoute
                                            ) 1120.dp else 840.dp
                                        )
                                    }
                                )
                                .fillMaxSize(),
                            engine = engine,
                        )
                    }

                    // Phase 194: predictive back is opt-in
                    // (habit settings, default off). While
                    // off, this classic handler -- composed
                    // after the NavHost, so it outranks the
                    // navigation library's predictive
                    // callback while each screen's own back
                    // handlers still outrank it -- pops
                    // instantly, the classic behaviour.
                    // While on, nothing is installed here
                    // and the system predictive back drives
                    // the navigation preview. Phase 205: the
                    // manifest opt-in flag is gone again -- it
                    // cost the root page its system exit
                    // animation on HyperOS. Android 16 turns
                    // predictive back on by default for this
                    // targetSdk anyway; on 14/15 the toggle's
                    // on state simply has no system support
                    // left, which the user accepted.
                    val predictiveBackEnabled by
                        LocalContext.current.dataStore
                            .collectPreferenceAsState(
                                key = booleanPreferencesKey(
                                    "predictiveBackAnimation"
                                ),
                                defaultValue = false,
                            )
                    val currentBackStackEntry by
                        navController.currentBackStackEntryAsState()
                    BackHandler(
                        enabled = !predictiveBackEnabled &&
                            currentBackStackEntry != null &&
                            navController.previousBackStackEntry != null,
                    ) {
                        navController.navigateUp()
                    }
                }

                SideEffect {
                    myNavController = navController
                }
            }
        }
        }
    }

    @Composable
    private fun TranslucentThemeBackground(
        modifier: Modifier = Modifier,
        content: @Composable () -> Unit,
    ) {
        Surface(
            color = ExtendedTheme.colors.background,
            // Material Surface provided onBackground (= text) as the
            // content color for the whole routed subtree.
            contentColor = ExtendedTheme.colors.text,
            modifier = modifier
        ) {
            if (ThemeUtil.isTranslucentTheme(ExtendedTheme.colors.theme)) {
                val backgroundPath by rememberPreferenceAsMutableState(
                    key = stringPreferencesKey("translucent_theme_background_path"),
                    defaultValue = ""
                )
                val backgroundUri by remember { derivedStateOf { newFileUri(backgroundPath) } }
                AsyncImage(
                    imageUri = backgroundUri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            content()
        }
    }

    @Composable
    fun TiebaLiteLocalProvider(content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalNotificationCountFlow provides notificationCountFlow,
            LocalDevicePosture provides devicePostureFlow.collectAsStateWithLifecycle(),
        ) {
            content()
        }
    }

    private inner class NewMessageReceiver : BroadcastReceiver() {
        @SuppressLint("RestrictedApi")
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == NotifyJobService.ACTION_NEW_MESSAGE) {
                val channel = intent.getStringExtra("channel")
                val count = intent.getIntExtra("count", 0)
                if (channel != null && channel == NotifyJobService.CHANNEL_TOTAL) {
                    lifecycleScope.launch {
                        notificationCountFlow.emit(count)
                    }
                }
            }
        }
    }
}

private object TiebaNavHostDefaults {
    private val AnimationSpec = spring(
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )

    // Phase 466: search is the stock GlassSearchOverlay
    // (457), whose own 400ms expand/collapse is the whole
    // transition. The root slide made the old page slide
    // out from the left under it, so entering search
    // (enter + the previous page's exit) and popping back
    // from it (popExit + the previous page's popEnter)
    // run no nav animation at all. Forward navigation
    // from search into a thread/forum keeps the slide:
    // those go through enter/exit with a non-search target.
    // Phase 470: forum search is the same overlay, so it
    // gets the same exemption.
    // Phase 474: pure None on the pop side flashed -- the
    // overlay collapse easing fades it to ~7% by 200ms, so
    // the old 420ms wait left a near-blank page and then
    // the previous page appeared in one frame. Search now
    // pops at 200ms into a 200ms crossfade (previous page
    // fades in under the collapse tail), and entering
    // fades the previous page out under the expansion.
    private fun isSearchRoute(route: String?): Boolean =
        route?.substringBefore('/').let {
            it == SearchPageDestination.baseRoute ||
                it == ForumSearchPostPageDestination.baseRoute
        }

    // Phase 717: the fullscreen video page hard-cuts
    // in and out. A slide would show the page behind
    // while the display rotates to landscape (the
    // 714 flash of the landscape list); entering with
    // no animation covers it with black first, and
    // the page restores portrait before popping, so
    // the hard cut back lands on the portrait list.
    private fun isFullScreenVideoRoute(route: String?): Boolean =
        route?.substringBefore('/') ==
            FullScreenVideoPageDestination.baseRoute

    @Composable
    @OptIn(ExperimentalAnimationApi::class)
    fun rememberNavHostEngine() = rememberAnimatedNavHostEngine(
        navHostContentAlignment = Alignment.TopStart,
        rootDefaultAnimations = RootNavGraphDefaultAnimations(
            enterTransition = {
                if (isSearchRoute(targetState.destination.route) ||
                    isFullScreenVideoRoute(targetState.destination.route)
                ) {
                    EnterTransition.None
                } else {
                    slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = AnimationSpec,
                        initialOffset = { it }
                    )
                }
            },
            exitTransition = {
                if (isFullScreenVideoRoute(targetState.destination.route)) {
                    ExitTransition.None
                } else if (isSearchRoute(targetState.destination.route)) {
                    fadeOut(animationSpec = tween(200))
                } else {
                    slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = AnimationSpec,
                        targetOffset = { -it }
                    )
                }
            },
            popEnterTransition = {
                if (isFullScreenVideoRoute(initialState.destination.route)) {
                    EnterTransition.None
                } else if (isSearchRoute(initialState.destination.route)) {
                    fadeIn(animationSpec = tween(200))
                } else {
                    slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = AnimationSpec,
                        initialOffset = { -it }
                    )
                }
            },
            popExitTransition = {
                if (isFullScreenVideoRoute(initialState.destination.route)) {
                    ExitTransition.None
                } else if (isSearchRoute(initialState.destination.route)) {
                    fadeOut(animationSpec = tween(200))
                } else {
                    slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = AnimationSpec,
                        targetOffset = { it }
                    )
                }
            },
        ),
    )
}