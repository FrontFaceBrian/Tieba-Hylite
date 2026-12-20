package com.huanchengfly.tieba.post.activities

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.os.Bundle
import android.text.TextUtils
import android.util.DisplayMetrics
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.CallSuper
import androidx.annotation.ColorInt
import androidx.annotation.Keep
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.viewbinding.ViewBinding
import com.gyf.immersionbar.ImmersionBar
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.App.Companion.INSTANCE
import com.huanchengfly.tieba.post.R
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.lifecycleScope
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.theme.interfaces.ExtraRefreshable
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.ui.widgets.VoicePlayerView
import com.huanchengfly.tieba.post.ui.widgets.theme.TintToolbar
import com.huanchengfly.tieba.post.utils.AppPreferencesUtils
import com.huanchengfly.tieba.post.utils.DialogUtil
import com.huanchengfly.tieba.post.utils.HandleBackUtil
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.calcStatusBarColorInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.abs
import kotlin.coroutines.CoroutineContext

abstract class BaseActivity<VB : ViewBinding> : AppCompatActivity(), ExtraRefreshable, CoroutineScope {

    val job = Job()
    override val coroutineContext: CoroutineContext
        get() = Dispatchers.Main + job

    protected var binding: VB? = null

    private var mTintToolbar: TintToolbar? = null
    private var oldTheme: String = ""

    // Phase 413: the custom theme name spans both slots, so
    // a light<->dark flip can keep the same name; track the
    // effective night state alongside it for recreate checks.
    private var oldNightMode: Boolean = false

    private var isActivityRunning = true
    private var customStatusColor = -1
    private var statusBarTinted = false

    val appPreferences: AppPreferencesUtils by lazy { AppPreferencesUtils.getInstance(this) }

    override fun onPause() {
        super.onPause()
        isActivityRunning = false
    }

    //禁止app字体大小跟随系统字体大小调节
    override fun getResources(): Resources {
        val fontScale = appPreferences.fontScale
        val resources = super.getResources()
        if (resources.configuration.fontScale != fontScale) {
            val configuration = resources.configuration
            configuration.fontScale = fontScale
            resources.updateConfiguration(configuration, resources.displayMetrics)
        }
        return resources
    }

    protected fun showDialog(dialog: Dialog): Boolean {
        if (isActivityRunning) {
            dialog.show()
            return true
        }
        return false
    }

    fun showDialog(builder: AlertDialog.Builder.() -> Unit): AlertDialog {
        val dialog = DialogUtil.build(this)
            .apply(builder)
            .create()
        if (isActivityRunning) {
            dialog.show()
        }
        return dialog
    }

    override fun onStop() {
        super.onStop()
        VoicePlayerView.Manager.release()
    }

    open val isNeedImmersionBar: Boolean = true
    open val isNeedFixBg: Boolean = true
    open val isNeedSetTheme: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isNeedFixBg) fixBackground()
        getDeviceDensity()
        INSTANCE.addActivity(this)
        if (isNeedSetTheme) ThemeUtil.setTheme(this)
        oldTheme = ThemeUtil.getRawTheme()
        oldNightMode = ThemeUtil.isNightMode()
        observeFrameRatePreference()
        if (isNeedImmersionBar) {
            refreshStatusBarColor()
        }
    }

    // Phase 92: user-selectable frame rate. The "frame_rate"
    // preference drives the window's preferred display mode;
    // collected for the activity's lifetime so changes made in
    // Settings apply immediately. "system" leaves the mode at the
    // platform default; "max" picks the fastest mode the panel
    // offers at the current resolution.
    private fun observeFrameRatePreference() {
        lifecycleScope.launch {
            dataStore.data
                .map { it[FRAME_RATE_KEY] ?: FRAME_RATE_SYSTEM }
                .distinctUntilChanged()
                .collect { applyFrameRate(it) }
        }
    }

    private fun applyFrameRate(mode: String) {
        val attrs = window.attributes
        if (mode == FRAME_RATE_SYSTEM) {
            if (attrs.preferredDisplayModeId != 0) {
                attrs.preferredDisplayModeId = 0
                window.attributes = attrs
            }
            return
        }
        val display = display ?: return
        val current = display.mode
        val sameSize = display.supportedModes.filter {
            it.physicalWidth == current.physicalWidth &&
                it.physicalHeight == current.physicalHeight
        }
        val chosen = if (mode == FRAME_RATE_MAX) {
            sameSize.maxByOrNull { it.refreshRate }
        } else {
            val target = mode.toFloatOrNull() ?: return
            sameSize.filter { it.refreshRate <= target + 0.5f }.maxByOrNull { it.refreshRate }
                ?: sameSize.minByOrNull { abs(it.refreshRate - target) }
        } ?: return
        if (attrs.preferredDisplayModeId != chosen.modeId) {
            attrs.preferredDisplayModeId = chosen.modeId
            window.attributes = attrs
        }
    }

    protected fun setViewBinding(binding: VB) {
        this.binding = binding
        setContentView(binding.root)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        getDeviceDensity()
    }

    private fun fixBackground() {
        val decor = window.decorView as ViewGroup
        val decorChild = decor.getChildAt(0) as ViewGroup
        decorChild.setBackgroundColor(Color.BLACK)
    }

    fun refreshUIIfNeed() {
        if (TextUtils.equals(oldTheme, ThemeUtil.getRawTheme()) &&
            ThemeUtil.THEME_CUSTOM != ThemeUtil.getRawTheme() &&
            !ThemeUtil.isTranslucentTheme()
        ) {
            return
        }
        if (recreateIfNeed()) {
            return
        }
        ThemeUtils.refreshUI(this, this)
    }

    override fun onResume() {
        super.onResume()
        isActivityRunning = true
        if (appPreferences.followSystemNight) {
            if (App.isSystemNight && !ThemeUtil.isNightMode()) {
                ThemeUtil.switchToNightMode(this, false)
            } else if (!App.isSystemNight && ThemeUtil.isNightMode()) {
                ThemeUtil.switchFromNightMode(this, false)
            }
        }
        refreshUIIfNeed()
    }

    override fun onDestroy() {
        super.onDestroy()
        INSTANCE.removeActivity(this)
        job.cancel()
    }

    fun exitApplication() {
        INSTANCE.removeAllActivity()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> {
                if (!HandleBackUtil.handleBackPress(this)) {
                    finish()
                }
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        if (mTintToolbar != null) {
            mTintToolbar!!.tint()
        }
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        if (mTintToolbar != null) {
            mTintToolbar!!.tint()
        }
        return true
    }

    override fun setSupportActionBar(toolbar: Toolbar?) {
        super.setSupportActionBar(toolbar)
        if (toolbar is TintToolbar) {
            mTintToolbar = toolbar
        }
    }

    override fun onBackPressed() {
        if (!HandleBackUtil.handleBackPress(this)) {
            super.onBackPressed()
        }
    }

    open fun setTitle(newTitle: String?) {}
    open fun setSubTitle(newTitle: String?) {}

    private fun getDeviceDensity() {
        val metrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(metrics)
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        App.ScreenInfo.EXACT_SCREEN_HEIGHT = height
        App.ScreenInfo.EXACT_SCREEN_WIDTH = width
        val density = metrics.density
        App.ScreenInfo.DENSITY = metrics.density
        App.ScreenInfo.SCREEN_HEIGHT = (height / density).toInt()
        App.ScreenInfo.SCREEN_WIDTH = (width / density).toInt()
    }

    protected fun colorAnim(view: ImageView, vararg value: Int): ValueAnimator {
        val animator: ValueAnimator =
            ObjectAnimator.ofArgb(ImageViewAnimWrapper(view), "tint", *value)
        animator.duration = 150
        animator.interpolator = AccelerateDecelerateInterpolator()
        return animator
    }

    protected fun colorAnim(view: TextView, vararg value: Int): ValueAnimator {
        val animator: ValueAnimator =
            ObjectAnimator.ofArgb(TextViewAnimWrapper(view), "textColor", *value)
        animator.duration = 150
        animator.interpolator = AccelerateDecelerateInterpolator()
        return animator
    }

    fun setCustomStatusColor(customStatusColor: Int) {
        if (ThemeUtil.isTranslucentTheme()) {
            return
        }
        this.customStatusColor = customStatusColor
        refreshStatusBarColor()
    }

    open fun refreshStatusBarColor() {
        if (ThemeUtil.isTranslucentTheme()) {
            ImmersionBar.with(this)
                .transparentBar()
                .init()
        } else {
            ImmersionBar.with(this).apply {
                if (customStatusColor != -1) {
                    statusBarColorInt(customStatusColor)
                    autoStatusBarDarkModeEnable(true)
                } else {
                    statusBarColorInt(
                        calcStatusBarColorInt(
                            this@BaseActivity,
                            ThemeUtils.getColorByAttr(this@BaseActivity, R.attr.colorToolbar)
                        )
                    )
                    statusBarDarkFont(ThemeUtil.isStatusBarFontDark())
                }
                fitsSystemWindowsInt(
                    true,
                    ThemeUtils.getColorByAttr(this@BaseActivity, R.attr.colorBackground)
                )
                navigationBarColorInt(
                    ThemeUtils.getColorByAttr(
                        this@BaseActivity,
                        R.attr.colorNavBar
                    )
                )
                navigationBarDarkIcon(ThemeUtil.isNavigationBarFontDark())
            }.init()
        }
        if (!statusBarTinted) {
            statusBarTinted = true
        }
    }

    @CallSuper
    override fun refreshGlobal(activity: Activity) {
        if (isNeedImmersionBar) {
            refreshStatusBarColor()
        }
        oldTheme = ThemeUtil.getRawTheme()
        oldNightMode = ThemeUtil.isNightMode()
    }

    private fun recreateIfNeed(): Boolean {
        if (ThemeUtil.isNightMode() != oldNightMode) {
            recreate()
            return true
        }
        if (oldTheme.contains(ThemeUtil.THEME_TRANSLUCENT) &&
            !ThemeUtil.isTranslucentTheme() || ThemeUtil.isTranslucentTheme() &&
            !oldTheme.contains(ThemeUtil.THEME_TRANSLUCENT)
        ) {
            recreate()
            return true
        }
        return false
    }

    override fun refreshSpecificView(view: View) {}

    @Keep
    protected class TextViewAnimWrapper(private val mTarget: TextView) {
        @get:ColorInt
        var textColor: Int
            get() = mTarget.currentTextColor
            set(color) {
                mTarget.setTextColor(color)
            }
    }

    @Keep
    protected class ImageViewAnimWrapper(private val mTarget: ImageView) {
        var tint: Int
            get() = if (mTarget.imageTintList != null) mTarget.imageTintList!!.defaultColor else 0x00000000
            set(color) {
                mTarget.imageTintList = ColorStateList.valueOf(color)
            }
    }

    fun launchIO(
        start: CoroutineStart = CoroutineStart.DEFAULT,
        block: suspend CoroutineScope.() -> Unit
    ): Job {
        return launch(Dispatchers.IO + job, start, block)
    }
}

private val FRAME_RATE_KEY = stringPreferencesKey("frame_rate")
private const val FRAME_RATE_SYSTEM = "system"
private const val FRAME_RATE_MAX = "max"
