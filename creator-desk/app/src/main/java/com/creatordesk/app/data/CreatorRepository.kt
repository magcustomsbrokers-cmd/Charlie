package com.creatordesk.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class CreatorRepository(private val db: AppDatabase) {
    private val ideaDao = db.ideaDao()
    private val hookDao = db.hookDao()
    private val postDao = db.postDao()

    val ideas: Flow<List<Idea>> = ideaDao.observeAll()
    val hooks: Flow<List<HookWithIdea>> = hookDao.observeAll()
    val hookCount: Flow<Int> = hookDao.observeCount()
    val posts: Flow<List<ScheduledPost>> = postDao.observeAll()

    fun hooksForIdea(ideaId: Long): Flow<List<Hook>> = hookDao.observeForIdea(ideaId)
    fun postsForIdea(ideaId: Long): Flow<List<ScheduledPost>> = postDao.observeForIdea(ideaId)

    fun searchIdeas(q: String): Flow<List<Idea>> = ideaDao.search(q)
    fun searchHooks(q: String): Flow<List<HookWithIdea>> = hookDao.search(q)
    fun searchPosts(q: String): Flow<List<ScheduledPost>> = postDao.search(q)

    suspend fun getIdea(id: Long): Idea? = ideaDao.get(id)
    suspend fun getHook(id: Long): Hook? = hookDao.get(id)
    suspend fun getPost(id: Long): ScheduledPost? = postDao.get(id)

    suspend fun saveIdea(idea: Idea): Long {
        val stamped = idea.copy(updatedAt = System.currentTimeMillis())
        return if (idea.id == 0L) ideaDao.insert(stamped) else {
            ideaDao.update(stamped)
            idea.id
        }
    }

    suspend fun deleteIdea(idea: Idea) = ideaDao.delete(idea)

    suspend fun saveHook(hook: Hook): Long =
        if (hook.id == 0L) hookDao.insert(hook) else {
            hookDao.update(hook)
            hook.id
        }

    suspend fun deleteHook(hook: Hook) = hookDao.delete(hook)

    suspend fun toggleFavorite(hook: Hook) = hookDao.update(hook.copy(favorite = !hook.favorite))

    /** Saves a post. Publishing a post linked to an idea moves that idea to Published. */
    suspend fun savePost(post: ScheduledPost): Long = db.withTransaction {
        val id = if (post.id == 0L) postDao.insert(post) else {
            postDao.update(post)
            post.id
        }
        val ideaId = post.ideaId
        if (post.posted && ideaId != null) {
            ideaDao.setStatus(ideaId, IdeaStatus.PUBLISHED.name, System.currentTimeMillis())
        }
        id
    }

    suspend fun setPosted(post: ScheduledPost, posted: Boolean) {
        savePost(
            post.copy(
                posted = posted,
                postedAt = if (posted) post.postedAt ?: System.currentTimeMillis() else null,
            ),
        )
    }

    suspend fun deletePost(post: ScheduledPost) = postDao.delete(post)
}
