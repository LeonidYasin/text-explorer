package com.textexplorer.app.data.shell

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ShellRunnerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `shell session resolves cd pwd export unset and clear`() {
        val root = tempFolder.root
        val sub = File(root, "sub dir").apply { mkdir() }
        val hidden = File(sub, ".hidden").apply { mkdir() }

        val session = ShellSession(initialDirectory = root, homeDirectory = root)

        val cdRes = session.tryHandleBuiltin("cd \"sub dir\"")
        assertTrue(cdRes is BuiltinResult.DirectoryChanged)
        assertEquals(sub.canonicalPath, session.currentDirectory.canonicalPath)

        val cdHidden = session.tryHandleBuiltin("cd .hidden")
        assertTrue(cdHidden is BuiltinResult.DirectoryChanged)
        assertEquals(hidden.canonicalPath, session.currentDirectory.canonicalPath)

        val cdBack = session.tryHandleBuiltin("cd -")
        assertTrue(cdBack is BuiltinResult.DirectoryChanged)
        assertEquals(sub.canonicalPath, session.currentDirectory.canonicalPath)

        val pwdRes = session.tryHandleBuiltin("pwd")
        assertTrue(pwdRes is BuiltinResult.Output)
        assertEquals(sub.canonicalPath, (pwdRes as BuiltinResult.Output).text)

        val expRes = session.tryHandleBuiltin("export MY_KEY=\"hello world\"")
        assertEquals(BuiltinResult.Silent, expRes)
        assertEquals("hello world", session.envVars["MY_KEY"])

        session.tryHandleBuiltin("unset MY_KEY")
        assertNull(session.envVars["MY_KEY"])

        assertEquals(BuiltinResult.Clear, session.tryHandleBuiltin("clear"))
    }

    @Test
    fun `shell session returns error for missing directory and passes compound commands`() {
        val session = ShellSession(initialDirectory = tempFolder.root)

        val missing = session.tryHandleBuiltin("cd does_not_exist")
        assertTrue(missing is BuiltinResult.Error)

        assertNull(session.tryHandleBuiltin("cd sub && ls -la"))
        assertNull(session.tryHandleBuiltin("ls -la | grep foo"))
    }

    @Test
    fun `termux helper builds interpreter command and quotes paths safely`() {
        val py = File("/storage/emulated/0/my folder/test's.py")
        assertEquals(
            "python '/storage/emulated/0/my folder/test'\"'\"'s.py'",
            TermuxHelper.buildScriptShellCommand(py)
        )

        val sh = File("/storage/emulated/0/.hidden/run.sh")
        assertEquals(
            "bash '/storage/emulated/0/.hidden/run.sh'",
            TermuxHelper.buildScriptShellCommand(sh)
        )
    }

    @Test
    fun `shell process runner executes command and script`() = runBlocking {
        val runner = ShellProcessRunner()
        val script = File(tempFolder.root, "hello.sh").apply {
            writeText("echo \"OUT:\$GREET\"\necho \"ERR:warn\" >&2\n")
        }

        val stdout = mutableListOf<String>()
        val stderr = mutableListOf<String>()

        val cmd = runner.buildScriptCommand(script)
        val exitCode = runner.runCommand(
            command = cmd,
            workingDir = tempFolder.root,
            extraEnv = mapOf("GREET" to "42"),
            onStdout = { stdout.add(it) },
            onStderr = { stderr.add(it) }
        ).getOrThrow()

        assertEquals(0, exitCode)
        assertEquals(listOf("OUT:42"), stdout)
        assertEquals(listOf("ERR:warn"), stderr)
    }
}
