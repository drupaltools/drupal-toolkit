package com.github.drupaltools.drupaltoolkit.api

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class PatchParserTest : BasePlatformTestCase() {

    fun testIssueCommentsWithPatch() {
        val comments = DrupalOrgApiClient.IssueComments(
            nid = 12345,
            title = "Test Issue",
            comments = listOf(
                DrupalOrgApiClient.Comment(
                    cid = 1,
                    author = "test_user",
                    body = "Here is a patch",
                    attachments = listOf("https://www.drupal.org/files/issue-12345-1.patch")
                )
            )
        )

        assertEquals(1, comments.comments.size)
        assertTrue(comments.comments[0].attachments.isNotEmpty())
        assertEquals("https://www.drupal.org/files/issue-12345-1.patch", comments.comments[0].attachments[0])
    }

    fun testIssueCommentsWithMultiplePatches() {
        val comments = DrupalOrgApiClient.IssueComments(
            nid = 12345,
            title = "Test Issue",
            comments = listOf(
                DrupalOrgApiClient.Comment(
                    cid = 1,
                    author = "test_user1",
                    body = "Here is a patch",
                    attachments = listOf("https://www.drupal.org/files/issue-12345-1.patch")
                ),
                DrupalOrgApiClient.Comment(
                    cid = 2,
                    author = "test_user2",
                    body = "Here is another patch",
                    attachments = listOf("https://www.drupal.org/files/issue-12345-2.patch")
                )
            )
        )

        assertEquals(2, comments.comments.size)
        assertEquals(1, comments.comments[0].attachments.size)
        assertEquals(1, comments.comments[1].attachments.size)
        assertEquals("https://www.drupal.org/files/issue-12345-1.patch", comments.comments[0].attachments[0])
        assertEquals("https://www.drupal.org/files/issue-12345-2.patch", comments.comments[1].attachments[0])
    }

    fun testIssueCommentsWithDiff() {
        val comments = DrupalOrgApiClient.IssueComments(
            nid = 12345,
            title = "Test Issue",
            comments = listOf(
                DrupalOrgApiClient.Comment(
                    cid = 1,
                    author = "test_user",
                    body = "Here is a diff",
                    attachments = listOf("https://www.drupal.org/files/issue-12345.diff")
                )
            )
        )

        assertTrue(comments.comments[0].attachments.isNotEmpty())
        assertTrue(comments.comments[0].attachments[0].endsWith(".diff"))
    }

    fun testIssueCommentsWithoutPatches() {
        val comments = DrupalOrgApiClient.IssueComments(
            nid = 12345,
            title = "Test Issue",
            comments = listOf(
                DrupalOrgApiClient.Comment(
                    cid = 1,
                    author = "test_user",
                    body = "Just a comment, no patch",
                    attachments = emptyList()
                )
            )
        )

        assertTrue(comments.comments[0].attachments.isEmpty())
    }

    fun testMixedAttachments() {
        val comment = DrupalOrgApiClient.Comment(
            cid = 1,
            author = "test_user",
            body = "Here are some files",
            attachments = listOf(
                "https://www.drupal.org/files/screenshot.png",
                "https://www.drupal.org/files/issue-12345.patch",
                "https://www.drupal.org/files/document.pdf"
            )
        )

        assertEquals(3, comment.attachments.size)
        assertTrue(comment.attachments[1].endsWith(".patch"))
        assertTrue(comment.attachments[0].endsWith(".png"))
        assertTrue(comment.attachments[2].endsWith(".pdf"))
    }

    fun testEmptyComments() {
        val comments = DrupalOrgApiClient.IssueComments(
            nid = 12345,
            title = "Test Issue",
            comments = emptyList()
        )

        assertTrue(comments.comments.isEmpty())
    }
}
