package com.huanchengfly.tieba.post.ui.widgets.compose

import com.huanchengfly.tieba.post.ui.common.AppIcons

import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.animation.core.animateFloatAsState
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.edgeStroke
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass.Companion.Compact
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.compose.calcStatusBarColor

@Composable
fun accountNavIconIfCompact(
    glassButton: Boolean = false,
    materialScrolled: Boolean = false,
): (@Composable () -> Unit)? =
    if (LocalWindowSizeClass.current.widthSizeClass == Compact) {
        (@Composable {
            AccountNavIcon(
                glassButton = glassButton,
                materialScrolled = materialScrolled,
            )
        })
    } else null

@Composable
fun AccountNavIcon(
    onClick: (() -> Unit)? = null,
    spacer: Boolean = true,
    size: Dp = Sizes.Small,
    // Phase 380/381: home top bar -- stock GlassIconButton
    // carrier (44dp) kept only for its shadow, pressed
    // indication and material-progress float-in; the avatar
    // fills the whole button (no glass ring) and the glass
    // edge stroke is drawn over it via the stock
    // Modifier.edgeStroke with the button stroke recipe,
    // its alpha animated with the same topBarButtonFloat
    // spec the bar uses for materialProgress, driven by
    // [materialScrolled] (the bar's isContentScrolled).
    // Click and long-press account menu behaviour
    // unchanged: the LongClickMenu sits inside the button
    // so its combinedClickable wins over the button's
    // clickable.
    glassButton: Boolean = false,
    materialScrolled: Boolean = false,
) {
    val glassStroke = GlassTopAppBarDefaults.buttonStroke()
    val glassStrokeAlpha by animateFloatAsState(
        targetValue = if (materialScrolled) 1f else 0f,
        animationSpec = GlassMotion.topBarButtonFloat(),
        label = "accountNavGlassStroke",
    )
    val glassEdge: Modifier = Modifier.edgeStroke(
        shape = CircleShape,
        stroke = { glassStroke },
        alpha = { glassStrokeAlpha },
    )
    val navigator = LocalNavigator.current
    val currentAccount = LocalAccount.current
    if (spacer && !glassButton) Spacer(modifier = Modifier.width(12.dp))
    if (currentAccount == null) {
        val launcherIcon: @Composable () -> Unit = {
            Image(
                painter = rememberDrawablePainter(
                    drawable = ContextCompat.getDrawable(
                        LocalContext.current,
                        R.drawable.ic_launcher_new_round
                    )
                ),
                contentDescription = null,
                modifier = Modifier
                    .clip(CircleShape)
                    .size(size)
            )
        }
        if (glassButton) {
            GlassIconButton(
                onClick = { onClick?.invoke() },
                size = 44.dp,
                fill = Color.Transparent,
                stroke = null,
            ) {
                Box(modifier = Modifier.size(44.dp).then(glassEdge)) {
                    Image(
                        painter = rememberDrawablePainter(
                            drawable = ContextCompat.getDrawable(
                                LocalContext.current,
                                R.drawable.ic_launcher_new_round
                            )
                        ),
                        contentDescription = null,
                        modifier = Modifier
                            .clip(CircleShape)
                            .size(44.dp)
                    )
                }
            }
        } else {
            launcherIcon()
        }
    } else {
        val context = LocalContext.current
        val menuState = rememberMenuState()
        val accountMenu: @Composable () -> Unit = {
        LongClickMenu(
            menuContent = {
                val allAccounts = AccountUtil.allAccounts
                allAccounts.forEach {
                    MenuItemRow(onClick = { AccountUtil.switchAccount(context, it.id) }) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .size(Sizes.Small)
                        ) {
                            Avatar(
                                data = StringUtil.getAvatarUrl(it.portrait),
                                contentDescription = stringResource(id = R.string.title_switch_account_long_press),
                                size = Sizes.Small,
                            )
                            if (currentAccount.id == it.id) {
                                Icon(
                                    imageVector = AppIcons.CheckCircleIcon,
                                    contentDescription = stringResource(id = R.string.desc_current_account),
                                    tint = Color.White,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(color = Color.Black.copy(0.35f))
                                        .padding(8.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text = it.nameShow ?: it.name, style = menuItemTextStyle())
                    }
                }
                VerticalDivider(
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                MenuItemRow(
                    onClick = {
                        navigator.navigate(LoginPageDestination)
                    }
                ) {
                    Icon(
                        imageVector = AppIcons.AddIcon,
                        contentDescription = stringResource(id = R.string.title_new_account),
                        tint = MiuixTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .size(Sizes.Small)
                            .clip(CircleShape)
                            .background(color = MiuixTheme.colorScheme.secondaryContainer)
                            .padding(8.dp),
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(text = stringResource(id = R.string.title_new_account), style = menuItemTextStyle())
                }
            },
            menuState = menuState,
            onClick = onClick,
            shape = CircleShape
        ) {
            if (glassButton) {
                // Avatar fills the whole 44dp button -- no
                // glass ring; only the edge stroke over it
                // (glassEdge) plus the carrier's shadow.
                Box(
                    modifier = Modifier.size(44.dp).then(glassEdge),
                    contentAlignment = Alignment.Center,
                ) {
                    Avatar(
                        data = StringUtil.getAvatarUrl(currentAccount.portrait),
                        size = 44.dp,
                        contentDescription = stringResource(id = R.string.title_switch_account_long_press)
                    )
                }
            } else {
                Avatar(
                    data = StringUtil.getAvatarUrl(currentAccount.portrait),
                    size = size,
                    contentDescription = stringResource(id = R.string.title_switch_account_long_press)
                )
            }
        }
        }
        if (glassButton) {
            GlassIconButton(
                onClick = { onClick?.invoke() },
                size = 44.dp,
                fill = Color.Transparent,
                stroke = null,
            ) {
                accountMenu()
            }
        } else {
            accountMenu()
        }
    }
}

@Composable
fun ActionItem(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    var lastClickTime by remember { mutableLongStateOf(0L) }
    ProvideContentColor(color = ExtendedTheme.colors.onTopBar) {
        IconButton(
            minWidth = 48.dp,
            minHeight = 48.dp,
            onClick = {
            val currentTime = System.currentTimeMillis()
            val delayMillis = 500L
            if (currentTime - lastClickTime >= delayMillis) {
                onClick()
            }
            lastClickTime = currentTime
        }) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription
            )
        }
    }
}

@Composable
fun BackNavigationIcon(onBackPressed: () -> Unit) {
    ProvideContentColor(color = ExtendedTheme.colors.onTopBar) {
        IconButton(onClick = onBackPressed, minWidth = 48.dp, minHeight = 48.dp) {
            Icon(
                imageVector = AppIcons.ArrowBackIcon,
                contentDescription = stringResource(id = R.string.button_back)
            )
        }
    }
}

@Deprecated(
    "Use the non deprecated overload",
    ReplaceWith(
        """TitleCentredToolbar(
                title = { Text(text = title, fontWeight = FontWeight.Bold, style = MiuixTheme.textStyles.title3) },
                modifier = modifier,
                insets = insets,
                navigationIcon = navigationIcon,
                actions = actions,
                content = content
            )""",
        "androidx.compose.ui.text.font.FontWeight",
        "top.yukonga.miuix.kmp.basic.Text",
        "top.yukonga.miuix.kmp.theme.MiuixTheme"
    )
)
@Composable
fun TitleCentredToolbar(
    title: String,
    modifier: Modifier = Modifier,
    insets: Boolean = true,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    TitleCentredToolbar(
        title = {
            Text(text = title, style = toolbarTitleStyle())
        },
        modifier = modifier,
        insets = insets,
        navigationIcon = navigationIcon,
        actions = actions,
        content = content
    )
}

@Composable
fun TitleCentredToolbar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    insets: Boolean = true,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    TopAppBarContainer(
        topBar = {
            ToolbarBar(
                backgroundColor = ExtendedTheme.colors.topBar,
                contentColor = ExtendedTheme.colors.onTopBar
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        ProvideContentColor(color = ExtendedTheme.colors.onTopBar) {
                            navigationIcon?.invoke()

                            Spacer(modifier = Modifier.weight(1f))

                            actions()
                        }
                    }

                    Row(
                        Modifier
                            .fillMaxHeight()
                            .align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        ProvideTextStyle(value = toolbarTitleStyle()) {
                            ProvideContentColor(color = ExtendedTheme.colors.onTopBar) {
                                title()
                            }
                        }
                    }
                }
            }
        },
        modifier = modifier,
        insets = insets,
        content = content
    )
}

@Composable
fun Toolbar(
    title: String,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Toolbar(
        title = {
            Text(text = title, style = toolbarTitleStyle())
        },
        navigationIcon = navigationIcon,
        actions = actions,
        content = content
    )
}

@Composable
fun Toolbar(
    title: @Composable (() -> Unit),
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    backgroundColor: Color = ExtendedTheme.colors.topBar,
    contentColor: Color = ExtendedTheme.colors.onTopBar,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    TopAppBarContainer(
        topBar = {
            ToolbarBar(
                backgroundColor = backgroundColor,
                contentColor = contentColor
            ) {
                if (navigationIcon != null) {
                    navigationIcon()
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (navigationIcon != null) 16.dp else 12.dp)
                ) {
                    ProvideTextStyle(value = toolbarTitleStyle()) {
                        title()
                    }
                }
                actions()
            }
        },
        content = content
    )
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TopAppBarContainer(
    topBar: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    insets: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val statusBarModifier = if (insets) {
        // Phase 720: systemBars (caption bar in a
        // small window), not statusBars.
        Modifier.windowInsetsTopHeight(WindowInsets.systemBars)
    } else {
        Modifier
    }
    val coroutineScope = rememberCoroutineScope()
    Column(modifier) {
        Spacer(
            modifier = statusBarModifier
                .fillMaxWidth()
                .background(color = ExtendedTheme.colors.topBar.calcStatusBarColor())
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onDoubleClick = {
                        Log.i("TopAppBarContainer", "TopAppBarContainer: onDoubleClick")
                        coroutineScope.emitGlobalEvent(GlobalEvent.ScrollToTop)
                    },
                    onClick = {},
                ),
            content = topBar
        )
        content?.let {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = ExtendedTheme.colors.topBar),
            ) {
                content()
            }
        }
    }
}
/**
 * Large top-bar title tier (title3: 20sp bold, 0.15sp letter
 * spacing). Phase 367: ordinary bars use headline2 (16sp);
 * this Toolbar keeps the large tier.
 */
@Composable
private fun toolbarTitleStyle() =
    MiuixTheme.textStyles.title3.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.15.sp
    )

/**
 * Old Material DropdownMenuItem text style (subtitle1: 16sp bold,
 * 0.15sp letter spacing); Miuix body1 is the 16sp style.
 */
@Composable
private fun menuItemTextStyle() =
    MiuixTheme.textStyles.body1.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.15.sp
    )

/**
 * Foundation equivalent of a Material DropdownMenuItem row. The
 * Miuix DropdownImpl only renders DropdownItem text rows and cannot
 * host arbitrary content (avatar + text) used by the account menu.
 */
@Composable
private fun MenuItemRow(
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Foundation equivalent of the Material TopAppBar container (56dp
 * bar, 4dp horizontal padding, content color provided to children).
 * Miuix SmallTopAppBar only takes a String title, so it cannot host
 * the composable/centred titles of [Toolbar]/[TitleCentredToolbar].
 */
@Composable
private fun ToolbarBar(
    backgroundColor: Color,
    contentColor: Color,
    content: @Composable RowScope.() -> Unit
) {
    ProvideContentColor(color = contentColor) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(color = backgroundColor)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}
