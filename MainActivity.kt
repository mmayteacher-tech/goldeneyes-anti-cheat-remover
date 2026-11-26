package ai.venice.goldeneyes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ai.venice.goldeneyes.ui.GoldenEyesTheme
import ai.venice.goldeneyes.ui.AppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContent { GoldenEyesTheme { AppRoot() } }
    }
}