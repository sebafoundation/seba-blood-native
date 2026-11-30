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
        setContent { SebaTheme { AppNav() } }
    }
}
