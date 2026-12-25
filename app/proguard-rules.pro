# Ink Master reads its bundled content with the hand-written JSON codec in :domain
# (no reflection-based serialization), so no model classes need extra keep rules.
# Compose, AndroidX and Kotlin ship their own consumer rules.

# Keep the launcher activity entry point.
-keep class app.inkmaster.MainActivity { *; }

# Keep line numbers for readable crash stack traces without leaking local variable names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
