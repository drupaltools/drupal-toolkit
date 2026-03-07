package com.github.drupaltools.drupaltoolkit.toolWindow.panels

import com.github.drupaltools.drupaltoolkit.detector.DrupalProject
import com.github.drupaltools.drupaltoolkit.settings.DrupalToolkitSettings
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.FormBuilder
import java.awt.BorderLayout
import java.io.File
import javax.swing.JPanel

class ValidationPanel(
    private val project: Project,
    private val settings: DrupalToolkitSettings,
    private val currentProject: DrupalProject?
) {

    private val logger = thisLogger()
    private val mainPanel = JPanel(BorderLayout())

    init {
        mainPanel.add(JBScrollPane(createContent()), BorderLayout.CENTER)
    }

    fun getPanel(): JPanel = mainPanel

    private fun createContent(): JPanel {
        val builder = FormBuilder.createFormBuilder()
            .addComponent(JBLabel("<html><h2>Project Validation</h2></html>"))

        if (currentProject == null) {
            builder.addComponent(JBLabel("No Drupal project detected."))
            return builder.panel
        }

        if (!settings.state.validationEnabled) {
            builder.addComponent(JBLabel("Validation is disabled. Enable it in Settings."))
            return builder.panel
        }

        val projectPath = File(currentProject.composerJsonPath).parentFile
        val results = mutableListOf<Pair<String, Boolean>>()

        // Check composer.json
        val composerFile = File(projectPath, "composer.json")
        results.add("composer.json exists" to composerFile.exists())

        // Check README.md
        val readmeFile = File(projectPath, "README.md")
        results.add("README.md exists" to readmeFile.exists())

        // Check .gitlab-ci.yml
        val gitlabCi = File(projectPath, ".gitlab-ci.yml")
        results.add(".gitlab-ci.yml exists" to gitlabCi.exists())

        // Check info.yml
        val infoFiles = projectPath.listFiles { _, name -> name.endsWith(".info.yml") }
        results.add(".info.yml exists" to (infoFiles?.isNotEmpty() == true))

        // Display results
        for ((check, passed) in results) {
            val status = if (passed) "✓ PASS" else "✗ FAIL"
            val color = if (passed) "green" else "red"
            builder.addComponent(JBLabel("<html><span style='color:$color'>$status</span> - $check</html>"))
        }

        return builder.panel
    }

    fun dispose() {}
}
