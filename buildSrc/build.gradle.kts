// Holds the dependency-policy gate. It lives in buildSrc, not in a module, because it is build
// tooling: ADR 0011 limits the product to three Gradle modules and this is not one of them.
plugins {
    `kotlin-dsl`
}

repositories {
    mavenCentral()
}
