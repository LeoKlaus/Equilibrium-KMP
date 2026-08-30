package me.wehrfritz.equilibrium

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import me.wehrfritz.equilibrium.hub.AndroidHubDiscovery
import me.wehrfritz.equilibrium.hub.AndroidHubStore

class MainActivity : ComponentActivity() {

    private val discovery by lazy { AndroidHubDiscovery(applicationContext) }
    private val store by lazy { AndroidHubStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            HubTestScreen(discovery = discovery, store = store)
        }
    }
}
