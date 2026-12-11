package com.androidproject.data.remote

// Fixed accounts so the app can be shown without registering first. They are created the
// first time someone logs in or registers on a fresh install.
object DemoAccounts {

    data class Account(
        val id: String,
        val name: String,
        val email: String,
        val password: String
    )

    const val PASSWORD = "password123"

    val all = listOf(
        Account("demo-1", "Demo User", "demo@student.sdu.dk", PASSWORD),
        Account("demo-2", "Anna Jensen", "anna@student.sdu.dk", PASSWORD),
        Account("demo-3", "Lars Nielsen", "lars@student.sdu.dk", PASSWORD),
        Account("demo-4", "Sofie Hansen", "sofie@student.sdu.dk", PASSWORD)
    )
}
