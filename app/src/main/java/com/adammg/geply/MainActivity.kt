package com.adammg.geply

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adammg.geply.data.GeplyRepository
import com.adammg.geply.ui.navigation.GeplyMainScaffold
import com.adammg.geply.ui.onboarding.OnboardingScreen
import com.adammg.geply.ui.theme.GeplyTheme

class MainActivity : ComponentActivity() {

    private lateinit var repository: GeplyRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = GeplyRepository(applicationContext)

        setContent {
            GeplyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val isOnboardingCompleted by repository.isOnboardingCompleted.collectAsStateWithLifecycle()

                    if (isOnboardingCompleted) {
                        GeplyMainScaffold(
                            repository = repository,
                            onResetOnboarding = {
                                repository.resetOnboarding()
                            }
                        )
                    } else {
                        OnboardingScreen(
                            onOnboardingComplete = {
                                repository.completeOnboarding()
                            }
                        )
                    }
                }
            }
        }
    }
}
