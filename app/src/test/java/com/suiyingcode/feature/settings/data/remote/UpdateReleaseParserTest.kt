package com.suiyingcode.feature.settings.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateReleaseParserTest {

    @Test
    fun parseStandardReleases_readsTagBodyPrereleaseAndDigest() {
        val json = """
            [
              {
                "tag_name": "v1.8.0",
                "body": "notes 1.8.0",
                "prerelease": false,
                "assets": [
                  {
                    "name": "suiyingcode-universal-v1.8.0.apk",
                    "browser_download_url": "https://gitea.com/o/r/releases/download/v1.8.0/suiyingcode-universal-v1.8.0.apk",
                    "size": 123456,
                    "digest": "sha256:abcdef"
                  }
                ]
              },
              {
                "tag_name": "v1.9.0-rc1",
                "body": "rc notes",
                "prerelease": true,
                "assets": []
              }
            ]
        """.trimIndent()

        val releases = parseStandardReleases(json)
        assertEquals(listOf("v1.8.0", "v1.9.0-rc1"), releases.map { it.rawTag })
        assertEquals("1.8.0", releases[0].version)
        assertEquals("notes 1.8.0", releases[0].notes)
        assertEquals(false, releases[0].prerelease)
        val asset = releases[0].assets.single()
        assertEquals("suiyingcode-universal-v1.8.0.apk", asset.name)
        assertEquals(123456L, asset.size)
        assertEquals("abcdef", asset.sha256)
        assertTrue(releases[1].prerelease)
    }

    @Test
    fun parseStandardReleases_toleratesGiteeAssetsWithoutSizeOrDigest() {
        val json = """
            [
              {
                "tag_name": "v1.7.1",
                "body": "notes",
                "prerelease": false,
                "assets": [
                  {
                    "name": "suiyingcode-universal-v1.7.1.apk",
                    "browser_download_url": "https://gitee.com/o/r/releases/download/v1.7.1/suiyingcode-universal-v1.7.1.apk"
                  }
                ]
              }
            ]
        """.trimIndent()

        val asset = parseStandardReleases(json).single().assets.single()
        assertEquals(0L, asset.size)
        assertNull(asset.sha256)
    }

    @Test
    fun parseGitLabReleases_readsDescriptionAndLinks() {
        val json = """
            [
              {
                "tag_name": "v1.8.0",
                "description": "gitlab notes",
                "upcoming_release": false,
                "assets": {
                  "count": 1,
                  "sources": [{"format": "zip", "url": "https://gitlab.com/o/r/-/archive/v1.8.0/r.zip"}],
                  "links": [
                    {
                      "name": "suiyingcode-universal-v1.8.0.apk",
                      "url": "https://gitlab.com/api/v4/projects/1/packages/generic/x/1.8.0/x.apk",
                      "direct_asset_url": "https://gitlab.com/o/r/-/releases/v1.8.0/downloads/x.apk"
                    }
                  ]
                }
              }
            ]
        """.trimIndent()

        val release = parseGitLabReleases(json).single()
        assertEquals("v1.8.0", release.rawTag)
        assertEquals("gitlab notes", release.notes)
        assertEquals(false, release.prerelease)
        val asset = release.assets.single()
        assertEquals("suiyingcode-universal-v1.8.0.apk", asset.name)
        assertEquals("https://gitlab.com/o/r/-/releases/v1.8.0/downloads/x.apk", asset.url)
        assertNull(asset.sha256)
    }

    @Test
    fun mergeReleases_dedupesByTagAndPrefersRicherAsset() {
        val fromGitee = listOf(
            ReleaseInfo(
                version = "1.8.0",
                rawTag = "v1.8.0",
                notes = "",
                prerelease = false,
                assets = listOf(
                    UpdateAsset(
                        name = "suiyingcode-universal-v1.8.0.apk",
                        url = "https://gitee.com/o/r/releases/download/v1.8.0/suiyingcode-universal-v1.8.0.apk",
                        size = 0L,
                        sha256 = null
                    )
                )
            )
        )
        val fromGithub = listOf(
            ReleaseInfo(
                version = "1.8.0",
                rawTag = "v1.8.0",
                notes = "github notes",
                prerelease = false,
                assets = listOf(
                    UpdateAsset(
                        name = "suiyingcode-universal-v1.8.0.apk",
                        url = "https://github.com/o/r/releases/download/v1.8.0/suiyingcode-universal-v1.8.0.apk",
                        size = 100L,
                        sha256 = "deadbeef"
                    )
                )
            ),
            ReleaseInfo(
                version = "1.7.9",
                rawTag = "v1.7.9",
                notes = "older",
                prerelease = false,
                assets = emptyList()
            )
        )

        val merged = mergeReleases(listOf(fromGitee, fromGithub))
        assertEquals(listOf("v1.8.0", "v1.7.9"), merged.map { it.rawTag })
        // 同 tag 合并：空 notes 由另一平台补齐，资产取信息更完整的（带 size + sha256）
        assertEquals("github notes", merged[0].notes)
        val asset = merged[0].assets.single()
        assertEquals("https://github.com/o/r/releases/download/v1.8.0/suiyingcode-universal-v1.8.0.apk", asset.url)
        assertEquals(100L, asset.size)
        assertEquals("deadbeef", asset.sha256)
    }
}
