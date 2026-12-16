package com.toolhub.data

import android.content.Context
import com.toolhub.ai.ApiProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val groqKeys: List<String> = emptyList(),
    val geminiKeys: List<String> = emptyList(),
    val openRouterKeys: List<String> = emptyList(),
    val selectedProvider: ApiProvider? = null,
    val selectedModel: String = ""
) {
    fun keysFor(provider: ApiProvider): List<String> = when (provider) {
        ApiProvider.GROQ -> groqKeys
        ApiProvider.GEMINI -> geminiKeys
        ApiProvider.OPENROUTER -> openRouterKeys
    }
}

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("toolhub_settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val providerName = prefs.getString("selected_provider", null)
        val provider = providerName?.let { runCatching { ApiProvider.valueOf(it) }.getOrNull() }
        return AppSettings(
            groqKeys = readList("groq_keys"),
            geminiKeys = readList("gemini_keys"),
            openRouterKeys = readList("openrouter_keys"),
            selectedProvider = provider,
            selectedModel = prefs.getString("selected_model", "") ?: ""
        )
    }

    private fun readList(key: String): List<String> =
        prefs.getString(key, "")?.split("\n")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

    private fun writeList(key: String, values: List<String>) {
        prefs.edit().putString(key, values.joinToString("\n")).apply()
    }

    private fun keyName(provider: ApiProvider): String = when (provider) {
        ApiProvider.GROQ -> "groq_keys"
        ApiProvider.GEMINI -> "gemini_keys"
        ApiProvider.OPENROUTER -> "openrouter_keys"
    }

    private fun copyWith(current: AppSettings, provider: ApiProvider, keys: List<String>): AppSettings =
        when (provider) {
            ApiProvider.GROQ -> current.copy(groqKeys = keys)
            ApiProvider.GEMINI -> current.copy(geminiKeys = keys)
            ApiProvider.OPENROUTER -> current.copy(openRouterKeys = keys)
        }

    fun addKey(provider: ApiProvider, key: String) {
        val clean = key.trim()
        if (clean.isEmpty()) return
        val current = _settings.value
        val existing = current.keysFor(provider)
        if (existing.contains(clean)) return
        val updated = existing + clean
        writeList(keyName(provider), updated)
        _settings.value = copyWith(current, provider, updated)
    }

    fun removeKey(provider: ApiProvider, index: Int) {
        val current = _settings.value
        val existing = current.keysFor(provider).toMutableList()
        if (index !in existing.indices) return
        existing.removeAt(index)
        writeList(keyName(provider), existing)
        _settings.value = copyWith(current, provider, existing)
    }

    fun setSelectedModel(provider: ApiProvider, model: String) {
        val clean = model.trim()
        if (clean.isEmpty()) return
        prefs.edit()
            .putString("selected_provider", provider.name)
            .putString("selected_model", clean)
            .apply()
        _settings.value = _settings.value.copy(selectedProvider = provider, selectedModel = clean)
    }

    fun isBundledSeeded(): Boolean = prefs.getBoolean("bundled_seeded_v1", false)

    fun markBundledSeeded() {
        prefs.edit().putBoolean("bundled_seeded_v1", true).apply()
    }

    fun learnedCommands(): Map<String, String> {
        val raw = prefs.getString("learned_commands", "") ?: ""
        return raw.lineSequence()
            .mapNotNull { line ->
                val idx = line.indexOf('|')
                if (idx <= 0) null else line.substring(0, idx) to line.substring(idx + 1)
            }
            .toMap()
    }

    fun saveLearnedCommand(name: String, description: String) {
        val cleanName = name.trim().lowercase()
        if (cleanName.isEmpty()) return
        val existing = learnedCommands().toMutableMap()
        if (existing[cleanName] == description) return
        existing[cleanName] = description.trim().replace("\n", " ").take(240)
        val serialized = existing.entries.joinToString("\n") { (key, value) -> "$key|$value" }
        prefs.edit().putString("learned_commands", serialized).apply()
    }
}
