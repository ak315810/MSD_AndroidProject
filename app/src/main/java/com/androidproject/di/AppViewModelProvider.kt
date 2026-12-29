package com.androidproject.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.androidproject.SplitFundApplication
import com.androidproject.ui.auth.LoginViewModel
import com.androidproject.ui.auth.ProfileViewModel
import com.androidproject.ui.auth.RegisterViewModel
import com.androidproject.ui.expenses.AddExpenseViewModel
import com.androidproject.ui.groups.GroupDetailsViewModel
import com.androidproject.ui.groups.GroupSettingsViewModel
import com.androidproject.ui.groups.GroupsViewModel

/**
 * Centralized ViewModel factory backed by [AppContainer] (Task 17).
 * Screens can obtain any ViewModel via
 * viewModel(factory = AppViewModelProvider.Factory).
 */
object AppViewModelProvider {

    val Factory: ViewModelProvider.Factory = viewModelFactory {

        initializer {
            LoginViewModel(
                splitFundApplication().container.authRepository
            )
        }

        initializer {
            RegisterViewModel(
                splitFundApplication().container.authRepository
            )
        }

        initializer {
            ProfileViewModel(
                splitFundApplication().container.authRepository
            )
        }

        initializer {
            val container = splitFundApplication().container

            GroupsViewModel(
                groupRepository = container.groupRepository,
                authRepository = container.authRepository
            )
        }

        initializer {
            val container = splitFundApplication().container

            GroupDetailsViewModel(
                savedStateHandle = createSavedStateHandle(),
                groupRepository = container.groupRepository,
                expenseRepository = container.expenseRepository,
                connectivity = container.connectivityObserver
            )
        }

        initializer {
            val container = splitFundApplication().container

            GroupSettingsViewModel(
                savedStateHandle = createSavedStateHandle(),
                groupRepository = container.groupRepository,
                expenseRepository = container.expenseRepository
            )
        }

        initializer {
            val container = splitFundApplication().container

            AddExpenseViewModel(
                savedStateHandle = createSavedStateHandle(),
                currentUserId = container.authRepository.currentUser.value?.id.orEmpty(),
                findDuplicate = container.expenseRepository::findDuplicateOf,
                saveExpense = container.expenseRepository::addExpense
            )
        }
    }
}

fun CreationExtras.splitFundApplication(): SplitFundApplication =
    checkNotNull(this[APPLICATION_KEY] as? SplitFundApplication) {
        "SplitFundApplication must be registered as android:name in AndroidManifest.xml"
    }