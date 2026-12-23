package io.github.aedev.flow.ui.screens.settings.index

import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.settings.SettingEntry
import io.github.aedev.flow.ui.components.settings.SettingsDestination

internal object AboutIndex {
    private val page = SettingsDestination.ABOUT

    private fun entry(
        key: String,
        title: Int,
        section: Int,
        summary: Int? = null,
    ) = SettingEntry(
        key = "about.$key",
        title = title,
        summary = summary,
        section = section,
        keywords = R.string.settings_keywords_about,
        destination = page,
    )

    val changelog = entry("changelog", R.string.about_changelog, R.string.section_app, R.string.whats_new_in_flow)
    val website = entry("website", R.string.about_website, R.string.pixflow_section_flow, R.string.about_website_address)
    val github = entry("github", R.string.github_label, R.string.section_contact, R.string.github_subtitle)
    val reddit = entry("reddit", R.string.about_reddit, R.string.pixflow_section_flow, R.string.about_reddit_subtitle)
    val creator = entry("creator", R.string.about_creator, R.string.pixflow_section_flow, R.string.about_creator_name)
    val license = entry("license", R.string.about_license, R.string.section_legal, R.string.about_license_name)
    val newPipe = entry("newpipe", R.string.newpipe_extractor_title, R.string.section_legal, R.string.newpipe_extractor_subtitle)
    val notices = entry("notices", R.string.about_notices, R.string.section_legal, R.string.about_notices_summary)
    val deviceInfo = entry("device_info", R.string.about_device_info, R.string.section_device)

    val flowCredit = entry("flow_credit", R.string.pixflow_credit_title, R.string.pixflow_section_flow, R.string.pixflow_credit_summary)
    val flowLicense = entry("flow_license", R.string.pixflow_flow_license, R.string.pixflow_section_flow, R.string.about_license_name)

    val all = listOf(flowCredit, flowLicense, changelog, website, github, reddit, creator, license, newPipe, notices, deviceInfo)
}
