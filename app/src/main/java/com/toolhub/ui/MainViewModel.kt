package com.toolhub.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toolhub.ai.AiBrainService
import com.toolhub.ai.AiChatService
import com.toolhub.ai.AiResponse
import com.toolhub.ai.ApiProvider
import com.toolhub.ai.ChatTurn
import com.toolhub.ai.KaliCommands
import com.toolhub.bot.AutoFixBot
import com.toolhub.bot.LookupOutcome
import com.toolhub.data.AppSettings
import com.toolhub.data.SettingsRepository
import com.toolhub.model.BundledTools
import com.toolhub.model.ChatMessage
import com.toolhub.model.MessageType
import com.toolhub.model.TerminalLine
import com.toolhub.model.TerminalLineKind
import com.toolhub.model.Tool
import com.toolhub.model.ToolCategory
import com.toolhub.model.ToolRepository
import com.toolhub.util.TermuxManager
import com.toolhub.util.ToolDownloader
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class AddToolState {
    object Idle : AddToolState()
    object Checking : AddToolState()
    data class Found(val name: String) : AddToolState()
    data class NotFound(val message: String) : AddToolState()
    data class Failed(val message: String) : AddToolState()
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val aiBrainService: AiBrainService,
    private val aiChatService: AiChatService,
    private val toolRepository: ToolRepository,
    private val settingsRepository: SettingsRepository,
    private val termuxManager: TermuxManager,
    private val autoFixBot: AutoFixBot,
    @ApplicationContext private val application: Context
) : ViewModel() {

    val botStatus: StateFlow<String> = autoFixBot.status

    private val _addToolState = MutableStateFlow<AddToolState>(AddToolState.Idle)
    val addToolState = _addToolState.asStateFlow()

    fun resetAddToolState() {
        _addToolState.value = AddToolState.Idle
    }

    private val _toolList = MutableStateFlow<List<Tool>>(emptyList())
    val toolList = _toolList.asStateFlow()

    private val _downloadedTools = MutableStateFlow<List<Tool>>(emptyList())
    val downloadedTools = _downloadedTools.asStateFlow()

    private val _favoriteTools = MutableStateFlow<List<Tool>>(emptyList())
    val favoriteTools = _favoriteTools.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _statusMessage = MutableStateFlow("")
    val statusMessage = _statusMessage.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsRepository.settings

    private var terminalLineId = 0L

    private val _terminalLines = MutableStateFlow<List<TerminalLine>>(initialTerminalLines())
    val terminalLines = _terminalLines.asStateFlow()

    private val _terminalRunning = MutableStateFlow(false)
    val terminalRunning = _terminalRunning.asStateFlow()

    private val _openTerminalSignal = MutableStateFlow(0)
    val openTerminalSignal = _openTerminalSignal.asStateFlow()

    private val _suggestedCommand = MutableStateFlow<String?>(null)
    val suggestedCommand = _suggestedCommand.asStateFlow()

    private fun nextTerminalId(): Long = ++terminalLineId

    private fun initialTerminalLines(): List<TerminalLine> = listOf(
        TerminalLine(nextTerminalId(), "NH - NetHunter Terminal (Kali style)", TerminalLineKind.INFO),
        TerminalLine(nextTerminalId(), "Termux powered • AI command assistant ready", TerminalLineKind.AI),
        TerminalLine(nextTerminalId(), "Command likho aur Run dabao, ya NH AI tab se Hindi/English me bolo.", TerminalLineKind.OUTPUT),
        TerminalLine(nextTerminalId(), "Try: pkg update | pkg install git | git clone <repo> | ls -la | clear", TerminalLineKind.OUTPUT)
    )

    private fun appendTerminalLine(text: String, kind: TerminalLineKind) {
        _terminalLines.value = _terminalLines.value + TerminalLine(nextTerminalId(), text, kind)
    }

    init {
        observeData()
        seedBundledTools()
        autoFixBot.start()
    }

    private fun seedBundledTools() {
        if (settingsRepository.isBundledSeeded()) return
        viewModelScope.launch {
            toolRepository.insertTools(BundledTools.toTools())
            settingsRepository.markBundledSeeded()
        }
    }

    private fun observeData() {
        viewModelScope.launch {
            toolRepository.getAllMessagesFlow().collect { _messages.value = it }
        }
        viewModelScope.launch {
            toolRepository.getAllToolsFlow().collect { _toolList.value = it }
        }
        viewModelScope.launch {
            toolRepository.getDownloadedToolsFlow().collect { _downloadedTools.value = it }
        }
        viewModelScope.launch {
            toolRepository.getFavoriteToolsFlow().collect { _favoriteTools.value = it }
        }
    }

    fun sendMessage(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return

        viewModelScope.launch {
            toolRepository.insertMessage(ChatMessage(content = text, isUser = true))

            val local = parseLocalAction(text)
            if (local != null) {
                performAction(local)
                return@launch
            }

            val current = settings.value
            val provider = current.selectedProvider
            val model = current.selectedModel
            val keys = if (provider != null) current.keysFor(provider) else emptyList()

            if (provider == null || model.isBlank() || keys.isEmpty()) {
                val response = aiBrainService.processQuery(text)
                handleLegacyResponse(response)
                return@launch
            }

            _isLoading.value = true
            try {
                val history = _messages.value
                    .takeLast(12)
                    .filterNot { it.isUser && it.content == text }
                    .map { ChatTurn(if (it.isUser) "user" else "assistant", it.content) }
                val reply = aiChatService.sendChat(
                    provider = provider,
                    model = model,
                    keys = keys,
                    systemPrompt = buildSystemPrompt(),
                    history = history,
                    userPrompt = text
                )
                handleAiReply(reply)
            } catch (e: Exception) {
                _error.value = e.message
                autoFixBot.reportError("AI chat", e)
                toolRepository.insertMessage(
                    ChatMessage(
                        content = "AI error: ${e.message}",
                        isUser = false,
                        messageType = MessageType.ERROR
                    )
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun buildSystemPrompt(): String = buildString {
        appendLine("You are ToolHub AI, a helpful assistant inside an Android app that manages command-line tools from GitHub.")
        appendLine("You can control the app. If the user asks to perform an app action, reply ONLY with one line in this exact format:")
        appendLine("ACTION:ADD|<tool name>")
        appendLine("ACTION:DOWNLOAD|<tool name>")
        appendLine("ACTION:RUN|<tool name>")
        appendLine("ACTION:FAVORITE|<tool name>")
        appendLine("ACTION:SEARCH|<query>")
        appendLine("ACTION:REMOVE|<tool name>")
        appendLine("If no app action is needed, reply normally and briefly in the user's language (Hindi/Hinglish/English).")
        appendLine("Current tools in list: ${_toolList.value.size}.")
    }

    private suspend fun handleAiReply(reply: String) {
        val trimmed = reply.trim()
        val actionLine = trimmed.lines().firstOrNull { it.trim().startsWith("ACTION:", ignoreCase = true) }
        if (actionLine != null) {
            val parts = actionLine.substringAfter("ACTION:", "").split("|", limit = 2)
            val verb = parts.getOrNull(0)?.trim()?.uppercase() ?: ""
            val value = parts.getOrNull(1)?.trim() ?: ""
            val local = when (verb) {
                "ADD" -> LocalAction.Add(value)
                "DOWNLOAD", "INSTALL" -> LocalAction.Download(value)
                "RUN" -> LocalAction.Run(value)
                "FAVORITE" -> LocalAction.Favorite(value)
                "REMOVE" -> LocalAction.Remove(value)
                "SEARCH" -> LocalAction.Search(value, 50, null, false)
                else -> null
            }
            if (local != null && value.isNotBlank()) {
                performAction(local)
                return
            }
        }
        toolRepository.insertMessage(
            ChatMessage(content = trimmed.ifBlank { "..." }, isUser = false)
        )
    }

    private suspend fun handleLegacyResponse(response: AiResponse) {
        when (response) {
            is AiResponse.SearchTools -> {
                performAction(LocalAction.Search("", response.count, response.category, response.onlyUnrooted))
            }
            is AiResponse.FilterTools -> {
                val filtered = _toolList.value.filter { tool ->
                    (response.category == null || tool.category == response.category) &&
                        (!response.onlyUnrooted || !tool.requiresRoot)
                }
                toolRepository.insertMessage(
                    ChatMessage(
                        content = "Filtered: ${filtered.size} tools. Tools page pe dekho.",
                        isUser = false,
                        messageType = MessageType.TOOL_LIST,
                        relatedTools = filtered.take(20).map { it.id }
                    )
                )
            }
            is AiResponse.GetCode -> {
                val tool = findToolInDb(response.toolName)
                if (tool != null) {
                    val code = aiBrainService.getToolCode(tool.repoOwner, tool.repoName)
                    toolRepository.insertMessage(
                        ChatMessage(
                            content = "Code for ${tool.name}:\n\n$code",
                            isUser = false,
                            messageType = MessageType.TOOL_CODE,
                            relatedTools = listOf(tool.id)
                        )
                    )
                } else {
                    toolRepository.insertMessage(
                        ChatMessage(content = "Tool nahi mila: ${response.toolName}", isUser = false, messageType = MessageType.ERROR)
                    )
                }
            }
            is AiResponse.RunTool -> performAction(LocalAction.Run(response.toolName))
            is AiResponse.Chat -> {
                toolRepository.insertMessage(
                    ChatMessage(
                        content = "Sawal samajh nahi aaya. AI chat ke liye Settings me Groq / Gemini / OpenRouter API key add karo. Ya try karo: \"show me 50 tools\", \"add nmap tool\", \"download yt-dlp\", \"run yt-dlp\".",
                        isUser = false
                    )
                )
            }
        }
    }

    private fun parseLocalAction(text: String): LocalAction? {
        val lower = text.lowercase().trim()

        if (lower == "list" || (lower.contains("list") && (lower.contains("downloaded") || lower.contains("favorite") || lower.contains("favourite") || lower.contains("saved")))) {
            return LocalAction.ShowList
        }

        if (lower.contains("download") || lower.contains("install")) {
            val name = nameAfter(text, listOf("download", "install", "daal", "dal"))
            if (name.isNotBlank()) return LocalAction.Download(name)
        }

        if (Regex("(^|\\s)(run|chalao|chala|start|open|baja)(\\s|$)").containsMatchIn(lower)) {
            val name = nameAfter(text, listOf("run", "chalao", "chala", "start", "open", "baja"))
            if (name.isNotBlank()) return LocalAction.Run(name)
        }

        if (lower.contains("favorite") || lower.contains("favourite") || lower.contains("save") || lower.contains("pasand")) {
            val name = nameAfter(text, listOf("favorite", "favourite", "save", "pasand"))
            if (name.isNotBlank()) return LocalAction.Favorite(name)
        }

        if (lower.contains("remove") || lower.contains("delete") || lower.contains("hatao") || lower.contains("hata")) {
            val name = nameAfter(text, listOf("remove", "delete", "hatao", "hata"))
            if (name.isNotBlank()) return LocalAction.Remove(name)
        }

        if (lower.contains("add") && (lower.contains("tool") || lower.contains("list"))) {
            val name = nameAfter(text, listOf("add"))
            if (name.isNotBlank()) return LocalAction.Add(name)
        }

        if (lower.contains("show") && (lower.contains("tool") || lower.contains("list"))) {
            val response = aiBrainService.processQuery(text)
            if (response is AiResponse.SearchTools) {
                return LocalAction.Search(text, response.count, response.category, response.onlyUnrooted)
            }
            return LocalAction.Search(text, 30, null, false)
        }

        if (lower.startsWith("only") || lower.contains("filter")) {
            return when (val response = aiBrainService.processQuery(text)) {
                is AiResponse.SearchTools -> LocalAction.Search(text, response.count, response.category, response.onlyUnrooted)
                is AiResponse.FilterTools -> LocalAction.Search(text, 50, response.category, response.onlyUnrooted)
                else -> null
            }
        }

        if (lower.contains("search") || lower.contains("find") || lower.contains("dhoond") || lower.contains("dhundh")) {
            val name = nameAfter(text, listOf("search", "find", "dhoond", "dhundh"))
            if (name.isNotBlank()) return LocalAction.Add(name)
        }

        return null
    }

    private fun nameAfter(text: String, keywords: List<String>): String {
        val lower = text.lowercase()
        var after = ""
        for (keyword in keywords) {
            val index = lower.indexOf(keyword)
            if (index >= 0) {
                after = text.substring(index + keyword.length)
                break
            }
        }
        val cleaned = cleanToolName(after)
        return if (cleaned.isNotBlank()) cleaned else cleanToolName(text)
    }

    private fun cleanToolName(raw: String): String {
        val trimmed = raw.trim().trim('"', '\'', '.', ',', '!', '?', ':', ';')
        val stop = setOf(
            "tool", "tools", "ko", "ka", "ki", "karo", "kar", "karu", "karna", "karne", "do", "please", "plz", "pls",
            "list", "me", "mein", "se", "github", "wala", "wali", "hai", "ai", "meri", "my", "new", "aur", "bhi",
            "matlab", "jaldi", "ab", "for", "the", "a", "an", "of", "to", "in", "on", "iska", "iski", "naam", "name",
            "add", "download", "install", "run", "chalao", "chala", "start", "favorite", "favourite", "save", "remove",
            "delete", "hatao", "hata", "dhoond", "dhundh", "search", "find", "show", "lao", "open", "baja", "pasand",
            "mujhe", "muje", "yaar", "bhai", "daal", "dal", "ek", "or"
        )
        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return ""
        val kept = tokens.dropWhile { it.lowercase() in stop }.dropLastWhile { it.lowercase() in stop }
        return kept.joinToString(" ").trim()
    }

    private suspend fun performAction(action: LocalAction) {
        when (action) {
            is LocalAction.Search -> searchTools(action.count, action.category, action.onlyUnrooted)
            is LocalAction.Add -> addToolByName(action.name)
            is LocalAction.Download -> downloadByName(action.name)
            is LocalAction.Run -> runByName(action.name)
            is LocalAction.Favorite -> toggleFavoriteByName(action.name)
            is LocalAction.Remove -> removeToolByName(action.name)
            LocalAction.ShowList -> handleShowList()
        }
    }

    private suspend fun searchTools(count: Int, category: ToolCategory?, onlyUnrooted: Boolean) {
        _isLoading.value = true
        try {
            val safeCount = count.coerceIn(1, 100)
            val tools = withContext(Dispatchers.IO) {
                aiBrainService.searchTools(safeCount, category, onlyUnrooted)
            }
            toolRepository.insertTools(tools)
            toolRepository.insertMessage(
                ChatMessage(
                    content = "Mil gaye ${tools.size} tools. Tools page pe download kar sakte ho.",
                    isUser = false,
                    messageType = MessageType.TOOL_LIST,
                    relatedTools = tools.take(20).map { it.id }
                )
            )
        } catch (e: Exception) {
            _error.value = e.message
            toolRepository.insertMessage(
                ChatMessage(content = "Search failed: ${e.message}", isUser = false, messageType = MessageType.ERROR)
            )
        } finally {
            _isLoading.value = false
        }
    }

    private suspend fun addToolByName(name: String) {
        addToolManual(name, "", "")
    }

    private suspend fun addToolManual(rawName: String, description: String, whatItDoes: String) {
        val name = rawName.trim()
        if (name.isEmpty()) return
        _isLoading.value = true
        _error.value = null
        _addToolState.value = AddToolState.Checking
        _statusMessage.value = "Bot GitHub pe '$name' check kar raha hai..."
        try {
            when (val outcome = autoFixBot.lookupTool(name)) {
                is LookupOutcome.Found -> {
                    val found = outcome.tool
                    val finalDescription = description.trim().ifBlank { found.description }
                    val finalPurpose = whatItDoes.trim()
                    val tool = found.copy(
                        description = finalDescription,
                        whatItDoes = finalPurpose
                    )
                    toolRepository.insertTool(tool)
                    _statusMessage.value = "${tool.name} list me add ho gaya — ab Download dabao"
                    _addToolState.value = AddToolState.Found(tool.name)
                    toolRepository.insertMessage(
                        ChatMessage(
                            content = "'${tool.name}' tool list me add ho gaya. Ab Download dabao. Kaam: ${tool.whatItDoes.ifBlank { tool.shortDescription }}",
                            isUser = false,
                            messageType = MessageType.TOOL_LIST,
                            relatedTools = listOf(tool.id)
                        )
                    )
                }
                is LookupOutcome.NotFound -> {
                    _error.value = outcome.message
                    _statusMessage.value = outcome.message
                    _addToolState.value = AddToolState.NotFound(outcome.message)
                    toolRepository.insertMessage(
                        ChatMessage(content = "Bot: ${outcome.message}", isUser = false, messageType = MessageType.ERROR)
                    )
                }
                is LookupOutcome.Failed -> {
                    _error.value = outcome.message
                    _statusMessage.value = outcome.message
                    _addToolState.value = AddToolState.Failed(outcome.message)
                    autoFixBot.reportError("Add tool", outcome.message)
                    toolRepository.insertMessage(
                        ChatMessage(content = "Bot: ${outcome.message}", isUser = false, messageType = MessageType.ERROR)
                    )
                }
            }
        } catch (e: Exception) {
            val msg = githubErrorMessage(e)
            _error.value = msg
            _statusMessage.value = msg
            _addToolState.value = AddToolState.Failed(msg)
            autoFixBot.reportError("Add tool", e)
            toolRepository.insertMessage(
                ChatMessage(content = "Add failed: $msg", isUser = false, messageType = MessageType.ERROR)
            )
        } finally {
            _isLoading.value = false
        }
    }

    private fun githubErrorMessage(e: Exception): String {
        val raw = e.message ?: "Unknown error"
        return when {
            raw.contains("403") || raw.contains("rate limit", ignoreCase = true) ->
                "GitHub rate limit ho gaya. 1 minute baad Add dabao, ya owner/repo (jaise BurntSushi/ripgrep) likho."
            raw.contains("404") -> "GitHub pe ye tool nahi mila."
            raw.contains("Unable to resolve host", ignoreCase = true) ->
                "Internet connection check karo."
            else -> raw
        }
    }

    private suspend fun downloadByName(name: String) {
        val existing = findToolInDb(name)
        val tool: Tool? = if (existing != null) {
            existing
        } else {
            _isLoading.value = true
            _statusMessage.value = "Bot GitHub pe '$name' check kar raha hai..."
            val found = try {
                when (val outcome = autoFixBot.lookupTool(name)) {
                    is LookupOutcome.Found -> outcome.tool
                    is LookupOutcome.NotFound -> {
                        _error.value = "Ye tool mojood nahi hai"
                        _statusMessage.value = outcome.message
                        null
                    }
                    is LookupOutcome.Failed -> {
                        _error.value = outcome.message
                        _statusMessage.value = outcome.message
                        null
                    }
                }
            } finally {
                _isLoading.value = false
            }
            if (found != null) {
                toolRepository.insertTool(found)
                found
            } else null
        }

        if (tool == null) {
            _statusMessage.value = "'$name' nahi mila"
            toolRepository.insertMessage(
                ChatMessage(content = "Tool '$name' list me nahi hai aur GitHub pe bhi nahi mila. Pehle sahi naam se Add karo.", isUser = false, messageType = MessageType.ERROR)
            )
            return
        }
        downloadToolInternal(tool)
    }

    private suspend fun downloadToolInternal(tool: Tool) {
        _isLoading.value = true
        _statusMessage.value = "Downloading ${tool.name} from GitHub..."
        try {
            val dest = autoFixBot.toolDir(tool)
            val result = ToolDownloader.downloadRepo(tool.repoOwner, tool.repoName, dest)
            if (result.startsWith("Downloaded")) {
                val downloaded = tool.copy(isDownloaded = true, isInstalled = true, installPath = dest.absolutePath)
                toolRepository.updateTool(downloaded)
                _statusMessage.value = "${tool.name} download ho gaya — bot missing cheezein complete kar raha hai..."
                val readyTool = autoFixBot.scanAndRepair(downloaded, allowInstall = true)
                _statusMessage.value = if (readyTool.isReady) {
                    "${tool.name} ready hai — Run dabao"
                } else {
                    "${tool.name} download ho gaya; bot note: ${readyTool.botNote}"
                }
                toolRepository.insertMessage(
                    ChatMessage(
                        content = "${tool.name} GitHub se download ho gaya. Bot: ${readyTool.botNote}",
                        isUser = false,
                        messageType = MessageType.TOOL_INSTALL,
                        relatedTools = listOf(tool.id)
                    )
                )
            } else {
                _error.value = result
                _statusMessage.value = result
                autoFixBot.reportError("Download ${tool.name}", result)
                toolRepository.insertMessage(
                    ChatMessage(content = "${tool.name} download failed: $result", isUser = false, messageType = MessageType.ERROR)
                )
            }
        } catch (e: Exception) {
            _error.value = e.message
            _statusMessage.value = e.message ?: "Download failed"
            autoFixBot.reportError("Download ${tool.name}", e)
            toolRepository.insertMessage(
                ChatMessage(content = "${tool.name} download failed: ${e.message}", isUser = false, messageType = MessageType.ERROR)
            )
        } finally {
            _isLoading.value = false
        }
    }

    private suspend fun runByName(name: String) {
        val tool = findToolInDb(name)
        if (tool == null) {
            toolRepository.insertMessage(
                ChatMessage(content = "Tool '$name' list me nahi mila. Pehle bolo 'add $name tool'.", isUser = false, messageType = MessageType.ERROR)
            )
            return
        }
        if (!tool.isDownloaded) {
            toolRepository.insertMessage(
                ChatMessage(
                    content = "${tool.name} abhi download nahi hua. Bolo 'download ${tool.name}' ya Tools page se Download dabao.",
                    isUser = false,
                    messageType = MessageType.ERROR
                )
            )
            return
        }
        runToolInternal(tool)
    }

    private suspend fun runToolInternal(tool: Tool) {
        _isLoading.value = true
        _statusMessage.value = "Bot ${tool.name} ko run ke liye tayar kar raha hai..."
        val dir = autoFixBot.toolDir(tool)
        val runLine = "cd \"${dir.absolutePath}\" && ${tool.runCommand.ifBlank { tool.repoName }}"
        appendTerminalLine("root@nethunter:~# $runLine", TerminalLineKind.COMMAND)
        _openTerminalSignal.value = _openTerminalSignal.value + 1
        _terminalRunning.value = true
        try {
            val outcome = autoFixBot.runWithRepair(tool)
            appendTerminalLine(
                outcome.output.trim().ifBlank { "(no output)" },
                if (outcome.success) TerminalLineKind.OUTPUT else TerminalLineKind.ERROR
            )
            if (outcome.tool.botNote.isNotBlank()) {
                appendTerminalLine("Bot: ${outcome.tool.botNote}", TerminalLineKind.INFO)
            }
            _statusMessage.value = if (outcome.success) {
                "${tool.name}: ${outcome.output.lineSequence().firstOrNull { it.isNotBlank() }?.take(140).orEmpty()}"
            } else {
                "${tool.name} run issue — Bot: ${outcome.tool.botNote}"
            }
            toolRepository.insertMessage(
                ChatMessage(
                    content = if (outcome.success) {
                        "${tool.name} run:\n${outcome.output}\n\nBot: ${outcome.tool.botNote}"
                    } else {
                        "${tool.name} run failed.\n${outcome.output}\n\nBot ne fix try kiya: ${outcome.tool.botNote}"
                    },
                    isUser = false,
                    messageType = if (outcome.success) MessageType.TOOL_RUN else MessageType.ERROR,
                    relatedTools = listOf(tool.id)
                )
            )
            if (!outcome.success) {
                _error.value = outcome.tool.botNote.ifBlank { "Tool run nahi hua" }
            }
        } catch (e: Exception) {
            _error.value = e.message
            appendTerminalLine("${tool.name} run failed: ${e.message}", TerminalLineKind.ERROR)
            autoFixBot.reportError("Run ${tool.name}", e)
            toolRepository.insertMessage(
                ChatMessage(content = "${tool.name} run failed: ${e.message}", isUser = false, messageType = MessageType.ERROR)
            )
        } finally {
            _terminalRunning.value = false
            _isLoading.value = false
        }
    }

    private suspend fun toggleFavoriteByName(name: String) {
        val tool = findToolInDb(name)
        if (tool == null) {
            toolRepository.insertMessage(
                ChatMessage(content = "Tool '$name' list me nahi hai. Pehle add/search karo.", isUser = false, messageType = MessageType.ERROR)
            )
            return
        }
        toggleFavorite(tool)
        val nowFav = !tool.isFavorite
        toolRepository.insertMessage(
            ChatMessage(
                content = if (nowFav) "${tool.name} favorites me add ho gaya." else "${tool.name} favorites se hata diya.",
                isUser = false
            )
        )
    }

    private suspend fun removeToolByName(name: String) {
        val tool = findToolInDb(name)
        if (tool == null) {
            toolRepository.insertMessage(
                ChatMessage(content = "Tool '$name' list me nahi mila.", isUser = false, messageType = MessageType.ERROR)
            )
        } else {
            toolRepository.deleteTool(tool.id)
            toolRepository.insertMessage(
                ChatMessage(content = "${tool.name} list se remove ho gaya.", isUser = false)
            )
        }
    }

    private suspend fun handleShowList() {
        val all = _toolList.value
        val downloaded = _downloadedTools.value
        val favorites = _favoriteTools.value
        toolRepository.insertMessage(
            ChatMessage(
                content = "Total tools: ${all.size}\nDownloaded: ${downloaded.size}\nFavorites: ${favorites.size}",
                isUser = false
            )
        )
    }

    private fun findToolInDb(name: String): Tool? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val list = _toolList.value
        return list.firstOrNull { it.name.equals(clean, ignoreCase = true) }
            ?: list.firstOrNull { it.name.contains(clean, ignoreCase = true) }
            ?: list.firstOrNull { clean.contains(it.name, ignoreCase = true) }
    }

    fun runTerminalCommand(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        viewModelScope.launch {
            appendTerminalLine("root@nethunter:~# $cmd", TerminalLineKind.COMMAND)
            val normalized = cmd.lowercase()
            if (normalized == "clear" || normalized == "cls") {
                _terminalLines.value = emptyList()
                return@launch
            }
            if (normalized == "help" || normalized == "kali-help" || normalized == "commands" || normalized == "kali") {
                showCommandHelp()
                return@launch
            }
            if (normalized.startsWith("whatis ") || normalized.startsWith("kali ")) {
                showWhatIs(cmd.substringAfter(' ').trim())
                return@launch
            }
            _terminalRunning.value = true
            try {
                val result = withContext(Dispatchers.IO) {
                    autoFixBot.runShellInTermux(cmd)
                }
                appendTerminalLine(
                    result.output.trim().ifBlank { "(no output)" },
                    if (result.success) TerminalLineKind.OUTPUT else TerminalLineKind.ERROR
                )
                if (result.note.isNotBlank()) {
                    appendTerminalLine("Bot: ${result.note}", TerminalLineKind.INFO)
                }
                val token = cmd.split(Regex("\\s+")).firstOrNull()?.substringAfterLast('/') ?: ""
                if (token.isNotBlank() && commandFailed(result.output)) {
                    learnUnknownCommand(token, cmd, result.output)
                }
            } catch (e: Exception) {
                appendTerminalLine("Execution failed: ${e.message}", TerminalLineKind.ERROR)
            } finally {
                _terminalRunning.value = false
            }
        }
    }

    fun terminalNotice(text: String, kind: TerminalLineKind = TerminalLineKind.INFO) {
        appendTerminalLine(text, kind)
    }

    private fun showCommandHelp() {
        val all = KaliCommands.commands
        appendTerminalLine("NH Kali command DB: ${all.size} commands. 'whatis <cmd>' se detail, KALI CMDS tab se browse karo.", TerminalLineKind.INFO)
        all.take(32).chunked(6).forEach { chunk ->
            appendTerminalLine(chunk.joinToString("  ") { it.name }, TerminalLineKind.OUTPUT)
        }
        appendTerminalLine("... aur zyada ke liye KALI CMDS tab kholo.", TerminalLineKind.OUTPUT)
    }

    private fun showWhatIs(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        val known = KaliCommands.find(clean) ?: KaliCommands.search(clean).firstOrNull()
        val learned = settingsRepository.learnedCommands()[clean.lowercase()]
        when {
            known != null -> appendTerminalLine(
                "${known.name}: ${known.description}  example: ${known.example.ifBlank { known.name }}",
                TerminalLineKind.INFO
            )
            learned != null -> appendTerminalLine("$clean (saved): $learned", TerminalLineKind.INFO)
            else -> appendTerminalLine("'$clean' DB me nahi mila. KALI CMDS tab me search karo ya NH AI se pucho.", TerminalLineKind.ERROR)
        }
    }

    private fun commandFailed(output: String): Boolean {
        val lower = output.lowercase()
        return lower.contains("not found") ||
            lower.contains("inaccessible") ||
            lower.contains("no such file") ||
            lower.contains("permission denied") ||
            lower.contains("unknown command")
    }

    private suspend fun learnUnknownCommand(token: String, full: String, output: String) {
        val known = KaliCommands.find(token)
        if (known != null) {
            appendTerminalLine("NH DB: ${known.name} - ${known.description} (example: ${known.example.ifBlank { known.name }})", TerminalLineKind.INFO)
            appendTerminalLine("Ye Kali tool device shell me nahi hai to 'Run in Termux' se chalao.", TerminalLineKind.INFO)
            return
        }
        val learned = settingsRepository.learnedCommands()[token.lowercase()]
        if (learned != null) {
            appendTerminalLine("NH DB (saved): $token - $learned", TerminalLineKind.INFO)
            return
        }
        val current = settings.value
        val provider = current.selectedProvider
        val model = current.selectedModel
        val keys = if (provider != null) current.keysFor(provider) else emptyList()
        if (provider == null || model.isBlank() || keys.isEmpty()) {
            appendTerminalLine("Unknown command '$token'. AI se sikhane ke liye Settings me API key + model add karo, ya KALI CMDS tab me search karo.", TerminalLineKind.ERROR)
            return
        }
        appendTerminalLine("NH bot '$token' identify kar raha hai...", TerminalLineKind.AI)
        try {
            val reply = aiChatService.sendChat(
                provider = provider,
                model = model,
                keys = keys,
                systemPrompt = "You identify shell commands. Reply in exactly this format: DESC: <one short Hinglish line about what the command does> | KALI: <yes or no>",
                history = emptyList(),
                userPrompt = "Command: $full\nOutput: ${output.take(200)}"
            )
            val desc = reply.substringAfter("DESC:", reply).substringBefore("|").trim().ifBlank { reply.trim().take(200) }
            settingsRepository.saveLearnedCommand(token, desc)
            appendTerminalLine("NH bot learned: $token - $desc", TerminalLineKind.INFO)
        } catch (e: Exception) {
            appendTerminalLine("NH bot error: ${e.message}", TerminalLineKind.ERROR)
        }
    }

    fun sendTerminalCommandToTermux(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        viewModelScope.launch {
            appendTerminalLine("root@nethunter:~# $cmd", TerminalLineKind.COMMAND)
            val message = try {
                if (!termuxManager.isTermuxInstalled(application)) {
                    "Termux not installed. F-Droid se Termux install karo."
                } else {
                    var result = "Command sent to Termux"
                    termuxManager.executeInTermux(application, cmd) { msg -> result = msg }
                    result
                }
            } catch (e: Exception) {
                "Termux error: ${e.message}"
            }
            appendTerminalLine(
                message,
                if (message.startsWith("Command sent")) TerminalLineKind.INFO else TerminalLineKind.ERROR
            )
        }
    }

    fun clearTerminal() {
        _terminalLines.value = emptyList()
        _suggestedCommand.value = null
    }

    fun dismissSuggestedCommand() {
        _suggestedCommand.value = null
    }

    fun suggestCommand(raw: String) {
        val prompt = raw.trim()
        if (prompt.isEmpty()) return
        viewModelScope.launch {
            val current = settings.value
            val provider = current.selectedProvider
            val model = current.selectedModel
            val keys = if (provider != null) current.keysFor(provider) else emptyList()
            if (provider == null || model.isBlank() || keys.isEmpty()) {
                _error.value = "Settings me API key aur model select karo."
                appendTerminalLine("NH AI: Settings me API key aur model select karo.", TerminalLineKind.ERROR)
                return@launch
            }
            _terminalRunning.value = true
            _error.value = null
            try {
                appendTerminalLine("nh-ai> $prompt", TerminalLineKind.AI)
                val reply = aiChatService.sendChat(
                    provider = provider,
                    model = model,
                    keys = keys,
                    systemPrompt = buildNhSystemPrompt(),
                    history = emptyList(),
                    userPrompt = prompt
                )
                val cmd = extractTerminalCommand(reply)
                if (cmd.isNotBlank()) {
                    _suggestedCommand.value = cmd
                    appendTerminalLine("AI suggestion ready: $cmd", TerminalLineKind.AI)
                } else {
                    appendTerminalLine(reply.trim().ifBlank { "(empty reply)" }, TerminalLineKind.AI)
                }
            } catch (e: Exception) {
                _error.value = e.message
                appendTerminalLine("AI error: ${e.message}", TerminalLineKind.ERROR)
            } finally {
                _terminalRunning.value = false
            }
        }
    }

    private fun buildNhSystemPrompt(): String = buildString {
        appendLine("You are NH AI, the command assistant inside the NetHunter (NH) page of an Android app.")
        appendLine("Turn the user's request (Hindi, Hinglish or English) into ONE safe shell command for Termux (Kali NetHunter style).")
        appendLine("Always reply in this exact format:")
        appendLine("CMD: <one shell command line>")
        appendLine("You may chain steps with && or ; but keep everything on one line.")
        appendLine("If the user only asks a question or needs an explanation, answer briefly without CMD:.")
        appendLine("Examples:")
        appendLine("User: git install karo -> CMD: pkg update && pkg install -y git")
        appendLine("User: nmap install karo -> CMD: pkg install -y nmap")
        appendLine("User: files dikhao -> CMD: ls -la")
        appendLine("Never suggest destructive commands like rm -rf / or formatting storage.")
    }

    private fun extractTerminalCommand(reply: String): String {
        val cmdLine = reply.lines().firstOrNull { it.trim().startsWith("CMD:", ignoreCase = true) }
        if (cmdLine != null) {
            return cmdLine.substringAfter(":", "").trim().trim('`')
        }
        val text = reply.trim()
        val fenceStart = text.indexOf("```")
        if (fenceStart >= 0) {
            val after = text.substring(fenceStart + 3)
            val firstNewline = after.indexOf('\n')
            if (firstNewline >= 0) {
                val content = after.substring(firstNewline + 1)
                val end = content.indexOf("```")
                val code = (if (end >= 0) content.substring(0, end) else content).trim()
                val firstLine = code.lines().firstOrNull { it.isNotBlank() }?.trim()
                if (!firstLine.isNullOrBlank()) return firstLine
            }
        }
        return ""
    }

    fun testAiConnection() {
        viewModelScope.launch {
            val current = settings.value
            val provider = current.selectedProvider
            val model = current.selectedModel
            val keys = if (provider != null) current.keysFor(provider) else emptyList()
            if (provider == null || model.isBlank() || keys.isEmpty()) {
                _error.value = "Pehle provider ka API key add karo aur model select karo."
                return@launch
            }
            _isLoading.value = true
            try {
                val reply = aiChatService.sendChat(
                    provider = provider,
                    model = model,
                    keys = keys,
                    systemPrompt = "",
                    history = emptyList(),
                    userPrompt = "Reply with exactly: OK"
                )
                _error.value = null
                _statusMessage.value = "AI OK (${provider.label} / $model): ${reply.trim().take(40)}"
            } catch (e: Exception) {
                _statusMessage.value = ""
                _error.value = "${provider.label} / $model failed: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addApiKey(provider: ApiProvider, key: String) {
        settingsRepository.addKey(provider, key)
    }

    fun removeApiKey(provider: ApiProvider, index: Int) {
        settingsRepository.removeKey(provider, index)
    }

    fun selectModel(provider: ApiProvider, model: String) {
        settingsRepository.setSelectedModel(provider, model)
    }

    fun addToolFromGitHub(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { addToolByName(clean) }
    }

    fun addCustomTool(name: String, description: String, whatItDoes: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { addToolManual(clean, description, whatItDoes) }
    }

    fun downloadTool(tool: Tool) {
        viewModelScope.launch { downloadToolInternal(tool) }
    }

    fun runTool(tool: Tool) {
        viewModelScope.launch { runToolInternal(tool) }
    }

    fun toggleFavorite(tool: Tool) {
        viewModelScope.launch {
            val latest = toolRepository.getToolById(tool.id) ?: tool
            toolRepository.updateTool(latest.copy(isFavorite = !latest.isFavorite))
        }
    }

    fun removeTool(tool: Tool) {
        viewModelScope.launch { toolRepository.deleteTool(tool.id) }
    }

    fun clearError() {
        _error.value = null
    }

    fun clearChat() {
        viewModelScope.launch {
            toolRepository.clearAllMessages()
            _messages.value = emptyList()
            toolRepository.insertMessage(
                ChatMessage(content = "Chat clear ho gaya. Naya sawal pucho!", isUser = false)
            )
        }
    }

    private sealed class LocalAction {
        data class Search(
            val query: String,
            val count: Int,
            val category: ToolCategory?,
            val onlyUnrooted: Boolean
        ) : LocalAction()
        data class Add(val name: String) : LocalAction()
        data class Download(val name: String) : LocalAction()
        data class Run(val name: String) : LocalAction()
        data class Favorite(val name: String) : LocalAction()
        data class Remove(val name: String) : LocalAction()
        object ShowList : LocalAction()
    }
}
