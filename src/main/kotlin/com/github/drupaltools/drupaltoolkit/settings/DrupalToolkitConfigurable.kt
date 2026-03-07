package com.github.drupaltools.drupaltoolkit.settings

import com.intellij.openapi.options.Configurable
import javax.swing.JComponent

class DrupalToolkitConfigurable : Configurable {

    private var settingsForm: DrupalToolkitSettingsForm? = null

    override fun createComponent(): JComponent {
        val settings = DrupalToolkitSettings()
        settingsForm = DrupalToolkitSettingsForm(settings)
        return settingsForm!!.getPanel()
    }

    override fun isModified(): Boolean {
        return true
    }

    override fun apply() {
        settingsForm?.apply()
    }

    override fun getDisplayName(): String {
        return "Drupal Toolkit"
    }
}
