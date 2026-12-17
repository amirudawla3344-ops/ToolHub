package com.toolhub.bot

import android.content.Context
import android.os.Environment
import com.toolhub.ai.AiBrainService
import com.toolhub.ai.AiChatService
import com.toolhub.data.SettingsRepository
import com.toolhub.model.Tool
import com.toolhub.model.ToolRepository
import com.toolhub.util.TermuxManager
import com.toolhub.util.ToolDownloader
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class LookupOutcome {
    data class Found(val tool: Tool) : LookupOutcome()
    data class NotFound(val message: String) : LookupOutcome()
    data class Failed(val message: String) : LookupOutcome()
}

data class RunOutcome(
    val success: Boolean,
    val output: String,
    val tool: Tool
)

@Singleton
class AutoFixBot @Inject constructor(
    @ApplicationContext private val context: Context,
    private val toolRepository: ToolRepository,
    private val aiBrainService: AiBrainService,
    private val aiChatService: AiChatService,
    private val settingsRepository: SettingsRepository,
    private val termuxManager: TermuxManager
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _status = MutableStateFlow("Bot ready — background me active hai")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _log = MutableStateFlow<List<String>>(emptyList())
    val log: StateFlow<List<String>> = _log.asStateFlow()

    @Volatile
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            healthCheck()
            while (isActive) {
                delay(3 * 60 * 1000L)
                runCatching { scanAllDownloaded(allowInstall = false) }
            }
        }
    }

    fun toolDir(repoName: String): File = File(context.filesDir, "tools/$repoName")

    fun toolDir(tool: Tool): File = toolDir(tool.repoName)

    private fun note(message: String) {
        _status.value = message
        _log.value = (_log.value + message).takeLast(30)
    }

    private suspend fun healthCheck() {
        runCatching {
            val toolsDir = File(context.filesDir, "tools")
            if (!toolsDir.exists()) toolsDir.mkdirs()
            if (TermuxManager.isTermuxInstalled(context)) {
                note("Bot active — Termux mil gaya, tools Termux me run honge")
            } else {
                note("Bot active — Termux nahi mila, local mode me chal raha hai")
            }
        }.onFailure { note("Bot health check issue: ${it.message}") }
    }

    private suspend fun scanAllDownloaded(allowInstall: Boolean) {
        val downloaded = runCatching { toolRepository.getDownloadedToolsList() }.getOrElse { emptyList() }
        downloaded.forEach { tool ->
            runCatching { scanAndRepair(tool, allowInstall) }
        }
    }

    fun reportError(source: String, error: Throwable) {
        reportError(source, error.message ?: error.javaClass.simpleName)
    }

    fun reportError(source: String, message: String) {
        note("Bot: '$source' me issue ($message) — fix try kar raha hai")
        scope.launch {
            runCatching {
                repairCommonIssues()
                scanAllDownloaded(allowInstall = false)
                note("Bot: '$source' issue handle kar liya")
            }.onFailure { note("Bot fix fail: ${it.message}") }
        }
    }

    private suspend fun repairCommonIssues() = withContext(Dispatchers.IO) {
        val toolsDir = File(context.filesDir, "tools")
        if (!toolsDir.exists()) toolsDir.mkdirs()
        val partial = File(toolsDir, ".download_in_progress")
        if (partial.exists()) partial.delete()
        context.cacheDir.listFiles()?.filter { it.name.startsWith("tool_") }?.forEach { it.delete() }
    }

    // ---------------------------------------------------------------------
    // GitHub lookup (Add Tool)
    // ---------------------------------------------------------------------

    suspend fun lookupTool(rawName: String): LookupOutcome = withContext(Dispatchers.IO) {
        val name = rawName.trim()
        if (name.isBlank()) return@withContext LookupOutcome.NotFound("Tool ka naam likho")
        note("Bot GitHub pe '$name' dhoond raha hai...")
        try {
            val found = aiBrainService.findToolByName(name)
            if (found != null) {
                note("Bot: '${found.name}' GitHub pe mil gaya")
                LookupOutcome.Found(found)
            } else {
                note("Bot: '$name' GitHub pe mojood nahi hai")
                LookupOutcome.NotFound("Ye tool GitHub pe mojood nahi hai — '$name' nahi mila")
            }
        } catch (e: Exception) {
            val raw = e.message ?: ""
            when {
                raw.contains("404") -> {
                    note("Bot: '$name' GitHub pe mojood nahi hai")
                    LookupOutcome.NotFound("Ye tool GitHub pe mojood nahi hai — '$name' nahi mila")
                }
                raw.contains("403") || raw.contains("rate limit", ignoreCase = true) ->
                    LookupOutcome.Failed("GitHub rate limit ho gaya. Thodi der baad try karo ya owner/repo likho.")
                raw.contains("Unable to resolve host", ignoreCase = true) ->
                    LookupOutcome.Failed("Internet connection check karo.")
                else -> LookupOutcome.Failed("GitHub check failed: $raw")
            }
        }
    }

    // ---------------------------------------------------------------------
    // Download scan + complete missing pieces
    // ---------------------------------------------------------------------

    suspend fun scanAndRepair(tool: Tool, allowInstall: Boolean = true): Tool = withContext(Dispatchers.IO) {
        if (!tool.isDownloaded) return@withContext tool
        note("Bot ${tool.name} ko scan kar raha hai...")
        val dir = toolDir(tool)
        val notes = mutableListOf<String>()

        if (!dir.exists() || dir.listFiles().isNullOrEmpty()) {
            notes += "Files missing the, bot ne dobara download kiya"
            val result = ToolDownloader.downloadRepo(tool.repoOwner, tool.repoName, dir)
            if (!result.startsWith("Downloaded")) {
                notes += "Re-download fail: $result"
                val updated = tool.copy(isReady = false, botNote = notes.joinToString("; ").take(400))
                runCatching { toolRepository.updateTool(updated) }
                note("Bot: ${tool.name} re-download fail")
                return@withContext updated
            }
        }

        makeScriptsExecutable(dir)
        val runCmd = detectRunCommand(tool, dir, notes)
        val prepare = prepareCommands(dir)
        if (prepare.isNotEmpty()) notes += "Deps: ${prepare.joinToString(" && ")}"

        val termuxAvailable = TermuxManager.isTermuxInstalled(context)
        val localRunnable = canResolveLocal(dir, runCmd)
        val ready = runCmd.isNotBlank() && (localRunnable || termuxAvailable)
        if (!localRunnable && !termuxAvailable) notes += "Na local command mila na Termux"

        if (allowInstall && termuxAvailable && prepare.isNotEmpty()) {
            val shared = syncToShared(tool, dir)
            if (shared != null) {
                note("Bot: ${tool.name} ki missing cheezein Termux me install kar raha hai...")
                val prepCmd = "cd \"${shared.absolutePath}\" && ${prepare.joinToString(" && ")}"
                termuxManager.runCommandInTermux(context, prepCmd, shared.absolutePath, background = true)
                notes += "Missing deps Termux me install bheje"
            }
        }

        val updated = tool.copy(
            runCommand = runCmd,
            isReady = ready,
            botNote = notes.joinToString("; ").ifBlank { "Bot scan OK" }.take(400)
        )
        runCatching { toolRepository.updateTool(updated) }
        note(if (ready) "Bot: ${tool.name} ready hai — Run dabao" else "Bot: ${tool.name} — ${updated.botNote}")
        updated
    }

    private fun prepareCommands(dir: File): List<String> {
        val cmds = mutableListOf<String>()
        if (File(dir, "requirements.txt").exists()) cmds += "pip install -r requirements.txt"
        if (File(dir, "package.json").exists() && !File(dir, "node_modules").exists()) cmds += "npm install"
        if (File(dir, "Gemfile").exists()) cmds += "bundle install"
        if (File(dir, "setup.py").exists() || File(dir, "pyproject.toml").exists()) cmds += "pip install -e ."
        return cmds
    }

    private fun canResolveLocal(dir: File, runCmd: String): Boolean {
        val first = runCmd.split(Regex("\\s+")).firstOrNull()?.trim('"', '\'') ?: ""
        if (first.isBlank()) return false
        val localFile = File(dir, first.removePrefix("./"))
        if (localFile.exists()) return true
        return commandExists(first)
    }

    // ---------------------------------------------------------------------
    // Shared storage so Termux can access the downloaded tool
    // ---------------------------------------------------------------------

    private fun externalRoot(): File? {
        return runCatching {
            val root = File(Environment.getExternalStorageDirectory(), "Download/ToolHub")
            if (!root.exists()) root.mkdirs()
            if (root.exists() && root.canWrite()) root else null
        }.getOrNull()
    }

    private fun sharedDir(tool: Tool): File? {
        val root = externalRoot() ?: return null
        val dir = File(root, tool.repoName)
        if (!dir.exists()) dir.mkdirs()
        return if (dir.exists() && dir.canWrite()) dir else null
    }

    private fun syncToShared(tool: Tool, internalDir: File): File? {
        val shared = sharedDir(tool) ?: return null
        return try {
            internalDir.walkTopDown().forEach { f ->
                val rel = f.relativeTo(internalDir)
                val target = File(shared, rel.path)
                if (f.isDirectory) {
                    if (!target.exists()) target.mkdirs()
                } else if (!target.exists() || target.length() != f.length()) {
                    target.parentFile?.mkdirs()
                    f.copyTo(target, overwrite = true)
                }
            }
            shared
        } catch (e: Exception) {
            null
        }
    }

    // ---------------------------------------------------------------------
    // Run + auto repair
    // ---------------------------------------------------------------------

    suspend fun runWithRepair(tool: Tool): RunOutcome = withContext(Dispatchers.IO) {
        note("Bot ${tool.name} ko run ke liye tayar kar raha hai...")
        if (!tool.isDownloaded) {
            val updated = tool.copy(isReady = false, botNote = "Pehle tool download karo")
            return@withContext RunOutcome(false, "Pehle tool download karo", updated)
        }

        val prepared = scanAndRepair(tool, allowInstall = false)
        val dir = toolDir(prepared)
        if (!dir.exists() || dir.listFiles().isNullOrEmpty()) {
            val updated = prepared.copy(isReady = false, botNote = "Files missing — dobara download karo")
            runCatching { toolRepository.updateTool(updated) }
            return@withContext RunOutcome(false, "Tool ki files missing hain. Dobara download karo.", updated)
        }

        if (TermuxManager.isTermuxInstalled(context)) {
            val termuxOutcome = runViaTermux(prepared, dir)
            if (termuxOutcome != null) return@withContext termuxOutcome
            note("Bot: Termux path share nahi hua, local run try kar raha hai")
        }
        runLocally(prepared, dir)
    }

    private suspend fun runViaTermux(tool: Tool, internalDir: File): RunOutcome? {
        val shared = syncToShared(tool, internalDir) ?: return null
        val sharedPath = shared.absolutePath
        val runCmd = tool.runCommand.ifBlank { tool.repoName }
        val prepare = prepareCommands(shared)
        val attempts = mutableListOf<String>()
        val log = File(shared, ".toolhub_run.log")

        fun buildScript(cmd: String): String {
            val prep = if (prepare.isEmpty()) "" else prepare.joinToString(" && ") + " ; "
            return "cd \"$sharedPath\" && { $prep$cmd ; echo \"__TOOLHUB_EXIT__\$?\" ; } > .toolhub_run.log 2>&1"
        }

        runCatching { if (log.exists()) log.delete() }
        note("Bot: ${tool.name} Termux me run kar raha hai...")
        termuxManager.runCommandInTermux(context, buildScript(runCmd), sharedPath, background = true)

        var raw = waitForLog(log, 30_000L)
        if (raw.isNullOrBlank()) {
            val updated = tool.copy(isReady = true, botNote = "Bot: Termux me run bheja (output app tak nahi aaya)")
            runCatching { toolRepository.updateTool(updated) }
            note("Bot: ${tool.name} Termux me bhej diya")
            return RunOutcome(true, "Tool Termux me run ho gaya. Output Termux app me dekho.", updated)
        }

        var exit = parseExit(raw)
        var clean = stripMarker(raw)
        if (exit == null) {
            val updated = tool.copy(isReady = true, botNote = "Bot: Termux me run bheja (abhi chal raha hai)")
            runCatching { toolRepository.updateTool(updated) }
            note("Bot: ${tool.name} Termux me chal raha hai")
            return RunOutcome(true, clean.ifBlank { "Tool Termux me run ho raha hai." }, updated)
        }
        if (exit == 0 && !looksFailed(clean)) {
            val updated = tool.copy(isReady = true, botNote = "Bot: run OK (Termux)")
            runCatching { toolRepository.updateTool(updated) }
            note("Bot: ${tool.name} chal gaya")
            return RunOutcome(true, clean.ifBlank { "(no output)" }, updated)
        }

        val module = Regex("No module named ['\"]([\\w\\.]+)['\"]").find(clean)?.groupValues?.getOrNull(1)
        if (module != null) {
            val top = module.substringBefore('.')
            attempts += "Missing module '$top' install kiya"
            note("Bot: missing module '$top' install kar raha hai...")
            termuxManager.runCommandInTermux(context, "pip install $top", sharedPath, background = true)
            Thread.sleep(6000)
            runCatching { if (log.exists()) log.delete() }
            termuxManager.runCommandInTermux(context, buildScript(runCmd), sharedPath, background = true)
            raw = waitForLog(log, 30_000L)
            if (!raw.isNullOrBlank()) {
                exit = parseExit(raw)
                clean = stripMarker(raw)
                if (exit == 0 && !looksFailed(clean)) {
                    val updated = tool.copy(isReady = true, botNote = "Bot ne missing module '$top' install karke run kiya")
                    runCatching { toolRepository.updateTool(updated) }
                    note("Bot: ${tool.name} fix karke chal gaya")
                    return RunOutcome(true, clean.ifBlank { "(no output)" }, updated)
                }
            }
        }

        val reason = "Run fail (Termux): " + (attempts.joinToString("; ") + " " + clean.lines().firstOrNull { it.isNotBlank() }.orEmpty()).trim()
        val updated = tool.copy(isReady = false, botNote = reason.take(400))
        runCatching { toolRepository.updateTool(updated) }
        note("Bot: ${tool.name} abhi bhi fail — ${updated.botNote}")
        return RunOutcome(false, clean.ifBlank { "Run fail" }, updated)
    }

    private fun waitForLog(log: File, timeoutMs: Long): String? {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            val text = runCatching { if (log.exists()) log.readText() else "" }.getOrDefault("")
            if (text.contains("__TOOLHUB_EXIT__")) return text
            Thread.sleep(500)
        }
        val partial = runCatching { if (log.exists()) log.readText() else "" }.getOrDefault("")
        return partial.ifBlank { null }
    }

    private fun parseExit(text: String): Int? =
        Regex("__TOOLHUB_EXIT__(\\d+)").find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()

    private fun stripMarker(text: String): String =
        text.replace(Regex("__TOOLHUB_EXIT__\\d+"), "").trim()

    private suspend fun runLocally(prepared: Tool, dir: File): RunOutcome {
        var cmd = prepared.runCommand.ifBlank { prepared.repoName }
        val prepare = prepareCommands(dir)
        val prepPart = if (prepare.isEmpty()) "" else prepare.joinToString(" && ") + " ; "
        var output = executeShell("cd \"${dir.absolutePath}\" && $prepPart$cmd")
        if (!looksFailed(output)) {
            val updated = prepared.copy(isReady = true, botNote = "Bot: run OK")
            runCatching { toolRepository.updateTool(updated) }
            note("Bot: ${prepared.name} chal gaya")
            return RunOutcome(true, output, updated)
        }

        val attempts = mutableListOf<String>()
        attempts += "Run fail: ${output.lines().firstOrNull { it.isNotBlank() }?.take(140) ?: "unknown error"}"

        makeScriptsExecutable(dir)

        val module = Regex("No module named ['\"]([\\w\\.]+)['\"]").find(output)?.groupValues?.getOrNull(1)
        if (module != null) {
            val moduleTop = module.substringBefore('.')
            val pip = if (commandExists("pip3")) "pip3" else if (commandExists("pip")) "pip" else null
            if (pip != null) {
                executeShell("$pip install $moduleTop")
                attempts += "Missing module '$moduleTop' install kiya"
            } else if (TermuxManager.isTermuxInstalled(context)) {
                termuxManager.executeInTermux(context, "pip install $moduleTop") {}
                attempts += "Termux me pip install $moduleTop bheja"
            }
        }

        val missingCmd = Regex("([\\w\\-]+): (command )?not found").find(output)?.groupValues?.getOrNull(1)
        if (missingCmd != null) {
            val pkg = packageForCommand(missingCmd)
            if (pkg != null && TermuxManager.isTermuxInstalled(context)) {
                termuxManager.executeInTermux(context, "pkg install -y $pkg") {}
                attempts += "Termux me $pkg install bheja"
            }
        }

        cmd = detectRunCommand(prepared, dir, mutableListOf())
        output = executeShell("cd \"${dir.absolutePath}\" && $prepPart$cmd")
        if (!looksFailed(output)) {
            val updated = prepared.copy(
                runCommand = cmd,
                isReady = true,
                botNote = "Bot ne fix karke run kiya: ${attempts.joinToString("; ")}".take(400)
            )
            runCatching { toolRepository.updateTool(updated) }
            note("Bot: ${prepared.name} fix karke chal gaya")
            return RunOutcome(true, output, updated)
        }

        val aiCmd = askAiForFix(prepared, output)
        if (aiCmd.isNotBlank()) {
            val aiOut = executeShell("cd \"${dir.absolutePath}\" && $aiCmd")
            if (!looksFailed(aiOut)) {
                val updated = prepared.copy(runCommand = aiCmd, isReady = true, botNote = "Bot AI fix: $aiCmd".take(400))
                runCatching { toolRepository.updateTool(updated) }
                note("Bot: ${prepared.name} AI fix ke saath chal gaya")
                return RunOutcome(true, aiOut, updated)
            }
            attempts += "AI fix fail: $aiCmd"
        }

        val updated = prepared.copy(runCommand = cmd, isReady = false, botNote = attempts.joinToString("; ").take(400))
        runCatching { toolRepository.updateTool(updated) }
        note("Bot: ${prepared.name} abhi bhi fail — ${updated.botNote}")
        return RunOutcome(false, output, updated)
    }

    private fun makeScriptsExecutable(dir: File) {
        runCatching {
            dir.walkTopDown()
                .maxDepth(3)
                .filter { it.isFile && (it.extension in listOf("sh", "py", "pl", "rb") || it.name in listOf("run", "start", "main")) }
                .take(80)
                .forEach { it.setExecutable(true, false) }
        }
    }

    private fun detectRunCommand(tool: Tool, dir: File, notes: MutableList<String>): String {
        val files = dir.listFiles()?.filter { it.isFile }.orEmpty()
        val names = files.map { it.name.lowercase() }
        val repo = tool.repoName.lowercase()
        val py = pythonBinary()

        val current = tool.runCommand.trim()
        if (current.isNotBlank()) {
            val first = current.split(Regex("\\s+")).firstOrNull()?.trim('"', '\'') ?: ""
            val cleanFirst = first.removePrefix("./")
            val candidateFile = files.firstOrNull { it.name.equals(cleanFirst, ignoreCase = true) }
            if (candidateFile != null) {
                if (!candidateFile.canExecute()) {
                    candidateFile.setExecutable(true, false)
                    notes += "Bot ne ${candidateFile.name} executable banaya"
                }
                return when (candidateFile.extension.lowercase()) {
                    "py" -> "${py ?: "python3"} \"${candidateFile.name}\""
                    "sh" -> "sh \"${candidateFile.name}\""
                    else -> "./${candidateFile.name}"
                }
            }
            if (first.isNotBlank() && commandExists(first)) return current
        }

        val scriptCandidates = listOf(
            "$repo.py", "main.py", "app.py", "run.py", "cli.py",
            "$repo.sh", "run.sh", "main.sh", "start.sh"
        )
        val script = scriptCandidates
            .mapNotNull { candidate -> files.firstOrNull { it.name.equals(candidate, ignoreCase = true) } }
            .firstOrNull()
        if (script != null) {
            if (!script.canExecute()) script.setExecutable(true, false)
            return when (script.extension.lowercase()) {
                "py" -> "${py ?: "python3"} \"${script.name}\""
                "sh" -> "sh \"${script.name}\""
                else -> "./${script.name}"
            }
        }

        val anyPy = files.firstOrNull {
            it.extension.equals("py", true) &&
                !it.name.lowercase().contains("setup") &&
                !it.name.lowercase().contains("install")
        }
        if (anyPy != null) return "${py ?: "python3"} \"${anyPy.name}\""

        val anySh = files.firstOrNull {
            it.extension.equals("sh", true) &&
                it.name.lowercase() !in listOf("install.sh", "setup.sh")
        }
        if (anySh != null) return "sh \"${anySh.name}\""

        val exe = files.firstOrNull { it.canExecute() && !it.name.contains('.') }
        if (exe != null) return "./${exe.name}"

        // Recursive fallback (sub-folders ke andar entry script)
        val allFiles = runCatching {
            dir.walkTopDown().maxDepth(3).filter { it.isFile }.take(200).toList()
        }.getOrDefault(emptyList())
        val recCandidates = listOf(
            "$repo.py", "main.py", "app.py", "run.py", "cli.py", "__main__.py",
            "$repo.sh", "run.sh", "main.sh", "start.sh", "$repo"
        )
        val rec = recCandidates.mapNotNull { c -> allFiles.firstOrNull { it.name.equals(c, true) } }.firstOrNull()
        if (rec != null && rec.parentFile != dir) {
            val rel = runCatching { rec.relativeTo(dir).path }.getOrNull()
            if (!rel.isNullOrBlank()) {
                if (!rec.canExecute()) rec.setExecutable(true, false)
                notes += "Entry script sub-folder me mila: $rel"
                return when (rec.extension.lowercase()) {
                    "py" -> "${py ?: "python3"} \"$rel\""
                    "sh" -> "sh \"$rel\""
                    else -> "./$rel"
                }
            }
        }

        val fallback = tool.runCommand.ifBlank { tool.repoName }
        if (commandExists(fallback.split(Regex("\\s+")).firstOrNull() ?: "")) return fallback

        if (names.isEmpty()) notes += "Repo khali tha"
        notes += "Direct entry nahi mila — Run par bot build/install try karega"
        return fallback
    }

    private fun packageForCommand(command: String): String? = when (command.lowercase()) {
        "python", "python3" -> "python"
        "node", "npm", "npx" -> "nodejs"
        "pip", "pip3" -> "python-pip"
        "ruby" -> "ruby"
        "perl" -> "perl"
        "git" -> "git"
        "curl" -> "curl"
        "wget" -> "wget"
        else -> null
    }

    private fun pythonBinary(): String? =
        listOf("python3", "python").firstOrNull { commandExists(it) }

    private fun commandExists(command: String): Boolean {
        val clean = command.trim().trim('"', '\'')
        if (clean.isBlank()) return false
        return try {
            val process = ProcessBuilder("sh", "-c", "command -v ${clean.replace(" ", "")}")
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(5, TimeUnit.SECONDS)
            if (!finished) process.destroyForcibly()
            finished && process.exitValue() == 0
        } catch (e: Exception) {
            false
        }
    }

    private fun executeShell(command: String): String {
        return try {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = StringBuilder()
            val reader = Thread {
                runCatching {
                    process.inputStream.bufferedReader().use { br ->
                        var line = br.readLine()
                        while (line != null) {
                            if (output.length < 20000) output.appendLine(line)
                            line = br.readLine()
                        }
                    }
                }
            }
            reader.start()
            val finished = process.waitFor(60, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return "Execution timed out (60s)"
            }
            reader.join(2000)
            output.toString().trim().ifBlank { "(no output)" }
        } catch (e: Exception) {
            "Execution failed: ${e.message}"
        }
    }

    private fun looksFailed(output: String): Boolean {
        val lower = output.lowercase()
        return lower.contains("command not found") ||
            lower.contains(": not found") ||
            lower.contains("no such file or directory") ||
            lower.contains("permission denied") ||
            lower.contains("modulenotfounderror") ||
            lower.contains("no module named") ||
            lower.contains("cannot execute") ||
            lower.contains("exec format error") ||
            lower.contains("execution failed") ||
            lower.contains("execution timed out") ||
            lower.contains("unknown command") ||
            lower.contains("is a directory") ||
            lower.contains("syntax error")
    }

    private suspend fun askAiForFix(tool: Tool, errorOutput: String): String {
        val current = settingsRepository.settings.value
        val provider = current.selectedProvider ?: return ""
        val model = current.selectedModel
        val keys = current.keysFor(provider)
        if (model.isBlank() || keys.isEmpty()) return ""
        return try {
            note("Bot AI se fix pooch raha hai...")
            val files = toolDir(tool).list()?.joinToString(", ").orEmpty().take(500)
            val reply = aiChatService.sendChat(
                provider = provider,
                model = model,
                keys = keys,
                systemPrompt = "You fix shell commands that fail in a downloaded GitHub tool folder. Reply ONLY with one shell command line, or NONE if you cannot fix it. No explanations.",
                history = emptyList(),
                userPrompt = "Tool: ${tool.name}\nFiles: $files\nCurrent command: ${tool.runCommand}\nError:\n${errorOutput.take(600)}"
            )
            val line = reply.lines().firstOrNull { it.trim().isNotBlank() }
                ?.trim()
                ?.removePrefix("CMD:")
                ?.trim()
                ?.trim('`')
                ?: ""
            if (line.equals("NONE", ignoreCase = true)) "" else line
        } catch (e: Exception) {
            ""
        }
    }
}
