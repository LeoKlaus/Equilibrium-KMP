package me.wehrfritz.equilibrium

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import me.wehrfritz.equilibrium.hub.AndroidHubDiscovery
import me.wehrfritz.equilibrium.hub.HubRepository
import me.wehrfritz.equilibrium.storage.AndroidKeyValueStore
import me.wehrfritz.equilibrium.ui.EquilibriumApp

class MainActivity : ComponentActivity() {

    private val discovery by lazy { AndroidHubDiscovery(applicationContext) }
    private val repository by lazy { HubRepository(AndroidKeyValueStore(applicationContext)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            EquilibriumApp(repository = repository, discovery = discovery)
        }
    }
}
