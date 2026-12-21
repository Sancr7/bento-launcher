package com.bentolauncher.system

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Minimal, privacy-first AccessibilityService used strictly for:
 * - Double-tap to lock screen (GLOBAL_ACTION_LOCK_SCREEN, API 28+)
 * - Swipe-down to expand notification shade (GLOBAL_ACTION_NOTIFICATIONS)
 *
 * Declares canRetrieveWindowContent="false" so it never inspects screen content.
 */
class BentoAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally no-op: this service does not monitor user activity.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        instanceRef.clear()
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<BentoAccessibilityService> = WeakReference(null)

        fun isConnected(): Boolean = instanceRef.get() != null

        fun lockScreen(): Boolean {
            val service = instanceRef.get() ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } else {
                false
            }
        }

        fun expandNotifications(): Boolean {
            val service = instanceRef.get() ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        }
    }
}
