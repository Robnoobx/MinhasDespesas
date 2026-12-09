package com.minhasdespesas.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.minhasdespesas.app.ui.screens.AjustesScreen
import com.minhasdespesas.app.ui.screens.AnalisesScreen
import com.minhasdespesas.app.ui.screens.NovaDespesaScreen
import com.minhasdespesas.app.ui.screens.ResumoScreen
import com.minhasdespesas.app.ui.viewmodel.AjustesViewModel
import com.minhasdespesas.app.ui.viewmodel.AnalisesViewModel
import com.minhasdespesas.app.ui.viewmodel.AppViewModelFactory
import com.minhasdespesas.app.ui.viewmodel.ResumoViewModel

sealed class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Resumo : BottomNavTab("resumo", "Resumo", Icons.Default.Home)
    data object Analises : BottomNavTab("analises", "Análises", Icons.Default.BarChart)
    data object Ajustes : BottomNavTab("ajustes", "Ajustes", Icons.Default.Settings)
}

private const val ROUTE_NOVA_DESPESA = "nova_despesa"

@Composable
fun AppNavigation(factory: AppViewModelFactory) {
    val navController = rememberNavController()
    val tabs = listOf(
        BottomNavTab.Resumo,
        BottomNavTab.Analises,
        BottomNavTab.Ajustes
    )

    val resumoViewModel: ResumoViewModel = viewModel(factory = factory)
    val analisesViewModel: AnalisesViewModel = viewModel(factory = factory)
    val ajustesViewModel: AjustesViewModel = viewModel(factory = factory)

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = tabs.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavTab.Resumo.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(BottomNavTab.Resumo.route) {
                ResumoScreen(
                    viewModel = resumoViewModel,
                    onNavigateToNovaDespesa = {
                        navController.navigate(ROUTE_NOVA_DESPESA)
                    }
                )
            }
            composable(ROUTE_NOVA_DESPESA) {
                NovaDespesaScreen(
                    viewModel = resumoViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(BottomNavTab.Analises.route) {
                AnalisesScreen(viewModel = analisesViewModel)
            }
            composable(BottomNavTab.Ajustes.route) {
                AjustesScreen(viewModel = ajustesViewModel)
            }
        }
    }
}
