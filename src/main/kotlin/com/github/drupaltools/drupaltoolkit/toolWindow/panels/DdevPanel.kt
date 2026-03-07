package com.github.drupaltools.drupaltoolkit.toolWindow.panels

import com.github.drupaltools.drupaltoolkit.services.DdevDetector
import com.github.drupaltools.drupaltoolkit.services.DdevService
import com.github.drupaltools.drupaltoolkit.settings.DrupalToolkitSettings
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.FormBuilder
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.event.ActionEvent
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.SwingUtilities

class DdevPanel(
    private val project: Project,
    private val settings: DrupalToolkitSettings
) {

    private val logger = thisLogger()
    private val mainPanel = JPanel(BorderLayout()) as JPanel
    private val contentPanel = JPanel(BorderLayout())
    private val statusLabel = JBLabel("Checking Ddev status...")
    private val logArea = JBTextArea()
    private val ddevService = DdevService(project)
    private val ddevDetector = DdevDetector(project)

    init {
        mainPanel.add(contentPanel, BorderLayout.CENTER)
        setupUI()
        checkDdevStatus()
    }

    fun getPanel(): JPanel = mainPanel

    private fun setupUI() {
        val buttonPanel = JPanel(FlowLayout(FlowLayout.LEFT))

        val startButton = JButton("Start")
        startButton.addActionListener { e: ActionEvent? ->
            executeDdevCommand("start")
        }
        buttonPanel.add(startButton)

        val stopButton = JButton("Stop")
        stopButton.addActionListener { e: ActionEvent? ->
            executeDdevCommand("stop")
        }
        buttonPanel.add(stopButton)

        val restartButton = JButton("Restart")
        restartButton.addActionListener { e: ActionEvent? ->
            executeDdevCommand("restart")
        }
        buttonPanel.add(restartButton)

        val describeButton = JButton("Describe")
        describeButton.addActionListener { e: ActionEvent? ->
            showDdevDescribe()
        }
        buttonPanel.add(describeButton)

        val logsButton = JButton("Logs")
        logsButton.addActionListener { e: ActionEvent? ->
            showDdevLogs()
        }
        buttonPanel.add(logsButton)

        val sshButton = JButton("SSH")
        sshButton.addActionListener { e: ActionEvent? ->
            executeDdevCommand("ssh")
        }
        buttonPanel.add(sshButton)

        contentPanel.add(buttonPanel, BorderLayout.NORTH)

        logArea.isEditable = false
        logArea.rows = 10
        val scrollPane = JBScrollPane(logArea)
        contentPanel.add(scrollPane, BorderLayout.CENTER)

        contentPanel.add(statusLabel, BorderLayout.SOUTH)
    }

    private fun checkDdevStatus() {
        Thread {
            val ddevConfig = ddevDetector.detectDdevConfig()
            val isDdevProject = ddevDetector.isDdevProject()
            val isDdevInstalled = ddevService.isInstalled()

            SwingUtilities.invokeLater {
                if (!isDdevInstalled) {
                    statusLabel.text = "Ddev is not installed"
                    appendLog("Ddev is not installed or not in PATH")
                    return@invokeLater
                }

                if (!isDdevProject) {
                    statusLabel.text = "No Ddev project detected"
                    appendLog("No .ddev/config.yaml found in project")
                    return@invokeLater
                }

                if (ddevConfig != null) {
                    statusLabel.text = "Ddev project: ${ddevConfig.name}"
                    appendLog("Detected Ddev project: ${ddevConfig.name}")
                    appendLog("Type: ${ddevConfig.type}, PHP: ${ddevConfig.phpVersion}")

                    val isRunning = ddevService.isRunning()
                    if (isRunning) {
                        statusLabel.text = "${statusLabel.text} (Running)"
                        appendLog("Ddev instance is running")
                    } else {
                        appendLog("Ddev instance is stopped")
                    }
                }
            }
        }.start()
    }

    private fun executeDdevCommand(command: String) {
        appendLog("\nExecuting: ddev $command")
        Thread {
            val success = when (command) {
                "start" -> ddevService.start()
                "stop" -> ddevService.stop()
                "restart" -> ddevService.restart()
                "ssh" -> ddevService.ssh()
                else -> false
            }

            SwingUtilities.invokeLater {
                if (success) {
                    appendLog("Success: ddev $command completed")
                    checkDdevStatus()
                } else {
                    appendLog("Failed: ddev $command")
                }
            }
        }.start()
    }

    private fun showDdevDescribe() {
        appendLog("\nExecuting: ddev describe")
        Thread {
            val output = ddevService.describe()
            SwingUtilities.invokeLater {
                if (output != null) {
                    appendLog("Ddev describe output:\n$output")
                } else {
                    appendLog("Failed to get ddev describe output")
                }
            }
        }.start()
    }

    private fun showDdevLogs() {
        appendLog("\nFetching: ddev logs")
        Thread {
            val output = ddevService.logs(50)
            SwingUtilities.invokeLater {
                if (output != null) {
                    appendLog("Ddev logs:\n$output")
                } else {
                    appendLog("Failed to fetch ddev logs")
                }
            }
        }.start()
    }

    private fun appendLog(message: String) {
        val timestamp = java.text.SimpleDateFormat("HH:mm:ss").format(java.util.Date())
        logArea.append("[$timestamp] $message\n")
        logArea.caretPosition = logArea.document.length
    }

    fun dispose() {}
}
