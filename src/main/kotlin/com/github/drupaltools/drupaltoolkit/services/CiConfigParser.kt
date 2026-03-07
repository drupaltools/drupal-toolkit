package com.github.drupaltools.drupaltoolkit.services

import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import java.io.File

class CiConfigParser(private val project: Project) {

    private val logger = thisLogger()

    fun parseCiConfig(): CiConfig? {
        val basePath = project.basePath ?: return null
        val ciConfigFile = File(basePath, ".gitlab-ci.yml")

        if (!ciConfigFile.exists()) {
            logger.info("No .gitlab-ci.yml found in project")
            return null
        }

        return try {
            val content = ciConfigFile.readText()
            parseYamlContentInternal(content)
        } catch (e: Exception) {
            logger.error("Failed to parse .gitlab-ci.yml", e)
            null
        }
    }

    internal fun parseYamlContentInternal(content: String): CiConfig {
        val stages = mutableListOf<String>()
        val jobs = mutableListOf<CiJob>()
        val variables = mutableMapOf<String, String>()

        var currentStage: String? = null
        var jobName: String? = null
        var job: CiJob? = null
        var inJobSection = false

        for (line in content.lines()) {
            val trimmed = line.trim()

            if (trimmed.startsWith("stages:")) {
                val stagesLine = trimmed.substringAfter("stages:")
                val stagesList = stagesLine.split(",")
                stages.addAll(stagesList.map { it.trim().removeSurrounding("[", "]").removeSurrounding("\"", "\"").removeSurrounding("'", "'") })
            } else if (trimmed.startsWith("variables:")) {
                inJobSection = false
                jobName = null
                job = null
            } else if (trimmed.startsWith("  ") && !inJobSection) {
                val variableParts = trimmed.trim().split(":")
                if (variableParts.size == 2) {
                    val key = variableParts[0].trim()
                    val value = variableParts[1].trim().removeSurrounding("\"", "\"").removeSurrounding("'", "'")
                    variables[key] = value
                }
            } else if (trimmed.endsWith(":") && !trimmed.startsWith("  ")) {
                currentStage = trimmed.removeSuffix(":")
            } else if (trimmed.startsWith("  ") && currentStage != null) {
                val jobLine = trimmed.trim()
                if (jobLine.endsWith(":")) {
                    jobName = jobLine.removeSuffix(":")
                    job = CiJob(name = jobName, stage = currentStage!!)
                    jobs.add(job)
                    inJobSection = true
                } else if (job != null && inJobSection) {
                    when {
                        jobLine.startsWith("script:") -> {
                            val scriptContent = jobLine.substringAfter("script:").trim().removeSurrounding("[", "]")
                            job!!.script = parseMultilineScript(scriptContent)
                        }
                        jobLine.startsWith("image:") -> {
                            job!!.image = jobLine.substringAfter("image:").trim().removeSurrounding("\"", "'")
                        }
                        jobLine.startsWith("services:") -> {
                            val servicesContent = jobLine.substringAfter("services:").trim()
                            job!!.services = parseList(servicesContent)
                        }
                        jobLine.startsWith("before_script:") -> {
                            val beforeScriptContent = jobLine.substringAfter("before_script:").trim()
                            job!!.beforeScript = parseMultilineScript(beforeScriptContent)
                        }
                        jobLine.startsWith("after_script:") -> {
                            val afterScriptContent = jobLine.substringAfter("after_script:").trim()
                            job!!.afterScript = parseMultilineScript(afterScriptContent)
                        }
                        jobLine.startsWith("artifacts:") -> {
                            job!!.hasArtifacts = true
                        }
                        jobLine.startsWith("cache:") -> {
                            job!!.hasCache = true
                        }
                        jobLine.startsWith("variables:") -> {
                            val variablesContent = jobLine.substringAfter("variables:").trim()
                            job!!.variables = parseVariables(variablesContent)
                        }
                        jobLine.startsWith("only:") -> {
                            job!!.only = parseList(jobLine.substringAfter("only:").trim())
                        }
                        jobLine.startsWith("except:") -> {
                            job!!.except = parseList(jobLine.substringAfter("except:").trim())
                        }
                    }
                }
            }
        }

        return CiConfig(
            stages = stages,
            jobs = jobs,
            variables = variables
        )
    }

    private fun parseMultilineScript(scriptContent: String): List<String> {
        return if (scriptContent.startsWith("[") && scriptContent.endsWith("]")) {
            scriptContent.substring(1, scriptContent.length - 1)
                .split(",")
                .map { it.trim().removeSurrounding("\"", "\"").removeSurrounding("'", "'") }
        } else {
            listOf(scriptContent.removeSurrounding("\"", "\"").removeSurrounding("'", "'"))
        }
    }

    private fun parseList(listContent: String): List<String> {
        return if (listContent.startsWith("[") && listContent.endsWith("]")) {
            listContent.substring(1, listContent.length - 1)
                .split(",")
                .map { it.trim().removeSurrounding("\"", "\"").removeSurrounding("'", "'") }
        } else {
            listOf(listContent.removeSurrounding("\"", "\"").removeSurrounding("'", "'"))
        }
    }

    private fun parseVariables(variablesContent: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val pairs = variablesContent.removeSurrounding("{", "}").split(",")
        for (pair in pairs) {
            val parts = pair.split(":")
            if (parts.size == 2) {
                val key = parts[0].trim()
                val value = parts[1].trim().removeSurrounding("\"", "\"").removeSurrounding("'", "'")
                result[key] = value
            }
        }
        return result
    }
}

data class CiConfig(
    val stages: List<String>,
    val jobs: List<CiJob>,
    val variables: Map<String, String>
)

data class CiJob(
    val name: String,
    val stage: String,
    var script: List<String> = emptyList(),
    var image: String = "",
    var services: List<String> = emptyList(),
    var beforeScript: List<String> = emptyList(),
    var afterScript: List<String> = emptyList(),
    var hasArtifacts: Boolean = false,
    var hasCache: Boolean = false,
    var variables: Map<String, String> = emptyMap(),
    var only: List<String> = emptyList(),
    var except: List<String> = emptyList()
)
