package com.farmbook.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.farmbook.app.core.designsystem.component.DesignGalleryScreen
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.feature.home.TodayScreen
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-activity host for FarmBook navigation and edge-to-edge Compose UI.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FarmBookTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    NavHost(
                        navController = navController,
                        startDestination = FarmBookRoute.Today
                    ) {
                        composable<FarmBookRoute.Today> {
                            TodayScreen()
                        }
                        composable<FarmBookRoute.DesignGallery> {
                            DesignGalleryScreen(
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
