package com.androidproject.di

import android.content.Context
import com.androidproject.data.AuthRepository
import com.androidproject.data.ConnectivityObserver
import com.androidproject.data.ExpenseRepository
import com.androidproject.data.GroupRepository
import com.androidproject.data.NetworkConnectivityObserver
import com.androidproject.data.UserRepository
import com.androidproject.data.local.AppDatabase
import com.androidproject.data.local.KeystoreSessionStorage
import com.androidproject.data.remote.FakeAuthApi

/**
 * Lightweight manual Dependency Injection container (Lecture 9: Dependency Inversion & Testability).
 * Provides single shared instances across the app without external DI frameworks.
 */
interface AppContainer {
    val database: AppDatabase
    val connectivityObserver: ConnectivityObserver
    val authRepository: AuthRepository
    val userRepository: UserRepository
    val groupRepository: GroupRepository
    val expenseRepository: ExpenseRepository
}

class DefaultAppContainer(context: Context) : AppContainer {

    private val appContext: Context = context.applicationContext

    override val database: AppDatabase by lazy {
        AppDatabase.getDatabase(appContext)
    }

    override val connectivityObserver: ConnectivityObserver by lazy {
        NetworkConnectivityObserver(appContext)
    }

    override val authRepository: AuthRepository by lazy {
        AuthRepository(
            FakeAuthApi(database.userDao()),
            KeystoreSessionStorage(appContext)
        )
    }

    override val userRepository: UserRepository by lazy {
        UserRepository(database.userDao())
    }

    override val groupRepository: GroupRepository by lazy {
        GroupRepository(database.groupDao(), appContext)
    }

    override val expenseRepository: ExpenseRepository by lazy {
        ExpenseRepository(database.expenseDao(), appContext)
    }
}