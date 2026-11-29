plugins {
    id("branchly.java-library")
}

dependencies {
    implementation(platform(libs.spring.boot.bom))
    implementation(project(":branchly-application"))
    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.gson)       // JSON via Gson
    implementation(libs.spring.boot.starter.validation)

    compileOnly(libs.lombok)
    annotationProcessor(platform(libs.spring.boot.bom)) // annotationProcessor doesn't inherit the implementation BOM
    annotationProcessor(libs.lombok)

    testImplementation(libs.spring.boot.starter.webmvc.test) // @WebMvcTest, MockMvc
    testRuntimeOnly(libs.junit.platform.launcher)
}