package app.quay.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.quay.client.ui.theme.QuayTheme
import app.quay.feature.terminal.TerminalRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QuayTheme {
                QuayApp()
            }
        }
    }
}

private object Routes {
    const val HOME = "home"
    const val TERMINAL = "terminal"
}

@Composable
fun QuayApp() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(onConnect = { nav.navigate(Routes.TERMINAL) })
        }
        composable(Routes.TERMINAL) {
            // M1: a hardcoded demo host wired through :feature-terminal.
            TerminalRoute(onBack = { nav.popBackStack() })
        }
    }
}

@Composable
private fun HomeScreen(onConnect: () -> Unit) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Quay", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Your servers, your keys, your device. No account, ever.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onConnect) { Text("Open demo terminal") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomePreview() {
    QuayTheme { HomeScreen(onConnect = {}) }
}
