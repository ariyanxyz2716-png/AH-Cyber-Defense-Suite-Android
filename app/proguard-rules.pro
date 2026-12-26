# AH Cyber Defense Suite - ProGuard / R8 rules
-keepattributes *Annotation*
-keep class com.ahcyberdefense.suite.data.local.db.** { *; }
-dontwarn java.nio.file.**
