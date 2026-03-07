package com.github.drupaltools.drupaltoolkit.settings

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.project.Project
import com.intellij.openapi.components.ServiceManager

/**
 * Settings state for the Drupal Toolkit plugin.
 * Stores user preferences and feature toggles.
 */
@Service(Service.Level.PROJECT)
@State(
    name = "DrupalToolkitSettings",
    storages = [Storage("drupal-toolkit-settings.xml")]
)
class DrupalToolkitSettings : PersistentStateComponent<DrupalToolkitSettings.State> {

    data class State(
        // Feature toggles
        var projectDetectionEnabled: Boolean = true,
        var projectInfoEnabled: Boolean = true,
        var issuesEnabled: Boolean = false,
        var patchManagementEnabled: Boolean = false,
        var ddevEnabled: Boolean = false,
        var gitlabEnabled: Boolean = false,
        var validationEnabled: Boolean = false,
        var testingEnabled: Boolean = false,
        var securityEnabled: Boolean = false,
        var aiAssistantEnabled: Boolean = false,
        var helpEnabled: Boolean = true,
        var debugEnabled: Boolean = false,

        // API credentials
        var gitlabToken: String = "",

        // Configuration
        var defaultDrupalVersion: String = "10.x",
        var phpUnitExecutablePath: String = "",
        var phpStanExecutablePath: String = "",
        var phpcsExecutablePath: String = "",
        var ddevPath: String = "ddev",

        // Cache settings
        var cacheExpirationMinutes: Int = 30
    )

    private var state = State()

    override fun getState(): State = state

    override fun loadState(state: State) {
        this.state = state
    }

    companion object {
        fun getInstance(project: Project): DrupalToolkitSettings {
            return ServiceManager.getService(project, DrupalToolkitSettings::class.java)
        }
    }

    // Convenience getters
    fun isFeatureEnabled(feature: String): Boolean {
        return when (feature) {
            "projectDetection" -> state.projectDetectionEnabled
            "projectInfo" -> state.projectInfoEnabled
            "issues" -> state.issuesEnabled
            "patchManagement" -> state.patchManagementEnabled
            "ddev" -> state.ddevEnabled
            "gitlab" -> state.gitlabEnabled
            "validation" -> state.validationEnabled
            "testing" -> state.testingEnabled
            "security" -> state.securityEnabled
            "aiAssistant" -> state.aiAssistantEnabled
            "help" -> state.helpEnabled
            else -> false
        }
    }

    fun setFeatureEnabled(feature: String, enabled: Boolean) {
        when (feature) {
            "projectDetection" -> state.projectDetectionEnabled = enabled
            "projectInfo" -> state.projectInfoEnabled = enabled
            "issues" -> state.issuesEnabled = enabled
            "patchManagement" -> state.patchManagementEnabled = enabled
            "ddev" -> state.ddevEnabled = enabled
            "gitlab" -> state.gitlabEnabled = enabled
            "validation" -> state.validationEnabled = enabled
            "testing" -> state.testingEnabled = enabled
            "security" -> state.securityEnabled = enabled
            "aiAssistant" -> state.aiAssistantEnabled = enabled
            "help" -> state.helpEnabled = enabled
        }
    }

    fun getAllFeatures(): Map<String, Boolean> {
        return mapOf(
            "projectDetection" to state.projectDetectionEnabled,
            "projectInfo" to state.projectInfoEnabled,
            "issues" to state.issuesEnabled,
            "patchManagement" to state.patchManagementEnabled,
            "ddev" to state.ddevEnabled,
            "gitlab" to state.gitlabEnabled,
            "validation" to state.validationEnabled,
            "testing" to state.testingEnabled,
            "security" to state.securityEnabled,
            "aiAssistant" to state.aiAssistantEnabled,
            "help" to state.helpEnabled
        )
    }
}
