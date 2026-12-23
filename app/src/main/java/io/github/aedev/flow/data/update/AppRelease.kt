package io.github.aedev.flow.data.update

import java.time.Instant

/** A published Pixflow release that is newer than the running build. */
data class AppRelease(
    val version: String,
    val tag: String,
    val notes: String,
    val publishedAt: Instant?,
    val pageUrl: String,
    val apk: ReleaseApk?,
)

/** The APK this device should install: the build for its ABI, with the size and digest GitHub reports. */
data class ReleaseApk(
    val name: String,
    val url: String,
    val sizeBytes: Long,
    val sha256: String?,
)

/** Orders dotted version names, ignoring a leading `v` and anything after the first `-`. */
object AppVersions {
    fun normalize(version: String): String = version.trim().removePrefix("v").substringBefore('-')

    /** A release as the update page names it; [AppRelease.version] carries the build, which alone tells two releases apart. */
    fun build(
        versionName: String,
        build: Int,
    ): String = if (build > 0) "${normalize(versionName)}-build$build" else normalize(versionName)

    fun nightly(run: Int): String = "nightly.$run"

    /** The running build as the update page names it: a nightly by its run, so it reads like the release it is compared with. */
    fun installedLabel(
        versionName: String,
        nightlyRun: Int,
        build: Int = 0,
    ): String = if (nightlyRun > 0) nightly(nightlyRun) else build(versionName, build)

    fun isNewer(
        candidate: String,
        current: String,
    ): Boolean {
        val candidateParts = normalize(candidate).split('.').map { it.toIntOrNull() ?: 0 }
        val currentParts = normalize(current).split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(candidateParts.size, currentParts.size)) {
            val a = candidateParts.getOrElse(i) { 0 }
            val b = currentParts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
