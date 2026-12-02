package com.textexplorer.app.data.shell

import com.textexplorer.app.data.files.FileTypeDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.BufferedWriter
import java.io.File
import java.io.OutputStreamWriter

enum class TerminalLineKind {
    COMMAND,
    STDOUT,
    STDERR,
    SYSTEM
}

data class TerminalLine(
    val id: Long,
    val text: String,
    val kind: TerminalLineKind
)

sealed interface BuiltinResult {
    data object Clear : BuiltinResult
    data class Output(val text: String) : BuiltinResult
    data class DirectoryChanged(val newDir: File) : BuiltinResult
    data class Error(val message: String) : BuiltinResult
    data object Silent : BuiltinResult
}

class ShellSession(
    initialDirectory: File,
    private val homeDirectory: File = initialDirectory
) {
    var currentDirectory: File = initialDirectory
        private set
    private var previousDirectory: File? = null
    val envVars: MutableMap<String, String> = mutableMapOf()

    fun setDirectory(dir: File) {
        if (dir.exists() && dir.isDirectory) {
            previousDirectory = currentDirectory
            currentDirectory = dir
        }
    }

    fun tryHandleBuiltin(rawCommand: String): BuiltinResult? {
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) return BuiltinResult.Silent

        // Compound commands should go straight to /system/bin/sh
        if (trimmed.contains("&&") ||
            trimmed.contains("||") ||
            trimmed.contains(';') ||
            trimmed.contains('|') ||
            trimmed.contains('\n')
        ) {
            return null
        }

        if (trimmed == "clear") {
            return BuiltinResult.Clear
        }

        if (trimmed == "pwd") {
            return BuiltinResult.Output(currentDirectory.absolutePath)
        }

        if (trimmed == "cd" || trimmed.startsWith("cd ") || trimmed.startsWith("cd\t")) {
            val argRaw = trimmed.removePrefix("cd").trim()
            val target = resolveCdTarget(argRaw)
                ?: return BuiltinResult.Error("cd: предыдущая папка не задана")
            return when {
                !target.exists() -> BuiltinResult.Error("cd: нет такого файла или каталога: ${target.path}")
                !target.isDirectory -> BuiltinResult.Error("cd: не является каталогом: ${target.path}")
                !target.canRead() -> BuiltinResult.Error("cd: нет прав на чтение: ${target.path}")
                else -> {
                    val canonical = runCatching { target.canonicalFile }.getOrDefault(target)
                    previousDirectory = currentDirectory
                    currentDirectory = canonical
                    BuiltinResult.DirectoryChanged(canonical)
                }
            }
        }

        if (trimmed.startsWith("export ") || trimmed.startsWith("export\t")) {
            val rest = trimmed.removePrefix("export").trim()
            val eq = rest.indexOf('=')
            if (eq > 0) {
                val key = rest.substring(0, eq).trim()
                val rawVal = rest.substring(eq + 1).trim()
                if (isValidEnvName(key)) {
                    envVars[key] = stripQuotes(rawVal)
                    return BuiltinResult.Silent
                }
            }
            return null
        }

        if (trimmed.startsWith("unset ") || trimmed.startsWith("unset\t")) {
            val key = trimmed.removePrefix("unset").trim()
            if (isValidEnvName(key)) {
                envVars.remove(key)
                return BuiltinResult.Silent
            }
        }

        return null
    }

    internal fun resolveCdTarget(rawArg: String): File? {
        val arg = stripQuotes(rawArg.trim())
        return when {
            arg.isEmpty() || arg == "~" -> homeDirectory
            arg == "-" -> previousDirectory
            arg.startsWith("~/") -> File(homeDirectory, arg.removePrefix("~/"))
            arg.startsWith("/") -> File(arg)
            else -> File(currentDirectory, arg)
        }
    }

    private fun isValidEnvName(name: String): Boolean {
        if (name.isEmpty()) return false
        return name[0].isLetter() || name[0] == '_'
    }

    private fun stripQuotes(value: String): String {
        if (value.length >= 2) {
            if ((value.startsWith('"') && value.endsWith('"')) ||
                (value.startsWith('\'') && value.endsWith('\''))
            ) {
                return value.substring(1, value.length - 1)
            }
        }
        return value
    }
}

class ShellProcessRunner {

    @Volatile
    private var activeProcess: Process? = null

    @Volatile
    private var stdinWriter: BufferedWriter? = null

    fun pickShellBinary(): String {
        val androidShell = File("/system/bin/sh")
        if (androidShell.exists() && androidShell.canExecute()) {
            return androidShell.absolutePath
        }
        val unixShell = File("/bin/sh")
        if (unixShell.exists() && unixShell.canExecute()) {
            return unixShell.absolutePath
        }
        return "sh"
    }

    fun buildScriptCommand(scriptFile: File): String {
        val quoted = TermuxHelper.quoteForShell(scriptFile.absolutePath)
        val ext = FileTypeDetector.extractExtension(scriptFile.name)
        return when (ext) {
            "sh", "bash", "mksh", "ksh", "zsh" -> "${pickShellBinary()} $quoted"
            else -> "${pickShellBinary()} $quoted"
        }
    }

    suspend fun runCommand(
        command: String,
        workingDir: File,
        extraEnv: Map<String, String>,
        onStdout: (String) -> Unit,
        onStderr: (String) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val shell = pickShellBinary()
            val builder = ProcessBuilder(shell, "-c", command).apply {
                directory(workingDir)
                val env = environment()
                env["HOME"] = workingDir.absolutePath
                env["PWD"] = workingDir.absolutePath
                env["TERM"] = "dumb"
                extraEnv.forEach { (k, v) -> env[k] = v }
            }

            val process = builder.start()
            activeProcess = process
            stdinWriter = BufferedWriter(OutputStreamWriter(process.outputStream))

            try {
                coroutineScope {
                    val stdoutJob = async(Dispatchers.IO) {
                        process.inputStream.bufferedReader().use { reader ->
                            var line = reader.readLine()
                            while (line != null) {
                                onStdout(line)
                                line = reader.readLine()
                            }
                        }
                    }
                    val stderrJob = async(Dispatchers.IO) {
                        process.errorStream.bufferedReader().use { reader ->
                            var line = reader.readLine()
                            while (line != null) {
                                onStderr(line)
                                line = reader.readLine()
                            }
                        }
                    }
                    stdoutJob.await()
                    stderrJob.await()
                }
                process.waitFor()
            } finally {
                runCatching { stdinWriter?.close() }
                stdinWriter = null
                activeProcess = null
            }
        }
    }

    suspend fun sendInputLine(input: String): Boolean = withContext(Dispatchers.IO) {
        val writer = stdinWriter ?: return@withContext false
        runCatching {
            writer.write(input)
            writer.newLine()
            writer.flush()
            true
        }.getOrDefault(false)
    }

    fun stopActiveProcess() {
        val proc = activeProcess ?: return
        runCatching { proc.destroy() }
        runCatching { proc.destroyForcibly() }
    }
}
