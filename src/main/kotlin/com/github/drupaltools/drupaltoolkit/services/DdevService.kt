package com.github.drupaltools.drupaltoolkit.services

import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import java.io.File

class DdevService(private val project: Project) {

    private val logger = thisLogger()

    fun start(): Boolean = executeCommand("start")

    fun stop(): Boolean = executeCommand("stop")

    fun restart(): Boolean = executeCommand("restart")

    fun describe(): String? = executeCommandWithOutput("describe")

    fun exec(command: String): String? = executeCommandWithOutput("exec", command)

    fun logs(tail: Int = 50): String? = executeCommandWithOutput("logs", "-f", "--tail=$tail")

    fun ssh(): Boolean = executeCommand("ssh")

    fun isRunning(): Boolean {
        val output = describe() ?: return false
        return output.contains("status: running")
    }

    fun isInstalled(): Boolean {
        return try {
            val process = ProcessBuilder("ddev", "--version").start()
            val exitCode = process.waitFor()
            exitCode == 0
        } catch (e: Exception) {
            logger.error("Ddev is not installed or not in PATH", e)
            false
        }
    }

    private fun executeCommand(vararg args: String): Boolean {
        val command = mutableListOf("ddev")
        command.addAll(args)

        return try {
            val basePath = project.basePath ?: return false
            val projectDir = File(basePath)

            val processBuilder = ProcessBuilder(command)
            processBuilder.directory(projectDir)
            processBuilder.redirectErrorStream(true)

            val process = processBuilder.start()
            val exitCode = process.waitFor()

            if (exitCode == 0) {
                logger.info("Ddev command succeeded: ${command.joinToString(" ")}")
                true
            } else {
                val output = process.inputStream.bufferedReader().readText()
                logger.error("Ddev command failed: ${command.joinToString(" ")}\nOutput: $output")
                false
            }
        } catch (e: Exception) {
            logger.error("Error executing ddev command", e)
            false
        }
    }

    private fun executeCommandWithOutput(vararg args: String): String? {
        val command = mutableListOf("ddev")
        command.addAll(args)

        return try {
            val basePath = project.basePath ?: return null
            val projectDir = File(basePath)

            val processBuilder = ProcessBuilder(command)
            processBuilder.directory(projectDir)
            processBuilder.redirectErrorStream(true)

            val process = processBuilder.start()
            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()

            if (exitCode == 0) {
                output
            } else {
                logger.error("Ddev command failed: ${command.joinToString(" ")}\nOutput: $output")
                null
            }
        } catch (e: Exception) {
            logger.error("Error executing ddev command", e)
            null
        }
    }
}
