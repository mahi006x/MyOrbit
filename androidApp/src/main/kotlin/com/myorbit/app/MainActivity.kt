package com.myorbit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val myOrbitApp = application as MyOrbitApplication

        setContent {
            val dependencies by myOrbitApp.dependencies.collectAsState()
            App(dependencies = dependencies)
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
