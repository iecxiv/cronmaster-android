package iecxiv.cronmaster

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider

class CronmasterApp: Application() {
    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object: ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                if(activity !is MainActivity) return
                val updates=ViewModelProvider(activity as ComponentActivity)[UpdateViewModel::class.java]
                updates.autoCheckIfDue { version ->
                    Toast.makeText(activity,activity.getString(R.string.updates_available,version),Toast.LENGTH_LONG).show()
                }
            }
            override fun onActivityCreated(activity: Activity,savedInstanceState: Bundle?) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity,outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }
}
