package com.github.drupaltools.drupaltoolkit.toolWindow.panels

import com.github.drupaltools.drupaltoolkit.api.DrupalOrgApiClient
import com.github.drupaltools.drupaltoolkit.detector.DrupalProject
import com.github.drupaltools.drupaltoolkit.detector.ProjectType
import com.github.drupaltools.drupaltoolkit.settings.DrupalToolkitSettings
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class IssuesPanelTest : BasePlatformTestCase() {

    private lateinit var settings: DrupalToolkitSettings

    override fun setUp() {
        super.setUp()
        settings = DrupalToolkitSettings()
    }

    fun testIssuesPanelWithContribProject() {
        val drupalProject = DrupalProject(
            machineName = "examples",
            version = "1.0",
            projectType = ProjectType.MODULE,
            composerJsonPath = "/composer.json",
            gitlabProjectUrl = "https://git.drupalcode.org/project/examples.git",
            isContrib = true
        )

        val panel = IssuesPanel(project, settings, drupalProject)

        assertNotNull(panel.getPanel())
        panel.dispose()
    }

    fun testIssuesPanelWithCustomProject() {
        val drupalProject = DrupalProject(
            machineName = "my_module",
            version = "1.0",
            projectType = ProjectType.MODULE,
            composerJsonPath = "/composer.json",
            gitlabProjectUrl = "",
            isContrib = false
        )

        val panel = IssuesPanel(project, settings, drupalProject)

        assertNotNull(panel.getPanel())
        panel.dispose()
    }

    fun testIssuesPanelWithNoProject() {
        val panel = IssuesPanel(project, settings, null)

        assertNotNull(panel.getPanel())
        panel.dispose()
    }

    fun testIssueDataParsing() {
        val issue = DrupalOrgApiClient.Issue(
            nid = 12345,
            title = "Test Issue Title",
            status = "Open",
            priority = "Major",
            component = "Block",
            updated = 1234567890
        )

        assertEquals(12345, issue.nid)
        assertEquals("Test Issue Title", issue.title)
        assertEquals("Open", issue.status)
        assertEquals("Major", issue.priority)
        assertEquals("Block", issue.component)
        assertEquals(1234567890, issue.updated)
    }

    fun testIssueCommentsParsing() {
        val comment = DrupalOrgApiClient.Comment(
            cid = 1,
            author = "test_user",
            body = "Here is a patch",
            attachments = listOf("https://www.drupal.org/files/issue-12345.patch")
        )

        assertEquals(1, comment.cid)
        assertEquals("test_user", comment.author)
        assertEquals("Here is a patch", comment.body)
        assertEquals(1, comment.attachments.size)
        assertEquals("https://www.drupal.org/files/issue-12345.patch", comment.attachments[0])
    }
}
