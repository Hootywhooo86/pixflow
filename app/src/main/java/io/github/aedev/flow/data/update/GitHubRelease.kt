package io.github.aedev.flow.data.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant

private val ReleaseJson = Json { ignoreUnknownKeys = true }
private const val SHA256_PREFIX = "sha256:"
private const val UNIVERSAL_APK = "pixflow.apk"

/** Pixflow's releases are tagged `v<version>-build<run>`. Flow's own tags carry no build, so none of them match. */
private val ReleaseTag = Regex("""v?(\d+(?:\.\d+)*)-build(\d{1,9})""")
private val NightlyApk = Regex("""pixflow-nightly-(\d+)\.apk""", RegexOption.IGNORE_CASE)

@Serializable
internal data class GitHubRelease(
    @SerialName("tag_name") val tagName: String = "",
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
internal data class GitHubAsset(
    val name: String = "",
    @SerialName("browser_download_url") val downloadUrl: String = "",
    val size: Long = 0,
    val digest: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

internal fun parseGitHubRelease(json: String): GitHubRelease = ReleaseJson.decodeFromString(GitHubRelease.serializer(), json)

/**
 * This release as an [AppRelease] when its build is newer than [currentBuild], otherwise null. The build
 * number is also the APK's versionCode, so it decides alone; a local build (0) compares version names.
 */
internal fun GitHubRelease.toAppReleaseIfNewer(
    currentVersion: String,
    currentBuild: Int,
    supportedAbis: List<String>,
): AppRelease? {
    val (version, buildText) = ReleaseTag.matchEntire(tagName.trim())?.destructured ?: return null
    val build = buildText.toInt()
    val newer = if (currentBuild > 0) build > currentBuild else AppVersions.isNewer(version, currentVersion)
    if (!newer) return null
    return AppRelease(
        version = AppVersions.build(version, build),
        tag = tagName,
        notes = body.orEmpty(),
        publishedAt = publishedAt?.let { runCatching { Instant.parse(it) }.getOrNull() },
        pageUrl = htmlUrl,
        apk = selectApk(assets, supportedAbis)?.toReleaseApk(),
    )
}

/**
 * The rolling nightly release as an [AppRelease] when its build is newer than [currentRun]. Nightly
 * builds are told apart by their CI run number, which the APK's name carries, so a local build
 * (run 0) never offers one.
 */
internal fun GitHubRelease.toNightlyReleaseIfNewer(currentRun: Int): AppRelease? {
    if (currentRun <= 0) return null
    val (apk, run) =
        assets
            .firstNotNullOfOrNull { asset -> NightlyApk.matchEntire(asset.name)?.let { asset to it.groupValues[1].toInt() } }
            ?: return null
    if (run <= currentRun) return null
    return AppRelease(
        version = AppVersions.nightly(run),
        tag = tagName,
        notes = filterNightlyNotes(body.orEmpty(), installedRun = currentRun),
        // The rolling release is edited in place, so its published_at never moves; the APK is new each run.
        publishedAt = (apk.updatedAt ?: publishedAt)?.let { runCatching { Instant.parse(it) }.getOrNull() },
        pageUrl = htmlUrl,
        apk = apk.toReleaseApk(),
    )
}

/**
 * The APK for this device: the split build for its preferred ABI, else the universal `pixflow.apk`, else a
 * split for another ABI it runs. Only Pixflow's own file names count, so an APK of Flow's is never picked.
 */
internal fun selectApk(
    assets: List<GitHubAsset>,
    supportedAbis: List<String>,
): GitHubAsset? {
    fun named(name: String) = assets.firstOrNull { it.name.equals(name, ignoreCase = true) }

    fun split(abi: String) = named("pixflow-$abi.apk")
    return supportedAbis.firstOrNull()?.let(::split)
        ?: named(UNIVERSAL_APK)
        ?: supportedAbis.firstNotNullOfOrNull(::split)
}

private fun GitHubAsset.toReleaseApk(): ReleaseApk =
    ReleaseApk(
        name = name,
        url = downloadUrl,
        sizeBytes = size,
        sha256 = digest?.takeIf { it.startsWith(SHA256_PREFIX) }?.removePrefix(SHA256_PREFIX)?.lowercase(),
    )
