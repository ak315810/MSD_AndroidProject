package com.androidproject.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GroupDao {

    //Reactive reads for Compose UI (Lecture 9: Observable State)

    @Query("SELECT * FROM groups ORDER BY createdAt DESC")
    fun observeGroups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups WHERE id = :groupId")
    fun observeGroup(groupId: String): Flow<GroupEntity?>

    @Query("SELECT * FROM groups WHERE id = :groupId")
    suspend fun getGroupOnce(groupId: String): GroupEntity?

    @Query("SELECT * FROM group_members WHERE groupId = :groupId ORDER BY addedAt ASC")
    fun observeMembers(groupId: String): Flow<List<MemberEntity>>

    @Query("SELECT * FROM group_members")
    fun observeAllMembers(): Flow<List<MemberEntity>>

    //Writes & Sync status updates (Lecture 10: Coroutines / suspend) 

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: GroupEntity)

    @Query("DELETE FROM groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: String)

    @Query("UPDATE groups SET syncStatus = :newStatus WHERE id = :groupId")
    suspend fun updateGroupSyncStatus(groupId: String, newStatus: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: MemberEntity)

    // IGNORE keeps registered accounts untouched, only unknown ids get a name-only user row
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUserIfMissing(user: UserEntity)

    @Query("DELETE FROM group_members WHERE groupId = :groupId AND userId = :userId")
    suspend fun deleteMember(groupId: String, userId: String)

    @Query("UPDATE group_members SET syncStatus = :newStatus WHERE groupId = :groupId AND userId = :userId")
    suspend fun updateMemberSyncStatus(groupId: String, userId: String, newStatus: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutbox(outbox: OutboxEntity)

    //Atomic Local-First + Outbox transactions 

    @Transaction
    suspend fun createGroupWithCreatorAndOutbox(
        group: GroupEntity,
        creatorMember: MemberEntity?,
        groupOutbox: OutboxEntity,
        memberOutbox: OutboxEntity?
    ) {
        insertGroup(group)
        insertOutbox(groupOutbox)
        if (creatorMember != null && memberOutbox != null) {
            insertUserIfMissing(UserEntity(id = creatorMember.userId, name = creatorMember.displayName))
            insertMember(creatorMember)
            insertOutbox(memberOutbox)
        }
    }

    @Transaction
    suspend fun upsertGroupWithOutbox(group: GroupEntity, outbox: OutboxEntity) {
        insertGroup(group)
        insertOutbox(outbox)
    }

    @Transaction
    suspend fun deleteGroupWithOutbox(groupId: String, outbox: OutboxEntity) {
        deleteGroupById(groupId)
        insertOutbox(outbox)
    }

    @Transaction
    suspend fun insertMemberWithOutbox(member: MemberEntity, outbox: OutboxEntity) {
        insertUserIfMissing(UserEntity(id = member.userId, name = member.displayName))
        insertMember(member)
        insertOutbox(outbox)
    }

    @Transaction
    suspend fun deleteMemberWithOutbox(groupId: String, userId: String, outbox: OutboxEntity) {
        deleteMember(groupId, userId)
        insertOutbox(outbox)
    }
}