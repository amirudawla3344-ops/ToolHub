package com.toolhub.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.toolhub.ai.AiBrainService
import com.toolhub.ai.AiResponse
import com.toolhub.model.ChatMessage
import com.toolhub.model.MessageType
import com.toolhub.model.Tool
import com.toolhub.model.ToolRepository
import com.toolhub.util.TermuxManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    private val aiBrainService: AiBrainService,
    private val toolRepository: ToolRepository,
    private val termuxManager: TermuxManager,
    @ApplicationContext private val application: Application
) : ViewModel() {

    private val _tools = MutableStateFlow<List<Tool>>(emptyList())
    val tools = _tools.asStateFlow()

    private val _filteredTools = MutableStateFlow<List<Tool>>(emptyList())
    val filteredTools = _filteredTools.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _selectedTool = MutableStateFlow<Tool?>(null)
    val selectedTool = _selectedTool.asStateFlow()

    private val _showCode = MutableStateFlow(false)
    val showCode = _showCode.asStateFlow()

    private val _codeContent = MutableStateFlow<String>("")
    val codeContent = _codeContent.asStateFlow()

    private val _currentCategory = MutableStateFlow<com.toolhub.model.ToolCategory?>(null)
    val currentCategory = _currentCategory.asStateFlow()

    init {
        loadMessages()
    }

    private fun loadMessages() {
        viewModelScope.launch {
            toolRepository.getAllMessages().observeForever { messages ->
                _messages.value = messages
            }
        }
    }

    fun processUserQuery(query: String) {
        val userMessage = ChatMessage(
            content = query,
            isUser = true,
            messageType = MessageType.TEXT
        )
        addMessage(userMessage)

        val response = aiBrainService.processQuery(query)
        handleAiResponse(response, query)
    }

    private fun handleAiResponse(response: AiResponse, originalQuery: String) {
        when (response) {
            is AiResponse.SearchTools -> {
                searchTools(response.count, response.category, response.onlyUnrooted)
            }
            is AiResponse.FilterTools -> {
                filterTools(response.category, response.onlyUnrooted)
            }
            is AiResponse.GetCode -> {
                getToolCode(response.toolName)
            }
            is AiResponse.RunTool -> {
                runTool(response.toolName)
            }
            is AiResponse.Chat -> {
                addBotMessage("Samajh nahi aaya. Try: \"Show me 300 tools\" ya \"Only net tools\" ya \"Show me unroot tools\"")
            }
        }
    }

    private fun searchTools(count: Int, category: com.toolhub.model.ToolCategory?, onlyUnrooted: Boolean) {
        _isLoading.value = true
        _currentCategory.value = category

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val tools = aiBrainService.searchTools(count, category, onlyUnrooted)
                _tools.value = tools
                _filteredTools.value = tools

                toolRepository.insertTools(tools)

                val categoryName = category?.name?.let { " ($it)" } ?: ""
                val unrootedText = if (onlyUnrooted) " (Sirf Unrooted)" else ""
                addBotMessage("Mil gaye ${tools.size} tools$categoryName$unrootedText! Neeche list mein hain.")
            } catch (e: Exception) {
                _error.value = "Search failed: ${e.message}"
                addBotMessage("Error: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun filterTools(category: com.toolhub.model.ToolCategory?, onlyUnrooted: Boolean) {
        _currentCategory.value = category
        val allTools = _tools.value
        var filtered = if (category == null) {
            allTools
        } else {
            allTools.filter { it.category == category }
        }
        
        if (onlyUnrooted) {
            filtered = filtered.filter { !it.requiresRoot }
        }
        
        _filteredTools.value = filtered

        val categoryName = category?.name?.let { " ($it)" } ?: " (All)"
        val unrootedText = if (onlyUnrooted) " + Unrooted Only" else ""
        addBotMessage("Filtered: ${filtered.size} tools$categoryName$unrootedText dikha raha hoon.")
    }

    fun onToolClick(tool: Tool) {
        _selectedTool.value = tool
    }

    fun onGetCodeClick(tool: Tool) {
        _selectedTool.value = tool
        getToolCode(tool.name)
    }

    fun onRunToolClick(tool: Tool) {
        _selectedTool.value = tool
        runTool(tool.name)
    }

    private fun getToolCode(toolName: String) {
        val tool = _tools.value.find { it.name.contains(toolName, ignoreCase = true) }
            ?: _selectedTool.value

        tool?.let {
            _isLoading.value = true
            _showCode.value = true

            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val code = aiBrainService.getToolCode(it.repoOwner, it.repoName)
                    _codeContent.value = code
                    addBotMessage("Code mil gaya for ${it.name}:\n\n$code", MessageType.TOOL_CODE, listOf(it.id))
                } catch (e: Exception) {
                    _codeContent.value = "Error fetching code: ${e.message}"
                    addBotMessage("Code fetch failed: ${e.message}", MessageType.ERROR)
                } finally {
                    _isLoading.value = false
                }
            }
        } ?: addBotMessage("Tool nahi mila: $toolName")
    }

    private fun runTool(toolName: String) {
        val tool = _tools.value.find { it.name.contains(toolName, ignoreCase = true) }
            ?: _selectedTool.value

        tool?.let {
            addBotMessage("Checking ${it.name}...", MessageType.TOOL_RUN)

            viewModelScope.launch(Dispatchers.IO) {
                val isInstalled = termuxManager.checkToolInTermux(it.runCommand)

                if (isInstalled) {
                    val output = termuxManager.runViaTermux(
                        application,
                        it.runCommand,
                        it.runCommand
                    )
                    addBotMessage("${it.name} chal raha hai:\n$output", MessageType.TOOL_RUN, listOf(it.id))
                } else {
                    addBotMessage("${it.name} installed nahi hai. Install karna chahte ho?", MessageType.TOOL_INSTALL, listOf(it.id))
                }
            }
        } ?: addBotMessage("Tool nahi mila: $toolName")
    }

    fun installSelectedTool() {
        _selectedTool.value?.let { tool ->
            addBotMessage("Installing ${tool.name}...", MessageType.TOOL_INSTALL, listOf(tool.id))

            viewModelScope.launch(Dispatchers.IO) {
                val result = termuxManager.installViaTermux(application, tool.name, tool.installCommand)
                addBotMessage("Install result: $result", MessageType.TOOL_INSTALL, listOf(tool.id))
            }
        }
    }

    private fun addMessage(message: ChatMessage) {
        viewModelScope.launch {
            toolRepository.insertMessage(message)
        }
    }

    private fun addBotMessage(content: String, type: MessageType = MessageType.TEXT, relatedTools: List<String> = emptyList()) {
        val message = ChatMessage(
            content = content,
            isUser = false,
            messageType = type,
            relatedTools = relatedTools
        )
        addMessage(message)
    }

    fun closeCodeView() {
        _showCode.value = false
        _codeContent.value = ""
    }

    fun clearError() {
        _error.value = null
    }

    fun clearChat() {
        viewModelScope.launch {
            toolRepository.clearAllMessages()
            _messages.value = emptyList()
            addBotMessage("Chat clear ho gaya. Naya sawal pucho!")
        }
    }
}