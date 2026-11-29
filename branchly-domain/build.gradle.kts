plugins {
    id("branchly.java-library")
}

dependencies {
    implementation(platform(libs.spring.boot.bom))
    implementation(libs.commons.lang3)

    // Lombok: compile-time only, so the domain still ships with no runtime dependencies.
    // No implementation(platform(...)) here, so compileOnly needs its own BOM for the version.
    compileOnly(platform(libs.spring.boot.bom))
    compileOnly(libs.lombok)
    annotationProcessor(platform(libs.spring.boot.bom))
    annotationProcessor(libs.lombok)

    testImplementation(platform(libs.spring.boot.bom))
    testImplementation(libs.spring.boot.starter.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}