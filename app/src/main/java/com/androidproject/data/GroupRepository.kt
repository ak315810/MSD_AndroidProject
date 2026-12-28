package com.androidproject.data

import android.content.Context
import com.androidproject.data.local.GroupDao
import com.androidproject.data.local.GroupEntity
import com.androidproject.data.local.MemberEntity
import com.androidproject.data.local.OutboxEntity
import com.androidproject.data.sync.SyncWorker
import com.androidproject.domain.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

data class GroupWithMemberCount(
    val group: GroupEntity,
    val memberCount: Int
)

class GroupRepository(
    private val groupDao: GroupDao,
    private val context: Context
) {

    // Reactive reads (< 500ms, NFR-K1)
    fun observeGroups(): Flow<List<GroupEntity>> = groupDao.observeGroups()

    // Ready-to-use stream for MyGroupsScreen (S5) showing group info + member count
    fun observeGroupsWithMemberCount(): Flow<List<GroupWithMemberCount>> {
        return combine(
            groupDao.observeGroups(),
            groupDao.observeAllMembers()
        ) { groups, allMembers ->
            val countsByGroup = allMembers.groupingBy { it.groupId }.eachCount()
            groups.map { group ->
                GroupWithMemberCount(
                    group = group,
                    memberCount = countsByGroup[group.id] ?: 0
                )
            }
        }
    }

    fun observeGroup(groupId: String): Flow<GroupEntity?> = groupDao.observeGroup(groupId)

    fun observeMembers(groupId: String): Flow<List<MemberEntity>> = groupDao.observeMembers(groupId)

    // Local-first group creation (S8) + optional creator membership in one transaction
    suspend fun createGroup(
        name: String,
        description: String = "",
        creator: User? = null
    ): GroupEntity {
        val groupId = UUID.randomUUID().toString()
        val group = GroupEntity(
            id = groupId,
            name = name.trim(),
            description = description.trim(),
            syncStatus = "PENDING"
        )
        val groupOutbox = OutboxEntity(
            entityType = OutboxEntity.TYPE_GROUP,
            entityId = groupId,
            action = OutboxEntity.ACTION_UPSERT
        )

        val creatorMember = creator?.let {
            MemberEntity(
                groupId = groupId,
                userId = it.id,
                displayName = it.name,
                syncStatus = "PENDING"
            )
        }
        val memberOutbox = creator?.let {
            OutboxEntity(
                entityType = OutboxEntity.TYPE_MEMBER,
                entityId = SyncWorker.memberOutboxId(groupId, it.id),
                action = OutboxEntity.ACTION_UPSERT
            )
        }

        groupDao.createGroupWithCreatorAndOutbox(group, creatorMember, groupOutbox, memberOutbox)
        SyncWorker.enqueue(context)
        return group
    }

    // Local-first group edit (S11)
    suspend fun updateGroup(groupId: String, name: String, description: String) {
        val existing = groupDao.getGroupOnce(groupId)
        val updated = GroupEntity(
            id = groupId,
            name = name.trim(),
            description = description.trim(),
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            syncStatus = "PENDING"
        )
        val outbox = OutboxEntity(
            entityType = OutboxEntity.TYPE_GROUP,
            entityId = groupId,
            action = OutboxEntity.ACTION_UPSERT
        )
        groupDao.upsertGroupWithOutbox(updated, outbox)
        SyncWorker.enqueue(context)
    }

    // Local-first group deletion (S11) — cascades to group_members automatically
    suspend fun deleteGroup(groupId: String) {
        val outbox = OutboxEntity(
            entityType = OutboxEntity.TYPE_GROUP,
            entityId = groupId,
            action = OutboxEntity.ACTION_DELETE
        )
        groupDao.deleteGroupWithOutbox(groupId, outbox)
        SyncWorker.enqueue(context)
    }

    // Local-first add member (S11)
    suspend fun addMember(
        groupId: String,
        displayName: String,
        userId: String = UUID.randomUUID().toString()
    ): MemberEntity {
        val member = MemberEntity(
            groupId = groupId,
            userId = userId,
            displayName = displayName.trim(),
            syncStatus = "PENDING"
        )
        val outbox = OutboxEntity(
            entityType = OutboxEntity.TYPE_MEMBER,
            entityId = SyncWorker.memberOutboxId(groupId, userId),
            action = OutboxEntity.ACTION_UPSERT
        )
        groupDao.insertMemberWithOutbox(member, outbox)
        SyncWorker.enqueue(context)
        return member
    }

    // Local-first remove member (S11)
    suspend fun removeMember(groupId: String, userId: String) {
        val outbox = OutboxEntity(
            entityType = OutboxEntity.TYPE_MEMBER,
            entityId = SyncWorker.memberOutboxId(groupId, userId),
            action = OutboxEntity.ACTION_DELETE
        )
        groupDao.deleteMemberWithOutbox(groupId, userId, outbox)
        SyncWorker.enqueue(context)
    }
}