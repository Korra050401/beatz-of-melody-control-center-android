package de.beatzofmelody.controlcenter

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.beatzofmelody.controlcenter.ui.ControlCenterApp
import de.beatzofmelody.controlcenter.ui.theme.BeatzOfMelodyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            BeatzOfMelodyTheme {
                ControlCenterApp()
            }
        }
    }
}
