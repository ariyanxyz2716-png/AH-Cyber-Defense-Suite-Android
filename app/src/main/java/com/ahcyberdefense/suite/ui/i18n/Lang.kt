package com.ahcyberdefense.suite.ui.i18n

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object Lang {
    var bangla by mutableStateOf(false)
        private set
    private fun prefs(c: Context) = c.getSharedPreferences("ah_lang", Context.MODE_PRIVATE)
    fun load(c: Context) { bangla = prefs(c).getBoolean("bn", false) }
    fun toggle(c: Context) {
        bangla = !bangla
        prefs(c).edit().putBoolean("bn", bangla).apply()
    }
}

fun tr(s: String): String = when {
    !Lang.bangla -> s
    s.startsWith("Too many attempts") -> "অনেকবার ভুল হয়েছে। কিছুক্ষণ পরে চেষ্টা করুন।"
    else -> BN[s] ?: s
}

@Composable
fun LanguageButton() {
    val context = androidx.compose.ui.platform.LocalContext.current
    TextButton(onClick = { Lang.toggle(context) }) { Text(if (Lang.bangla) "English" else "বাংলা") }
}

private val BN = mapOf(
    "Login" to "লগইন",
    "Create Account" to "অ্যাকাউন্ট খুলুন",
    "Admin username" to "অ্যাডমিন ইউজারনেম",
    "Password" to "পাসওয়ার্ড",
    "Confirm password" to "পাসওয়ার্ড আবার লিখুন",
    "Hide password" to "পাসওয়ার্ড লুকান",
    "Show password" to "পাসওয়ার্ড দেখুন",
    "Please wait..." to "অপেক্ষা করুন...",
    "CREATE ACCOUNT" to "অ্যাকাউন্ট খুলুন",
    "LOGIN" to "লগইন করুন",
    "The account is stored only on this phone." to "অ্যাকাউন্টটি শুধু এই ফোনেই থাকে।",
    "An admin account already exists." to "অ্যাডমিন অ্যাকাউন্ট আগে থেকেই আছে।",
    "Username needs at least 3 characters." to "ইউজারনেম কমপক্ষে ৩ অক্ষরের হতে হবে।",
    "Password needs at least 8 characters." to "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে।",
    "Passwords do not match." to "পাসওয়ার্ড দুটি মেলেনি।",
    "Create an account first." to "আগে অ্যাকাউন্ট খুলুন।",
    "Wrong username or password." to "ইউজারনেম বা পাসওয়ার্ড ভুল।",
    "Local Defensive Security Suite" to "ফোনের নিরাপত্তা টুল",
    "  Execution Engine" to "  স্ক্যান ইঞ্জিন",
    "Authorized Target URL" to "অনুমোদিত ওয়েবসাইটের লিংক",
    "Cycles" to "কতবার",
    "Next Tick" to "পরের স্ক্যান",
    "Last Duration" to "শেষবার সময়",
    "Scans" to "স্ক্যান",
    "Findings" to "পাওয়া সমস্যা",
    "High/Crit" to "গুরুতর",
    "Security Modules" to "নিরাপত্তা অংশ",
    "Website Security" to "ওয়েবসাইট নিরাপত্তা",
    "TLS & headers" to "TLS ও হেডার",
    "APK Analyzer" to "APK পরীক্ষা",
    "Manifest & perms" to "পারমিশন যাচাই",
    "Source Analyzer" to "সোর্স কোড পরীক্ষা",
    "Secrets & patterns" to "গোপন তথ্য ও ঝুঁকি",
    "Scan History" to "স্ক্যানের ইতিহাস",
    "AI Analyst" to "AI বিশ্লেষক",
    "Report summary" to "রিপোর্টের সারাংশ",
    "Settings & Tools" to "সেটিংস ও টুল",
    "Intervals & APIs" to "সময় ও API",
    "Authorized defensive checks: URL validation, HTTPS, TLS certificate metadata, and security headers." to "অনুমোদিত পরীক্ষা: লিংক যাচাই, HTTPS, TLS সার্টিফিকেট ও নিরাপত্তা হেডার।",
    "Authorized URL" to "অনুমোদিত লিংক",
    "Scanning..." to "স্ক্যান হচ্ছে...",
    "Run Authorized Check" to "পরীক্ষা শুরু করুন",
    "Imports an APK privately, inspects manifest flags, permissions, and exported components, then deletes the temporary copy." to "APK ফোনের ভেতরেই পরীক্ষা করে: পারমিশন ও খোলা অংশ দেখে, তারপর অস্থায়ী কপি মুছে ফেলে।",
    "  Analyzing APK..." to "  APK পরীক্ষা হচ্ছে...",
    "  Import APK from Storage" to "  ফোন থেকে APK বাছুন",
    "Source Code Analyzer" to "সোর্স কোড পরীক্ষা",
    "Local pattern matching for hardcoded secrets, weak crypto, TLS bypasses, and SQL concatenation." to "কোডে লেখা গোপন তথ্য, দুর্বল এনক্রিপশন, TLS ফাঁকি ও SQL ঝুঁকি খোঁজে।",
    "  Import Source File" to "  সোর্স ফাইল বাছুন",
    "Snippet File Name" to "ফাইলের নাম",
    "Or paste code snippet" to "অথবা কোড পেস্ট করুন",
    "Analyze Code Locally" to "কোড পরীক্ষা করুন",
    "Clear" to "সব মুছুন",
    "No scan reports stored yet." to "এখনো কোনো রিপোর্ট নেই।",
    "Delete" to "মুছুন",
    "Summarize in AI Analyst" to "AI বিশ্লেষকে সারাংশ দেখুন",
    "AI Security Analyst" to "AI নিরাপত্তা বিশ্লেষক",
    "AI-ready architecture. Works offline without an API key using a deterministic local rule-based summarizer (no fake AI replies)." to "API key ছাড়াই অফলাইনে নির্দিষ্ট নিয়ম মেনে সারাংশ বানায় (কোনো নকল AI উত্তর নয়)।",
    "Provider Mode: Local Rule-Based Summarizer" to "মোড: ফোনেই নিয়মভিত্তিক সারাংশ",
    "Summarize Latest Report" to "শেষ রিপোর্টের সারাংশ",
    "Risk Overview" to "ঝুঁকির চিত্র",
    "Prioritized Actions" to "আগে যা করবেন",
    "Settings & Integrations" to "সেটিংস ও সংযোগ",
    "Execution Interval" to "কত পরপর স্ক্যান",
    "Custom (seconds)" to "নিজের মতো (সেকেন্ড)",
    "Apply" to "প্রয়োগ করুন",
    "Foreground Notification" to "চলমান নোটিফিকেশন",
    "AI Analyst Endpoint (Optional)" to "AI সার্ভার (ঐচ্ছিক)",
    "Authorized HTTPS API Endpoint" to "অনুমোদিত HTTPS API লিংক",
    "Model Name" to "মডেলের নাম",
    "Save AI Config" to "AI সেটিং সেভ করুন",
    "External Security Tools (Authorized Host Required)" to "বাইরের নিরাপত্তা টুল (অনুমোদিত সার্ভার লাগবে)",
    "Remote Endpoint URL" to "দূরের সার্ভারের লিংক",
    "Save" to "সেভ করুন",
    "About" to "অ্যাপ সম্পর্কে",
    "Security & Responsible Use" to "নিরাপদ ও দায়িত্বশীল ব্যবহার",
    "• Only scan targets and files you own or are explicitly authorized to assess." to "• শুধু নিজের বা অনুমতি পাওয়া জিনিস স্ক্যান করুন।",
    "• No destructive testing, credential harvesting, or hidden monitoring." to "• ক্ষতিকর পরীক্ষা, পাসওয়ার্ড চুরি বা গোপন নজরদারি নয়।",
    "• Imported APKs are inspected inside private storage and deleted immediately afterward." to "• বাছাই করা APK অ্যাপের নিজস্ব জায়গায় পরীক্ষা করে সাথে সাথে মুছে ফেলা হয়।",
    "START SCAN" to "স্ক্যান শুরু",
    "RESUME" to "আবার চালান",
    "PAUSE" to "বিরতি",
    "STOP" to "বন্ধ",
    "Home" to "হোম",
    "Web" to "ওয়েব",
    "Code" to "কোড",
    "History" to "ইতিহাস",
    "Logout" to "লগআউট",
    "Settings" to "সেটিংস",
    "Idle" to "অপেক্ষায়",
    "Starting" to "শুরু হচ্ছে",
    "Running" to "চলছে",
    "Paused" to "বিরতিতে",
    "Stopping" to "বন্ধ হচ্ছে",
    "Completed" to "শেষ",
    "Error" to "ত্রুটি",
    // Increment 0 — Shared Core
    "All Modules" to "সব মডিউল",
    "14 modules — one shared core" to "১৪টি মডিউল — একটাই মূল কাঠামো",
    "Target Scope" to "টার্গেটের সীমা",
    "Authorized" to "অনুমোদিত",
    "Audit Log" to "অডিট লগ",
    "Only authorized targets can enter a scanning workflow." to "শুধু অনুমোদিত টার্গেটই স্ক্যান করা যাবে।",
    "Authorize Target" to "টার্গেট অনুমোদন করুন",
    "Reports" to "রিপোর্ট",
    "No reports yet." to "এখনো কোনো রিপোর্ট নেই।",
    "Build report from latest scan" to "সর্বশেষ স্ক্যান থেকে রিপোর্ট বানান",
    "Ready" to "প্রস্তুত",
    "In progress" to "কাজ চলছে",
    "Planned" to "পরিকল্পিত",
    "Ready — open it from here." to "প্রস্তুত — এখান থেকে খুলুন।",
    "Coming in a later increment." to "পরের ধাপে আসবে।",
    "Open" to "খুলুন",
    "Close" to "বন্ধ করুন",
    "Target name" to "টার্গেটের নাম",
    "My website" to "আমার ওয়েবসাইট",
    "Normalized URL (query removed)" to "সাধারণ URL (query বাদ দেওয়া হয়েছে)",
    "Invalid URL." to "ভুল URL।",
    "I confirm — this target is mine, or I have written permission to test it." to "আমি নিশ্চিত করছি — এই টার্গেট আমার নিজের, অথবা পরীক্ষার লিখিত অনুমতি আমার আছে।",
    "Target not authorized. Authorize it first." to "টার্গেট অনুমোদিত নয়। আগে অনুমোদন নিন।",
    "This authorization is saved in the audit log." to "এই অনুমোদন অডিট লগে সংরক্ষিত হবে।",
    "Target authorized." to "টার্গেট অনুমোদিত হয়েছে।",
    "No scans yet." to "এখনো কোনো স্ক্যান হয়নি।",
    "Report saved." to "রিপোর্ট সংরক্ষিত হয়েছে।",
    "Monitoring interval must be at least 15 seconds." to "মনিটরিং বিরতি কমপক্ষে ১৫ সেকেন্ড হতে হবে।",
    "Enter an authorized HTTPS target URL before starting." to "শুরু করার আগে অনুমোদিত HTTPS লিংক দিন।",
)
