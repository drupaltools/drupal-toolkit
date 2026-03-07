package com.github.drupaltools.drupaltoolkit.services

import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import java.io.File

class GitService(private val project: Project) {

    private val logger = thisLogger()

    fun applyPatch(patchFile: File, check: Boolean = false): Boolean {
        val basePath = project.basePath ?: return false
        val projectDir = File(basePath)

        if (!patchFile.exists()) {
            logger.error("Patch file does not exist: ${patchFile.absolutePath}")
            return false
        }

        val processBuilder = ProcessBuilder()
        processBuilder.directory(projectDir)
        processBuilder.command("git", if (check) "apply" else "apply", "--check", patchFile.absolutePath)

        return try {
            val process = processBuilder.start()
            val exitCode = process.waitFor()

            if (exitCode == 0) {
                logger.info("Patch applied successfully: ${patchFile.name}")
                true
            } else {
                val error = process.errorStream.bufferedReader().readText()
                logger.error("Failed to apply patch: $error")
                false
            }
        } catch (e: Exception) {
            logger.error("Error applying patch", e)
            false
        }
    }

    fun applyPatchVirtualFile(virtualFile: VirtualFile): Boolean {
        val ioFile = File(virtualFile.path)
        return applyPatch(ioFile)
    }

    fun checkPatch(patchFile: File): Boolean {
        return applyPatch(patchFile, check = true)
    }

    fun getCurrentBranch(): String? {
        val basePath = project.basePath ?: return null
        val projectDir = File(basePath)

        val processBuilder = ProcessBuilder()
        processBuilder.directory(projectDir)
        processBuilder.command("git", "rev-parse", "--abbrev-ref", "HEAD")

        return try {
            val process = processBuilder.start()
            val output = process.inputStream.bufferedReader().readText().trim()
            process.waitFor()

            if (process.exitValue() == 0) output else null
        } catch (e: Exception) {
            logger.error("Error getting current git branch", e)
            null
        }
    }

    fun createBranch(branchName: String): Boolean {
        val basePath = project.basePath ?: return false
        val projectDir = File(basePath)

        val processBuilder = ProcessBuilder()
        processBuilder.directory(projectDir)
        processBuilder.command("git", "checkout", "-b", branchName)

        return try {
            val process = processBuilder.start()
            val exitCode = process.waitFor()

            if (exitCode == 0) {
                logger.info("Created and checked out branch: $branchName")
                true
            } else {
                val error = process.errorStream.bufferedReader().readText()
                logger.error("Failed to create branch: $error")
                false
            }
        } catch (e: Exception) {
            logger.error("Error creating git branch", e)
            false
        }
    }
}
