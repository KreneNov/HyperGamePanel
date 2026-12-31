package com.gtpanel.module.hook

/** Runtime (DEX) names verified for securitycenter 13.8.0-261020.0.1 (40001380). See HOOK_MAP.md. */
internal object HookTargets {
    const val PACKAGE = "com.miui.securitycenter"

    /** Process that hosts DockWindowManagerService and therefore the Game Turbo window. */
    const val PROCESS = "com.miui.securitycenter:ui"

    const val SIDEBAR_WRAPPER = "com.miui.dock.sidebar.p"

    const val TURBO_LAYOUT = "com.miui.gamebooster.windowmanager.newbox.TurboLayout"

    /** Called when the sidebar starts to close, before the animation that ends with a detach. */
    const val TURBO_LAYOUT_ON_CLOSE = "Q"

    const val PANEL = "com.miui.gamebooster.windowmanager.newbox.newpanel.PerformancePanelViewNew"
    const val PANEL_ID = "performance_panel_view"
    const val PANEL_FIELD_METRICS = "C"
    const val PANEL_FIELD_BATTERY = "E"
    const val PANEL_SYNC_MODE = "C"

    const val METRICS = "com.miui.gamebooster.windowmanager.newbox.newpanel.b"
    const val METRICS_ON_FPS = "s"
    const val METRICS_ON_USAGE = "t"

    const val BATTERY = "xb.a"
    const val BATTERY_ON_INTENT = "d"
}
