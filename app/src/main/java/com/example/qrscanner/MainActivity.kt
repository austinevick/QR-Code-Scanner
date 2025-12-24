package com.example.qrscanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.qrscanner.ui.QrScannerScreen
import com.example.qrscanner.ui.theme.QrScannerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QrScannerTheme {
                Scaffold(
                    containerColor = Color.White,
                    modifier = Modifier.fillMaxSize()) { innerPadding ->
                    QrScannerScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}
