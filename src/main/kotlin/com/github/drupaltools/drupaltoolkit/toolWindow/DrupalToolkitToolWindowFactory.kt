package com.github.drupaltools.drupaltoolkit.toolWindow

import com.github.drupaltools.drupaltoolkit.detector.DrupalProject
import com.github.drupaltools.drupaltoolkit.detector.DrupalProjectDetector
import com.github.drupaltools.drupaltoolkit.settings.DrupalToolkitSettings
import com.github.drupaltools.drupaltoolkit.toolWindow.panels.DdevPanel
import com.github.drupaltools.drupaltoolkit.toolWindow.panels.GitPanel
import com.github.drupaltools.drupaltoolkit.toolWindow.panels.IssuesPanel
import com.github.drupaltools.drupaltoolkit.toolWindow.panels.ProjectInfoPanel
import com.github.drupaltools.drupaltoolkit.toolWindow.panels.ValidationPanel
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBTabbedPane
import com.intellij.ui.content.ContentFactory
import javax.swing.JPanel

class DrupalToolkitToolWindowFactory : ToolWindowFactory {

    private val logger = thisLogger()
    private val projectDetector = DrupalProjectDetector()

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        logger.info("Creating Drupal Toolkit tool window")

        val settings = DrupalToolkitSettings.getInstance(project)
        val currentProject = projectDetector.detectProject(project)

        val toolWindowPanel = DrupalToolkitToolWindow(toolWindow, project, settings, currentProject)
        val content = ContentFactory.getInstance().createContent(toolWindowPanel.getContent(), "Drupal Toolkit", false)
        toolWindow.contentManager.addContent(content)
    }

    override fun shouldBeAvailable(project: Project): Boolean {
        return true
    }
}

class DrupalToolkitToolWindow(
    private val toolWindow: ToolWindow,
    private val project: Project,
    private val settings: DrupalToolkitSettings,
    private val currentProject: DrupalProject?
) {

    private val logger = thisLogger()
    private val tabbedPane = JBTabbedPane()

    fun getContent(): JPanel {
        val mainPanel = JBPanel<JBPanel<*>>()

        // Project Info Tab
        if (settings.state.projectDetectionEnabled || settings.state.projectInfoEnabled) {
            tabbedPane.addTab("Project", createProjectPanel())
        }

        // Issues Tab
        if (settings.state.issuesEnabled) {
            tabbedPane.addTab("Issues", createIssuesPanel())
        }

        // Git Tab
        if (settings.state.gitlabEnabled) {
            tabbedPane.addTab("Git", createGitPanel())
        }

        // Validation Tab
        if (settings.state.validationEnabled) {
            tabbedPane.addTab("Validation", createValidationPanel())
        }

        if (settings.state.ddevEnabled) {
            tabbedPane.addTab("Ddev", createDdevPanel())
        }

        // Testing Tab
        if (settings.state.testingEnabled) {
            tabbedPane.addTab("Testing", createTestingPanel())
        }

        // Security Tab
        if (settings.state.securityEnabled) {
            tabbedPane.addTab("Security", createSecurityPanel())
        }

        // Help Tab
        if (settings.state.helpEnabled) {
            tabbedPane.addTab("Help", createHelpPanel())
        }

        mainPanel.add(tabbedPane)
        return mainPanel
    }

    private fun createProjectPanel(): JPanel {
        val infoPanel = ProjectInfoPanel(project, settings, currentProject)
        return infoPanel.getPanel()
    }

    private fun createIssuesPanel(): JPanel {
        val issuesPanel = IssuesPanel(project, settings, currentProject)
        return issuesPanel.getPanel()
    }

    private fun createGitPanel(): JPanel {
        val gitPanel = GitPanel(project, settings, currentProject)
        return gitPanel.getPanel()
    }

    private fun createValidationPanel(): JPanel {
        val validationPanel = ValidationPanel(project, settings, currentProject)
        return validationPanel.getPanel()
    }

    private fun createDdevPanel(): JPanel {
        val ddevPanel = DdevPanel(project, settings)
        return ddevPanel.getPanel()
    }

    private fun createTestingPanel(): JPanel {
        val panel = JPanel()
        panel.add(JBLabel("Testing feature - configure in settings"))
        return panel
    }

    private fun createSecurityPanel(): JPanel {
        val panel = JPanel()
        panel.add(JBLabel("Security feature - configure in settings"))
        return panel
    }

    private fun createHelpPanel(): JPanel {
        val panel = JPanel()
        val content = """
            | <html>
            | <h2>Drupal Toolkit Help</h2>
            | <p>Welcome to Drupal Toolkit!</p>
            | <p>This plugin helps Drupal project maintainers with their everyday tasks.</p>
            | <h3>Getting Started:</h3>
            | <ul>
            | <li>Open a Drupal project (module, theme, or core)</li>
            | <li>The plugin will automatically detect the project</li>
            | <li>Configure features in Settings</li>
            | </ul>
            | <h3>Features:</h3>
            | <ul>
            | <li><b>Project Info:</b> View Drupal.org project information</li>
            | <li><b>Issues:</b> Browse and manage project issues</li>
            | <li><b>Git:</b> GitLab integration</li>
            | <li><b>Validation:</b> Check project structure</li>
            | <li><b>Testing:</b> Run test suites</li>
            | <li><b>Security:</b> Run security audits</li>
            | </ul>
            | </html>
        """.trimMargin()
        panel.add(JBLabel(content))
        return panel
    }
}
