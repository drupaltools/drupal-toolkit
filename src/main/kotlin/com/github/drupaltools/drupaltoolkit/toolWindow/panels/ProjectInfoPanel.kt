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
import javax.swing.SwingUtilities

class ProjectInfoPanel(
    private val project: Project,
    private val settings: DrupalToolkitSettings,
    private val currentProject: DrupalProject?
) {

    private val logger = thisLogger()
    private val mainPanel = JPanel(BorderLayout()) as JPanel
    private val contentPanel = JPanel()
    private val apiClient = DrupalOrgApiClient(settings.state.drupalOrgApiKey)

    init {
        mainPanel.add(JBScrollPane(contentPanel), BorderLayout.CENTER)
        loadProjectInfo()
    }

    fun getPanel(): JPanel = mainPanel

    private fun loadProjectInfo() {
        if (currentProject == null) {
            contentPanel.add(JBLabel("<html><b>No Drupal project detected</b><br>Open a Drupal project to see information.</html>"))
            return
        }

        if (!settings.state.projectInfoEnabled) {
            contentPanel.add(JBLabel("Project Information is disabled. Enable it in Settings."))
            return
        }

        val builder = FormBuilder.createFormBuilder()
            .addComponent(JBLabel("<html><h2>${currentProject.machineName}</h2></html>"))
            .addComponent(JBLabel("<b>Type:</b> ${currentProject.projectType}"))
            .addComponent(JBLabel("<b>Version:</b> ${currentProject.version ?: "Unknown"}"))
            .addComponent(JBLabel("<b>Contrib:</b> ${if (currentProject.isContrib) "Yes" else "No"}"))
            .addComponent(JBLabel("<b>GitLab:</b> <a href='${currentProject.gitlabProjectUrl}'>${currentProject.gitlabProjectUrl}</a>"))

        if (currentProject.isContrib) {
            builder.addComponent(JBLabel("<br><b>Loading Drupal.org info...</b>"))

            Thread {
                val projectInfo = apiClient.getProjectInfo(currentProject.machineName)
                SwingUtilities.invokeLater {
                    if (projectInfo != null) {
                        addProjectDetails(builder, projectInfo)
                    } else {
                        builder.addComponent(JBLabel("<br>Could not load project info from Drupal.org"))
                    }
                }
            }.start()
        }

        contentPanel.add(builder.panel)
    }

    private fun addProjectDetails(builder: FormBuilder, info: DrupalOrgApiClient.ProjectInfo) {
        val detailsPanel = builder.addComponent(JBLabel("<br><h3>Statistics from Drupal.org</h3>")).panel

        val statsBuilder = FormBuilder.createFormBuilder()
            .addComponent(JBLabel("<b>Title:</b> ${info.title}"))
            .addComponent(JBLabel("<b>NID:</b> ${info.nid}"))
            .addComponent(JBLabel("<b>Current Version:</b> ${info.version ?: "N/A"}"))
            .addComponent(JBLabel("<b>Core Compatibility:</b> ${info.coreCompatibility ?: "N/A"}"))
            .addComponent(JBLabel("<b>Installations:</b> ${info.installCount}"))
            .addComponent(JBLabel("<b>Maintenance:</b> ${info.maintenanceStatus ?: "N/A"}"))
            .addComponent(JBLabel("<b>Development:</b> ${info.developmentStatus ?: "N/A"}"))

        if (info.gitUrl.isNotEmpty()) {
            statsBuilder.addComponent(JBLabel("<b>Git URL:</b> <a href='${info.gitUrl}'>${info.gitUrl}</a>"))
        }

        contentPanel.removeAll()
        contentPanel.add(statsBuilder.panel)
        contentPanel.revalidate()
        contentPanel.repaint()
    }

    fun dispose() {
    }
}
