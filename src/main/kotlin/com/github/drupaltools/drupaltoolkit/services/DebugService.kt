package com.github.drupaltools.drupaltoolkit.services

import com.github.drupaltools.drupaltoolkit.settings.DrupalToolkitSettings
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.notification.*
import com.intellij.openapi.diagnostic.thisLogger

/**
 * Service for displaying debug messages in the IDE.
 * Shows notifications when debug mode is enabled.
 */
class DebugService(private val project: Project, private val settings: DrupalToolkitSettings) {

    private val logger = thisLogger()
    private val notificationGroup = NotificationGroupManager.getInstance()
        .getNotificationGroup("DrupalToolkit.Debug")

    /**
     * Show a debug message if debug mode is enabled.
     * @param title Message title
     * @param message Message content
     * @param type Notification type (INFO, WARNING, ERROR)
     */
    fun debug(title: String, message: String, type: NotificationType = NotificationType.INFORMATION) {
        if (!settings.state.debugEnabled) {
            return
        }

        ApplicationManager.getApplication().invokeLater {
            val notification = notificationGroup.createNotification(title, message, type)
            notification.notify(project)
        }

        // Also log to IDE's internal log
        logger.info("[DEBUG] $title: $message")
    }

    /**
     * Show API call debug information.
     */
    fun debugApiCall(api: String, endpoint: String, status: String = "Calling") {
        debug("API Call", "$api: $endpoint", NotificationType.INFORMATION)
    }

    /**
     * Show error debug information.
     */
    fun debugError(component: String, error: String) {
        debug("Error in $component", error, NotificationType.ERROR)
    }

    /**
     * Show info debug information.
     */
    fun debugInfo(component: String, info: String) {
        debug(component, info, NotificationType.INFORMATION)
    }

    companion object {
        fun getInstance(project: Project): DebugService {
            val settings = DrupalToolkitSettings.getInstance(project)
            return DebugService(project, settings)
        }
    }
}
