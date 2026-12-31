package com.gtpanel.module.hook

import android.content.Context
import android.util.AttributeSet
import android.view.ViewGroup
import android.widget.RadioGroup
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers.findAndHookConstructor
import de.robv.android.xposed.XposedHelpers.findAndHookMethod
import de.robv.android.xposed.XposedHelpers.findClass

internal object PerformancePanelHook {

    fun install(loader: ClassLoader) {
        val boolean = Boolean::class.javaPrimitiveType

        // The sidebar is created before the panel can be opened: load early so the first open does not flicker.
        XposedBridge.hookAllConstructors(
            findClass(HookTargets.SIDEBAR_WRAPPER, loader),
            after("sidebar") { ConfigClient.refresh(it.args[0] as Context) },
        )

        // The two-argument constructor used by LayoutInflater delegates to this one.
        findAndHookConstructor(
            HookTargets.PANEL, loader,
            Context::class.java, AttributeSet::class.java, Int::class.javaPrimitiveType,
            after("panel constructor") { onPanelCreated(it.thisObject as ViewGroup) },
        )
        findAndHookMethod(
            HookTargets.PANEL, loader, "onAttachedToWindow",
            after("panel attach") { PanelBinding.of(it.thisObject)?.let(::onPanelAttached) },
        )

        // Balanced <-> Wild Boost: a tap, and the asynchronous sync of the stored mode.
        findAndHookMethod(
            HookTargets.PANEL, loader, "onCheckedChanged",
            RadioGroup::class.java, Int::class.javaPrimitiveType,
            after("mode change") { PanelBinding.of(it.thisObject)?.hideStockViews() },
        )
        findAndHookMethod(
            HookTargets.PANEL, loader, HookTargets.PANEL_SYNC_MODE, boolean, boolean,
            after("mode sync") { PanelBinding.of(it.thisObject)?.hideStockViews() },
        )
        installCloseHook(loader)
    }

    /** Optional: without it, moving wallpapers stop when the closing animation is over. */
    private fun installCloseHook(loader: ClassLoader) = try {
        findAndHookMethod(
            HookTargets.TURBO_LAYOUT, loader, HookTargets.TURBO_LAYOUT_ON_CLOSE,
            after("sidebar close") { PanelBinding.inside(it.thisObject as ViewGroup)?.onClosing() },
        )
    } catch (t: Throwable) {
        PanelLog.e("Cannot hook the start of the closing animation", t)
    }

    private fun onPanelCreated(panel: ViewGroup) {
        val binding = PanelBinding.create(panel)
        ConfigClient.cached?.let(binding::show)
    }

    /** Every open attaches a panel, so this is where edits made in the module app are picked up. */
    private fun onPanelAttached(binding: PanelBinding) {
        binding.onAttached()
        ConfigClient.refresh(binding.context) { binding.showCurrent(it) }
    }
}
