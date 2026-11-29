// The GeoNames adapter: implements the domain's PlaceDirectory port over GeoNames' web services.
plugins {
    id("branchly.java-library")
}

dependencies {
    implementation(platform(libs.spring.boot.bom))
    implementation(project(":branchly-domain"))
    implementation(libs.spring.boot.starter.restclient) // RestClient
    implementation(libs.gson)

    compileOnly(libs.lombok)
    annotationProcessor(platform(libs.spring.boot.bom)) // annotationProcessor doesn't inherit the implementation BOM
    annotationProcessor(libs.lombok)

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.starter.restclient.test) // MockRestServiceServer
    testRuntimeOnly(libs.junit.platform.launcher)
}
