plugins {
    // ✅ Make sure you specify version here
    id("com.google.gms.google-services") version "4.4.3" apply false

    // ✅ This line uses your alias if you're using libs.versions.toml
    alias(libs.plugins.android.application) apply false
}
