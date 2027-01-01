package fyi.punkdev.jfc

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * Gets Android to reconnect to the assistant after an update of JFC. Android rebinds it in the middle of the update,
 * and if the package is missing at that moment it forgets the assistant and never tries again. Settings still show
 * JFC as chosen, but a swipe does nothing. A change to the service makes it look again.
 */
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val assistant = ComponentName(context, SwipeAssistantService::class.java)
        val packages = context.packageManager
        // Both states mean enabled, as the manifest does not turn the service off. Only a change is noticed.
        val otherState =
            if (packages.getComponentEnabledSetting(assistant) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            }
        packages.setComponentEnabledSetting(assistant, otherState, PackageManager.DONT_KILL_APP)
        Journal.note("updated: asked Android to reconnect the assistant")
    }
}
