package com.toolhub.model

enum class TerminalLineKind {
    COMMAND,
    OUTPUT,
    ERROR,
    AI,
    INFO
}

data class TerminalLine(
    val id: Long,
    val text: String,
    val kind: TerminalLineKind
)
