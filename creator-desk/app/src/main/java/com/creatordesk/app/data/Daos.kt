package com.creatordesk.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IdeaDao {
    @Query("SELECT * FROM ideas ORDER BY pinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<Idea>>

    @Query("SELECT * FROM ideas WHERE id = :id")
    suspend fun get(id: Long): Idea?

    @Query(
        "SELECT * FROM ideas WHERE title LIKE '%' || :q || '%' OR notes LIKE '%' || :q || '%' " +
            "OR tags LIKE '%' || :q || '%' ORDER BY updatedAt DESC",
    )
    fun search(q: String): Flow<List<Idea>>

    @Insert
    suspend fun insert(idea: Idea): Long

    @Update
    suspend fun update(idea: Idea)

    @Delete
    suspend fun delete(idea: Idea)

    @Query("UPDATE ideas SET status = :status, updatedAt = :now WHERE id = :id")
    suspend fun setStatus(id: Long, status: String, now: Long)
}

@Dao
interface HookDao {
    @Query(
        "SELECT hooks.*, ideas.title AS ideaTitle FROM hooks LEFT JOIN ideas ON hooks.ideaId = ideas.id " +
            "ORDER BY hooks.favorite DESC, hooks.createdAt DESC",
    )
    fun observeAll(): Flow<List<HookWithIdea>>

    @Query("SELECT * FROM hooks WHERE ideaId = :ideaId ORDER BY favorite DESC, createdAt DESC")
    fun observeForIdea(ideaId: Long): Flow<List<Hook>>

    @Query("SELECT COUNT(*) FROM hooks")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM hooks WHERE id = :id")
    suspend fun get(id: Long): Hook?

    @Query(
        "SELECT hooks.*, ideas.title AS ideaTitle FROM hooks LEFT JOIN ideas ON hooks.ideaId = ideas.id " +
            "WHERE hooks.text LIKE '%' || :q || '%' ORDER BY hooks.createdAt DESC",
    )
    fun search(q: String): Flow<List<HookWithIdea>>

    @Insert
    suspend fun insert(hook: Hook): Long

    @Update
    suspend fun update(hook: Hook)

    @Delete
    suspend fun delete(hook: Hook)
}

@Dao
interface PostDao {
    @Query("SELECT * FROM posts ORDER BY scheduledAt ASC")
    fun observeAll(): Flow<List<ScheduledPost>>

    @Query("SELECT * FROM posts WHERE ideaId = :ideaId ORDER BY scheduledAt ASC")
    fun observeForIdea(ideaId: Long): Flow<List<ScheduledPost>>

    @Query("SELECT * FROM posts WHERE id = :id")
    suspend fun get(id: Long): ScheduledPost?

    @Query(
        "SELECT * FROM posts WHERE title LIKE '%' || :q || '%' OR notes LIKE '%' || :q || '%' " +
            "ORDER BY scheduledAt DESC",
    )
    fun search(q: String): Flow<List<ScheduledPost>>

    @Insert
    suspend fun insert(post: ScheduledPost): Long

    @Update
    suspend fun update(post: ScheduledPost)

    @Delete
    suspend fun delete(post: ScheduledPost)
}
