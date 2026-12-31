package com.gtpanel.module.hook

import android.content.Intent
import de.robv.android.xposed.XposedHelpers.findAndHookMethod

internal object MetricsHook {

    fun install(loader: ClassLoader) {
        val int = Int::class.javaPrimitiveType
        findAndHookMethod(
            HookTargets.METRICS, loader, HookTargets.METRICS_ON_FPS, int,
            after("fps") { PanelBinding.of(it.thisObject)?.onFps(it.args[0] as Int) },
        )
        findAndHookMethod(
            HookTargets.METRICS, loader, HookTargets.METRICS_ON_USAGE, int, int, int,
            // Arguments are cpu, gpu, memory.
            after("usage") { PanelBinding.of(it.thisObject)?.onUsage(it.args[0] as Int, it.args[2] as Int) },
        )
        findAndHookMethod(
            HookTargets.BATTERY, loader, HookTargets.BATTERY_ON_INTENT, Intent::class.java,
            after("battery") { PanelBinding.of(it.thisObject)?.onBattery(it.args[0] as Intent) },
        )
    }
}
