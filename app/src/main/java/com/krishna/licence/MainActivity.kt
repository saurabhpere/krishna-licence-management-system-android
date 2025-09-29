package com.krishna.licence

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna.licence.ui.auth.AuthViewModel
import com.krishna.licence.ui.screens.AppNavigation
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent { 
      MaterialTheme {
        Surface { 
          val authViewModel: AuthViewModel = hiltViewModel()
          val authState by authViewModel.state.collectAsState()
          
          LaunchedEffect(Unit) {
            authViewModel.checkAuthStatus()
          }
          
          AppNavigation() 
        } 
      }
    }
  }
}

