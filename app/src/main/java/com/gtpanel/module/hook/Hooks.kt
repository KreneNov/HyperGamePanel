package com.gtpanel.module.hook

import de.robv.android.xposed.XC_MethodHook

/** After-hook that logs failures under our tag and never lets them reach the host. */
internal fun after(name: String, block: (XC_MethodHook.MethodHookParam) -> Unit) = object : XC_MethodHook() {
    override fun afterHookedMethod(param: MethodHookParam) {
        if (param.throwable != null) return
        try {
            block(param)
        } catch (t: Throwable) {
            PanelLog.e("Hook $name failed", t)
        }
    }
}
