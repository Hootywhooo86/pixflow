package io.github.aedev.flow.data.update

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant

class GitHubReleaseTest {
    private fun asset(
        name: String,
        size: Long = 1,
        digest: String? = null,
    ) = GitHubAsset(name, "https://example.test/$name", size, digest)

    private val splits = listOf(asset("pixflow-armeabi-v7a.apk"), asset("checksums.txt"), asset("pixflow-arm64-v8a.apk"))
    private val universal = asset("pixflow.apk")

    @Test
    fun `an arm64 device gets the arm64 build`() {
        assertThat(selectApk(splits + universal, listOf("arm64-v8a", "armeabi-v7a"))?.name).isEqualTo("pixflow-arm64-v8a.apk")
    }

    @Test
    fun `an arm32 device gets the armv7 build`() {
        assertThat(selectApk(splits + universal, listOf("armeabi-v7a", "armeabi"))?.name).isEqualTo("pixflow-armeabi-v7a.apk")
    }

    @Test
    fun `an unpublished abi gets the universal build, even when it can translate another one`() {
        assertThat(selectApk(splits + universal, listOf("x86_64"))?.name).isEqualTo("pixflow.apk")
        assertThat(selectApk(splits + universal, listOf("x86_64", "arm64-v8a"))?.name).isEqualTo("pixflow.apk")
    }

    @Test
    fun `without a universal build a device takes a split it can run, or nothing`() {
        assertThat(selectApk(splits, listOf("x86_64", "arm64-v8a"))?.name).isEqualTo("pixflow-arm64-v8a.apk")
        assertThat(selectApk(splits, listOf("x86_64", "x86"))).isNull()
    }

    @Test
    fun `an apk of Flow's is never picked`() {
        val flow = listOf("flow.apk", "flow-arm64-v8a.apk", "flow-foss-arm64-v8a.apk", "app-release.apk").map { asset(it) }

        assertThat(selectApk(flow, listOf("arm64-v8a", "armeabi-v7a"))).isNull()
        assertThat(selectApk(flow + universal, listOf("arm64-v8a"))?.name).isEqualTo("pixflow.apk")
    }

    @Test
    fun `an auth build is never picked for github`() {
        val assets = listOf(asset("pixflow-auth.apk"), asset("pixflow-auth-arm64-v8a.apk"), asset("pixflow.apk"))

        assertThat(selectApk(assets, listOf("arm64-v8a"))?.name).isEqualTo("pixflow.apk")
        assertThat(selectApk(listOf(asset("pixflow-auth.apk")), listOf("arm64-v8a"))).isNull()
    }

    @Test
    fun `the auth build picks only auth apks`() {
        val assets = splits + listOf(asset("pixflow.apk"), asset("pixflow-auth-armeabi-v7a.apk"), asset("pixflow-auth-arm64-v8a.apk"))

        assertThat(selectApk(assets, listOf("arm64-v8a"), "pixflow-auth")?.name).isEqualTo("pixflow-auth-arm64-v8a.apk")
        assertThat(selectApk(assets, listOf("x86_64"), "pixflow-auth")).isNull()
        assertThat(selectApk(splits + asset("pixflow.apk"), listOf("arm64-v8a"), "pixflow-auth")).isNull()
    }

    @Test
    fun `the auth nightly picks only the auth nightly apk`() {
        val nightly =
            GitHubRelease(tagName = "nightly", assets = listOf(asset("pixflow-nightly-1430.apk"), asset("pixflow-auth-nightly-1431.apk")))

        assertThat(
            nightly.toNightlyReleaseIfNewer(currentRun = 1428, apkPrefix = "pixflow-auth")?.apk?.name,
        ).isEqualTo("pixflow-auth-nightly-1431.apk")
        assertThat(nightly.toNightlyReleaseIfNewer(currentRun = 1428)?.apk?.name).isEqualTo("pixflow-nightly-1430.apk")
    }

    @Test
    fun `versions compare numerically and ignore the prefix and suffix`() {
        assertThat(AppVersions.isNewer("v2.10.0", "2.9.9")).isTrue()
        assertThat(AppVersions.isNewer("v2.2.5", "2.2.5-debug")).isFalse()
        assertThat(AppVersions.isNewer("2.2", "2.2.0")).isFalse()
        assertThat(AppVersions.isNewer("v2.2.1", "2.3.0")).isFalse()
    }

    @Test
    fun `a newer build carries its apk size, digest and date`() {
        val json =
            """
            {"tag_name":"v1.0.0-build12","body":"## New","html_url":"https://github.com/Hootywhooo86/pixflow/releases/tag/v1.0.0-build12",
             "published_at":"2026-12-28T10:00:00Z","draft":false,"prerelease":false,
             "assets":[{"name":"pixflow-arm64-v8a.apk","browser_download_url":"https://example.test/a","size":17613193,
                        "digest":"sha256:F900AB"}]}
            """.trimIndent()

        val release = parseGitHubRelease(json).toAppReleaseIfNewer("1.0.0", currentBuild = 9, listOf("arm64-v8a"))

        assertThat(release?.version).isEqualTo("1.0.0-build12")
        assertThat(release?.tag).isEqualTo("v1.0.0-build12")
        assertThat(release?.publishedAt).isEqualTo(Instant.parse("2026-12-28T10:00:00Z"))
        assertThat(release?.apk).isEqualTo(ReleaseApk("pixflow-arm64-v8a.apk", "https://example.test/a", 17613193, "f900ab"))
    }

    private fun offered(
        tag: String,
        version: String,
        build: Int,
    ) = GitHubRelease(tagName = tag).toAppReleaseIfNewer(version, build, listOf("arm64-v8a")) != null

    @Test
    fun `builds compare as numbers, whatever the version name says`() {
        assertThat(offered("v1.0.0-build10", "1.0.0", 9)).isTrue()
        assertThat(offered("v1.0.0-build9", "1.0.0", 9)).isFalse()
        assertThat(offered("v1.0.0-build9", "1.0.0", 10)).isFalse()
        assertThat(offered("v1.1.0-build8", "1.0.0", 9)).isFalse()
    }

    @Test
    fun `a local build is offered only a newer version`() {
        assertThat(offered("v1.0.0-build12", "1.0.0-debug", 0)).isFalse()
        assertThat(offered("v1.0.1-build12", "1.0.0-debug", 0)).isTrue()
    }

    @Test
    fun `a tag without a build, like Flow's own, is never offered`() {
        listOf("v3.0.5", "v9.9.9", "nightly", "", "v1.0.0-build", "v1.0.0-buildx", "v1.0.0-build99999999999").forEach { tag ->
            assertThat(offered(tag, "1.0.0", 1)).isFalse()
            assertThat(offered(tag, "1.0.0", 0)).isFalse()
        }
    }

    @Test
    fun `a newer nightly run is offered with its own apk`() {
        val nightly = GitHubRelease(tagName = "nightly", assets = listOf(asset("pixflow-nightly-1430.apk"), asset("checksums.txt")))

        val release = nightly.toNightlyReleaseIfNewer(currentRun = 1428)

        assertThat(release?.version).isEqualTo("nightly.1430")
        assertThat(release?.apk?.name).isEqualTo("pixflow-nightly-1430.apk")
    }

    @Test
    fun `nightly release notes are filtered to runs newer than the installed one`() {
        val body = "Built from abc by run 1430.\n\n# Run 1430\n\n## Fixed\n- New fix (#2)\n\n# Run 1427\n\n## New\n- Old feature (#1)"
        val nightly = GitHubRelease(tagName = "nightly", body = body, assets = listOf(asset("pixflow-nightly-1430.apk")))

        val notes = nightly.toNightlyReleaseIfNewer(currentRun = 1428)?.notes

        assertThat(notes).isEqualTo("Built from abc by run 1430.\n\n## Fixed\n- New fix (#2)")
    }

    @Test
    fun `a nightly is dated by its apk because the rolling release keeps its first date`() {
        val apk = GitHubAsset("pixflow-nightly-1430.apk", "https://example.test/a", 1, null, updatedAt = "2026-11-04T13:32:28Z")
        val nightly = GitHubRelease(tagName = "nightly", publishedAt = "2026-09-29T11:39:22Z", assets = listOf(apk))

        assertThat(nightly.toNightlyReleaseIfNewer(currentRun = 1428)?.publishedAt).isEqualTo(Instant.parse("2026-11-04T13:32:28Z"))
    }

    @Test
    fun `a nightly apk without a date falls back to the release date`() {
        val nightly =
            GitHubRelease(tagName = "nightly", publishedAt = "2026-09-29T11:39:22Z", assets = listOf(asset("pixflow-nightly-1430.apk")))

        assertThat(nightly.toNightlyReleaseIfNewer(currentRun = 1428)?.publishedAt).isEqualTo(Instant.parse("2026-09-29T11:39:22Z"))
    }

    @Test
    fun `the update page names a nightly by its run and a stable build by its version`() {
        assertThat(AppVersions.installedLabel("3.0.0-nightly.1914+52d4b63", nightlyRun = 1914)).isEqualTo("nightly.1914")
        assertThat(AppVersions.installedLabel("3.0.0-nightly", nightlyRun = 0)).isEqualTo("3.0.0")
        assertThat(AppVersions.installedLabel("3.0.0", nightlyRun = 0)).isEqualTo("3.0.0")
        assertThat(AppVersions.installedLabel("1.0.0", nightlyRun = 0, build = 7)).isEqualTo("1.0.0-build7")
    }

    @Test
    fun `the running nightly or an older one is not an update`() {
        val nightly = GitHubRelease(tagName = "nightly", assets = listOf(asset("pixflow-nightly-1428.apk")))

        assertThat(nightly.toNightlyReleaseIfNewer(currentRun = 1428)).isNull()
        assertThat(nightly.toNightlyReleaseIfNewer(currentRun = 1500)).isNull()
    }

    @Test
    fun `a local nightly build never offers an update`() {
        val nightly = GitHubRelease(tagName = "nightly", assets = listOf(asset("pixflow-nightly-1430.apk")))

        assertThat(nightly.toNightlyReleaseIfNewer(currentRun = 0)).isNull()
    }

    @Test
    fun `a nightly release without a nightly apk offers nothing`() {
        val nightly = GitHubRelease(tagName = "nightly", assets = listOf(asset("pixflow.apk"), asset("pixflow-arm64-v8a.apk")))

        assertThat(nightly.toNightlyReleaseIfNewer(currentRun = 1)).isNull()
    }

    @Test
    fun `the stable updater never picks a nightly apk`() {
        assertThat(selectApk(listOf(asset("pixflow-nightly-1430.apk")), listOf("arm64-v8a"))).isNull()
    }
}
