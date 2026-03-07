package com.github.drupaltools.drupaltoolkit.services

import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import java.io.File

class CiExecutor(private val project: Project) {

    private val logger = thisLogger()
    private val ciConfigParser = CiConfigParser(project)

    fun runJobLocally(jobName: String): CiExecutionResult {
        val ciConfig = ciConfigParser.parseCiConfig()

        if (ciConfig == null) {
            return CiExecutionResult(
                success = false,
                output = "No .gitlab-ci.yml found or failed to parse",
                exitCode = -1
            )
        }

        val job = ciConfig.jobs.find { it.name == jobName }
        if (job == null) {
            return CiExecutionResult(
                success = false,
                output = "Job '$jobName' not found in .gitlab-ci.yml",
                exitCode = -1
            )
        }

        return try {
            val basePath = project.basePath ?: throw IllegalStateException("Project base path not found")
            val projectDir = File(basePath)

            val command = mutableListOf("bash", "-c")

            val script = buildScript(job, ciConfig)
            command.add(script)

            val processBuilder = ProcessBuilder(command)
            processBuilder.directory(projectDir)
            processBuilder.environment()["CI"] = "true"
            processBuilder.environment()["CI_JOB_NAME"] = jobName
            processBuilder.environment()["CI_JOB_STAGE"] = job.stage

            ciConfig.variables.forEach { (key, value) ->
                processBuilder.environment()[key] = value
            }

            job.variables.forEach { (key, value) ->
                processBuilder.environment()[key] = value
            }

            processBuilder.redirectErrorStream(true)

            val process = processBuilder.start()
            val outputBuilder = StringBuilder()

            process.inputStream.bufferedReader().use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    outputBuilder.append(line).append("\n")
                }
            }

            val exitCode = process.waitFor()

            CiExecutionResult(
                success = exitCode == 0,
                output = outputBuilder.toString(),
                exitCode = exitCode,
                jobName = jobName
            )
        } catch (e: Exception) {
            logger.error("Failed to execute CI job: $jobName", e)
            CiExecutionResult(
                success = false,
                output = "Error executing CI job: ${e.message}",
                exitCode = -1,
                jobName = jobName
            )
        }
    }

    fun runAllJobs(): List<CiExecutionResult> {
        val ciConfig = ciConfigParser.parseCiConfig()
        if (ciConfig == null) {
            return listOf(
                CiExecutionResult(
                    success = false,
                    output = "No .gitlab-ci.yml found or failed to parse",
                    exitCode = -1
                )
            )
        }

        return ciConfig.jobs.map { job ->
            runJobLocally(job.name)
        }
    }

    private fun buildScript(job: CiJob, ciConfig: CiConfig): String {
        val scriptBuilder = StringBuilder()

        job.beforeScript.forEach { line ->
            scriptBuilder.append(line).append("\n")
        }

        job.script.forEach { line ->
            scriptBuilder.append(line).append("\n")
        }

        job.afterScript.forEach { line ->
            scriptBuilder.append(line).append("\n")
        }

        return scriptBuilder.toString()
    }

    fun getAvailableJobs(): List<String> {
        val ciConfig = ciConfigParser.parseCiConfig()
        return if (ciConfig != null) {
            ciConfig.jobs.map { it.name }
        } else {
            emptyList()
        }
    }

    fun getCiConfigSummary(): String {
        val ciConfig = ciConfigParser.parseCiConfig()
        if (ciConfig == null) {
            return "No .gitlab-ci.yml found"
        }

        val nonNullConfig = ciConfig
        val summary = StringBuilder()
        summary.append("Stages: ${nonNullConfig.stages.joinToString(", ")}\n")
        summary.append("Jobs: ${nonNullConfig.jobs.size}\n")
        summary.append("Variables: ${nonNullConfig.variables.size}\n")

        for (job in nonNullConfig.jobs) {
            summary.append("\nJob: ${job.name}\n")
            summary.append("  Stage: ${job.stage}\n")
            if (job.image.isNotEmpty()) {
                summary.append("  Image: ${job.image}\n")
            }
            if (job.services.isNotEmpty()) {
                summary.append("  Services: ${job.services.joinToString(", ")}\n")
            }
            if (job.hasArtifacts) {
                summary.append("  Artifacts: Yes\n")
            }
            if (job.hasCache) {
                summary.append("  Cache: Yes\n")
            }
            if (job.variables.isNotEmpty()) {
                summary.append("  Variables: ${job.variables.keys.joinToString(", ")}\n")
            }
        }

        return summary.toString()
    }
}

data class CiExecutionResult(
    val success: Boolean,
    val output: String,
    val exitCode: Int,
    val jobName: String? = null,
    val duration: Long = 0
)
