plugins {
    id("branchly.java-common")
    alias(libs.plugins.spring.boot)
    id("branchly.angular-dev-server") // bootRun starts the frontend too
}

dependencies {
    implementation(platform(libs.spring.boot.bom))
    implementation(project(":branchly-api"))
    implementation(project(":branchly-application"))
    implementation(project(":branchly-persistence"))
    implementation(project(":branchly-geonames"))
    implementation(libs.spring.boot.starter.restclient) // RestClient.Builder for the GeoNames adapter
    implementation(libs.spring.boot.starter)
    implementation(libs.spring.boot.starter.webmvc)   // @RestControllerAdvice, ProblemDetail
    implementation(libs.spring.tx)                    // DataIntegrityViolationException

    compileOnly(libs.lombok)
    annotationProcessor(platform(libs.spring.boot.bom)) // annotationProcessor doesn't inherit the implementation BOM
    annotationProcessor(libs.lombok)

    testImplementation(libs.spring.boot.starter.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}