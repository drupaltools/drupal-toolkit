package com.github.drupaltools.drupaltoolkit.api

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.intellij.openapi.diagnostic.thisLogger
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64

class GitLabApiClient(private val token: String) {

    private val logger = thisLogger()
    private val baseUrl = "https://git.drupalcode.org/api/v4"
    private val gson = Gson()

    private fun makeJsonRequest(endpoint: String): JsonArray? {
        return try {
            val url = URL("$baseUrl$endpoint")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("PRIVATE-TOKEN", token)

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().readText()
                gson.fromJson(response, JsonArray::class.java)
            } else {
                logger.warn("GitLab API request failed: $responseCode")
                null
            }
        } catch (e: Exception) {
            logger.error("GitLab API request failed", e)
            null
        }
    }

    private fun makeJsonObjectRequest(endpoint: String): JsonObject? {
        return try {
            val url = URL("$baseUrl$endpoint")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("PRIVATE-TOKEN", token)

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().readText()
                gson.fromJson(response, JsonObject::class.java)
            } else {
                logger.warn("GitLab API request failed: $responseCode")
                null
            }
        } catch (e: Exception) {
            logger.error("GitLab API request failed", e)
            null
        }
    }

    fun getProject(projectPath: String): GitLabProject? {
        val encodedPath = projectPath.replace("/", "%2F")
        val json = makeJsonObjectRequest("/projects/$encodedPath") ?: return null
        return parseGitLabProject(json)
    }

    fun getBranches(projectId: String): List<Branch> {
        val json = makeJsonRequest("/projects/$projectId/repository/branches") ?: return emptyList()
        return parseBranches(json)
    }

    fun getCommits(projectId: String, limit: Int = 20): List<Commit> {
        val json = makeJsonRequest("/projects/$projectId/repository/commits?per_page=$limit") ?: return emptyList()
        return parseCommits(json)
    }

    fun getMergeRequests(projectId: String, state: String = "opened"): List<MergeRequest> {
        val json = makeJsonRequest("/projects/$projectId/merge_requests?state=$state") ?: return emptyList()
        return parseMergeRequests(json)
    }

    fun getPipelines(projectId: String): List<Pipeline> {
        val json = makeJsonRequest("/projects/$projectId/pipelines") ?: return emptyList()
        return parsePipelines(json)
    }

    fun getFileContent(projectId: String, filePath: String, ref: String = "main"): String? {
        val encodedPath = filePath.replace("/", "%2F")
        val json = makeJsonObjectRequest("/projects/$projectId/repository/files/$encodedPath?ref=$ref") ?: return null
        val content = json.get("content")?.asString ?: return null
        return String(Base64.getDecoder().decode(content))
    }

    private fun parseGitLabProject(json: JsonObject): GitLabProject {
        return GitLabProject(
            id = json.get("id")?.asLong ?: 0,
            name = json.get("name")?.asString ?: "",
            path = json.get("path")?.asString ?: "",
            description = json.get("description")?.asString,
            webUrl = json.get("web_url")?.asString ?: "",
            defaultBranch = json.get("default_branch")?.asString ?: "main"
        )
    }

    private fun parseBranches(json: JsonArray): List<Branch> {
        val branches = mutableListOf<Branch>()
        for (item in json) {
            val obj = item.asJsonObject
            branches.add(Branch(
                name = obj.get("name")?.asString ?: "",
                protected = obj.get("protected")?.asBoolean ?: false,
                commitSha = obj.getAsJsonObject("commit")?.get("id")?.asString ?: ""
            ))
        }
        return branches
    }

    private fun parseCommits(json: JsonArray): List<Commit> {
        val commits = mutableListOf<Commit>()
        for (item in json) {
            val obj = item.asJsonObject
            commits.add(Commit(
                sha = obj.get("id")?.asString ?: "",
                message = obj.get("message")?.asString ?: "",
                authorName = obj.getAsJsonObject("author")?.get("name")?.asString ?: "",
                committedDate = obj.get("committed_date")?.asString ?: ""
            ))
        }
        return commits
    }

    private fun parseMergeRequests(json: JsonArray): List<MergeRequest> {
        val mrs = mutableListOf<MergeRequest>()
        for (item in json) {
            val obj = item.asJsonObject
            mrs.add(MergeRequest(
                iid = obj.get("iid")?.asLong ?: 0,
                title = obj.get("title")?.asString ?: "",
                state = obj.get("state")?.asString ?: "",
                sourceBranch = obj.get("source_branch")?.asString ?: "",
                targetBranch = obj.get("target_branch")?.asString ?: "",
                webUrl = obj.get("web_url")?.asString ?: ""
            ))
        }
        return mrs
    }

    private fun parsePipelines(json: JsonArray): List<Pipeline> {
        val pipelines = mutableListOf<Pipeline>()
        for (item in json) {
            val obj = item.asJsonObject
            pipelines.add(Pipeline(
                id = obj.get("id")?.asLong ?: 0,
                status = obj.get("status")?.asString ?: "",
                ref = obj.get("ref")?.asString ?: "",
                webUrl = obj.get("web_url")?.asString ?: ""
            ))
        }
        return pipelines
    }

    data class GitLabProject(
        val id: Long,
        val name: String,
        val path: String,
        val description: String?,
        val webUrl: String,
        val defaultBranch: String
    )

    data class Branch(
        val name: String,
        val protected: Boolean,
        val commitSha: String
    )

    data class Commit(
        val sha: String,
        val message: String,
        val authorName: String,
        val committedDate: String
    )

    data class MergeRequest(
        val iid: Long,
        val title: String,
        val state: String,
        val sourceBranch: String,
        val targetBranch: String,
        val webUrl: String
    )

    data class Pipeline(
        val id: Long,
        val status: String,
        val ref: String,
        val webUrl: String
    )
}
