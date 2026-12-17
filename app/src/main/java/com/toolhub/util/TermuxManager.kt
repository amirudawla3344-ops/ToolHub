package com.toolhub.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object TermuxManager {

    private const val TERMUX_PACKAGE = "com.termux"
    private const val TERMUX_API_PACKAGE = "com.termux.api"

    fun isTermuxInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(TERMUX_PACKAGE, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun isTermuxApiInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(TERMUX_API_PACKAGE, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun openTermux(context: Context): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(TERMUX_PACKAGE)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return true
        }
        return false
    }

    fun executeInTermux(context: Context, command: String, callback: (String) -> Unit) {
        runCommandInTermux(context, command, background = false, callback = callback)
    }

    fun runCommandInTermux(
        context: Context,
        command: String,
        workdir: String = "/data/data/com.termux/files/home",
        background: Boolean = true,
        callback: (String) -> Unit = {}
    ) {
        if (!isTermuxInstalled(context)) {
            callback("Termux not installed")
            return
        }

        val intent = Intent("com.termux.RUN_COMMAND").apply {
            putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
            putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", command))
            putExtra("com.termux.RUN_COMMAND_WORKDIR", workdir)
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", background)
            setPackage(TERMUX_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(intent)
            callback("Command sent to Termux: $command")
        } catch (e: Exception) {
            callback("Termux launch failed: ${e.message}")
        }
    }

    suspend fun checkToolInTermux(toolName: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", "command -v $toolName"))
                process.waitFor()
                process.exitValue() == 0
            } catch (e: Exception) {
                false
            }
        }
    }

    suspend fun installViaTermux(context: Context, toolName: String, installCommand: String): String {
        return withContext(Dispatchers.IO) {
            if (!isTermuxInstalled(context)) {
                return@withContext "Termux not installed. Please install Termux from F-Droid or Play Store."
            }

            try {
                val fullCommand = "pkg update && pkg install -y git && $installCommand"
                val process = ProcessBuilder("sh", "-c", fullCommand)
                    .redirectErrorStream(true)
                    .start()
                val output = process.inputStream.bufferedReader().use { it.readText() }
                process.waitFor(90, TimeUnit.SECONDS)
                output.ifBlank { "(no output)" }
            } catch (e: Exception) {
                "Installation failed: ${e.message}"
            }
        }
    }

    suspend fun runViaTermux(context: Context, toolName: String, runCommand: String): String {
        return withContext(Dispatchers.IO) {
            try {
                val process = try {
                    ProcessBuilder("timeout", "60", "sh", "-c", runCommand)
                        .redirectErrorStream(true)
                        .start()
                } catch (e: Exception) {
                    ProcessBuilder("sh", "-c", runCommand)
                        .redirectErrorStream(true)
                        .start()
                }
                val output = process.inputStream.bufferedReader().use { it.readText() }
                process.waitFor(75, TimeUnit.SECONDS)
                output.trim().ifBlank { "(no output)" }
            } catch (e: Exception) {
                "Execution failed: ${e.message}"
            }
        }
    }

    fun getTermuxInstallUrl(): String {
        return "https://f-droid.org/packages/com.termux/"
    }
}
