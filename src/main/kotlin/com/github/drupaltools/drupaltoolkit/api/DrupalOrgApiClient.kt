package com.github.drupaltools.drupaltoolkit.api

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.intellij.openapi.diagnostic.thisLogger
import java.net.HttpURLConnection
import java.net.URL

class DrupalOrgApiClient(private val apiKey: String = "") {

    private val logger = thisLogger()
    private val baseUrl = "https://www.drupal.org/api-d7"
    private val gson = Gson()

    private fun makeRequest(endpoint: String): JsonObject? {
        return try {
            val url = URL("$baseUrl$endpoint")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            if (apiKey.isNotEmpty()) {
                connection.setRequestProperty("Api-Key", apiKey)
            }

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().readText()
                gson.fromJson(response, JsonObject::class.java)
            } else {
                logger.warn("API request failed: $responseCode")
                null
            }
        } catch (e: Exception) {
            logger.error("API request failed", e)
            null
        }
    }

    fun getProjectInfo(machineName: String): ProjectInfo? {
        val json = makeRequest("/project_module/$machineName") ?: return null
        return parseProjectInfo(json)
    }

    fun searchProjects(query: String): List<ProjectSearchResult> {
        val json = makeRequest("/search/node?search=$query&type=project_project") ?: return emptyList()
        return parseSearchResults(json)
    }

    fun getProjectIssues(
        machineName: String,
        status: String = "All",
        priority: String = "",
        component: String = "",
        page: Int = 0,
        pageSize: Int = 20
    ): List<Issue> {
        val params = mutableListOf<String>()
        if (status.isNotEmpty() && status != "All") params.add("status=$status")
        if (priority.isNotEmpty()) params.add("priority=$priority")
        if (component.isNotEmpty()) params.add("component=$component")
        if (page > 0) params.add("page=$page")
        if (pageSize > 0) params.add("pagesize=$pageSize")

        val queryString = if (params.isNotEmpty()) "?${params.joinToString("&")}" else ""
        val json = makeRequest("/project/$machineName/issues$queryString") ?: return emptyList()
        return parseIssues(json)
    }

    fun getIssueComments(nid: Long): IssueComments? {
        val json = makeRequest("/node/$nid") ?: return null
        return parseIssueComments(json)
    }

    fun getNode(nid: Long): JsonObject? {
        return makeRequest("/node/$nid")
    }

    private fun parseProjectInfo(json: JsonObject): ProjectInfo? {
        return try {
            val project = json.getAsJsonObject("project_module") ?: return null
            ProjectInfo(
                machineName = project.get("field_project_machine_name")?.asString ?: "",
                title = project.get("title")?.asString ?: "",
                nid = project.get("nid")?.asLong ?: 0,
                version = project.get("field_project_version")?.asString,
                coreCompatibility = project.get("field_core_compatibility")?.asString,
                maintenanceStatus = project.get("field_maintenance_status")?.asString,
                developmentStatus = project.get("field_project_development_status")?.asString,
                installCount = project.get("field_install_count")?.asInt ?: 0,
                gitUrl = project.get("field_project_git_url")?.asString ?: ""
            )
        } catch (e: Exception) {
            logger.error("Failed to parse project info", e)
            null
        }
    }

    private fun parseSearchResults(json: JsonObject): List<ProjectSearchResult> {
        val results = mutableListOf<ProjectSearchResult>()
        try {
            val list = json.getAsJsonArray("list") ?: return results
            for (item in list) {
                val obj = item.asJsonObject
                results.add(ProjectSearchResult(
                    title = obj.get("title")?.asString ?: "",
                    nid = obj.get("nid")?.asLong ?: 0,
                    machineName = obj.get("field_project_machine_name")?.asString ?: ""
                ))
            }
        } catch (e: Exception) {
            logger.error("Failed to parse search results", e)
        }
        return results
    }

    private fun parseIssues(json: JsonObject): List<Issue> {
        val issues = mutableListOf<Issue>()
        try {
            val list = json.getAsJsonArray("list") ?: return issues
            for (item in list) {
                val obj = item.asJsonObject
                val term = obj.getAsJsonObject("field_issue_component")
                val component = if (term != null && term.has("name")) term.get("name").asString else ""
                issues.add(Issue(
                    nid = obj.get("nid")?.asLong ?: 0,
                    title = obj.get("title")?.asString ?: "",
                    status = obj.get("field_issue_status")?.asString ?: "",
                    priority = obj.get("field_issue_priority")?.asString ?: "",
                    component = component,
                    updated = obj.get("changed")?.asLong ?: 0
                ))
            }
        } catch (e: Exception) {
            logger.error("Failed to parse issues", e)
        }
        return issues
    }

    private fun parseIssueComments(json: JsonObject): IssueComments? {
        return try {
            val node = json.getAsJsonObject("node") ?: return null
            val comments = mutableListOf<Comment>()

            val commentsArray = node.getAsJsonArray("comments")
            if (commentsArray != null) {
                for (comment in commentsArray) {
                    val commentObj = comment.asJsonObject
                    val attachments = mutableListOf<String>()

                    val bodyObj = commentObj.getAsJsonObject("body")?.getAsJsonObject("und")?.getAsJsonArray("0")?.get(0)?.asJsonObject
                    val body = bodyObj?.get("safe_value")?.asString ?: ""

                    val files = commentObj.getAsJsonObject("files")?.getAsJsonObject("file")
                    if (files != null) {
                        for ((_, fileObj) in files.entrySet()) {
                            val file = fileObj.asJsonObject
                            val filename = file.get("filename")?.asString ?: ""
                            if (filename.endsWith(".patch") || filename.endsWith(".diff")) {
                                val url = file.get("url")?.asString ?: ""
                                if (url.isNotEmpty()) attachments.add(url)
                            }
                        }
                    }

                    comments.add(Comment(
                        cid = commentObj.get("cid")?.asLong ?: 0,
                        author = commentObj.get("name")?.asString ?: "Unknown",
                        body = body,
                        attachments = attachments
                    ))
                }
            }

            IssueComments(
                nid = node.get("nid")?.asLong ?: 0,
                title = node.get("title")?.asString ?: "",
                comments = comments
            )
        } catch (e: Exception) {
            logger.error("Failed to parse issue comments", e)
            null
        }
    }

    data class ProjectInfo(
        val machineName: String,
        val title: String,
        val nid: Long,
        val version: String?,
        val coreCompatibility: String?,
        val maintenanceStatus: String?,
        val developmentStatus: String?,
        val installCount: Int,
        val gitUrl: String
    )

    data class ProjectSearchResult(
        val title: String,
        val nid: Long,
        val machineName: String
    )

    data class Issue(
        val nid: Long,
        val title: String,
        val status: String,
        val priority: String,
        val component: String = "",
        val updated: Long
    )

    data class IssueComments(
        val nid: Long,
        val title: String,
        val comments: List<Comment>
    )

    data class Comment(
        val cid: Long,
        val author: String,
        val body: String,
        val attachments: List<String> = emptyList()
    )
}
