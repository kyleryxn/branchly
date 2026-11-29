plugins {
    id("branchly.java-library")
}

dependencies {
    implementation(platform(libs.spring.boot.bom))
    implementation(project(":branchly-domain"))
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.flyway.postgresql)
    runtimeOnly(libs.postgresql)

    compileOnly(libs.lombok)
    annotationProcessor(platform(libs.spring.boot.bom)) // annotationProcessor doesn't inherit the implementation BOM
    annotationProcessor(libs.lombok)

    testImplementation(libs.spring.boot.starter.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}