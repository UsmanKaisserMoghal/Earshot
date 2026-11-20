// Plugins are declared here with `apply false` so every module resolves one version of each.
//
// ksp, room and roborazzi are not applied to any module yet. Declaring them here still puts their
// plugin artifacts on the build classpath, so a catalog version that does not resolve (or does not
// load next to this AGP) fails the build today instead of at the work package that needs it.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.roborazzi) apply false
}
