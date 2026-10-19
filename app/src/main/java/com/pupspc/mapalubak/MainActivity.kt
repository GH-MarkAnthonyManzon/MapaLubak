package com.pupspc.mapalubak

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.pupspc.mapalubak.components.BottomNavBar
import com.pupspc.mapalubak.screens.HomeScreen
import com.pupspc.mapalubak.ui.theme.BaseBackground
import com.pupspc.mapalubak.ui.theme.MapaLubakTheme
import androidx.compose.foundation.layout.padding

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MapaLubakTheme {
                var selectedTab by remember { mutableStateOf(0) }

                Scaffold(
                    containerColor = BaseBackground
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding) // <-- ADD THIS
                    ) {
                        HomeScreen()

                        BottomNavBar(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                            onRideActionClick = { /* Start ride trigger */ },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}