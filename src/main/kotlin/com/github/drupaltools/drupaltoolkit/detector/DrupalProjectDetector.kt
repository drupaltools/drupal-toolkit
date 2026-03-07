package com.github.drupaltools.drupaltoolkit.detector

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.vfs.LocalFileSystem
import java.io.File

data class DrupalProject(
    val machineName: String,
    val version: String?,
    val projectType: ProjectType,
    val composerJsonPath: String,
    val gitlabProjectUrl: String,
    val isContrib: Boolean
)

enum class ProjectType {
    MODULE,
    THEME,
    DISTRIBUTION,
    CUSTOM,
    DRUPAL_CORE,
    UNKNOWN
}

class DrupalProjectDetector {

    private val logger = thisLogger()

    fun detectProject(project: Project): DrupalProject? {
        val basePath = project.basePath ?: return null
        return detectFromPath(basePath)
    }

    fun detectFromPath(path: String): DrupalProject? {
        val baseDir = File(path)
        val composerFile = File(baseDir, "composer.json")

        if (!composerFile.exists()) {
            logger.info("No composer.json found in $path")
            return null
        }

        try {
            val json = Gson().fromJson(composerFile.readText(), JsonObject::class.java)

            val name = json.get("name")?.asString
                ?: run {
                    logger.warn("composer.json missing 'name' field")
                    return null
                }

            val version = json.get("version")?.asString
            val type = detectProjectType(baseDir, json)

            val machineName = name.substringAfter("/")

            val isContrib = !name.startsWith("drupal/") && 
                           !name.startsWith("drupal-core-") &&
                           type != ProjectType.CUSTOM

            val gitlabUrl = "https://git.drupalcode.org/project/$machineName"

            return DrupalProject(
                machineName = machineName,
                version = version,
                projectType = type,
                composerJsonPath = composerFile.absolutePath,
                gitlabProjectUrl = gitlabUrl,
                isContrib = isContrib
            )
        } catch (e: Exception) {
            logger.error("Failed to parse composer.json", e)
            return null
        }
    }

    private fun detectProjectType(baseDir: File, composerJson: JsonObject): ProjectType {
        // Check for Drupal core
        val require = composerJson.getAsJsonObject("require")
        if (require?.has("drupal/core") == true) {
            return ProjectType.DRUPAL_CORE
        }

        // Check package type
        val packageType = composerJson.get("type")?.asString
        when (packageType) {
            "drupal-module" -> return ProjectType.MODULE
            "drupal-theme" -> return ProjectType.THEME
            "drupal-profile" -> return ProjectType.DISTRIBUTION
        }

        // Check for custom project (in custom directories)
        val relativePath = baseDir.absolutePath
        when {
            relativePath.contains("/modules/custom/") || 
            relativePath.contains("\\modules\\custom\\") -> return ProjectType.CUSTOM
            relativePath.contains("/themes/custom/") ||
            relativePath.contains("\\themes\\custom\\") -> return ProjectType.CUSTOM
        }

        // Check for info.yml files
        val infoFiles = baseDir.listFiles { _, name -> 
            name.endsWith(".info.yml") || name.endsWith(".info") 
        }
        
        if (!infoFiles.isNullOrEmpty()) {
            // Check content for type
            for (infoFile in infoFiles) {
                val content = infoFile.readText()
                when {
                    content.contains("type: module") -> return ProjectType.MODULE
                    content.contains("type: theme") -> return ProjectType.THEME
                    content.contains("type: profile") -> return ProjectType.DISTRIBUTION
                }
            }
            return ProjectType.MODULE // Default for .info.yml files
        }

        return ProjectType.UNKNOWN
    }

    fun getProjectFromOpenFiles(): DrupalProject? {
        val projects = ProjectManager.getInstance().openProjects
        for (project in projects) {
            val drupalProject = detectProject(project)
            if (drupalProject != null) {
                return drupalProject
            }
        }
        return null
    }

    fun getProjectFromFile(filePath: String): DrupalProject? {
        val file = File(filePath)
        var currentDir = file.parentFile

        while (currentDir != null) {
            val project = detectFromPath(currentDir.absolutePath)
            if (project != null) {
                return project
            }
            currentDir = currentDir.parentFile
        }

        return null
    }
}
