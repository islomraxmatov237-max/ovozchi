package uz.ovozchi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import uz.ovozchi.app.ui.screens.OvozchiApp
import uz.ovozchi.app.ui.theme.OvozchiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OvozchiTheme {
                OvozchiApp()
            }
        }
    }
}
