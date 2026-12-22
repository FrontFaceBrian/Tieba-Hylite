package com.huanchengfly.tieba.post.ui.page.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalDialogBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberBlurGatedBackdrop
import com.huanchengfly.tieba.post.utils.TiebaUtil
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Phase 608: copying a comment used to navigate to a
 * full-screen dialog destination (own window, solid
 * windowBackground, toolbar + two full-width buttons).
 * It is now an in-page Miuix GlassDialog (545 update
 * dialog pattern): the panel samples the caller's page
 * recording through LocalDialogBackdrop (364/392) for
 * true glass and is drawn by the activity root Scaffold
 * host (362) -- a dialog destination could do neither,
 * it lives in its own window with no host and no page
 * backdrop. Callers hold the text in state and render
 * this while it is non-null; [onDismiss] fires after
 * the exit animation so the caller can drop the state.
 * Long-press free selection and copy-all behave as
 * before.
 */
@Composable
fun CopyTextDialog(
    text: String,
    onDismiss: () -> Unit,
) {
    // Internal visibility so the exit animation plays
    // before the caller drops the text state (545).
    var visible by remember { mutableStateOf(true) }
    val context = LocalContext.current
    GlassDialog(
        show = visible,
        // Phase 572: 关闭模糊 -- opaque panel, no sampling.
        backdrop = rememberBlurGatedBackdrop(
            LocalDialogBackdrop.current
        ),
        title = stringResource(id = R.string.title_copy),
        summary = stringResource(id = R.string.tip_copy_text),
        onDismissRequest = { visible = false },
        onDismissFinished = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SelectionContainer {
                Text(
                    text = text,
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier
                        .fillMaxWidth()
                        // Cap the body so a long comment
                        // scrolls inside the panel instead
                        // of pushing the actions off it
                        // (545 changelog cap).
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                    onClick = { visible = false },
                ) {
                    Text(
                        text = stringResource(id = R.string.btn_close),
                        style = MiuixTheme.textStyles.button,
                    )
                }
                GlassDialogButton(
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                    onClick = {
                        TiebaUtil.copyText(context, text)
                        visible = false
                    },
                ) {
                    Text(
                        text = stringResource(id = R.string.btn_copy_all),
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
    }
}
