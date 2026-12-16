package com.androidproject.ui.groups

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.androidproject.di.AppViewModelProvider

@Composable
fun GroupDetailsRoute(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddExpense: () -> Unit,
    viewModel: GroupDetailsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    GroupDetailsScreen(
        state = state,
        onBack = onBack,
        onOpenSettings = onOpenSettings,
        onAddExpense = onAddExpense
    )
}