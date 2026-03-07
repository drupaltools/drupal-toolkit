package com.github.drupaltools.drupaltoolkit.detector

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class DrupalProjectDetectorTest : BasePlatformTestCase() {

    private lateinit var detector: DrupalProjectDetector

    override fun setUp() {
        super.setUp()
        detector = DrupalProjectDetector()
    }

    fun testNoComposerJson() {
        val result = detector.detectFromPath("/nonexistent/path")
        assertNull("Should return null for non-existent path", result)
    }

    fun testProjectTypeEnum() {
        assertEquals(ProjectType.MODULE, ProjectType.valueOf("MODULE"))
        assertEquals(ProjectType.THEME, ProjectType.valueOf("THEME"))
        assertEquals(ProjectType.DISTRIBUTION, ProjectType.valueOf("DISTRIBUTION"))
        assertEquals(ProjectType.CUSTOM, ProjectType.valueOf("CUSTOM"))
        assertEquals(ProjectType.DRUPAL_CORE, ProjectType.valueOf("DRUPAL_CORE"))
        assertEquals(ProjectType.UNKNOWN, ProjectType.valueOf("UNKNOWN"))
    }

    fun testDrupalProjectDataClass() {
        val project = DrupalProject(
            machineName = "test_module",
            version = "1.0.0",
            projectType = ProjectType.MODULE,
            composerJsonPath = "/path/to/composer.json",
            gitlabProjectUrl = "https://git.drupalcode.org/project/test_module",
            isContrib = true
        )

        assertEquals("test_module", project.machineName)
        assertEquals("1.0.0", project.version)
        assertEquals(ProjectType.MODULE, project.projectType)
        assertEquals("https://git.drupalcode.org/project/test_module", project.gitlabProjectUrl)
        assertTrue(project.isContrib)
    }

    fun testDrupalProjectDefaults() {
        val project = DrupalProject(
            machineName = "mymodule",
            version = null,
            projectType = ProjectType.CUSTOM,
            composerJsonPath = "",
            gitlabProjectUrl = "",
            isContrib = false
        )

        assertNull(project.version)
        assertEquals(ProjectType.CUSTOM, project.projectType)
        assertFalse(project.isContrib)
    }

    override fun getTestDataPath() = "src/test/testData"
}
