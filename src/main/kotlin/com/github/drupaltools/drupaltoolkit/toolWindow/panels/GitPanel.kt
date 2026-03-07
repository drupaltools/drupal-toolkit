package com.github.drupaltools.drupaltoolkit.toolWindow.panels

import com.github.drupaltools.drupaltoolkit.api.GitLabApiClient
import com.github.drupaltools.drupaltoolkit.detector.DrupalProject
import com.github.drupaltools.drupaltoolkit.services.CiExecutionResult
import com.github.drupaltools.drupaltoolkit.services.CiExecutor
import com.github.drupaltools.drupaltoolkit.services.GitService
import com.github.drupaltools.drupaltoolkit.settings.DrupalToolkitSettings
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTabbedPane
import com.intellij.ui.components.JBTextArea
import com.intellij.ui.table.JBTable
import com.intellij.util.ui.FormBuilder
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.event.ActionEvent
import java.text.SimpleDateFormat
import java.util.Date
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.SwingUtilities
import javax.swing.table.DefaultTableModel

class GitPanel(
    private val project: Project,
    private val settings: DrupalToolkitSettings,
    private val currentProject: DrupalProject?
) {

    private val logger = thisLogger()
    private val mainPanel = JPanel(BorderLayout()) as JPanel
    private val contentPanel = JPanel(BorderLayout())
    private val gitLabApiClient = GitLabApiClient(settings.state.gitlabToken)
    private val gitService = GitService(project)
    private val ciExecutor = CiExecutor(project)

    private val currentBranchLabel = JBLabel("Loading...")
    private val commitsTable = JBTable()
    private val commitsModel = DefaultTableModel(arrayOf("Date", "Author", "Message"), 0)
    private val openMrsLabel = JBLabel("Open MRs: Loading...")
    private val ciStatusLabel = JBLabel("CI: Not checked")
    private val ciOutputArea = JBTextArea()

    private val tabbedPane = JBTabbedPane()

    init {
        mainPanel.add(contentPanel, BorderLayout.CENTER)
        setupUI()
        loadGitInfo()
    }

    fun getPanel(): JPanel = mainPanel

    private fun setupUI() {
        val toolbarPanel = JPanel(FlowLayout(FlowLayout.LEFT))

        val fetchButton = JButton("Fetch")
        fetchButton.addActionListener { e: ActionEvent? ->
            executeGitCommand("git fetch")
        }
        toolbarPanel.add(fetchButton)

        val branchButton = JButton("Create Branch")
        branchButton.addActionListener { e: ActionEvent? ->
            createNewBranch()
        }
        toolbarPanel.add(branchButton)

        val commitButton = JButton("Commit")
        commitButton.addActionListener { e: ActionEvent? ->
            createCommit()
        }
        toolbarPanel.add(commitButton)

        val pushButton = JButton("Push")
        pushButton.addActionListener { e: ActionEvent? ->
            executeGitCommand("git push")
        }
        toolbarPanel.add(pushButton)

        contentPanel.add(toolbarPanel, BorderLayout.NORTH)

        val infoPanel = FormBuilder.createFormBuilder()
            .addComponent(JBLabel("<html><b>Git Information</b></html>"))
            .addComponent(currentBranchLabel)
            .addComponent(openMrsLabel)
            .addComponent(ciStatusLabel)
            .panel

        val infoScroll = JBScrollPane(infoPanel)
        contentPanel.add(infoScroll, BorderLayout.CENTER)

        tabbedPane.addTab("Commits", createCommitsPanel())
        tabbedPane.addTab("Merge Requests", createMergeRequestsPanel())
        tabbedPane.addTab("Pipelines", createPipelinesPanel())

        contentPanel.add(tabbedPane, BorderLayout.SOUTH)
    }

    private fun createCommitsPanel(): JPanel {
        commitsTable.model = commitsModel
        commitsTable.columnModel.getColumn(0).preferredWidth = 150
        commitsTable.columnModel.getColumn(1).preferredWidth = 150
        commitsTable.columnModel.getColumn(2).preferredWidth = 400

        return JPanel(BorderLayout()).apply {
            add(JBScrollPane(commitsTable), BorderLayout.CENTER)
        }
    }

    private fun createMergeRequestsPanel(): JPanel {
        val panel = JPanel(BorderLayout())
        val label = JBLabel("Merge Requests will be displayed here")
        label.horizontalAlignment = javax.swing.SwingConstants.CENTER
        panel.add(label, BorderLayout.CENTER)
        return panel
    }

    private fun createPipelinesPanel(): JPanel {
        val panel = JPanel(BorderLayout())

        val buttonPanel = JPanel(FlowLayout(FlowLayout.LEFT))
        val runAllButton = JButton("Run All CI Jobs")
        runAllButton.addActionListener { e: ActionEvent? ->
            runAllCiJobs()
        }
        buttonPanel.add(runAllButton)

        val ciOutputLabel = JBLabel("<b>CI Execution Output:</b>")
        ciOutputArea.isEditable = false
        ciOutputArea.rows = 15
        val scrollPane = JBScrollPane(ciOutputArea)

        panel.add(buttonPanel, BorderLayout.NORTH)
        panel.add(ciOutputLabel, BorderLayout.NORTH)
        panel.add(scrollPane, BorderLayout.CENTER)

        return panel
    }

    private fun loadGitInfo() {
        Thread {
            val currentBranch = gitService.getCurrentBranch() ?: "unknown"

            SwingUtilities.invokeLater {
                currentBranchLabel.text = "<b>Current Branch:</b> $currentBranch"
            }

            if (currentProject != null && currentProject!!.gitlabProjectUrl.isNotEmpty()) {
                loadGitLabInfo(currentProject!!.machineName)
            }

            loadLocalCommits()
        }.start()
    }

    private fun loadGitLabInfo(projectName: String) {
        Thread {
            try {
                val projectId = projectName
                val mrs = gitLabApiClient.getMergeRequests(projectId, state = "opened")
                val pipelines = gitLabApiClient.getPipelines(projectId)

                SwingUtilities.invokeLater {
                    openMrsLabel.text = "<b>Open MRs:</b> ${mrs.size}"

                    if (pipelines.isNotEmpty()) {
                        val latestPipeline = pipelines.first()
                        val status = latestPipeline.status
                        val statusColor = when (status) {
                            "success" -> "green"
                            "failed" -> "red"
                            "running" -> "blue"
                            "pending" -> "orange"
                            else -> "gray"
                        }
                        ciStatusLabel.text = "<b>CI:</b> <span style='color:$statusColor'>$status</span> (pipeline #${latestPipeline.id})"
                    } else {
                        ciStatusLabel.text = "<b>CI:</b> No pipelines"
                    }
                }
            } catch (e: Exception) {
                logger.error("Failed to load GitLab info", e)
                SwingUtilities.invokeLater {
                    openMrsLabel.text = "<b>Open MRs:</b> Failed to load"
                    ciStatusLabel.text = "<b>CI:</b> Failed to load"
                }
            }
        }.start()
    }

    private fun loadLocalCommits() {
        Thread {
            try {
                val basePath = project.basePath ?: return@Thread
                val projectDir = java.io.File(basePath)

                val processBuilder = ProcessBuilder("git", "log", "--oneline", "-20", "--format=%H|%ai|%an|%s")
                processBuilder.directory(projectDir)

                val process = processBuilder.start()
                val output = process.inputStream.bufferedReader().readText()
                process.waitFor()

                SwingUtilities.invokeLater {
                    commitsModel.rowCount = 0

                    for (line in output.lines()) {
                        if (line.isBlank()) continue

                        val parts = line.split("|", limit = 4)
                        if (parts.size >= 4) {
                            val hash = parts[0]
                            val dateStr = parts[1]
                            val author = parts[2]
                            val message = parts[3]

                            val date = try {
                                val timestamp = dateStr.toLong()
                                SimpleDateFormat("yyyy-MM-dd HH:mm").format(Date(timestamp * 1000))
                            } catch (e: Exception) {
                                "Unknown"
                            }

                            commitsModel.addRow(arrayOf(date, author, message))
                        }
                    }
                }
            } catch (e: Exception) {
                logger.error("Failed to load local commits", e)
            }
        }.start()
    }

    private fun createNewBranch() {
        val branchName = Messages.showInputDialog(
            project,
            "Enter branch name:",
            "Create New Branch",
            Messages.getQuestionIcon()
        )

        if (branchName != null && branchName.isNotBlank()) {
            val success = gitService.createBranch(branchName)
            if (success) {
                Messages.showInfoMessage(project, "Branch '$branchName' created and checked out.", "Success")
                loadGitInfo()
            } else {
                Messages.showErrorDialog(project, "Failed to create branch '$branchName'.", "Error")
            }
        }
    }

    private fun createCommit() {
        val message = Messages.showInputDialog(
            project,
            "Enter commit message:\n\nFormat: type(scope): description",
            "Create Commit",
            Messages.getQuestionIcon()
        )

        if (message != null && message.isNotBlank()) {
            val conventionalCommitValid = validateConventionalCommit(message)
            if (!conventionalCommitValid) {
                val proceed = Messages.showYesNoDialog(
                    project,
                    "Commit message does not follow conventional commits format.\n\n" +
                    "Format: type(scope): description\n\n" +
                    "Types: feat, fix, docs, style, refactor, test, chore\n\n" +
                    "Proceed anyway?",
                    "Invalid Format",
                    Messages.getWarningIcon()
                )

                if (proceed != Messages.YES) {
                    return
                }
            }

            executeGitCommand("git add -A")
            val success = executeGitCommand("git commit -m \"$message\"")
            if (success) {
                Messages.showInfoMessage(project, "Commit successful.", "Success")
                loadLocalCommits()
            } else {
                Messages.showErrorDialog(project, "Failed to create commit.", "Error")
            }
        }
    }

    internal fun validateConventionalCommit(message: String): Boolean {
        val regex = Regex("^(feat|fix|docs|style|refactor|test| chore|perf|ci|build|revert)(\\(.+\\))?: .{1,}")
        return regex.matches(message.trim())
    }

    private fun executeGitCommand(command: String): Boolean {
        try {
            val parts = command.split(" ")
            val processBuilder = ProcessBuilder(parts)
            val basePath = project.basePath
            if (basePath == null) {
                logger.error("Project base path not found")
                return false
            }
            processBuilder.directory(java.io.File(basePath))
            processBuilder.redirectErrorStream(true)

            val process = processBuilder.start()
            val exitCode = process.waitFor()

            return exitCode == 0
        } catch (e: Exception) {
            logger.error("Failed to execute git command: $command", e)
            return false
        }
    }

    fun runAllCiJobs() {
        val jobs = ciExecutor.getAvailableJobs()

        if (jobs.isEmpty()) {
            Messages.showErrorDialog(project, "No CI jobs found. Check .gitlab-ci.yml file.", "No Jobs")
            return
        }

        val message = "Select CI job to run locally:\n\n${ciExecutor.getCiConfigSummary()}"
        val title = "Run CI Job"
        val options = jobs.toTypedArray()
        val defaultOption = jobs[0]

        val jobChoice: Int = Messages.showChooseDialog(project, message, title, null, options, defaultOption)

        if (jobChoice >= 0 && jobChoice < jobs.size) {
            val jobName = jobs[jobChoice]
            Thread {
                ciOutputArea.text = "Running CI job: $jobName...\n\n"

                val result = ciExecutor.runJobLocally(jobName)

                SwingUtilities.invokeLater {
                    val status = if (result.success) "✓ PASSED" else "✗ FAILED (exit code: ${result.exitCode})"
                    val statusColor = if (result.success) "green" else "red"

                    ciOutputArea.text = "Running CI job: $jobName...\n\n" +
                        "<html><span style='color:$statusColor; font-weight:bold;'>$status</span></html>\n\n" +
                        "<b>Output:</b>\n${result.output}\n\n" +
                        "<b>Exit Code:</b> ${result.exitCode}"
                }
            }.start()
        }
    }

    fun dispose() {}
}
