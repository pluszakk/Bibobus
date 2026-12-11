package pl.bibobus.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pl.bibobus.app.ui.screens.DashboardScreen
import pl.bibobus.app.ui.screens.FillUpScreen
import pl.bibobus.app.ui.screens.HistoryScreen
import pl.bibobus.app.ui.screens.SettingsScreen
import pl.bibobus.app.ui.theme.BibobusTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BibobusTheme {
                val vm: MainViewModel = viewModel()
                val state by vm.state.collectAsStateWithLifecycle()
                val nav = rememberNavController()

                NavHost(navController = nav, startDestination = "dashboard") {
                    composable("dashboard") {
                        DashboardScreen(
                            state = state,
                            onAdd = { nav.navigate("edit?id=0") },
                            onOpen = { id -> nav.navigate("edit?id=$id") },
                            onHistory = { nav.navigate("history") },
                            onSettings = { nav.navigate("settings") },
                        )
                    }
                    composable(
                        "edit?id={id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0L }),
                    ) { entry ->
                        FillUpScreen(
                            vm = vm,
                            state = state,
                            fillUpId = entry.arguments?.getLong("id") ?: 0L,
                            onDone = { nav.popBackStack() },
                        )
                    }
                    composable("history") {
                        HistoryScreen(
                            state = state,
                            onOpen = { id -> nav.navigate("edit?id=$id") },
                            onBack = { nav.popBackStack() },
                        )
                    }
                    composable("settings") {
                        SettingsScreen(vm = vm, state = state, onBack = { nav.popBackStack() })
                    }
                }
            }
        }
    }
}
