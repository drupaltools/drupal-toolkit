package com.github.drupaltools.drupaltoolkit.toolWindow.panels

import com.github.drupaltools.drupaltoolkit.api.DrupalOrgApiClient
import com.github.drupaltools.drupaltoolkit.detector.DrupalProject
import com.github.drupaltools.drupaltoolkit.services.DdevService
import com.github.drupaltools.drupaltoolkit.services.GitService
import com.github.drupaltools.drupaltoolkit.services.PatchDownloader
import com.github.drupaltools.drupaltoolkit.settings.DrupalToolkitSettings
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextField
import com.intellij.ui.table.JBTable
import com.intellij.util.ui.FormBuilder
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.event.ActionEvent
import java.text.SimpleDateFormat
import java.util.Date
import javax.swing.DefaultComboBoxModel
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JPanel
import javax.swing.SwingUtilities
import javax.swing.table.DefaultTableModel

class IssuesPanel(
    private val project: Project,
    private val settings: DrupalToolkitSettings,
    private val currentProject: DrupalProject?
) {

    private val logger = thisLogger()
    private val mainPanel = JPanel(BorderLayout()) as JPanel
    private val contentPanel = JPanel(BorderLayout())
    private val apiClient = DrupalOrgApiClient(settings.state.drupalOrgApiKey)
    private val patchDownloader = PatchDownloader(project)
    private val gitService = GitService(project)
    private val ddevService = DdevService(project)

    private val statusFilter = JComboBox(arrayOf("All", "Open", "Fixed", "Closed", "Postponed", "Needs work", "Needs review", "Reviewed & tested by the community", "RTBC", "Patch (to be ported)", "Closed (duplicate)", "Closed (works as designed)", "Closed (won't fix)", "Closed (fixed)", "Closed (cannot reproduce)"))
    private val priorityFilter = JComboBox(arrayOf("", "Critical", "Major", "Normal", "Minor"))
    private val componentFilter = JBTextField(20)

    private val tableModel = DefaultTableModel(arrayOf("ID", "Title", "Status", "Priority", "Updated"), 0)
    private val issuesTable = JBTable(tableModel)

    private var currentPage = 0
    private var totalIssues = 0
    private val pageSize = 20

    private val issuePatchMap = mutableMapOf<Long, List<String>>()

    init {
        mainPanel.add(contentPanel, BorderLayout.CENTER)
        setupFilterBar()
        setupTable()
        loadIssues()
    }

    fun getPanel(): JPanel = mainPanel

    private fun setupFilterBar() {
        val filterPanel = JPanel(FlowLayout(FlowLayout.LEFT))
        filterPanel.add(JBLabel("Status:"))
        filterPanel.add(statusFilter)
        filterPanel.add(JBLabel("Priority:"))
        filterPanel.add(priorityFilter)
        filterPanel.add(JBLabel("Component:"))
        filterPanel.add(componentFilter)

        val searchButton = JButton("Search")
        searchButton.addActionListener { e: ActionEvent? ->
            currentPage = 0
            loadIssues()
        }
        filterPanel.add(searchButton)

        contentPanel.add(filterPanel, BorderLayout.NORTH)
    }

    private fun setupTable() {
        issuesTable.autoCreateRowSorter = true
        issuesTable.columnModel.getColumn(0).preferredWidth = 60
        issuesTable.columnModel.getColumn(1).preferredWidth = 300
        issuesTable.columnModel.getColumn(2).preferredWidth = 120
        issuesTable.columnModel.getColumn(3).preferredWidth = 80
        issuesTable.columnModel.getColumn(4).preferredWidth = 120

        val scrollPane = JBScrollPane(issuesTable)

        val buttonPanel = JPanel(FlowLayout(FlowLayout.LEFT))
        val applyPatchButton = JButton("Apply Patch to Selected Issue")
        applyPatchButton.addActionListener { e: ActionEvent? ->
            applyPatchToSelectedIssue()
        }
        buttonPanel.add(applyPatchButton)

        val spinUpButton = JButton("Spin up Issue Environment")
        spinUpButton.addActionListener { e: ActionEvent? ->
            spinUpIssueEnvironment()
        }
        buttonPanel.add(spinUpButton)

        val tablePanel = JPanel(BorderLayout())
        tablePanel.add(buttonPanel, BorderLayout.NORTH)
        tablePanel.add(scrollPane, BorderLayout.CENTER)

        contentPanel.add(tablePanel, BorderLayout.CENTER)
    }

    private fun loadIssues() {
        if (currentProject == null || !currentProject.isContrib) {
            contentPanel.removeAll()
            contentPanel.add(JBLabel("<html>Issues are available for contributed projects on Drupal.org.<br>Open a contrib project to view its issues.</html>"), BorderLayout.CENTER)
            return
        }

        if (!settings.state.issuesEnabled) {
            contentPanel.removeAll()
            contentPanel.add(JBLabel("Issues feature is disabled. Enable it in Settings."), BorderLayout.CENTER)
            return
        }

        tableModel.rowCount = 0
        issuePatchMap.clear()

        Thread {
            val status = if (statusFilter.selectedItem == "All") "" else statusFilter.selectedItem as String
            val priority = priorityFilter.selectedItem as String
            val component = componentFilter.text

            val issues = apiClient.getProjectIssues(
                machineName = currentProject.machineName,
                status = status,
                priority = priority,
                component = component,
                page = currentPage,
                pageSize = pageSize
            )

            totalIssues = issues.size

            issues.forEach { issue ->
                val comments = apiClient.getIssueComments(issue.nid)
                if (comments != null) {
                    val patchUrls = comments.comments.flatMap { it.attachments }
                    if (patchUrls.isNotEmpty()) {
                        issuePatchMap[issue.nid] = patchUrls
                    }
                }
            }

            SwingUtilities.invokeLater {
                displayIssues(issues)
            }
        }.start()
    }

    private fun displayIssues(issues: List<DrupalOrgApiClient.Issue>) {
        tableModel.rowCount = 0

        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm")

        for (issue in issues) {
            val hasPatches = issuePatchMap.containsKey(issue.nid) && issuePatchMap[issue.nid]?.isNotEmpty() == true
            val title = if (hasPatches) "${issue.title} (has patches)" else issue.title

            tableModel.addRow(arrayOf(
                issue.nid,
                title,
                issue.status,
                issue.priority,
                dateFormat.format(Date(issue.updated * 1000))
            ))
        }

        val paginationPanel = JPanel(FlowLayout(FlowLayout.CENTER))
        val prevButton = JButton("< Previous")
        prevButton.isEnabled = currentPage > 0
        prevButton.addActionListener { e: ActionEvent? ->
            currentPage--
            loadIssues()
        }

        val pageInfo = JBLabel("Page ${currentPage + 1}")
        val nextButton = JButton("Next >")
        nextButton.isEnabled = issues.size == pageSize
        nextButton.addActionListener { e: ActionEvent? ->
            currentPage++
            loadIssues()
        }

        paginationPanel.add(prevButton)
        paginationPanel.add(pageInfo)
        paginationPanel.add(nextButton)

        contentPanel.add(paginationPanel, BorderLayout.SOUTH)
        contentPanel.revalidate()
        contentPanel.repaint()
    }

    private fun applyPatchToSelectedIssue() {
        val selectedRow = issuesTable.selectedRow
        if (selectedRow < 0) {
            Messages.showErrorDialog(project, "Please select an issue from the table first.", "No Issue Selected")
            return
        }

        val issueId = tableModel.getValueAt(selectedRow, 0) as Long
        val patches = issuePatchMap[issueId]

        if (patches.isNullOrEmpty()) {
            Messages.showErrorDialog(project, "No patches found for issue #$issueId.", "No Patches Available")
            return
        }

        if (patches.size == 1) {
            downloadAndApplyPatch(patches[0], issueId)
        } else {
            showPatchSelectionDialog(patches, issueId)
        }
    }

    private fun showPatchSelectionDialog(patches: List<String>, issueId: Long) {
        val patchNames = patches.map { url ->
            url.substringAfterLast("/")
        }.toTypedArray()

        val selected = Messages.showChooseDialog(
            project,
            "Select a patch to apply for issue #$issueId:",
            "Select Patch",
            null,
            patchNames,
            patchNames[0]
        )

        if (selected >= 0) {
            downloadAndApplyPatch(patches[selected], issueId)
        }
    }

    private fun downloadAndApplyPatch(patchUrl: String, issueId: Long) {
        Thread {
            val patchFile = patchDownloader.downloadPatchToProjectRoot(patchUrl)

            if (patchFile == null) {
                SwingUtilities.invokeLater {
                    Messages.showErrorDialog(project, "Failed to download patch from:\n$patchUrl", "Download Failed")
                }
                return@Thread
            }

            val success = gitService.applyPatch(patchFile)

            SwingUtilities.invokeLater {
                if (success) {
                    Messages.showInfoMessage(project, "Patch applied successfully for issue #$issueId", "Success")
                } else {
                    Messages.showErrorDialog(project, "Failed to apply patch for issue #$issueId.\nCheck the git output for details.", "Apply Failed")
                }
            }
        }.start()
    }

    private fun spinUpIssueEnvironment() {
        val selectedRow = issuesTable.selectedRow
        if (selectedRow < 0) {
            Messages.showErrorDialog(project, "Please select an issue from the table first.", "No Issue Selected")
            return
        }

        val issueId = tableModel.getValueAt(selectedRow, 0) as Long
        val issueTitle = tableModel.getValueAt(selectedRow, 1) as String

        val currentBranch = gitService.getCurrentBranch()
        val branchName = "issue-$issueId"

        val confirmation = Messages.showYesNoDialog(
            project,
            "Spin up environment for issue #$issueId: $issueTitle\n\n" +
            "This will:\n" +
            "1. Create and checkout branch: $branchName\n" +
            "2. Optionally apply a patch from the issue\n" +
            "3. Start ddev instance if not running\n\n" +
            "Current branch: $currentBranch\n\n" +
            "Proceed?",
            "Spin up Issue Environment",
            "Proceed",
            "Cancel",
            null
        )

        if (confirmation != Messages.YES) {
            return
        }

        Thread {
            val branchCreated = gitService.createBranch(branchName)

            if (!branchCreated) {
                SwingUtilities.invokeLater {
                    Messages.showErrorDialog(
                        project,
                        "Failed to create branch: $branchName\n" +
                        "The branch may already exist or there was a git error.",
                        "Branch Creation Failed"
                    )
                }
                return@Thread
            }

            SwingUtilities.invokeLater {
                Messages.showInfoMessage(
                    project,
                    "Branch $branchName created and checked out.\n\n" +
                    "You can now apply patches from the issue using the 'Apply Patch' button.",
                    "Environment Ready"
                )

                if (!ddevService.isRunning()) {
                    val startDdev = Messages.showYesNoDialog(
                        project,
                        "ddev is not currently running. Start it now?",
                        "Start ddev",
                        "Start",
                        "Skip",
                        null
                    )

                    if (startDdev == Messages.YES) {
                        Thread {
                            val started = ddevService.start()
                            SwingUtilities.invokeLater {
                                if (started) {
                                    Messages.showInfoMessage(project, "ddev started successfully.", "Success")
                                } else {
                                    Messages.showErrorDialog(project, "Failed to start ddev. Check the Ddev tab for details.", "ddev Start Failed")
                                }
                            }
                        }.start()
                    }
                } else {
                    Messages.showInfoMessage(project, "ddev is already running.", "Environment Ready")
                }
            }
        }.start()
    }

    fun dispose() {}
}
