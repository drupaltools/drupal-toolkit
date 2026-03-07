package com.github.drupaltools.drupaltoolkit.toolWindow.panels

import com.github.drupaltools.drupaltoolkit.detector.DrupalProject
import com.github.drupaltools.drupaltoolkit.detector.ProjectType
import com.github.drupaltools.drupaltoolkit.settings.DrupalToolkitSettings
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class GitPanelTest : BasePlatformTestCase() {

    private lateinit var settings: DrupalToolkitSettings

    override fun setUp() {
        super.setUp()
        settings = DrupalToolkitSettings()
    }

    fun testGitPanelWithProject() {
        val drupalProject = DrupalProject(
            machineName = "examples",
            version = "1.0",
            projectType = ProjectType.MODULE,
            composerJsonPath = "/composer.json",
            gitlabProjectUrl = "https://git.drupalcode.org/project/examples.git",
            isContrib = true
        )

        val panel = GitPanel(project, settings, drupalProject)

        assertNotNull(panel.getPanel())
        panel.dispose()
    }

    fun testGitPanelWithoutProject() {
        val panel = GitPanel(project, settings, null)

        assertNotNull(panel.getPanel())
        panel.dispose()
    }

    fun testConventionalCommitValidation() {
        val panel = GitPanel(project, settings, null)

        val validCommits = listOf(
            "feat: add new feature",
            "fix: correct bug in login",
            "docs: update readme",
            "style: format code",
            "refactor: simplify logic",
            "test: add unit tests",
            "chore: update dependencies",
            "perf(api): improve performance",
            "ci: add gitlab ci"
        )

        val invalidCommits = listOf(
            "add new feature",
            "Fixed bug",
            "update readme",
            "feat-add feature without colon and space",
            ""
        )

        for (commit in validCommits) {
            val isValid = panel.validateConventionalCommit(commit)
            assertTrue("Commit should be valid: $commit", isValid)
        }

        for (commit in invalidCommits) {
            val isValid = panel.validateConventionalCommit(commit)
            assertFalse("Commit should be invalid: $commit", isValid)
        }

        panel.dispose()
    }
}
