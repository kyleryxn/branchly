// Adds ./gradlew setupGit, which points this clone's Git at the commit templates and hooks.
// Apply it to the root project only.

tasks.register<SetupGit>("setupGit") {
    group = "build setup"
    description = "Sets up this clone's commit template, per-type commit aliases, and commit and changelog hooks."

    repoDir = layout.projectDirectory
    templateDir = layout.projectDirectory.dir("docs/templates/git/commits")
    hooksPath = ".githooks"
}
