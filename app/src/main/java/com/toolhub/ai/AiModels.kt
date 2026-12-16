package com.toolhub.ai

enum class ApiProvider(val label: String, val endpoint: String) {
    GROQ("Groq", "https://api.groq.com/openai/v1/chat/completions"),
    GEMINI("Gemini", "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1/chat/completions")
}

data class ModelOption(
    val provider: ApiProvider,
    val id: String,
    val label: String
)

object ModelCatalog {
    val models: List<ModelOption> = listOf(
        ModelOption(ApiProvider.GROQ, "llama-3.3-70b-versatile", "Llama 3.3 70B Versatile"),
        ModelOption(ApiProvider.GROQ, "llama-3.1-8b-instant", "Llama 3.1 8B Instant"),
        ModelOption(ApiProvider.GROQ, "openai/gpt-oss-120b", "GPT-OSS 120B"),
        ModelOption(ApiProvider.GROQ, "qwen/qwen3-32b", "Qwen 3 32B"),
        ModelOption(ApiProvider.GEMINI, "gemini-2.5-pro", "Gemini 2.5 Pro"),
        ModelOption(ApiProvider.GEMINI, "gemini-2.5-flash", "Gemini 2.5 Flash"),
        ModelOption(ApiProvider.GEMINI, "gemini-2.0-flash", "Gemini 2.0 Flash"),
        ModelOption(ApiProvider.GEMINI, "gemini-2.0-flash-lite", "Gemini 2.0 Flash Lite"),
        ModelOption(ApiProvider.OPENROUTER, "deepseek/deepseek-chat-v3-0324:free", "DeepSeek V3 (Free)"),
        ModelOption(ApiProvider.OPENROUTER, "meta-llama/llama-3.3-70b-instruct:free", "Llama 3.3 70B (Free)"),
        ModelOption(ApiProvider.OPENROUTER, "google/gemma-3-27b-it:free", "Gemma 3 27B (Free)"),
        ModelOption(ApiProvider.OPENROUTER, "qwen/qwen3-235b-a22b:free", "Qwen 3 235B (Free)"),
        ModelOption(ApiProvider.OPENROUTER, "deepseek/deepseek-r1:free", "DeepSeek R1 (Free)")
    )

    fun modelsFor(provider: ApiProvider): List<ModelOption> = models.filter { it.provider == provider }
}
