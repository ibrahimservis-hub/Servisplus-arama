package net.servisplus.arama

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * Android görüşme sırasında mikrofonu yalnızca erişilebilirlik hizmetlerine açar.
 * Bu hizmet ekran içeriğini okumaz; açık olduğu sürece tuş algılama ve görüşme kaydı mikrofonu dinleyebilir.
 */
class DinleyiciServis : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    companion object {
        fun acikMi(c: Context): Boolean {
            val hedef = ComponentName(c, DinleyiciServis::class.java).flattenToString()
            val acik = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            return acik.split(':').any { it.equals(hedef, ignoreCase = true) }
        }
    }
}
