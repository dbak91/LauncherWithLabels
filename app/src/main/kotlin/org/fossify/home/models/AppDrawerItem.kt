package org.fossify.home.models

import org.fossify.commons.extensions.normalizeString

sealed class AppDrawerItem {
    abstract val stableId: Long
    abstract val sectionLetter: String

    data class LetterBanner(
        override val sectionLetter: String,
        val appCount: Int
    ) : AppDrawerItem() {
        override val stableId: Long = ("banner:$sectionLetter").hashCode().toLong()
    }

    data class AppEntry(
        val app: AppLauncher,
        override val sectionLetter: String
    ) : AppDrawerItem() {
        override val stableId: Long = app.getLauncherIdentifier().hashCode().toLong()
    }
}

fun AppLauncher.drawerSectionLetter(): String {
    val firstChar = title.normalizeString().trim().firstOrNull()?.uppercaseChar()
    return if (firstChar != null && firstChar in 'A'..'Z') {
        firstChar.toString()
    } else {
        "#"
    }
}

fun buildAlphabeticalDrawerItems(apps: List<AppLauncher>): List<AppDrawerItem> {
    if (apps.isEmpty()) return emptyList()

    val grouped = LinkedHashMap<String, MutableList<AppLauncher>>()
    val sortedApps = apps.sortedWith(
        compareBy(
            { it.drawerSectionLetter() == "#" },
            { it.title.normalizeString().lowercase() },
            { it.packageName }
        )
    )

    for (app in sortedApps) {
        val letter = app.drawerSectionLetter()
        grouped.getOrPut(letter) { mutableListOf() }.add(app)
    }

    val items = ArrayList<AppDrawerItem>(sortedApps.size + grouped.size)
    for ((letter, groupApps) in grouped) {
        items.add(AppDrawerItem.LetterBanner(sectionLetter = letter, appCount = groupApps.size))
        for (app in groupApps) {
            items.add(AppDrawerItem.AppEntry(app = app, sectionLetter = letter))
        }
    }
    return items
}
