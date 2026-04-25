# ──────────────────────────────────────────────────────────────
# ExpenseTracker — R8 / ProGuard rules
# ──────────────────────────────────────────────────────────────

# ── Debugging: keep line numbers for crash stack-traces ──────
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ── Kotlin ───────────────────────────────────────────────────
# Keep Kotlin Metadata so reflection-based libraries (Hilt, Room)
# can still read annotations at runtime.
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-dontwarn kotlinx.**

# ── Room (@Embedded POJOs) ───────────────────────────────────
# Room's KSP generates all DAO impls at compile time, but
# @Embedded data classes must not be obfuscated because Room
# maps column names to field names at runtime.
-keep class com.sinxn.expensetracker.core.model.** { *; }

# ── osmdroid ─────────────────────────────────────────────────
# osmdroid uses reflection for tile providers and overlays.
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# ── Gson (dependency present, future-proofed) ────────────────
# Gson uses reflection to serialize/deserialize. Keep TypeToken
# and any @SerializedName-annotated fields.
-keepattributes Signature
-keep class com.google.gson.** { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-dontwarn com.google.gson.**

# ── Google Play Services ─────────────────────────────────────
-dontwarn com.google.android.gms.**

# ── AndroidX / Jetpack (safety net) ──────────────────────────
-dontwarn androidx.**
-keep class androidx.datastore.** { *; }

# ── Coroutines ───────────────────────────────────────────────
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# ── Hilt / Dagger (consumer rules handle most, suppress warns)
-dontwarn dagger.**
-dontwarn javax.inject.**

# ── Remove Log calls in release (optional, reduces noise) ────
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}