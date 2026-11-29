package com.example.arbeitszeiterfassung

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.arbeitszeiterfassung.ui.ArbeitszeitNavigation
import com.example.arbeitszeiterfassung.ui.theme.ArbeitszeiterfassungTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Dunkle Titelleiste wie im Original -> helle Statusleisten-Symbole
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        val repository = (application as ArbeitszeitApp).repository
        setContent {
            ArbeitszeiterfassungTheme {
                ArbeitszeitNavigation(repository)
            }
        }
    }
}
