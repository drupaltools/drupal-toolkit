package com.github.drupaltools.drupaltoolkit.services

import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import java.io.File

class DdevDetector(private val project: Project) {

    private val logger = thisLogger()

    fun detectDdevConfig(): DdevConfig? {
        val basePath = project.basePath ?: return null
        val projectDir = File(basePath)

        val ddevConfigFile = File(projectDir, ".ddev/config.yaml")
        if (!ddevConfigFile.exists()) {
            logger.info("No .ddev/config.yaml found in project")
            return null
        }

        return try {
            val content = ddevConfigFile.readText()

            var name = ""
            var type = ""
            var phpVersion = ""
            var docroot = ""

            content.lines().forEach { line ->
                when {
                    line.trim().startsWith("name:") -> name = line.substringAfter("name:").trim().removeSurrounding("\"")
                    line.trim().startsWith("type:") -> type = line.substringAfter("type:").trim().removeSurrounding("\"")
                    line.trim().startsWith("php_version:") -> phpVersion = line.substringAfter("php_version:").trim().removeSurrounding("\"")
                    line.trim().startsWith("docroot:") -> docroot = line.substringAfter("docroot:").trim().removeSurrounding("\"")
                }
            }

            if (name.isEmpty()) {
                logger.warn("Could not parse project name from .ddev/config.yaml")
                return null
            }

            DdevConfig(
                name = name,
                type = type,
                phpVersion = phpVersion,
                docroot = docroot,
                configFile = ddevConfigFile
            )
        } catch (e: Exception) {
            logger.error("Failed to parse .ddev/config.yaml", e)
            null
        }
    }

    fun isDdevProject(): Boolean {
        return detectDdevConfig() != null
    }
}

data class DdevConfig(
    val name: String,
    val type: String,
    val phpVersion: String,
    val docroot: String,
    val configFile: File
)
