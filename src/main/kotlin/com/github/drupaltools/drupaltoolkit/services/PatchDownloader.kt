package com.github.drupaltools.drupaltoolkit.services

import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class PatchDownloader(private val project: Project) {

    private val logger = thisLogger()

    fun downloadPatch(url: String, targetDir: File): File? {
        return try {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/octet-stream")
            connection.connectTimeout = 30000
            connection.readTimeout = 30000

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                logger.warn("Failed to download patch: HTTP $responseCode")
                return null
            }

            val fileName = extractFileName(url) ?: "patch.diff"
            val targetFile = File(targetDir, fileName)

            connection.inputStream.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            logger.info("Downloaded patch to: ${targetFile.absolutePath}")
            targetFile
        } catch (e: Exception) {
            logger.error("Failed to download patch from $url", e)
            null
        }
    }

    fun downloadPatchToProjectRoot(url: String): File? {
        val basePath = project.basePath ?: return null
        val targetDir = File(basePath)

        if (!targetDir.exists()) {
            logger.error("Project base path does not exist: $basePath")
            return null
        }

        return downloadPatch(url, targetDir)
    }

    private fun extractFileName(url: String): String? {
        return try {
            val urlObj = URL(url)
            val path = urlObj.path
            path.substringAfterLast("/")
        } catch (e: Exception) {
            null
        }
    }
}
