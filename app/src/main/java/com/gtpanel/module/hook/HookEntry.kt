package com.gtpanel.module.hook

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam

class HookEntry : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: LoadPackageParam) {
        if (lpparam.packageName != HookTargets.PACKAGE || lpparam.processName != HookTargets.PROCESS) return
        try {
            // Metrics first: without them the dashboard would replace real numbers with "--".
            MetricsHook.install(lpparam.classLoader)
            PerformancePanelHook.install(lpparam.classLoader)
            PanelLog.i("Hooks installed in ${lpparam.processName}")
        } catch (t: Throwable) {
            PanelLog.e("Cannot install hooks, this securitycenter build is probably not supported", t)
        }
    }
}
