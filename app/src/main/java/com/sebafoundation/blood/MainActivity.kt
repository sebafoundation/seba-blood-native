package com.sebafoundation.blood

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Session.init(applicationContext)
        UiPreferences.init(applicationContext)
        Locations.load(applicationContext)
        val resetToken = intent?.data?.takeIf {
            it.scheme == "https" && it.host == "blood.sebafoundation.com" && it.path == "/reset-password.php"
        }?.getQueryParameter("token")
        setContent { SebaTheme { AppNav(initialResetToken = resetToken) } }
    }
}
