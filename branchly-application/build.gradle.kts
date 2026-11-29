plugins {
    id("branchly.java-library")
}

dependencies {
    api(project(":branchly-domain"))

    implementation(platform(libs.spring.boot.bom))
    implementation(libs.spring.tx)

    compileOnly(libs.lombok)
    annotationProcessor(platform(libs.spring.boot.bom)) // annotationProcessor doesn't inherit the implementation BOM
    annotationProcessor(libs.lombok)

    testImplementation(libs.spring.boot.starter.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}