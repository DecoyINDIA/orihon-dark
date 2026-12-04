package com.orihon.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.orihon.app.platform.ReminderScheduler
import com.orihon.app.ui.OrihonApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as OrihonApplication).repository
        setContent { OrihonApp(repository) }
    }

    override fun onResume() {
        super.onResume()
        ReminderScheduler(this).reschedule()
    }
}
