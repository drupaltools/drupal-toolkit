package com.github.drupaltools.drupaltoolkit.settings

import com.google.gson.GsonBuilder
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBPasswordField
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import java.awt.BorderLayout
import java.io.File
import java.io.FileWriter
import javax.swing.JButton
import javax.swing.JPanel

class DrupalToolkitSettingsForm(private val settings: DrupalToolkitSettings) {

    private val mainPanel: JPanel
    private val featureCheckboxes = mutableMapOf<String, JBCheckBox>()
    private val apiKeyField = JBPasswordField()
    private val gitlabTokenField = JBPasswordField()
    private val drupalVersionField = JBTextField()
    private val ddevPathField = JBTextField()

    init {
        mainPanel = JPanel(BorderLayout())

        val featurePanel = createFeaturePanel()
        val apiPanel = createApiPanel()
        val configPanel = createConfigPanel()
        val exportPanel = createExportPanel()

        val contentPanel = JPanel().apply {
            add(FormBuilder.createFormBuilder()
                .addComponent(featurePanel)
                .addComponent(createSeparator())
                .addComponent(apiPanel)
                .addComponent(createSeparator())
                .addComponent(configPanel)
                .addComponent(createSeparator())
                .addComponent(exportPanel)
                .panel)
        }

        mainPanel.add(contentPanel, BorderLayout.CENTER)
    }

    private fun createFeaturePanel(): JPanel {
        val panel = JPanel()

        val features = listOf(
            "projectDetection" to "Project Detection",
            "projectInfo" to "Project Information",
            "issues" to "Issues Browser",
            "patchManagement" to "Patch Management",
            "ddev" to "DDEV Integration",
            "gitlab" to "GitLab Integration",
            "validation" to "Validation Tools",
            "testing" to "Testing Tools",
            "security" to "Security Audit",
            "aiAssistant" to "AI Assistant",
            "help" to "Help & Onboarding"
        )

        val builder = FormBuilder.createFormBuilder().addComponent(JBLabel("Features:"))

        for ((key, label) in features) {
            val checkbox = JBCheckBox(label).apply {
                isSelected = settings.isFeatureEnabled(key)
            }
            featureCheckboxes[key] = checkbox
            builder.addComponent(checkbox)
        }

        panel.add(builder.panel)
        return panel
    }

    private fun createApiPanel(): JPanel {
        return FormBuilder.createFormBuilder()
            .addComponent(JBLabel("API Configuration:"))
            .addLabeledComponent(JBLabel("Drupal.org API Key:"), apiKeyField.apply {
                text = settings.state.drupalOrgApiKey
                columns = 30
            })
            .addLabeledComponent(JBLabel("GitLab Token:"), gitlabTokenField.apply {
                text = settings.state.gitlabToken
                columns = 30
            })
            .panel
    }

    private fun createConfigPanel(): JPanel {
        drupalVersionField.text = settings.state.defaultDrupalVersion
        drupalVersionField.columns = 15

        ddevPathField.text = settings.state.ddevPath
        ddevPathField.columns = 15

        return FormBuilder.createFormBuilder()
            .addComponent(JBLabel("Configuration:"))
            .addLabeledComponent(JBLabel("Default Drupal Version:"), drupalVersionField)
            .addLabeledComponent(JBLabel("DDEV Path:"), ddevPathField)
            .panel
    }

    private fun createExportPanel(): JPanel {
        val exportButton = JButton("Export Settings to JSON").apply {
            addActionListener { exportSettings() }
        }

        val importButton = JButton("Import Settings from JSON").apply {
            addActionListener { importSettings() }
        }

        return FormBuilder.createFormBuilder()
            .addComponent(JBLabel("Settings:"))
            .addComponent(JPanel().apply {
                add(exportButton)
                add(importButton)
            })
            .panel
    }

    private fun createSeparator(): JBLabel {
        return JBLabel(" ")
    }

    fun getPanel(): JPanel = mainPanel

    fun apply() {
        for ((key, checkbox) in featureCheckboxes) {
            settings.setFeatureEnabled(key, checkbox.isSelected)
        }

        settings.state.drupalOrgApiKey = String(apiKeyField.password)
        settings.state.gitlabToken = String(gitlabTokenField.password)
        settings.state.defaultDrupalVersion = drupalVersionField.text
        settings.state.ddevPath = ddevPathField.text
    }

    private fun exportSettings() {
        val json = GsonBuilder().setPrettyPrinting().create().toJson(settings.state)

        try {
            val file = File("drupal-toolkit-settings.json")
            FileWriter(file).use { it.write(json) }
            Messages.showInfoMessage("Settings exported to: ${file.absolutePath}", "Export Complete")
        } catch (e: Exception) {
            Messages.showErrorDialog("Failed to export settings: ${e.message}", "Export Error")
        }
    }

    private fun importSettings() {
        val file = File("drupal-toolkit-settings.json")
        if (!file.exists()) {
            Messages.showErrorDialog("Settings file not found: ${file.absolutePath}", "Import Error")
            return
        }

        try {
            val json = file.readText()
            val gson = GsonBuilder().create()
            val state = gson.fromJson(json, DrupalToolkitSettings.State::class.java)

            settings.state.copyFrom(state)
            Messages.showInfoMessage("Settings imported successfully", "Import Complete")
        } catch (e: Exception) {
            Messages.showErrorDialog("Failed to import settings: ${e.message}", "Import Error")
        }
    }

    private fun DrupalToolkitSettings.State.copyFrom(other: DrupalToolkitSettings.State) {
        this.projectDetectionEnabled = other.projectDetectionEnabled
        this.projectInfoEnabled = other.projectInfoEnabled
        this.issuesEnabled = other.issuesEnabled
        this.patchManagementEnabled = other.patchManagementEnabled
        this.ddevEnabled = other.ddevEnabled
        this.gitlabEnabled = other.gitlabEnabled
        this.validationEnabled = other.validationEnabled
        this.testingEnabled = other.testingEnabled
        this.securityEnabled = other.securityEnabled
        this.aiAssistantEnabled = other.aiAssistantEnabled
        this.helpEnabled = other.helpEnabled
        this.drupalOrgApiKey = other.drupalOrgApiKey
        this.gitlabToken = other.gitlabToken
        this.defaultDrupalVersion = other.defaultDrupalVersion
        this.ddevPath = other.ddevPath
        this.cacheExpirationMinutes = other.cacheExpirationMinutes
    }
}
