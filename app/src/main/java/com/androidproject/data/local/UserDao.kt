package com.androidproject.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun findById(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE sessionTokenHash = :tokenHash LIMIT 1")
    suspend fun findBySessionToken(tokenHash: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY name COLLATE NOCASE")
    fun observeUsers(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity)

    @Update
    suspend fun update(user: UserEntity)

    @Query("UPDATE group_members SET displayName = :name WHERE userId = :userId")
    suspend fun updateMemberNames(userId: String, name: String)

    // Member rows keep a copy of the name, so a rename has to reach them too
    @Transaction
    suspend fun updateWithMemberNames(user: UserEntity) {
        update(user)
        updateMemberNames(user.id, user.name)
    }
}
