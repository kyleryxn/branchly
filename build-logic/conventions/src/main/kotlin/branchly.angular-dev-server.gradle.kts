// Makes `./gradlew bootRun` start the frontend too: the Angular dev server runs in the background while
// the backend runs, and stops when it does. Apply it to the Spring Boot app.
//
// The frontend is at http://localhost:4200 and sends /api calls to the backend (frontend/proxy.conf.json).
// Use another port with -Pbranchly.frontendPort=4300.

val angularDevServer = gradle.sharedServices.registerIfAbsent("angularDevServer", AngularDevServer::class) {
    parameters.frontendDir = rootProject.layout.projectDirectory.dir("frontend")
    parameters.npm = npmCommand(providers)
    npmPath(providers)?.let { parameters.path = it }
    parameters.port = providers.gradleProperty("branchly.frontendPort").map { it.toInt() }.orElse(4200)
}

pluginManager.withPlugin("org.springframework.boot") {
    tasks.named("bootRun") {
        dependsOn(":frontend:npmInstall")
        usesService(angularDevServer)

        // A local copy: a task action that touches a script-level value captures the whole script,
        // which the configuration cache rejects.
        val server = angularDevServer
        doFirst {
            server.get().start()
        }
    }
}