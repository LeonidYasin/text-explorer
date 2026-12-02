package com.textexplorer.app.data.shell

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.textexplorer.app.data.files.FileTypeDetector
import com.textexplorer.app.data.files.StorageHelper
import java.io.File

sealed interface TermuxLaunchResult {
    data object Launched : TermuxLaunchResult
    data object NotInstalled : TermuxLaunchResult
    data object NeedsPermission : TermuxLaunchResult
    data class FailedWithClipboardFallback(val command: String, val reason: String) : TermuxLaunchResult
}

object TermuxHelper {

    const val TERMUX_PACKAGE = "com.termux"
    const val TERMUX_RUN_COMMAND_PERMISSION = "com.termux.permission.RUN_COMMAND"
    private const val TERMUX_RUN_SERVICE = "com.termux.app.RunCommandService"
    private const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"

    private const val EXTRA_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
    private const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    private const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    private const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    private const val EXTRA_SESSION_ACTION = "com.termux.RUN_COMMAND_SESSION_ACTION"

    private const val TERMUX_BIN = "/data/data/com.termux/files/usr/bin"

    fun isTermuxInstalled(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    TERMUX_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(TERMUX_PACKAGE, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun hasRunCommandPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            TERMUX_RUN_COMMAND_PERMISSION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun buildScriptShellCommand(scriptFile: File): String {
        val quotedPath = quoteForShell(scriptFile.absolutePath)
        val ext = FileTypeDetector.extractExtension(scriptFile.name)
        val runner = when (ext) {
            "py" -> "python $quotedPath"
            "js", "mjs" -> "node $quotedPath"
            "rb" -> "ruby $quotedPath"
            "pl" -> "perl $quotedPath"
            "lua" -> "lua $quotedPath"
            "zsh" -> "zsh $quotedPath"
            "fish" -> "fish $quotedPath"
            "sh", "bash", "mksh", "ksh" -> "bash $quotedPath"
            else -> "sh $quotedPath"
        }
        return runner
    }

    fun openDirectoryInTermux(context: Context, directory: File): TermuxLaunchResult {
        if (!isTermuxInstalled(context)) return TermuxLaunchResult.NotInstalled
        if (!hasRunCommandPermission(context)) return TermuxLaunchResult.NeedsPermission

        val dirPath = directory.absolutePath
        val fallbackCmd = "cd ${quoteForShell(dirPath)}"
        val intent = Intent(ACTION_RUN_COMMAND).apply {
            component = ComponentName(TERMUX_PACKAGE, TERMUX_RUN_SERVICE)
            putExtra(EXTRA_COMMAND_PATH, "$TERMUX_BIN/bash")
            putExtra(EXTRA_ARGUMENTS, arrayOf("-l"))
            putExtra(EXTRA_WORKDIR, dirPath)
            putExtra(EXTRA_BACKGROUND, false)
            putExtra(EXTRA_SESSION_ACTION, "0")
        }
        return startTermuxServiceOrFallback(context, intent, fallbackCmd)
    }

    fun runScriptInTermux(context: Context, scriptFile: File): TermuxLaunchResult {
        if (!isTermuxInstalled(context)) return TermuxLaunchResult.NotInstalled
        if (!hasRunCommandPermission(context)) return TermuxLaunchResult.NeedsPermission

        val workdir = scriptFile.parentFile?.absolutePath ?: "/"
        val runCmd = buildScriptShellCommand(scriptFile)
        val interactiveWrapper = "$runCmd; echo \"\"; echo \"[Код завершения: \$?]\"; exec bash -l"
        val intent = Intent(ACTION_RUN_COMMAND).apply {
            component = ComponentName(TERMUX_PACKAGE, TERMUX_RUN_SERVICE)
            putExtra(EXTRA_COMMAND_PATH, "$TERMUX_BIN/bash")
            putExtra(EXTRA_ARGUMENTS, arrayOf("-lc", interactiveWrapper))
            putExtra(EXTRA_WORKDIR, workdir)
            putExtra(EXTRA_BACKGROUND, false)
            putExtra(EXTRA_SESSION_ACTION, "0")
        }
        return startTermuxServiceOrFallback(
            context = context,
            intent = intent,
            fallbackCommand = "cd ${quoteForShell(workdir)} && $runCmd"
        )
    }

    private fun startTermuxServiceOrFallback(
        context: Context,
        intent: Intent,
        fallbackCommand: String
    ): TermuxLaunchResult {
        return try {
            context.startService(intent)
            TermuxLaunchResult.Launched
        } catch (e: Exception) {
            StorageHelper.copyToClipboard(context, "Termux command", fallbackCommand)
            val launchIntent = context.packageManager.getLaunchIntentForPackage(TERMUX_PACKAGE)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntent != null) {
                runCatching { context.startActivity(launchIntent) }
            }
            TermuxLaunchResult.FailedWithClipboardFallback(
                command = fallbackCommand,
                reason = e.message ?: "Нужно allow-external-apps=true в ~/.termux/termux.properties"
            )
        }
    }

    fun quoteForShell(value: String): String {
        return "'" + value.replace("'", "'\"'\"'") + "'"
    }
}
