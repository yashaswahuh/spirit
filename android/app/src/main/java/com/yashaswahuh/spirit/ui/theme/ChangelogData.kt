package com.yashaswahuh.spirit.ui.theme

data class ChangelogEntry(
    val version: String,
    val date: String,
    val title: String,
    val highlights: List<String>
)

data class OpenSourceCredit(
    val name: String,
    val license: String,
    val description: String,
    val url: String
)

object ChangelogData {
    val entries = listOf(
        ChangelogEntry(
            version = "v2.0.0",
            date = "2026-12-14",
            title = "Native Kotlin Android & Material 3 Expressive",
            highlights = listOf(
                "Rebuilt the Android app natively in Kotlin, Jetpack Compose & Room (zero Capacitor WebView)",
                "Added Material 3 Expressive UI revamp with new academic icon, fluid animations, and Classic UI toggle",
                "Fixed Catch-Up unmarked classes sync, What-If Bunk Planner next-class-day detection, and background math",
                "Added in-app GitHub Releases APK self-updater with SHA-256 verification and Open-Source Credits"
            )
        ),
        ChangelogEntry(
            version = "v1.0.7",
            date = "2026-10-28",
            title = "Tasks, Exams & PDF Reports",
            highlights = listOf(
                "Added Tasks & Exams tracker with exam-day timetable collision policies",
                "Added official PDF attendance reports and .ics calendar export with alarms",
                "Added deterministic SHA-256 verification for updates"
            )
        ),
        ChangelogEntry(
            version = "v1.0.6",
            date = "2026-10-18",
            title = "Resilient Update CDN & Mirrors",
            highlights = listOf(
                "Switched update manifest and bundle delivery to redirect-free CDN endpoints",
                "Improved checksum verification and fallback mirror recovery"
            )
        ),
        ChangelogEntry(
            version = "v1.0.4",
            date = "2026-10-12",
            title = "Split Theory/Lab & Saturday Rules",
            highlights = listOf(
                "Added independent Theory & Lab attendance tracking for integrated courses",
                "Added automatic Saturday attendance reconciliation when switching Saturday rules"
            )
        ),
        ChangelogEntry(
            version = "v1.0.1",
            date = "2026-10-07",
            title = "Initial Local-First Release",
            highlights = listOf(
                "Launched 100% offline-first attendance tracker, weekly timetable, What-If simulator, and SGPA/CGPA engine"
            )
        )
    )

    val credits = listOf(
        OpenSourceCredit(
            name = "Material 3 Expressive & AndroidX Compose",
            license = "Apache-2.0",
            description = "Dynamic tonal color palettes, Material You, expressive shapes, and Jetpack Compose UI toolkit.",
            url = "https://m3.material.io"
        ),
        OpenSourceCredit(
            name = "Material Symbols & Icons Extended",
            license = "Apache-2.0",
            description = "Open-source vector icon library used across native Android screens.",
            url = "https://fonts.google.com/icons"
        ),
        OpenSourceCredit(
            name = "AndroidX Room, DataStore & WorkManager",
            license = "Apache-2.0",
            description = "Local-first SQLite persistence, reactive preferences, and offline reminder scheduling.",
            url = "https://developer.android.com/jetpack"
        ),
        OpenSourceCredit(
            name = "Kotlinx Serialization",
            license = "Apache-2.0",
            description = "Cross-platform JSON backup serialization compatible with the Spirit Web app.",
            url = "https://github.com/Kotlin/kotlinx.serialization"
        )
    )
}
