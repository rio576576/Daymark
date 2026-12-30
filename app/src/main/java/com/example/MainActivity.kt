package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.reminder.DailyReminderScheduler
import com.example.ui.RollCallApp

class MainActivity : ComponentActivity() {
    private var openCheckInFlag by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openCheckInFlag = intent?.getBooleanExtra(DailyReminderScheduler.EXTRA_OPEN_CHECKIN, false) == true
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        setContent {
            RollCallApp(openCheckInFromNotification = openCheckInFlag)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(DailyReminderScheduler.EXTRA_OPEN_CHECKIN, false)) {
            openCheckInFlag = true
        }
    }
}
