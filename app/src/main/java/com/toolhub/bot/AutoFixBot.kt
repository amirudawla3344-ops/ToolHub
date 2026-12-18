package com.toolhub.bot

import android.content.Context
import android.os.Build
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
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

data class ShellResult(
    val success: Boolean,
    val output: String,
    val note: String = ""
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

    companion object {
        private const val TERMUX_HOME = "/data/data/com.termux/files/home"

        private val commandPackages = mapOf(
            "curl" to "curl",
            "wget" to "wget",
            "git" to "git",
            "perl" to "perl",
            "python" to "python",
            "python3" to "python",
            "pip" to "python",
            "pip3" to "python",
            "bash" to "bash",
            "sh" to "bash",
            "unzip" to "unzip",
            "zip" to "zip",
            "tar" to "tar",
            "make" to "make",
            "cmake" to "cmake",
            "cc" to "clang",
            "gcc" to "clang",
            "clang" to "clang",
            "g++" to "clang",
            "clang++" to "clang",
            "openssl" to "openssl",
            "nmap" to "nmap",
            "ruby" to "ruby",
            "gem" to "ruby",
            "node" to "nodejs",
            "npm" to "nodejs",
            "npx" to "nodejs",
            "php" to "php",
            "go" to "golang",
            "rustc" to "rust",
            "cargo" to "rust",
            "java" to "openjdk-17",
            "ssh" to "openssh",
            "scp" to "openssh",
            "sqlite3" to "sqlite",
            "jq" to "jq",
            "vim" to "vim",
            "nano" to "nano"
        )
    }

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
                note("Bot active — Termux mil gaya, unrooted tools Termux me chalenge")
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
            val found = withTimeout(4500L) { aiBrainService.findToolByName(name) }
            if (found != null) {
                note("Bot: '${found.name}' GitHub pe mil gaya")
                LookupOutcome.Found(found)
            } else {
                note("Bot: '$name' GitHub pe mojood nahi hai")
                LookupOutcome.NotFound("Ye tool GitHub pe mojood nahi hai — '$name' nahi mila, add nahi kiya")
            }
        } catch (e: TimeoutCancellationException) {
            note("Bot: '$name' 5 sec me GitHub pe nahi mila")
            LookupOutcome.NotFound("5 sec me GitHub pe nahi mila — '$name' add nahi kiya. Spelling check karo ya owner/repo likho.")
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

        if (allowInstall && termuxAvailable) {
            val shared = syncToShared(tool, dir)
            if (shared != null) {
                val prepCmd = if (prepare.isEmpty()) "true" else prepare.joinToString(" ; ")
                val script = buildTermuxScript(
                    command = prepCmd,
                    workdir = shared.absolutePath,
                    installBaseDeps = true,
                    extraCommands = prepare.mapNotNull { firstToken(it).takeIf { c -> c.isNotBlank() } }
                )
                note("Bot: ${tool.name} ke liye missing packages Termux me install kar raha hai...")
                sendScriptInTermux(script)
                notes += "Bot ne Termux me missing packages/deps install bheje"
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
    // Shared storage so Termux (unrooted) can access the downloaded tool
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
    // Termux script helpers (unrooted, auto dependency install)
    // ---------------------------------------------------------------------

    private fun baseDepsScript(): String {
        val cmds = listOf("curl", "perl", "clang", "python", "git", "wget", "bash", "unzip", "tar", "make", "openssl", "nmap")
        val check = cmds.joinToString(" && \\\n") { "command -v $it >/dev/null 2>&1" }
        return """
$check || { echo "[bot] Missing base packages — installing..."; pkg update -y || true; pkg install -y curl perl clang python git wget bash unzip tar make openssl nmap || true; }
command -v python3 >/dev/null 2>&1 || ln -sf "${'$'}(command -v python)" "${'$'}PREFIX/bin/python3" 2>/dev/null || true
command -v cc >/dev/null 2>&1 || ln -sf "${'$'}(command -v clang)" "${'$'}PREFIX/bin/cc" 2>/dev/null || true
command -v gcc >/dev/null 2>&1 || ln -sf "${'$'}(command -v clang)" "${'$'}PREFIX/bin/gcc" 2>/dev/null || true
command -v g++ >/dev/null 2>&1 || ln -sf "${'$'}(command -v clang++)" "${'$'}PREFIX/bin/g++" 2>/dev/null || true
""".trimIndent()
    }

    private fun commandPackagesScript(commands: List<String>): String {
        val mapped = commands
            .map { it.trim().lowercase().substringAfterLast('/') }
            .filter { it.matches(Regex("[a-z0-9._+-]+")) }
            .distinct()
            .map { cmd -> cmd to (commandPackages[cmd] ?: cmd) }
        if (mapped.isEmpty()) return ""
        return mapped.joinToString("\n") { (cmd, pkg) ->
            "command -v $cmd >/dev/null 2>&1 || { echo \"[bot] Installing $pkg...\"; pkg install -y $pkg || true; }"
        }
    }

    private fun buildTermuxScript(
        command: String,
        workdir: String?,
        installBaseDeps: Boolean,
        extraCommands: List<String>,
        prepare: List<String> = emptyList()
    ): String {
        val sb = StringBuilder()
        sb.appendLine("export PREFIX=\"\${PREFIX:-/data/data/com.termux/files/usr}\"")
        sb.appendLine("export PATH=\"\$PREFIX/bin:\$PATH\"")
        sb.appendLine("export HOME=\"\${HOME:-/data/data/com.termux/files/home}\"")
        sb.appendLine("sudo() { \"\$@\"; }")
        sb.appendLine("su() { if [ \"\${1:-}\" = \"-c\" ]; then shift; sh -c \"\$*\"; else \"\$@\"; fi; }")
        if (!workdir.isNullOrBlank()) {
            val safeName = File(workdir).name.ifBlank { "tool" }
            val dst = "\$HOME/.toolhub/$safeName"
            sb.appendLine("mkdir -p \"\$HOME/.toolhub\" 2>/dev/null || true")
            sb.appendLine("rm -rf \"$dst\" 2>/dev/null; mkdir -p \"$dst\" 2>/dev/null || true")
            sb.appendLine("cp -r \"$workdir/.\" \"$dst/\" 2>/dev/null || true")
            sb.appendLine("chmod -R u+rwX \"$dst\" 2>/dev/null || true")
            sb.appendLine("find \"$dst\" -maxdepth 3 -type f \\( -name '*.sh' -o ! -name '*.*' \\) -exec chmod +x {} + 2>/dev/null || true")
            sb.appendLine("cd \"$dst\" 2>/dev/null || cd \"\$HOME\"")
        }
        if (installBaseDeps) sb.appendLine(baseDepsScript())
        val extra = commandPackagesScript(extraCommands)
        if (extra.isNotBlank()) sb.appendLine(extra)
        prepare.forEach { sb.appendLine("$it || true") }
        sb.appendLine(command)
        sb.appendLine("echo \"__TOOLHUB_EXIT__\$?\"")
        return sb.toString()
    }

    private fun runScriptInTermux(
        scriptBody: String,
        timeoutMs: Long,
        logName: String = ".toolhub_run.log"
    ): ShellResult? {
        val root = externalRoot() ?: return null
        val log = File(root, logName)
        runCatching { if (log.exists()) log.delete() }
        val wrapped = "{\n$scriptBody\n} > \"${log.absolutePath}\" 2>&1"
        var sent = false
        termuxManager.runCommandInTermux(context, wrapped, TERMUX_HOME, background = true) { msg ->
            sent = msg.startsWith("Command sent")
        }
        if (!sent) return null
        if (!waitForFile(log, 8000L)) {
            return ShellResult(false, "", "Termux command nahi chali. " + termuxSetupHint())
        }
        val raw = waitForLog(log, timeoutMs)
        if (raw.isNullOrBlank()) {
            return ShellResult(false, "", "Command ${timeoutMs / 1000} sec me khatam nahi hua. " + termuxSetupHint())
        }
        val exit = parseExit(raw)
        val clean = stripMarker(raw)
        val ok = exit == null || exit == 0
        val noteText = if (exit == null) "Command abhi chal raha hai (timeout tak finish nahi hua)." else ""
        return ShellResult(ok, clean, noteText)
    }

    fun isAllFilesAccessGranted(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
        } else true

    fun termuxSetupHint(): String {
        val parts = mutableListOf<String>()
        if (!TermuxManager.isTermuxInstalled(context)) parts += "Termux install karo (F-Droid se)"
        if (!isAllFilesAccessGranted()) parts += "App ko Settings > Special access > All files access do (NH tab me 'Allow Files' button)"
        parts += "Termux me ye command chalao: echo 'allow-external-apps=true' >> ~/.termux/termux.properties && termux-reload-settings && termux-setup-storage"
        return parts.joinToString(". ") + "."
    }

    private fun sendScriptInTermux(scriptBody: String, logName: String = ".toolhub_deps.log") {
        val root = externalRoot() ?: return
        val log = File(root, logName)
        val wrapped = "{\n$scriptBody\n} > \"${log.absolutePath}\" 2>&1"
        termuxManager.runCommandInTermux(context, wrapped, TERMUX_HOME, background = true)
    }

    private fun sanitizeUnrooted(raw: String): String {
        var c = raw.trim()
        c = c.replace(Regex("(^|[;&|]\\s*)sudo\\s+"), "\$1")
        return c.trim()
    }

    private fun firstToken(cmd: String): String {
        return cmd.trim()
            .split(Regex("\\s+"))
            .firstOrNull()
            ?.trim('"', '\'', '$')
            ?.substringAfterLast('/')
            ?.lowercase()
            ?: ""
    }

    private fun findMissingCommand(output: String): String? {
        val m = Regex("([\\w.+-]+):\\s*(command\\s+)?not found").find(output)
        return m?.groupValues?.getOrNull(1)?.substringAfterLast('/')
    }

    // ---------------------------------------------------------------------
    // NH terminal shell (real Termux, unrooted, auto-install missing)
    // ---------------------------------------------------------------------

    suspend fun runShellInTermux(rawCommand: String, workdir: String? = null): ShellResult = withContext(Dispatchers.IO) {
        val cmd = sanitizeUnrooted(rawCommand)
        if (cmd.isBlank()) return@withContext ShellResult(false, "")
        if (!TermuxManager.isTermuxInstalled(context)) {
            val out = termuxManager.runViaTermux(context, "NetHunter", cmd)
            return@withContext ShellResult(
                !looksFailed(out),
                out,
                "Termux installed nahi hai — local shell me chala. Missing tools ke liye Termux (F-Droid) install karo."
            )
        }
        if (externalRoot() == null) {
            val out = termuxManager.runViaTermux(context, "NetHunter", cmd)
            return@withContext ShellResult(
                !looksFailed(out),
                out,
                "Storage permission nahi mili — Termux use nahi hua. App ko 'All files access' do."
            )
        }
        val first = firstToken(cmd)
        val extra = if (first.isNotBlank()) listOf(first) else emptyList()
        fun script() = buildTermuxScript(
            command = cmd,
            workdir = workdir,
            installBaseDeps = first != "pkg",
            extraCommands = if (first == "pkg") emptyList() else extra
        )
        val firstRes = runScriptInTermux(script(), 150_000L)
        if (firstRes == null) {
            val out = termuxManager.runViaTermux(context, "NetHunter", cmd)
            val why = if (TermuxManager.isTermuxInstalled(context)) {
                "Termux command nahi bheji ja saki — local shell me chala. " + termuxSetupHint()
            } else {
                "Termux installed nahi hai — local shell me chala."
            }
            return@withContext ShellResult(!looksFailed(out), out, why)
        }
        var res: ShellResult = firstRes

        val missing = findMissingCommand(res.output)
        if (missing != null) {
            val pkg = commandPackages[missing.lowercase()] ?: missing.lowercase()
            note("Bot: missing '$missing' — pkg install $pkg try kar raha hai...")
            runScriptInTermux(
                buildTermuxScript("pkg install -y $pkg", null, false, emptyList()),
                150_000L
            )
            val retry = runScriptInTermux(script(), 150_000L)
            if (retry != null) res = retry
            val still = findMissingCommand(res.output)
            if (still != null) {
                res = res.copy(note = "Missing: '$still'. `pkg install $pkg` fail hua — Termux me manually `pkg install $pkg` karo.")
            }
        }

        val module = Regex("No module named ['\"]([\\w\\.]+)['\"]").find(res.output)?.groupValues?.getOrNull(1)
        if (module != null) {
            val top = module.substringBefore('.')
            note("Bot: missing module '$top' — pip install kar raha hai...")
            runScriptInTermux(
                buildTermuxScript("pip install $top", null, false, emptyList()),
                150_000L
            )
            val retry = runScriptInTermux(script(), 150_000L)
            if (retry != null) res = retry
            val stillModule = Regex("No module named ['\"]([\\w\\.]+)['\"]").find(res.output)?.groupValues?.getOrNull(1)
            if (stillModule != null) {
                res = res.copy(note = "Missing module: '$stillModule'. `pip install $top` fail hua — Termux me manually install karo.")
            }
        }

        res
    }

    // ---------------------------------------------------------------------
    // Run + auto repair for downloaded tools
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
        val local = runLocally(prepared, dir)
        if (!local.success) {
            val hint = termuxSetupHint()
            val updated = local.tool.copy(botNote = (hint + " | " + local.tool.botNote).take(400))
            runCatching { toolRepository.updateTool(updated) }
            return@withContext RunOutcome(false, local.output, updated)
        }
        local
    }

    private suspend fun runViaTermux(tool: Tool, internalDir: File): RunOutcome? {
        val shared = syncToShared(tool, internalDir) ?: return null
        val sharedPath = shared.absolutePath
        val runCmd = sanitizeUnrooted(tool.runCommand.ifBlank { tool.repoName })
        if (runCmd.isBlank()) {
            val updated = tool.copy(isReady = false, botNote = "Run command nahi mila")
            runCatching { toolRepository.updateTool(updated) }
            return RunOutcome(false, "Run command nahi mila", updated)
        }
        val prepare = prepareCommands(shared)
        val extraCmds = listOfNotNull(firstToken(runCmd).takeIf { it.isNotBlank() }) +
            prepare.mapNotNull { firstToken(it).takeIf { c -> c.isNotBlank() } }

        fun scriptFor() = buildTermuxScript(
            command = runCmd,
            workdir = sharedPath,
            installBaseDeps = true,
            extraCommands = extraCmds,
            prepare = prepare
        )

        note("Bot: ${tool.name} Termux me run kar raha hai...")
        var res = runScriptInTermux(scriptFor(), 180_000L) ?: return null
        if (res.output.isBlank() && res.note.isNotBlank()) {
            val hint = res.note
            val updated = tool.copy(isReady = false, botNote = hint.take(400))
            runCatching { toolRepository.updateTool(updated) }
            note("Bot: ${tool.name} run nahi hua — $hint")
            return RunOutcome(false, hint, updated)
        }
        if (res.success && !looksFailed(res.output)) {
            return termuxSuccessOutcome(tool, res, "Bot: run OK (Termux)")
        }

        val attempts = mutableListOf<String>()

        val module = Regex("No module named ['\"]([\\w\\.]+)['\"]").find(res.output)?.groupValues?.getOrNull(1)
        if (module != null) {
            val top = module.substringBefore('.')
            attempts += "module '$top' install kiya"
            note("Bot: missing module '$top' install kar raha hai...")
            runScriptInTermux(
                buildTermuxScript("pip install $top", null, false, emptyList()),
                180_000L
            )
            res = runScriptInTermux(scriptFor(), 180_000L) ?: res
            if (res.success && !looksFailed(res.output)) {
                return termuxSuccessOutcome(tool, res, "Bot ne missing module '$top' install karke run kiya")
            }
        }

        val missing = findMissingCommand(res.output)
        if (missing != null) {
            val pkg = commandPackages[missing.lowercase()] ?: missing.lowercase()
            attempts += "'$missing' -> pkg install $pkg"
            note("Bot: missing command '$missing' install kar raha hai...")
            runScriptInTermux(
                buildTermuxScript("pkg install -y $pkg", null, false, emptyList()),
                180_000L
            )
            res = runScriptInTermux(scriptFor(), 180_000L) ?: res
            if (res.success && !looksFailed(res.output)) {
                return termuxSuccessOutcome(tool, res, "Bot ne '$missing' install karke run kiya")
            }
        }

        val stillMissing = findMissingCommand(res.output)
        val reason = if (stillMissing != null) {
            val pkg = commandPackages[stillMissing.lowercase()] ?: stillMissing.lowercase()
            "Missing: '$stillMissing' — install nahi ho saka. Termux me `pkg install $pkg` karo."
        } else {
            val base = res.output.lines().firstOrNull { it.isNotBlank() }.orEmpty()
            "Run fail (Termux): " + listOf(attempts.joinToString("; "), base, res.note)
                .filter { it.isNotBlank() }
                .joinToString(" ")
        }
        val updated = tool.copy(isReady = false, botNote = reason.take(400))
        runCatching { toolRepository.updateTool(updated) }
        note("Bot: ${tool.name} abhi bhi fail — ${updated.botNote}")
        return RunOutcome(false, res.output.ifBlank { reason }, updated)
    }

    private suspend fun termuxSuccessOutcome(tool: Tool, res: ShellResult, noteText: String): RunOutcome {
        val updated = tool.copy(isReady = true, botNote = noteText.take(400))
        runCatching { toolRepository.updateTool(updated) }
        note("Bot: ${tool.name} chal gaya")
        return RunOutcome(true, res.output.ifBlank { "(no output)" }, updated)
    }

    private fun waitForFile(file: File, timeoutMs: Long): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (file.exists()) return true
            Thread.sleep(200)
        }
        return file.exists()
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
        var cmd = sanitizeUnrooted(prepared.runCommand.ifBlank { prepared.repoName })
        val prepare = prepareCommands(dir)
        val prepPart = if (prepare.isEmpty()) "" else prepare.joinToString(" ; ") + " ; "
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

        val missingCmd = findMissingCommand(output)
        if (missingCmd != null) {
            val pkg = commandPackages[missingCmd.lowercase()] ?: missingCmd.lowercase()
            if (TermuxManager.isTermuxInstalled(context)) {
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
            val parts = current.split(Regex("\\s+"))
            if (parts.size >= 3 && (parts[0] == "python" || parts[0] == "python3") && parts[1] == "-m") {
                val mod = parts[2]
                val modPath = mod.replace('.', '/')
                if (File(dir, modPath).isDirectory || File(dir, "$modPath.py").exists()) {
                    return "${py ?: "python3"} -m $mod"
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

        val pyBin = py ?: "python3"
        val entries = dir.listFiles().orEmpty()
        val pkgDirs = entries.filter {
            it.isDirectory && it.name.matches(Regex("[A-Za-z_][A-Za-z0-9_]*")) && File(it, "__main__.py").exists()
        }
        val repoPkg = pkgDirs.firstOrNull { it.name.equals(tool.repoName, ignoreCase = true) }
        if (repoPkg != null) return "$pyBin -m ${repoPkg.name}"
        pkgDirs.firstOrNull()?.let { return "$pyBin -m ${it.name}" }
        consoleScripts(dir).firstOrNull()?.let { return it }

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

    private fun consoleScripts(dir: File): List<String> {
        val result = mutableListOf<String>()
        val py = pythonBinary() ?: "python3"
        fun addEntry(entry: String) {
            val target = entry.substringAfter('=', "").trim().trim('"', '\'')
            val module = target.substringBefore(':').trim()
            val func = target.substringAfter(':', "").trim()
            if (!module.matches(Regex("[A-Za-z_][A-Za-z0-9_.]*"))) return
            if (func.isBlank()) {
                result += "$py -m $module"
            } else if (func.matches(Regex("[A-Za-z_][A-Za-z0-9_]*"))) {
                result += "$py -c \"from $module import $func; $func()\""
            }
        }
        val pyproject = File(dir, "pyproject.toml")
        if (pyproject.exists()) {
            runCatching {
                var inScripts = false
                pyproject.readLines().forEach { raw ->
                    val t = raw.trim()
                    if (t.startsWith("[")) {
                        inScripts = t == "[project.scripts]"
                    } else if (inScripts && t.contains("=")) {
                        addEntry(t)
                    }
                }
            }
        }
        val setupCfg = File(dir, "setup.cfg")
        if (setupCfg.exists()) {
            runCatching {
                var inEntryPoints = false
                var inConsole = false
                setupCfg.readLines().forEach { raw ->
                    val t = raw.trim()
                    if (t.startsWith("[")) {
                        inEntryPoints = t == "[options.entry_points]"
                        inConsole = false
                    } else if (inEntryPoints && t.startsWith("console_scripts")) {
                        inConsole = true
                    } else if (inConsole && t.contains("=")) {
                        addEntry(t)
                    } else if (inEntryPoints && t.isNotBlank() && !t.startsWith("#")) {
                        inConsole = false
                    }
                }
            }
        }
        val setupPy = File(dir, "setup.py")
        if (setupPy.exists()) {
            runCatching {
                val text = setupPy.readText()
                Regex("['\"]([A-Za-z0-9_.-]+)\\s*=\\s*([A-Za-z0-9_.]+:[A-Za-z0-9_]+)['\"]").findAll(text).forEach { m ->
                    addEntry(m.groupValues[1] + "=" + m.groupValues[2])
                }
            }
        }
        return result
    }

    private fun packageForCommand(command: String): String? =
        commandPackages[command.lowercase().substringAfterLast('/')]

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
