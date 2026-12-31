package com.androidproject.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var userDao: UserDao
    private lateinit var groupDao: GroupDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java
        ).build()
        userDao = db.userDao()
        groupDao = db.groupDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun findByEmailAndToken() = runBlocking {
        userDao.insert(UserEntity("u1", "Anna", email = "anna@student.sdu.dk", sessionTokenHash = "abc"))

        assertEquals("u1", userDao.findByEmail("anna@student.sdu.dk")?.id)
        assertEquals("u1", userDao.findBySessionToken("abc")?.id)
        assertNull(userDao.findBySessionToken("other"))
    }

    @Test
    fun addingMemberByName_createsUserRow() = runBlocking {
        groupDao.insertGroup(GroupEntity("g1", "Trip"))
        groupDao.insertMemberWithOutbox(
            MemberEntity(groupId = "g1", userId = "m1", displayName = "Ole"),
            OutboxEntity(OutboxEntity.TYPE_MEMBER, "g1|m1")
        )

        val user = userDao.findById("m1")
        assertNotNull(user)
        assertEquals("Ole", user?.name)
        assertNull(user?.email)
    }

    @Test
    fun addingRegisteredUser_keepsTheAccount() = runBlocking {
        userDao.insert(UserEntity("u1", "Anna", email = "anna@student.sdu.dk", passwordHash = "h"))
        groupDao.insertGroup(GroupEntity("g1", "Trip"))
        groupDao.insertMemberWithOutbox(
            MemberEntity(groupId = "g1", userId = "u1", displayName = "Anna"),
            OutboxEntity(OutboxEntity.TYPE_MEMBER, "g1|u1")
        )

        assertEquals("h", userDao.findById("u1")?.passwordHash)
    }

    @Test
    fun rename_updatesGroupMembers() = runBlocking {
        userDao.insert(UserEntity("u1", "Anna", email = "anna@student.sdu.dk"))
        groupDao.insertGroup(GroupEntity("g1", "Trip"))
        groupDao.insertMember(MemberEntity(groupId = "g1", userId = "u1", displayName = "Anna"))

        userDao.updateWithMemberNames(userDao.findById("u1")!!.copy(name = "Anna J."))

        assertEquals("Anna J.", groupDao.observeMembers("g1").first().single().displayName)
    }
}
