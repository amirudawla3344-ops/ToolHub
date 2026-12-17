package com.toolhub.model

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
@Entity(tableName = "tools")
data class Tool(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String,
    val githubUrl: String,
    val repoOwner: String,
    val repoName: String,
    val category: ToolCategory,
    val requiresRoot: Boolean,
    val installCommand: String,
    val runCommand: String,
    val language: String,
    val stars: Int,
    val lastUpdated: String,
    val tags: List<String>,
    val isInstalled: Boolean = false,
    val installPath: String = "",
    val isDownloaded: Boolean = false,
    val isFavorite: Boolean = false,
    val whatItDoes: String = "",
    val isReady: Boolean = false,
    val botNote: String = ""
) : Parcelable {
    val rootStatus: String
        get() = if (requiresRoot) "Root Wala Hai" else "Unroot Wala Hai"

    val shortDescription: String
        get() = if (description.length > 100) "${description.take(100)}..." else description
}

@Serializable
enum class ToolCategory {
    NETWORK,
    WEBSITE,
    SECURITY,
    SYSTEM,
    DEVELOPMENT,
    OTHER
}

@Serializable
data class GitHubRepo(
    val id: Long,
    val name: String,
    val fullName: String,
    val description: String?,
    val htmlUrl: String,
    val language: String?,
    val stargazersCount: Int,
    val updatedAt: String,
    val topics: List<String>,
    val owner: GitHubOwner
)

@Serializable
data class GitHubOwner(
    val login: String,
    val avatarUrl: String
)

@Serializable
data class GitHubSearchResponse(
    val totalCount: Int,
    val items: List<GitHubRepo>
)

@Serializable
data class GitHubFileContent(
    val name: String,
    val path: String,
    val content: String,
    val encoding: String,
    val size: Long
)

@Serializable
data class GitHubDirectoryContent(
    val name: String,
    val path: String,
    val type: String,
    val size: Long
)