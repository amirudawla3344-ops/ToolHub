package com.toolhub.ai

import com.toolhub.model.Tool
import com.toolhub.model.ToolCategory
import com.toolhub.network.GitHubApiService
import dagger.hilt.android.scopes.ViewModelScoped
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@ViewModelScoped
class AiBrainService @Inject constructor(
    private val gitHubApiService: GitHubApiService
) {

    private val toolCache = mutableMapOf<String, List<Tool>>()
    private val searchKeywords = mapOf(
        "net" to listOf("network", "net", "wifi", "port", "scan", "sniff", "packet", "traffic", "monitor", "bandwidth", "speedtest", "ping", "traceroute", "dns", "ip", "subnet", "vlan", "firewall", "proxy", "vpn", "ssh", "telnet", "ftp", "http", "https", "tcp", "udp"),
        "website" to listOf("web", "site", "crawl", "scrap", "spider", "html", "css", "js", "javascript", "api", "rest", "graphql", "selenium", "puppeteer", "playwright", "beautifulsoup", "requests", "urllib", "httpie", "postman", "insomnia", "hoppscotch"),
        "security" to listOf("security", "hack", "pentest", "vuln", "exploit", "payload", "shell", "metasploit", "nmap", "burp", "zap", "sqlmap", "hydra", "john", "hashcat", "aircrack", "wifite", "reaver", "bully", "pixiewps"),
        "system" to listOf("system", "sysadmin", "admin", "server", "linux", "ubuntu", "debian", "centos", "fedora", "arch", "docker", "kubernetes", "k8s", "ansible", "terraform", "prometheus", "grafana", "nginx", "apache"),
        "development" to listOf("dev", "code", "git", "github", "gitlab", "ci", "cd", "pipeline", "build", "test", "lint", "format", "debug", "profile", "benchmark", "ide", "editor", "vscode", "vim", "neovim"),
        "unrooted" to listOf("unroot", "no root", "without root", "bina root", "termux", "android", "userland", "proot", "no sudo", "non-root", "user-space")
    )

    fun processQuery(query: String): AiResponse {
        val lowerQuery = query.lowercase().trim()

        return when {
            lowerQuery.contains("show") && lowerQuery.contains("tool") -> {
                val count = extractNumber(query) ?: 300
                val category = extractCategory(query)
                val onlyUnrooted = lowerQuery.contains("unroot") || lowerQuery.contains("bina root") || lowerQuery.contains("no root")
                AiResponse.SearchTools(count, category, onlyUnrooted)
            }
            lowerQuery.contains("only") || lowerQuery.contains("filter") -> {
                val category = extractCategory(query)
                val onlyUnrooted = lowerQuery.contains("unroot") || lowerQuery.contains("bina root") || lowerQuery.contains("no root")
                AiResponse.FilterTools(category, onlyUnrooted)
            }
            lowerQuery.contains("code") || lowerQuery.contains("get code") -> {
                val toolName = extractToolName(query)
                AiResponse.GetCode(toolName)
            }
            lowerQuery.contains("run") || lowerQuery.contains("install") -> {
                val toolName = extractToolName(query)
                AiResponse.RunTool(toolName)
            }
            else -> AiResponse.Chat(query)
        }
    }

    private fun extractNumber(query: String): Int? {
        val regex = "\\d+".toRegex()
        val match = regex.find(query)
        return match?.value?.toIntOrNull()
    }

    private fun extractCategory(query: String): ToolCategory? {
        val lowerQuery = query.lowercase()
        return when {
            searchKeywords["net"]?.any { lowerQuery.contains(it) } == true -> ToolCategory.NETWORK
            searchKeywords["website"]?.any { lowerQuery.contains(it) } == true -> ToolCategory.WEBSITE
            searchKeywords["security"]?.any { lowerQuery.contains(it) } == true -> ToolCategory.SECURITY
            searchKeywords["system"]?.any { lowerQuery.contains(it) } == true -> ToolCategory.SYSTEM
            searchKeywords["development"]?.any { lowerQuery.contains(it) } == true -> ToolCategory.DEVELOPMENT
            else -> null
        }
    }

    private fun extractToolName(query: String): String {
        val lowerQuery = query.lowercase()
        val keywords = listOf("show", "me", "get", "code", "run", "install", "for", "of", "the", "a", "an", "tool", "tools", "only", "filter", "search", "find", "unroot", "unrooted", "bina", "root", "no")
        var name = lowerQuery
        keywords.forEach { name = name.replace(it, "") }
        return name.trim()
    }

    suspend fun searchTools(count: Int, category: ToolCategory?, onlyUnrooted: Boolean = false): List<Tool> {
        val cacheKey = "tools_${count}_${category?.name ?: "all"}_unrooted${onlyUnrooted}"
        if (toolCache.containsKey(cacheKey)) {
            return toolCache[cacheKey]!!
        }

        val tools = mutableListOf<Tool>()
        var page = 1
        val perPage = 100
        val maxPages = if (count > 1000) 50 else 20

        while (tools.size < count && page <= maxPages) {
            val queries = buildSearchQueries(category, onlyUnrooted)
            
            for (query in queries) {
                if (tools.size >= count) break
                
                try {
                    val response = gitHubApiService.searchRepositories(query, page = page, perPage = perPage)
                    val newTools = response.items
                        .map { repo -> convertToTool(repo, category) }
                        .filter { tool -> !onlyUnrooted || !tool.requiresRoot }
                        .filter { tool -> !tools.any { t -> t.id == tool.id } }
                    
                    tools.addAll(newTools)
                    if (newTools.size < perPage) break
                } catch (e: Exception) {
                    break
                }
            }
            page++
        }

        val result = tools.take(count)
        toolCache[cacheKey] = result
        return result
    }

    private fun buildSearchQueries(category: ToolCategory?, onlyUnrooted: Boolean): List<String> {
        val baseQueries = mutableListOf(
            "topic:tool stars:>5",
            "topic:cli stars:>5",
            "topic:terminal stars:>5",
            "topic:command-line stars:>5",
            "topic:utility stars:>5",
            "topic:termux stars:>5",
            "topic:android stars:>5",
            "topic:proot stars:>5",
            "topic:userland stars:>5"
        )

        val unrootedQueries = if (onlyUnrooted) listOf(
            "termux NOT root NOT sudo NOT capability",
            "android NOT root NOT sudo",
            "proot NOT root",
            "userland NOT root",
            "no-root NOT sudo",
            "bina-root NOT capability"
        ) else emptyList()

        val categoryQueries = when (category) {
            ToolCategory.NETWORK -> listOf(
                "topic:network stars:>5",
                "topic:networking stars:>5",
                "topic:wifi stars:>5",
                "topic:port-scanner stars:>5",
                "topic:packet stars:>5",
                "topic:sniffer stars:>5"
            )
            ToolCategory.WEBSITE -> listOf(
                "topic:web stars:>5",
                "topic:scraper stars:>5",
                "topic:crawler stars:>5",
                "topic:api-client stars:>5",
                "topic:http stars:>5",
                "topic:rest stars:>5"
            )
            ToolCategory.SECURITY -> listOf(
                "topic:security stars:>5",
                "topic:pentest stars:>5",
                "topic:vulnerability stars:>5",
                "topic:scanner stars:>5",
                "topic:audit stars:>5"
            )
            ToolCategory.SYSTEM -> listOf(
                "topic:sysadmin stars:>5",
                "topic:devops stars:>5",
                "topic:docker stars:>5",
                "topic:kubernetes stars:>5",
                "topic:monitoring stars:>5"
            )
            ToolCategory.DEVELOPMENT -> listOf(
                "topic:development stars:>5",
                "topic:developer-tools stars:>5",
                "topic:productivity stars:>5",
                "topic:git stars:>5",
                "topic:build stars:>5"
            )
            ToolCategory.OTHER -> emptyList()
            null -> emptyList()
        }

        val allQueries = mutableListOf<String>()
        allQueries.addAll(baseQueries)
        if (onlyUnrooted) allQueries.addAll(unrootedQueries)
        allQueries.addAll(categoryQueries)
        
        return allQueries.distinct()
    }

    private fun convertToTool(repo: com.toolhub.model.GitHubRepo, category: ToolCategory?): Tool {
        val requiresRoot = detectRootRequirement(repo)
        val detectedCategory = category ?: detectCategory(repo)
        val description = generateDescription(repo, detectedCategory, requiresRoot)

        return Tool(
            id = repo.id.toString(),
            name = repo.name,
            description = description,
            githubUrl = repo.htmlUrl,
            repoOwner = repo.owner.login,
            repoName = repo.name,
            category = detectedCategory,
            requiresRoot = requiresRoot,
            installCommand = generateInstallCommand(repo),
            runCommand = generateRunCommand(repo),
            language = repo.language ?: "Unknown",
            stars = repo.stargazersCount,
            lastUpdated = repo.updatedAt,
            tags = repo.topics
        )
    }

    private fun detectRootRequirement(repo: com.toolhub.model.GitHubRepo): Boolean {
        val rootKeywords = listOf(
            "root", "sudo", "su ", "capability", "cap_net", "raw_socket", "promiscuous",
            "kernel", "module", "driver", "firmware", "hardware", "bluetooth", "wifi",
            "monitor mode", "injection", "requires root", "need root", "root access",
            "superuser", "magisk", "xposed", "busybox", "kali", "parrot"
        )
        val unrootedKeywords = listOf(
            "termux", "proot", "userland", "android", "no root", "without root",
            "bina root", "non-root", "user-space", "unprivileged", "termux-api"
        )
        
        val searchText = "${repo.name} ${repo.description ?: ""} ${repo.topics.joinToString(" ")}".lowercase()
        
        val hasRootKeywords = rootKeywords.any { searchText.contains(it) }
        val hasUnrootedKeywords = unrootedKeywords.any { searchText.contains(it) }
        
        // If explicitly mentions unrooted terms, prefer that
        if (hasUnrootedKeywords && !hasRootKeywords) return false
        if (hasRootKeywords) return true
        
        // Check language - some languages typically don't need root
        val language = repo.language?.lowercase() ?: ""
        val noRootLanguages = setOf("python", "javascript", "typescript", "go", "rust", "dart", "kotlin", "java")
        if (noRootLanguages.contains(language) && !hasRootKeywords) return false
        
        return false // Default to unrooted for safety
    }

    private fun detectCategory(repo: com.toolhub.model.GitHubRepo): ToolCategory {
        val searchText = "${repo.name} ${repo.description ?: ""} ${repo.topics.joinToString(" ")}".lowercase()

        return when {
            searchKeywords["net"]?.any { searchText.contains(it) } == true -> ToolCategory.NETWORK
            searchKeywords["website"]?.any { searchText.contains(it) } == true -> ToolCategory.WEBSITE
            searchKeywords["security"]?.any { searchText.contains(it) } == true -> ToolCategory.SECURITY
            searchKeywords["system"]?.any { searchText.contains(it) } == true -> ToolCategory.SYSTEM
            searchKeywords["development"]?.any { searchText.contains(it) } == true -> ToolCategory.DEVELOPMENT
            searchKeywords["unrooted"]?.any { searchText.contains(it) } == true -> ToolCategory.OTHER
            else -> ToolCategory.OTHER
        }
    }

    private fun generateDescription(repo: com.toolhub.model.GitHubRepo, category: ToolCategory, requiresRoot: Boolean): String {
        val desc = repo.description ?: ""
        val rootText = if (requiresRoot) "Root Wala Hai" else "Unroot Wala Hai (Bina root ke chalega)"
        val categoryText = when (category) {
            ToolCategory.NETWORK -> "Ye Network Tool Hai"
            ToolCategory.WEBSITE -> "Ye Website/Web Tool Hai"
            ToolCategory.SECURITY -> "Ye Security Tool Hai"
            ToolCategory.SYSTEM -> "Ye System Admin Tool Hai"
            ToolCategory.DEVELOPMENT -> "Ye Developer Tool Hai"
            else -> "Ye Utility Tool Hai"
        }

        if (desc.isNotBlank()) {
            return "$desc. $categoryText. $rootText."
        }
        return "$categoryText. $rootText. GitHub pe ${repo.stargazersCount} stars hain."
    }

    private fun generateInstallCommand(repo: com.toolhub.model.GitHubRepo): String {
        val language = repo.language?.lowercase() ?: ""
        val repoUrl = repo.htmlUrl
        return when (language) {
            "python" -> "pip install git+$repoUrl"
            "go", "golang" -> "go install $repoUrl@latest"
            "rust" -> "cargo install --git $repoUrl"
            "javascript", "typescript" -> "npm install -g $repoUrl"
            "bash", "shell" -> "curl -sL $repoUrl/raw/main/install.sh | bash"
            "dart" -> "dart pub global activate --source git $repoUrl"
            "kotlin", "java" -> "./gradlew installDist"
            else -> "git clone $repoUrl && cd ${repo.name} && chmod +x install.sh && ./install.sh"
        }
    }

    private fun generateRunCommand(repo: com.toolhub.model.GitHubRepo): String {
        val name = repo.name.lowercase()
        val language = repo.language?.lowercase() ?: ""
        return when (language) {
            "python" -> "python -m $name"
            "go", "golang" -> name
            "rust" -> name
            "javascript", "typescript" -> "npx $name"
            "bash", "shell" -> "./$name"
            "dart" -> name
            else -> name
        }
    }

    suspend fun searchRepositories(query: String, count: Int = 10, category: ToolCategory? = null): List<Tool> {
        return try {
            val response = gitHubApiService.searchRepositories(query, perPage = count)
            response.items.map { repo -> convertToTool(repo, category) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun findToolByName(name: String): Tool? {
        val clean = name.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .trim('/')
            .substringBefore("?")
        if (clean.isEmpty()) return null

        if (clean.contains("/")) {
            val parts = clean.split("/").filter { it.isNotBlank() }
            if (parts.size >= 2) {
                try {
                    val repo = gitHubApiService.getRepository(parts[0], parts[1])
                    return convertToTool(repo, null)
                } catch (e: Exception) {
                    // fall through to search
                }
            }
        }

        val queries = listOf("\"$clean\" in:name", "$clean in:name", clean)
        var lastError: Exception? = null
        for (query in queries) {
            try {
                val response = gitHubApiService.searchRepositories(query, perPage = 10)
                val items = response.items
                if (items.isNotEmpty()) {
                    val exact = items.firstOrNull { it.name.equals(clean, ignoreCase = true) }
                        ?: items.firstOrNull { it.name.contains(clean, ignoreCase = true) }
                        ?: items.first()
                    return convertToTool(exact, null)
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        if (lastError != null) throw lastError
        return null
    }

    suspend fun getToolCode(owner: String, repo: String): String {
        return try {
            val readme = gitHubApiService.getReadme(owner, repo)
            if (readme.encoding == "base64") {
                String(android.util.Base64.decode(readme.content, android.util.Base64.DEFAULT))
            } else {
                readme.content
            }
        } catch (e: Exception) {
            "Code fetch failed: ${e.message}"
        }
    }

    suspend fun getRepositoryFiles(owner: String, repo: String, path: String = ""): List<com.toolhub.model.GitHubDirectoryContent> {
        return try {
            gitHubApiService.getRepositoryContents(owner, repo, path)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getFileContent(owner: String, repo: String, path: String): String {
        return try {
            val file = gitHubApiService.getFileContent(owner, repo, path)
            if (file.encoding == "base64") {
                String(android.util.Base64.decode(file.content, android.util.Base64.DEFAULT))
            } else {
                file.content
            }
        } catch (e: Exception) {
            "File fetch failed: ${e.message}"
        }
    }
}

sealed class AiResponse {
    data class SearchTools(val count: Int, val category: com.toolhub.model.ToolCategory?, val onlyUnrooted: Boolean = false) : AiResponse()
    data class FilterTools(val category: com.toolhub.model.ToolCategory?, val onlyUnrooted: Boolean = false) : AiResponse()
    data class GetCode(val toolName: String) : AiResponse()
    data class RunTool(val toolName: String) : AiResponse()
    data class Chat(val message: String) : AiResponse()
}