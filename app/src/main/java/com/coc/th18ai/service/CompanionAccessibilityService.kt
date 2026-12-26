package com.coc.th18ai.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Strictly READ-ONLY companion AccessibilityService.
 *
 * Compliance guarantees:
 * - android:canPerformGestures="false" (cannot tap, swipe, or automate gameplay)
 * - android:canRetrieveWindowContent="false" (cannot scrape screen hierarchy or game data)
 * - Only detects whether Clash of Clans package is currently in foreground so the player's
 *   floating reminder HUD knows when to display its status badge.
 */
class CompanionAccessibilityService : AccessibilityService() {

    private val cocPackage = "com.supercell.clashofclans"

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString() ?: return
            if (pkg == cocPackage) {
                OverlayStateController.setClashForeground(true)
            } else if (pkg != packageName) {
                OverlayStateController.setClashForeground(false)
            }
        }
    }

    override fun onInterrupt() {
        OverlayStateController.setClashForeground(false)
    }

    override fun onDestroy() {
        OverlayStateController.setClashForeground(false)
        super.onDestroy()
    }
}
