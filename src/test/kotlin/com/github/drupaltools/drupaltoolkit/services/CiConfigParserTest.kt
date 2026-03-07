package com.github.drupaltools.drupaltoolkit.services

import com.intellij.openapi.project.Project
import com.intellij.testFramework.fixtures.BasePlatformTestCase

class CiConfigParserTest : BasePlatformTestCase() {

    private lateinit var parser: CiConfigParser

    override fun setUp() {
        super.setUp()
        parser = CiConfigParser(project)
    }

    fun testParseSimpleConfig() {
        val yamlContent = """
            stages:
              - build
              - test
              - deploy
            
            build_job:
              stage: build
              script:
                - echo "Building"
                - make build
              image: php:8.1
            
            test_job:
              stage: test
              script:
                - echo "Testing"
                - phpunit
        """.trimIndent()

        val ciConfig = parser.parseYamlContentInternal(yamlContent)

        assertEquals(3, ciConfig.stages.size)
        assertTrue(ciConfig.stages.contains("build"))
        assertTrue(ciConfig.stages.contains("test"))
        assertTrue(ciConfig.stages.contains("deploy"))

        assertEquals(2, ciConfig.jobs.size)
        assertEquals("build_job", ciConfig.jobs[0].name)
        assertEquals("build", ciConfig.jobs[0].stage)
        assertEquals("test_job", ciConfig.jobs[1].name)
        assertEquals("test", ciConfig.jobs[1].stage)
    }

    fun testParseJobWithScript() {
        val yamlContent = """
            build_job:
              stage: build
              script:
                - echo "Building"
                - make build
        """.trimIndent()

        val ciConfig = parser.parseYamlContentInternal(yamlContent)
        val job = ciConfig.jobs[0]

        assertEquals(2, job.script.size)
        assertEquals("echo \"Building\"", job.script[0])
        assertEquals("make build", job.script[1])
    }

    fun testParseJobWithImage() {
        val yamlContent = """
            build_job:
              stage: build
              script: make build
              image: php:8.1-fpm
        """.trimIndent()

        val ciConfig = parser.parseYamlContentInternal(yamlContent)
        val job = ciConfig.jobs[0]

        assertEquals("php:8.1-fpm", job.image)
    }

    fun testParseJobWithServices() {
        val yamlContent = """
            test_job:
              stage: test
              script: phpunit
              services:
                - mysql:5.7
                - redis:alpine
        """.trimIndent()

        val ciConfig = parser.parseYamlContentInternal(yamlContent)
        val job = ciConfig.jobs[0]

        assertEquals(2, job.services.size)
        assertTrue(job.services.contains("mysql:5.7"))
        assertTrue(job.services.contains("redis:alpine"))
    }

    fun testParseJobWithArtifacts() {
        val yamlContent = """
            build_job:
              stage: build
              script: make build
              artifacts:
                paths:
                  - build/
        """.trimIndent()

        val ciConfig = parser.parseYamlContentInternal(yamlContent)
        val job = ciConfig.jobs[0]

        assertTrue(job.hasArtifacts)
    }

    fun testParseJobWithVariables() {
        val yamlContent = """
            build_job:
              stage: build
              script: make build
              variables:
                BUILD_DIR: "build"
                DEBUG: "true"
        """.trimIndent()

        val ciConfig = parser.parseYamlContentInternal(yamlContent)
        val job = ciConfig.jobs[0]

        assertEquals(2, job.variables.size)
        assertEquals("build", job.variables["BUILD_DIR"])
        assertEquals("true", job.variables["DEBUG"])
    }

    fun testParseGlobalVariables() {
        val yamlContent = """
            variables:
              GLOBAL_VAR: "value"
              ANOTHER_VAR: "test"
            
            build_job:
              stage: build
              script: make build
        """.trimIndent()

        val ciConfig = parser.parseYamlContentInternal(yamlContent)

        assertEquals(2, ciConfig.variables.size)
        assertEquals("value", ciConfig.variables["GLOBAL_VAR"])
        assertEquals("test", ciConfig.variables["ANOTHER_VAR"])
    }

    fun testParseJobWithBeforeAndAfterScript() {
        val yamlContent = """
            build_job:
              stage: build
              before_script:
                - composer install
              script: make build
              after_script:
                - composer analyze
        """.trimIndent()

        val ciConfig = parser.parseYamlContentInternal(yamlContent)
        val job = ciConfig.jobs[0]

        assertEquals(1, job.beforeScript.size)
        assertEquals("composer install", job.beforeScript[0])
        assertEquals(1, job.afterScript.size)
        assertEquals("composer analyze", job.afterScript[0])
    }

    fun testParseJobWithOnlyAndExcept() {
        val yamlContent = """
            deploy_job:
              stage: deploy
              script: deploy.sh
              only:
                - main
                - /^release-.*$/
              except:
                - branches
        """.trimIndent()

        val ciConfig = parser.parseYamlContentInternal(yamlContent)
        val job = ciConfig.jobs[0]

        assertEquals(2, job.only.size)
        assertEquals("main", job.only[0])
        assertEquals("/^release-.*$/", job.only[1])
        assertEquals(1, job.except.size)
        assertEquals("branches", job.except[0])
    }
}
