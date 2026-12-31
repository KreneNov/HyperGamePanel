package com.gtpanel.module.hook

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Drawable
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import com.gtpanel.module.config.PanelConfig
import com.gtpanel.module.config.ThirdMetric
import com.gtpanel.module.ui.DashboardView
import com.gtpanel.module.ui.MetricFormat
import com.gtpanel.module.ui.PanelGeometry
import com.gtpanel.module.ui.Wallpaper
import com.gtpanel.module.ui.WallpaperLayer
import com.gtpanel.module.ui.dpInt
import de.robv.android.xposed.XposedHelpers.getObjectField
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

/** Our state for one PerformancePanelViewNew. Owned by the panel through a view tag. */
internal class PanelBinding private constructor(private val panel: ViewGroup) {

    private val root: FrameLayout = require("perf_panel_root")
    private val content: ViewGroup = require("perf_panel_content")
    private val usageRow: View = require("ll_usage_row")
    private val toggle: View = require("mode_toggle_container")
    private val stockFps: TextView = require("tv_fps")
    private val alwaysHidden: List<View> = listOfNotNull(
        require<View>("mode_image_view"),
        require<View>("ll_top_bar"),
        stockFps,
        find("kashi_fps_label"), // Only in Kashi's portrait layout.
    )

    val context: Context get() = panel.context

    private var shown: ConfigClient.Skin? = null

    /** Non-null only while the overlays are in place. */
    private var config: PanelConfig? = null
    private var wallpaper: WallpaperLayer? = null
    private var dashboard: DashboardView? = null

    /**
     * The cached skin may be out of date, and its file replaced by another kind of media. Moving
     * wallpapers therefore wait until the config has been checked.
     */
    private var upToDate = false
    private var closing = false

    /** What we changed on the stock panel, to undo it when the module is switched off. */
    private val hidden = mutableSetOf<View>()
    private var stockBackground: Drawable? = null

    // Kept even while the dashboard is not shown yet, so it starts with the latest numbers.
    private var battery: Int? = stickyBattery()
    private var fps: Int? = null
    private var cpu: Int? = null
    private var memory: Int? = null

    init {
        root.addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            layoutOverlays(right - left, bottom - top)
        }
    }

    /** Can be called again on a live panel: a different skin replaces the current one. */
    fun show(skin: ConfigClient.Skin) = onMain {
        if (skin === shown) return@onMain
        shown = skin
        removeOverlays()
        restoreStockViews()
        if (skin.config.enabled && skin.wallpaper != null) addOverlays(skin.config, skin.wallpaper)
        PanelLog.i("Panel skinned: ${skin.config}")
    }

    /** Like [show], for a skin that was just compared with the settings. */
    fun showCurrent(skin: ConfigClient.Skin) = onMain {
        upToDate = true
        show(skin)
        updatePlayback()
    }

    /** The panel stays visible for a moment while it slides out; nothing has to be decoded for that. */
    fun onClosing() = onMain {
        closing = true
        updatePlayback()
    }

    private fun updatePlayback() {
        wallpaper?.paused = closing || !upToDate
    }

    private fun addOverlays(config: PanelConfig, media: Wallpaper) {
        val wallpaper = WallpaperLayer(context, media, config.blurRadiusDp)
        val label = if (config.thirdMetric == ThirdMetric.CPU) "CPU" else "Memory"
        val dashboard = DashboardView(context, config.position, label)

        this.config = config
        this.wallpaper = wallpaper
        this.dashboard = dashboard
        updatePlayback() // Before the view is attached and could start on its own.

        // 0x0 params: FrameLayout ignores both views when it computes the panel height inside the
        // ScrollView. The layout listener then gives them their real size after every layout of the root.
        root.addView(wallpaper, 0, FrameLayout.LayoutParams(0, 0))
        root.addView(dashboard, FrameLayout.LayoutParams(0, 0))
        hideStockViews()
        render()
    }

    /** Removing the layer detaches it, which releases its decoder. */
    private fun removeOverlays() {
        wallpaper?.let(root::removeView)
        dashboard?.let(root::removeView)
        config = null
        wallpaper = null
        dashboard = null
    }

    private fun restoreStockViews() {
        hidden.forEach { it.visibility = View.VISIBLE }
        hidden.clear()
        stockBackground?.let { panel.background = it }
        stockBackground = null
    }

    /** By now the stock code has replaced the XML placeholder with its cached FPS. */
    fun onAttached() {
        closing = false
        if (fps == null) fps = stockFps.text.toString().toIntOrNull()
        hideStockViews()
        render()
    }

    /** INVISIBLE rather than GONE keeps the stock panel height and the mode toggle position. */
    fun hideStockViews() = onMain {
        val config = config ?: return@onMain
        panel.background?.let {
            stockBackground = it
            panel.background = null
        }
        alwaysHidden.forEach(::hide)
        if (!config.showUsageRow) hide(usageRow)
    }

    fun onFps(value: Int) = onMain {
        fps = value
        render()
    }

    fun onUsage(cpu: Int, memory: Int) = onMain {
        this.cpu = cpu
        this.memory = memory
        render()
    }

    fun onBattery(intent: Intent) = onMain {
        battery = intent.batteryPercent() ?: battery
        render()
    }

    private fun render() {
        val dashboard = dashboard ?: return
        dashboard.setBattery(battery)
        dashboard.setFps(fps)
        dashboard.setThird(if (config?.thirdMetric == ThirdMetric.MEMORY) memory else cpu)
    }

    private fun layoutOverlays(width: Int, height: Int) {
        val config = config ?: return
        wallpaper?.place(0, 0, width, height)
        val area = PanelGeometry.dashboardArea(
            contentTop = content.top,
            contentPaddingTop = content.paddingTop,
            usageRowTop = usageRow.top,
            toggleTop = toggle.top,
            showUsageRow = config.showUsageRow,
            gap = context.dpInt(PanelGeometry.GAP_DP),
        )
        dashboard?.place(0, area.top, width, area.bottom)
    }

    private fun View.place(left: Int, top: Int, right: Int, bottom: Int) {
        measure(
            MeasureSpec.makeMeasureSpec(right - left, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(bottom - top, MeasureSpec.EXACTLY),
        )
        layout(left, top, right, bottom)
    }

    private fun hide(view: View) {
        if (view.visibility != View.VISIBLE) return
        view.visibility = View.INVISIBLE
        hidden += view
    }

    private fun stickyBattery(): Int? =
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.batteryPercent()

    private fun Intent.batteryPercent(): Int? = MetricFormat.batteryPercent(
        getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
        getIntExtra(BatteryManager.EXTRA_SCALE, 100),
    )

    private fun <T : View> require(name: String): T =
        find(name) ?: throw IllegalStateException("View id/$name not found in the performance panel")

    private fun <T : View> find(name: String): T? {
        val id = panel.resources.getIdentifier(name, "id", HookTargets.PACKAGE)
        return if (id == 0) null else panel.findViewById(id)
    }

    companion object {
        /** Any id with a package byte of 2 or more is accepted; 0x7e cannot clash with app resources. */
        private const val TAG_KEY = 0x7e475031

        private val mainHandler = Handler(Looper.getMainLooper())

        /**
         * Panel, metrics and battery objects to their binding. Weak on both sides: a strong value
         * would reach back to its own key and leak the whole view tree on every open.
         */
        private val registry: MutableMap<Any, WeakReference<PanelBinding>> =
            Collections.synchronizedMap(WeakHashMap())

        fun create(panel: ViewGroup): PanelBinding {
            val binding = PanelBinding(panel)
            panel.setTag(TAG_KEY, binding)
            val reference = WeakReference(binding)
            registry[panel] = reference
            registry[getObjectField(panel, HookTargets.PANEL_FIELD_METRICS)] = reference
            registry[getObjectField(panel, HookTargets.PANEL_FIELD_BATTERY)] = reference
            return binding
        }

        fun of(owner: Any): PanelBinding? = registry[owner]?.get()

        fun inside(parent: ViewGroup): PanelBinding? {
            val id = parent.resources.getIdentifier(HookTargets.PANEL_ID, "id", HookTargets.PACKAGE)
            return if (id == 0) null else parent.findViewById<View>(id)?.let(::of)
        }

        private fun onMain(block: () -> Unit) {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                block()
                return
            }
            mainHandler.post {
                try {
                    block()
                } catch (t: Throwable) {
                    PanelLog.e("Panel update failed", t)
                }
            }
        }
    }
}
