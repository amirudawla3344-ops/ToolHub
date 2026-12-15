package com.toolhub.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.toolhub.model.Tool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File

class ToolInstallationService : Service() {

    companion object {
        const val CHANNEL_ID = "tool_install_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_INSTALL = "com.toolhub.INSTALL_TOOL"
        const val ACTION_RUN = "com.toolhub.RUN_TOOL"
        const val EXTRA_TOOL = "tool"
        const val EXTRA_RESULT = "result"
    }

    private val scope = CoroutineScope(Dispatchers.IO)
    private var notificationManager: NotificationManager? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Tool Installation",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows tool installation and execution progress"
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun showNotification(title: String, message: String, progress: Int = -1) {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_upload)
            .setContentTitle(title)
            .setContentText(message)
            .setOngoing(progress != 100)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (progress >= 0) {
            builder.setProgress(100, progress, false)
        }

        val notification = builder.build()
        startForeground(NOTIFICATION_ID, notification)
        notificationManager?.notify(NOTIFICATION_ID, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val tool = intent?.getParcelableExtra<Tool>(EXTRA_TOOL)

        when (action) {
            ACTION_INSTALL -> {
                tool?.let { installTool(it) }
            }
            ACTION_RUN -> {
                tool?.let { runTool(it) }
            }
        }

        return START_NOT_STICKY
    }

    private fun installTool(tool: Tool) {
        scope.launch {
            showNotification("Installing ${tool.name}", "Downloading from GitHub...", 10)

            try {
                val installDir = File(filesDir, "tools/${tool.repoName}")
                installDir.mkdirs()

                showNotification("Installing ${tool.name}", "Cloning repository...", 30)

                val result = executeCommand("git clone ${tool.githubUrl} ${installDir.absolutePath}")

                showNotification("Installing ${tool.name}", "Running install script...", 60)

                val installScript = File(installDir, "install.sh")
                if (installScript.exists()) {
                    executeCommand("chmod +x ${installScript.absolutePath} && ${installScript.absolutePath}")
                } else {
                    executeCommand(tool.installCommand.replace("${installDir.absolutePath}", installDir.absolutePath))
                }

                showNotification("Installing ${tool.name}", "Verifying installation...", 90)

                val isInstalled = checkToolInstalled(tool)
                showNotification(
                    "Install Complete",
                    if (isInstalled) "${tool.name} installed successfully!" else "Installation may have issues",
                    100
                )

                sendBroadcast(Intent("com.toolhub.TOOL_INSTALL_RESULT").apply {
                    putExtra("tool_id", tool.id)
                    putExtra("success", isInstalled)
                })

            } catch (e: Exception) {
                showNotification("Install Failed", "${tool.name}: ${e.message}", 100)
                sendBroadcast(Intent("com.toolhub.TOOL_INSTALL_RESULT").apply {
                    putExtra("tool_id", tool.id)
                    putExtra("success", false)
                    putExtra("error", e.message)
                })
            }
        }
    }

    private fun runTool(tool: Tool) {
        scope.launch {
            showNotification("Running ${tool.name}", "Starting tool...", 10)

            try {
                val installDir = File(filesDir, "tools/${tool.repoName}")
                val command = if (installDir.exists()) {
                    "cd ${installDir.absolutePath} && ${tool.runCommand}"
                } else {
                    tool.runCommand
                }

                showNotification("Running ${tool.name}", "Executing command...", 50)

                val result = executeCommand(command)

                showNotification("Tool Running", "${tool.name} is running", 100)

                sendBroadcast(Intent("com.toolhub.TOOL_RUN_RESULT").apply {
                    putExtra("tool_id", tool.id)
                    putExtra("output", result)
                })

            } catch (e: Exception) {
                showNotification("Run Failed", "${tool.name}: ${e.message}", 100)
                sendBroadcast(Intent("com.toolhub.TOOL_RUN_RESULT").apply {
                    putExtra("tool_id", tool.id)
                    putExtra("error", e.message)
                })
            }
        }
    }

    private fun executeCommand(command: String): String {
        val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
        val inputStream = process.inputStream
        val errorStream = process.errorStream
        val output = String(inputStream.readAllBytes())
        val error = String(errorStream.readAllBytes())
        process.waitFor()
        return if (error.isNotBlank()) error else output
    }

    private fun checkToolInstalled(tool: Tool): Boolean {
        val installDir = File(filesDir, "tools/${tool.repoName}")
        return installDir.exists() && installDir.listFiles()?.isNotEmpty() == true
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        stopForeground(true)
        super.onDestroy()
    }
}