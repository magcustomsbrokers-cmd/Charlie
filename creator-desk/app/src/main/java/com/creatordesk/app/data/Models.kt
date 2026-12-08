package com.creatordesk.app.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Platform(val label: String) {
    YOUTUBE("YouTube"),
    SHORTS("Shorts"),
    TIKTOK("TikTok"),
    INSTAGRAM("Instagram"),
    X("X"),
    LINKEDIN("LinkedIn"),
    PODCAST("Podcast"),
    BLOG("Blog"),
    OTHER("Other"),
}

enum class IdeaStatus(val label: String) {
    IDEA("Idea"),
    SCRIPTING("Scripting"),
    FILMING("Filming"),
    EDITING("Editing"),
    READY("Ready"),
    PUBLISHED("Published"),
}

enum class HookStyle(val label: String, val templates: List<String>) {
    QUESTION(
        "Question",
        listOf("What if I told you ___?", "Have you ever wondered why ___?", "Why does nobody talk about ___?"),
    ),
    BOLD_CLAIM(
        "Bold claim",
        listOf("This one change ___.", "___ is the most underrated ___ right now.", "Stop doing ___. Do this instead."),
    ),
    STORY(
        "Story",
        listOf("Last week I ___, and it changed everything.", "I almost quit ___ until ___.", "Here's what happened when I ___."),
    ),
    STAT(
        "Stat",
        listOf("___% of people get this wrong.", "It took me ___ years to learn this.", "Only 1 in ___ people know ___."),
    ),
    HOW_TO(
        "How-to",
        listOf("How to ___ in under ___ minutes.", "3 steps to ___ without ___.", "The easiest way to ___."),
    ),
    CONTRARIAN(
        "Contrarian",
        listOf("Unpopular opinion: ___.", "Everyone says ___. They're wrong.", "You don't need ___ to ___."),
    ),
}

@Entity(tableName = "ideas")
data class Idea(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val platform: Platform = Platform.YOUTUBE,
    val status: IdeaStatus = IdeaStatus.IDEA,
    val tags: String = "",
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun tagList(): List<String> = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(
    tableName = "hooks",
    foreignKeys = [
        ForeignKey(
            entity = Idea::class,
            parentColumns = ["id"],
            childColumns = ["ideaId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("ideaId")],
)
data class Hook(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val style: HookStyle = HookStyle.QUESTION,
    val ideaId: Long? = null,
    val favorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "posts",
    foreignKeys = [
        ForeignKey(
            entity = Idea::class,
            parentColumns = ["id"],
            childColumns = ["ideaId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("ideaId"), Index("scheduledAt")],
)
data class ScheduledPost(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val platform: Platform = Platform.YOUTUBE,
    val scheduledAt: Long,
    val ideaId: Long? = null,
    val notes: String = "",
    val posted: Boolean = false,
    val postedAt: Long? = null,
)

data class HookWithIdea(
    @Embedded val hook: Hook,
    @ColumnInfo(name = "ideaTitle") val ideaTitle: String?,
)
