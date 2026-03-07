package com.github.drupaltools.drupaltoolkit.toolWindow.panels

import com.github.drupaltools.drupaltoolkit.api.DrupalOrgApiClient
import com.github.drupaltools.drupaltoolkit.detector.DrupalProject
import com.github.drupaltools.drupaltoolkit.settings.DrupalToolkitSettings
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.FormBuilder
import java.awt.BorderLayout
import javax.swing.JPanel
import javax.swing.JTextPane
import javax.swing.SwingUtilities
import javax.swing.text.html.HTMLDocument

class ProjectInfoPanel(
    private val project: Project,
    private val settings: DrupalToolkitSettings,
    private val currentProject: DrupalProject?
) {

    private val logger = thisLogger()
    private val mainPanel = JPanel(BorderLayout()) as JPanel
    private val contentPanel = JPanel()
    private val apiClient = DrupalOrgApiClient()

    init {
        mainPanel.add(JBScrollPane(contentPanel), BorderLayout.CENTER)
        loadProjectInfo()
    }

    fun getPanel(): JPanel = mainPanel

    private fun loadProjectInfo() {
        if (currentProject == null) {
            contentPanel.add(createSelectableLabel("<html><b>No Drupal project detected</b><br>Open a Drupal project to see information.</html>"))
            return
        }

        if (!settings.state.projectInfoEnabled) {
            contentPanel.add(createSelectableLabel("Project Information is disabled. Enable it in Settings."))
            return
        }

        val builder = FormBuilder.createFormBuilder()
            .addComponent(createSelectableLabel("<html><h2>${currentProject.machineName}</h2></html>"))
            .addComponent(createSelectableLabel("<b>Type:</b> ${currentProject.projectType}"))
            .addComponent(createSelectableLabel("<b>Version:</b> ${currentProject.version ?: "Unknown"}"))
            .addComponent(createSelectableLabel("<b>Contrib:</b> ${if (currentProject.isContrib) "Yes" else "No"}"))
            .addComponent(createSelectableLabel("<b>GitLab:</b> <a href='${currentProject.gitlabProjectUrl}'>${currentProject.gitlabProjectUrl}</a>"))

        if (currentProject.isContrib) {
            builder.addComponent(createSelectableLabel("<br><b>Loading Drupal.org info...</b>"))

            Thread {
                val projectInfo = apiClient.getProjectInfo(currentProject.machineName)
                SwingUtilities.invokeLater {
                    if (projectInfo != null) {
                        addProjectDetails(builder, projectInfo)
                    } else {
                        builder.addComponent(createSelectableLabel("<br>Could not load project info from Drupal.org"))
                    }
                }
            }.start()
        }

        contentPanel.add(builder.panel)
    }

    private fun createSelectableLabel(htmlContent: String): JTextPane {
        val textPane = JTextPane().apply {
            isEditable = false
            isFocusable = false
            contentType = "text/html"
            text = htmlContent
            putClientProperty("JTextPane.style", "label")
            background = javax.swing.UIManager.getColor("Label.background") ?: java.awt.Color(255, 255, 255)
            foreground = javax.swing.UIManager.getColor("Label.foreground") ?: java.awt.Color(0, 0, 0)
            border = null
            margin = java.awt.Insets(0, 0, 0, 0)
            (document as? HTMLDocument)?.styleSheet?.addRule("body { word-wrap: break-word; white-space: normal; }")
        }
        return textPane
    }

    private fun addProjectDetails(builder: FormBuilder, info: DrupalOrgApiClient.ProjectInfo) {
        builder.addComponent(createSelectableLabel("<br><h3>Statistics from Drupal.org</h3>"))

        val statsBuilder = FormBuilder.createFormBuilder()
            .addComponent(createSelectableLabel("<b>Title:</b> ${info.title}"))
            .addComponent(createSelectableLabel("<b>NID:</b> ${info.nid}"))
            .addComponent(createSelectableLabel("<b>Current Version:</b> ${info.version ?: "N/A"}"))
            .addComponent(createSelectableLabel("<b>Core Compatibility:</b> ${info.coreCompatibility ?: "N/A"}"))
            .addComponent(createSelectableLabel("<b>Installations:</b> ${info.installCount}"))
            .addComponent(createSelectableLabel("<b>Maintenance:</b> ${info.maintenanceStatus ?: "N/A"}"))
            .addComponent(createSelectableLabel("<b>Development:</b> ${info.developmentStatus ?: "N/A"}"))

        if (info.gitUrl.isNotEmpty()) {
            statsBuilder.addComponent(createSelectableLabel("<b>Git URL:</b> <a href='${info.gitUrl}'>${info.gitUrl}</a>"))
        }

        contentPanel.removeAll()
        contentPanel.add(statsBuilder.panel)
        contentPanel.revalidate()
        contentPanel.repaint()
    }

    fun dispose() {
    }
}
