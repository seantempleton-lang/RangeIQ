package com.rangeiq.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rangeiq.app.ui.AppViewModelFactory
import com.rangeiq.app.ui.TripCalculatorViewModel
import com.rangeiq.app.ui.VehicleSetupViewModel
import com.rangeiq.app.ui.screens.HomeScreen
import com.rangeiq.app.ui.screens.TripCalculatorScreen
import com.rangeiq.app.ui.screens.VehicleSetupScreen
import com.rangeiq.app.ui.theme.RangeIqTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContainer = (application as RangeIqApplication).appContainer

        setContent {
            val navController = rememberNavController()
            val factory = remember {
                AppViewModelFactory(
                    vehicleRepository = appContainer.vehicleRepository,
                    tripRepository = appContainer.tripRepository,
                    routeRepository = appContainer.routeRepository,
                    rangeCalculator = appContainer.rangeCalculator,
                )
            }

            RangeIqTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                onPlanTrip = { navController.navigate("trip") },
                                onVehicleSetup = { navController.navigate("vehicle") },
                            )
                        }
                        composable("vehicle") {
                            val viewModel: VehicleSetupViewModel = viewModel(factory = factory)
                            VehicleSetupScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable("trip") {
                            val viewModel: TripCalculatorViewModel = viewModel(factory = factory)
                            TripCalculatorScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onVehicleSetup = { navController.navigate("vehicle") },
                            )
                        }
                    }
                }
            }
        }
    }
}
