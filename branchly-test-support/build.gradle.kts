plugins {
    id("branchly.java-library")
}

dependencies {
    implementation(platform(libs.spring.boot.bom))
    implementation(libs.junit.jupiter.api)
    implementation(libs.mockito.junit.jupiter)

    testImplementation(libs.spring.boot.starter.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}