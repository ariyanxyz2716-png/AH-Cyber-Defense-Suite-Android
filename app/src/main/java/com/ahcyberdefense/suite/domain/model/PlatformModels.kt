package com.ahcyberdefense.suite.domain.model

/**
 * Platform models for Increment 0 (Shared Core).
 *
 * These cover the Target Scope Manager, the authorization audit log,
 * platform reports, device posture snapshots, academy progress and
 * the 14-module catalog. Nothing here touches the network or storage.
 */

enum class ModuleStatus(val label: String) {
    READY("Ready"),
    IN_PROGRESS("In progress"),
    PLANNED("Planned")
}

data class ModuleInfo(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val descriptionBn: String,
    val status: ModuleStatus,
    /** Navigation route when the module is usable, null while planned. */
    val route: String?
)

/** The 14-module catalog. Status reflects what really works today. */
object ModulesCatalog {
    val modules: List<ModuleInfo> = listOf(
        ModuleInfo(
            "web_api", "Web & API Security", "ওয়েব ও API নিরাপত্তা",
            "নিজের ওয়েবসাইটের TLS, সিকিউরিটি হেডার ও কুকি যাচাই।",
            ModuleStatus.READY, "website"
        ),
        ModuleInfo(
            "network", "Network Security", "নেটওয়ার্ক নিরাপত্তা",
            "নিজের ডিভাইস ও নিজের নেটওয়ার্কের মৌলিক যাচাই।",
            ModuleStatus.PLANNED, null
        ),
        ModuleInfo(
            "android", "Android Security", "অ্যান্ড্রয়েড নিরাপত্তা",
            "APK ম্যানিফেস্ট, পারমিশন ও কম্পোনেন্ট পরীক্ষা।",
            ModuleStatus.READY, "apk"
        ),
        ModuleInfo(
            "linux", "Linux Security", "লিনাক্স নিরাপত্তা",
            "নিজের সার্ভারের SSH দিয়ে শুধু-পড়া (read-only) অডিট।",
            ModuleStatus.PLANNED, null
        ),
        ModuleInfo(
            "forensics", "Digital Forensics", "ডিজিটাল ফরেনসিক",
            "ফাইলের হ্যাশ, মেটাডেটা ও টাইমলাইন যাচাই।",
            ModuleStatus.PLANNED, null
        ),
        ModuleInfo(
            "threat_intel", "Threat Intelligence", "থ্রেট ইন্টেলিজেন্স",
            "অফলাইন IoC তালিকার সাথে মিলিয়ে দেখা।",
            ModuleStatus.PLANNED, null
        ),
        ModuleInfo(
            "malware_static", "Malware Static Analysis", "ম্যালওয়্যার স্ট্যাটিক অ্যানালাইসিস",
            "APK-র ভেতরের সন্দেহজনক স্ট্রিং ও প্যাটার্ন খোঁজা।",
            ModuleStatus.IN_PROGRESS, "apk"
        ),
        ModuleInfo(
            "wifi", "Wi-Fi Security Assessment", "ওয়াই-ফাই নিরাপত্তা যাচাই",
            "আশেপাশের নেটওয়ার্কের এনক্রিপশন ধরন ও দুর্বলতা।",
            ModuleStatus.PLANNED, null
        ),
        ModuleInfo(
            "cloud", "Cloud Security Audit", "ক্লাউড নিরাপত্তা অডিট",
            "নিজের ক্লাউডের গাইডলাইনভিত্তিক যাচাই।",
            ModuleStatus.PLANNED, null
        ),
        ModuleInfo(
            "password", "Password Security", "পাসওয়ার্ড নিরাপত্তা",
            "অফলাইন শক্তি মাপা, জেনারেটর ও ফাঁস যাচাই।",
            ModuleStatus.PLANNED, null
        ),
        ModuleInfo(
            "defensive", "Defensive Security", "প্রতিরক্ষামূলক নিরাপত্তা",
            "ডিভাইস হার্ডেনিং চেকলিস্ট ও প্রতিরক্ষা স্কোর।",
            ModuleStatus.PLANNED, null
        ),
        ModuleInfo(
            "academy", "Ethical Hacking Practice Academy", "এথিক্যাল হ্যাকিং প্র্যাকটিস একাডেমি",
            "বাংলা পাঠ ও কুইজ — শুধু পড়াশোনা, কোনো লাইভ ল্যাব নয়।",
            ModuleStatus.PLANNED, null
        ),
        ModuleInfo(
            "ai_assistant", "AI Security Assistant", "AI নিরাপত্তা সহকারী",
            "রিপোর্টের সারাংশ ও বাংলায় ঠিক করার উপায়।",
            ModuleStatus.READY, "ai"
        ),
        ModuleInfo(
            "reporting", "Security Reporting Center", "নিরাপত্তা রিপোর্ট কেন্দ্র",
            "ফাইন্ডিং থেকে রিপোর্ট বানানো ও সংরক্ষণ।",
            ModuleStatus.IN_PROGRESS, "history"
        )
    )

    fun byId(id: String): ModuleInfo? = modules.firstOrNull { it.id == id }
}

/** An authorized scope target. The stored URL never contains query params. */
data class ScopeTarget(
    val id: Long = 0L,
    val name: String,
    val normalizedUrl: String,
    val type: String,
    val authorized: Boolean,
    val authorizedAtEpochMs: Long
)

/** One immutable audit-log entry. */
data class AuditEntry(
    val id: Long = 0L,
    val action: String,
    val target: String,
    val timestampEpochMs: Long
)

/** A report built from real findings. Retest status is tracked, never faked. */
data class PlatformReport(
    val id: Long = 0L,
    val module: String,
    val title: String,
    val severity: Severity,
    val evidence: String,
    val endpoint: String,
    val steps: String,
    val risk: String,
    val fix: String,
    val retestStatus: String,
    val timestampEpochMs: Long
)

/** One device-posture snapshot row (label + status + detail). */
data class DevicePosture(
    val id: Long = 0L,
    val label: String,
    val status: String,
    val detail: String,
    val timestampEpochMs: Long
)

/** Academy lesson progress (study content only). */
data class AcademyLesson(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val done: Boolean = false,
    val quizScore: Int? = null
)
